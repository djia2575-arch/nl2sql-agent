package com.dong.nl2sql.rag;

import java.util.List;

/**
 * 文本向量化接口。生产环境可替换为 LangChain4j 的 EmbeddingModel
 * （如 OpenAI / 本地 ONNX 模型），上层召回逻辑不感知实现差异。
 *
 * @author 董嘉良
 */
public interface EmbeddingService {

    /**
     * 对语料建索引（计算 IDF 等统计量）。
     *
     * @param corpus 语料集合
     */
    void fit(List<String> corpus);

    /**
     * 文本转向量。
     *
     * @param text 文本
     * @return 向量
     */
    double[] embed(String text);
}
