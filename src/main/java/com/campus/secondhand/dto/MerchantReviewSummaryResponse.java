
package com.campus.secondhand.dto;

import lombok.Data;

import java.util.List;

@Data
public class MerchantReviewSummaryResponse {

    // 商家ID
    private Long merchantId;

    // 总评价数量
    private Long totalReviews;

    // 好评数量（4星及以上）
    private Long positiveReviews;

    // 好评率
    private Double positiveRate;

    // 各条评价
    private List<MerchantReviewResponse> reviews;
}

