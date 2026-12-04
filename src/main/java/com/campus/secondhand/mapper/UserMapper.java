package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.secondhand.entity.User;
import org.apache.ibatis.annotations.Mapper;

//继承 MyBatis-Plus 的基础数据库操作能力，可查询、添加、修改和删除用户
@Mapper
public interface UserMapper extends BaseMapper<User> {
}

