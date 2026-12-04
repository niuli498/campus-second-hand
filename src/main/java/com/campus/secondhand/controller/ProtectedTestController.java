package com.campus.secondhand.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/test")
public class ProtectedTestController {

    @GetMapping("/protected")
    public String protectedTest(HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");

        return "JWT拦截验证成功！当前登录用户ID：" + userId;
    }
}

