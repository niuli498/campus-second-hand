
package com.campus.secondhand.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
public class ProductDetailResponse {

    // 商品信息
    private Long id;
    private String productName;
    private String category;
    private BigDecimal originalPrice;
    private BigDecimal price;
    private String sizeInfo;
    private String description;
    private Integer bargaining;
    private Integer stock;
    private String conditionLevel;
    private Integer salesVolume;
    private List<String> images;
    private LocalDateTime createTime;

    // 商家公开信息
    private Long sellerId;
    private String sellerName;
    private String sellerCity;
    private Integer merchantLevel;
}
