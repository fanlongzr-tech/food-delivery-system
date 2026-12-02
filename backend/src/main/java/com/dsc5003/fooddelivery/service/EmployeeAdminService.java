package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.EmployeeMapper;
import com.dsc5003.fooddelivery.model.dto.EmployeeRequest;
import com.dsc5003.fooddelivery.model.entity.Employee;
import com.dsc5003.fooddelivery.model.vo.EmployeeVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

@Service
public class EmployeeAdminService {

    private final EmployeeMapper employeeMapper;
    private final PasswordService passwordService;
    private final TransactionTemplate transactionTemplate;

    public EmployeeAdminService(EmployeeMapper employeeMapper, PasswordService passwordService,
                                PlatformTransactionManager transactionManager) {
        this.employeeMapper = employeeMapper;
        this.passwordService = passwordService;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public List<EmployeeVO> list(String keyword) {
        String search = keyword == null || keyword.isBlank() ? null : keyword.trim();
        return employeeMapper.selectAll(search).stream().map(this::toVo).toList();
    }

    public EmployeeVO create(EmployeeRequest request) {
        if (request.password() == null || request.password().isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Password is required for a new employee");
        }
        Employee employee = new Employee();
        employee.setName(request.name().trim());
        employee.setUsername(request.username().trim());
        employee.setPassword(passwordService.encode(request.password()));
        employee.setPhone(request.phone().trim());
        employee.setSex(request.sex() == null ? 1 : request.sex());
        employee.setIdNumber(request.idNumber().trim());
        int status = request.status() == null ? 1 : request.status();
        validateStatus(status);
        employee.setStatus(status);
        employeeMapper.insert(employee);
        return toVo(employeeMapper.selectById(employee.getId()));
    }

    public EmployeeVO update(Long id, EmployeeRequest request) {
        Employee existing = employeeMapper.selectById(id);
        if (existing == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Employee not found");
        }
        existing.setName(request.name().trim());
        existing.setUsername(request.username().trim());
        existing.setPhone(request.phone().trim());
        existing.setSex(request.sex() == null ? 1 : request.sex());
        existing.setIdNumber(request.idNumber().trim());
        int status = request.status() == null ? existing.getStatus() : request.status();
        validateStatus(status);
        existing.setStatus(status);
        String newPassword = request.password();
        transactionTemplate.executeWithoutResult(tx -> {
            employeeMapper.update(existing);
            if (newPassword != null && !newPassword.isBlank()) {
                employeeMapper.updatePassword(id, passwordService.encode(newPassword));
            }
        });
        return toVo(employeeMapper.selectById(id));
    }

    public void delete(Long id, Long currentEmployeeId) {
        if (id.equals(currentEmployeeId)) {
            throw new BusinessException(ErrorCode.INVALID_STATE, "You cannot delete your own account");
        }
        if (employeeMapper.selectById(id) == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Employee not found");
        }
        employeeMapper.deleteById(id);
    }

    private void validateStatus(int status) {
        if (status != 0 && status != 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Status must be 0 or 1");
        }
    }

    private EmployeeVO toVo(Employee employee) {
        return new EmployeeVO(employee.getId(), employee.getName(), employee.getUsername(),
                employee.getPhone(), employee.getSex(), employee.getIdNumber(), employee.getStatus(),
                employee.getCreateTime());
    }
}
