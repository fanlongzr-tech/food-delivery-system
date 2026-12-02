package com.dsc5003.fooddelivery.controller.user;

import com.dsc5003.fooddelivery.auth.LoginContext;
import com.dsc5003.fooddelivery.common.Result;
import com.dsc5003.fooddelivery.model.dto.CartAddRequest;
import com.dsc5003.fooddelivery.model.dto.CartUpdateRequest;
import com.dsc5003.fooddelivery.model.vo.CartVO;
import com.dsc5003.fooddelivery.service.CartService;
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

@RestController
@RequestMapping("/api/user/cart")
@Tag(name = "Customer cart")
public class CartController {

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    @Operation(summary = "Q9 - current cart with backend-calculated totals")
    public Result<CartVO> get() {
        return Result.ok(cartService.getCart(LoginContext.userId()));
    }

    @PostMapping
    @Operation(summary = "Add an item; identical lines merge under the user row lock")
    public Result<CartVO> add(@Valid @RequestBody CartAddRequest request) {
        return Result.ok(cartService.add(LoginContext.userId(), request));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Change item quantity")
    public Result<CartVO> update(@PathVariable Long id, @Valid @RequestBody CartUpdateRequest request) {
        return Result.ok(cartService.updateNumber(LoginContext.userId(), id, request.number()));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove one cart line")
    public Result<CartVO> remove(@PathVariable Long id) {
        return Result.ok(cartService.remove(LoginContext.userId(), id));
    }

    @DeleteMapping
    @Operation(summary = "Clear the cart")
    public Result<CartVO> clear() {
        return Result.ok(cartService.clear(LoginContext.userId()));
    }
}
