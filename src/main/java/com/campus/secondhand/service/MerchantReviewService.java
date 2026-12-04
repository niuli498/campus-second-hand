
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.dto.MerchantReviewRequest;
import com.campus.secondhand.dto.MerchantReviewResponse;
import com.campus.secondhand.dto.MerchantReviewSummaryResponse;
import com.campus.secondhand.entity.MerchantReview;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.MerchantReviewMapper;
import com.campus.secondhand.mapper.OrderMapper;
import com.campus.secondhand.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class MerchantReviewService {

    private final OrderMapper orderMapper;
    private final MerchantReviewMapper merchantReviewMapper;
    private final UserMapper userMapper;

    public MerchantReviewService(
            OrderMapper orderMapper,
            MerchantReviewMapper merchantReviewMapper,
            UserMapper userMapper) {
        this.orderMapper = orderMapper;
        this.merchantReviewMapper = merchantReviewMapper;
        this.userMapper = userMapper;
    }

    /**
     * 买家提交商家服务评价
     */
    @Transactional
    public String submitReview(
            Long buyerId,
            Long orderId,
            MerchantReviewRequest request) {

        // 查询订单
        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new RuntimeException("订单不存在");
        }

        // 检查订单是否属于当前买家
        if (!buyerId.equals(order.getBuyerId())) {
            throw new RuntimeException("只能评价自己的订单");
        }

        // 只有已完成订单才能评价
        if (!"COMPLETED".equals(order.getOrderStatus())) {
            throw new RuntimeException("只有已完成的订单才能评价商家");
        }

        // 检查是否已经评价过
        QueryWrapper<MerchantReview> wrapper = new QueryWrapper<>();
        wrapper.eq("order_id", orderId);
        wrapper.eq("buyer_id", buyerId);

        Long count = merchantReviewMapper.selectCount(wrapper);

        if (count != null && count > 0) {
            throw new RuntimeException("该订单已经评价过商家");
        }

        // 创建评价记录
        MerchantReview review = new MerchantReview();
        review.setOrderId(orderId);
        review.setBuyerId(buyerId);
        review.setMerchantId(order.getSellerId());
        review.setRating(request.getRating());
        review.setContent(request.getContent());
        review.setCreateTime(LocalDateTime.now());
        review.setUpdateTime(LocalDateTime.now());

        merchantReviewMapper.insert(review);

        return "商家服务评价成功";
    }

    /**
     * 查询商家的评价及统计信息
     */
    public MerchantReviewSummaryResponse getMerchantReviews(Long merchantId) {

        QueryWrapper<MerchantReview> wrapper = new QueryWrapper<>();
        wrapper.eq("merchant_id", merchantId);
        wrapper.orderByDesc("create_time");

        List<MerchantReview> reviewList =
                merchantReviewMapper.selectList(wrapper);

        long totalReviews = reviewList.size();

        long positiveReviews = reviewList.stream()
                .filter(review -> review.getRating() != null
                        && review.getRating() >= 4)
                .count();

        double positiveRate = totalReviews == 0
                ? 0.0
                : BigDecimal.valueOf(positiveReviews)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(totalReviews), 2,
                        RoundingMode.HALF_UP)
                .doubleValue();

        List<MerchantReviewResponse> responses = new ArrayList<>();

        for (MerchantReview review : reviewList) {

            MerchantReviewResponse response =
                    new MerchantReviewResponse();

            response.setId(review.getId());
            response.setOrderId(review.getOrderId());
            response.setMerchantId(review.getMerchantId());
            response.setRating(review.getRating());
            response.setContent(review.getContent());
            response.setCreateTime(review.getCreateTime());

            User buyer = userMapper.selectById(review.getBuyerId());

            response.setBuyerName(
                    buyer == null ? "匿名用户" : buyer.getUsername()
            );

            responses.add(response);
        }

        MerchantReviewSummaryResponse summary =
                new MerchantReviewSummaryResponse();

        summary.setMerchantId(merchantId);
        summary.setTotalReviews(totalReviews);
        summary.setPositiveReviews(positiveReviews);
        summary.setPositiveRate(positiveRate);
        summary.setReviews(responses);

        return summary;
    }
}

