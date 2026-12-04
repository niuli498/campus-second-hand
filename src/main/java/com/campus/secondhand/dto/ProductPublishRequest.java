package com.campus.secondhand.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class ProductPublishRequest {

    // 商品名称
    @NotBlank(message = "商品名称不能为空")
    @Size(max = 100, message = "商品名称不能超过100个字符")
    private String productName;

    // 商品分类
    @NotBlank(message = "商品分类不能为空")
    private String category;

    // 商品原价
    @NotNull(message = "商品原价不能为空")
    @DecimalMin(value = "0.01", message = "商品原价必须大于0")
    private BigDecimal originalPrice;

    // 商品售价
    @NotNull(message = "商品售价不能为空")
    @DecimalMin(value = "0.01", message = "商品售价必须大于0")
    private BigDecimal price;

    // 商品尺寸或规格
    private String sizeInfo;

    // 商品描述
    @NotBlank(message = "商品描述不能为空")
    @Size(max = 2000, message = "商品描述不能超过2000个字符")
    private String description;

    // 是否允许议价：1允许，0不允许
    @NotNull(message = "请选择是否允许议价")
    private Integer bargaining;

    // 商品库存
    @NotNull(message = "商品库存不能为空")
    @Min(value = 1, message = "商品库存至少为1")
    private Integer stock;

    // 商品成色
    @NotBlank(message = "请选择商品成色")
    private String conditionLevel;
}
