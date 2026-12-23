package com.dong.nl2sql.common;

/**
 * 统一返回体。
 *
 * @param <T> 数据类型
 * @author 董嘉良
 */
public record Result<T>(int code, String message, T data) {

    /** 成功状态码。 */
    public static final int SUCCESS_CODE = 0;

    /**
     * 成功返回。
     *
     * @param data 数据
     * @param <T>  数据类型
     * @return 统一返回体
     */
    public static <T> Result<T> success(T data) {
        return new Result<>(SUCCESS_CODE, "success", data);
    }

    /**
     * 失败返回。
     *
     * @param code    错误码
     * @param message 错误信息
     * @param <T>     数据类型
     * @return 统一返回体
     */
    public static <T> Result<T> fail(int code, String message) {
        return new Result<>(code, message, null);
    }
}
