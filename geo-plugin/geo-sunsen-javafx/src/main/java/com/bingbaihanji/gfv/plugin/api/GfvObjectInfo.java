package com.bingbaihanji.gfv.plugin.api;

/**
 * 构造对象的只读信息快照.
 *
 * @param label 对象标签
 * @param type 对象类型, 例如 point, circle, segment
 * @param definition 对象定义文本
 * @param value 对象代数描述文本
 */
public record GfvObjectInfo(String label, String type, String definition, String value) {

    /**
     * 规范化字段, 避免调用方处理 null.
     */
    public GfvObjectInfo {
        label = label == null ? "" : label;
        type = type == null ? "" : type;
        definition = definition == null ? "" : definition;
        value = value == null ? "" : value;
    }
}
