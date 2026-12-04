
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.dto.ProductReviewRequest;
import com.campus.secondhand.dto.ProductReviewResponse;
import com.campus.secondhand.dto.ProductReviewSummaryResponse;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderItem;
import com.campus.secondhand.entity.ProductReview;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.OrderItemMapper;
import com.campus.secondhand.mapper.OrderMapper;
import com.campus.secondhand.mapper.ProductReviewMapper;
import com.campus.secondhand.mapper.UserMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class ProductReviewService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductReviewMapper productReviewMapper;
    private final UserMapper userMapper;

    public ProductReviewService(
            OrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            ProductReviewMapper productReviewMapper,
            UserMapper userMapper) {

        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productReviewMapper = productReviewMapper;
        this.userMapper = userMapper;
    }

    /**
     * 买家评价已完成订单中的商品
     */
    @Transactional
    public String submitReview(
            Long buyerId,
            Long orderId,
            Long productId,
            ProductReviewRequest request) {

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new RuntimeException("订单不存在");
        }

        if (!buyerId.equals(order.getBuyerId())) {
            throw new RuntimeException("无权评价该订单");
        }

        if (!"COMPLETED".equals(order.getOrderStatus())) {
            throw new RuntimeException("订单完成后才能评价");
        }

        QueryWrapper<OrderItem> itemQuery = new QueryWrapper<>();
        itemQuery.eq("order_id", orderId)
                .eq("product_id", productId);

        OrderItem orderItem = orderItemMapper.selectOne(itemQuery);

        if (orderItem == null) {
            throw new RuntimeException("该商品不属于此订单");
        }

        QueryWrapper<ProductReview> reviewQuery = new QueryWrapper<>();
        reviewQuery.eq("order_id", orderId)
                .eq("product_id", productId);

        Long count = productReviewMapper.selectCount(reviewQuery);

        if (count != null && count > 0) {
            throw new RuntimeException("该商品在此订单中已经评价过");
        }

        ProductReview review = new ProductReview();
        review.setOrderId(orderId);
        review.setProductId(productId);
        review.setBuyerId(buyerId);
        review.setSellerId(order.getSellerId());
        review.setRating(request.getRating());
        review.setContent(request.getContent());
        review.setCreateTime(LocalDateTime.now());
        review.setUpdateTime(LocalDateTime.now());

        productReviewMapper.insert(review);

        return "商品评价成功";
    }

    /**
     * 查询商品评价及统计信息
     */
    public ProductReviewSummaryResponse getProductReviews(Long productId) {

        QueryWrapper<ProductReview> query = new QueryWrapper<>();
        query.eq("product_id", productId)
                .orderByDesc("create_time");

        List<ProductReview> reviewList =
                productReviewMapper.selectList(query);

        long totalReviews = reviewList.size();

        long positiveReviews = reviewList.stream()
                .filter(review -> review.getRating() != null
                        && review.getRating() >= 4)
                .count();

        double positiveRate = totalReviews == 0
                ? 0.0
                : Math.round(
                positiveReviews * 10000.0 / totalReviews
        ) / 100.0;

        List<ProductReviewResponse> responses =
                reviewList.stream().map(review -> {

                    ProductReviewResponse response =
                            new ProductReviewResponse();

                    response.setId(review.getId());
                    response.setRating(review.getRating());
                    response.setContent(review.getContent());
                    response.setCreateTime(review.getCreateTime());

                    User reviewer =
                            userMapper.selectById(review.getBuyerId());

                    response.setReviewerName(
                            reviewer == null
                                    ? "匿名用户"
                                    : reviewer.getUsername()
                    );

                    return response;

                }).toList();

        ProductReviewSummaryResponse result =
                new ProductReviewSummaryResponse();

        result.setProductId(productId);
        result.setTotalReviews(totalReviews);
        result.setPositiveReviews(positiveReviews);
        result.setPositiveRate(positiveRate);
        result.setReviews(responses);

        return result;
    }
}
