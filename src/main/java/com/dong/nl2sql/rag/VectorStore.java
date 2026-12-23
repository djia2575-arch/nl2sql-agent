package com.dong.nl2sql.rag;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.stereotype.Component;

/**
 * 内存向量库：余弦相似度检索。生产环境可平滑替换为 pgvector / Milvus，
 * 接口保持不变（add / search）。
 *
 * @author 董嘉良
 */
@Component
public class VectorStore {

    /** 已索引文档。 */
    private final List<KnowledgeDoc> docs = new ArrayList<>();
    /** 与 docs 一一对应的向量。 */
    private final List<double[]> vectors = new ArrayList<>();

    /**
     * 加入一篇文档及其向量。
     *
     * @param doc    文档
     * @param vector 向量
     */
    public synchronized void add(KnowledgeDoc doc, double[] vector) {
        docs.add(doc);
        vectors.add(vector);
    }

    /**
     * 余弦相似度检索。
     *
     * @param queryVector 查询向量
     * @param topK        返回条数
     * @return 按相似度降序的命中列表
     */
    public List<ScoredDoc> search(double[] queryVector, int topK) {
        List<ScoredDoc> scored = new ArrayList<>(docs.size());
        for (int i = 0; i < docs.size(); i++) {
            scored.add(new ScoredDoc(docs.get(i), cosine(queryVector, vectors.get(i))));
        }
        scored.sort(Comparator.comparingDouble(ScoredDoc::score).reversed());
        return List.copyOf(scored.subList(0, Math.min(topK, scored.size())));
    }

    /**
     * 余弦相似度，任一向量为零向量时返回 0，避免除零。
     *
     * @param a 向量 a
     * @param b 向量 b
     * @return 相似度，范围 [-1, 1]
     */
    static double cosine(double[] a, double[] b) {
        double dot = 0;
        double normA = 0;
        double normB = 0;
        int length = Math.min(a.length, b.length);
        for (int i = 0; i < length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        if (normA == 0 || normB == 0) {
            return 0;
        }
        return dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    /**
     * 带分数的命中文档。
     *
     * @param doc   文档
     * @param score 相似度分数
     */
    public record ScoredDoc(KnowledgeDoc doc, double score) {
    }
}
