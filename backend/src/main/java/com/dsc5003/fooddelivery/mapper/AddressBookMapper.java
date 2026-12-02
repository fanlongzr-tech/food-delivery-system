package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.AddressBook;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

public interface AddressBookMapper {

    /**
     * Q8: bound index idx_address_user_default (user_id, is_default).
     */
    @Select("SELECT id, user_id, consignee, sex, phone, province_code, province_name, city_code, city_name, "
            + "district_code, district_name, detail, label, is_default "
            + "FROM address_book WHERE user_id = #{userId} AND is_default = 1 LIMIT 1")
    AddressBook selectDefault(@Param("userId") Long userId);

    @Select("SELECT id, user_id, consignee, sex, phone, province_code, province_name, city_code, city_name, "
            + "district_code, district_name, detail, label, is_default "
            + "FROM address_book WHERE user_id = #{userId} ORDER BY is_default DESC, id DESC")
    List<AddressBook> selectByUser(@Param("userId") Long userId);

    @Select("SELECT id, user_id, consignee, sex, phone, province_code, province_name, city_code, city_name, "
            + "district_code, district_name, detail, label, is_default "
            + "FROM address_book WHERE id = #{id} AND user_id = #{userId}")
    AddressBook selectByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);
}
