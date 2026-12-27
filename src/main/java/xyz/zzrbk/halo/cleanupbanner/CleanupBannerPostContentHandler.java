package xyz.zzrbk.halo.cleanupbanner;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import run.halo.app.plugin.ReactiveSettingFetcher;
import run.halo.app.theme.ReactivePostContentHandler;

/**
 * 按插件设置渲染作者自评框，并前置到主题端文章内容。
 *
 * <p>与「在正文开头手写一段文字」的区别：内容来自文章的结构化标注
 * （cleanup.* 布尔项、cleanup.level、cleanup.note），展示由站点级设置统一驱动，
 * 同时输出 data-* 属性与 JSON-LD 供主题和第三方消费。只在渲染时加工，不写库。
 */
@Component
public class CleanupBannerPostContentHandler implements ReactivePostContentHandler {

    public static final String PREFIX = "cleanup.";
    public static final String NOTE_KEY = "cleanup.note";
    public static final String LEVEL_KEY = "cleanup.level";

    private static final Map<String, String> LEVEL_LABELS = Map.of(
        "draft", "草稿",
        "wip", "待整理",
        "reviewed", "基本完成"
    );

    private final ReactiveSettingFetcher settingFetcher;

    public CleanupBannerPostContentHandler(ReactiveSettingFetcher settingFetcher) {
        this.settingFetcher = settingFetcher;
    }

    @Override
    public Mono<PostContentContext> handle(PostContentContext postContent) {
        var post = postContent.getPost();
        if (post == null || post.getMetadata() == null) {
            return Mono.just(postContent);
        }
        var annotations = post.getMetadata().getAnnotations();
        if (annotations == null || annotations.isEmpty()) {
            return Mono.just(postContent);
        }

        var general = settingFetcher.fetch(GeneralSetting.GROUP, GeneralSetting.class)
            .defaultIfEmpty(GeneralSetting.defaults())
            .onErrorReturn(GeneralSetting.defaults());
        var items = settingFetcher.fetch(ItemDefinitions.GROUP, ItemDefinitions.class)
            .defaultIfEmpty(ItemDefinitions.defaults())
            .onErrorReturn(ItemDefinitions.defaults());

        return Mono.zip(general, items)
            .map(tuple -> render(postContent, post, annotations, tuple.getT1(), tuple.getT2()))
            .defaultIfEmpty(postContent);
    }

    private PostContentContext render(PostContentContext ctx,
        run.halo.app.core.extension.content.Post post,
        Map<String, String> annotations,
        GeneralSetting setting,
        ItemDefinitions definitions) {

        if (!setting.isEnabled()) {
            return ctx;
        }

        var flags = new ArrayList<String>();
        var entries = new ArrayList<String>();
        for (var item : definitions.effective()) {
            if ("true".equals(annotations.get(item.key()))) {
                var shortKey = item.key().startsWith(PREFIX)
                    ? item.key().substring(PREFIX.length()) : item.key();
                flags.add(shortKey);
                var label = item.label() == null || item.label().isBlank()
                    ? item.key() : item.label();
                var description = item.description() == null ? "" : item.description();
                entries.add("<li style=\"padding:2px 0\"><b style=\"font-weight:600\">"
                    + escapeHtml(label) + "</b>"
                    + (description.isBlank() ? "" : " — " + escapeHtml(description))
                    + "</li>");
            }
        }

        var note = annotations.get(NOTE_KEY);
        note = note == null ? "" : note.trim();
        var level = annotations.get(LEVEL_KEY);
        level = level == null ? "" : level;
        if (flags.isEmpty() && note.isEmpty() && level.isEmpty()) {
            return ctx;
        }

        var html = new StringBuilder();
        if ("auto".equals(setting.themeName())) {
            html.append(autoThemeStyle());
        }
        html.append(openTag(setting, flags, level, note, entries.size()));
        html.append(summary(setting, level, entries.size()));
        html.append("<div class=\"cleanup-self-note-body\" style=\"padding:0 14px 12px 14px\">");

        if (!setting.introText().isBlank()) {
            html.append("<p style=\"margin:0 0 6px;color:var(--cb-muted);font-size:12.5px\">")
                .append(escapeHtml(setting.introText())).append("</p>");
        }
        if (!entries.isEmpty()) {
            html.append("<ul style=\"margin:5px 0 0;padding-left:19px;font-size:13px\">")
                .append(String.join("", entries)).append("</ul>");
        }
        if (!note.isEmpty()) {
            html.append("<p style=\"margin:8px 0 0;padding-top:8px;border-top:1px dashed var(--cb-border);")
                .append("font-size:13px\"><b style=\"font-weight:600\">作者说明：</b>")
                .append(escapeHtml(trim(note, 500))).append("</p>");
        }
        if (setting.isShowModifiedTime()) {
            var instant = post.getStatusOrDefault().getLastModifyTime();
            if (instant != null) {
                html.append("<p style=\"margin:8px 0 0;color:var(--cb-muted);font-size:12px\">")
                    .append("最后修改：")
                    .append(LocalDate.ofInstant(instant, ZoneId.systemDefault()))
                    .append("</p>");
            }
        }
        html.append("</div></details>");

        if (setting.isShowStructuredData()) {
            html.append(structuredData(flags, level, note, definitions, post));
        }

        var content = ctx.getContent();
        ctx.setContent(html + (content == null ? "" : content));
        return ctx;
    }

    private String openTag(GeneralSetting setting, List<String> flags, String level,
        String note, int count) {
        var theme = "light";
        if ("dark".equals(setting.themeName()) || "auto".equals(setting.themeName())) {
            theme = setting.themeName();
        }
        var vars = themeVariables(theme);
        return "<details class=\"cleanup-self-note\" data-cb-theme=\"" + theme + "\""
            + " data-cleanup-flags=\"" + escapeHtml(String.join(",", flags)) + "\""
            + " data-cleanup-level=\"" + escapeHtml(level) + "\""
            + " data-cleanup-count=\"" + count + "\""
            + " data-cleanup-note=\"" + escapeHtml(trim(note, 200)) + "\""
            + (setting.isCollapsible() ? "" : " open")
            + " style=\"" + vars + "display:block;width:100%;box-sizing:border-box;"
            + "background:var(--cb-bg);color:var(--cb-text);border:1px solid var(--cb-border);"
            + "border-left:4px solid var(--cb-accent);border-radius:6px;"
            + "margin:0 0 13px;font-size:13.5px;line-height:1.7\">";
    }

    private String themeVariables(String theme) {
        if ("dark".equals(theme)) {
            return "--cb-bg:#1c2128;--cb-border:#30363d;--cb-text:#e6edf3;"
                + "--cb-muted:#9da7b3;--cb-accent:#d2a751;--cb-summary:#2b2617;";
        }
        return "--cb-bg:#fff;--cb-border:#e4e7ec;--cb-text:#1f2328;"
            + "--cb-muted:#667085;--cb-accent:#dcb25e;--cb-summary:#fbf6ea;";
    }

    private String autoThemeStyle() {
        return "<style class=\"cleanup-self-note-style\">"
            + "@media (prefers-color-scheme: dark) {"
            + ".cleanup-self-note[data-cb-theme=\"auto\"]{"
            + "--cb-bg:#1c2128;--cb-border:#30363d;--cb-text:#e6edf3;"
            + "--cb-muted:#9da7b3;--cb-accent:#d2a751;--cb-summary:#2b2617;}}"
            + "</style>";
    }

    private String summary(GeneralSetting setting, String level, int count) {
        var sb = new StringBuilder();
        sb.append("<summary style=\"display:flex;align-items:center;gap:8px;cursor:pointer;")
            .append("list-style:none;padding:10px 14px;background:var(--cb-summary);")
            .append("border-bottom:1px solid var(--cb-border);border-radius:5px 5px 0 0\">")
            .append("<span style=\"font-weight:700;font-size:14px;flex:1\">")
            .append(escapeHtml(setting.titleText())).append("</span>");
        if (LEVEL_LABELS.containsKey(level)) {
            sb.append("<span style=\"font-size:12px;padding:1px 8px;border-radius:10px;")
                .append("border:1px solid var(--cb-accent);color:var(--cb-accent)\">")
                .append(LEVEL_LABELS.get(level)).append("</span>");
        }
        if (setting.isShowCount()) {
            sb.append("<span style=\"font-size:12px;color:var(--cb-muted)\">共 ")
                .append(count).append(" 项</span>");
        }
        return sb.append("</summary>").toString();
    }

    /** 插件自有命名空间的 JSON-LD，供主题或第三方按结构化方式消费标注数据。 */
    private String structuredData(List<String> flags, String level, String note,
        ItemDefinitions definitions, run.halo.app.core.extension.content.Post post) {
        var labels = new ArrayList<String>();
        for (var flag : flags) {
            labels.add(definitions.labelOf(PREFIX + flag));
        }
        var sb = new StringBuilder();
        sb.append("<script type=\"application/ld+json\">")
            .append("{\"@context\":{\"cleanup\":\"https://cleanup.zzrbk.xyz/ns#\"},")
            .append("\"@type\":\"cleanup:AuthorReview\",")
            .append("\"cleanup:post\":").append(jsonString(slug(post))).append(",")
            .append("\"cleanup:flags\":[");
        for (int i = 0; i < flags.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(jsonString(flags.get(i)));
        }
        sb.append("],\"cleanup:labels\":[");
        for (int i = 0; i < labels.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(jsonString(labels.get(i)));
        }
        sb.append("],\"cleanup:level\":").append(jsonString(level))
            .append(",\"cleanup:note\":").append(jsonString(note))
            .append(",\"cleanup:itemCount\":").append(flags.size())
            .append("}</script>");
        return sb.toString();
    }

    private static String slug(run.halo.app.core.extension.content.Post post) {
        return post.getSpec() == null || post.getSpec().getSlug() == null
            ? "" : post.getSpec().getSlug();
    }

    private static String trim(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max) + "…";
    }

    /** JSON 字符串转义，同时把 < 转义为 \u003c，避免 </script> 提前闭合脚本标签。 */
    private static String jsonString(String value) {
        var sb = new StringBuilder("\"");
        for (int i = 0; i < value.length(); i++) {
            var c = value.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                case '<' -> sb.append("\\u003c");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        return sb.append('"').toString();
    }

    private static String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        var sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            switch (value.charAt(i)) {
                case '&' -> sb.append("&amp;");
                case '<' -> sb.append("&lt;");
                case '>' -> sb.append("&gt;");
                case '"' -> sb.append("&quot;");
                case '\'' -> sb.append("&#39;");
                default -> sb.append(value.charAt(i));
            }
        }
        return sb.toString();
    }
}
