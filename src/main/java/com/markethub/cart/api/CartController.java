package com.markethub.cart.api;

import com.markethub.cart.service.CartService;
import com.markethub.cart.service.CartService.CartView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/carts")
@Validated
public class CartController {
    private final CartService carts;
    public CartController(CartService carts) { this.carts = carts; }
    public record PutItemRequest(@Min(1) @Max(10_000) int quantity) {}

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CartView create() { return carts.create(); }

    @GetMapping("/{cartId}")
    public CartView get(@PathVariable UUID cartId) { return carts.get(cartId); }

    @PutMapping("/{cartId}/items/{productCode}")
    public CartView putItem(@PathVariable UUID cartId, @PathVariable String productCode, @Valid @RequestBody PutItemRequest request) {
        return carts.setItem(cartId, productCode, request.quantity());
    }
}
