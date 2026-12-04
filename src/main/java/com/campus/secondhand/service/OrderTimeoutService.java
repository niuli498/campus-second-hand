
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderFund;
import com.campus.secondhand.entity.OrderItem;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.mapper.OrderFundMapper;
import com.campus.secondhand.mapper.OrderItemMapper;
import com.campus.secondhand.mapper.OrderMapper;
import com.campus.secondhand.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class OrderTimeoutService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final ProductMapper productMapper;
    private final OrderFundMapper orderFundMapper;
    private final OrderFundService orderFundService;

    public OrderTimeoutService(
            OrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            ProductMapper productMapper,
            OrderFundMapper orderFundMapper,
            OrderFundService orderFundService) {

        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.productMapper = productMapper;
        this.orderFundMapper = orderFundMapper;
        this.orderFundService = orderFundService;
    }

    // 独立事务处理一笔超时未接单订单
    @Transactional(rollbackFor = Exception.class)
    public void cancelOneTimeoutOrder(
            Long orderId, LocalDateTime deadline) {

        LocalDateTime now = LocalDateTime.now();

        // 条件更新，防止重复取消或与接单操作冲突
        int updated = orderMapper.update(
                null,
                new LambdaUpdateWrapper<Order>()
                        .eq(Order::getId, orderId)
                        .eq(Order::getOrderStatus, "PENDING")
                        .le(Order::getCreateTime, deadline)
                        .set(Order::getOrderStatus, "CANCELLED")
                        .set(Order::getUpdateTime, now)
        );

        if (updated != 1) {
            return;
        }

        // 查询资金记录
        OrderFund fund = orderFundMapper.selectOne(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, orderId)
        );

        // 有资金托管记录才退款，兼容旧订单
        if (fund != null) {
            orderFundService.refundOrderFunds(orderId);
        }

        // 查询订单商品明细
        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId)
        );

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException(
                    "超时订单商品明细不存在，订单ID：" + orderId);
        }

        // 恢复库存，减少销量
        for (OrderItem item : items) {

            Integer quantity = item.getQuantity();

            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException(
                        "订单商品数量异常，订单ID：" + orderId);
            }

            Product product = productMapper.selectById(
                    item.getProductId());

            if (product == null) {
                throw new IllegalArgumentException(
                        "商品不存在，无法恢复库存：" + item.getProductName());
            }

            LambdaUpdateWrapper<Product> productUpdate =
                    new LambdaUpdateWrapper<>();

            productUpdate
                    .eq(Product::getId, product.getId())
                    .setSql("stock = stock + " + quantity)
                    .setSql(
                            "sales_volume = GREATEST(COALESCE(sales_volume, 0) - "
                                    + quantity + ", 0)");

            int productUpdated =
                    productMapper.update(null, productUpdate);

            if (productUpdated != 1) {
                throw new IllegalArgumentException(
                        "超时订单商品库存恢复失败：" + item.getProductName());
            }
        }
    }

    // 独立事务处理一笔接单满7天的订单
    @Transactional(rollbackFor = Exception.class)
    public void confirmOneTimeoutOrder(
            Long orderId, LocalDateTime deadline) {

        LocalDateTime now = LocalDateTime.now();

        // 只有已接单且接单时间达到7天的订单才能自动确认
        int updated = orderMapper.update(
                null,
                new LambdaUpdateWrapper<Order>()
                        .eq(Order::getId, orderId)
                        .eq(Order::getOrderStatus, "ACCEPTED")
                        .isNotNull(Order::getAcceptedTime)
                        .le(Order::getAcceptedTime, deadline)
                        .set(Order::getOrderStatus, "COMPLETED")
                        .set(Order::getReceivedTime, now)
                        .set(Order::getUpdateTime, now)
        );

        // 订单状态已经变化，不重复处理
        if (updated != 1) {
            return;
        }

        // 自动确认成功后，结算订单资金
        // 扣除平台手续费，将剩余货款转入商家钱包
        orderFundService.settleOrderFunds(orderId);
    }
}
