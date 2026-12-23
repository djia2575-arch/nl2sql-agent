package com.dong.nl2sql.dao;

/**
 * 数据源上下文：ThreadLocal 保存当前租户/数据源标识，
 * 用完必须 clear，防线程池复用导致串租户。
 *
 * @author 董嘉良
 */
public final class DataSourceContext {

    private static final ThreadLocal<String> HOLDER = new ThreadLocal<>();

    private DataSourceContext() {
    }

    /**
     * 设置当前数据源。
     *
     * @param key 数据源标识
     */
    public static void set(String key) {
        HOLDER.set(key);
    }

    /**
     * 获取当前数据源。
     *
     * @return 数据源标识，未设置时返回 null
     */
    public static String get() {
        return HOLDER.get();
    }

    /**
     * 清除上下文，必须在 finally 中调用。
     */
    public static void clear() {
        HOLDER.remove();
    }
}
