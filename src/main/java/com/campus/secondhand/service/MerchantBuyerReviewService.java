
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.dto.MerchantBuyerReviewRequest;
import com.campus.secondhand.dto.MerchantBuyerReviewResponse;
import com.campus.secondhand.dto.MerchantBuyerReviewSummaryResponse;
import com.campus.secondhand.entity.MerchantBuyerReview;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.MerchantBuyerReviewMapper;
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
public class MerchantBuyerReviewService {

    private final OrderMapper orderMapper;
    private final MerchantBuyerReviewMapper reviewMapper;
    private final UserMapper userMapper;

    public MerchantBuyerReviewService(
            OrderMapper orderMapper,
            MerchantBuyerReviewMapper reviewMapper,
            UserMapper userMapper) {
        this.orderMapper = orderMapper;
        this.reviewMapper = reviewMapper;
        this.userMapper = userMapper;
    }

    /**
     * 商家评价买家
     */
    @Transactional
    public String submitReview(
            Long merchantId,
            Long orderId,
            MerchantBuyerReviewRequest request) {

        // 查询订单
        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new RuntimeException("订单不存在");
        }

        // 检查当前商家是否为订单卖家
        if (!merchantId.equals(order.getSellerId())) {
            throw new RuntimeException("只能评价自己订单中的买家");
        }

        // 只有已完成订单才能评价
        if (!"COMPLETED".equals(order.getOrderStatus())) {
            throw new RuntimeException("只有已完成的订单才能评价买家");
        }

        // 检查是否重复评价
        QueryWrapper<MerchantBuyerReview> wrapper =
                new QueryWrapper<>();

        wrapper.eq("order_id", orderId);
        wrapper.eq("merchant_id", merchantId);

        Long count = reviewMapper.selectCount(wrapper);

        if (count != null && count > 0) {
            throw new RuntimeException("该订单已经评价过买家");
        }

        // 创建评价记录
        MerchantBuyerReview review = new MerchantBuyerReview();
        review.setOrderId(orderId);
        review.setMerchantId(merchantId);
        review.setBuyerId(order.getBuyerId());
        review.setRating(request.getRating());
        review.setContent(request.getContent());
        review.setCreateTime(LocalDateTime.now());
        review.setUpdateTime(LocalDateTime.now());

        reviewMapper.insert(review);

        return "买家信用评价成功";
    }

    /**
     * 查询买家收到的商家评价及统计信息
     */
    public MerchantBuyerReviewSummaryResponse getBuyerReviews(
            Long buyerId) {

        QueryWrapper<MerchantBuyerReview> wrapper =
                new QueryWrapper<>();

        wrapper.eq("buyer_id", buyerId);
        wrapper.orderByDesc("create_time");

        List<MerchantBuyerReview> reviewList =
                reviewMapper.selectList(wrapper);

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

        List<MerchantBuyerReviewResponse> responses =
                new ArrayList<>();

        for (MerchantBuyerReview review : reviewList) {

            MerchantBuyerReviewResponse response =
                    new MerchantBuyerReviewResponse();

            response.setId(review.getId());
            response.setOrderId(review.getOrderId());
            response.setBuyerId(review.getBuyerId());
            response.setRating(review.getRating());
            response.setContent(review.getContent());
            response.setCreateTime(review.getCreateTime());

            User merchant = userMapper.selectById(
                    review.getMerchantId()
            );

            response.setMerchantName(
                    merchant == null
                            ? "匿名商家"
                            : merchant.getUsername()
            );

            responses.add(response);
        }

        MerchantBuyerReviewSummaryResponse summary =
                new MerchantBuyerReviewSummaryResponse();

        summary.setBuyerId(buyerId);
        summary.setTotalReviews(totalReviews);
        summary.setPositiveReviews(positiveReviews);
        summary.setPositiveRate(positiveRate);
        summary.setReviews(responses);

        return summary;
    }
}
