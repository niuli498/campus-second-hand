package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.dto.UserRegisterRequest;
import com.campus.secondhand.dto.UserLoginRequest;
import com.campus.secondhand.dto.MerchantRegisterRequest;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import com.campus.secondhand.service.UserService;
import com.campus.secondhand.service.WalletService;
import com.campus.secondhand.util.JwtUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import com.campus.secondhand.service.CaptchaService;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {

    private final UserService userService;
    private final UserMapper userMapper;
    private final WalletService walletService;
    private final CaptchaService captchaService;

    public UserController(UserService userService,
                          UserMapper userMapper,
                          WalletService walletService,CaptchaService captchaService) {
        this.userService = userService;
        this.userMapper = userMapper;
        this.walletService = walletService;
        this.captchaService = captchaService;
    }

    // 普通用户注册接口
    @PostMapping("/register")
    public ResponseEntity<String> register(
            @Valid @RequestBody UserRegisterRequest request) {

        if (!captchaService.verifyCaptcha(
                request.getCaptchaId(),
                request.getCaptchaCode())) {
            throw new RuntimeException("图片验证码错误或已过期，请重新获取");
        }

        try {
            String result = userService.register(request);
            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    // 商家注册接口：接收基本资料和两张审核图片
    @PostMapping(value = "/merchant/register",
            consumes = "multipart/form-data")
    public ResponseEntity<?> registerMerchant(
            @Valid @ModelAttribute MerchantRegisterRequest request,
            @RequestParam("businessLicense") MultipartFile businessLicense,
            @RequestParam("idCard") MultipartFile idCard) {

        if (!captchaService.verifyCaptcha(
                request.getCaptchaId(),
                request.getCaptchaCode())) {
            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "message",
                            "图片验证码错误或已过期，请重新获取"
                    ));
        }

        try {
            String result = userService.registerMerchant(
                    request, businessLicense, idCard
            );

            return ResponseEntity.ok(Map.of("message", result));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));

        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "商家注册失败：" + e.getMessage()));
        }
    }

    // 用户登录接口
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @Valid @RequestBody UserLoginRequest request) {

        try {
            User user = userService.login(request);

            // 生成JWT令牌
            String token = JwtUtil.generateToken(
                    user.getId(),
                    user.getUsername(),
                    user.getRole()
            );

            Map<String, Object> result = Map.of(
                    "message", "登录成功！",
                    "userId", user.getId(),
                    "username", user.getUsername(),
                    "role", user.getRole(),
                    "token", token
            );

            return ResponseEntity.ok(result);

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // 检查当前用户是否为管理员
    private User getAdmin(HttpServletRequest request) {

        Object userIdObject = request.getAttribute("userId");

        if (userIdObject == null) {
            throw new IllegalArgumentException("请先登录！");
        }

        Long userId;

        if (userIdObject instanceof Number) {
            userId = ((Number) userIdObject).longValue();
        } else {
            userId = Long.valueOf(userIdObject.toString());
        }

        User admin = userMapper.selectById(userId);

        if (admin == null || !"ADMIN".equals(admin.getRole())) {
            throw new SecurityException("只有管理员可以执行此操作！");
        }

        return admin;
    }

    // 管理员查看待审核用户和商家
    @GetMapping("/admin/pending")
    public ResponseEntity<?> getPendingUsers(
            HttpServletRequest request) {

        try {
            getAdmin(request);

            QueryWrapper<User> wrapper = new QueryWrapper<>();

            wrapper.in("role", "USER", "MERCHANT")
                    .eq("audit_status", "PENDING")
                    .orderByAsc("create_time");

            List<User> users = userMapper.selectList(wrapper);

            // 不返回密码
            users.forEach(user -> user.setPassword(null));

            return ResponseEntity.ok(users);

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // 管理员分页查看用户列表
    @GetMapping("/admin/list")
    public ResponseEntity<?> getUserList(
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String auditStatus,
            HttpServletRequest request) {
        try {
            getAdmin(request);
            return ResponseEntity.ok(userService.getUserList(page, size, role, auditStatus));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401).body(Map.of("message", e.getMessage()));
        }
    }

    // 管理员修改用户信息或禁用用户
    @PutMapping("/admin/{id}")
    public ResponseEntity<?> adminUpdateUser(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {
        try {
            getAdmin(request);
            userService.adminUpdateUser(id, body);
            return ResponseEntity.ok(Map.of("message", "用户信息修改成功"));
        } catch (SecurityException e) {
            return ResponseEntity.status(403).body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    // 管理员删除用户（逻辑删除：禁用账号，保留历史交易数据）
    @DeleteMapping("/admin/{id}")
    public ResponseEntity<?> adminDeleteUser(
            @PathVariable Long id,
            HttpServletRequest request) {

        try {
            User admin = getAdmin(request);

            // 不允许删除当前登录的管理员账号
            if (admin.getId().equals(id)) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "不能删除当前登录的管理员账号！"));
            }

            // 查询目标用户
            User user = userMapper.selectById(id);

            if (user == null) {
                return ResponseEntity.status(404)
                        .body(Map.of("message", "用户不存在！"));
            }

            // 不允许删除其他管理员账号
            if ("ADMIN".equals(user.getRole())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "不能删除管理员账号！"));
            }

            // 已禁用的用户不重复处理
            if (user.getStatus() != null && user.getStatus() == 0) {
                return ResponseEntity.ok(
                        Map.of("message", "该用户已经被禁用！")
                );
            }

            // 逻辑删除：将账号状态设置为禁用
            user.setStatus(0);
            user.setUpdateTime(LocalDateTime.now());

            int result = userMapper.updateById(user);

            if (result > 0) {
                return ResponseEntity.ok(
                        Map.of(
                                "message", "用户删除成功，账号已禁用！",
                                "userId", id
                        )
                );
            }

            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "用户删除失败！"));

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // 管理员审核通过用户或商家
    @PutMapping("/admin/{id}/approve")
    public ResponseEntity<?> approveUser(
            @PathVariable Long id,
            HttpServletRequest request) {

        try {
            getAdmin(request);

            User user = userMapper.selectById(id);

            if (user == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "用户不存在！"));
            }

            if (!"USER".equals(user.getRole())
                    && !"MERCHANT".equals(user.getRole())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "该账号不能执行注册审核！"));
            }

            if (!"PENDING".equals(user.getAuditStatus())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "该用户不是待审核状态！"));
            }

            user.setAuditStatus("APPROVED");
            user.setUpdateTime(LocalDateTime.now());

            int result = userMapper.updateById(user);

            if (result > 0) {
                // 审核通过后，自动为该用户或商家创建钱包
                walletService.createWallet(user.getId());

                return ResponseEntity.ok(
                        Map.of("message", "审核通过，用户现在可以登录！")
                );
            }

            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "审核操作失败！"));

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    // 管理员审核拒绝用户或商家
    @PutMapping("/admin/{id}/reject")
    public ResponseEntity<?> rejectUser(
            @PathVariable Long id,
            HttpServletRequest request) {

        try {
            getAdmin(request);

            User user = userMapper.selectById(id);

            if (user == null) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "用户不存在！"));
            }

            if (!"USER".equals(user.getRole())
                    && !"MERCHANT".equals(user.getRole())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "该账号不能执行注册审核！"));
            }

            if (!"PENDING".equals(user.getAuditStatus())) {
                return ResponseEntity.badRequest()
                        .body(Map.of("message", "该用户不是待审核状态！"));
            }

            user.setAuditStatus("REJECTED");
            user.setUpdateTime(LocalDateTime.now());

            int result = userMapper.updateById(user);

            if (result > 0) {
                return ResponseEntity.ok(
                        Map.of("message", "已拒绝该用户的注册申请！")
                );
            }

            return ResponseEntity.internalServerError()
                    .body(Map.of("message", "审核操作失败！"));

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", e.getMessage()));
        }
    }


    /**
     * 获取当前登录的普通用户或商家
     */
    private User getCurrentAccount(HttpServletRequest request) {

        Object userIdObject = request.getAttribute("userId");

        if (userIdObject == null) {
            throw new IllegalArgumentException("请先登录");
        }

        Long userId;

        try {
            userId = Long.valueOf(userIdObject.toString());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("登录身份无效");
        }

        User user = userMapper.selectById(userId);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new SecurityException("当前账号不可用");
        }

        if (!"USER".equals(user.getRole())
                && !"MERCHANT".equals(user.getRole())) {
            throw new SecurityException("当前账号无权使用此接口");
        }

        return user;
    }

    /**
     * 查询自己的个人资料
     */
    @GetMapping("/profile")
    public ResponseEntity<?> getMyProfile(HttpServletRequest request) {
        try {
            User user = getCurrentAccount(request);

            return ResponseEntity.ok(
                    userService.getMyProfile(user.getId())
            );

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(401)
                    .body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * 修改自己的个人资料
     */
    @PutMapping("/profile")
    public ResponseEntity<?> updateMyProfile(
            @RequestBody Map<String, Object> body,
            HttpServletRequest request) {

        try {
            User user = getCurrentAccount(request);

            Map<String, Object> result =
                    userService.updateMyProfile(user.getId(), body);

            return ResponseEntity.ok(result);

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

    /**
     * 修改自己的登录密码
     */
    @PutMapping("/password")
    public ResponseEntity<?> changeMyPassword(
            @RequestBody Map<String, String> body,
            HttpServletRequest request) {

        try {
            User user = getCurrentAccount(request);

            String oldPassword = body.get("oldPassword");
            String newPassword = body.get("newPassword");

            userService.changeMyPassword(
                    user.getId(),
                    oldPassword,
                    newPassword
            );

            return ResponseEntity.ok(
                    Map.of("message", "密码修改成功，请使用新密码登录")
            );

        } catch (SecurityException e) {
            return ResponseEntity.status(403)
                    .body(Map.of("message", e.getMessage()));

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("message", e.getMessage()));
        }
    }

}