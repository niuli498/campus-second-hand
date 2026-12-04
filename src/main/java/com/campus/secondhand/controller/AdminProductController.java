
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.entity.ProductImage;
import com.campus.secondhand.mapper.ProductMapper;
import com.campus.secondhand.mapper.ProductImageMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/product/admin")
public class AdminProductController {

    private final ProductMapper productMapper;
    private final ProductImageMapper productImageMapper;

    public AdminProductController(
            ProductMapper productMapper,
            ProductImageMapper productImageMapper) {
        this.productMapper = productMapper;
        this.productImageMapper = productImageMapper;
    }

    /**
     * 管理员查询全部商品
     */
    @GetMapping("/all")
    public ResponseEntity<?> getAllProducts(HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");

        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权查看全部商品"));
        }

        QueryWrapper<Product> wrapper = new QueryWrapper<>();
        wrapper.orderByDesc("create_time");

        List<Product> products = productMapper.selectList(wrapper);

        // 加载每个商品的全部图片
        for (Product product : products) {

            QueryWrapper<ProductImage> imageWrapper =
                    new QueryWrapper<>();

            imageWrapper.eq("product_id", product.getId())
                    .orderByAsc("sort_order");

            List<ProductImage> images =
                    productImageMapper.selectList(imageWrapper);

            product.setImages(
                    images.stream()
                            .map(ProductImage::getImageUrl)
                            .toList()
            );
        }

        return ResponseEntity.ok(products);
    }
}
