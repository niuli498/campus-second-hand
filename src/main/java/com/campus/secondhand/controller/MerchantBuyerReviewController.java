
package com.campus.secondhand.controller;

import com.campus.secondhand.dto.MerchantBuyerReviewRequest;
import com.campus.secondhand.dto.MerchantBuyerReviewSummaryResponse;
import com.campus.secondhand.service.MerchantBuyerReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/merchant/buyer-reviews")
public class MerchantBuyerReviewController {

    private final MerchantBuyerReviewService reviewService;

    public MerchantBuyerReviewController(
            MerchantBuyerReviewService reviewService) {
        this.reviewService = reviewService;
    }

    /**
     * 商家评价买家
     */
    @PostMapping("/{orderId}")
    public ResponseEntity<?> submitReview(
            @PathVariable Long orderId,
            @Valid @RequestBody MerchantBuyerReviewRequest request,
            HttpServletRequest httpRequest) {

        try {
            Long merchantId = Long.valueOf(
                    httpRequest.getAttribute("userId").toString()
            );

            String message = reviewService.submitReview(
                    merchantId, orderId, request
            );

            return ResponseEntity.ok(
                    Map.of("message", message)
            );

        } catch (Exception e) {
            return ResponseEntity.badRequest().body(
                    Map.of(
                            "message",
                            "评价提交失败：" + e.getMessage()
                    )
            );
        }
    }

    /**
     * 查询买家收到的商家评价
     */
    @GetMapping("/{buyerId}")
    public ResponseEntity<MerchantBuyerReviewSummaryResponse>
    getBuyerReviews(@PathVariable Long buyerId) {

        MerchantBuyerReviewSummaryResponse response =
                reviewService.getBuyerReviews(buyerId);

        return ResponseEntity.ok(response);
    }
}
