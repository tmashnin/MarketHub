package com.markethub.outbox.domain;

import com.markethub.orders.domain.CustomerOrder;
import com.markethub.payments.domain.Payment;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "outbox_events")
public class OutboxEvent {
    @Id private UUID id;
    @Column(name = "event_type", nullable = false, length = 40) private String eventType;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "payment_id", nullable = false) private Payment payment;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private OutboxStatus status;
    @Column(nullable = false) private int attempts;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "available_at", nullable = false) private Instant availableAt;
    @Column(name = "claimed_until") private Instant claimedUntil;
    @Column(name = "delivered_at") private Instant deliveredAt;
    @Column(name = "last_error", length = 500) private String lastError;

    protected OutboxEvent() {}
    public OutboxEvent(String eventType, CustomerOrder order, Payment payment) {
        this.id = UUID.randomUUID(); this.eventType = eventType; this.order = order; this.payment = payment;
        this.status = OutboxStatus.PENDING; this.attempts = 0; this.createdAt = Instant.now(); this.availableAt = this.createdAt;
    }
    public UUID getId() { return id; }
    public String getEventType() { return eventType; }
    public CustomerOrder getOrder() { return order; }
    public Payment getPayment() { return payment; }
    public OutboxStatus getStatus() { return status; }
    public int getAttempts() { return attempts; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getAvailableAt() { return availableAt; }
    public Instant getClaimedUntil() { return claimedUntil; }
    public Instant getDeliveredAt() { return deliveredAt; }
    public String getLastError() { return lastError; }
    public void setStatus(OutboxStatus status) { this.status = status; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public void setClaimedUntil(Instant claimedUntil) { this.claimedUntil = claimedUntil; }
    public void setDeliveredAt(Instant deliveredAt) { this.deliveredAt = deliveredAt; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public void setAvailableAt(Instant availableAt) { this.availableAt = availableAt; }
}
