
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.Wallet;
import com.campus.secondhand.entity.WalletTransaction;
import com.campus.secondhand.entity.PlatformAccount;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.WalletMapper;
import com.campus.secondhand.mapper.WalletTransactionMapper;
import com.campus.secondhand.mapper.PlatformAccountMapper;
import com.campus.secondhand.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/admin/funds")
public class AdminFundController {

    private final WalletMapper walletMapper;
    private final WalletTransactionMapper transactionMapper;
    private final PlatformAccountMapper platformAccountMapper;
    private final UserMapper userMapper;

    // 允许的流水类型
    private static final Set<String> VALID_TRANSACTION_TYPES = Set.of(
            "RECHARGE",
            "PAYMENT",
            "REFUND",
            "SETTLEMENT",
            "FEE",
            "POINTS",
            "ADJUSTMENT",
            "FREEZE",
            "UNFREEZE"
    );

    public AdminFundController(
            WalletMapper walletMapper,
            WalletTransactionMapper transactionMapper,
            PlatformAccountMapper platformAccountMapper,
            UserMapper userMapper) {

        this.walletMapper = walletMapper;
        this.transactionMapper = transactionMapper;
        this.platformAccountMapper = platformAccountMapper;
        this.userMapper = userMapper;
    }

    // 管理员权限验证
    private boolean isAdmin(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");

        return userId != null && "ADMIN".equalsIgnoreCase(role);
    }

    // 资金概况
    @GetMapping("/overview")
    public ResponseEntity<?> getOverview(HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权访问资金管理"));
        }

        PlatformAccount account = platformAccountMapper.selectById(1L);

        List<Wallet> wallets = walletMapper.selectList(null);

        BigDecimal totalBalance = BigDecimal.ZERO;
        BigDecimal totalFrozenBalance = BigDecimal.ZERO;
        long totalPoints = 0;

        for (Wallet wallet : wallets) {
            if (wallet.getBalance() != null) {
                totalBalance = totalBalance.add(wallet.getBalance());
            }

            if (wallet.getFrozenBalance() != null) {
                totalFrozenBalance =
                        totalFrozenBalance.add(wallet.getFrozenBalance());
            }

            if (wallet.getPoints() != null) {
                totalPoints += wallet.getPoints();
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("walletCount", wallets.size());
        result.put("totalBalance", totalBalance);
        result.put("totalFrozenBalance", totalFrozenBalance);
        result.put("totalPoints", totalPoints);

        result.put(
                "escrowBalance",
                account == null || account.getEscrowBalance() == null
                        ? BigDecimal.ZERO
                        : account.getEscrowBalance()
        );

        result.put(
                "totalFeeIncome",
                account == null || account.getTotalFeeIncome() == null
                        ? BigDecimal.ZERO
                        : account.getTotalFeeIncome()
        );

        return ResponseEntity.ok(result);
    }

    // 查询所有用户钱包
    @GetMapping("/wallets")
    public ResponseEntity<?> getWallets(HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权查看用户钱包"));
        }

        List<Wallet> wallets = walletMapper.selectList(
                new LambdaQueryWrapper<Wallet>()
                        .orderByDesc(Wallet::getUpdateTime)
        );

        List<Map<String, Object>> result = new ArrayList<>();

        for (Wallet wallet : wallets) {

            Map<String, Object> item = new LinkedHashMap<>();

            User user = userMapper.selectById(wallet.getUserId());

            item.put("id", wallet.getId());
            item.put("userId", wallet.getUserId());
            item.put("username",
                    user == null ? "未知用户" : user.getUsername());
            item.put("phone",
                    user == null ? "" : user.getPhone());
            item.put("role",
                    user == null ? "" : user.getRole());

            item.put("balance", wallet.getBalance());
            item.put("frozenBalance", wallet.getFrozenBalance());
            item.put("points", wallet.getPoints());
            item.put("totalRecharge", wallet.getTotalRecharge());
            item.put("totalConsumption", wallet.getTotalConsumption());
            item.put("updateTime", wallet.getUpdateTime());

            result.add(item);
        }

        return ResponseEntity.ok(result);
    }

    // 查询资金流水，可按用户、流水类型筛选
    @GetMapping("/transactions")
    public ResponseEntity<?> getTransactions(
            @RequestParam(name = "userId", required = false) Long userId,
            @RequestParam(name = "transactionType", required = false)
            String transactionType,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权查看资金流水"));
        }

        LambdaQueryWrapper<WalletTransaction> wrapper =
                new LambdaQueryWrapper<>();

        // 用户筛选
        if (userId != null) {
            wrapper.eq(WalletTransaction::getUserId, userId);
        }

        // 流水类型筛选
        if (transactionType != null && !transactionType.isBlank()) {

            String type = transactionType.trim().toUpperCase();

            if (!"ALL".equals(type)) {

                if (!VALID_TRANSACTION_TYPES.contains(type)) {
                    return ResponseEntity.badRequest()
                            .body(Map.of(
                                    "message",
                                    "不支持的资金流水类型：" + type
                            ));
                }

                wrapper.eq(
                        WalletTransaction::getTransactionType,
                        type
                );
            }
        }

        wrapper.orderByDesc(WalletTransaction::getCreateTime);

        List<WalletTransaction> transactions =
                transactionMapper.selectList(wrapper);

        List<Map<String, Object>> result = new ArrayList<>();

        for (WalletTransaction transaction : transactions) {

            Map<String, Object> item = new LinkedHashMap<>();

            User user = userMapper.selectById(transaction.getUserId());

            item.put("id", transaction.getId());
            item.put("walletId", transaction.getWalletId());
            item.put("userId", transaction.getUserId());

            item.put("username",
                    user == null ? "未知用户" : user.getUsername());
            item.put("phone",
                    user == null ? "" : user.getPhone());

            item.put("transactionNo", transaction.getTransactionNo());
            item.put("transactionType", transaction.getTransactionType());
            item.put("amount", transaction.getAmount());
            item.put("balanceBefore", transaction.getBalanceBefore());
            item.put("balanceAfter", transaction.getBalanceAfter());

            item.put("pointsChange", transaction.getPointsChange());
            item.put("pointsBefore", transaction.getPointsBefore());

            item.put("relatedOrderId", transaction.getRelatedOrderId());
            item.put("operatorId", transaction.getOperatorId());
            item.put("description", transaction.getDescription());
            item.put("createTime", transaction.getCreateTime());

            result.add(item);
        }

        return ResponseEntity.ok(result);
    }
}
