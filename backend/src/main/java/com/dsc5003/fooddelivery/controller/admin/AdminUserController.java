package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.mapper.UserMapper;
import com.dsc5003.fooddelivery.model.entity.User;
import com.dsc5003.fooddelivery.model.vo.AdminUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Admin users")
public class AdminUserController {

    private final UserMapper userMapper;

    public AdminUserController(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @GetMapping
    @Operation(summary = "Q7 - look up a customer by exact phone number")
    public Result<List<AdminUserVO>> byPhone(@RequestParam String phone) {
        if (phone == null || phone.isBlank()) {
            return Result.ok(List.of());
        }
        User user = userMapper.selectByPhone(phone.trim());
        if (user == null) {
            return Result.ok(List.of());
        }
        return Result.ok(List.of(new AdminUserVO(user.getId(), user.getName(), user.getPhone(),
                user.getCreateTime())));
    }
}
