
package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("order_funds")
public class OrderFund {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long buyerId;

    private Long sellerId;

    // 订单原始金额
    private BigDecimal grossAmount;

    // 本订单使用的积分
    private Integer pointsUsed;

    // 积分抵扣金额
    private BigDecimal discountAmount;

    // 买家实际支付金额
    private BigDecimal payAmount;

    // 商家手续费率
    private BigDecimal feeRate;

    // 手续费金额
    private BigDecimal feeAmount;

    // 商家实际收入
    private BigDecimal sellerAmount;

    private String fundStatus;

    private LocalDateTime heldTime;

    private LocalDateTime settledTime;
}
