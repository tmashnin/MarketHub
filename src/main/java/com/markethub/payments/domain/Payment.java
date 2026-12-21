package com.markethub.payments.domain;

import com.markethub.orders.domain.CustomerOrder;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "payments", uniqueConstraints = @UniqueConstraint(name = "uq_payments_order_idempotency", columnNames = {"order_id", "idempotency_key"}))
public class Payment {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @Column(name = "idempotency_key", nullable = false, length = 100) private String idempotencyKey;
    @Column(nullable = false, precision = 12, scale = 2) private BigDecimal amount;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private PaymentStatus status;
    @Column(name = "provider_reference", nullable = false, length = 100) private String providerReference;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @Column(name = "request_fingerprint", nullable = false, length = 64) private String requestFingerprint;

    protected Payment() {}
    public Payment(CustomerOrder order, String key, BigDecimal amount, PaymentStatus status, String providerReference, String fingerprint) {
        this.id = UUID.randomUUID(); this.order = order; this.idempotencyKey = key; this.amount = amount;
        this.status = status; this.providerReference = providerReference; this.requestFingerprint = fingerprint; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public String getProviderReference() { return providerReference; }
    public Instant getCreatedAt() { return createdAt; }
    public String getRequestFingerprint() { return requestFingerprint; }
}
