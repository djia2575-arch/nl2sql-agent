package com.dong.nl2sql.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 应用配置（前缀 {@code nl2sql}），敏感信息只从环境变量注入，禁止硬编码。
 *
 * @param llm      大模型配置
 * @param pipeline 流水线配置
 * @author 董嘉良
 */
@ConfigurationProperties(prefix = "nl2sql")
public record Nl2SqlProperties(Llm llm, Pipeline pipeline) {

    /**
     * 大模型配置，OpenAI 兼容接口；apiKey 为空时自动降级为规则生成器。
     *
     * @param apiKey  接口密钥
     * @param baseUrl 接口地址
     * @param model   模型名
     */
    public record Llm(String apiKey, String baseUrl, String model) {
    }

    /**
     * 流水线配置。
     *
     * @param recallTopK   RAG 召回条数
     * @param maxRetry     报错反思重试次数
     * @param defaultLimit SQL 强制 LIMIT 上限
     */
    public record Pipeline(int recallTopK, int maxRetry, int defaultLimit) {
    }
}
