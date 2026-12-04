
package com.campus.secondhand.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MerchantBuyerReviewResponse {

    // 评价ID
    private Long id;

    // 订单ID
    private Long orderId;

    // 买家ID
    private Long buyerId;

    // 商家名称
    private String merchantName;

    // 评分
    private Integer rating;

    // 评价内容
    private String content;

    // 评价时间
    private LocalDateTime createTime;
}
