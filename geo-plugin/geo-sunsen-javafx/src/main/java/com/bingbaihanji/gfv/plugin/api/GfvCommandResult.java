package com.bingbaihanji.gfv.plugin.api;

import java.util.List;

/**
 * GeoGebra 命令执行结果.
 *
 * @param success 命令是否执行成功
 * @param labels 命令创建或更新的对象标签列表
 * @param error 失败时的错误文本, 成功时为空字符串
 */
public record GfvCommandResult(boolean success, List<String> labels, String error) {

    /**
     * 规范化集合与字符串字段, 避免调用方处理 null.
     */
    public GfvCommandResult {
        labels = labels == null ? List.of() : List.copyOf(labels);
        error = error == null ? "" : error;
    }

    /**
     * 构造成功结果.
     *
     * @param labels 创建的对象标签
     * @return 成功结果
     */
    public static GfvCommandResult ok(List<String> labels) {
        return new GfvCommandResult(true, labels, "");
    }

    /**
     * 构造失败结果.
     *
     * @param error 错误文本
     * @return 失败结果
     */
    public static GfvCommandResult failure(String error) {
        return new GfvCommandResult(false, List.of(), error);
    }
}
