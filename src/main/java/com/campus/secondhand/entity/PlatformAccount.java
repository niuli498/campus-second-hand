
package com.campus.secondhand.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("platform_accounts")
public class PlatformAccount {

    @TableId
    private Long id;

    private BigDecimal escrowBalance;

    private BigDecimal totalFeeIncome;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
