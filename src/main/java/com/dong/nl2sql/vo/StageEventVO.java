package com.dong.nl2sql.vo;

import java.util.List;
import java.util.Map;

/**
 * 流水线阶段事件 VO，SSE 分阶段推送给前端。
 *
 * @param stage     阶段名
 * @param detail    阶段说明
 * @param sql       生成的 SQL（相关阶段才有）
 * @param columns   结果列名（执行阶段才有）
 * @param rows      结果行（执行阶段才有）
 * @param elapsedMs 累计耗时毫秒
 * @param tokens    估算 Token 消耗
 * @author 董嘉良
 */
public record StageEventVO(String stage, String detail, String sql,
                           List<String> columns, List<Map<String, Object>> rows,
                           long elapsedMs, long tokens) {

    /**
     * 构造普通阶段事件。
     *
     * @param stage     阶段名
     * @param detail    说明
     * @param elapsedMs 累计耗时
     * @param tokens    估算 Token
     * @return 事件
     */
    public static StageEventVO of(String stage, String detail, long elapsedMs, long tokens) {
        return new StageEventVO(stage, detail, null, null, null, elapsedMs, tokens);
    }
}
