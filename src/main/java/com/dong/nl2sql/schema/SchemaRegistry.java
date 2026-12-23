package com.dong.nl2sql.schema;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.springframework.stereotype.Component;

/**
 * Schema 注册表：维护可查询表白名单与结构元数据。
 * 生产环境应从 information_schema 自动同步，此处内置演示库结构。
 *
 * @author 董嘉良
 */
@Component
public class SchemaRegistry {

    /** 表名 -> 结构，LinkedHashMap 保证遍历顺序稳定。 */
    private final Map<String, TableSchema> tables = new LinkedHashMap<>();

    /**
     * 初始化演示库三张表：订单、用户、商品。
     */
    public SchemaRegistry() {
        register(new TableSchema("orders", "订单表",
                List.of("id BIGINT -- 订单编号", "user_id BIGINT -- 下单用户编号",
                        "amount DECIMAL(12,2) -- 订单金额", "status VARCHAR(32) -- 订单状态",
                        "created_at DATETIME -- 下单时间"),
                List.of("订单", "销售额", "下单", "成交", "营收")));
        register(new TableSchema("users", "用户表",
                List.of("id BIGINT -- 用户编号", "name VARCHAR(64) -- 姓名",
                        "city VARCHAR(64) -- 所在城市", "created_at DATETIME -- 注册时间"),
                List.of("用户", "客户", "城市", "注册")));
        register(new TableSchema("products", "商品表",
                List.of("id BIGINT -- 商品编号", "name VARCHAR(128) -- 商品名称",
                        "category VARCHAR(64) -- 商品品类", "price DECIMAL(12,2) -- 售价"),
                List.of("商品", "品类", "价格", "售价")));
    }

    private void register(TableSchema schema) {
        tables.put(schema.tableName(), schema);
    }

    /**
     * 全部表结构。
     *
     * @return 表结构列表
     */
    public List<TableSchema> all() {
        return List.copyOf(tables.values());
    }

    /**
     * 按表名取结构。
     *
     * @param tableName 表名
     * @return 表结构，不存在时返回 null
     */
    public TableSchema get(String tableName) {
        return tables.get(tableName);
    }

    /**
     * 表白名单（安全护栏使用）。
     *
     * @return 白名单表名集合
     */
    public Set<String> whitelist() {
        return Set.copyOf(tables.keySet());
    }
}
