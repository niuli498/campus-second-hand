
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.secondhand.entity.CartItem;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderItem;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.mapper.CartItemMapper;
import com.campus.secondhand.mapper.OrderItemMapper;
import com.campus.secondhand.mapper.OrderMapper;
import com.campus.secondhand.mapper.ProductMapper;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class OrderService {

    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;
    private final OrderTimeoutService orderTimeoutService;
    private final OrderFundService orderFundService;

    public OrderService(
            OrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            CartItemMapper cartItemMapper,
            ProductMapper productMapper,
            OrderTimeoutService orderTimeoutService,
            OrderFundService orderFundService) {

        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
        this.orderTimeoutService = orderTimeoutService;
        this.orderFundService = orderFundService;
    }

    // 根据买家ID查询订单
    public List<Order> getBuyerOrders(Long buyerId) {
        return orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getBuyerId, buyerId)
                        .orderByDesc(Order::getCreateTime)
        );
    }

    // 根据卖家ID查询订单列表
    public List<Order> getSellerOrders(Long sellerId) {
        return orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getSellerId, sellerId)
                        .orderByDesc(Order::getCreateTime)
        );
    }

    // 根据订单ID查询订单
    public Order getOrderById(Long orderId) {
        return orderMapper.selectById(orderId);
    }

    // 根据订单ID查询订单商品明细
    public List<OrderItem> getOrderItems(Long orderId) {
        return orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId)
        );
    }

    // 从购物车创建订单，支持积分抵扣
    @Transactional(rollbackFor = Exception.class)
    public List<Order> createOrder(
            Long buyerId,
            String meetingPlace,
            LocalDateTime meetingTime,
            Integer pointsToUse) {

        if (buyerId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        if (pointsToUse == null) {
            pointsToUse = 0;
        }

        if (pointsToUse < 0 || pointsToUse % 100 != 0) {
            throw new IllegalArgumentException("使用积分必须是100的整数倍");
        }

        if (meetingPlace == null || meetingPlace.trim().isEmpty()) {
            throw new IllegalArgumentException("交易地点不能为空");
        }

        meetingPlace = meetingPlace.trim();

        if (meetingPlace.length() > 200) {
            throw new IllegalArgumentException("交易地点不能超过200个字符");
        }

        if (meetingTime == null) {
            throw new IllegalArgumentException("交易时间不能为空");
        }

        if (!meetingTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("交易时间必须晚于当前时间");
        }

        // 1. 查询购物车
        List<CartItem> cartItems = cartItemMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, buyerId)
        );

        if (cartItems == null || cartItems.isEmpty()) {
            throw new IllegalArgumentException("购物车为空，无法创建订单");
        }

        Map<Long, Product> productMap = new HashMap<>();
        Map<Long, List<CartItem>> sellerCartMap = new HashMap<>();

        // 2. 检查商品、库存和价格
        for (CartItem cartItem : cartItems) {

            if (cartItem.getQuantity() == null
                    || cartItem.getQuantity() <= 0
                    || cartItem.getQuantity() > 1000) {
                throw new IllegalArgumentException(
                        "商品购买数量不正确，单次购买数量不能超过1000"
                );
            }

            if (cartItem.getProductId() == null) {
                throw new IllegalArgumentException(
                        "购物车商品信息异常，商品ID不能为空"
                );
            }

            Product product = productMapper.selectById(
                    cartItem.getProductId()
            );

            if (product == null) {
                throw new IllegalArgumentException("商品不存在");
            }

            if (product.getPrice() == null
                    || product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                throw new IllegalArgumentException(
                        "商品价格异常：" + product.getProductName()
                );
            }

            if (product.getSellerId() == null) {
                throw new IllegalArgumentException(
                        "商品卖家信息异常：" + product.getProductName()
                );
            }

            if (!"APPROVED".equals(product.getAuditStatus())
                    || !"ON_SALE".equals(product.getProductStatus())) {
                throw new IllegalArgumentException(
                        "商品未审核通过或已下架"
                );
            }

            if (product.getStock() == null
                    || product.getStock() < cartItem.getQuantity()) {
                throw new IllegalArgumentException(
                        "商品库存不足：" + product.getProductName()
                );
            }

            if (Objects.equals(product.getSellerId(), buyerId)) {
                throw new IllegalArgumentException(
                        "不能购买自己发布的商品"
                );
            }

            productMap.put(product.getId(), product);

            sellerCartMap.computeIfAbsent(
                    product.getSellerId(),
                    key -> new ArrayList<>()
            ).add(cartItem);
        }

        // 3. 先计算所有商家的订单金额
        Map<Long, BigDecimal> sellerAmountMap = new HashMap<>();

        for (Map.Entry<Long, List<CartItem>> entry
                : sellerCartMap.entrySet()) {

            BigDecimal sellerTotalAmount = BigDecimal.ZERO;

            for (CartItem cartItem : entry.getValue()) {

                Product product = productMap.get(
                        cartItem.getProductId()
                );

                BigDecimal subtotal = product.getPrice().multiply(
                        BigDecimal.valueOf(cartItem.getQuantity())
                );

                sellerTotalAmount = sellerTotalAmount.add(subtotal);
            }

            sellerAmountMap.put(
                    entry.getKey(),
                    sellerTotalAmount
            );
        }

        // 4. 分配积分：每100积分抵扣1元
        // 每个商家订单最多承担不超过自身金额的整数元抵扣
        Map<Long, Integer> sellerPointsMap = new HashMap<>();

        int remainingPoints = pointsToUse;

        List<Long> sellerIds = new ArrayList<>(
                sellerAmountMap.keySet()
        );

        // 固定分配顺序，避免每次分配结果不一致
        sellerIds.sort(Comparator.naturalOrder());

        for (Long sellerId : sellerIds) {

            BigDecimal sellerAmount = sellerAmountMap.get(sellerId);

            int maxPoints = sellerAmount
                    .setScale(0, RoundingMode.FLOOR)
                    .multiply(BigDecimal.valueOf(100))
                    .intValueExact();

            int allocatedPoints = Math.min(
                    remainingPoints,
                    maxPoints
            );

            sellerPointsMap.put(sellerId, allocatedPoints);

            remainingPoints -= allocatedPoints;
        }

        if (remainingPoints > 0) {
            throw new IllegalArgumentException(
                    "订单金额不足以使用所提交的积分，请减少使用积分数量"
            );
        }

        // 5. 按卖家分别创建订单
        List<Order> createdOrders = new ArrayList<>();
        Map<Long, Order> sellerOrderMap = new HashMap<>();

        for (Long currentSellerId : sellerIds) {

            BigDecimal sellerTotalAmount =
                    sellerAmountMap.get(currentSellerId);

            Order order = new Order();

            String orderNo = "ORD"
                    + LocalDateTime.now().format(
                    DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                    + UUID.randomUUID().toString()
                    .replace("-", "")
                    .substring(0, 8);

            order.setOrderNo(orderNo);
            order.setBuyerId(buyerId);
            order.setSellerId(currentSellerId);
            order.setTotalAmount(sellerTotalAmount);
            order.setOrderStatus("PENDING");
            order.setMeetingPlace(meetingPlace);
            order.setMeetingTime(meetingTime);
            order.setCreateTime(LocalDateTime.now());
            order.setUpdateTime(LocalDateTime.now());

            orderMapper.insert(order);

            // 暂存订单资金，并传入该商家订单分配到的积分
            // 下一步将在OrderFundService中实现这个双参数方法
            orderFundService.holdOrderFunds(
                    order,
                    sellerPointsMap.getOrDefault(currentSellerId, 0)
            );

            createdOrders.add(order);
            sellerOrderMap.put(currentSellerId, order);
        }

        // 6. 保存订单商品明细并扣减库存
        for (CartItem cartItem : cartItems) {

            Product product = productMap.get(
                    cartItem.getProductId()
            );

            if (product == null) {
                throw new IllegalArgumentException(
                        "商品信息不存在，请重新创建订单"
                );
            }

            int quantity = cartItem.getQuantity();

            LambdaUpdateWrapper<Product> updateWrapper =
                    new LambdaUpdateWrapper<>();

            updateWrapper
                    .eq(Product::getId, product.getId())
                    .eq(Product::getAuditStatus, "APPROVED")
                    .eq(Product::getProductStatus, "ON_SALE")
                    .ge(Product::getStock, quantity)
                    // 库存扣减至0时，自动将商品状态改为SOLD
                    .setSql("product_status = CASE WHEN stock = " + quantity
                            + " THEN 'SOLD' ELSE product_status END")
                    .setSql("stock = stock - " + quantity)
                    .setSql("sales_volume = COALESCE(sales_volume, 0) + " + quantity)
                    .eq(Product::getPrice, product.getPrice());

            int updated = productMapper.update(
                    null,
                    updateWrapper
            );

            if (updated != 1) {
                throw new IllegalArgumentException(
                        "商品库存不足或商品状态已发生变化："
                                + product.getProductName()
                );
            }

            OrderItem orderItem = new OrderItem();

            Order sellerOrder = sellerOrderMap.get(
                    product.getSellerId()
            );

            if (sellerOrder == null) {
                throw new IllegalStateException(
                        "未找到商品对应的卖家订单"
                );
            }

            BigDecimal subtotal = product.getPrice().multiply(
                    BigDecimal.valueOf(quantity)
            );

            orderItem.setOrderId(sellerOrder.getId());
            orderItem.setProductId(product.getId());
            orderItem.setProductName(product.getProductName());
            orderItem.setQuantity(quantity);
            orderItem.setUnitPrice(product.getPrice());
            orderItem.setSubtotal(subtotal);
            orderItem.setCreateTime(LocalDateTime.now());

            orderItemMapper.insert(orderItem);
        }

        // 7. 只清除本次订单使用的购物车记录
        List<Long> cartItemIds = cartItems.stream()
                .map(CartItem::getId)
                .filter(Objects::nonNull)
                .toList();

        if (!cartItemIds.isEmpty()) {
            cartItemMapper.delete(
                    new LambdaQueryWrapper<CartItem>()
                            .eq(CartItem::getUserId, buyerId)
                            .in(CartItem::getId, cartItemIds)
            );
        }

        return createdOrders;
    }


    // 立即购买：直接为当前商品创建订单，不经过购物车
    @Transactional(rollbackFor = Exception.class)
    public Order buyNow(
            Long buyerId,
            Long productId,
            Integer quantity,
            String meetingPlace,
            LocalDateTime meetingTime,
            Integer pointsToUse) {

        // 1. 检查基本参数
        if (buyerId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        if (productId == null) {
            throw new IllegalArgumentException("商品ID不能为空");
        }

        if (quantity == null || quantity <= 0 || quantity > 1000) {
            throw new IllegalArgumentException("购买数量必须在1至1000之间");
        }

        if (pointsToUse == null) {
            pointsToUse = 0;
        }

        if (pointsToUse < 0 || pointsToUse % 100 != 0) {
            throw new IllegalArgumentException("使用积分必须是100的整数倍");
        }

        // 2. 检查线下交易信息
        if (meetingPlace == null || meetingPlace.trim().isEmpty()) {
            throw new IllegalArgumentException("交易地点不能为空");
        }

        meetingPlace = meetingPlace.trim();

        if (meetingPlace.length() > 200) {
            throw new IllegalArgumentException("交易地点不能超过200个字符");
        }

        if (meetingTime == null) {
            throw new IllegalArgumentException("交易时间不能为空");
        }

        if (!meetingTime.isAfter(LocalDateTime.now())) {
            throw new IllegalArgumentException("交易时间必须晚于当前时间");
        }

        // 3. 查询当前商品，不查询购物车
        Product product = productMapper.selectById(productId);

        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        if (!"APPROVED".equals(product.getAuditStatus())
                || !"ON_SALE".equals(product.getProductStatus())) {
            throw new IllegalArgumentException("商品未审核通过或已经下架");
        }

        if (product.getPrice() == null
                || product.getPrice().compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("商品价格异常");
        }

        if (product.getSellerId() == null) {
            throw new IllegalArgumentException("商品卖家信息异常");
        }

        if (Objects.equals(product.getSellerId(), buyerId)) {
            throw new IllegalArgumentException("不能购买自己发布的商品");
        }

        if (product.getStock() == null || product.getStock() < quantity) {
            throw new IllegalArgumentException("商品库存不足");
        }

        // 4. 计算当前商品订单金额
        BigDecimal totalAmount = product.getPrice().multiply(
                BigDecimal.valueOf(quantity)
        );

        // 5. 创建订单
        LocalDateTime now = LocalDateTime.now();

        Order order = new Order();

        String orderNo = "ORD"
                + now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))
                + UUID.randomUUID().toString()
                .replace("-", "")
                .substring(0, 8);

        order.setOrderNo(orderNo);
        order.setBuyerId(buyerId);
        order.setSellerId(product.getSellerId());
        order.setTotalAmount(totalAmount);
        order.setOrderStatus("PENDING");
        order.setMeetingPlace(meetingPlace);
        order.setMeetingTime(meetingTime);
        order.setCreateTime(now);
        order.setUpdateTime(now);

        orderMapper.insert(order);

        // 6. 使用现有资金服务处理支付、积分和手续费
        // 该方法会检查钱包余额、积分余额，并创建资金托管记录
        orderFundService.holdOrderFunds(order, pointsToUse);

        // 7. 扣减库存，使用条件更新防止超卖
        LambdaUpdateWrapper<Product> updateWrapper =
                new LambdaUpdateWrapper<>();

        updateWrapper
                .eq(Product::getId, productId)
                .eq(Product::getAuditStatus, "APPROVED")
                .eq(Product::getProductStatus, "ON_SALE")
                .eq(Product::getPrice, product.getPrice())
                .ge(Product::getStock, quantity)
                .setSql("product_status = CASE WHEN stock = " + quantity
                        + " THEN 'SOLD' ELSE product_status END")
                .setSql("stock = stock - " + quantity)
                .setSql("sales_volume = COALESCE(sales_volume, 0) + " + quantity);

        int updated = productMapper.update(null, updateWrapper);

        if (updated != 1) {
            throw new IllegalArgumentException(
                    "商品库存不足或商品状态已发生变化，请刷新后重试"
            );
        }

        // 8. 创建当前商品的订单明细
        OrderItem orderItem = new OrderItem();

        orderItem.setOrderId(order.getId());
        orderItem.setProductId(product.getId());
        orderItem.setProductName(product.getProductName());
        orderItem.setQuantity(quantity);
        orderItem.setUnitPrice(product.getPrice());
        orderItem.setSubtotal(totalAmount);
        orderItem.setCreateTime(now);

        orderItemMapper.insert(orderItem);

        // 9. 返回订单
        // 不新增、删除或修改任何购物车记录
        return order;
    }


    // 买家取消订单
    @Transactional(rollbackFor = Exception.class)
    public void cancelOrder(Long buyerId, Long orderId) {

        if (buyerId == null || orderId == null) {
            throw new IllegalArgumentException("买家ID或订单ID不能为空");
        }

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new IllegalArgumentException("无权取消该订单");
        }

        if (!"PENDING".equals(order.getOrderStatus())) {
            throw new IllegalArgumentException("当前订单状态不允许取消");
        }

        List<OrderItem> orderItems = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId)
        );

        if (orderItems == null || orderItems.isEmpty()) {
            throw new IllegalArgumentException("订单明细不存在，无法取消");
        }

        LambdaUpdateWrapper<Order> orderUpdate =
                new LambdaUpdateWrapper<>();

        orderUpdate
                .eq(Order::getId, orderId)
                .eq(Order::getBuyerId, buyerId)
                .eq(Order::getOrderStatus, "PENDING")
                .set(Order::getOrderStatus, "CANCELLED")
                .set(Order::getUpdateTime, LocalDateTime.now());

        int orderUpdated = orderMapper.update(null, orderUpdate);

        if (orderUpdated != 1) {
            throw new IllegalArgumentException(
                    "订单状态已发生变化，取消失败"
            );
        }

        orderFundService.refundOrderFunds(orderId);

        for (OrderItem item : orderItems) {

            Integer quantity = item.getQuantity();

            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("订单商品数量异常");
            }

            Product product = productMapper.selectById(
                    item.getProductId()
            );

            if (product == null) {
                throw new IllegalArgumentException(
                        "商品不存在，无法恢复库存：" + item.getProductName()
                );
            }

            LambdaUpdateWrapper<Product> productUpdate =
                    new LambdaUpdateWrapper<>();

            productUpdate
                    .eq(Product::getId, product.getId())
                    .setSql("stock = stock + " + quantity)
                    .setSql(
                            "sales_volume = GREATEST(COALESCE(sales_volume, 0) - "
                                    + quantity + ", 0)"
                    )
                    .setSql(
                            "product_status = CASE " +
                                    "WHEN product_status = 'SOLD' THEN 'ON_SALE' " +
                                    "ELSE product_status END"
                    );

            int productUpdated = productMapper.update(
                    null,
                    productUpdate
            );

            if (productUpdated != 1) {
                throw new IllegalArgumentException(
                        "商品库存恢复失败：" + item.getProductName()
                );
            }
        }
    }

    // 卖家确认接单
    @Transactional(rollbackFor = Exception.class)
    public void acceptOrder(Long sellerId, Long orderId) {

        if (sellerId == null || orderId == null) {
            throw new IllegalArgumentException("卖家ID或订单ID不能为空");
        }

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        if (!Objects.equals(order.getSellerId(), sellerId)) {
            throw new IllegalArgumentException("无权操作该订单");
        }

        if (!"PENDING".equals(order.getOrderStatus())) {
            throw new IllegalArgumentException("当前订单状态不允许接单");
        }

        LocalDateTime now = LocalDateTime.now();

        int updated = orderMapper.update(
                null,
                new LambdaUpdateWrapper<Order>()
                        .eq(Order::getId, orderId)
                        .eq(Order::getSellerId, sellerId)
                        .eq(Order::getOrderStatus, "PENDING")
                        .set(Order::getOrderStatus, "ACCEPTED")
                        .set(Order::getAcceptedTime, now)
                        .set(Order::getUpdateTime, now)
        );

        if (updated != 1) {
            throw new IllegalArgumentException(
                    "订单状态已发生变化，请刷新后重试"
            );
        }
    }

    // 买家确认收货
    @Transactional(rollbackFor = Exception.class)
    public void confirmReceipt(Long buyerId, Long orderId) {

        if (buyerId == null || orderId == null) {
            throw new IllegalArgumentException("买家ID或订单ID不能为空");
        }

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        if (!Objects.equals(order.getBuyerId(), buyerId)) {
            throw new IllegalArgumentException("无权操作该订单");
        }

        if (!"ACCEPTED".equals(order.getOrderStatus())) {
            throw new IllegalArgumentException(
                    "当前订单状态不允许确认收货"
            );
        }

        LocalDateTime now = LocalDateTime.now();

        int updated = orderMapper.update(
                null,
                new LambdaUpdateWrapper<Order>()
                        .eq(Order::getId, orderId)
                        .eq(Order::getBuyerId, buyerId)
                        .eq(Order::getOrderStatus, "ACCEPTED")
                        .set(Order::getOrderStatus, "COMPLETED")
                        .set(Order::getReceivedTime, now)
                        .set(Order::getUpdateTime, now)
        );

        if (updated != 1) {
            throw new IllegalArgumentException(
                    "订单状态已发生变化，请刷新后重试"
            );
        }

        orderFundService.settleOrderFunds(orderId);
    }

    // 卖家拒绝订单
    @Transactional(rollbackFor = Exception.class)
    public void rejectOrder(Long sellerId, Long orderId) {

        if (sellerId == null || orderId == null) {
            throw new IllegalArgumentException("卖家ID或订单ID不能为空");
        }

        Order order = orderMapper.selectById(orderId);

        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        if (!Objects.equals(order.getSellerId(), sellerId)) {
            throw new IllegalArgumentException("无权操作该订单");
        }

        if (!"PENDING".equals(order.getOrderStatus())) {
            throw new IllegalArgumentException("当前订单状态不允许拒绝");
        }

        List<OrderItem> items = orderItemMapper.selectList(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, orderId)
        );

        if (items == null || items.isEmpty()) {
            throw new IllegalArgumentException("订单商品明细不存在");
        }

        LocalDateTime now = LocalDateTime.now();

        int updated = orderMapper.update(
                null,
                new LambdaUpdateWrapper<Order>()
                        .eq(Order::getId, orderId)
                        .eq(Order::getSellerId, sellerId)
                        .eq(Order::getOrderStatus, "PENDING")
                        .set(Order::getOrderStatus, "REJECTED")
                        .set(Order::getUpdateTime, now)
        );

        if (updated != 1) {
            throw new IllegalArgumentException(
                    "订单状态已发生变化，请刷新后重试"
            );
        }

        orderFundService.refundOrderFunds(orderId);

        for (OrderItem item : items) {

            Integer quantity = item.getQuantity();

            if (quantity == null || quantity <= 0) {
                throw new IllegalArgumentException("订单商品数量异常");
            }

            Product product = productMapper.selectById(
                    item.getProductId()
            );

            if (product == null) {
                throw new IllegalArgumentException(
                        "商品不存在，无法恢复库存：" + item.getProductName()
                );
            }

            LambdaUpdateWrapper<Product> productUpdate =
                    new LambdaUpdateWrapper<>();

            productUpdate
                    .eq(Product::getId, product.getId())
                    .setSql("stock = stock + " + quantity)
                    .setSql(
                            "sales_volume = GREATEST(COALESCE(sales_volume, 0) - "
                                    + quantity + ", 0)"
                    );

            int productUpdated = productMapper.update(
                    null,
                    productUpdate
            );

            if (productUpdated != 1) {
                throw new IllegalArgumentException(
                        "商品库存恢复失败：" + item.getProductName()
                );
            }
        }
    }

    // 定时检查超时订单：每隔10秒执行一次
    @Scheduled(fixedDelay = 10000)
    public void autoCancelTimeoutOrders() {

        LocalDateTime deadline = LocalDateTime.now().minusMinutes(30);

        List<Order> timeoutOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderStatus, "PENDING")
                        .le(Order::getCreateTime, deadline)
        );

        if (timeoutOrders == null || timeoutOrders.isEmpty()) {
            return;
        }

        for (Order order : timeoutOrders) {
            try {
                orderTimeoutService.cancelOneTimeoutOrder(
                        order.getId(),
                        deadline
                );
            } catch (RuntimeException e) {
                System.err.println(
                        "自动取消订单失败，订单ID：" + order.getId()
                );
                e.printStackTrace();
            }
        }
    }

    // 定时检查接单满7天的订单：每隔10秒执行一次
    @Scheduled(fixedDelay = 10000)
    public void autoConfirmTimeoutOrders() {

        LocalDateTime deadline = LocalDateTime.now().minusDays(7);

        List<Order> timeoutOrders = orderMapper.selectList(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getOrderStatus, "ACCEPTED")
                        .isNotNull(Order::getAcceptedTime)
                        .le(Order::getAcceptedTime, deadline)
        );

        if (timeoutOrders == null || timeoutOrders.isEmpty()) {
            return;
        }

        for (Order order : timeoutOrders) {
            try {
                orderTimeoutService.confirmOneTimeoutOrder(
                        order.getId(),
                        deadline
                );
            } catch (RuntimeException e) {
                System.err.println(
                        "自动确认收货失败，订单ID：" + order.getId()
                );
                e.printStackTrace();
            }
        }
    }
}
