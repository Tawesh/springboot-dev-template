package cn.veshu.template.common.exception;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 全局错误码。业务错误码建议按模块分段，例如用户模块使用 10xx。
 */
@Getter
@RequiredArgsConstructor
public enum ErrorCode {

    SUCCESS(0, "操作成功"),

    BAD_REQUEST(400, "请求参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "没有操作权限"),
    NOT_FOUND(404, "资源不存在"),
    METHOD_NOT_ALLOWED(405, "请求方法不支持"),
    CONFLICT(409, "数据冲突"),
    INTERNAL_ERROR(500, "系统繁忙，请稍后重试"),

    USERNAME_OR_PASSWORD_ERROR(1001, "用户名或密码错误"),
    USER_DISABLED(1002, "账号已被禁用"),
    USERNAME_EXISTS(1003, "用户名已存在"),
    USER_NOT_FOUND(1004, "用户不存在"),
    ROLE_NOT_FOUND(1005, "角色不存在或已禁用"),
    CURRENT_USER_OPERATION_FORBIDDEN(1006, "不能对当前登录用户执行该操作"),

    MAIL_DISABLED(2001, "邮件服务未启用"),
    MAIL_NOT_CONFIGURED(2002, "邮件服务未配置发件账号"),
    MAIL_TEMPLATE_RENDER_ERROR(2003, "邮件模板渲染失败"),
    MAIL_SEND_FAILED(2004, "邮件发送失败，请稍后重试"),

    TENANT_NOT_FOUND(3001, "租户不存在"),
    TENANT_DISABLED(3002, "租户已禁用"),
    TENANT_CODE_EXISTS(3003, "租户编码已存在"),
    TENANT_OPERATION_FORBIDDEN(3004, "内置默认租户不允许该操作"),

    FILE_SERVICE_DISABLED(4001, "文件服务未启用"),
    FILE_EMPTY(4002, "上传文件不能为空"),
    FILE_NOT_FOUND(4003, "文件不存在"),
    FILE_UPLOAD_FAILED(4004, "文件上传失败，请稍后重试"),
    FILE_DELETE_FORBIDDEN(4005, "无权删除该文件");

    private final int code;
    private final String message;
}
