
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderItem;
import com.campus.secondhand.entity.OrderFund;
import com.campus.secondhand.mapper.OrderMapper;
import com.campus.secondhand.mapper.OrderItemMapper;
import com.campus.secondhand.mapper.OrderFundMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/orders")
public class AdminOrderController {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderFundMapper orderFundMapper;

    public AdminOrderController(
            OrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            OrderFundMapper orderFundMapper) {
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.orderFundMapper = orderFundMapper;
    }

    // 管理员查询全部订单，可按订单状态筛选
    @GetMapping("/list")
    public ResponseEntity<?> getAllOrders(
            @RequestParam(required = false) String orderStatus,
            HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");

        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权访问管理员订单"));
        }

        LambdaQueryWrapper<Order> wrapper =
                new LambdaQueryWrapper<>();

        if (orderStatus != null && !orderStatus.isBlank()
                && !"ALL".equalsIgnoreCase(orderStatus)) {
            wrapper.eq(Order::getOrderStatus, orderStatus);
        }

        wrapper.orderByDesc(Order::getCreateTime);

        List<Order> orders = orderMapper.selectList(wrapper);

        return ResponseEntity.ok(orders);
    }

    // 管理员查询订单详情，包括商品明细和资金明细
    @GetMapping("/{id}")
    public ResponseEntity<?> getOrderDetail(
            @PathVariable Long id,
            HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");

        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权查看订单详情"));
        }

        Order order = orderMapper.selectById(id);

        if (order == null) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "订单不存在"));
        }

        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, id)
        );

        OrderFund fund = orderFundMapper.selectOne(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, id)
        );

        Map<String, Object> paymentDetails = null;

        if (fund != null) {
            paymentDetails = new LinkedHashMap<>();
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
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("order", order);
        result.put("items", items);
        result.put("paymentDetails", paymentDetails);

        return ResponseEntity.ok(result);
    }
}
