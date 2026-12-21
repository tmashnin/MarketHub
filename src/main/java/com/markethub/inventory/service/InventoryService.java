package com.markethub.inventory.service;

import com.markethub.catalog.domain.Product;
import com.markethub.catalog.repo.ProductRepository;
import com.markethub.common.ApiException;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {
    private final ProductRepository products;
    private final EntityManager entityManager;
    public InventoryService(ProductRepository products, EntityManager entityManager) { this.products = products; this.entityManager = entityManager; }

    @Transactional
    public Product addStock(String code, int amount) {
        if (amount <= 0) throw ApiException.badRequest("INVALID_STOCK_ADJUSTMENT", "Количество пополнения должно быть положительным");
        Product product = products.findByCodeIgnoreCase(code).orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Товар не найден"));
        if (products.restock(product.getId(), amount) != 1) throw ApiException.notFound("PRODUCT_NOT_FOUND", "Товар не найден");
        entityManager.refresh(product);
        return product;
    }

    @Transactional
    public void reserve(Product product, int amount) {
        if (amount <= 0) throw ApiException.badRequest("INVALID_QUANTITY", "Количество должно быть положительным");
        if (products.reserve(product.getId(), amount) != 1)
            throw ApiException.conflict("INSUFFICIENT_STOCK", "Недостаточно товара на складе");
    }

    @Transactional
    public void restore(String code, int amount) {
        Product product = products.findByCodeIgnoreCase(code).orElseThrow(() -> ApiException.conflict("PRODUCT_UNAVAILABLE", "Нельзя восстановить остаток удалённого товара"));
        products.restock(product.getId(), amount);
    }
}
