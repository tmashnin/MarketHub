package com.markethub.payments.service;

import com.markethub.common.ApiException;
import com.markethub.orders.domain.CustomerOrder;
import com.markethub.orders.domain.OrderStatus;
import com.markethub.orders.domain.OrderStatusHistory;
import com.markethub.orders.repo.CustomerOrderRepository;
import com.markethub.orders.repo.OrderStatusHistoryRepository;
import com.markethub.orders.service.OrderService;
import com.markethub.outbox.domain.OutboxEvent;
import com.markethub.outbox.repo.OutboxEventRepository;
import com.markethub.payments.domain.Payment;
import com.markethub.payments.domain.PaymentStatus;
import com.markethub.payments.repo.PaymentRepository;
import com.markethub.security.CurrentUserService;
import com.markethub.security.domain.AppUser;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final CustomerOrderRepository orders;
    private final PaymentRepository payments;
    private final OrderStatusHistoryRepository history;
    private final OutboxEventRepository outbox;
    private final CurrentUserService currentUser;
    public PaymentService(CustomerOrderRepository orders, PaymentRepository payments, OrderStatusHistoryRepository history,
                          OutboxEventRepository outbox, CurrentUserService currentUser) {
        this.orders = orders; this.payments = payments; this.history = history; this.outbox = outbox; this.currentUser = currentUser;
    }

    @Transactional
    public PaymentView pay(UUID orderId, String idempotencyKey, String testToken) {
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 100)
            throw ApiException.badRequest("INVALID_IDEMPOTENCY_KEY", "Укажите ключ идемпотентности длиной до 100 символов");
        if (!"test-success".equals(testToken) && !"test-decline".equals(testToken))
            throw ApiException.badRequest("INVALID_TEST_TOKEN", "Допустимы только test-success и test-decline");
        AppUser user = currentUser.require();
        CustomerOrder order = orders.findLockedByIdAndOwner(orderId, user.getId())
            .orElseThrow(() -> ApiException.notFound("ORDER_NOT_FOUND", "Заказ не найден"));
        String fingerprint = fingerprint(testToken);
        var previous = payments.findByOrder_IdAndIdempotencyKey(orderId, idempotencyKey);
        if (previous.isPresent()) {
            Payment payment = previous.get();
            if (!MessageDigest.isEqual(payment.getRequestFingerprint().getBytes(StandardCharsets.US_ASCII), fingerprint.getBytes(StandardCharsets.US_ASCII)))
                throw ApiException.conflict("IDEMPOTENCY_KEY_REUSED", "Ключ уже использован с другим запросом");
            return view(payment, order);
        }
        if (order.getStatus() != OrderStatus.PENDING_PAYMENT && order.getStatus() != OrderStatus.PAYMENT_FAILED)
            throw ApiException.conflict("PAYMENT_NOT_ALLOWED", "Для заказа в текущем состоянии оплату начать нельзя");

        boolean success = "test-success".equals(testToken);
        Payment payment = new Payment(order, idempotencyKey, OrderService.total(order),
            success ? PaymentStatus.SUCCEEDED : PaymentStatus.DECLINED,
            "TEST-" + UUID.randomUUID(), fingerprint);
        payment = payments.saveAndFlush(payment);
        OrderStatus previousStatus = order.getStatus();
        OrderStatus next = success ? OrderStatus.PAID : OrderStatus.PAYMENT_FAILED;
        order.setStatus(next);
        history.save(new OrderStatusHistory(order, previousStatus.name(), next.name(), success ? "PAYMENT_SUCCEEDED" : "PAYMENT_DECLINED"));
        if (success) outbox.save(new OutboxEvent("PAYMENT_SUCCEEDED", order, payment));
        return view(payment, order);
    }

    private PaymentView view(Payment payment, CustomerOrder order) {
        return new PaymentView(payment.getId(), order.getId(), payment.getStatus().name(), order.getStatus().name(), payment.getAmount(), payment.getProviderReference(), payment.getCreatedAt());
    }

    private String fingerprint(String value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8))); }
        catch (NoSuchAlgorithmException impossible) { throw new IllegalStateException(impossible); }
    }

    public record PaymentView(UUID id, UUID orderId, String paymentStatus, String orderStatus,
                              java.math.BigDecimal amount, String providerReference, java.time.Instant createdAt) {}
}
