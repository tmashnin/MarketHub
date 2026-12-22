package com.markethub.outbox.service;

import java.util.UUID;

public record OutboxMessage(
    UUID eventId,
    String eventType,
    UUID orderId,
    UUID paymentId
) {
}
