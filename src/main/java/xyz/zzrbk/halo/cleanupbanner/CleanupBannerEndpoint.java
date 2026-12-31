package xyz.zzrbk.halo.cleanupbanner;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.server.RouterFunction;
import org.springframework.web.reactive.function.server.RouterFunctions;
import org.springframework.web.reactive.function.server.ServerRequest;
import org.springframework.web.reactive.function.server.ServerResponse;
import reactor.core.publisher.Mono;
import run.halo.app.core.extension.content.Post;
import run.halo.app.core.extension.endpoint.CustomEndpoint;
import run.halo.app.extension.GroupVersion;
import run.halo.app.extension.ListOptions;
import run.halo.app.extension.ReactiveExtensionClient;
import run.halo.app.plugin.ReactiveSettingFetcher;

/**
 * 跨文章汇总查询：把散落在各篇 metadata.annotations 里的自评标注聚合成可筛选、可统计的数据。
 * 这是「在正文开头手写一段文字」无法提供的能力。
 *
 * <p>只读、按需调用、不参与前台文章渲染；带扫描上限、超时与降级策略。
 * 接口位于 console.api 组，另提供最小权限角色模板。
 */
@Component
public class CleanupBannerEndpoint implements CustomEndpoint {

    public static final String API_GROUP = "console.api.cleanup.zzrbk.xyz";
    private static final Logger log = LoggerFactory.getLogger(CleanupBannerEndpoint.class);
    private static final int MAX_SIZE = 100;
    private static final int MAX_SCAN = 1000;

    private final ReactiveExtensionClient client;
    private final ReactiveSettingFetcher settingFetcher;

    public CleanupBannerEndpoint(ReactiveExtensionClient client,
        ReactiveSettingFetcher settingFetcher) {
        this.client = client;
        this.settingFetcher = settingFetcher;
    }

    @Override
    public GroupVersion groupVersion() {
        return new GroupVersion(API_GROUP, "v1alpha1");
    }

    @Override
    public RouterFunction<ServerResponse> endpoint() {
        return RouterFunctions.route()
            .GET("/reviews", this::listReviews)
            .build();
    }

    private Mono<ServerResponse> listReviews(ServerRequest request) {
        var flag = normalizeFlag(request.queryParam("flag").orElse(""));
        var level = request.queryParam("level").orElse("").trim();
        var size = parseSize(request.queryParam("size").orElse("20"));

        return settingFetcher.fetch(ItemDefinitions.GROUP, ItemDefinitions.class)
            .defaultIfEmpty(ItemDefinitions.defaults())
            .onErrorReturn(ItemDefinitions.defaults())
            .flatMap(definitions -> client
                .listAll(Post.class, ListOptions.builder().build(), Sort.unsorted())
                .take(MAX_SCAN)
                .filter(post -> !post.isDeleted() && post.isPublished())
                .map(post -> toItem(post, definitions))
                .filter(item -> item != null)
                .filter(item -> flag.isEmpty() || item.flags().contains(flag))
                .filter(item -> level.isEmpty() || level.equals(item.level()))
                .collectList()
                .map(matched -> result(matched, size, definitions)))
            .timeout(Duration.ofSeconds(10))
            .doOnError(error -> log.warn("Failed to aggregate post reviews, returning empty result: {}",
                error.toString()))
            .onErrorResume(error -> Mono.just(ReviewResult.empty()))
            .flatMap(result -> ServerResponse.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(result));
    }

    private static ReviewResult result(List<ReviewItem> matched, int size,
        ItemDefinitions definitions) {
        var summary = summary(matched, definitions);
        var items = matched.size() > size ? new ArrayList<>(matched.subList(0, size)) : matched;
        return new ReviewResult(matched.size(), items.size(), items, summary);
    }

    private static ReviewSummary summary(List<ReviewItem> items, ItemDefinitions definitions) {
        var flags = new LinkedHashMap<String, Long>();
        var labels = new LinkedHashMap<String, String>();
        for (var definition : definitions.effective()) {
            var key = definition.key().startsWith(CleanupBannerPostContentHandler.PREFIX)
                ? definition.key().substring(CleanupBannerPostContentHandler.PREFIX.length())
                : definition.key();
            flags.put(key, 0L);
            labels.put(key, definition.label() == null || definition.label().isBlank()
                ? key : definition.label());
        }
        var levels = new LinkedHashMap<String, Long>();
        for (var level : List.of("draft", "wip", "reviewed")) {
            levels.put(level, 0L);
        }
        for (var item : items) {
            for (var flag : item.flags()) {
                flags.merge(flag, 1L, Long::sum);
            }
            if (levels.containsKey(item.level())) {
                levels.merge(item.level(), 1L, Long::sum);
            }
        }
        return new ReviewSummary(items.size(), flags, levels, labels);
    }

    private static ReviewItem toItem(Post post, ItemDefinitions definitions) {
        if (post.getMetadata() == null) {
            return null;
        }
        var annotations = post.getMetadata().getAnnotations();
        if (annotations == null || annotations.isEmpty()) {
            return null;
        }
        var flags = new ArrayList<String>();
        for (var definition : definitions.effective()) {
            if ("true".equals(annotations.get(definition.key()))) {
                var key = definition.key();
                flags.add(key.startsWith(CleanupBannerPostContentHandler.PREFIX)
                    ? key.substring(CleanupBannerPostContentHandler.PREFIX.length()) : key);
            }
        }
        var level = annotations.getOrDefault(CleanupBannerPostContentHandler.LEVEL_KEY, "");
        var note = annotations.getOrDefault(CleanupBannerPostContentHandler.NOTE_KEY, "");
        if (flags.isEmpty() && level.isBlank() && note.isBlank()) {
            return null;
        }
        var labels = new ArrayList<String>();
        for (var flag : flags) {
            labels.add(definitions.labelOf(CleanupBannerPostContentHandler.PREFIX + flag));
        }
        var spec = post.getSpec();
        var status = post.getStatusOrDefault();
        Instant lastModified = status == null ? null : status.getLastModifyTime();
        return new ReviewItem(
            post.getMetadata().getName(),
            spec == null ? "" : nullToEmpty(spec.getTitle()),
            spec == null ? "" : nullToEmpty(spec.getSlug()),
            status == null ? "" : nullToEmpty(status.getPermalink()),
            level,
            flags,
            labels,
            note,
            lastModified == null ? "" : lastModified.toString());
    }

    private static String normalizeFlag(String raw) {
        var value = raw.trim();
        return value.startsWith(CleanupBannerPostContentHandler.PREFIX)
            ? value.substring(CleanupBannerPostContentHandler.PREFIX.length()) : value;
    }

    private static int parseSize(String raw) {
        try {
            var value = Integer.parseInt(raw);
            return Math.max(1, Math.min(MAX_SIZE, value));
        } catch (NumberFormatException e) {
            return 20;
        }
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }

    public record ReviewResult(int total, int returned, List<ReviewItem> items,
                               ReviewSummary summary) {
        public static ReviewResult empty() {
            return new ReviewResult(0, 0, List.of(),
                new ReviewSummary(0, Map.of(), Map.of(), Map.of()));
        }
    }

    public record ReviewItem(String name, String title, String slug, String permalink,
                             String level, List<String> flags, List<String> labels,
                             String note, String lastModifyTime) {
    }

    public record ReviewSummary(int matched, Map<String, Long> flagCounts,
                                Map<String, Long> levelCounts,
                                Map<String, String> flagLabels) {
    }
}
