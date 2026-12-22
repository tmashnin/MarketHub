package com.markethub.orders.service;

import com.markethub.cart.domain.Cart;
import com.markethub.cart.domain.CartItem;
import com.markethub.cart.repo.CartRepository;
import com.markethub.catalog.domain.Product;
import com.markethub.catalog.repo.ProductRepository;
import com.markethub.common.ApiException;
import com.markethub.inventory.service.InventoryService;
import com.markethub.orders.domain.CustomerOrder;
import com.markethub.orders.domain.OrderItem;
import com.markethub.orders.domain.OrderStatus;
import com.markethub.orders.domain.OrderStatusHistory;
import com.markethub.orders.repo.CustomerOrderRepository;
import com.markethub.orders.repo.OrderStatusHistoryRepository;
import com.markethub.security.CurrentUserService;
import com.markethub.security.domain.AppUser;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final CartRepository carts;
    private final CustomerOrderRepository orders;
    private final OrderStatusHistoryRepository history;
    private final ProductRepository products;
    private final InventoryService inventory;
    private final CurrentUserService currentUser;

    public OrderService(CartRepository carts, CustomerOrderRepository orders, OrderStatusHistoryRepository history,
                        ProductRepository products, InventoryService inventory, CurrentUserService currentUser) {
        this.carts = carts; this.orders = orders; this.history = history; this.products = products;
        this.inventory = inventory; this.currentUser = currentUser;
    }

    @Transactional
    public OrderView checkout(UUID cartId, String recipientName, String address) {
        AppUser user = currentUser.require();
        Cart cart = carts.findOwnedForUpdate(cartId, user.getId()).orElseThrow(() -> ApiException.notFound("CART_NOT_FOUND", "Корзина не найдена"));
        if (cart.getItems().isEmpty()) throw ApiException.conflict("CART_EMPTY", "Нельзя оформить пустую корзину");

        CustomerOrder order = new CustomerOrder(user, recipientName, address);
        for (CartItem item : List.copyOf(cart.getItems())) {
            Product product = item.getProduct();
            inventory.reserve(product, item.getQuantity());
            order.addItem(new OrderItem(product.getCode(), product.getName(), product.getPrice(), item.getQuantity()));
        }
        order = orders.save(order);
        history.save(new OrderStatusHistory(order, null, OrderStatus.PENDING_PAYMENT.name(), "ORDER_CREATED"));
        cart.clear();
        return view(order);
    }

    @Transactional(readOnly = true)
    public OrderView get(UUID id) {
        AppUser user = currentUser.require();
        CustomerOrder order = orders.findByIdAndOwner_Id(id, user.getId()).orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Заказ не найден"));
        return view(order);
    }

    @Transactional(readOnly = true)
    public List<HistoryView> history(UUID id) {
        AppUser user = currentUser.require();
        CustomerOrder order = orders.findByIdAndOwner_Id(id, user.getId()).orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Заказ не найден"));
        return history.findByOrder_IdOrderByChangedAtAscIdAsc(order.getId()).stream()
            .map(h -> new HistoryView(h.getPreviousStatus(), h.getNewStatus(), h.getReason(), h.getChangedAt())).toList();
    }

    @Transactional
    public OrderView cancel(UUID id) {
        AppUser user = currentUser.require();
        CustomerOrder order = orders.findLockedByIdAndOwner(id, user.getId()).orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Заказ не найден"));
        OrderStatus previous = order.getStatus();
        if (previous == OrderStatus.CANCELLED) return view(order);
        if (previous != OrderStatus.PENDING_PAYMENT && previous != OrderStatus.PAYMENT_FAILED)
            throw ApiException.conflict("ORDER_CANNOT_BE_CANCELLED", "Заказ в текущем состоянии отменить нельзя");
        for (OrderItem item : order.getItems()) inventory.restore(item.getProductCode(), item.getQuantity());
        order.setStatus(OrderStatus.CANCELLED);
        history.save(new OrderStatusHistory(order, previous.name(), OrderStatus.CANCELLED.name(), "CANCELLED"));
        return view(order);
    }

    public static BigDecimal total(CustomerOrder order) {
        return order.getItems().stream().map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
    public static OrderView view(CustomerOrder order) {
        List<OrderLine> lines = order.getItems().stream().map(i -> new OrderLine(i.getProductCode(), i.getProductName(), i.getUnitPrice(), i.getQuantity(), i.getLineTotal())).toList();
        return new OrderView(order.getId(), order.getStatus().name(), order.getRecipientName(), order.getDeliveryAddress(), order.getCreatedAt(), lines, total(order));
    }
    public record OrderLine(String productCode, String productName, BigDecimal unitPrice, int quantity, BigDecimal lineTotal) {}
    public record OrderView(UUID id, String status, String recipientName, String deliveryAddress, Instant createdAt, List<OrderLine> items, BigDecimal total) {}
    public record HistoryView(String previousStatus, String newStatus, String reason, Instant changedAt) {}
}
