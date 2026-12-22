package com.markethub.orders.api;

import com.markethub.orders.service.OrderService;
import com.markethub.orders.service.OrderService.HistoryView;
import com.markethub.orders.service.OrderService.OrderView;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/orders")
@Validated
public class OrderController {
    private final OrderService orders;
    public OrderController(OrderService orders) { this.orders = orders; }
    public record CheckoutRequest(@NotBlank @Size(max=150) String recipientName, @NotBlank @Size(max=500) String deliveryAddress) {}

    @PostMapping("/from-cart/{cartId}")
    @ResponseStatus(HttpStatus.CREATED)
    public OrderView checkout(@PathVariable UUID cartId, @Valid @RequestBody CheckoutRequest request) {
        return orders.checkout(cartId, request.recipientName(), request.deliveryAddress());
    }
    @GetMapping("/{orderId}")
    public OrderView get(@PathVariable UUID orderId) { return orders.get(orderId); }
    @GetMapping("/{orderId}/history")
    public List<HistoryView> history(@PathVariable UUID orderId) { return orders.history(orderId); }
    @PostMapping("/{orderId}/cancellation")
    public OrderView cancel(@PathVariable UUID orderId) { return orders.cancel(orderId); }
}
