
package com.campus.secondhand.dto;

import com.campus.secondhand.entity.Product;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class MerchantShopResponse {

    // 商家基本信息
    private Long merchantId;
    private String merchantName;
    private String city;
    private Integer merchantLevel;

    // 店铺在售商品
    private Long totalProducts;
    private List<Product> products;

    // 商家服务评价统计及详情
    private MerchantReviewSummaryResponse reviewSummary;

    // 店铺内每件商品的购买者评价
    // Map 的 key 为商品 ID，value 为该商品的评价统计及详情
    private Map<Long, ProductReviewSummaryResponse> productReviewSummaries;
}
