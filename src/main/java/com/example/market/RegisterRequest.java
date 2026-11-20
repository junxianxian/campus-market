package com.example.market;

import jakarta.validation.constraints.NotBlank;

public record RegisterRequest(
        @NotBlank(message = "昵称不能为空") String nickname,
        @NotBlank(message = "手机号不能为空") String phone,
        @NotBlank(message = "密码不能为空") String password
) {
}