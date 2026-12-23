package com.dong.nl2sql.dao;

import java.util.List;
import java.util.Map;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * 查询 DAO：只执行护栏放行后的只读 SQL，设置查询超时防慢 SQL 拖垮连接池。
 *
 * @author 董嘉良
 */
@Repository
public class QueryDao {

    /** 查询超时秒数。 */
    private static final int QUERY_TIMEOUT_SECONDS = 10;

    private final JdbcTemplate jdbcTemplate;

    /**
     * 构造器注入。
     *
     * @param jdbcTemplate JDBC 模板（绑定路由数据源）
     */
    public QueryDao(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
        this.jdbcTemplate.setQueryTimeout(QUERY_TIMEOUT_SECONDS);
    }

    /**
     * 执行只读查询。
     *
     * @param sql 已通过护栏校验的 SQL
     * @return 结果行（列名 -> 值）
     */
    public List<Map<String, Object>> query(String sql) {
        return jdbcTemplate.queryForList(sql);
    }
}
