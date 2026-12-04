
package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("orders")
public class Order {

    @TableId(type = IdType.AUTO)
    private Long id;

    // 订单编号
    private String orderNo;

    // 买家ID
    private Long buyerId;

    // 卖家ID
    private Long sellerId;

    // 订单总金额
    private BigDecimal totalAmount;

    // 订单状态
    private String orderStatus;

    // 交易地点
    private String meetingPlace;

    // 约定交易时间
    private LocalDateTime meetingTime;

    // 卖家接单时间
    private LocalDateTime acceptedTime;

    // 收货时间
    private LocalDateTime receivedTime;

    // 创建时间
    private LocalDateTime createTime;

    // 更新时间
    private LocalDateTime updateTime;
}
