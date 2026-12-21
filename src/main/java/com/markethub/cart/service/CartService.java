package com.markethub.cart.service;

import com.markethub.cart.domain.Cart;
import com.markethub.cart.domain.CartItem;
import com.markethub.cart.repo.CartRepository;
import com.markethub.catalog.domain.Product;
import com.markethub.catalog.repo.ProductRepository;
import com.markethub.common.ApiException;
import com.markethub.security.CurrentUserService;
import com.markethub.security.domain.AppUser;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CartService {
    private final CartRepository carts;
    private final ProductRepository products;
    private final CurrentUserService currentUser;
    public CartService(CartRepository carts, ProductRepository products, CurrentUserService currentUser) {
        this.carts = carts; this.products = products; this.currentUser = currentUser;
    }

    @Transactional
    public CartView create() { return toView(carts.save(new Cart(currentUser.require()))); }

    @Transactional
    public CartView setItem(UUID cartId, String productCode, int quantity) {
        if (quantity < 1 || quantity > 10_000) throw ApiException.badRequest("INVALID_QUANTITY", "Количество должно быть от 1 до 10000");
        AppUser user = currentUser.require();
        Cart cart = carts.findOwnedForUpdate(cartId, user.getId()).orElseThrow(() -> ApiException.notFound("CART_NOT_FOUND", "Корзина не найдена"));
        Product product = products.findByCodeIgnoreCase(productCode).orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Товар не найден"));
        CartItem existing = cart.getItems().stream().filter(i -> i.getProduct().getId().equals(product.getId())).findFirst().orElse(null);
        if (existing == null) cart.add(new CartItem(product, quantity)); else existing.setQuantity(quantity);
        return toView(cart);
    }

    @Transactional(readOnly = true)
    public CartView get(UUID cartId) {
        AppUser user = currentUser.require();
        Cart cart = carts.findOwned(cartId, user.getId()).orElseThrow(() -> ApiException.notFound("CART_NOT_FOUND", "Корзина не найдена"));
        return toView(cart);
    }

    private CartView toView(Cart cart) {
        List<CartLine> lines = cart.getItems().stream().map(i -> new CartLine(i.getProduct().getCode(), i.getProduct().getName(), i.getQuantity(), i.getProduct().getPrice(), i.getProduct().getPrice().multiply(BigDecimal.valueOf(i.getQuantity())))).toList();
        BigDecimal total = lines.stream().map(CartLine::lineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new CartView(cart.getId(), lines, total);
    }
    public record CartLine(String productCode, String name, int quantity, BigDecimal unitPrice, BigDecimal lineTotal) {}
    public record CartView(UUID id, List<CartLine> items, BigDecimal total) {}
}
