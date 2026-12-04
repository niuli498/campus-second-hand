
package com.campus.secondhand.controller;

import com.campus.secondhand.entity.CartItem;
import com.campus.secondhand.service.CartItemService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;


import java.util.Map;

@RestController
@RequestMapping("/api/cart")
public class CartItemController {

    private static final Logger log =
            LoggerFactory.getLogger(CartItemController.class);

    private final CartItemService cartItemService;

    public CartItemController(CartItemService cartItemService) {
        this.cartItemService = cartItemService;
    }

    /**
     * 添加商品到购物车。
     */
    @PostMapping("/add")
    public ResponseEntity<?> addToCart(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        try {
            Long userId = (Long) request.getAttribute("userId");

            if (userId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录或登录已失效")
                );
            }

            if (body == null
                    || body.get("productId") == null
                    || body.get("quantity") == null) {
                throw new IllegalArgumentException("商品ID和购买数量不能为空");
            }

            Long productId;
            Integer quantity;

            try {
                productId = Long.valueOf(body.get("productId").toString());
                quantity = Integer.valueOf(body.get("quantity").toString());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("商品ID或购买数量格式不正确");
            }

            CartItem item = cartItemService.addToCart(
                    userId, productId, quantity
            );

            return ResponseEntity.ok(Map.of(
                    "message", "商品已添加到购物车",
                    "data", item
            ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        } catch (IllegalStateException e) {

            log.error("添加购物车时发生业务状态异常", e);

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "添加购物车失败，请稍后重试")
            );
        }catch (Exception e) {

            log.error("添加购物车失败", e);

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "添加购物车失败，请稍后重试")
            );
        }
    }

    /**
     * 查询当前用户购物车。
     */
    @GetMapping
    public ResponseEntity<?> getCart(HttpServletRequest request) {

        try {
            Long userId = (Long) request.getAttribute("userId");

            if (userId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录或登录已失效")
                );
            }

            return ResponseEntity.ok(
                    cartItemService.getCart(userId)
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        } catch (Exception e) {

            log.error("查询购物车失败", e);

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "查询购物车失败，请稍后重试")
            );
        }
    }

    /**
     * 修改购物车商品数量。
     */
    @PutMapping("/update/{id}")
    public ResponseEntity<?> updateQuantity(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        try {
            Long userId = (Long) request.getAttribute("userId");

            if (userId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录或登录已失效")
                );
            }

            if (body == null || body.get("quantity") == null) {
                throw new IllegalArgumentException("购买数量不能为空");
            }

            Integer quantity;

            try {
                quantity = Integer.valueOf(body.get("quantity").toString());
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("购买数量格式不正确");
            }

            boolean success = cartItemService.updateQuantity(
                    userId, id, quantity
            );

            if (!success) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(
                    Map.of("message", "购物车商品数量修改成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        } catch (IllegalStateException e) {
            return ResponseEntity.internalServerError().body(
                    Map.of("message", "修改购物车失败，请稍后重试")
            );
        } catch (Exception e) {

            log.error("修改购物车商品数量失败，购物车商品ID：{}", id, e);

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "服务器暂时无法处理修改请求，请稍后重试")
            );
        }
    }

    /**
     * 删除购物车商品。
     */
    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteCartItem(
            @PathVariable Long id,
            HttpServletRequest request) {

        try {
            Long userId = (Long) request.getAttribute("userId");

            if (userId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录或登录已失效")
                );
            }

            boolean success = cartItemService.deleteCartItem(
                    userId, id
            );

            if (!success) {
                return ResponseEntity.notFound().build();
            }

            return ResponseEntity.ok(
                    Map.of("message", "购物车商品删除成功")
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    Map.of("message", e.getMessage())
            );
        } catch (Exception e) {

            log.error("删除购物车商品失败，购物车商品ID：{}", id, e);

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "删除购物车商品失败，请稍后重试")
            );
        }
    }

    @DeleteMapping("/clear")
    public ResponseEntity<?> clearCart(HttpServletRequest request) {
        try {
            Long userId = (Long) request.getAttribute("userId");

            if (userId == null) {
                return ResponseEntity.status(401).body(
                        Map.of("message", "用户未登录或登录已失效")
                );
            }

            cartItemService.clearCart(userId);

            return ResponseEntity.ok(
                    Map.of("message", "购物车已清空")
            );
        } catch (Exception e) {
            log.error("清空购物车失败", e);

            return ResponseEntity.internalServerError().body(
                    Map.of("message", "清空购物车失败，请稍后重试")
            );
        }
    }
}
