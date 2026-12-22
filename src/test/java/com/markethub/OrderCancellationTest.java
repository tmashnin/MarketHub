package com.markethub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.markethub.cart.repo.CartRepository;
import com.markethub.catalog.repo.ProductRepository;
import com.markethub.common.ApiException;
import com.markethub.inventory.service.InventoryService;
import com.markethub.orders.domain.CustomerOrder;
import com.markethub.orders.domain.OrderItem;
import com.markethub.orders.domain.OrderStatus;
import com.markethub.orders.repo.CustomerOrderRepository;
import com.markethub.orders.repo.OrderStatusHistoryRepository;
import com.markethub.orders.service.OrderService;
import com.markethub.security.CurrentUserService;
import com.markethub.security.domain.AppUser;
import com.markethub.security.domain.UserRole;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderCancellationTest {
    @Mock private CartRepository carts;
    @Mock private CustomerOrderRepository orders;
    @Mock private OrderStatusHistoryRepository history;
    @Mock private ProductRepository products;
    @Mock private InventoryService inventory;
    @Mock private CurrentUserService currentUser;

    private OrderService service;
    private AppUser buyer;
    private CustomerOrder order;

    @BeforeEach
    void setUp() {
        service = new OrderService(carts, orders, history, products, inventory, currentUser);
        buyer = new AppUser("buyer@example.test", "Demo Buyer", "not-a-real-hash", UserRole.CUSTOMER);
        order = new CustomerOrder(buyer, "Demo Buyer", "1 Example Street");
        order.addItem(new OrderItem("BOOK-01", "Java", new BigDecimal("12.50"), 2));

        when(currentUser.require()).thenReturn(buyer);
        when(orders.findLockedByIdAndOwner(order.getId(), buyer.getId())).thenReturn(Optional.of(order));
    }

    @Test
    void cancellationRestoresEachOrderLineAndChangesStatus() {
        OrderService.OrderView result = service.cancel(order.getId());

        assertThat(order.getStatus()).isEqualTo(OrderStatus.CANCELLED);
        assertThat(result.status()).isEqualTo(OrderStatus.CANCELLED.name());
        verify(inventory).restore("BOOK-01", 2);
        verify(history).save(any());
    }

    @Test
    void repeatedCancellationDoesNotRestoreStockAgain() {
        order.setStatus(OrderStatus.CANCELLED);

        OrderService.OrderView result = service.cancel(order.getId());

        assertThat(result.status()).isEqualTo(OrderStatus.CANCELLED.name());
        verify(inventory, never()).restore(any(), any(int.class));
        verify(history, never()).save(any());
    }

    @Test
    void paidOrderCannotBeCancelled() {
        order.setStatus(OrderStatus.PAID);

        assertThatThrownBy(() -> service.cancel(order.getId()))
            .isInstanceOf(ApiException.class)
            .satisfies(error -> {
                ApiException apiError = (ApiException) error;
                assertThat(apiError.getStatus().value()).isEqualTo(409);
                assertThat(apiError.getCode()).isEqualTo("ORDER_CANNOT_BE_CANCELLED");
            });

        verify(inventory, never()).restore(any(), any(int.class));
        verify(history, never()).save(any());
    }
}
