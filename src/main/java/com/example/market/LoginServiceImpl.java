package com.example.market;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class LoginServiceImpl implements LoginService {

    private final UserMapper userMapper;
    private final TokenStore tokenStore;
    private final PasswordEncoder passwordEncoder;

    public LoginServiceImpl(UserMapper userMapper, TokenStore tokenStore, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.tokenStore = tokenStore;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public String login(String phone, String password) {
        User user = userMapper.findByPhone(phone);
        if (user == null || !passwordEncoder.matches(password, user.getPassword())) {
            throw new IllegalArgumentException("手机号或密码错误");
        }
        return tokenStore.issue(user.getId());
    }
}