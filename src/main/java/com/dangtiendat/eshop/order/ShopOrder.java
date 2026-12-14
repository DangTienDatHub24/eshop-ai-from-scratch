package com.dangtiendat.eshop.order;

import com.dangtiendat.eshop.account.AppUser;
import com.dangtiendat.eshop.catalog.Product;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Entity @Table(name = "shop_orders")
public class ShopOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false) @JoinColumn(name = "customer_id") private AppUser customer;
    @Column(nullable = false, length = 100) private String recipient;
    @Column(nullable = false, length = 20) private String phone;
    @Column(nullable = false, length = 500) private String address;
    @Enumerated(EnumType.STRING) @Column(nullable = false, length = 20) private OrderStatus status = OrderStatus.PENDING;
    @Column(nullable = false, precision = 14, scale = 2) private BigDecimal total = BigDecimal.ZERO;
    @Column(nullable = false) private LocalDateTime createdAt = LocalDateTime.now();
    @Column(nullable = false, unique = true, length = 36) private String requestKey;
    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL) private List<OrderItem> items = new ArrayList<>();

    protected ShopOrder() {}
    public ShopOrder(AppUser customer, CheckoutRequest request) {
        this.customer = customer; this.recipient = request.recipient().strip();
        this.phone = request.phone().strip(); this.address = request.address().strip(); this.requestKey = request.requestKey();
    }
    public void add(Product product, int quantity) {
        items.add(new OrderItem(this, product, quantity));
        total = total.add(product.getPrice().multiply(BigDecimal.valueOf(quantity)));
    }
    public Long getId() { return id; }
    public AppUser getCustomer() { return customer; }
    public String getRecipient() { return recipient; }
    public String getPhone() { return phone; }
    public String getAddress() { return address; }
    public OrderStatus getStatus() { return status; }
    public BigDecimal getTotal() { return total; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return Collections.unmodifiableList(items); }
    public void changeStatus(OrderStatus status) { this.status = status; }
}
