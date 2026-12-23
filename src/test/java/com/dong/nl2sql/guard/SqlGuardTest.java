package com.dong.nl2sql.guard;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.dong.nl2sql.common.BizException;
import com.dong.nl2sql.config.Nl2SqlProperties;
import com.dong.nl2sql.schema.SchemaRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * SQL 安全护栏测试：写操作、多语句、注释注入、白名单、LIMIT 强制。
 *
 * @author 董嘉良
 */
class SqlGuardTest {

    private SqlGuard sqlGuard;

    @BeforeEach
    void setUp() {
        Nl2SqlProperties properties = new Nl2SqlProperties(null,
                new Nl2SqlProperties.Pipeline(6, 1, 100));
        sqlGuard = new SqlGuard(new SchemaRegistry(), properties);
    }

    @Test
    @DisplayName("正常 SELECT 放行并补 LIMIT")
    void shouldPassSelectAndAppendLimit() {
        assertEquals("SELECT * FROM orders LIMIT 100", sqlGuard.check("SELECT * FROM orders"));
    }

    @Test
    @DisplayName("超限 LIMIT 被压到上限")
    void shouldCapLimit() {
        assertTrue(sqlGuard.check("SELECT * FROM orders LIMIT 100000").endsWith("LIMIT 100"));
    }

    @Test
    @DisplayName("写操作全部拦截")
    void shouldBlockWrites() {
        assertThrows(BizException.class, () -> sqlGuard.check("DELETE FROM orders"));
        assertThrows(BizException.class, () -> sqlGuard.check("UPDATE users SET city = 'x'"));
        assertThrows(BizException.class, () -> sqlGuard.check("DROP TABLE orders"));
    }

    @Test
    @DisplayName("多语句与注释注入拦截")
    void shouldBlockMultiStatementAndComment() {
        assertThrows(BizException.class,
                () -> sqlGuard.check("SELECT * FROM orders; DROP TABLE orders"));
        assertThrows(BizException.class,
                () -> sqlGuard.check("SELECT * FROM orders -- comment"));
    }

    @Test
    @DisplayName("LIMIT offset,count 形式同样压上限，反引号表名可识别")
    void shouldCapLimitWithOffsetAndBackticks() {
        assertTrue(sqlGuard.check("SELECT * FROM `orders` LIMIT 0, 100000")
                .endsWith("LIMIT 0, 100"));
    }

    @Test
    @DisplayName("白名单外表拦截")
    void shouldBlockNonWhitelistTable() {
        assertThrows(BizException.class, () -> sqlGuard.check("SELECT * FROM sys_user"));
    }
}
