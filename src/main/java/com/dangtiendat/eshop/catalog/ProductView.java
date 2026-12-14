package com.dangtiendat.eshop.catalog;

import java.math.BigDecimal;

public record ProductView(Long id, String name, String description, BigDecimal price,
                          int stock, Long categoryId, String categoryName) {
    public static ProductView from(Product product) {
        return new ProductView(product.getId(), product.getName(), product.getDescription(),
                product.getPrice(), product.getStock(), product.getCategory().getId(),
                product.getCategory().getName());
    }
}
