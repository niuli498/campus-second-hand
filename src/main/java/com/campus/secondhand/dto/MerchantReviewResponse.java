
package com.campus.secondhand.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class MerchantReviewResponse {

    private Long id;

    private Long orderId;

    private Long merchantId;

    private String buyerName;

    private Integer rating;

    private String content;

    private LocalDateTime createTime;
}

