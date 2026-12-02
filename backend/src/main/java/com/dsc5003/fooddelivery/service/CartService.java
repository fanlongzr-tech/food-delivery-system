package com.dsc5003.fooddelivery.service;

import com.dsc5003.fooddelivery.checkout.ItemType;
import com.dsc5003.fooddelivery.common.BusinessException;
import com.dsc5003.fooddelivery.common.ErrorCode;
import com.dsc5003.fooddelivery.mapper.CartMapper;
import com.dsc5003.fooddelivery.mapper.DishMapper;
import com.dsc5003.fooddelivery.mapper.SetmealMapper;
import com.dsc5003.fooddelivery.mapper.UserMapper;
import com.dsc5003.fooddelivery.model.dto.CartAddRequest;
import com.dsc5003.fooddelivery.model.entity.Dish;
import com.dsc5003.fooddelivery.model.entity.Setmeal;
import com.dsc5003.fooddelivery.model.entity.ShoppingCart;
import com.dsc5003.fooddelivery.model.vo.CartItemVO;
import com.dsc5003.fooddelivery.model.vo.CartVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class CartService {

    private final CartMapper cartMapper;
    private final DishMapper dishMapper;
    private final SetmealMapper setmealMapper;
    private final UserMapper userMapper;
    private final TransactionTemplate transactionTemplate;

    public CartService(CartMapper cartMapper, DishMapper dishMapper, SetmealMapper setmealMapper,
                       UserMapper userMapper, PlatformTransactionManager transactionManager) {
        this.cartMapper = cartMapper;
        this.dishMapper = dishMapper;
        this.setmealMapper = setmealMapper;
        this.userMapper = userMapper;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public CartVO getCart(Long userId) {
        return buildCart(userId);
    }

    /**
     * Same customer add-to-cart is serialized by the user row lock; identical lines are merged.
     * The cart amount is display-only, checkout always re-prices from the catalog.
     */
    public CartVO add(Long userId, CartAddRequest request) {
        boolean hasDish = request.dishId() != null;
        boolean hasSetmeal = request.setmealId() != null;
        if (hasDish == hasSetmeal) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Provide exactly one of dishId or setmealId");
        }
        CatalogItem item = hasDish
                ? resolveDish(request.dishId(), normalizeFlavor(request.dishFlavor()))
                : resolveSetmeal(request.setmealId());

        transactionTemplate.executeWithoutResult(status -> {
            if (userMapper.lockById(userId) == null) {
                throw new BusinessException(ErrorCode.NOT_FOUND, "User not found");
            }
            ShoppingCart existing = item.dishId() != null
                    ? cartMapper.selectDishLine(userId, item.dishId(), item.flavor())
                    : cartMapper.selectSetmealLine(userId, item.setmealId());
            if (existing != null) {
                int newNumber = existing.getNumber() + request.number();
                cartMapper.updateNumberAndAmount(existing.getId(), userId, newNumber, item.price());
            } else {
                ShoppingCart cart = new ShoppingCart();
                cart.setName(item.name());
                cart.setImage(item.image() == null ? "" : item.image());
                cart.setUserId(userId);
                cart.setDishId(item.dishId());
                cart.setSetmealId(item.setmealId());
                cart.setDishFlavor(item.flavor());
                cart.setNumber(request.number());
                cart.setAmount(item.price());
                cartMapper.insert(cart);
            }
        });

        return buildCart(userId);
    }

    private CatalogItem resolveDish(Long dishId, String flavor) {
        Dish dish = dishMapper.selectById(dishId);
        if (dish == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Dish not found");
        }
        if (!Integer.valueOf(1).equals(dish.getStatus())) {
            throw new BusinessException(ErrorCode.ITEM_OFF_SALE, "Item is off sale",
                    List.of(offSale(ItemType.DISH, dish.getId(), dish.getName())));
        }
        return new CatalogItem(dish.getId(), null, dish.getName(), dish.getImage(), dish.getPrice(), flavor);
    }

    private CatalogItem resolveSetmeal(Long setmealId) {
        Setmeal setmeal = setmealMapper.selectById(setmealId);
        if (setmeal == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Setmeal not found");
        }
        if (!Integer.valueOf(1).equals(setmeal.getStatus())) {
            throw new BusinessException(ErrorCode.ITEM_OFF_SALE, "Item is off sale",
                    List.of(offSale(ItemType.SETMEAL, setmeal.getId(), setmeal.getName())));
        }
        return new CatalogItem(null, setmeal.getId(), setmeal.getName(), setmeal.getImage(),
                setmeal.getPrice(), null);
    }

    public CartVO updateNumber(Long userId, Long cartId, int number) {
        ShoppingCart cart = cartMapper.selectByIdAndUser(cartId, userId);
        if (cart == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Cart item not found");
        }
        cartMapper.updateNumber(cartId, userId, number);
        return buildCart(userId);
    }

    public CartVO remove(Long userId, Long cartId) {
        if (cartMapper.deleteByIdAndUser(cartId, userId) == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Cart item not found");
        }
        return buildCart(userId);
    }

    public CartVO clear(Long userId) {
        cartMapper.deleteByUser(userId);
        return buildCart(userId);
    }

    private CartVO buildCart(Long userId) {
        List<CartItemVO> items = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        int totalNumber = 0;
        for (ShoppingCart cart : cartMapper.selectByUser(userId)) {
            BigDecimal subtotal = cart.getAmount().multiply(BigDecimal.valueOf(cart.getNumber()))
                    .setScale(2, RoundingMode.HALF_UP);
            items.add(new CartItemVO(cart.getId(), cart.getName(), cart.getImage(), cart.getDishId(),
                    cart.getSetmealId(), cart.getDishFlavor(), cart.getNumber(), cart.getAmount(), subtotal));
            total = total.add(subtotal);
            totalNumber += cart.getNumber();
        }
        return new CartVO(items, total.setScale(2, RoundingMode.HALF_UP), totalNumber);
    }

    private String normalizeFlavor(String flavor) {
        if (flavor == null || flavor.isBlank()) {
            return null;
        }
        return flavor.trim();
    }

    private Map<String, Object> offSale(ItemType type, Long id, String name) {
        Map<String, Object> item = new java.util.LinkedHashMap<>();
        item.put("type", type.key());
        item.put("id", id);
        item.put("name", name);
        return item;
    }

    private record CatalogItem(Long dishId, Long setmealId, String name, String image,
                               BigDecimal price, String flavor) {
    }
}
