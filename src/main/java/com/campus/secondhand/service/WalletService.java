
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.campus.secondhand.entity.Wallet;
import com.campus.secondhand.entity.WalletTransaction;
import com.campus.secondhand.mapper.WalletMapper;
import com.campus.secondhand.mapper.WalletTransactionMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class WalletService {

    private final WalletMapper walletMapper;
    private final WalletTransactionMapper walletTransactionMapper;

    public WalletService(
            WalletMapper walletMapper,
            WalletTransactionMapper walletTransactionMapper) {
        this.walletMapper = walletMapper;
        this.walletTransactionMapper = walletTransactionMapper;
    }

    // 根据用户ID查询钱包
    public Wallet getWallet(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        Wallet wallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, userId)
        );

        if (wallet == null) {
            throw new IllegalArgumentException("钱包不存在");
        }

        return wallet;
    }

    // 创建用户钱包
    @Transactional(rollbackFor = Exception.class)
    public Wallet createWallet(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        Wallet existing = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, userId)
        );

        if (existing != null) {
            return existing;
        }

        Wallet wallet = new Wallet();
        wallet.setUserId(userId);
        wallet.setBalance(BigDecimal.ZERO);
        wallet.setFrozenBalance(BigDecimal.ZERO);
        wallet.setPoints(0);
        wallet.setTotalRecharge(BigDecimal.ZERO);
        wallet.setTotalConsumption(BigDecimal.ZERO);
        wallet.setCreateTime(LocalDateTime.now());
        wallet.setUpdateTime(LocalDateTime.now());

        walletMapper.insert(wallet);

        return wallet;
    }

    // 管理员为用户充值
    @Transactional(rollbackFor = Exception.class)
    public void recharge(Long userId, BigDecimal amount, Long adminId) {

        if (userId == null || adminId == null) {
            throw new IllegalArgumentException("用户ID或管理员ID不能为空");
        }

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) <= 0
                || amount.scale() > 2) {
            throw new IllegalArgumentException("充值金额必须大于0，且最多保留两位小数");
        }

        Wallet wallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, userId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (wallet == null) {
            throw new IllegalArgumentException("该用户钱包不存在");
        }

        BigDecimal before = wallet.getBalance();
        BigDecimal after = before.add(amount);

        int updated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, wallet.getId())
                        .set(Wallet::getBalance, after)
                        .setSql("total_recharge = total_recharge + " + amount.toPlainString())
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (updated != 1) {
            throw new IllegalArgumentException("充值失败");
        }

        saveTransaction(
                wallet,
                "RECHARGE",
                amount,
                before,
                after,
                0,
                wallet.getPoints(),
                null,
                adminId,
                "管理员充值"
        );
    }

    // 管理员调整用户钱包余额
    // 正数表示增加，负数表示减少
    @Transactional(rollbackFor = Exception.class)
    public void adjustBalance(
            Long userId,
            BigDecimal amount,
            Long adminId,
            String reason) {

        if (userId == null || adminId == null) {
            throw new IllegalArgumentException("用户ID或管理员ID不能为空");
        }

        if (amount == null
                || amount.compareTo(BigDecimal.ZERO) == 0
                || amount.scale() > 2) {
            throw new IllegalArgumentException("调整金额不能为0，且最多保留两位小数");
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new IllegalArgumentException("调整原因不能为空");
        }

        if (reason.trim().length() > 200) {
            throw new IllegalArgumentException("调整原因不能超过200个字符");
        }

        Wallet wallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, userId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (wallet == null) {
            throw new IllegalArgumentException("该用户钱包不存在");
        }

        BigDecimal before = wallet.getBalance() == null
                ? BigDecimal.ZERO : wallet.getBalance();

        BigDecimal frozen = wallet.getFrozenBalance() == null
                ? BigDecimal.ZERO : wallet.getFrozenBalance();

        BigDecimal after = before.add(amount);

        if (after.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("余额不足，不能扣减");
        }

        if (after.compareTo(frozen) < 0) {
            throw new IllegalArgumentException("调整后余额不能低于冻结金额");
        }

        int updated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, wallet.getId())
                        .set(Wallet::getBalance, after)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (updated != 1) {
            throw new IllegalArgumentException("钱包余额调整失败");
        }

        saveTransaction(
                wallet,
                "ADJUSTMENT",
                amount,
                before,
                after,
                0,
                wallet.getPoints(),
                null,
                adminId,
                "管理员余额调整：" + reason.trim()
        );
    }

    // 使用积分抵扣金额：100积分抵扣1元
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal usePoints(Long userId, Integer points) {

        if (userId == null || points == null || points <= 0) {
            throw new IllegalArgumentException("用户ID和积分数量必须有效");
        }

        if (points % 100 != 0) {
            throw new IllegalArgumentException("积分抵扣必须是100的整数倍");
        }

        Wallet wallet = walletMapper.selectOne(
                new LambdaQueryWrapper<Wallet>()
                        .eq(Wallet::getUserId, userId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (wallet == null) {
            throw new IllegalArgumentException("钱包不存在");
        }

        if (wallet.getPoints() == null || wallet.getPoints() < points) {
            throw new IllegalArgumentException("积分不足");
        }

        Integer pointsBefore = wallet.getPoints();
        BigDecimal discount = BigDecimal.valueOf(points / 100);

        int updated = walletMapper.update(
                null,
                new LambdaUpdateWrapper<Wallet>()
                        .eq(Wallet::getId, wallet.getId())
                        .ge(Wallet::getPoints, points)
                        .setSql("points = points - " + points)
                        .set(Wallet::getUpdateTime, LocalDateTime.now())
        );

        if (updated != 1) {
            throw new IllegalArgumentException("积分抵扣失败");
        }

        // 记录独立积分抵扣流水
        saveTransaction(
                wallet,
                "POINTS_DEDUCT",
                BigDecimal.ZERO,
                wallet.getBalance(),
                wallet.getBalance(),
                -points,
                pointsBefore,
                null,
                null,
                "使用" + points + "积分抵扣" + discount + "元"
        );

        return discount;
    }

    // 保存钱包流水，同时记录积分变化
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
        transaction.setPointsChange(
                pointsChange == null ? 0 : pointsChange
        );
        transaction.setPointsBefore(
                pointsBefore == null ? 0 : pointsBefore
        );
        transaction.setRelatedOrderId(orderId);
        transaction.setOperatorId(operatorId);
        transaction.setDescription(description);
        transaction.setCreateTime(LocalDateTime.now());

        walletTransactionMapper.insert(transaction);
    }
}
