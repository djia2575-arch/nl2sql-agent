package com.dong.nl2sql.schema;

import java.util.List;

/**
 * 数据表结构元数据，用于 Schema 裁剪与 Prompt 构造。
 *
 * @param tableName 表名
 * @param comment   表注释
 * @param columns   列定义（列名 + 类型 + 注释）
 * @param terms     业务术语别名，用于召回匹配
 * @author 董嘉良
 */
public record TableSchema(String tableName, String comment, List<String> columns, List<String> terms) {

    /**
     * 渲染为 Prompt 中的建表语句片段。
     *
     * @return DDL 文本
     */
    public String toDdl() {
        return "CREATE TABLE " + tableName + " ( -- " + comment + "\n  "
                + String.join(",\n  ", columns) + "\n);";
    }
}
