package xyz.zzrbk.halo.cleanupbanner;

/**
 * 插件设置中 general 分组的值对象。字段使用包装类型，避免旧配置缺少新字段时反序列化失败。
 */
public record GeneralSetting(
    Boolean enabled,
    String title,
    String intro,
    String theme,
    Boolean collapsible,
    Boolean showCount,
    Boolean showModifiedTime,
    Boolean showStructuredData) {

    public static final String GROUP = "general";

    public static GeneralSetting defaults() {
        return new GeneralSetting(true, "关于这篇文章", "作者标记了以下内容状态，供阅读时参考。",
            "light", false, true, false, true);
    }

    public boolean isEnabled() {
        return enabled == null || enabled;
    }

    public String titleText() {
        return title == null || title.isBlank() ? "关于这篇文章" : title;
    }

    public String introText() {
        return intro == null ? "" : intro;
    }

    public String themeName() {
        return theme == null ? "light" : theme;
    }

    public boolean isCollapsible() {
        return Boolean.TRUE.equals(collapsible);
    }

    public boolean isShowCount() {
        return !Boolean.FALSE.equals(showCount);
    }

    public boolean isShowModifiedTime() {
        return Boolean.TRUE.equals(showModifiedTime);
    }

    public boolean isShowStructuredData() {
        return !Boolean.FALSE.equals(showStructuredData);
    }
}
