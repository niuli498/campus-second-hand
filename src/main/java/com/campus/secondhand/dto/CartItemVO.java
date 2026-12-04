
package com.campus.secondhand.dto;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class CartItemVO {

    private Long id;

    private Long productId;

    private String productName;

    private String category;

    private BigDecimal price;

    private Integer quantity;

    private Integer stock;

    private BigDecimal subtotal;

    private LocalDateTime createTime;
}
