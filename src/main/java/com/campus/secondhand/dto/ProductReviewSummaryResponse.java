
package com.campus.secondhand.dto;

import lombok.Data;

import java.util.List;

@Data
public class ProductReviewSummaryResponse {

    // 商品 ID
    private Long productId;

    // 评价总数
    private Long totalReviews;

    // 好评数量（4星及以上）
    private Long positiveReviews;

    // 好评率（百分比）
    private Double positiveRate;

    // 商品评价列表
    private List<ProductReviewResponse> reviews;
}
