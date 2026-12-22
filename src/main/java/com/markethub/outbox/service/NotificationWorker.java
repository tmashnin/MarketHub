package com.markethub.outbox.service;

import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@ConditionalOnProperty(
    name = "app.outbox.enabled",
    havingValue = "true",
    matchIfMissing = true
)
public class NotificationWorker {
    private final OutboxProcessor processor;
    private final NotificationSender sender;

    public NotificationWorker(OutboxProcessor processor, NotificationSender sender) {
        this.processor = processor;
        this.sender = sender;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-delay-ms:5000}")
    public void poll() {
        List<OutboxMessage> batch = processor.claimBatch(10);
        for (OutboxMessage message : batch) {
            try {
                sender.send(message);
            } catch (RuntimeException exception) {
                processor.scheduleRetry(message.eventId());
                continue;
            }
            processor.markDelivered(message.eventId());
        }
    }
}
