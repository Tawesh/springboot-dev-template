package cn.veshu.template.common.api;

import cn.veshu.template.common.exception.ErrorCode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ResultTest {

    @Test
    void okShouldUseSuccessCode() {
        Result<String> result = Result.ok("data");

        assertTrue(result.isSuccess());
        assertEquals(ErrorCode.SUCCESS.getCode(), result.getCode());
        assertEquals("data", result.getData());
    }

    @Test
    void failShouldUseGivenCode() {
        Result<Void> result = Result.fail(ErrorCode.USER_NOT_FOUND);

        assertFalse(result.isSuccess());
        assertEquals(ErrorCode.USER_NOT_FOUND.getCode(), result.getCode());
        assertEquals(ErrorCode.USER_NOT_FOUND.getMessage(), result.getMessage());
    }
}
