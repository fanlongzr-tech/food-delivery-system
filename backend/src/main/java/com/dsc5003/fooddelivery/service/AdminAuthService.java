package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.auth.AuthUser;
import com.dsc5003.fooddelivery.auth.JwtService;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.EmployeeMapper;
import com.dsc5003.fooddelivery.model.dto.AdminLoginRequest;
import com.dsc5003.fooddelivery.model.entity.Employee;
import com.dsc5003.fooddelivery.model.vo.AdminLoginVO;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

@Service
public class AdminAuthService {

    private final EmployeeMapper employeeMapper;
    private final JwtService jwtService;

    public AdminAuthService(EmployeeMapper employeeMapper, JwtService jwtService) {
        this.employeeMapper = employeeMapper;
        this.jwtService = jwtService;
    }

    /**
     * M0 keeps MD5 comparison for the seeded accounts (both are "123456").
     * M1 upgrades to transparent BCrypt re-hash after a successful login.
     */
    public AdminLoginVO login(AdminLoginRequest request) {
        Employee employee = employeeMapper.selectByUsername(request.username().trim());
        if (employee == null || !md5(request.password()).equalsIgnoreCase(employee.getPassword())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid username or password");
        }
        if (employee.getStatus() == null || employee.getStatus() == 0) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Account is disabled");
        }
        String token = jwtService.createToken(employee.getId(), AuthUser.ROLE_ADMIN, employee.getUsername());
        return new AdminLoginVO(token, AuthUser.ROLE_ADMIN, employee.getName(), employee.getUsername());
    }

    private String md5(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("MD5");
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("MD5 unavailable", ex);
        }
    }
}
