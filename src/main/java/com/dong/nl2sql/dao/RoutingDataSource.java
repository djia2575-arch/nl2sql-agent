package com.dong.nl2sql.dao;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

/**
 * 多数据源路由：按 {@link DataSourceContext} 选择数据源，
 * 生产环境按租户路由到各自的 MySQL/PostgreSQL，防串租户。
 *
 * @author 董嘉良
 */
public class RoutingDataSource extends AbstractRoutingDataSource {

    @Override
    protected Object determineCurrentLookupKey() {
        return DataSourceContext.get();
    }
}
