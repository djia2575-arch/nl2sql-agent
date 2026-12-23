package com.dong.nl2sql.rag;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.dong.nl2sql.config.Nl2SqlProperties;
import com.dong.nl2sql.rag.VectorStore.ScoredDoc;
import com.dong.nl2sql.schema.SchemaRegistry;
import com.dong.nl2sql.schema.TableSchema;
import org.springframework.stereotype.Service;

/**
 * RAG 召回服务：向量检索 + 术语命中加权 Rerank，输出裁剪后的相关表。
 * 只把相关表结构注入 Prompt，避免全库 Schema 撑爆上下文、诱发幻觉字段。
 *
 * @author 董嘉良
 */
@Service
public class RagService {

    /** 术语精确命中的 Rerank 加权分。 */
    private static final double TERM_HIT_BONUS = 0.35;
    /** 最多注入 Prompt 的表数量。 */
    private static final int MAX_TABLES = 3;

    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;
    private final SchemaRegistry schemaRegistry;
    private final Nl2SqlProperties properties;

    /**
     * 构造器注入。
     *
     * @param embeddingService 向量化服务
     * @param vectorStore      向量库
     * @param schemaRegistry   Schema 注册表
     * @param properties       配置
     */
    public RagService(EmbeddingService embeddingService, VectorStore vectorStore,
                      SchemaRegistry schemaRegistry, Nl2SqlProperties properties) {
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
        this.schemaRegistry = schemaRegistry;
        this.properties = properties;
    }

    /**
     * 召回并裁剪出与问题相关的表结构。
     *
     * @param question 用户问题
     * @return 召回结果（命中文档 + 裁剪后的表）
     */
    public RecallResult recall(String question) {
        List<ScoredDoc> hits = vectorStore.search(
                embeddingService.embed(question), properties.pipeline().recallTopK());
        List<ScoredDoc> reranked = rerank(question, hits);
        Set<String> tableNames = new LinkedHashSet<>();
        for (ScoredDoc hit : reranked) {
            if (!hit.doc().table().isBlank()) {
                tableNames.add(hit.doc().table());
            }
            if (tableNames.size() >= MAX_TABLES) {
                break;
            }
        }
        if (tableNames.isEmpty()) {
            tableNames.add("orders");
        }
        List<TableSchema> tables = new ArrayList<>();
        tableNames.forEach(name -> {
            TableSchema schema = schemaRegistry.get(name);
            if (schema != null) {
                tables.add(schema);
            }
        });
        return new RecallResult(reranked, tables);
    }

    /**
     * Rerank：向量分 + 术语精确命中加权，混合检索抑制纯向量召回的语义漂移。
     *
     * @param question 用户问题
     * @param hits     向量召回结果
     * @return 重排后的结果
     */
    private List<ScoredDoc> rerank(String question, List<ScoredDoc> hits) {
        List<ScoredDoc> result = new ArrayList<>(hits.size());
        for (ScoredDoc hit : hits) {
            double score = hit.score();
            TableSchema schema = schemaRegistry.get(hit.doc().table());
            if (schema != null && schema.terms().stream().anyMatch(question::contains)) {
                score += TERM_HIT_BONUS;
            }
            result.add(new ScoredDoc(hit.doc(), score));
        }
        result.sort((a, b) -> Double.compare(b.score(), a.score()));
        return result;
    }

    /**
     * 召回结果。
     *
     * @param hits   命中的知识文档
     * @param tables 裁剪后的相关表
     */
    public record RecallResult(List<ScoredDoc> hits, List<TableSchema> tables) {
    }
}
