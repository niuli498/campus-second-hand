
package com.campus.secondhand.controller;

import com.campus.secondhand.entity.ReturnRequest;
import com.campus.secondhand.service.ReturnRequestService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/return")
public class ReturnRequestController {

    private final ReturnRequestService returnRequestService;

    public ReturnRequestController(ReturnRequestService returnRequestService) {
        this.returnRequestService = returnRequestService;
    }

    // 获取当前登录用户ID
    private Long getUserId(HttpServletRequest request) {
        Object userId = request.getAttribute("userId");

        if (userId == null) {
            throw new IllegalArgumentException("用户未登录");
        }

        if (userId instanceof Long) {
            return (Long) userId;
        }

        return Long.valueOf(userId.toString());
    }

    // 买家申请退货
    @PostMapping("/apply")
    public ResponseEntity<?> applyReturn(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        try {
            Long buyerId = getUserId(request);

            Long orderId = Long.valueOf(body.get("orderId").toString());
            Long orderItemId = Long.valueOf(body.get("orderItemId").toString());

            String reason = body.get("reason") == null
                    ? null : body.get("reason").toString();

            String description = body.get("description") == null
                    ? null : body.get("description").toString();

            ReturnRequest result = returnRequestService.applyReturn(
                    buyerId, orderId, orderItemId, reason, description
            );

            Map<String, Object> response = new HashMap<>();
            response.put("message", "退货申请提交成功，等待商家审核");
            response.put("data", result);

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage() == null
                            ? "退货申请失败" : e.getMessage())
            );
        }
    }

    // 买家查看自己的退货申请
    @GetMapping("/buyer")
    public ResponseEntity<?> getBuyerReturns(HttpServletRequest request) {

        try {
            Long buyerId = getUserId(request);

            List<ReturnRequest> list =
                    returnRequestService.getBuyerReturns(buyerId);

            return ResponseEntity.ok(list);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage() == null
                            ? "查询失败" : e.getMessage())
            );
        }
    }

    // 商家查看收到的退货申请
    @GetMapping("/seller")
    public ResponseEntity<?> getSellerReturns(HttpServletRequest request) {

        try {
            Long sellerId = getUserId(request);

            List<ReturnRequest> list =
                    returnRequestService.getSellerReturns(sellerId);

            return ResponseEntity.ok(list);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage() == null
                            ? "查询失败" : e.getMessage())
            );
        }
    }

    // 商家审核退货申请
    @PutMapping("/audit/{id}")
    public ResponseEntity<?> auditReturn(
            @PathVariable Long id,
            @RequestParam boolean approved,
            HttpServletRequest request) {

        try {
            Long sellerId = getUserId(request);

            returnRequestService.auditReturn(sellerId, id, approved);

            Map<String, Object> response = new HashMap<>();
            response.put("message", approved
                    ? "退货审核通过，退款处理成功"
                    : "已拒绝该退货申请");

            return ResponseEntity.ok(response);

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage() == null
                            ? "审核失败" : e.getMessage())
            );
        }
    }
}
