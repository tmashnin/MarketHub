package com.markethub.outbox.service;

import org.springframework.stereotype.Component;

@Component
public class ConsoleNotificationSender implements NotificationSender {
    private static final System.Logger LOG = System.getLogger(ConsoleNotificationSender.class.getName());

    @Override
    public void send(OutboxMessage message) {
        if (!"PAYMENT_SUCCEEDED".equals(message.eventType())) {
            throw new IllegalArgumentException("Unsupported outbox event: " + message.eventType());
        }
        LOG.log(
            System.Logger.Level.INFO,
            "TEST_NOTIFICATION eventId={0}, orderId={1}, paymentId={2}",
            message.eventId(),
            message.orderId(),
            message.paymentId()
        );
    }
}
