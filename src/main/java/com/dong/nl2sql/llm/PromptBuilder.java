package com.dong.nl2sql.llm;

import java.util.stream.Collectors;

import com.dong.nl2sql.rag.RagService.RecallResult;
import org.springframework.stereotype.Component;

/**
 * Prompt 构造：只注入裁剪后的表结构 + 召回知识 + Few-shot 示例，
 * 用结构化 JSON 输出约束模型，降低幻觉字段与格式漂移。
 *
 * @author 董嘉良
 */
@Component
public class PromptBuilder {

    /**
     * 构造生成 SQL 的 Prompt。
     *
     * @param question 用户问题
     * @param recall   RAG 召回结果
     * @param feedback 上一轮报错信息
     * @return Prompt 文本
     */
    public String build(String question, RecallResult recall, String feedback) {
        String ddl = recall.tables().stream().map(t -> t.toDdl()).collect(Collectors.joining("\n"));
        String knowledge = recall.hits().stream()
                .map(h -> "- " + h.doc().content()).collect(Collectors.joining("\n"));
        StringBuilder prompt = new StringBuilder(1024);
        prompt.append("你是资深数据分析师，根据表结构把用户问题翻译为一条只读 SQL。\n")
                .append("规则：只允许 SELECT；只能使用下列已给出的表和字段；必须带 LIMIT；不要编造字段。\n\n")
                .append("【表结构】\n").append(ddl).append("\n\n")
                .append("【相关知识】\n").append(knowledge).append("\n\n")
                .append("【示例】问题：每个城市的订单销售额是多少\n")
                .append("输出：{\"sql\":\"SELECT u.city, SUM(o.amount) AS total_amount FROM orders o "
                        + "JOIN users u ON o.user_id = u.id GROUP BY u.city ORDER BY total_amount DESC LIMIT 100\","
                        + "\"reason\":\"城市维度在 users，金额在 orders，关联后分组求和\"}\n\n");
        if (feedback != null && !feedback.isBlank()) {
            prompt.append("【上一轮报错，请修正】").append(feedback).append("\n\n");
        }
        prompt.append("【问题】").append(question)
                .append("\n只输出 JSON：{\"sql\":\"...\",\"reason\":\"...\"}");
        return prompt.toString();
    }
}
