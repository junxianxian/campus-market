package com.example.market;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoginServiceImplTest {

    private static final String PHONE = "13900000001";
    private static final String RAW_PASSWORD = "123456";
    private static final String HASH = "$2a$10$abcdefghijklmnopqrstuv";

    @Mock private UserMapper userMapper;
    @Mock private TokenStore tokenStore;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private LoginAttemptService loginAttemptService;

    @InjectMocks private LoginServiceImpl loginService;

    private User 已存在的用户() {
        User user = new User();
        user.setId(1);
        user.setPhone(PHONE);
        user.setPassword(HASH);
        return user;
    }

    @Test
    @DisplayName("账号密码都对，返回令牌，清空失败计数")
    void 密码正确返回令牌() {
        when(userMapper.findByPhone(PHONE)).thenReturn(已存在的用户());
        when(passwordEncoder.matches(RAW_PASSWORD, HASH)).thenReturn(true);
        when(tokenStore.issue(1)).thenReturn("fake-token-001");

        String token = loginService.login(PHONE, RAW_PASSWORD);

        assertEquals("fake-token-001", token);
        verify(loginAttemptService).recordSuccess(PHONE);
    }

    @Test
    @DisplayName("密码错了，抛「手机号或密码错误」且记一次失败")
    void 密码错误抛异常() {
        when(userMapper.findByPhone(PHONE)).thenReturn(已存在的用户());
        when(passwordEncoder.matches("wrong", HASH)).thenReturn(false);

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> loginService.login(PHONE, "wrong")
        );

        assertEquals("手机号或密码错误", e.getMessage());
        verify(loginAttemptService).recordFailure(PHONE);
    }

    @Test
    @DisplayName("账号不存在，抛同一句错误，也记一次错误")
    void 账号不存在抛同一句错误() {
        when(userMapper.findByPhone(PHONE)).thenReturn(null);

        IllegalArgumentException e = assertThrows(
                IllegalArgumentException.class,
                () -> loginService.login(PHONE, RAW_PASSWORD)
        );

        assertEquals("手机号或密码错误", e.getMessage());
        verify(loginAttemptService).recordFailure(PHONE);
    }

    @Test
    @DisplayName("已被锁定时直接拒绝，连数据库都不查")
    void 锁定时不查库() {
        when(loginAttemptService.isLocked(PHONE)).thenReturn(true);

        assertThrows(
                TooManyLoginAttemptsException.class,
                () -> loginService.login(PHONE, RAW_PASSWORD)
        );

        verify(userMapper, never()).findByPhone(any());
    }
}