package com.dong.nl2sql.llm;

import com.dong.nl2sql.rag.RagService.RecallResult;

/**
 * SQL 生成器接口：大模型实现与规则兜底实现可互换。
 *
 * @author 董嘉良
 */
public interface SqlGenerator {

    /**
     * 根据问题与召回结果生成 SQL。
     *
     * @param question 用户问题
     * @param recall   RAG 召回结果
     * @param feedback 上一轮报错信息（反思重试时传入，首轮为空串）
     * @return 结构化生成结果
     */
    GeneratedSql generate(String question, RecallResult recall, String feedback);

    /**
     * 生成器名称，用于日志与前端展示。
     *
     * @return 名称
     */
    String name();
}
