package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.entity.AddressBook;
import com.dsc5003.fooddelivery.service.AddressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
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
}
