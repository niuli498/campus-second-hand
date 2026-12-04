
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.secondhand.entity.Order;
import com.campus.secondhand.entity.OrderFund;
import com.campus.secondhand.entity.PlatformAccount;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.entity.Wallet;
import com.campus.secondhand.entity.WalletTransaction;
import com.campus.secondhand.mapper.OrderFundMapper;
import com.campus.secondhand.mapper.PlatformAccountMapper;
import com.campus.secondhand.mapper.UserMapper;
import com.campus.secondhand.mapper.WalletMapper;
import com.campus.secondhand.mapper.WalletTransactionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class OrderFundService {

    private static final Long PLATFORM_ACCOUNT_ID = 1L;

    private final OrderFundMapper orderFundMapper;
    private final PlatformAccountMapper platformAccountMapper;
    private final WalletMapper walletMapper;
    private final WalletTransactionMapper walletTransactionMapper;
    private final UserMapper userMapper;

    public OrderFundService(
            OrderFundMapper orderFundMapper,
            PlatformAccountMapper platformAccountMapper,
            WalletMapper walletMapper,
            WalletTransactionMapper walletTransactionMapper,
            UserMapper userMapper) {
        this.orderFundMapper = orderFundMapper;
        this.platformAccountMapper = platformAccountMapper;
        this.walletMapper = walletMapper;
        this.walletTransactionMapper = walletTransactionMapper;
        this.userMapper = userMapper;
    }

    // 根据商家等级获取手续费率
    private BigDecimal getFeeRate(Integer level) {
        if (level == null) {
            throw new IllegalArgumentException("商家等级未设置");
        }

        return switch (level) {
            case 1 -> new BigDecimal("0.001");
            case 2 -> new BigDecimal("0.002");
            case 3 -> new BigDecimal("0.005");
            case 4 -> new BigDecimal("0.0075");
            case 5 -> new BigDecimal("0.01");
            default -> throw new IllegalArgumentException("商家等级必须为1至5级");
        };
    }

    // 锁定指定用户的钱包
    private Wallet lockWallet(Long userId) {
        Wallet wallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, userId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (wallet == null) {
            throw new IllegalArgumentException("用户钱包不存在，用户ID：" + userId);
        }

        return wallet;
    }

    // 锁定系统中间账户
    private PlatformAccount lockPlatformAccount() {
        PlatformAccount account = platformAccountMapper.selectOne(
                new LambdaQueryWrapper<PlatformAccount>()
                        .eq(PlatformAccount::getId, PLATFORM_ACCOUNT_ID)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (account == null) {
            throw new IllegalArgumentException("系统中间账户不存在");
        }

        return account;
    }

    // 保存钱包现金和积分流水
    private void saveTransaction(
            Wallet wallet,
            String type,
            BigDecimal amount,
            BigDecimal before,
            BigDecimal after,
            Integer pointsChange,
            Integer pointsBefore,
            Long orderId,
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

        transaction.setPointsChange(
                pointsChange == null ? 0 : pointsChange
        );

        transaction.setPointsBefore(
                pointsBefore == null ? 0 : pointsBefore
        );

        transaction.setRelatedOrderId(orderId);
        transaction.setOperatorId(null);
        transaction.setDescription(description);
        transaction.setCreateTime(LocalDateTime.now());

        walletTransactionMapper.insert(transaction);
    }

    // 买家支付订单，支持使用积分抵扣
    @Transactional(rollbackFor = Exception.class)
    public void holdOrderFunds(Order order, Integer pointsUsed) {

        if (order == null || order.getId() == null) {
            throw new IllegalArgumentException("订单信息不能为空");
        }

        if (pointsUsed == null) {
            pointsUsed = 0;
        }

        if (pointsUsed < 0 || pointsUsed % 100 != 0) {
            throw new IllegalArgumentException("使用积分必须是100的正整数倍");
        }

        if (orderFundMapper.selectCount(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, order.getId())
        ) > 0) {
            throw new IllegalArgumentException("该订单已经存在资金记录");
        }

        // 订单原始金额
        BigDecimal grossAmount = order.getTotalAmount();

        if (grossAmount == null || grossAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("订单金额必须大于0");
        }

        // 100积分抵扣1元
        BigDecimal discountAmount = BigDecimal.valueOf(pointsUsed / 100);

        if (discountAmount.compareTo(grossAmount) > 0) {
            throw new IllegalArgumentException("积分抵扣金额不能超过订单金额");
        }

        // 实际支付金额
        BigDecimal payAmount = grossAmount.subtract(discountAmount)
                .setScale(2, RoundingMode.HALF_UP);

        User seller = userMapper.selectById(order.getSellerId());

        if (seller == null) {
            throw new IllegalArgumentException("订单卖家不存在");
        }

        // 根据卖家角色计算平台手续费
        BigDecimal feeRate;

        if ("MERCHANT".equals(seller.getRole())) {

            // 商家按照当前等级收取手续费
            feeRate = getFeeRate(seller.getMerchantLevel());

        } else if ("USER".equals(seller.getRole())) {

            // 个人用户不收取手续费
            feeRate = BigDecimal.ZERO;

        } else {
            throw new IllegalArgumentException("卖家角色不正确");
        }

        // 计算平台手续费
        BigDecimal feeAmount = payAmount.multiply(feeRate)
                .setScale(2, RoundingMode.HALF_UP);

        // 卖家实际所得
        BigDecimal sellerAmount = payAmount.subtract(feeAmount);
        // 锁定买家钱包
        Wallet buyerWallet = lockWallet(order.getBuyerId());

        BigDecimal buyerBefore = buyerWallet.getBalance();

        if (buyerBefore == null || buyerBefore.compareTo(payAmount) < 0) {
            throw new IllegalArgumentException("钱包余额不足，请先充值");
        }

        Integer currentPoints = buyerWallet.getPoints() == null
                ? 0 : buyerWallet.getPoints();

        if (currentPoints < pointsUsed) {
            throw new IllegalArgumentException("钱包积分不足");
        }

        BigDecimal buyerAfter = buyerBefore.subtract(payAmount);

        // 锁定系统中间账户
        lockPlatformAccount();

        // 扣除买家实际支付金额和使用的积分
        int buyerUpdated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, buyerWallet.getId())
                        .ge(Wallet::getBalance, payAmount)
                        .ge(Wallet::getPoints, pointsUsed)
                        .set(Wallet::getBalance, buyerAfter)
                        .setSql("points = COALESCE(points, 0) - " + pointsUsed)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (buyerUpdated != 1) {
            throw new IllegalArgumentException("买家钱包扣款或积分扣除失败");
        }

        // 将实际支付金额放入系统暂存账户
        int platformUpdated = platformAccountMapper.update(
                null,
                new LambdaUpdateWrapper<PlatformAccount>()
                        .eq(PlatformAccount::getId, PLATFORM_ACCOUNT_ID)
                        .setSql("escrow_balance = escrow_balance + " + payAmount.toPlainString())
                        .set(PlatformAccount::getUpdateTime, LocalDateTime.now())
        );

        if (platformUpdated != 1) {
            throw new IllegalArgumentException("系统资金暂存失败");
        }

        // 保存订单资金记录
        OrderFund fund = new OrderFund();

        fund.setOrderId(order.getId());
        fund.setBuyerId(order.getBuyerId());
        fund.setSellerId(order.getSellerId());
        fund.setGrossAmount(grossAmount);
        fund.setPointsUsed(pointsUsed);
        fund.setDiscountAmount(discountAmount);
        fund.setPayAmount(payAmount);
        fund.setFeeRate(feeRate);
        fund.setFeeAmount(feeAmount);
        fund.setSellerAmount(sellerAmount);
        fund.setFundStatus("HELD");
        fund.setHeldTime(LocalDateTime.now());

        orderFundMapper.insert(fund);

        // 记录买家实际支付流水
        saveTransaction(
                buyerWallet,
                "PAYMENT",
                payAmount,
                buyerBefore,
                buyerAfter,
                -pointsUsed,
                currentPoints,
                order.getId(),
                "订单支付，原金额：" + grossAmount
                        + "元，积分抵扣：" + discountAmount
                        + "元，实际支付：" + payAmount + "元"
        );
    }

    // 兼容不使用积分的旧调用
    @Transactional(rollbackFor = Exception.class)
    public void holdOrderFunds(Order order) {
        holdOrderFunds(order, 0);
    }

    // 订单取消或卖家拒绝时，退还买家资金和积分
    @Transactional(rollbackFor = Exception.class)
    public void refundOrderFunds(Long orderId) {

        OrderFund fund = orderFundMapper.selectOne(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, orderId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (fund == null) {
            throw new IllegalArgumentException("订单资金记录不存在");
        }

        if ("REFUNDED".equals(fund.getFundStatus())) {
            return;
        }

        if (!"HELD".equals(fund.getFundStatus())) {
            throw new IllegalArgumentException("当前资金状态不允许退款");
        }

        Wallet buyerWallet = lockWallet(fund.getBuyerId());
        lockPlatformAccount();

        // 兼容历史资金记录
        BigDecimal payAmount = fund.getPayAmount() == null
                ? fund.getGrossAmount() : fund.getPayAmount();

        Integer pointsUsed = fund.getPointsUsed() == null
                ? 0 : fund.getPointsUsed();

        BigDecimal before = buyerWallet.getBalance();
        BigDecimal after = before.add(payAmount);

        Integer pointsBefore = buyerWallet.getPoints() == null
                ? 0 : buyerWallet.getPoints();

        // 从系统暂存账户退回实际支付金额
        int platformUpdated = platformAccountMapper.update(
                null,
                new LambdaUpdateWrapper<PlatformAccount>()
                        .eq(PlatformAccount::getId, PLATFORM_ACCOUNT_ID)
                        .ge(PlatformAccount::getEscrowBalance, payAmount)
                        .setSql("escrow_balance = escrow_balance - " + payAmount.toPlainString())
                        .set(PlatformAccount::getUpdateTime, LocalDateTime.now())
        );

        if (platformUpdated != 1) {
            throw new IllegalArgumentException("系统暂存资金不足，退款失败");
        }

        // 退还买家现金，并恢复使用的积分
        int walletUpdated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, buyerWallet.getId())
                        .set(Wallet::getBalance, after)
                        .setSql("points = COALESCE(points, 0) + " + pointsUsed)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (walletUpdated != 1) {
            throw new IllegalArgumentException("买家退款或积分返还失败");
        }

        // 更新资金状态，防止重复退款
        int fundUpdated = orderFundMapper.update(
                null,
                new LambdaUpdateWrapper<OrderFund>()
                        .eq(OrderFund::getId, fund.getId())
                        .eq(OrderFund::getFundStatus, "HELD")
                        .set(OrderFund::getFundStatus, "REFUNDED")
        );

        if (fundUpdated != 1) {
            throw new IllegalArgumentException("订单资金状态更新失败");
        }

        saveTransaction(
                buyerWallet,
                "REFUND",
                payAmount,
                before,
                after,
                pointsUsed,
                pointsBefore,
                orderId,
                "订单取消或拒绝，退还实际支付金额，并返还"
                        + pointsUsed + "积分"
        );
    }

    // 买家确认收货后，结算给卖家并发放买家积分
    @Transactional(rollbackFor = Exception.class)
    public void settleOrderFunds(Long orderId) {

        OrderFund fund = orderFundMapper.selectOne(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getOrderId, orderId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        // 兼容资金托管功能启用前创建的旧订单
        if (fund == null) {
            return;
        }

        // 防止重复结算和重复发放积分
        if ("SETTLED".equals(fund.getFundStatus())) {
            return;
        }

        if (!"HELD".equals(fund.getFundStatus())) {
            throw new IllegalArgumentException("当前资金状态不允许结算");
        }

        // 锁定买家和卖家钱包
        Wallet buyerWallet = lockWallet(fund.getBuyerId());
        Wallet sellerWallet = lockWallet(fund.getSellerId());

        lockPlatformAccount();

        // 兼容历史资金记录
        BigDecimal payAmount = fund.getPayAmount() == null
                ? fund.getGrossAmount() : fund.getPayAmount();

        BigDecimal sellerAmount = fund.getSellerAmount();
        BigDecimal feeAmount = fund.getFeeAmount();

        BigDecimal sellerBefore = sellerWallet.getBalance();
        BigDecimal sellerAfter = sellerBefore.add(sellerAmount);

        Integer buyerPointsBefore = buyerWallet.getPoints() == null
                ? 0 : buyerWallet.getPoints();

        // 按实际支付金额发放积分：1元获得1积分，不足1元向下取整
        int earnedPoints = payAmount
                .setScale(0, RoundingMode.DOWN)
                .intValueExact();

        // 从系统暂存账户扣除实际支付金额，累计平台手续费
        int platformUpdated = platformAccountMapper.update(
                null,
                new LambdaUpdateWrapper<PlatformAccount>()
                        .eq(PlatformAccount::getId, PLATFORM_ACCOUNT_ID)
                        .ge(PlatformAccount::getEscrowBalance, payAmount)
                        .setSql("escrow_balance = escrow_balance - " + payAmount.toPlainString())
                        .setSql("total_fee_income = total_fee_income + " + feeAmount.toPlainString())
                        .set(PlatformAccount::getUpdateTime, LocalDateTime.now())
        );

        if (platformUpdated != 1) {
            throw new IllegalArgumentException("系统暂存资金不足，结算失败");
        }

        // 增加商家钱包余额
        int sellerUpdated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, sellerWallet.getId())
                        .set(Wallet::getBalance, sellerAfter)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (sellerUpdated != 1) {
            throw new IllegalArgumentException("商家收款失败");
        }

        // 更新买家累计消费金额和积分
        int buyerUpdated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, buyerWallet.getId())
                        .setSql(
                                "total_consumption = COALESCE(total_consumption, 0) + "
                                        + payAmount.toPlainString()
                        )
                        .setSql(
                                "points = COALESCE(points, 0) + " + earnedPoints
                        )
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (buyerUpdated != 1) {
            throw new IllegalArgumentException("买家消费统计或积分更新失败");
        }

        // 更新订单资金状态，防止重复结算
        int fundUpdated = orderFundMapper.update(
                null,
                new LambdaUpdateWrapper<OrderFund>()
                        .eq(OrderFund::getId, fund.getId())
                        .eq(OrderFund::getFundStatus, "HELD")
                        .set(OrderFund::getFundStatus, "SETTLED")
                        .set(OrderFund::getSettledTime, LocalDateTime.now())
        );

        if (fundUpdated != 1) {
            throw new IllegalArgumentException("订单资金状态更新失败");
        }

        // 记录商家结算流水
        saveTransaction(
                sellerWallet,
                "SETTLEMENT",
                sellerAmount,
                sellerBefore,
                sellerAfter,
                0,
                sellerWallet.getPoints(),
                orderId,
                "订单结算，已扣除平台手续费"
        );

        // 记录买家获得积分的流水
        saveTransaction(
                buyerWallet,
                "POINTS_EARN",
                BigDecimal.ZERO,
                buyerWallet.getBalance(),
                buyerWallet.getBalance(),
                earnedPoints,
                buyerPointsBefore,
                orderId,
                "订单完成，获得" + earnedPoints + "积分"
        );
    }
}
