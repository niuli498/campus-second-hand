
package com.campus.secondhand.service;

import com.campus.secondhand.entity.VerificationCode;
import com.campus.secondhand.mapper.VerificationCodeMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class CaptchaService {

    private final VerificationCodeMapper verificationCodeMapper;

    private final SecureRandom random = new SecureRandom();

    private static final String CHARACTERS =
            "23456789ABCDEFGHJKLMNPQRSTUVWXYZ";

    public CaptchaService(VerificationCodeMapper verificationCodeMapper) {
        this.verificationCodeMapper = verificationCodeMapper;
    }

    /**
     * 生成图片验证码
     */
    @Transactional
    public Map<String, Object> generateCaptcha() {

        // 清理过期或已使用的图片验证码
        LocalDateTime now = LocalDateTime.now();

        VerificationCode cleanup = new VerificationCode();
        // 通过 Wrapper 执行删除
        verificationCodeMapper.delete(
                new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<VerificationCode>()
                        .eq("purpose", "IMAGE_CAPTCHA")
                        .and(wrapper -> wrapper
                                .lt("expire_time", now)
                                .or()
                                .eq("is_used", 1))
        );

        // 生成4位随机验证码
        StringBuilder codeBuilder = new StringBuilder();

        for (int i = 0; i < 4; i++) {
            codeBuilder.append(
                    CHARACTERS.charAt(
                            random.nextInt(CHARACTERS.length())
                    )
            );
        }

        String code = codeBuilder.toString();

        // 生成唯一标识
        String captchaId = UUID.randomUUID().toString().replace("-", "");

        // 创建验证码图片
        BufferedImage image = new BufferedImage(
                140,
                50,
                BufferedImage.TYPE_INT_RGB
        );

        Graphics2D graphics = image.createGraphics();

        graphics.setColor(Color.WHITE);
        graphics.fillRect(0, 0, 140, 50);

        // 绘制干扰线
        for (int i = 0; i < 8; i++) {
            graphics.setColor(new Color(
                    random.nextInt(200),
                    random.nextInt(200),
                    random.nextInt(200)
            ));

            graphics.drawLine(
                    random.nextInt(140),
                    random.nextInt(50),
                    random.nextInt(140),
                    random.nextInt(50)
            );
        }

        // 绘制随机字符
        graphics.setFont(new Font("Arial", Font.BOLD, 30));

        for (int i = 0; i < code.length(); i++) {

            graphics.setColor(new Color(
                    random.nextInt(120),
                    random.nextInt(120),
                    random.nextInt(120)
            ));

            graphics.drawString(
                    String.valueOf(code.charAt(i)),
                    15 + i * 30,
                    35 + random.nextInt(8)
            );
        }

        graphics.dispose();

        // 图片转Base64
        String base64Image;

        try (ByteArrayOutputStream outputStream =
                     new ByteArrayOutputStream()) {

            ImageIO.write(image, "png", outputStream);

            base64Image = "data:image/png;base64,"
                    + Base64.getEncoder().encodeToString(
                    outputStream.toByteArray()
            );

        } catch (Exception e) {
            throw new RuntimeException("验证码图片生成失败", e);
        }

        // 保存到数据库
        VerificationCode verificationCode = new VerificationCode();

        verificationCode.setPhone(null);
        verificationCode.setCode(code);
        verificationCode.setPurpose("IMAGE_CAPTCHA");
        verificationCode.setCaptchaId(captchaId);
        verificationCode.setExpireTime(now.plusMinutes(5));
        verificationCode.setUsed(0);
        verificationCode.setCreateTime(now);

        verificationCodeMapper.insert(verificationCode);

        // 返回前端
        Map<String, Object> result = new HashMap<>();

        result.put("captchaId", captchaId);
        result.put("image", base64Image);
        result.put("expireSeconds", 300);

        return result;
    }

    /**
     * 校验图片验证码
     */
    @Transactional
    public boolean verifyCaptcha(String captchaId, String captchaCode) {

        if (captchaId == null || captchaId.trim().isEmpty()
                || captchaCode == null || captchaCode.trim().isEmpty()) {
            return false;
        }

        VerificationCode verificationCode =
                verificationCodeMapper.selectOne(
                        new com.baomidou.mybatisplus.core.conditions.query.QueryWrapper<VerificationCode>()
                                .eq("captcha_id", captchaId)
                                .eq("purpose", "IMAGE_CAPTCHA")
                                .eq("is_used", 0)
                                .last("LIMIT 1")
                );

        if (verificationCode == null) {
            return false;
        }

        // 检查是否过期
        if (verificationCode.getExpireTime()
                .isBefore(LocalDateTime.now())) {
            verificationCode.setUsed(1);
            verificationCodeMapper.updateById(verificationCode);
            return false;
        }

        // 验证码不区分大小写
        if (!verificationCode.getCode().equalsIgnoreCase(
                captchaCode.trim())) {
            return false;
        }

        // 验证成功后立即失效
        verificationCode.setUsed(1);
        verificationCodeMapper.updateById(verificationCode);

        return true;
    }
}

