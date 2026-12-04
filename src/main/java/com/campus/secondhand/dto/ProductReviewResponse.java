
package com.campus.secondhand.dto;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class ProductReviewResponse {

    // 评价 ID
    private Long id;

    // 评价者昵称
    private String reviewerName;

    // 商品评分
    private Integer rating;

    // 评价内容
    private String content;

    // 评价时间
    private LocalDateTime createTime;
}
