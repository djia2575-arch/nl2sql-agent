package com.dong.nl2sql.rag;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dong.nl2sql.config.Nl2SqlProperties;
import com.dong.nl2sql.schema.SchemaRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * RAG 召回与 Schema 裁剪测试。
 *
 * @author 董嘉良
 */
class RagServiceTest {

    private RagService ragService;

    @BeforeEach
    void setUp() {
        SchemaRegistry registry = new SchemaRegistry();
        TfidfEmbeddingService embedding = new TfidfEmbeddingService();
        VectorStore store = new VectorStore();
        new KnowledgeBase(registry, embedding, store).init();
        Nl2SqlProperties properties = new Nl2SqlProperties(null,
                new Nl2SqlProperties.Pipeline(6, 1, 100));
        ragService = new RagService(embedding, store, registry, properties);
    }

    @Test
    @DisplayName("城市销售额问题召回 orders 与 users")
    void shouldRecallOrdersAndUsers() {
        RagService.RecallResult result = ragService.recall("每个城市的订单销售额是多少");
        assertFalse(result.hits().isEmpty());
        assertTrue(result.tables().stream().anyMatch(t -> t.tableName().equals("orders")));
        assertTrue(result.tables().stream().anyMatch(t -> t.tableName().equals("users")));
    }

    @Test
    @DisplayName("品类问题召回 products")
    void shouldRecallProducts() {
        RagService.RecallResult result = ragService.recall("各品类商品数量和均价");
        assertTrue(result.tables().stream().anyMatch(t -> t.tableName().equals("products")));
    }
}
