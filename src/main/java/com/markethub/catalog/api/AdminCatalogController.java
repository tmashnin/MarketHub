package com.markethub.catalog.api;

import com.markethub.catalog.domain.Product;
import com.markethub.catalog.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

@RestController
@RequestMapping("/admin/products")
@Validated
public class AdminCatalogController {
    private final CatalogService catalog;
    public AdminCatalogController(CatalogService catalog) { this.catalog = catalog; }

    public record CreateProductRequest(@NotBlank @Pattern(regexp="[A-Za-z0-9][A-Za-z0-9._-]{0,39}") String code,
                                       @NotBlank @Size(max=150) String name,
                                       @NotBlank @Size(max=40) String category,
                                       @NotNull @DecimalMin("0.00") @Digits(integer=10, fraction=2) BigDecimal price,
                                       @Min(0) @Max(1_000_000) int quantity) {}
    public record UpdateProductRequest(@NotBlank @Size(max=150) String name,
                                       @NotBlank @Size(max=40) String category,
                                       @NotNull @DecimalMin("0.00") @Digits(integer=10, fraction=2) BigDecimal price) {}
    public record ProductView(String code, String name, String category, BigDecimal price, int quantity, boolean available) {}

    @PostMapping
    public ResponseEntity<ProductView> create(@Valid @RequestBody CreateProductRequest request) {
        Product p = catalog.create(request.code(), request.name(), request.category(), request.price(), request.quantity());
        URI location = ServletUriComponentsBuilder.fromCurrentContextPath().path("/products/{code}").buildAndExpand(p.getCode()).toUri();
        return ResponseEntity.created(location).body(view(p));
    }

    @PutMapping("/{code}/details")
    public ProductView update(@PathVariable String code, @Valid @RequestBody UpdateProductRequest request) {
        return view(catalog.updateDetails(code, request.name(), request.category(), request.price()));
    }

    private ProductView view(Product p) { return new ProductView(p.getCode(), p.getName(), p.getCategory().getCode(), p.getPrice(), p.getQuantity(), p.getQuantity() > 0); }
}
