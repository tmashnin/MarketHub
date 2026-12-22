package com.markethub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.markethub.orders.domain.CustomerOrder;
import com.markethub.outbox.domain.OutboxEvent;
import com.markethub.outbox.domain.OutboxStatus;
import com.markethub.outbox.repo.OutboxEventRepository;
import com.markethub.outbox.service.OutboxMessage;
import com.markethub.outbox.service.OutboxProcessor;
import com.markethub.payments.domain.Payment;
import com.markethub.payments.domain.PaymentStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OutboxProcessorTest {
    @Mock private OutboxEventRepository repository;

    private OutboxProcessor processor;
    private OutboxEvent event;

    @BeforeEach
    void setUp() {
        processor = new OutboxProcessor(repository);
        CustomerOrder order = new CustomerOrder(null, "Demo Buyer", "1 Example Street");
        Payment payment = new Payment(
            order,
            "payment-key-001",
            new BigDecimal("25.00"),
            PaymentStatus.SUCCEEDED,
            "TEST-REFERENCE-001",
            "test-fingerprint"
        );
        event = new OutboxEvent("PAYMENT_SUCCEEDED", order, payment);
    }

    @Test
    void claimBatchMarksEventProcessingAndReturnsOnlyIdentifiers() {
        when(repository.lockAvailable(any(Instant.class), anyInt())).thenReturn(List.of(event));

        List<OutboxMessage> messages = processor.claimBatch(10);

        assertThat(messages).containsExactly(new OutboxMessage(
            event.getId(),
            "PAYMENT_SUCCEEDED",
            event.getOrder().getId(),
            event.getPayment().getId()
        ));
        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PROCESSING);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getClaimedUntil()).isAfter(Instant.now());
        verify(repository).lockAvailable(any(Instant.class), org.mockito.ArgumentMatchers.eq(10));
    }

    @Test
    void failedDeliverySchedulesRetryAndClearsLease() {
        event.claim(Instant.now().plusSeconds(300));
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        processor.scheduleRetry(event.getId());

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.PENDING);
        assertThat(event.getAttempts()).isEqualTo(1);
        assertThat(event.getAvailableAt()).isAfter(Instant.now());
        assertThat(event.getClaimedUntil()).isNull();
        assertThat(event.getLastError()).isNotBlank();
    }

    @Test
    void eventMovesToDeadAfterMaximumAttempts() {
        for (int attempt = 0; attempt < 8; attempt++) {
            event.claim(Instant.now().plusSeconds(300));
        }
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        processor.scheduleRetry(event.getId());

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.DEAD);
        assertThat(event.getAttempts()).isEqualTo(8);
        assertThat(event.getClaimedUntil()).isNull();
    }

    @Test
    void deliveredEventClearsLeaseAndError() {
        event.claim(Instant.now().plusSeconds(300));
        event.scheduleRetry(Instant.now().plusSeconds(20), "temporary failure");
        event.claim(Instant.now().plusSeconds(300));
        when(repository.findById(event.getId())).thenReturn(Optional.of(event));

        processor.markDelivered(event.getId());

        assertThat(event.getStatus()).isEqualTo(OutboxStatus.DELIVERED);
        assertThat(event.getDeliveredAt()).isNotNull();
        assertThat(event.getClaimedUntil()).isNull();
        assertThat(event.getLastError()).isNull();
    }
}
