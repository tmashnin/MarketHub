package com.markethub.outbox.service;

import com.markethub.outbox.domain.OutboxEvent;
import com.markethub.outbox.repo.OutboxEventRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OutboxProcessor {
    private static final int MAX_ATTEMPTS = 8;
    private static final long LEASE_SECONDS = 300;

    private final OutboxEventRepository repository;

    public OutboxProcessor(OutboxEventRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public List<OutboxMessage> claimBatch(int batchSize) {
        Instant now = Instant.now();
        List<OutboxEvent> events = repository.lockAvailable(now, batchSize);
        return events.stream()
            .map(event -> {
                event.claim(now.plusSeconds(LEASE_SECONDS));
                return new OutboxMessage(
                    event.getId(),
                    event.getEventType(),
                    event.getOrder().getId(),
                    event.getPayment().getId()
                );
            })
            .toList();
    }

    @Transactional
    public void markDelivered(UUID eventId) {
        OutboxEvent event = findEvent(eventId);
        event.markDelivered(Instant.now());
    }

    @Transactional
    public void scheduleRetry(UUID eventId) {
        OutboxEvent event = findEvent(eventId);
        if (event.getAttempts() >= MAX_ATTEMPTS) {
            event.markDead("notification delivery failed repeatedly");
            return;
        }

        int exponent = Math.min(event.getAttempts(), 10);
        long delaySeconds = Math.min(3600L, 5L * (1L << exponent));
        event.scheduleRetry(
            Instant.now().plusSeconds(delaySeconds),
            "notification delivery failed"
        );
    }

    private OutboxEvent findEvent(UUID eventId) {
        return repository.findById(eventId)
            .orElseThrow(() -> new IllegalArgumentException("Outbox event not found: " + eventId));
    }
}
