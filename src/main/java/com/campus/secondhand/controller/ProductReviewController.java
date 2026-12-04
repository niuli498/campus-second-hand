
package com.campus.secondhand.controller;

import com.campus.secondhand.dto.ProductReviewRequest;
import com.campus.secondhand.dto.ProductReviewSummaryResponse;
import com.campus.secondhand.service.ProductReviewService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/product/reviews")
public class ProductReviewController {

    private final ProductReviewService productReviewService;

    public ProductReviewController(
            ProductReviewService productReviewService) {
        this.productReviewService = productReviewService;
    }

    /**
     * 买家提交商品评价
     */
    @PostMapping("/{orderId}/{productId}")
    public ResponseEntity<?> submitReview(
            @PathVariable Long orderId,
            @PathVariable Long productId,
            @Valid @RequestBody ProductReviewRequest request,
            HttpServletRequest httpRequest) {

        try {
            Long buyerId =
                    (Long) httpRequest.getAttribute("userId");

            if (buyerId == null) {
                return ResponseEntity.status(401)
                        .body(Map.of("message", "请先登录！"));
            }

            String result = productReviewService.submitReview(
                    buyerId, orderId, productId, request
            );

            return ResponseEntity.ok(
                    Map.of("message", result)
            );

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "评价提交失败：" + e.getMessage()
                    ));
        }
    }

    /**
     * 查询商品评价及统计信息
     */
    @GetMapping("/{productId}")
    public ResponseEntity<?> getProductReviews(
            @PathVariable Long productId) {

        try {
            ProductReviewSummaryResponse result =
                    productReviewService.getProductReviews(productId);

            return ResponseEntity.ok(result);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "评价查询失败：" + e.getMessage()
                    ));
        }
    }
}
