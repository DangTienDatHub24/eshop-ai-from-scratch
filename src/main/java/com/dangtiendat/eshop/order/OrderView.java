package com.dangtiendat.eshop.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderView(Long id, String recipient, String phone, String address, OrderStatus status,
                        BigDecimal total, LocalDateTime createdAt, List<Line> items) {
    public static OrderView from(ShopOrder order) {
        return new OrderView(order.getId(), order.getRecipient(), order.getPhone(), order.getAddress(),
                order.getStatus(), order.getTotal(), order.getCreatedAt(), order.getItems().stream()
                .map(item -> new Line(item.getProductName(), item.getUnitPrice(), item.getQuantity(),
                        item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())))).toList());
    }
    public record Line(String name, BigDecimal price, int quantity, BigDecimal subtotal) {}
}
