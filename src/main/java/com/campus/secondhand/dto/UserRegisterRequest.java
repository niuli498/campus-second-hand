
package com.campus.secondhand.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class UserRegisterRequest {

    @NotBlank(message = "用户名不能为空")
    @Size(min = 2, max = 20, message = "用户名长度为2到20位")
    private String username;

    @NotBlank(message = "手机号不能为空")
    @Pattern(
            regexp = "^1[3-9]\\d{9}$",
            message = "手机号格式不正确"
    )
    private String phone;

    @NotBlank(message = "密码不能为空")
    @Size(min = 6, max = 20, message = "密码长度为6到20位")
    private String password;

    private String email;

    private String city;

    private String gender;

    // 银行账号：填写时必须为16位数字
    @Pattern(
            regexp = "^$|^\\d{16}$",
            message = "银行账号必须为16位数字"
    )
    private String bankAccount;

    // 图片验证码唯一标识
    @NotBlank(message = "验证码标识不能为空")
    private String captchaId;

    // 用户输入的图片验证码
    @NotBlank(message = "图片验证码不能为空")
    @Size(min = 4, max = 6, message = "验证码长度不正确")
    private String captchaCode;
}
