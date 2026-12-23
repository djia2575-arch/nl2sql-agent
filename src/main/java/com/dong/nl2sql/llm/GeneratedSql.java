package com.dong.nl2sql.llm;

/**
 * 结构化输出：SQL 与选表理由分离，理由用于可观测与人工复核。
 *
 * @param sql    生成的 SQL
 * @param reason 选表与生成理由
 * @author 董嘉良
 */
public record GeneratedSql(String sql, String reason) {
}
