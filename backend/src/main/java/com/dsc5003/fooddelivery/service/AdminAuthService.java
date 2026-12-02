package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.auth.AuthUser;
import com.dsc5003.fooddelivery.auth.JwtService;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.EmployeeMapper;
import com.dsc5003.fooddelivery.model.dto.AdminLoginRequest;
import com.dsc5003.fooddelivery.model.entity.Employee;
import com.dsc5003.fooddelivery.model.vo.AdminLoginVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class AdminAuthService {

    private static final Logger log = LoggerFactory.getLogger(AdminAuthService.class);

    private final EmployeeMapper employeeMapper;
    private final JwtService jwtService;
    private final PasswordService passwordService;

    public AdminAuthService(EmployeeMapper employeeMapper, JwtService jwtService,
                            PasswordService passwordService) {
        this.employeeMapper = employeeMapper;
        this.jwtService = jwtService;
        this.passwordService = passwordService;
    }

    /**
     * Seeded MD5 accounts are upgraded to BCrypt on their first successful M1 login.
     */
    public AdminLoginVO login(AdminLoginRequest request) {
        Employee employee = employeeMapper.selectByUsername(request.username().trim());
        if (employee == null || !passwordService.matches(request.password(), employee.getPassword())) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid username or password");
        }
        if (employee.getStatus() == null || employee.getStatus() == 0) {
            throw new BusinessException(ErrorCode.FORBIDDEN, "Account is disabled");
        }
        if (!passwordService.isBcrypt(employee.getPassword())) {
            try {
                employeeMapper.updatePassword(employee.getId(), passwordService.encode(request.password()));
            } catch (RuntimeException ex) {
                log.warn("Could not upgrade employee {} password to BCrypt", employee.getUsername(), ex);
            }
        }
        String token = jwtService.createToken(employee.getId(), AuthUser.ROLE_ADMIN, employee.getUsername());
        return new AdminLoginVO(token, AuthUser.ROLE_ADMIN, employee.getName(), employee.getUsername());
    }
}
