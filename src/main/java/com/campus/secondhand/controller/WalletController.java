
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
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
import com.campus.secondhand.service.WalletService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/wallet")
public class WalletController {

    private final WalletService walletService;
    private final UserMapper userMapper;
    private final WalletTransactionMapper walletTransactionMapper;
    private final PlatformAccountMapper platformAccountMapper;
    private final WalletMapper walletMapper;
    private final OrderFundMapper orderFundMapper;

    public WalletController(
            WalletService walletService,
            UserMapper userMapper,
            WalletTransactionMapper walletTransactionMapper,
            PlatformAccountMapper platformAccountMapper,
            WalletMapper walletMapper,
            OrderFundMapper orderFundMapper) {
        this.walletService = walletService;
        this.userMapper = userMapper;
        this.walletTransactionMapper = walletTransactionMapper;
        this.platformAccountMapper = platformAccountMapper;
        this.walletMapper = walletMapper;
        this.orderFundMapper = orderFundMapper;
    }

    // 查询当前用户钱包
    @GetMapping
    public ResponseEntity<?> getWallet(HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        Wallet wallet = walletService.getWallet(userId);

        if (wallet == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "钱包不存在"));
        }

        BigDecimal balance = wallet.getBalance() == null
                ? BigDecimal.ZERO : wallet.getBalance();

        BigDecimal frozenBalance = wallet.getFrozenBalance() == null
                ? BigDecimal.ZERO : wallet.getFrozenBalance();

        Integer points = wallet.getPoints() == null
                ? 0 : wallet.getPoints();

        BigDecimal totalRecharge = wallet.getTotalRecharge() == null
                ? BigDecimal.ZERO : wallet.getTotalRecharge();

        BigDecimal totalConsumption = wallet.getTotalConsumption() == null
                ? BigDecimal.ZERO : wallet.getTotalConsumption();

        BigDecimal redeemableAmount = BigDecimal.valueOf(points / 100);

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("userId", userId);
        result.put("balance", balance);
        result.put("frozenBalance", frozenBalance);
        result.put("availableBalance", balance);
        result.put("points", points);
        result.put("redeemableAmount", redeemableAmount);
        result.put("totalRecharge", totalRecharge);
        result.put("totalConsumption", totalConsumption);
        result.put("pointsRule", "100积分抵扣1元");

        return ResponseEntity.ok(result);
    }

    // 查询当前登录用户的钱包交易流水
    @GetMapping("/transactions")
    public ResponseEntity<?> getTransactions(HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");

        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        List<WalletTransaction> transactions =
                walletTransactionMapper.selectList(
                        new LambdaQueryWrapper<WalletTransaction>()
                                .eq(WalletTransaction::getUserId, userId)
                                .orderByDesc(WalletTransaction::getCreateTime)
                                .orderByDesc(WalletTransaction::getId)
                );

        return ResponseEntity.ok(transactions);
    }

    // 管理员为指定用户充值
    @PostMapping("/recharge")
    public ResponseEntity<?> recharge(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        Long adminId = (Long) request.getAttribute("userId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User admin = userMapper.selectById(adminId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以进行充值"));
        }

        BigDecimal amount;
        Long userId;

        try {
            if (body.get("userId") == null || body.get("amount") == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "用户ID和充值金额不能为空"));
            }

            userId = Long.valueOf(body.get("userId").toString());
            amount = new BigDecimal(body.get("amount").toString());

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "用户ID或充值金额格式错误"));
        }

        if (userId <= 0 || amount.compareTo(BigDecimal.ZERO) <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "用户ID和充值金额必须大于0"));
        }

        try {
            walletService.recharge(userId, amount, adminId);

            return ResponseEntity.ok(
                    Map.of("message", "充值成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // 管理员查询平台资金账户
    @GetMapping("/platform-account")
    public ResponseEntity<?> getPlatformAccount(HttpServletRequest request) {

        Long adminId = (Long) request.getAttribute("userId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User admin = userMapper.selectById(adminId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以查看平台资金账户"));
        }

        PlatformAccount account = platformAccountMapper.selectById(1L);

        if (account == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "平台资金账户不存在"));
        }

        BigDecimal escrowBalance = account.getEscrowBalance() == null
                ? BigDecimal.ZERO : account.getEscrowBalance();

        BigDecimal totalFeeIncome = account.getTotalFeeIncome() == null
                ? BigDecimal.ZERO : account.getTotalFeeIncome();

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("accountId", account.getId());
        result.put("escrowBalance", escrowBalance);
        result.put("totalFeeIncome", totalFeeIncome);
        result.put("totalAssets", escrowBalance.add(totalFeeIncome));
        result.put("description", "托管余额为尚未结算的订单资金，手续费收入为平台已获得的交易手续费");

        return ResponseEntity.ok(result);
    }

    // 管理员查询所有用户的钱包
    @GetMapping("/admin/list")
    public ResponseEntity<?> getAllWallets(HttpServletRequest request) {

        Long adminId = (Long) request.getAttribute("userId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User admin = userMapper.selectById(adminId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以查看所有用户的钱包"));
        }

        List<Wallet> wallets = walletMapper.selectList(
                new LambdaQueryWrapper<Wallet>()
                        .orderByAsc(Wallet::getUserId)
        );

        return ResponseEntity.ok(wallets);
    }

    // 管理员查询全平台充值记录
    @GetMapping("/admin/recharges")
    public ResponseEntity<?> getAllRechargeRecords(
            HttpServletRequest request) {

        Long adminId = (Long) request.getAttribute("userId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User admin = userMapper.selectById(adminId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以查看充值记录"));
        }

        List<WalletTransaction> records =
                walletTransactionMapper.selectList(
                        new LambdaQueryWrapper<WalletTransaction>()
                                .eq(WalletTransaction::getTransactionType, "RECHARGE")
                                .orderByDesc(WalletTransaction::getCreateTime)
                                .orderByDesc(WalletTransaction::getId)
                );

        return ResponseEntity.ok(records);
    }

    // 管理员调整用户钱包余额
    @PutMapping("/admin/adjust")
    public ResponseEntity<?> adjustBalance(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        Long adminId = (Long) request.getAttribute("userId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User admin = userMapper.selectById(adminId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以调整用户钱包余额"));
        }

        Long userId;
        BigDecimal amount;
        String reason;

        try {
            if (body.get("userId") == null
                    || body.get("amount") == null
                    || body.get("reason") == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "用户ID、调整金额和调整原因不能为空"));
            }

            userId = Long.valueOf(body.get("userId").toString());
            amount = new BigDecimal(body.get("amount").toString());
            reason = body.get("reason").toString();

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "请求参数格式错误"));
        }

        if (userId <= 0) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "用户ID必须大于0"));
        }

        try {
            walletService.adjustBalance(userId, amount, adminId, reason);

            return ResponseEntity.ok(
                    Map.of("message", "钱包余额调整成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }


    // 管理员查询所有商家的资金统计
    @GetMapping("/admin/merchant-statistics")
    public ResponseEntity<?> getAllMerchantStatistics(
            HttpServletRequest request) {

        Long adminId = (Long) request.getAttribute("userId");

        if (adminId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User admin = userMapper.selectById(adminId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以查看商家资金统计"));
        }

        // 查询全部商家
        List<User> merchants = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, "MERCHANT")
                        .orderByAsc(User::getId)
        );

        // 查询全部订单资金记录
        List<OrderFund> funds = orderFundMapper.selectList(
                new LambdaQueryWrapper<OrderFund>()
                        .orderByDesc(OrderFund::getId)
        );

        // 按商家ID统计
        Map<Long, List<OrderFund>> fundMap = new LinkedHashMap<>();

        for (OrderFund fund : funds) {
            fundMap.computeIfAbsent(
                    fund.getSellerId(),
                    key -> new java.util.ArrayList<>()
            ).add(fund);
        }

        List<Map<String, Object>> resultList = new java.util.ArrayList<>();

        BigDecimal platformFeeTotal = BigDecimal.ZERO;
        BigDecimal pendingSettlementTotal = BigDecimal.ZERO;
        BigDecimal settledIncomeTotal = BigDecimal.ZERO;
        BigDecimal tradeAmountTotal = BigDecimal.ZERO;

        for (User merchant : merchants) {

            Long merchantId = merchant.getId();

            List<OrderFund> merchantFunds =
                    fundMap.getOrDefault(
                            merchantId,
                            java.util.Collections.emptyList()
                    );

            BigDecimal totalTradeAmount = BigDecimal.ZERO;
            BigDecimal totalFeeAmount = BigDecimal.ZERO;
            BigDecimal pendingSettlement = BigDecimal.ZERO;
            BigDecimal settledIncome = BigDecimal.ZERO;

            int totalOrderCount = merchantFunds.size();
            int pendingOrderCount = 0;
            int settledOrderCount = 0;
            int refundedOrderCount = 0;

            for (OrderFund fund : merchantFunds) {

                BigDecimal payAmount = fund.getPayAmount() == null
                        ? BigDecimal.ZERO : fund.getPayAmount();

                BigDecimal feeAmount = fund.getFeeAmount() == null
                        ? BigDecimal.ZERO : fund.getFeeAmount();

                BigDecimal sellerAmount = fund.getSellerAmount() == null
                        ? BigDecimal.ZERO : fund.getSellerAmount();

                String status = fund.getFundStatus();

                if (!"REFUNDED".equals(status)) {
                    totalTradeAmount = totalTradeAmount.add(payAmount);
                    totalFeeAmount = totalFeeAmount.add(feeAmount);
                }

                if ("HELD".equals(status) || "FROZEN".equals(status)) {
                    pendingSettlement =
                            pendingSettlement.add(sellerAmount);
                    pendingOrderCount++;

                } else if ("SETTLED".equals(status)) {
                    settledIncome = settledIncome.add(sellerAmount);
                    settledOrderCount++;

                } else if ("REFUNDED".equals(status)) {
                    refundedOrderCount++;
                }
            }

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("merchantId", merchantId);
            item.put("merchantLevel", merchant.getMerchantLevel());

            item.put("totalOrderCount", totalOrderCount);
            item.put("pendingOrderCount", pendingOrderCount);
            item.put("settledOrderCount", settledOrderCount);
            item.put("refundedOrderCount", refundedOrderCount);

            item.put("totalTradeAmount", totalTradeAmount);
            item.put("totalFeeAmount", totalFeeAmount);
            item.put("pendingSettlement", pendingSettlement);
            item.put("settledIncome", settledIncome);

            resultList.add(item);

            tradeAmountTotal = tradeAmountTotal.add(totalTradeAmount);
            platformFeeTotal = platformFeeTotal.add(totalFeeAmount);
            pendingSettlementTotal =
                    pendingSettlementTotal.add(pendingSettlement);
            settledIncomeTotal =
                    settledIncomeTotal.add(settledIncome);
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("merchantCount", merchants.size());
        result.put("totalTradeAmount", tradeAmountTotal);
        result.put("totalFeeAmount", platformFeeTotal);
        result.put("pendingSettlement", pendingSettlementTotal);
        result.put("settledIncome", settledIncomeTotal);

        result.put("merchants", resultList);

        result.put("description",
                "统计所有商家的交易金额、平台手续费、待结算金额和已结算收入");

        return ResponseEntity.ok(result);
    }

    // 商家查询自己的资金统计
    @GetMapping("/merchant/statistics")
    public ResponseEntity<?> getMerchantStatistics(
            HttpServletRequest request) {

        Long merchantId = (Long) request.getAttribute("userId");

        if (merchantId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User merchant = userMapper.selectById(merchantId);

        if (merchant == null || !"MERCHANT".equals(merchant.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有商家可以查看商家资金统计"));
        }

        List<OrderFund> funds = orderFundMapper.selectList(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getSellerId, merchantId)
        );

        BigDecimal totalTradeAmount = BigDecimal.ZERO;
        BigDecimal totalFeeAmount = BigDecimal.ZERO;
        BigDecimal pendingSettlement = BigDecimal.ZERO;
        BigDecimal settledIncome = BigDecimal.ZERO;

        int totalOrderCount = funds.size();
        int pendingOrderCount = 0;
        int settledOrderCount = 0;
        int refundedOrderCount = 0;

        for (OrderFund fund : funds) {

            BigDecimal payAmount = fund.getPayAmount() == null
                    ? BigDecimal.ZERO : fund.getPayAmount();

            BigDecimal feeAmount = fund.getFeeAmount() == null
                    ? BigDecimal.ZERO : fund.getFeeAmount();

            BigDecimal sellerAmount = fund.getSellerAmount() == null
                    ? BigDecimal.ZERO : fund.getSellerAmount();

            if (!"REFUNDED".equals(fund.getFundStatus())) {
                totalTradeAmount = totalTradeAmount.add(payAmount);
                totalFeeAmount = totalFeeAmount.add(feeAmount);
            }

            if ("HELD".equals(fund.getFundStatus())) {
                pendingSettlement = pendingSettlement.add(sellerAmount);
                pendingOrderCount++;
            } else if ("SETTLED".equals(fund.getFundStatus())) {
                settledIncome = settledIncome.add(sellerAmount);
                settledOrderCount++;
            } else if ("REFUNDED".equals(fund.getFundStatus())) {
                refundedOrderCount++;
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("merchantId", merchantId);
        result.put("merchantLevel", merchant.getMerchantLevel());
        result.put("totalOrderCount", totalOrderCount);
        result.put("pendingOrderCount", pendingOrderCount);
        result.put("settledOrderCount", settledOrderCount);
        result.put("refundedOrderCount", refundedOrderCount);
        result.put("totalTradeAmount", totalTradeAmount);
        result.put("totalFeeAmount", totalFeeAmount);
        result.put("pendingSettlement", pendingSettlement);
        result.put("settledIncome", settledIncome);
        result.put("description", "待结算资金为已托管但尚未结算的商家应得金额；已结算收入为扣除平台手续费后实际到账的金额");

        return ResponseEntity.ok(result);
    }


    // 商家查询自己的资金流水
    @GetMapping("/merchant/transactions")
    public ResponseEntity<?> getMerchantTransactions(
            HttpServletRequest request) {

        Long merchantId = (Long) request.getAttribute("userId");

        if (merchantId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        User merchant = userMapper.selectById(merchantId);

        if (merchant == null || !"MERCHANT".equals(merchant.getRole())) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有商家可以查看资金流水"));
        }

        // 只查询当前登录商家的资金记录
        List<OrderFund> transactions = orderFundMapper.selectList(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getSellerId, merchantId)
                        .orderByDesc(OrderFund::getId)
        );

        return ResponseEntity.ok(transactions);
    }

}
