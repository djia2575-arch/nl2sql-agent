package com.dong.nl2sql.common;

/**
 * 业务异常，携带错误码，由全局异常处理器统一转换为 {@link Result}。
 *
 * @author 董嘉良
 */
public class BizException extends RuntimeException {

    private final int code;

    /**
     * 构造业务异常。
     *
     * @param code    错误码
     * @param message 错误信息
     */
    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    /**
     * 获取错误码。
     *
     * @return 错误码
     */
    public int getCode() {
        return code;
    }
}
