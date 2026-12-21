package cn.veshu.template.common.exception;

import lombok.Getter;

import java.io.Serial;

/**
 * 业务异常。Service 层校验失败时抛出，由全局异常处理器转换为统一响应。
 */
@Getter
public class BizException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int code;

    public BizException(ErrorCode errorCode) {
        super(errorCode.getMessage());
        this.code = errorCode.getCode();
    }

    public BizException(ErrorCode errorCode, String message) {
        super(message);
        this.code = errorCode.getCode();
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public BizException(String message) {
        super(message);
        this.code = ErrorCode.BAD_REQUEST.getCode();
    }
}
