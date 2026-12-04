
package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;
import com.baomidou.mybatisplus.core.enums.SqlKeyword;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@TableName("products")
public class Product {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long sellerId;
    private String productName;
    private String category;

    private BigDecimal originalPrice;
    private BigDecimal price;

    private String sizeInfo;
    private String description;
    private Integer bargaining;
    private Integer stock;

    private String conditionLevel;
    private String auditStatus;
    private String productStatus;

    private Integer salesVolume;

    private LocalDateTime createTime;
    private LocalDateTime updateTime;

    // 商品图片地址列表，仅用于接口返回，不对应数据库字段
    @TableField(exist = false)
    private List<String> images;
}
