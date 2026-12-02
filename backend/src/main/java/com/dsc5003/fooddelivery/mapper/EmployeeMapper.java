package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Employee;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

public interface EmployeeMapper {

    @Select("SELECT id, name, username, password, phone, sex, id_number, status "
            + "FROM employee WHERE username = #{username}")
    Employee selectByUsername(@Param("username") String username);
}
