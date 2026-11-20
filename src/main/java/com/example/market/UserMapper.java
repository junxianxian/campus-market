package com.example.market;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper {

    @Select("SELECT id, nickname, phone, password FROM t_user WHERE phone = #{phone}")
    User findByPhone(String phone);

    @Insert("INSERT INTO t_user(nickname, phone, password) VALUES(#{nickname}, #{phone}, #{password})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(User user);
}