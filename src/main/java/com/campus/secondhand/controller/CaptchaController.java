
package com.campus.secondhand.controller;

import com.campus.secondhand.service.CaptchaService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class CaptchaController {

    private final CaptchaService captchaService;

    public CaptchaController(CaptchaService captchaService) {
        this.captchaService = captchaService;
    }

    /**
     * 获取随机图片验证码
     */
    @GetMapping("/captcha")
    public Map<String, Object> getCaptcha() {
        return captchaService.generateCaptcha();
    }
}

