
package com.campus.secondhand.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.dto.UserLoginRequest;
import com.campus.secondhand.dto.UserRegisterRequest;
import com.campus.secondhand.dto.MerchantRegisterRequest;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import com.campus.secondhand.util.FileUploadUtil;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.time.LocalDateTime;

@Service
public class UserService {

    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserMapper userMapper,
                       PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    // 普通用户注册
    public String register(UserRegisterRequest request) {

        // 1. 检查手机号是否已经注册
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("phone", request.getPhone());

        Long count = userMapper.selectCount(queryWrapper);

        if (count > 0) {
            throw new IllegalArgumentException("该手机号已经注册！");
        }

        // 2. 创建用户对象
        User user = new User();

        user.setUsername(request.getUsername());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setCity(request.getCity());
        user.setGender(request.getGender());

        // 3. 保存银行账号
        user.setBankAccount(request.getBankAccount());

        // 4. BCrypt密码加密
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        // 5. 设置普通用户角色
        user.setRole("USER");

        // 6. 新注册用户必须等待管理员审核
        user.setAuditStatus("PENDING");

        user.setStatus(1);

        // 7. 设置创建和更新时间
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);

        // 8. 保存用户
        int result = userMapper.insert(user);

        if (result > 0) {
            return "注册成功，请等待管理员审核，审核通过后即可登录！";
        }

        throw new RuntimeException("用户注册失败！");
    }

    // 商家注册
    @Transactional(rollbackFor = Exception.class)
    public String registerMerchant(
            MerchantRegisterRequest request,
            MultipartFile businessLicense,
            MultipartFile idCard) {

        // 1. 检查手机号是否已经注册
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("phone", request.getPhone());

        Long count = userMapper.selectCount(queryWrapper);

        if (count > 0) {
            throw new IllegalArgumentException("该手机号已经注册！");
        }

        // 2. 检查两张审核图片
        if (businessLicense == null || businessLicense.isEmpty()) {
            throw new IllegalArgumentException("请上传营业执照图片！");
        }

        if (idCard == null || idCard.isEmpty()) {
            throw new IllegalArgumentException("请上传身份证图片！");
        }

        // 3. 上传营业执照和身份证
        // 保存到 uploads/merchants 目录
        // 该目录没有配置公开静态访问
        String businessLicenseUrl =
                FileUploadUtil.uploadImage(
                        businessLicense, "merchants"
                );

        String idCardUrl =
                FileUploadUtil.uploadImage(
                        idCard, "merchants"
                );

        // 4. 创建商家对象
        User user = new User();

        user.setUsername(request.getUsername());
        user.setPhone(request.getPhone());
        user.setEmail(request.getEmail());
        user.setCity(request.getCity());
        user.setGender(request.getGender());
        user.setBankAccount(request.getBankAccount());

        // 5. BCrypt密码加密
        user.setPassword(
                passwordEncoder.encode(request.getPassword())
        );

        // 6. 设置商家角色
        user.setRole("MERCHANT");

        // 7. 设置待审核状态
        user.setAuditStatus("PENDING");

        // 8. 保存审核图片地址
        user.setBusinessLicenseUrl(businessLicenseUrl);
        user.setIdCardUrl(idCardUrl);

        // 9. 设置初始商家等级
        user.setMerchantLevel(1);

        // 10. 设置账号状态
        user.setStatus(1);

        // 11. 设置创建和更新时间
        LocalDateTime now = LocalDateTime.now();
        user.setCreateTime(now);
        user.setUpdateTime(now);

        // 12. 保存商家
        int result = userMapper.insert(user);

        if (result > 0) {
            return "商家注册申请提交成功，请等待管理员审核！";
        }

        throw new RuntimeException("商家注册失败！");
    }

    // 用户登录
    public User login(UserLoginRequest request) {

        // 1. 根据手机号查询用户
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("phone", request.getPhone());

        User user = userMapper.selectOne(queryWrapper);

        // 2. 判断用户是否存在
        if (user == null) {
            throw new IllegalArgumentException("手机号或密码错误！");
        }

        // 3. 验证密码
        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPassword())) {
            throw new IllegalArgumentException("手机号或密码错误！");
        }

        // 4. 检查账号状态
        if (user.getStatus() == null || user.getStatus() != 1) {
            throw new IllegalArgumentException("账号当前不可用！");
        }

        // 5. 管理员不需要普通用户注册审核
        boolean isAdmin = "ADMIN".equals(user.getRole());

        // 6. 普通用户和商家必须审核通过
        if (!isAdmin && !"APPROVED".equals(user.getAuditStatus())) {

            if ("PENDING".equals(user.getAuditStatus())) {
                throw new IllegalArgumentException(
                        "账号正在等待管理员审核，暂时不能登录！"
                );
            }

            if ("REJECTED".equals(user.getAuditStatus())) {
                throw new IllegalArgumentException(
                        "账号审核未通过，请联系管理员！"
                );
            }

            throw new IllegalArgumentException(
                    "账号尚未完成审核，暂时不能登录！"
            );
        }

        return user;
    }

    /**
     * 管理员分页查询用户
     */
    public Map<String, Object> getUserList(
            int pageNum,
            int pageSize,
            String role,
            String auditStatus) {

        // 防止页码和每页数量不合法
        pageNum = Math.max(pageNum, 1);
        pageSize = Math.max(1, Math.min(pageSize, 100));

        Page<User> page = new Page<>(pageNum, pageSize);

        QueryWrapper<User> wrapper = new QueryWrapper<>();

        if (role != null && !role.trim().isEmpty()) {
            wrapper.eq("role", role.trim());
        }

        if (auditStatus != null && !auditStatus.trim().isEmpty()) {
            wrapper.eq("audit_status", auditStatus.trim());
        }

        wrapper.orderByDesc("create_time");

        Page<User> result = userMapper.selectPage(page, wrapper);

        // 不向前端返回密码
        List<User> records = result.getRecords();
        for (User user : records) {
            user.setPassword(null);
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("total", result.getTotal());
        response.put("pages", result.getPages());
        response.put("current", result.getCurrent());
        response.put("size", result.getSize());
        response.put("records", records);

        return response;
    }


    /**
     * 管理员修改用户信息
     */
    public Map<String, Object> adminUpdateUser(
            Long userId,
            Map<String, Object> updates) {

        User user = userMapper.selectById(userId);

        if (user == null) {
            throw new RuntimeException("用户不存在");
        }

        if (updates == null || updates.isEmpty()) {
            throw new RuntimeException("没有需要修改的信息");
        }

        UpdateWrapper<User> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", userId);

        boolean hasUpdate = false;

        if (updates.containsKey("username")) {
            wrapper.set("username", updates.get("username"));
            hasUpdate = true;
        }

        if (updates.containsKey("phone")) {
            wrapper.set("phone", updates.get("phone"));
            hasUpdate = true;
        }

        if (updates.containsKey("email")) {
            wrapper.set("email", updates.get("email"));
            hasUpdate = true;
        }

        if (updates.containsKey("city")) {
            wrapper.set("city", updates.get("city"));
            hasUpdate = true;
        }

        if (updates.containsKey("gender")) {
            wrapper.set("gender", updates.get("gender"));
            hasUpdate = true;
        }

        if (updates.containsKey("bankAccount")) {
            wrapper.set("bank_account", updates.get("bankAccount"));
            hasUpdate = true;
        }

        if (updates.containsKey("role")) {
            wrapper.set("role", updates.get("role"));
            hasUpdate = true;
        }

        if (updates.containsKey("auditStatus")) {
            wrapper.set("audit_status", updates.get("auditStatus"));
            hasUpdate = true;
        }

        if (updates.containsKey("status")) {
            wrapper.set("status", updates.get("status"));
            hasUpdate = true;
        }

        if (updates.containsKey("merchantLevel")) {
            wrapper.set("merchant_level", updates.get("merchantLevel"));
            hasUpdate = true;
        }

        // 密码单独加密，不能直接保存明文
        if (updates.containsKey("password")) {
            String password = String.valueOf(updates.get("password"));

            if (password.trim().isEmpty()) {
                throw new RuntimeException("密码不能为空");
            }

            wrapper.set("password", passwordEncoder.encode(password));
            hasUpdate = true;
        }

        if (!hasUpdate) {
            throw new RuntimeException("没有可修改的有效字段");
        }

        wrapper.set("update_time", java.time.LocalDateTime.now());

        userMapper.update(null, wrapper);

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("message", "用户信息修改成功");
        response.put("userId", userId);

        return response;
    }


    /**
     * 查询当前登录用户的个人资料
     */
    public Map<String, Object> getMyProfile(Long userId) {
        User user = userMapper.selectById(userId);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("id", user.getId());
        profile.put("username", user.getUsername());
        profile.put("phone", user.getPhone());
        profile.put("email", user.getEmail());
        profile.put("city", user.getCity());
        profile.put("gender", user.getGender());
        profile.put("role", user.getRole());
        profile.put("auditStatus", user.getAuditStatus());
        profile.put("merchantLevel", user.getMerchantLevel());

        return profile;
    }

    /**
     * 修改当前登录用户的个人资料
     * 只允许修改用户名、邮箱、城市和性别
     */
    public Map<String, Object> updateMyProfile(
            Long userId,
            Map<String, Object> updates) {

        User user = userMapper.selectById(userId);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        if (updates == null || updates.isEmpty()) {
            throw new IllegalArgumentException("请填写需要修改的信息");
        }

        UpdateWrapper<User> wrapper = new UpdateWrapper<>();
        wrapper.eq("id", userId);

        boolean hasUpdate = false;

        if (updates.containsKey("username")) {
            String username = String.valueOf(
                    updates.get("username") == null
                            ? "" : updates.get("username")
            ).trim();

            if (username.isEmpty()) {
                throw new IllegalArgumentException("用户名不能为空");
            }

            wrapper.set("username", username);
            hasUpdate = true;
        }

        if (updates.containsKey("email")) {
            wrapper.set("email", updates.get("email"));
            hasUpdate = true;
        }

        if (updates.containsKey("city")) {
            wrapper.set("city", updates.get("city"));
            hasUpdate = true;
        }

        if (updates.containsKey("gender")) {
            wrapper.set("gender", updates.get("gender"));
            hasUpdate = true;
        }

        if (!hasUpdate) {
            throw new IllegalArgumentException("没有可修改的个人资料");
        }

        wrapper.set("update_time", LocalDateTime.now());

        userMapper.update(null, wrapper);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("message", "个人资料修改成功");
        result.put("profile", getMyProfile(userId));

        return result;
    }

    /**
     * 修改当前登录用户的密码
     */
    public void changeMyPassword(
            Long userId,
            String oldPassword,
            String newPassword) {

        User user = userMapper.selectById(userId);

        if (user == null) {
            throw new IllegalArgumentException("用户不存在");
        }

        if (oldPassword == null || oldPassword.isEmpty()) {
            throw new IllegalArgumentException("请输入原密码");
        }

        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入新密码");
        }

        if (newPassword.length() < 6 || newPassword.length() > 20) {
            throw new IllegalArgumentException("新密码长度必须为6至20位");
        }

        if (!passwordEncoder.matches(oldPassword, user.getPassword())) {
            throw new IllegalArgumentException("原密码错误");
        }

        if (passwordEncoder.matches(newPassword, user.getPassword())) {
            throw new IllegalArgumentException("新密码不能与原密码相同");
        }

        user.setPassword(passwordEncoder.encode(newPassword));
        user.setUpdateTime(LocalDateTime.now());

        userMapper.updateById(user);
    }


}
