package com.campus.secondhand.controller;

import com.campus.secondhand.dto.ProductPublishRequest;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.service.ProductService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.campus.secondhand.dto.ProductDetailResponse;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    // 原有 JSON 商品发布接口
    @PostMapping("/publish")
    public ResponseEntity<?> publishProduct(
            @Valid @RequestBody ProductPublishRequest request,
            HttpServletRequest httpRequest) {

        try {
            Long sellerId = (Long) httpRequest.getAttribute("userId");

            if (sellerId == null) {
                return ResponseEntity.status(401)
                        .body(Map.of("message", "请先登录！"));
            }

            String result = productService.publishProduct(request, sellerId);

            return ResponseEntity.ok(Map.of("message", result));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商品发布失败：" + e.getMessage()));
        }
    }

    // 商品发布并上传多张图片
    @PostMapping(value = "/publish-with-images",
            consumes = "multipart/form-data")
    public ResponseEntity<?> publishProductWithImages(
            @Valid @ModelAttribute ProductPublishRequest request,
            @RequestParam("images") List<MultipartFile> images,
            HttpServletRequest httpRequest) {

        try {
            Long sellerId = (Long) httpRequest.getAttribute("userId");

            if (sellerId == null) {
                return ResponseEntity.status(401)
                        .body(Map.of("message", "请先登录！"));
            }

            String result = productService.publishProduct(
                    request, sellerId, images
            );

            return ResponseEntity.ok(Map.of("message", result));

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", "商品发布失败：" + e.getMessage()));
        }
    }



    // 查询已审核并正式上架的商品
    @GetMapping("/on-sale")
    public List<Product> getOnSaleProducts() {
        return productService.getOnSaleProducts();
    }


    // 商家查询自己的全部商品，包括待审核和审核拒绝的商品
    @GetMapping("/merchant/my-products")
    public ResponseEntity<?> getMyProducts(HttpServletRequest request) {

        Long sellerId = (Long) request.getAttribute("userId");

        if (sellerId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录！"));
        }

        try {
            List<Product> products =
                    productService.getMerchantProducts(sellerId);

            return ResponseEntity.ok(products);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "查询商家商品失败：" + e.getMessage()
                    ));
        }
    }


    /**
     * 查询已售罄商品
     */
    @GetMapping("/sold")
    public List<Product> getSoldOutProducts() {
        return productService.getSoldOutProducts();
    }

    /**
     * 查询已下架商品
     */
    @GetMapping("/off-sale")
    public List<Product> getOffSaleProducts() {
        return productService.getOffSaleProducts();
    }


    // 商品名称搜索及排序
    @GetMapping("/search")
    public ResponseEntity<?> searchProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String sort) {

        try {
            List<Product> products =
                    productService.searchProducts(keyword, sort);

            return ResponseEntity.ok(products);

        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "商品搜索失败：" + e.getMessage()
                    ));
        }
    }


    // 根据商品 ID 查询商品详情和商家公开信息
    @GetMapping("/detail/{id}")
    public ResponseEntity<?> getProductDetail(@PathVariable Long id) {

        ProductDetailResponse product =
                productService.getProductDetail(id);

        if (product == null) {
            return ResponseEntity.status(404)
                    .body(Map.of("message", "商品不存在或当前不可查看！"));
        }

        return ResponseEntity.ok(product);
    }

    // 查询待审核商品
    @GetMapping("/admin/pending")
    public List<Product> getPendingProducts() {
        return productService.getPendingProducts();
    }

    // 管理员审核通过
    @PutMapping("/admin/approve/{id}")
    public ResponseEntity<?> approveProduct(@PathVariable Long id) {

        String result = productService.approveProduct(id);

        return ResponseEntity.ok(Map.of("message", result));
    }

    // 管理员审核拒绝
    @PutMapping("/admin/reject/{id}")
    public ResponseEntity<?> rejectProduct(@PathVariable Long id) {

        String result = productService.rejectProduct(id);

        return ResponseEntity.ok(Map.of("message", result));
    }

    // 管理员下架任意商家的在售商品
    @PutMapping("/admin/off-sale/{id}")
    public ResponseEntity<?> adminTakeOffSale(@PathVariable Long id) {
        try {
            String result = productService.adminTakeOffSale(id);
            return ResponseEntity.ok(Map.of("message", result));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // 商家下架商品
    @PutMapping("/off-sale/{id}")
    public ResponseEntity<?> takeOffSale(
            @PathVariable Long id,
            HttpServletRequest request) {
        try {
            Long sellerId = (Long) request.getAttribute("userId");
            if (sellerId == null) {
                return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
            }
            productService.takeOffSale(id, sellerId);
            return ResponseEntity.ok(Map.of("message", "商品已成功下架"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // 商家重新上架商品
    @PutMapping("/on-sale/{id}")
    public ResponseEntity<?> putOnSale(
            @PathVariable Long id,
            HttpServletRequest request) {
        try {
            Long sellerId = (Long) request.getAttribute("userId");
            if (sellerId == null) {
                return ResponseEntity.status(401).body(Map.of("message", "请先登录"));
            }
            productService.putOnSale(id, sellerId);
            return ResponseEntity.ok(Map.of("message", "商品已重新上架"));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }
}