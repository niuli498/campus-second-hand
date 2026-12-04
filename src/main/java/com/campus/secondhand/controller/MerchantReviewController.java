
package com.campus.secondhand.controller;

import com.campus.secondhand.dto.MerchantReviewRequest;
import com.campus.secondhand.dto.MerchantReviewSummaryResponse;
import com.campus.secondhand.service.MerchantReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/merchant/reviews")
public class MerchantReviewController {

    private final MerchantReviewService merchantReviewService;

    public MerchantReviewController(
            MerchantReviewService merchantReviewService) {
        this.merchantReviewService = merchantReviewService;
    }

    /**
     * 买家提交商家服务评价
     */
    @PostMapping("/{orderId}")
    public ResponseEntity<?> submitReview(
            @PathVariable Long orderId,
            @Valid @RequestBody MerchantReviewRequest request,
            HttpServletRequest httpRequest) {

        try {
            Long buyerId = Long.valueOf(
                    httpRequest.getAttribute("userId").toString()
            );

            String message = merchantReviewService.submitReview(
                    buyerId, orderId, request
            );

            return ResponseEntity.ok(Map.of("message", message));

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", "评价提交失败：" + e.getMessage())
            );
        }
    }

    /**
     * 查询商家的服务评价
     */
    @GetMapping("/{merchantId}")
    public ResponseEntity<MerchantReviewSummaryResponse> getReviews(
            @PathVariable Long merchantId) {

        MerchantReviewSummaryResponse response =
                merchantReviewService.getMerchantReviews(merchantId);

        return ResponseEntity.ok(response);
    }
}
