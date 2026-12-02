package com.dsc5003.fooddelivery.controller.admin;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.EmployeeRequest;
import com.dsc5003.fooddelivery.model.vo.EmployeeVO;
import com.dsc5003.fooddelivery.service.EmployeeAdminService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/employees")
@Tag(name = "Admin employees")
public class AdminEmployeeController {

    private final EmployeeAdminService employeeAdminService;

    public AdminEmployeeController(EmployeeAdminService employeeAdminService) {
        this.employeeAdminService = employeeAdminService;
    }

    @GetMapping
    public Result<List<EmployeeVO>> list(@RequestParam(required = false) String keyword) {
        return Result.ok(employeeAdminService.list(keyword));
    }

    @PostMapping
    @Operation(summary = "Create an employee; password is stored as BCrypt")
    public Result<EmployeeVO> create(@Valid @RequestBody EmployeeRequest request) {
        return Result.ok(employeeAdminService.create(request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an employee; a blank password keeps the current one")
    public Result<EmployeeVO> update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return Result.ok(employeeAdminService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        employeeAdminService.delete(id, LoginContext.userId());
        return Result.ok();
    }
}
