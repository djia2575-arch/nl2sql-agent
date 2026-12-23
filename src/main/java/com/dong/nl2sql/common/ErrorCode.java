package com.dong.nl2sql.common;

/**
 * 错误码常量，禁止魔法值散落在代码中。
 *
 * @author 董嘉良
 */
public final class ErrorCode {

    /** 参数不合法。 */
    public static final int PARAM_INVALID = 40001;
    /** SQL 被安全护栏拦截。 */
    public static final int SQL_BLOCKED = 40002;
    /** SQL 执行失败。 */
    public static final int SQL_EXEC_FAILED = 50001;
    /** 大模型调用失败。 */
    public static final int LLM_FAILED = 50002;

    private ErrorCode() {
    }
}
