package com.dong.nl2sql.rag;

/**
 * 知识库文档：业务术语、表结构说明、历史问答对统一建模。
 *
 * @param id      文档编号
 * @param type    类型：TERM 术语 / SCHEMA 表结构 / QA 历史问答
 * @param content 文档内容
 * @param table   关联表名（无关联时为空串）
 * @author 董嘉良
 */
public record KnowledgeDoc(String id, String type, String content, String table) {
}
