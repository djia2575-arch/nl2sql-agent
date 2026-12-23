package com.dong.nl2sql.rag;

import java.util.ArrayList;
import java.util.List;

import com.dong.nl2sql.schema.SchemaRegistry;
import com.dong.nl2sql.schema.TableSchema;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * 知识库初始化：把业务术语、表结构、历史问答对向量化入索引。
 *
 * @author 董嘉良
 */
@Component
public class KnowledgeBase {

    private static final Logger log = LoggerFactory.getLogger(KnowledgeBase.class);

    private final SchemaRegistry schemaRegistry;
    private final EmbeddingService embeddingService;
    private final VectorStore vectorStore;

    /**
     * 构造器注入，禁止字段注入。
     *
     * @param schemaRegistry   Schema 注册表
     * @param embeddingService 向量化服务
     * @param vectorStore      向量库
     */
    public KnowledgeBase(SchemaRegistry schemaRegistry, EmbeddingService embeddingService,
                         VectorStore vectorStore) {
        this.schemaRegistry = schemaRegistry;
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
    }

    /**
     * 构建知识库索引。
     */
    @PostConstruct
    public void init() {
        List<KnowledgeDoc> docs = buildDocs();
        embeddingService.fit(docs.stream().map(KnowledgeDoc::content).toList());
        docs.forEach(doc -> vectorStore.add(doc, embeddingService.embed(doc.content())));
        log.info("知识库索引构建完成，文档数={}", docs.size());
    }

    private List<KnowledgeDoc> buildDocs() {
        List<KnowledgeDoc> docs = new ArrayList<>();
        int seq = 0;
        for (TableSchema table : schemaRegistry.all()) {
            docs.add(new KnowledgeDoc("doc-" + (++seq), "SCHEMA",
                    table.comment() + " " + table.tableName() + " 字段：" + String.join(" ", table.columns()),
                    table.tableName()));
            for (String term : table.terms()) {
                docs.add(new KnowledgeDoc("doc-" + (++seq), "TERM",
                        "业务术语「" + term + "」对应表 " + table.tableName() + "（" + table.comment() + "）",
                        table.tableName()));
            }
        }
        docs.add(new KnowledgeDoc("doc-" + (++seq), "QA",
                "历史问答：每个城市的订单销售额 -> orders 关联 users 按 city 分组求 SUM(amount)", "orders"));
        docs.add(new KnowledgeDoc("doc-" + (++seq), "QA",
                "历史问答：各品类商品数量和均价 -> products 按 category 分组 COUNT 与 AVG(price)", "products"));
        docs.add(new KnowledgeDoc("doc-" + (++seq), "QA",
                "历史问答：按状态统计订单 -> orders 按 status 分组 COUNT 与 SUM(amount)", "orders"));
        return docs;
    }
}
