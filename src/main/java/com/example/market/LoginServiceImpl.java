package com.example.market;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginServiceImpl implements LoginService {

    private final UserMapper userMapper;
    private final TokenStore tokenStore;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    public LoginServiceImpl(UserMapper userMapper, TokenStore tokenStore, PasswordEncoder passwordEncoder, LoginAttemptService loginAttemptService) {
        this.userMapper = userMapper;
        this.tokenStore = tokenStore;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
    }

    @Override
    public String login(String phone, String password) {

        if (loginAttemptService.isLocked(phone)) {
            throw new TooManyLoginAttemptsException("登录失败次数过多，请 15 分钟后再试");
        }

        User user = userMapper.findByPhone(phone);

        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            loginAttemptService.recordFailure(phone);
            throw new IllegalArgumentException("手机号或密码错误");
        }
        loginAttemptService.recordSuccess(phone);
        return tokenStore.issue(user.getId());
    }
}