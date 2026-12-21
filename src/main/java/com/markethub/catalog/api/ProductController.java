package com.markethub.catalog.api;

import com.markethub.catalog.domain.Product;
import com.markethub.catalog.service.CatalogService;
import com.markethub.common.ApiException;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/products")
@Validated
public class ProductController {
    private final CatalogService catalog;
    public ProductController(CatalogService catalog) { this.catalog = catalog; }

    public record ProductView(String code, String name, String category, BigDecimal price, int quantity, boolean available) {}
    public record PageView(List<ProductView> items, int page, int size, long totalElements, int totalPages, boolean first, boolean last) {}

    @GetMapping
    public PageView list(@RequestParam(required = false) String q,
                         @RequestParam(required = false) String category,
                         @RequestParam(defaultValue = "0") @Min(0) int page,
                         @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                         @RequestParam(defaultValue = "code") String sortBy,
                         @RequestParam(defaultValue = "asc") String direction) {
        String property = switch (sortBy) {
            case "code" -> "code";
            case "name" -> "name";
            case "price" -> "price";
            case "quantity" -> "quantity";
            default -> throw ApiException.badRequest("INVALID_SORT_FIELD", "Недопустимое поле сортировки");
        };
        Sort.Direction sortDirection;
        try { sortDirection = Sort.Direction.fromString(direction); }
        catch (IllegalArgumentException ex) { throw ApiException.badRequest("INVALID_SORT_DIRECTION", "Направление сортировки должно быть asc или desc"); }
        Pageable pageable = PageRequest.of(page, size, Sort.by(sortDirection, property).and(Sort.by("code")));
        Page<Product> result = catalog.search(q, category, pageable);
        return new PageView(result.getContent().stream().map(this::view).toList(), result.getNumber(), result.getSize(),
            result.getTotalElements(), result.getTotalPages(), result.isFirst(), result.isLast());
    }

    @GetMapping("/{code}")
    public ProductView get(@PathVariable String code) { return view(catalog.get(code)); }

    private ProductView view(Product p) {
        return new ProductView(p.getCode(), p.getName(), p.getCategory().getCode(), p.getPrice(), p.getQuantity(), p.getQuantity() > 0);
    }
}
