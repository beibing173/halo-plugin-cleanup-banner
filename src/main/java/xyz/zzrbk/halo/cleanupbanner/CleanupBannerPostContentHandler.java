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
        var attributes = new StringBuilder();
        if (setting.isShowStructuredData()) {
            attributes.append(" data-cleanup-flags=\"")
                .append(escapeHtml(String.join(",", flags))).append("\"")
                .append(" data-cleanup-level=\"").append(escapeHtml(level)).append("\"")
                .append(" data-cleanup-count=\"").append(count).append("\"")
                .append(" data-cleanup-note=\"").append(escapeHtml(trim(note, 200))).append("\"");
        }
        return "<details class=\"cleanup-self-note\" data-cb-theme=\"" + theme + "\""
            + attributes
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
        if ("auto".equals(theme)) {
            // 使用 CSS light-dark() 跟随系统，不向正文注入 style/script 标签。
            return "color-scheme:light dark;"
                + "--cb-bg:light-dark(#fff,#1c2128);"
                + "--cb-border:light-dark(#e4e7ec,#30363d);"
                + "--cb-text:light-dark(#1f2328,#e6edf3);"
                + "--cb-muted:light-dark(#667085,#9da7b3);"
                + "--cb-accent:light-dark(#dcb25e,#d2a751);"
                + "--cb-summary:light-dark(#fbf6ea,#2b2617);";
        }
        return "--cb-bg:#fff;--cb-border:#e4e7ec;--cb-text:#1f2328;"
            + "--cb-muted:#667085;--cb-accent:#dcb25e;--cb-summary:#fbf6ea;";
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

    private static String trim(String value, int max) {
        return value.length() <= max ? value : value.substring(0, max) + "…";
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
