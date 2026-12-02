package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.User;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface UserMapper {

    @Select("SELECT id, openid, name, phone, sex, id_number, avatar, create_time FROM `user` WHERE id = #{id}")
    User selectById(@Param("id") Long id);

    @Select("SELECT id, openid, name, phone, sex, id_number, avatar, create_time FROM `user` WHERE phone = #{phone} LIMIT 1")
    User selectByPhone(@Param("phone") String phone);

    /**
     * Serializes checkout / cart mutations for the same customer (section 5.8.5 lock order: user first).
     */
    @Select("SELECT id FROM `user` WHERE id = #{id} FOR UPDATE")
    Long lockById(@Param("id") Long id);
}
