package run.halo.cleanup;

import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;
import run.halo.app.theme.ReactivePostContentHandler;

/**
 * 把作者自评框前置到主题端文章内容中，位置即文章标题之后、正文之前。
 * 只在渲染时加工内容，不写入数据库，停用或卸载插件后不留残留。
 */
@Component
public class CleanupBannerPostContentHandler implements ReactivePostContentHandler {

    private static final Map<String, String[]> ITEMS = new LinkedHashMap<>();

    static {
        ITEMS.put("cleanup.messy", new String[]{"内容过于杂乱", "内容组织得比较乱，结构还没理清"});
        ITEMS.put("cleanup.polish", new String[]{"需要润色", "文字还比较粗糙，想再润色一遍"});
        ITEMS.put("cleanup.source", new String[]{"缺少来源", "有些说法没补上参考资料"});
        ITEMS.put("cleanup.outdated", new String[]{"内容过时", "部分信息可能已经过时，还没更新"});
        ITEMS.put("cleanup.draft", new String[]{"尚未写完", "这篇还没写完，内容不完整"});
    }

    private static final String ICON =
        "<svg viewBox=\"0 0 24 24\" width=\"23\" height=\"23\" fill=\"none\" "
            + "stroke=\"#8a7340\" stroke-width=\"1.6\" stroke-linecap=\"round\" "
            + "stroke-linejoin=\"round\"><rect x=\"4\" y=\"3\" width=\"16\" height=\"18\" rx=\"2\"/>"
            + "<path d=\"M8 9h8M8 13h8M8 17h5\"/></svg>";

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

        var items = new StringBuilder();
        ITEMS.forEach((key, text) -> {
            if ("true".equals(annotations.get(key))) {
                items.append("<li style=\"padding:2px 0\"><b style=\"font-weight:600\">")
                    .append(text[0]).append("</b> — ").append(text[1]).append("</li>");
            }
        });
        if (items.isEmpty()) {
            return Mono.just(postContent);
        }

        var banner = new StringBuilder();
        banner.append("<div class=\"cleanup-self-note\" style=\"display:flex;width:100%;background:#fff;")
            .append("border:1px solid #e4e7ec;border-left:4px solid #dcb25e;border-radius:6px;")
            .append("margin:0 0 13px;font-size:13.5px;color:#1f2328;line-height:1.7;box-sizing:border-box\">")
            .append("<div style=\"width:46px;flex:0 0 46px;background:#fbf6ea;border-right:1px solid #e4e7ec;")
            .append("display:flex;align-items:center;justify-content:center;border-radius:5px 0 0 5px\">")
            .append(ICON).append("</div>")
            .append("<div style=\"padding:11px 14px;flex:1;min-width:0\">")
            .append("<div style=\"font-weight:700;font-size:14px;margin-bottom:3px\">关于这篇文章</div>")
            .append("<ul style=\"margin:5px 0 0;padding-left:19px;font-size:13px\">")
            .append(items).append("</ul></div></div>");

        var content = postContent.getContent();
        postContent.setContent(banner + (content == null ? "" : content));
        return Mono.just(postContent);
    }
}
