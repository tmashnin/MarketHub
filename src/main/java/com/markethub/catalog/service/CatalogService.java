package com.markethub.catalog.service;

import com.markethub.catalog.domain.Category;
import com.markethub.catalog.domain.Product;
import com.markethub.catalog.repo.CategoryRepository;
import com.markethub.catalog.repo.ProductRepository;
import com.markethub.common.ApiException;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CatalogService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    public CatalogService(ProductRepository products, CategoryRepository categories) {
        this.products = products; this.categories = categories;
    }

    @Transactional(readOnly = true)
    public Page<Product> search(String q, String category, Pageable pageable) {
        String query = q == null || q.isBlank() ? null : q.trim();
        String categoryCode = category == null || category.isBlank() ? null : category.trim();
        return products.search(query, categoryCode, pageable);
    }

    @Transactional(readOnly = true)
    public Product get(String code) { return findProduct(code); }

    @Transactional
    public Product create(String code, String name, String categoryCode, BigDecimal price, int quantity) {
        String normalized = code.trim().toUpperCase(java.util.Locale.ROOT);
        if (products.existsByCodeIgnoreCase(normalized))
            throw ApiException.conflict("PRODUCT_CODE_EXISTS", "Товар с таким кодом уже существует");
        Category category = findCategory(categoryCode);
        return products.save(new Product(normalized, name, category, price, quantity));
    }

    @Transactional
    public Product updateDetails(String code, String name, String categoryCode, BigDecimal price) {
        Product product = findProduct(code);
        product.update(name, findCategory(categoryCode), price);
        return product;
    }

    private Product findProduct(String code) {
        return products.findByCodeIgnoreCase(code).orElseThrow(() -> ApiException.notFound("PRODUCT_NOT_FOUND", "Товар не найден"));
    }

    private Category findCategory(String code) {
        return categories.findByCodeIgnoreCase(code).orElseThrow(() -> ApiException.badRequest("CATEGORY_NOT_FOUND", "Категория не найдена"));
    }
}
