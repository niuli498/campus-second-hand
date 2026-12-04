
package com.campus.secondhand.controller;

import com.campus.secondhand.dto.MerchantShopResponse;
import com.campus.secondhand.dto.MerchantReviewSummaryResponse;
import com.campus.secondhand.dto.ProductReviewSummaryResponse;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import com.campus.secondhand.service.MerchantReviewService;
import com.campus.secondhand.service.ProductReviewService;
import com.campus.secondhand.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/merchant/shop")
public class MerchantController {

    private final UserMapper userMapper;
    private final ProductService productService;
    private final MerchantReviewService merchantReviewService;
    private final ProductReviewService productReviewService;

    public MerchantController(
            UserMapper userMapper,
            ProductService productService,
            MerchantReviewService merchantReviewService,
            ProductReviewService productReviewService) {

        this.userMapper = userMapper;
        this.productService = productService;
        this.merchantReviewService = merchantReviewService;
        this.productReviewService = productReviewService;
    }

    // 查询店铺完整信息
    @GetMapping("/{merchantId}")
    public ResponseEntity<?> getMerchantShop(
            @PathVariable Long merchantId) {

        // 查询商家
        User merchant = userMapper.selectById(merchantId);

        if (merchant == null
                || !"MERCHANT".equals(merchant.getRole())
                || !"APPROVED".equals(merchant.getAuditStatus())
                || !Integer.valueOf(1).equals(merchant.getStatus())) {

            return ResponseEntity.notFound().build();
        }

        // 查询商家在售商品
        List<Product> products =
                productService.getMerchantOnSaleProducts(merchantId);

        // 查询商家服务评价
        MerchantReviewSummaryResponse reviewSummary =
                merchantReviewService.getMerchantReviews(merchantId);

        // 查询店铺内每件商品的购买者评价
        Map<Long, ProductReviewSummaryResponse> productReviewSummaries =
                new HashMap<>();

        for (Product product : products) {

            ProductReviewSummaryResponse productReviewSummary =
                    productReviewService.getProductReviews(product.getId());

            productReviewSummaries.put(
                    product.getId(),
                    productReviewSummary
            );
        }

        // 组装店铺信息
        MerchantShopResponse response = new MerchantShopResponse();

        response.setMerchantId(merchant.getId());
        response.setMerchantName(merchant.getUsername());
        response.setCity(merchant.getCity());
        response.setMerchantLevel(merchant.getMerchantLevel());

        response.setTotalProducts((long) products.size());
        response.setProducts(products);

        response.setReviewSummary(reviewSummary);
        response.setProductReviewSummaries(productReviewSummaries);

        return ResponseEntity.ok(response);
    }
}
