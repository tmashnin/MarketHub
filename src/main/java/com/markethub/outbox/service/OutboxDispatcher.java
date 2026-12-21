package com.markethub.outbox.service;

import com.markethub.outbox.domain.OutboxEvent;
import com.markethub.outbox.domain.OutboxStatus;
import com.markethub.outbox.repo.OutboxEventRepository;
import java.time.Instant;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class OutboxDispatcher {
    private static final Logger log = LoggerFactory.getLogger(OutboxDispatcher.class);
    private final OutboxEventRepository events;
    public OutboxDispatcher(OutboxEventRepository events) { this.events = events; }

    @Scheduled(fixedDelayString = "${markethub.outbox.poll-interval-ms:5000}")
    @Transactional
    public void deliverReadyEvents() {
        var due = events.lockPending(OutboxStatus.PENDING, Instant.now(), PageRequest.of(0, 20));
        for (OutboxEvent event : due) {
            try {
                event.setStatus(OutboxStatus.PROCESSING);
                event.setAttempts(event.getAttempts() + 1);
                event.setClaimedUntil(Instant.now().plusSeconds(60));
                // Демонстрационный отправитель пишет только безопасные метаданные в лог; письма не отправляет.
                log.info("Demo notification: type={}, order={}, payment={}", event.getEventType(), event.getOrder().getId(), event.getPayment().getId());
                event.setStatus(OutboxStatus.DELIVERED);
                event.setDeliveredAt(Instant.now());
                event.setClaimedUntil(null);
                event.setLastError(null);
            } catch (RuntimeException ex) {
                int attempts = event.getAttempts();
                event.setClaimedUntil(null);
                event.setLastError(ex.getClass().getSimpleName());
                if (attempts >= 5) event.setStatus(OutboxStatus.DEAD);
                else {
                    event.setStatus(OutboxStatus.PENDING);
                    event.setAvailableAt(Instant.now().plusSeconds(Math.min(300, attempts * 15L)));
                }
                log.warn("Outbox delivery failed for {}", event.getId(), ex);
            }
        }
    }
}
