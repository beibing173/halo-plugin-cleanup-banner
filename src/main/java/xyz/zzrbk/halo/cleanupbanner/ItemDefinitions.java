package xyz.zzrbk.halo.cleanupbanner;

import java.util.ArrayList;
import java.util.List;

/**
 * 插件设置中 items 分组的值对象，对应后台 AnnotationSetting 里同 key 的勾选项。
 * key 与编辑页复选框一一对应，管理员可改名称、说明、顺序和启用状态。
 */
public record ItemDefinitions(List<ItemDefinition> definitions) {

    public static final String GROUP = "items";

    public record ItemDefinition(String key, String label, String description, Boolean enabled) {
    }

    public static ItemDefinitions defaults() {
        return new ItemDefinitions(List.of(
            item("cleanup.messy", "内容过于杂乱", "内容组织得比较乱，结构还没理清"),
            item("cleanup.polish", "需要润色", "文字还比较粗糙，想再润色一遍"),
            item("cleanup.source", "缺少来源", "有些说法没补上参考资料"),
            item("cleanup.outdated", "内容过时", "部分信息可能已经过时，还没更新"),
            item("cleanup.draft", "尚未写完", "这篇还没写完，内容不完整")
        ));
    }

    private static ItemDefinition item(String key, String label, String description) {
        return new ItemDefinition(key, label, description, true);
    }

    /** 配置缺失、为空或格式异常时回退到内置定义。 */
    public List<ItemDefinition> effective() {
        if (definitions == null || definitions.isEmpty()) {
            return defaults().definitions();
        }
        var result = new ArrayList<ItemDefinition>();
        for (var item : definitions) {
            if (item != null && item.key() != null && !item.key().isBlank()
                && !Boolean.FALSE.equals(item.enabled())) {
                result.add(item);
            }
        }
        return result.isEmpty() ? defaults().definitions() : result;
    }

    public String labelOf(String key) {
        for (var item : effective()) {
            if (key.equals(item.key())) {
                return item.label() == null || item.label().isBlank() ? key : item.label();
            }
        }
        return key;
    }
}
