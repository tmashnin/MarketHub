package com.markethub.outbox.service;

public interface NotificationSender {
    void send(OutboxMessage message);
}
