package com.dsc5003.fooddelivery.mapper;

import com.dsc5003.fooddelivery.model.entity.Employee;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

public interface EmployeeMapper {

    @Select("SELECT id, name, username, password, phone, sex, id_number, status "
            + "FROM employee WHERE username = #{username}")
    Employee selectByUsername(@Param("username") String username);

    @Select("<script>"
            + "SELECT id, name, username, phone, sex, id_number, status, create_time FROM employee WHERE 1 = 1 "
            + "<if test='keyword != null and keyword != \"\"'> AND (name LIKE CONCAT(#{keyword}, '%') "
            + "OR username LIKE CONCAT(#{keyword}, '%') OR phone LIKE CONCAT(#{keyword}, '%'))</if>"
            + " ORDER BY id"
            + "</script>")
    List<Employee> selectAll(@Param("keyword") String keyword);

    @Select("SELECT id, name, username, phone, sex, id_number, status, create_time "
            + "FROM employee WHERE id = #{id}")
    Employee selectById(@Param("id") Long id);

    @Insert("INSERT INTO employee (name, username, password, phone, sex, id_number, status) "
            + "VALUES (#{name}, #{username}, #{password}, #{phone}, #{sex}, #{idNumber}, #{status})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(Employee employee);

    @Update("UPDATE employee SET name = #{name}, username = #{username}, phone = #{phone}, "
            + "sex = #{sex}, id_number = #{idNumber}, status = #{status} WHERE id = #{id}")
    int update(Employee employee);

    @Update("UPDATE employee SET password = #{password} WHERE id = #{id}")
    int updatePassword(@Param("id") Long id, @Param("password") String password);

    @Delete("DELETE FROM employee WHERE id = #{id}")
    int deleteById(@Param("id") Long id);
}
