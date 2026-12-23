package com.dong.nl2sql.dao;

import jakarta.annotation.PostConstruct;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 演示库初始化：建表并写入示例数据，开箱即可提问验证。
 *
 * @author 董嘉良
 */
@Component
public class DemoDataInitializer {

    private final JdbcTemplate jdbcTemplate;

    /**
     * 构造器注入。
     *
     * @param jdbcTemplate JDBC 模板
     */
    public DemoDataInitializer(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * 建表与种子数据（幂等：先删后建）。
     */
    @PostConstruct
    public void init() {
        jdbcTemplate.execute("DROP TABLE IF EXISTS orders");
        jdbcTemplate.execute("DROP TABLE IF EXISTS users");
        jdbcTemplate.execute("DROP TABLE IF EXISTS products");
        jdbcTemplate.execute("CREATE TABLE users (id BIGINT PRIMARY KEY, name VARCHAR(64), "
                + "city VARCHAR(64), created_at TIMESTAMP)");
        jdbcTemplate.execute("CREATE TABLE orders (id BIGINT PRIMARY KEY, user_id BIGINT, "
                + "amount DECIMAL(12,2), status VARCHAR(32), created_at TIMESTAMP)");
        jdbcTemplate.execute("CREATE TABLE products (id BIGINT PRIMARY KEY, name VARCHAR(128), "
                + "category VARCHAR(64), price DECIMAL(12,2))");
        jdbcTemplate.update("INSERT INTO users VALUES (1,'张三','深圳',CURRENT_TIMESTAMP),"
                + "(2,'李四','广州',CURRENT_TIMESTAMP),(3,'王五','深圳',CURRENT_TIMESTAMP),"
                + "(4,'赵六','厦门',CURRENT_TIMESTAMP)");
        jdbcTemplate.update("INSERT INTO orders VALUES (1,1,1200,'已完成',CURRENT_TIMESTAMP),"
                + "(2,2,800,'已完成',CURRENT_TIMESTAMP),(3,3,3000,'待支付',CURRENT_TIMESTAMP),"
                + "(4,4,1500,'已完成',CURRENT_TIMESTAMP),(5,1,600,'已完成',CURRENT_TIMESTAMP)");
        jdbcTemplate.update("INSERT INTO products VALUES (1,'键盘','外设',299),(2,'鼠标','外设',159),"
                + "(3,'显示器','显示',1299),(4,'耳机','音频',499)");
    }
}
