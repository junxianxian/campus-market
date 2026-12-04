package com.example.market;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LoginAttemptServiceTest {

    private static final String PHONE = "13900000001";
    private static final String OTHER = "13900000002";

    private LoginAttemptService service;

    @BeforeEach
    void setUp() {
        service = new LoginAttemptService();
    }

    @Test
    @DisplayName("没人失败过时，账号没有被锁")
    void 默认不锁定() {
        assertFalse(service.isLocked(PHONE));
    }

    @Test
    @DisplayName("失败 4 次还不锁，第 5 次才锁")
    void 第五次失败才锁定() {
        for (int i = 1; i <= 4; i++) {
            service.recordFailure(PHONE);
        }
        assertFalse(service.isLocked(PHONE), "第 4 次失败后不该锁");

        service.recordFailure(PHONE);
        assertTrue(service.isLocked(PHONE), "第 5 次失败后应该锁");
    }

    @Test
    @DisplayName("登录成功会清零，之前攒的失败次数作废")
    void 成功后清零() {
        for (int i = 1; i <= 4; i++) {
            service.recordFailure(PHONE);
        }
        service.recordSuccess(PHONE);

        for (int i = 1; i <= 4; i++) {
            service.recordFailure(PHONE);
        }
        assertFalse(service.isLocked(PHONE), "清零后重新数 4 次，不该锁");
    }

    @Test
    @DisplayName("两个手机号的失败次数互不干扰")
    void 按手机号隔离() {
        service.recordFailure(PHONE);
        service.recordFailure(PHONE);
        service.recordFailure(OTHER);
        service.recordFailure(PHONE);
        service.recordFailure(PHONE);

        assertFalse(service.isLocked(PHONE), "PHONE 才 4 次");
        assertFalse(service.isLocked(OTHER), "OTHER 才 1 次");
    }
}