package com.markethub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.markethub.common.ApiException;
import com.markethub.orders.domain.CustomerOrder;
import com.markethub.orders.domain.OrderItem;
import com.markethub.orders.domain.OrderStatus;
import com.markethub.orders.repo.CustomerOrderRepository;
import com.markethub.orders.repo.OrderStatusHistoryRepository;
import com.markethub.outbox.repo.OutboxEventRepository;
import com.markethub.payments.domain.Payment;
import com.markethub.payments.domain.PaymentStatus;
import com.markethub.payments.repo.PaymentRepository;
import com.markethub.payments.service.PaymentService;
import com.markethub.security.CurrentUserService;
import com.markethub.security.domain.AppUser;
import com.markethub.security.domain.UserRole;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {
    private static final String IDEMPOTENCY_KEY = "payment-test-001";

    @Mock private CustomerOrderRepository orders;
    @Mock private PaymentRepository payments;
    @Mock private OrderStatusHistoryRepository history;
    @Mock private OutboxEventRepository outbox;
    @Mock private CurrentUserService currentUser;

    private PaymentService service;
    private AppUser buyer;
    private CustomerOrder order;

    @BeforeEach
    void setUp() {
        service = new PaymentService(orders, payments, history, outbox, currentUser);
        buyer = new AppUser("buyer@example.test", "Demo Buyer", "not-a-real-hash", UserRole.CUSTOMER);
        order = new CustomerOrder(buyer, "Demo Buyer", "1 Example Street");
        order.addItem(new OrderItem("BOOK-01", "Java", new BigDecimal("12.50"), 2));

    }

    @Test
    void successfulPaymentPersistsAttemptHistoryAndOutboxEvent() {
        stubAuthenticatedOrder();
        when(payments.findByOrder_IdAndIdempotencyKey(order.getId(), IDEMPOTENCY_KEY))
            .thenReturn(Optional.empty());
        when(payments.saveAndFlush(any(Payment.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentService.PaymentView result = service.pay(order.getId(), IDEMPOTENCY_KEY, "test-success");

        assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.SUCCEEDED.name());
        assertThat(result.orderStatus()).isEqualTo(OrderStatus.PAID.name());
        assertThat(result.amount()).isEqualByComparingTo("25.00");
        assertThat(order.getStatus()).isEqualTo(OrderStatus.PAID);
        verify(payments).saveAndFlush(any(Payment.class));
        verify(history).save(any());
        verify(outbox).save(any());
    }

    @Test
    void repeatedRequestWithSameKeyAndTokenReturnsSavedAttempt() throws Exception {
        stubAuthenticatedOrder();
        order.setStatus(OrderStatus.PAID);
        Payment previous = new Payment(
            order,
            IDEMPOTENCY_KEY,
            new BigDecimal("25.00"),
            PaymentStatus.SUCCEEDED,
            "TEST-REFERENCE-001",
            fingerprint("test-success")
        );
        when(payments.findByOrder_IdAndIdempotencyKey(order.getId(), IDEMPOTENCY_KEY))
            .thenReturn(Optional.of(previous));

        PaymentService.PaymentView result = service.pay(order.getId(), IDEMPOTENCY_KEY, "test-success");

        assertThat(result.id()).isEqualTo(previous.getId());
        assertThat(result.providerReference()).isEqualTo("TEST-REFERENCE-001");
        assertThat(result.orderStatus()).isEqualTo(OrderStatus.PAID.name());
        verify(payments, never()).saveAndFlush(any(Payment.class));
        verify(outbox, never()).save(any());
    }

    @Test
    void reusingKeyWithDifferentTokenReturnsConflict() throws Exception {
        stubAuthenticatedOrder();
        order.setStatus(OrderStatus.PAID);
        Payment previous = new Payment(
            order,
            IDEMPOTENCY_KEY,
            new BigDecimal("25.00"),
            PaymentStatus.SUCCEEDED,
            "TEST-REFERENCE-001",
            fingerprint("test-success")
        );
        when(payments.findByOrder_IdAndIdempotencyKey(order.getId(), IDEMPOTENCY_KEY))
            .thenReturn(Optional.of(previous));

        assertThatThrownBy(() -> service.pay(order.getId(), IDEMPOTENCY_KEY, "test-decline"))
            .isInstanceOf(ApiException.class)
            .satisfies(error -> {
                ApiException apiError = (ApiException) error;
                assertThat(apiError.getStatus().value()).isEqualTo(409);
                assertThat(apiError.getCode()).isEqualTo("IDEMPOTENCY_KEY_REUSED");
            });

        verify(payments, never()).saveAndFlush(any(Payment.class));
        verify(outbox, never()).save(any());
    }

    @Test
    void newKeyCanRetryAnOrderAfterPreviousDecline() {
        stubAuthenticatedOrder();
        order.setStatus(OrderStatus.PAYMENT_FAILED);
        String retryKey = "payment-test-002";
        when(payments.findByOrder_IdAndIdempotencyKey(order.getId(), retryKey))
            .thenReturn(Optional.empty());
        when(payments.saveAndFlush(any(Payment.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        PaymentService.PaymentView result = service.pay(order.getId(), retryKey, "test-success");

        assertThat(result.paymentStatus()).isEqualTo(PaymentStatus.SUCCEEDED.name());
        assertThat(result.orderStatus()).isEqualTo(OrderStatus.PAID.name());
        verify(payments).saveAndFlush(any(Payment.class));
        verify(outbox).save(any());
    }

    @Test
    void blankIdempotencyKeyIsRejectedBeforeRepositoryAccess() {
        assertThatThrownBy(() -> service.pay(order.getId(), "  ", "test-success"))
            .isInstanceOf(ApiException.class)
            .satisfies(error -> assertThat(((ApiException) error).getCode()).isEqualTo("INVALID_IDEMPOTENCY_KEY"));

        verify(orders, never()).findLockedByIdAndOwner(any(), any());
    }

    private void stubAuthenticatedOrder() {
        when(currentUser.require()).thenReturn(buyer);
        when(orders.findLockedByIdAndOwner(order.getId(), buyer.getId())).thenReturn(Optional.of(order));
    }

    private static String fingerprint(String value) throws Exception {
        byte[] digest = MessageDigest.getInstance("SHA-256")
            .digest(value.getBytes(StandardCharsets.UTF_8));
        return HexFormat.of().formatHex(digest);
    }
}
