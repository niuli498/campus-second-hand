package com.campus.secondhand.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.campus.secondhand.entity.User;
import com.campus.secondhand.mapper.UserMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class MyBatisTestController {

    private final UserMapper userMapper;

    public MyBatisTestController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping("/test/mybatis")
    public String testMyBatis() {
        try {
            Long count = userMapper.selectCount(
                    new QueryWrapper<User>()
            );
            return "MyBatis-Plus连接成功！users表当前记录数：" + count;
        } catch (Exception e) {
            return "MyBatis-Plus测试失败：" + e.getMessage();
        }
    }
}
