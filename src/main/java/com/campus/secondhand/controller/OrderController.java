
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderFund;
import com.campus.secondhand.mapper.OrderFundMapper;
import com.campus.secondhand.service.OrderService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/order")
public class OrderController {

    private final OrderService orderService;
    private final OrderFundMapper orderFundMapper;

    public OrderController(
            OrderService orderService,
            OrderFundMapper orderFundMapper) {
        this.orderService = orderService;
        this.orderFundMapper = orderFundMapper;
    }

    // 从购物车创建订单，支持积分抵扣
    @PostMapping("/create")
    public ResponseEntity<?> createOrder(
            HttpServletRequest request,
            @RequestBody Map<String, Object> body) {

        try {
            Long buyerId = (Long) request.getAttribute("userId");

            if (buyerId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录")
                );
            }

            String meetingPlace = body.get("meetingPlace") == null
                    ? null
                    : body.get("meetingPlace").toString();

            String meetingTimeText = body.get("meetingTime") == null
                    ? null
                    : body.get("meetingTime").toString();

            LocalDateTime meetingTime = null;

            if (meetingTimeText != null && !meetingTimeText.isBlank()) {
                meetingTime = LocalDateTime.parse(meetingTimeText);
            }

            Integer pointsToUse = 0;
            Object pointsValue = body.get("pointsToUse");

            if (pointsValue != null) {
                if (pointsValue instanceof Number) {
                    pointsToUse = ((Number) pointsValue).intValue();
                } else {
                    pointsToUse = Integer.parseInt(pointsValue.toString());
                }
            }

            if (pointsToUse < 0) {
                return ResponseEntity.badRequest().body(
                        Map.of("message", "使用积分不能小于0")
                );
            }

            if (pointsToUse % 100 != 0) {
                return ResponseEntity.badRequest().body(
                        Map.of("message", "使用积分必须是100的整数倍")
                );
            }

            List<Order> orders = orderService.createOrder(
                    buyerId,
                    meetingPlace,
                    meetingTime,
                    pointsToUse
            );

            return ResponseEntity.ok(orders);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    // 立即购买：只购买当前商品，不经过购物车
    @PostMapping("/buy-now")
    public ResponseEntity<?> buyNow(
            HttpServletRequest request,
            @RequestBody Map<String, Object> body) {

        try {
            // 获取当前登录用户ID
            Long buyerId = (Long) request.getAttribute("userId");

            if (buyerId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录")
                );
            }

            // 获取商品ID
            Object productIdValue = body.get("productId");

            if (productIdValue == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("message", "商品ID不能为空")
                );
            }

            Long productId = Long.valueOf(productIdValue.toString());

            // 获取购买数量
            Object quantityValue = body.get("quantity");

            if (quantityValue == null) {
                return ResponseEntity.badRequest().body(
                        Map.of("message", "购买数量不能为空")
                );
            }

            Integer quantity = Integer.valueOf(quantityValue.toString());

            // 获取线下交易地点
            String meetingPlace = body.get("meetingPlace") == null
                    ? null
                    : body.get("meetingPlace").toString();

            // 获取线下交易时间
            String meetingTimeText = body.get("meetingTime") == null
                    ? null
                    : body.get("meetingTime").toString();

            LocalDateTime meetingTime = null;

            if (meetingTimeText != null && !meetingTimeText.isBlank()) {
                meetingTime = LocalDateTime.parse(meetingTimeText);
            }

            // 获取使用积分
            Integer pointsToUse = 0;

            Object pointsValue = body.get("pointsToUse");

            if (pointsValue != null) {
                pointsToUse = Integer.valueOf(pointsValue.toString());
            }

            // 调用立即购买业务方法
            Order order = orderService.buyNow(
                    buyerId,
                    productId,
                    quantity,
                    meetingPlace,
                    meetingTime,
                    pointsToUse
            );

            return ResponseEntity.ok(
                    Map.of(
                            "message", "立即购买成功",
                            "data", order
                    )
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "立即购买失败：" + e.getMessage())
            );
        }
    }

    // 查询当前用户的订单
    @GetMapping("/my")
    public ResponseEntity<?> getMyOrders(HttpServletRequest request) {

        Long buyerId = (Long) request.getAttribute("userId");

        if (buyerId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        List<Order> orders = orderService.getBuyerOrders(buyerId);

        return ResponseEntity.ok(orders);
    }

    // 查询当前卖家的订单
    @GetMapping("/seller")
    public ResponseEntity<?> getSellerOrders(HttpServletRequest request) {

        Long sellerId = (Long) request.getAttribute("userId");

        if (sellerId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        return ResponseEntity.ok(
                orderService.getSellerOrders(sellerId)
        );
    }

    // 卖家确认接单
    @PutMapping("/accept/{id}")
    public ResponseEntity<?> acceptOrder(
            @PathVariable Long id,
            HttpServletRequest request) {

        Long sellerId = (Long) request.getAttribute("userId");

        if (sellerId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        try {
            orderService.acceptOrder(sellerId, id);

            return ResponseEntity.ok(
                    Map.of("message", "接单成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    // 卖家拒绝订单
    @PutMapping("/reject/{id}")
    public ResponseEntity<?> rejectOrder(
            @PathVariable Long id,
            HttpServletRequest request) {

        Long sellerId = (Long) request.getAttribute("userId");

        if (sellerId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        try {
            orderService.rejectOrder(sellerId, id);

            return ResponseEntity.ok(
                    Map.of("message", "拒绝订单成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }

    // 买家确认收货
    @PutMapping("/confirm-receipt/{id}")
    public ResponseEntity<?> confirmReceipt(
            @PathVariable Long id,
            HttpServletRequest request) {

        Long buyerId = (Long) request.getAttribute("userId");

        if (buyerId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        try {
            orderService.confirmReceipt(buyerId, id);

            return ResponseEntity.ok(
                    Map.of("message", "确认收货成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }


    // 根据订单ID查询订单、商品明细及资金信息
// 买家和该订单对应的卖家均可查看
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderById(
            @PathVariable Long id,
            HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        Order order = orderService.getOrderById(id);

        if (order == null) {
            return ResponseEntity.notFound().build();
        }

        // 只有订单买家或该订单对应的卖家可以查看
        boolean isBuyer = userId.equals(order.getBuyerId());
        boolean isSeller = userId.equals(order.getSellerId());

        if (!isBuyer && !isSeller) {
            return ResponseEntity.status(403).body(
                    Map.of("message", "无权查看该订单")
            );
        }

        // 查询订单商品明细
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", orderService.getOrderItems(id));

        // 查询订单资金记录
        OrderFund fund = orderFundMapper.selectOne(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, id)
        );

        if (fund == null) {
            result.put("paymentDetails", null);
        } else {
            Map<String, Object> paymentDetails = new LinkedHashMap<>();

            paymentDetails.put("grossAmount", fund.getGrossAmount());
            paymentDetails.put("pointsUsed", fund.getPointsUsed());
            paymentDetails.put("discountAmount", fund.getDiscountAmount());
            paymentDetails.put("payAmount", fund.getPayAmount());
            paymentDetails.put("feeRate", fund.getFeeRate());
            paymentDetails.put("feeAmount", fund.getFeeAmount());
            paymentDetails.put("sellerAmount", fund.getSellerAmount());
            paymentDetails.put("fundStatus", fund.getFundStatus());
            paymentDetails.put("heldTime", fund.getHeldTime());
            paymentDetails.put("settledTime", fund.getSettledTime());

            result.put("paymentDetails", paymentDetails);
        }

        return ResponseEntity.ok(result);
    }


    // 买家取消订单
    @PutMapping("/cancel/{id}")
    public ResponseEntity<?> cancelOrder(
            @PathVariable Long id,
            HttpServletRequest request) {

        Long buyerId = (Long) request.getAttribute("userId");

        if (buyerId == null) {
            return ResponseEntity.status(401).body(
                    Map.of("message", "用户未登录")
            );
        }

        try {
            orderService.cancelOrder(buyerId, id);

            return ResponseEntity.ok(
                    Map.of("message", "订单取消成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        }
    }
}
