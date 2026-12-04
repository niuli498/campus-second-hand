
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.MerchantReview;
import com.campus.secondhand.entity.OrderFund;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.MerchantReviewMapper;
import com.campus.secondhand.mapper.OrderFundMapper;
import com.campus.secondhand.mapper.UserMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/merchant-level")
public class MerchantLevelAdminController {

    private final UserMapper userMapper;
    private final OrderFundMapper orderFundMapper;
    private final MerchantReviewMapper merchantReviewMapper;

    public MerchantLevelAdminController(
            UserMapper userMapper,
            OrderFundMapper orderFundMapper,
            MerchantReviewMapper merchantReviewMapper) {
        this.userMapper = userMapper;
        this.orderFundMapper = orderFundMapper;
        this.merchantReviewMapper = merchantReviewMapper;
    }

    // 检查管理员身份
    private boolean isAdmin(HttpServletRequest request) {
        Object userIdObject = request.getAttribute("userId");

        if (userIdObject == null) {
            return false;
        }

        User admin = userMapper.selectById(
                Long.valueOf(userIdObject.toString())
        );

        return admin != null && "ADMIN".equals(admin.getRole());
    }

    // 管理员查看所有商家的等级和经营数据
    @GetMapping("/list")
    public ResponseEntity<?> getMerchantList(
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以查看商家等级"));
        }

        List<User> merchants = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, "MERCHANT")
                        .orderByAsc(User::getId)
        );

        List<Map<String, Object>> result = new ArrayList<>();

        for (User merchant : merchants) {

            Long merchantId = merchant.getId();

            List<OrderFund> funds = orderFundMapper.selectList(
                    new LambdaQueryWrapper<OrderFund>()
                            .eq(OrderFund::getSellerId, merchantId)
            );

            BigDecimal totalTradeAmount = BigDecimal.ZERO;
            int settledOrderCount = 0;
            int pendingOrderCount = 0;

            for (OrderFund fund : funds) {

                if ("SETTLED".equals(fund.getFundStatus())) {
                    settledOrderCount++;

                    if (fund.getPayAmount() != null) {
                        totalTradeAmount =
                                totalTradeAmount.add(fund.getPayAmount());
                    }

                } else if ("HELD".equals(fund.getFundStatus())) {
                    pendingOrderCount++;
                }
            }

            List<MerchantReview> reviews =
                    merchantReviewMapper.selectList(
                            new LambdaQueryWrapper<MerchantReview>()
                                    .eq(MerchantReview::getMerchantId, merchantId)
                    );

            long totalReviews = reviews.size();

            long positiveReviews = reviews.stream()
                    .filter(review -> review.getRating() != null
                            && review.getRating() >= 4)
                    .count();

            double positiveRate = totalReviews == 0
                    ? 0.0
                    : positiveReviews * 100.0 / totalReviews;

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("merchantId", merchantId);
            item.put("merchantName", merchant.getUsername());
            item.put("merchantLevel", merchant.getMerchantLevel());
            item.put("totalTradeAmount", totalTradeAmount);
            item.put("settledOrderCount", settledOrderCount);
            item.put("pendingOrderCount", pendingOrderCount);
            item.put("totalReviews", totalReviews);
            item.put("positiveReviews", positiveReviews);
            item.put("positiveRate",
                    BigDecimal.valueOf(positiveRate)
                            .setScale(2, java.math.RoundingMode.HALF_UP));

            result.add(item);
        }

        return ResponseEntity.ok(result);
    }

    // 根据交易额和好评率计算商家建议等级
    private int calculateSuggestedLevel(
            BigDecimal totalTradeAmount,
            BigDecimal positiveRate,
            long totalReviews) {

        // 没有评价时，不建议升级
        if (totalReviews == 0) {
            return 1;
        }

        if (totalTradeAmount.compareTo(new BigDecimal("50000")) >= 0
                && positiveRate.compareTo(new BigDecimal("95")) >= 0) {
            return 5;
        }

        if (totalTradeAmount.compareTo(new BigDecimal("20000")) >= 0
                && positiveRate.compareTo(new BigDecimal("90")) >= 0) {
            return 4;
        }

        if (totalTradeAmount.compareTo(new BigDecimal("5000")) >= 0
                && positiveRate.compareTo(new BigDecimal("85")) >= 0) {
            return 3;
        }

        if (totalTradeAmount.compareTo(new BigDecimal("1000")) >= 0
                && positiveRate.compareTo(new BigDecimal("80")) >= 0) {
            return 2;
        }

        return 1;
    }

    // 管理员查看商家的动态等级建议
    @GetMapping("/suggestions")
    public ResponseEntity<?> getMerchantLevelSuggestions(
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以查看等级建议"));
        }

        List<User> merchants = userMapper.selectList(
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, "MERCHANT")
                        .orderByAsc(User::getId)
        );

        List<Map<String, Object>> result = new ArrayList<>();

        for (User merchant : merchants) {

            Long merchantId = merchant.getId();

            List<OrderFund> funds = orderFundMapper.selectList(
                    new LambdaQueryWrapper<OrderFund>()
                            .eq(OrderFund::getSellerId, merchantId)
            );

            BigDecimal totalTradeAmount = BigDecimal.ZERO;

            for (OrderFund fund : funds) {
                if ("SETTLED".equals(fund.getFundStatus())
                        && fund.getPayAmount() != null) {
                    totalTradeAmount =
                            totalTradeAmount.add(fund.getPayAmount());
                }
            }

            List<MerchantReview> reviews =
                    merchantReviewMapper.selectList(
                            new LambdaQueryWrapper<MerchantReview>()
                                    .eq(MerchantReview::getMerchantId, merchantId)
                    );

            long totalReviews = reviews.size();

            long positiveReviews = reviews.stream()
                    .filter(review -> review.getRating() != null
                            && review.getRating() >= 4)
                    .count();

            BigDecimal positiveRate = totalReviews == 0
                    ? BigDecimal.ZERO
                    : BigDecimal.valueOf(positiveReviews)
                    .multiply(new BigDecimal("100"))
                    .divide(
                            BigDecimal.valueOf(totalReviews),
                            2,
                            java.math.RoundingMode.HALF_UP
                    );

            int suggestedLevel = calculateSuggestedLevel(
                    totalTradeAmount,
                    positiveRate,
                    totalReviews
            );

            Map<String, Object> item = new LinkedHashMap<>();

            item.put("merchantId", merchantId);
            item.put("merchantName", merchant.getUsername());
            item.put("currentLevel", merchant.getMerchantLevel());
            item.put("suggestedLevel", suggestedLevel);
            item.put("totalTradeAmount", totalTradeAmount);
            item.put("totalReviews", totalReviews);
            item.put("positiveReviews", positiveReviews);
            item.put("positiveRate", positiveRate);
            item.put("needAdjustment",
                    merchant.getMerchantLevel() == null
                            || !merchant.getMerchantLevel().equals(suggestedLevel));

            result.add(item);
        }

        return ResponseEntity.ok(result);
    }

    // 管理员确认并应用系统建议等级
    @PutMapping("/{merchantId}/apply-suggestion")
    public ResponseEntity<?> applySuggestedLevel(
            @PathVariable Long merchantId,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以调整商家等级"));
        }

        // 查询商家
        User merchant = userMapper.selectById(merchantId);

        if (merchant == null
                || !"MERCHANT".equals(merchant.getRole())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商家不存在"));
        }

        // 统计已结算交易额
        List<OrderFund> funds = orderFundMapper.selectList(
                new LambdaQueryWrapper<OrderFund>()
                        .eq(OrderFund::getSellerId, merchantId)
        );

        BigDecimal totalTradeAmount = BigDecimal.ZERO;

        for (OrderFund fund : funds) {
            if ("SETTLED".equals(fund.getFundStatus())
                    && fund.getPayAmount() != null) {
                totalTradeAmount =
                        totalTradeAmount.add(fund.getPayAmount());
            }
        }

        // 统计商家评价
        List<MerchantReview> reviews =
                merchantReviewMapper.selectList(
                        new LambdaQueryWrapper<MerchantReview>()
                                .eq(MerchantReview::getMerchantId, merchantId)
                );

        long totalReviews = reviews.size();

        long positiveReviews = reviews.stream()
                .filter(review -> review.getRating() != null
                        && review.getRating() >= 4)
                .count();

        BigDecimal positiveRate = totalReviews == 0
                ? BigDecimal.ZERO
                : BigDecimal.valueOf(positiveReviews)
                .multiply(new BigDecimal("100"))
                .divide(
                        BigDecimal.valueOf(totalReviews),
                        2,
                        java.math.RoundingMode.HALF_UP
                );

        // 重新计算建议等级，避免使用过期数据
        int suggestedLevel = calculateSuggestedLevel(
                totalTradeAmount,
                positiveRate,
                totalReviews
        );

        Integer oldLevel = merchant.getMerchantLevel();

        // 保存建议等级
        merchant.setMerchantLevel(suggestedLevel);
        merchant.setUpdateTime(LocalDateTime.now());

        int rows = userMapper.updateById(merchant);

        if (rows <= 0) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "等级调整失败"));
        }

        Map<String, Object> result = new LinkedHashMap<>();

        result.put("message", "已成功应用系统建议等级");
        result.put("merchantId", merchantId);
        result.put("oldLevel", oldLevel);
        result.put("newLevel", suggestedLevel);
        result.put("totalTradeAmount", totalTradeAmount);
        result.put("positiveRate", positiveRate);

        return ResponseEntity.ok(result);
    }

    // 管理员手动设置商家等级
    @PutMapping("/{merchantId}")
    public ResponseEntity<?> updateMerchantLevel(
            @PathVariable Long merchantId,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        if (!isAdmin(request)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "只有管理员可以修改商家等级"));
        }

        if (body.get("merchantLevel") == null) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商家等级不能为空"));
        }

        int level;

        try {
            level = Integer.parseInt(
                    body.get("merchantLevel").toString()
            );
        } catch (NumberFormatException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商家等级格式错误"));
        }

        if (level < 1 || level > 5) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商家等级必须为1至5级"));
        }

        User merchant = userMapper.selectById(merchantId);

        if (merchant == null
                || !"MERCHANT".equals(merchant.getRole())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商家不存在"));
        }

        merchant.setMerchantLevel(level);
        merchant.setUpdateTime(LocalDateTime.now());

        int rows = userMapper.updateById(merchant);

        if (rows > 0) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("message", "商家等级调整成功");
            result.put("merchantId", merchantId);
            result.put("merchantLevel", level);

            return ResponseEntity.ok(result);
        }

        return ResponseEntity.internalServerError()
                .body(Map.of("message", "商家等级调整失败"));
    }
}

