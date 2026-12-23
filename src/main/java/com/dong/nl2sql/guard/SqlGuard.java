package com.dong.nl2sql.guard;

import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.dong.nl2sql.common.BizException;
import com.dong.nl2sql.common.ErrorCode;
import com.dong.nl2sql.config.Nl2SqlProperties;
import com.dong.nl2sql.schema.SchemaRegistry;
import org.springframework.stereotype.Component;

/**
 * SQL 安全护栏：生成与执行分离，执行前强制校验。
 * 只放行单条 SELECT，拦截 DDL/DML、多语句、注释注入与白名单外表，
 * 并强制 LIMIT，防 Prompt 注入诱导越权查询与全表扫描。
 *
 * @author 董嘉良
 */
@Component
public class SqlGuard {

    /** 写操作与危险关键字。 */
    private static final Pattern FORBIDDEN = Pattern.compile(
            "\\b(insert|update|delete|drop|alter|truncate|create|grant|revoke|replace|merge|call|exec)\\b",
            Pattern.CASE_INSENSITIVE);
    /** 注释符号，防注释截断注入。 */
    private static final Pattern COMMENT = Pattern.compile("(--|/\\*|#)");
    /** FROM/JOIN 后的表名。 */
    private static final Pattern TABLE_PATTERN = Pattern.compile(
            "\\b(?:from|join)\\s+([a-zA-Z_][a-zA-Z0-9_]*)", Pattern.CASE_INSENSITIVE);
    /** 已有 LIMIT。 */
    private static final Pattern LIMIT_PATTERN = Pattern.compile(
            "\\blimit\\s+(?:(\\d+)\\s*,\\s*)?(\\d+)", Pattern.CASE_INSENSITIVE);

    private final SchemaRegistry schemaRegistry;
    private final Nl2SqlProperties properties;

    /**
     * 构造器注入。
     *
     * @param schemaRegistry Schema 注册表（提供表白名单）
     * @param properties     配置
     */
    public SqlGuard(SchemaRegistry schemaRegistry, Nl2SqlProperties properties) {
        this.schemaRegistry = schemaRegistry;
        this.properties = properties;
    }

    /**
     * 校验并规范化 SQL。
     *
     * @param sql 待校验 SQL
     * @return 可安全执行的 SQL
     */
    public String check(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new BizException(ErrorCode.SQL_BLOCKED, "SQL 为空");
        }
        String normalized = sql.trim().replace("`", "");
        if (normalized.endsWith(";")) {
            normalized = normalized.substring(0, normalized.length() - 1).trim();
        }
        if (normalized.contains(";")) {
            throw new BizException(ErrorCode.SQL_BLOCKED, "拦截：不允许多语句");
        }
        if (COMMENT.matcher(normalized).find()) {
            throw new BizException(ErrorCode.SQL_BLOCKED, "拦截：SQL 中不允许注释");
        }
        if (!normalized.toLowerCase().startsWith("select")) {
            throw new BizException(ErrorCode.SQL_BLOCKED, "拦截：仅允许 SELECT 查询");
        }
        if (FORBIDDEN.matcher(normalized).find()) {
            throw new BizException(ErrorCode.SQL_BLOCKED, "拦截：包含写操作关键字");
        }
        checkWhitelist(normalized);
        return enforceLimit(normalized);
    }

    private void checkWhitelist(String sql) {
        Set<String> whitelist = schemaRegistry.whitelist();
        Matcher matcher = TABLE_PATTERN.matcher(sql);
        boolean found = false;
        while (matcher.find()) {
            found = true;
            String table = matcher.group(1).toLowerCase();
            if (!whitelist.contains(table)) {
                throw new BizException(ErrorCode.SQL_BLOCKED, "拦截：表 " + table + " 不在白名单内");
            }
        }
        if (!found) {
            throw new BizException(ErrorCode.SQL_BLOCKED, "拦截：未识别到查询表");
        }
    }

    private String enforceLimit(String sql) {
        int maxLimit = properties.pipeline().defaultLimit();
        Matcher matcher = LIMIT_PATTERN.matcher(sql);
        if (!matcher.find()) {
            return sql + " LIMIT " + maxLimit;
        }
        int limit = Integer.parseInt(matcher.group(2));
        if (limit > maxLimit) {
            String offset = matcher.group(1) == null ? "" : matcher.group(1) + ", ";
            return matcher.replaceFirst("LIMIT " + offset + maxLimit);
        }
        return sql;
    }
}
