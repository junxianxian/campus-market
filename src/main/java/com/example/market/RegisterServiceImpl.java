package com.example.market;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class RegisterServiceImpl implements RegisterService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public RegisterServiceImpl(UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Integer register(RegisterRequest request) {
        if (userMapper.findByPhone(request.phone()) != null) {
            throw new IllegalArgumentException("该手机号已注册");
        }
        User user = new User();
        user.setNickname(request.nickname());
        user.setPhone(request.phone());
        user.setPassword(passwordEncoder.encode(request.password()));
        userMapper.insert(user);
        return user.getId();
    }
}