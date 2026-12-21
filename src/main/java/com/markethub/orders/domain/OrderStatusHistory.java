package com.markethub.orders.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "order_status_history")
public class OrderStatusHistory {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "order_id", nullable = false) private CustomerOrder order;
    @Column(name = "previous_status", length = 30) private String previousStatus;
    @Column(name = "new_status", nullable = false, length = 30) private String newStatus;
    @Column(nullable = false, length = 80) private String reason;
    @Column(name = "changed_at", nullable = false) private Instant changedAt;

    protected OrderStatusHistory() {}
    public OrderStatusHistory(CustomerOrder order, String previousStatus, String newStatus, String reason) {
        this.order = order; this.previousStatus = previousStatus; this.newStatus = newStatus;
        this.reason = reason; this.changedAt = Instant.now();
    }
    public Long getId() { return id; }
    public String getPreviousStatus() { return previousStatus; }
    public String getNewStatus() { return newStatus; }
    public String getReason() { return reason; }
    public Instant getChangedAt() { return changedAt; }
}
