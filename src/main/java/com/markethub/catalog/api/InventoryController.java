package com.markethub.catalog.api;

import com.markethub.catalog.domain.Product;
import com.markethub.inventory.service.InventoryService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/admin/products")
@Validated
public class InventoryController {
    private final InventoryService inventory;
    public InventoryController(InventoryService inventory) { this.inventory = inventory; }
    public record StockAdjustmentRequest(@Min(1) @Max(1_000_000) int amount) {}
    public record StockView(String code, int quantity) {}

    @PostMapping("/{code}/stock-adjustments")
    public StockView addStock(@PathVariable String code, @Valid @RequestBody StockAdjustmentRequest request) {
        Product p = inventory.addStock(code, request.amount());
        return new StockView(p.getCode(), p.getQuantity());
    }
}
