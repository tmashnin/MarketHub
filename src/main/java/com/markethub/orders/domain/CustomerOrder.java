package com.markethub.orders.domain;

import com.markethub.security.domain.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {
    @Id private UUID id;
    @Column(name = "recipient_name", nullable = false, length = 150) private String recipientName;
    @Column(name = "delivery_address", nullable = false, length = 500) private String deliveryAddress;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 30) private OrderStatus status;
    @Column(name = "created_at", nullable = false) private Instant createdAt;
    @ManyToOne(fetch = FetchType.LAZY) @JoinColumn(name = "user_id") private AppUser owner;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true) private List<OrderItem> items = new ArrayList<>();

    protected CustomerOrder() {}
    public CustomerOrder(AppUser owner, String recipientName, String deliveryAddress) {
        this.id = UUID.randomUUID(); this.owner = owner; this.recipientName = recipientName.trim();
        this.deliveryAddress = deliveryAddress.trim(); this.status = OrderStatus.PENDING_PAYMENT; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public String getRecipientName() { return recipientName; }
    public String getDeliveryAddress() { return deliveryAddress; }
    public OrderStatus getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public AppUser getOwner() { return owner; }
    public List<OrderItem> getItems() { return items; }
    public void addItem(OrderItem item) { items.add(item); item.setOrder(this); }
    public void setStatus(OrderStatus status) { this.status = status; }
}
