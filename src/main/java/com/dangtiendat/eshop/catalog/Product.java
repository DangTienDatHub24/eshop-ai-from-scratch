package com.dangtiendat.eshop.catalog;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 200)
    private String name;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(nullable = false)
    private int stock;
    @Column(nullable = false)
    private boolean active = true;
    @Version
    private Long version;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    protected Product() {}
    public Product(String name, String description, BigDecimal price, int stock, Category category) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.stock = stock;
        this.category = category;
    }
    public Long getId() { return id; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public boolean isActive() { return active; }
    public Long getVersion() { return version; }
    public Category getCategory() { return category; }
    public void decreaseStock(int quantity) {
        if (quantity < 1 || stock < quantity) throw new IllegalArgumentException("Insufficient stock");
        stock -= quantity;
    }
    public void restoreStock(int quantity) {
        if (quantity < 1) throw new IllegalArgumentException("Invalid quantity");
        stock = Math.addExact(stock, quantity);
    }
    public void revise(String name, String description, BigDecimal price, int stock, Category category, boolean active) {
        this.name = name; this.description = description; this.price = price;
        this.stock = stock; this.category = category; this.active = active;
    }
    public void deactivate() { active = false; }
}
