package com.markethub.cart.domain;

import com.markethub.security.domain.AppUser;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "carts")
public class Cart {
    @Id private UUID id;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private AppUser owner;
    @OneToMany(mappedBy = "cart", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<CartItem> items = new ArrayList<>();

    protected Cart() {}
    public Cart(AppUser owner) { this.id = UUID.randomUUID(); this.owner = owner; }
    public UUID getId() { return id; }
    public AppUser getOwner() { return owner; }
    public List<CartItem> getItems() { return items; }
    public void add(CartItem item) { items.add(item); item.setCart(this); }
    public void clear() { items.clear(); }
}
