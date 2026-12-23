package com.example.market;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Update;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface ProductMapper {

    @Select("SELECT id, title, description, money, photos, category_id, status, seller_id FROM t_product WHERE status = 1")
    List<Product> findAll();

    @Select("SELECT id, title, description, money, photos, category_id, status, seller_id " +
            "FROM t_product WHERE status = 1 " +
            "ORDER BY id DESC LIMIT #{size} OFFSET #{offset}")
    List<Product> findPage(@Param("offset") int offset, @Param("size") int size);

    @Select("SELECT COUNT(*) FROM t_product WHERE status = 1")
    long countAll();

    @Insert("INSERT INTO t_product(title, description, money, photos, category_id, status, seller_id)" +
            "VALUES(#{title}, #{description}, #{money}, #{photos}, #{categoryId}, #{status}, #{sellerId})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(Product product);

    @Select("SELECT id, title, description, money, photos, category_id, status, seller_id FROM t_product WHERE id = #{id}")
    Product findById(Integer id);

    @Update("UPDATE t_product SET title = #{title}, description = #{description}, money = #{money}, " +
            "photos = #{photos}, category_id = #{categoryId} " +
            "WHERE id = #{id} AND seller_id = #{sellerId}")
    int update(Product product);

    @Delete("DELETE FROM t_product WHERE id = #{id} AND seller_id = #{sellerId}")
    int deleteByIdAndSeller(@Param("id") Integer id, @Param("sellerId") Integer sellerId);

    @Update("UPDATE t_product SET status = 0 WHERE id = #{id} AND status = 1")
    int markSold(Integer id);
}