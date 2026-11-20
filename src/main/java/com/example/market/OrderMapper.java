package com.example.market;

import org.apache.ibatis.annotations.*;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface OrderMapper {

    @Insert("INSERT INTO t_order(buyer_id, product_id, money, created_at) " +
            "VALUES(#{buyerId}, #{productId}, #{money}, #{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Order order);

    @Select("SELECT o.id AS order_id, u.nickname, p.title, o.money, o.created_at " +
            "FROM t_order o " +
            "LEFT JOIN t_user u ON o.buyer_id = u.id " +
            "LEFT JOIN t_product p ON o.product_id = p.id " +
            "WHERE o.id = #{id} AND o.buyer_id = #{buyerId}")
    OrderDetail findDetailById(@Param("id") Integer id, @Param("buyerId")  Integer buyerId);

    @Select("SELECT o.id AS order_id, u.nickname, p.title, o.money, o.created_at " +
            "FROM t_order o " +
            "LEFT JOIN t_user u ON o.buyer_id = u.id " +
            "LEFT JOIN t_product p ON o.product_id = p.id " +
            "WHERE o.buyer_id = #{buyerId} " +
            "ORDER BY o.created_at DESC")
    List<OrderDetail> findByBuyerId(Integer buyerId);
}
