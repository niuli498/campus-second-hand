
package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("verification_codes")
public class VerificationCode {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String phone;

    private String code;

    private String purpose;

    private LocalDateTime expireTime;

    @TableField("is_used")
    private Integer used;

    private LocalDateTime createTime;

    private String captchaId;
}
