
package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("merchant_reviews")
public class MerchantReview {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long orderId;

    private Long buyerId;

    private Long merchantId;

    private Integer rating;

    private String content;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}

