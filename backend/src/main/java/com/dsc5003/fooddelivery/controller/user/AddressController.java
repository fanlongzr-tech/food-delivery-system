package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.AddressRequest;
import com.dsc5003.fooddelivery.model.entity.AddressBook;
import com.dsc5003.fooddelivery.service.AddressService;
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
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/user/address")
@Tag(name = "Customer address")
public class AddressController {

    private final AddressService addressService;

    public AddressController(AddressService addressService) {
        this.addressService = addressService;
    }

    @GetMapping
    @Operation(summary = "Q8 - address book")
    public Result<List<AddressBook>> list() {
        return Result.ok(addressService.list(LoginContext.userId()));
    }

    @GetMapping("/default")
    @Operation(summary = "Q8 - default delivery address")
    public Result<AddressBook> defaultAddress() {
        return Result.ok(addressService.defaultAddress(LoginContext.userId()));
    }

    @PostMapping
    @Operation(summary = "Create a delivery address; the first one becomes default")
    public Result<List<AddressBook>> create(@Valid @RequestBody AddressRequest request) {
        return Result.ok(addressService.create(LoginContext.userId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update an address")
    public Result<List<AddressBook>> update(@PathVariable Long id,
                                            @Valid @RequestBody AddressRequest request) {
        return Result.ok(addressService.update(LoginContext.userId(), id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete an address; another address becomes default if needed")
    public Result<List<AddressBook>> delete(@PathVariable Long id) {
        return Result.ok(addressService.delete(LoginContext.userId(), id));
    }

    @PutMapping("/{id}/default")
    @Operation(summary = "Make one address the only default")
    public Result<List<AddressBook>> setDefault(@PathVariable Long id) {
        return Result.ok(addressService.setDefault(LoginContext.userId(), id));
    }
}
