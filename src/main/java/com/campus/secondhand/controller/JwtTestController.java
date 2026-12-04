package com.campus.secondhand.controller;

import com.campus.secondhand.util.JwtUtil;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/test/jwt")
public class JwtTestController {

    // 测试JWT令牌是否有效
    @GetMapping("/validate")
    public String validateToken(
            @RequestHeader(value = "Authorization", required = false) String authorization) {

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return "未提供有效的JWT令牌！";
        }

        String token = authorization.substring(7);

        if (JwtUtil.validateToken(token)) {
            Long userId = JwtUtil.getUserId(token);
            return "JWT验证成功！当前用户ID：" + userId;
        }

        return "JWT令牌无效或已过期！";
    }
}

