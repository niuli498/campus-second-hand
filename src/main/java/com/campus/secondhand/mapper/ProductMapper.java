package com.campus.secondhand.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.campus.secondhand.entity.Product;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Param;

//商品查询、添加、修改和删除
@Mapper
public interface ProductMapper extends BaseMapper<Product> {
    @Select("SELECT * FROM products WHERE id = #{productId} FOR UPDATE")
    Product selectByIdForUpdate(@Param("productId") Long productId);
}
