package cn.veshu.template.common.enums;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/**
 * 通用启用/禁用状态。
 */
@Getter
@RequiredArgsConstructor
public enum CommonStatus {

    DISABLED(0, "禁用"),
    ENABLED(1, "启用");

    private final int code;
    private final String label;

    public static boolean isValid(Integer code) {
        if (code == null) {
            return false;
        }
        for (CommonStatus status : values()) {
            if (status.code == code) {
                return true;
            }
        }
        return false;
    }

    public static CommonStatus of(Integer code) {
        for (CommonStatus status : values()) {
            if (status.code == code) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知状态: " + code);
    }
}
