package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.AddressBook;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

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

    @Select("SELECT COUNT(*) FROM address_book WHERE user_id = #{userId}")
    int countByUser(@Param("userId") Long userId);

    @Insert("INSERT INTO address_book (user_id, consignee, sex, phone, province_code, province_name, "
            + "city_code, city_name, district_code, district_name, detail, label, is_default) "
            + "VALUES (#{userId}, #{consignee}, #{sex}, #{phone}, #{provinceCode}, #{provinceName}, "
            + "#{cityCode}, #{cityName}, #{districtCode}, #{districtName}, #{detail}, #{label}, #{isDefault})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(AddressBook address);

    @Update("UPDATE address_book SET consignee = #{consignee}, sex = #{sex}, phone = #{phone}, "
            + "province_code = #{provinceCode}, province_name = #{provinceName}, city_code = #{cityCode}, "
            + "city_name = #{cityName}, district_code = #{districtCode}, district_name = #{districtName}, "
            + "detail = #{detail}, label = #{label}, is_default = #{isDefault} "
            + "WHERE id = #{id} AND user_id = #{userId}")
    int update(AddressBook address);

    @Update("UPDATE address_book SET is_default = 0 WHERE user_id = #{userId} AND is_default = 1")
    int clearDefault(@Param("userId") Long userId);

    @Update("UPDATE address_book SET is_default = 1 WHERE id = #{id} AND user_id = #{userId}")
    int markDefault(@Param("id") Long id, @Param("userId") Long userId);

    @Delete("DELETE FROM address_book WHERE id = #{id} AND user_id = #{userId}")
    int deleteByIdAndUser(@Param("id") Long id, @Param("userId") Long userId);

    @Select("SELECT COUNT(*) FROM orders WHERE address_book_id = #{addressId}")
    int countOrdersUsingAddress(@Param("addressId") Long addressId);

    @Select("SELECT id, user_id, consignee, sex, phone, province_code, province_name, city_code, city_name, "
            + "district_code, district_name, detail, label, is_default "
            + "FROM address_book WHERE user_id = #{userId} ORDER BY id LIMIT 1")
    AddressBook selectFirstByUser(@Param("userId") Long userId);
}
