package com.markethub;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.markethub.catalog.domain.Product;
import com.markethub.catalog.repo.ProductRepository;
import com.markethub.common.ApiException;
import com.markethub.inventory.service.InventoryService;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;

class InventoryServiceTest {
    @Test
    void insufficientStockIsReportedWhenAtomicUpdateChangesNoRows() {
        ProductRepository products = mock(ProductRepository.class);
        InventoryService service = new InventoryService(products, mock(EntityManager.class));
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(7L);
        when(products.reserve(7L, 2)).thenReturn(0);

        assertThatThrownBy(() -> service.reserve(product, 2))
            .isInstanceOf(ApiException.class)
            .hasMessage("Недостаточно товара на складе");
        verify(products).reserve(7L, 2);
    }
}
