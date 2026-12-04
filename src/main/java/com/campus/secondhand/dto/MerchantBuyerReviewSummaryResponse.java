
package com.campus.secondhand.dto;

import lombok.Data;

import java.util.List;

@Data
public class MerchantBuyerReviewSummaryResponse {

    // 买家ID
    private Long buyerId;

    // 总评价数量
    private Long totalReviews;

    // 好评数量（4星及以上）
    private Long positiveReviews;

    // 买家商家好评率
    private Double positiveRate;

    // 收到的评价列表
    private List<MerchantBuyerReviewResponse> reviews;
}
