
package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import com.campus.secondhand.mapper.ProductMapper;
import com.campus.secondhand.mapper.OrderMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin/dashboard")
public class AdminDashboardController {

    private final UserMapper userMapper;
    private final ProductMapper productMapper;
    private final OrderMapper orderMapper;

    public AdminDashboardController(
            UserMapper userMapper,
            ProductMapper productMapper,
            OrderMapper orderMapper) {
        this.userMapper = userMapper;
        this.productMapper = productMapper;
        this.orderMapper = orderMapper;
    }

    // 查询管理员工作台统计数据
    @GetMapping("/statistics")
    public ResponseEntity<?> getStatistics(HttpServletRequest request) {

        Long userId = (Long) request.getAttribute("userId");
        String role = (String) request.getAttribute("role");

        if (userId == null) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", "请先登录"));
        }

        if (role == null || !"ADMIN".equalsIgnoreCase(role)) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", "无权访问管理员数据"));
        }

        // 普通用户数量
        Long userCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, "USER")
        );

        // 商家数量
        Long merchantCount = userMapper.selectCount(
                new LambdaQueryWrapper<User>()
                        .eq(User::getRole, "MERCHANT")
        );

        // 商品总数
        Long productCount = productMapper.selectCount(null);

        // 订单总数
        Long orderCount = orderMapper.selectCount(null);

        return ResponseEntity.ok(Map.of(
                "userCount", userCount,
                "merchantCount", merchantCount,
                "productCount", productCount,
                "orderCount", orderCount
        ));
    }
}
