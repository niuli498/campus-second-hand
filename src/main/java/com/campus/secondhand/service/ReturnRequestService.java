package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderFund;
import com.campus.secondhand.entity.OrderItem;
import com.campus.secondhand.entity.PlatformAccount;
import com.campus.secondhand.entity.ReturnRequest;
import com.campus.secondhand.entity.Wallet;
import com.campus.secondhand.entity.WalletTransaction;
import com.campus.secondhand.mapper.OrderFundMapper;
import com.campus.secondhand.mapper.OrderItemMapper;
import com.campus.secondhand.mapper.OrderMapper;
import com.campus.secondhand.mapper.PlatformAccountMapper;
import com.campus.secondhand.mapper.ReturnRequestMapper;
import com.campus.secondhand.mapper.WalletMapper;
import com.campus.secondhand.mapper.WalletTransactionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
public class ReturnRequestService {

    private static final Long PLATFORM_ACCOUNT_ID = 1L;

    private final ReturnRequestMapper returnRequestMapper;
    private final OrderMapper orderMapper;
    private final OrderItemMapper orderItemMapper;
    private final OrderFundMapper orderFundMapper;
    private final WalletMapper walletMapper;
    private final WalletTransactionMapper walletTransactionMapper;
    private final PlatformAccountMapper platformAccountMapper;

    public ReturnRequestService(
            ReturnRequestMapper returnRequestMapper,
            OrderMapper orderMapper,
            OrderItemMapper orderItemMapper,
            OrderFundMapper orderFundMapper,
            WalletMapper walletMapper,
            WalletTransactionMapper walletTransactionMapper,
            PlatformAccountMapper platformAccountMapper) {

        this.returnRequestMapper = returnRequestMapper;
        this.orderMapper = orderMapper;
        this.orderItemMapper = orderItemMapper;
        this.orderFundMapper = orderFundMapper;
        this.walletMapper = walletMapper;
        this.walletTransactionMapper = walletTransactionMapper;
        this.platformAccountMapper = platformAccountMapper;
    }

    // 买家申请退货：必须在确认收货后24小时内
    @Transactional(rollbackFor = Exception.class)
    public ReturnRequest applyReturn(
            Long buyerId,
            Long orderId,
            Long orderItemId,
            String reason,
            String description) {

        if (buyerId == null || orderId == null || orderItemId == null) {
            throw new IllegalArgumentException("订单信息不完整");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("退货原因不能为空");
        }

        if (reason.trim().length() > 100) {
            throw new IllegalArgumentException("退货原因不能超过100个字符");
        }

        // 锁定订单，避免并发申请
        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getId, orderId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (order == null) {
            throw new IllegalArgumentException("订单不存在");
        }

        if (!buyerId.equals(order.getBuyerId())) {
            throw new IllegalArgumentException("无权申请该订单的退货");
        }

        // 允许已完成订单和部分退货订单继续申请剩余商品退货
        if (!"COMPLETED".equals(order.getOrderStatus())
                && !"PARTIALLY_RETURNED".equals(order.getOrderStatus())) {
            throw new IllegalArgumentException("当前订单状态不能申请退货");
        }

        if (order.getReceivedTime() == null) {
            throw new IllegalArgumentException("订单收货时间不存在");
        }

        if (LocalDateTime.now().isAfter(
                order.getReceivedTime().plusHours(24))) {
            throw new IllegalArgumentException("已超过收货后24小时退货期限");
        }

        OrderItem item = orderItemMapper.selectOne(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getId, orderItemId)
                        .eq(OrderItem::getOrderId, orderId)
        );

        if (item == null) {
            throw new IllegalArgumentException("该商品不属于当前订单");
        }

        // 同一商品不允许重复申请待处理或已退款的退货
        Long existing = returnRequestMapper.selectCount(
                new LambdaQueryWrapper<ReturnRequest>()
                        .eq(ReturnRequest::getOrderItemId, orderItemId)
                        .in(ReturnRequest::getStatus, "PENDING", "REFUNDED")
        );

        if (existing != null && existing > 0) {
            throw new IllegalArgumentException("该商品已有待处理或已完成的退货申请");
        }

        ReturnRequest request = new ReturnRequest();
        request.setOrderId(orderId);
        request.setOrderItemId(orderItemId);
        request.setBuyerId(buyerId);
        request.setSellerId(order.getSellerId());
        request.setReason(reason.trim());
        request.setDescription(description);
        request.setStatus("PENDING");
        request.setApplyTime(LocalDateTime.now());
        request.setCreateTime(LocalDateTime.now());
        request.setUpdateTime(LocalDateTime.now());

        returnRequestMapper.insert(request);

        return request;
    }

    // 买家查询自己的退货申请
    public List<ReturnRequest> getBuyerReturns(Long buyerId) {

        if (buyerId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        return returnRequestMapper.selectList(
                new LambdaQueryWrapper<ReturnRequest>()
                        .eq(ReturnRequest::getBuyerId, buyerId)
                        .orderByDesc(ReturnRequest::getApplyTime)
        );
    }

    // 商家查询自己的退货申请
    public List<ReturnRequest> getSellerReturns(Long sellerId) {

        if (sellerId == null) {
            throw new IllegalArgumentException("商家ID不能为空");
        }

        return returnRequestMapper.selectList(
                new LambdaQueryWrapper<ReturnRequest>()
                        .eq(ReturnRequest::getSellerId, sellerId)
                        .orderByDesc(ReturnRequest::getApplyTime)
        );
    }

    // 商家审核退货申请
    @Transactional(rollbackFor = Exception.class)
    public void auditReturn(
            Long sellerId,
            Long requestId,
            boolean approved) {

        if (sellerId == null || requestId == null) {
            throw new IllegalArgumentException("审核信息不完整");
        }

        ReturnRequest request = returnRequestMapper.selectOne(
                new LambdaQueryWrapper<ReturnRequest>()
                        .eq(ReturnRequest::getId, requestId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (request == null) {
            throw new IllegalArgumentException("退货申请不存在");
        }

        if (!sellerId.equals(request.getSellerId())) {
            throw new IllegalArgumentException("无权审核该退货申请");
        }

        if (!"PENDING".equals(request.getStatus())) {
            throw new IllegalArgumentException("该退货申请已经处理，不能重复审核");
        }

        // 拒绝退货
        if (!approved) {
            request.setStatus("REJECTED");
            request.setAuditTime(LocalDateTime.now());
            request.setAuditorId(sellerId);
            request.setUpdateTime(LocalDateTime.now());

            returnRequestMapper.updateById(request);
            return;
        }

        Order order = orderMapper.selectOne(
                new LambdaQueryWrapper<Order>()
                        .eq(Order::getId, request.getOrderId())
                        .last("LIMIT 1 FOR UPDATE")
        );

        // 允许部分退货订单继续审核其他商品的退货
        if (order == null
                || (!"COMPLETED".equals(order.getOrderStatus())
                && !"PARTIALLY_RETURNED".equals(order.getOrderStatus()))) {
            throw new IllegalArgumentException("订单状态异常，无法退款");
        }

        OrderItem item = orderItemMapper.selectById(request.getOrderItemId());

        if (item == null || !request.getOrderId().equals(item.getOrderId())) {
            throw new IllegalArgumentException("退货商品信息不存在");
        }

        // 读取并锁定订单资金记录
        OrderFund fund = orderFundMapper.selectOne(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, request.getOrderId())
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (fund == null || !"SETTLED".equals(fund.getFundStatus())) {
            throw new IllegalArgumentException("订单资金尚未结算或资金状态异常");
        }

        BigDecimal gross = fund.getGrossAmount();
        BigDecimal itemAmount = item.getSubtotal();

        if (gross == null || gross.compareTo(BigDecimal.ZERO) <= 0
                || itemAmount == null || itemAmount.compareTo(BigDecimal.ZERO) <= 0
                || itemAmount.compareTo(gross) > 0) {
            throw new IllegalArgumentException("退款金额计算失败");
        }

        // 按商品金额占订单原始金额的比例计算退款
        BigDecimal ratio = itemAmount.divide(
                gross, 10, RoundingMode.HALF_UP
        );

        BigDecimal cashRefund = fund.getPayAmount()
                .multiply(ratio)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal pointsRefundDecimal = BigDecimal.valueOf(
                fund.getPointsUsed() == null ? 0 : fund.getPointsUsed()
        ).multiply(ratio);

        int pointsRefund = pointsRefundDecimal
                .setScale(0, RoundingMode.HALF_UP)
                .intValueExact();

        BigDecimal feeRefund = fund.getFeeAmount()
                .multiply(ratio)
                .setScale(2, RoundingMode.HALF_UP);

        // 退款现金由商家收入和平台手续费共同承担
        BigDecimal sellerDebit = cashRefund.subtract(feeRefund);

        if (cashRefund.compareTo(BigDecimal.ZERO) < 0
                || feeRefund.compareTo(BigDecimal.ZERO) < 0
                || sellerDebit.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("退款金额异常");
        }

        // 锁定买家钱包
        Wallet buyerWallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, request.getBuyerId())
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (buyerWallet == null) {
            throw new IllegalArgumentException("买家钱包不存在");
        }

        // 锁定商家钱包
        Wallet sellerWallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, request.getSellerId())
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (sellerWallet == null) {
            throw new IllegalArgumentException("商家钱包不存在");
        }

        // 锁定平台账户
        PlatformAccount platform = platformAccountMapper.selectOne(
                new LambdaQueryWrapper<PlatformAccount>()
                        .eq(PlatformAccount::getId, PLATFORM_ACCOUNT_ID)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (platform == null) {
            throw new IllegalArgumentException("平台账户不存在");
        }

        BigDecimal buyerBefore = buyerWallet.getBalance();
        BigDecimal buyerAfter = buyerBefore.add(cashRefund);

        BigDecimal sellerBefore = sellerWallet.getBalance();
        BigDecimal sellerFrozen = sellerWallet.getFrozenBalance() == null
                ? BigDecimal.ZERO : sellerWallet.getFrozenBalance();

        BigDecimal sellerAfter = sellerBefore.subtract(sellerDebit);

        if (sellerAfter.compareTo(sellerFrozen) < 0) {
            throw new IllegalArgumentException("商家可用余额不足，无法完成退货退款");
        }

        BigDecimal feeIncome = platform.getTotalFeeIncome();
        BigDecimal feeAfter = feeIncome.subtract(feeRefund);

        if (feeAfter.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("平台手续费余额不足，无法完成退款");
        }

        // 更新买家余额并恢复积分
        int buyerUpdated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, buyerWallet.getId())
                        .set(Wallet::getBalance, buyerAfter)
                        .setSql("points = points + " + pointsRefund)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (buyerUpdated != 1) {
            throw new IllegalArgumentException("买家退款失败");
        }

        // 更新商家余额
        int sellerUpdated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, sellerWallet.getId())
                        .ge(Wallet::getBalance, sellerDebit.add(sellerFrozen))
                        .set(Wallet::getBalance, sellerAfter)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (sellerUpdated != 1) {
            throw new IllegalArgumentException("商家余额扣回失败");
        }

        // 冲减平台手续费收入
        int platformUpdated = platformAccountMapper.update(
                null,
                new LambdaUpdateWrapper<PlatformAccount>()
                        .eq(PlatformAccount::getId, PLATFORM_ACCOUNT_ID)
                        .ge(PlatformAccount::getTotalFeeIncome, feeRefund)
                        .set(PlatformAccount::getTotalFeeIncome, feeAfter)
                        .set(PlatformAccount::getUpdateTime, LocalDateTime.now())
        );

        if (platformUpdated != 1) {
            throw new IllegalArgumentException("平台手续费调整失败");
        }

        // 买家现金退款流水
        saveTransaction(
                buyerWallet,
                "RETURN_REFUND",
                cashRefund,
                buyerBefore,
                buyerAfter,
                pointsRefund,
                buyerWallet.getPoints(),
                request.getOrderId(),
                sellerId,
                "退货退款，恢复积分"
        );

        // 商家退款扣款流水
        saveTransaction(
                sellerWallet,
                "RETURN_DEBIT",
                sellerDebit.negate(),
                sellerBefore,
                sellerAfter,
                0,
                sellerWallet.getPoints(),
                request.getOrderId(),
                sellerId,
                "退货退款，扣回商家收入"
        );

        // 更新退货申请状态
        request.setRefundAmount(cashRefund);
        request.setStatus("REFUNDED");
        request.setAuditTime(LocalDateTime.now());
        request.setAuditorId(sellerId);
        request.setUpdateTime(LocalDateTime.now());

        int returnUpdated = returnRequestMapper.updateById(request);

        if (returnUpdated != 1) {
            throw new IllegalArgumentException("更新退货申请状态失败");
        }

        // ============================
        // 新增：根据商品退货情况更新订单状态
        // ============================

        // 查询订单总商品明细数量
        Long totalItemCount = orderItemMapper.selectCount(
                new LambdaQueryWrapper<OrderItem>()
                        .eq(OrderItem::getOrderId, request.getOrderId())
        );

        // 查询已经退款成功的商品数量
        Long refundedItemCount = returnRequestMapper.selectCount(
                new LambdaQueryWrapper<ReturnRequest>()
                        .eq(ReturnRequest::getOrderId, request.getOrderId())
                        .eq(ReturnRequest::getStatus, "REFUNDED")
        );

        if (totalItemCount == null || totalItemCount == 0) {
            throw new IllegalArgumentException("订单商品明细不存在");
        }

        // 全部商品都退货成功
        if (refundedItemCount != null
                && refundedItemCount >= totalItemCount) {
            order.setOrderStatus("RETURNED");
        } else {
            // 只有部分商品退货成功
            order.setOrderStatus("PARTIALLY_RETURNED");
        }

        order.setUpdateTime(LocalDateTime.now());

        int orderUpdated = orderMapper.updateById(order);

        if (orderUpdated != 1) {
            throw new IllegalArgumentException("更新订单退货状态失败");
        }
    }

    // 保存退款相关钱包流水
    private void saveTransaction(
            Wallet wallet,
            String type,
            BigDecimal amount,
            BigDecimal before,
            BigDecimal after,
            Integer pointsChange,
            Integer pointsBefore,
            Long orderId,
            Long operatorId,
            String description) {

        WalletTransaction transaction = new WalletTransaction();

        transaction.setWalletId(wallet.getId());
        transaction.setUserId(wallet.getUserId());
        transaction.setTransactionNo(
                "WT" + UUID.randomUUID().toString().replace("-", "")
        );
        transaction.setTransactionType(type);
        transaction.setAmount(amount);
        transaction.setBalanceBefore(before);
        transaction.setBalanceAfter(after);
        transaction.setPointsChange(pointsChange == null ? 0 : pointsChange);
        transaction.setPointsBefore(pointsBefore == null ? 0 : pointsBefore);
        transaction.setRelatedOrderId(orderId);
        transaction.setOperatorId(operatorId);
        transaction.setDescription(description);
        transaction.setCreateTime(LocalDateTime.now());

        walletTransactionMapper.insert(transaction);
    }
}