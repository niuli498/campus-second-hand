package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("return_requests")
public class ReturnRequest {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long orderItemId;

    private Long buyerId;

    private Long sellerId;

    private String reason;

    private String description;

    private String status;

    private BigDecimal refundAmount;

    private LocalDateTime applyTime;

    private LocalDateTime auditTime;

    private Long auditorId;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}