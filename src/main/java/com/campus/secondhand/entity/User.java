package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("users")
public class User {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String username;
    private String phone;
    private String email;
    private String city;
    private String gender;
    private String password;
    private String bankAccount;

    private String role;
    private String auditStatus;
    private String businessLicenseUrl;
    private String idCardUrl;
    private Integer merchantLevel;
    private Integer status;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
