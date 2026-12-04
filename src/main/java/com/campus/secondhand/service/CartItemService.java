
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.CartItem;
import com.campus.secondhand.entity.Product;
import com.campus.secondhand.mapper.CartItemMapper;
import com.campus.secondhand.mapper.ProductMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.campus.secondhand.dto.CartItemVO;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.HashSet;
import java.util.Map;
import java.util.HashMap;

@Service
public class CartItemService {

    private final CartItemMapper cartItemMapper;
    private final ProductMapper productMapper;

    public CartItemService(
            CartItemMapper cartItemMapper,
            ProductMapper productMapper) {
        this.cartItemMapper = cartItemMapper;
        this.productMapper = productMapper;
    }



    private Product checkProduct(Product product, Integer quantity) {

        if (quantity == null || quantity <= 0 || quantity > 1000) {
            throw new IllegalArgumentException(
                    "商品数量不正确，数量必须在1到1000之间");
        }

        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        if (!"APPROVED".equals(product.getAuditStatus())
                || !"ON_SALE".equals(product.getProductStatus())) {
            throw new IllegalArgumentException("商品尚未上架或已下架");
        }

        if (product.getStock() == null || product.getStock() < 0) {
            throw new IllegalArgumentException("商品库存信息异常");
        }

        if (product.getStock() < quantity) {
            throw new IllegalArgumentException("商品库存不足");
        }

        return product;
    }

    /**
     * 添加商品到购物车。
     * 重复添加同一商品时，累计数量。
     */
    @Transactional(rollbackFor = Exception.class)
    public CartItem addToCart(
            Long userId, Long productId, Integer quantity) {

        if (userId == null || productId == null) {
            throw new IllegalArgumentException("用户或商品信息不能为空");
        }

        if (quantity == null || quantity <= 0 || quantity > 1000) {
            throw new IllegalArgumentException("商品数量不正确，数量必须在1到1000之间");
        }

        Product product = productMapper.selectByIdForUpdate(productId);
        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        if (product.getSellerId() != null
                && product.getSellerId().equals(userId)) {
            throw new IllegalArgumentException("不能将自己发布的商品加入购物车");
        }

        if (product.getSellerId() == null) {
            throw new IllegalArgumentException("商品卖家信息异常");
        }

        CartItem existing = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .eq(CartItem::getProductId, productId)
                        .last("LIMIT 1 FOR UPDATE")
        );
        int existingQuantity = 0;

        if (existing != null) {
            if (existing.getQuantity() == null || existing.getQuantity() <= 0) {
                throw new IllegalArgumentException("购物车原有商品数量异常");
            }

            existingQuantity = existing.getQuantity();
        }

        if (quantity > 1000 - existingQuantity) {
            throw new IllegalArgumentException("购物车商品总数量不能超过1000件");
        }

        int totalQuantity = existingQuantity + quantity;


        checkProduct(product, totalQuantity);

        LocalDateTime now = LocalDateTime.now();

        if (existing != null) {
            existing.setQuantity(totalQuantity);
            existing.setUpdateTime(now);

            int updateResult = cartItemMapper.updateById(existing);

            if (updateResult != 1) {
                throw new IllegalStateException("更新购物车数量失败，请稍后重试");
            }

            return existing;
        }

        CartItem item = new CartItem();
        item.setUserId(userId);
        item.setProductId(productId);
        item.setQuantity(quantity);
        item.setCreateTime(now);
        item.setUpdateTime(now);

        int insertResult = cartItemMapper.insert(item);

        if (insertResult != 1) {
            throw new IllegalStateException("添加购物车失败，请稍后重试");
        }
        return item;
    }


    /**
     * 查询当前用户购物车，并返回商品详细信息。
     */
    @Transactional(readOnly = true)
    public List<CartItemVO> getCart(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        List<CartItem> cartItems = cartItemMapper.selectList(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
                        .orderByDesc(CartItem::getCreateTime)
        );

        // 收集购物车中的商品ID，准备批量查询
        Set<Long> productIds = new HashSet<>();

        for (CartItem item : cartItems) {
            if (item.getProductId() != null) {
                productIds.add(item.getProductId());
            }
        }

        List<CartItemVO> result = new ArrayList<>();

        // 一次性批量查询商品，避免循环查询数据库
        Map<Long, Product> productMap = new HashMap<>();

        if (!productIds.isEmpty()) {
            List<Product> products = productMapper.selectBatchIds(productIds);

            for (Product product : products) {
                productMap.put(product.getId(), product);
            }
        }

        for (CartItem item : cartItems) {

            if (item.getProductId() == null) {
                continue;
            }

            Product product = productMap.get(item.getProductId());

            if (product == null) {
                continue;
            }

            if (!"APPROVED".equals(product.getAuditStatus())
                    || !"ON_SALE".equals(product.getProductStatus())) {
                continue;
            }

            if (product.getPrice() == null
                    || product.getPrice().compareTo(BigDecimal.ZERO) < 0) {
                continue;
            }

            // 过滤库存异常的商品
            if (product.getStock() == null || product.getStock() < 0) {
                continue;
            }

            if (item.getQuantity() == null
                    || item.getQuantity() <= 0
                    || item.getQuantity() > 1000) {
                continue;
            }

            CartItemVO vo = new CartItemVO();

            vo.setId(item.getId());
            vo.setProductId(product.getId());
            vo.setProductName(product.getProductName());
            vo.setCategory(product.getCategory());
            vo.setPrice(product.getPrice());
            vo.setQuantity(item.getQuantity());
            vo.setStock(product.getStock());
            vo.setCreateTime(item.getCreateTime());

            BigDecimal subtotal = product.getPrice().multiply(
                    BigDecimal.valueOf(item.getQuantity())
            );

            vo.setSubtotal(subtotal);

            result.add(vo);
        }

        return result;
    }


    /**
     * 修改购物车商品数量。
     */
    @Transactional(rollbackFor = Exception.class)
    public boolean updateQuantity(
            Long userId, Long cartItemId, Integer quantity) {

        if (userId == null || cartItemId == null) {
            throw new IllegalArgumentException("用户或购物车商品信息不能为空");
        }

        if (quantity == null || quantity <= 0 || quantity > 1000) {
            throw new IllegalArgumentException("商品数量不正确，数量必须在1到1000之间");
        }

        // 先查询购物车记录，获取商品ID
        CartItem item = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getId, cartItemId)
                        .eq(CartItem::getUserId, userId)
                        .last("LIMIT 1")
        );

        if (item == null) {
            return false;
        }

        if (item.getProductId() == null) {
            throw new IllegalArgumentException("购物车商品信息异常，商品ID不能为空");
        }

        // 先锁定商品，保证同一商品的购物车操作按顺序执行
        Product product = productMapper.selectByIdForUpdate(item.getProductId());

        if (product == null) {
            throw new IllegalArgumentException("商品不存在");
        }

        // 获取商品锁后，重新锁定并查询购物车记录
        item = cartItemMapper.selectOne(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getId, cartItemId)
                        .eq(CartItem::getUserId, userId)
                        .last("LIMIT 1 FOR UPDATE")
        );

        if (item == null) {
            return false;
        }

        checkProduct(product, quantity);

        item.setQuantity(quantity);
        item.setUpdateTime(LocalDateTime.now());

        int updateResult = cartItemMapper.updateById(item);

        if (updateResult != 1) {
            return false;
        }

        return true;
    }

    /**
     * 删除当前用户购物车中的商品。
     */
    public boolean deleteCartItem(Long userId, Long cartItemId) {

        if (userId == null || cartItemId == null) {
            throw new IllegalArgumentException("用户ID或购物车商品ID不能为空");
        }

        return cartItemMapper.delete(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getId, cartItemId)
                        .eq(CartItem::getUserId, userId)
        ) > 0;
    }

    public void clearCart(Long userId) {

        if (userId == null) {
            throw new IllegalArgumentException("用户ID不能为空");
        }

        cartItemMapper.delete(
                new LambdaQueryWrapper<CartItem>()
                        .eq(CartItem::getUserId, userId)
        );
    }
}
