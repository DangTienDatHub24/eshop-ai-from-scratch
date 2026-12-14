package com.dangtiendat.eshop.cart;

import com.dangtiendat.eshop.catalog.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class CartService {
    private final SessionCart cart;
    private final ProductRepository products;
    public CartService(SessionCart cart, ProductRepository products) { this.cart = cart; this.products = products; }

    @Transactional(readOnly = true)
    public void add(Long id, int quantity) {
        Product product = products.findById(id).filter(Product::isActive)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sản phẩm không còn bán"));
        if (quantity < 1 || quantity > 99 || cart.snapshot().getOrDefault(id, 0) + quantity > product.getStock()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Số lượng vượt tồn kho hoặc không hợp lệ");
        }
        cart.add(id, quantity);
    }
    public void update(Long id, int quantity) { cart.set(id, quantity); }

    @Transactional(readOnly = true)
    public Summary summary() {
        var quantities = cart.snapshot();
        var found = products.findAllById(quantities.keySet()).stream().collect(Collectors.toMap(Product::getId, Function.identity()));
        List<Line> lines = new ArrayList<>();
        BigDecimal total = BigDecimal.ZERO;
        for (var item : quantities.entrySet()) {
            Product product = found.get(item.getKey());
            boolean available = product != null && product.isActive() && product.getStock() >= item.getValue();
            BigDecimal price = product == null ? BigDecimal.ZERO : product.getPrice();
            BigDecimal subtotal = price.multiply(BigDecimal.valueOf(item.getValue()));
            lines.add(new Line(item.getKey(), product == null ? "Sản phẩm không còn bán" : product.getName(), price, item.getValue(), available, subtotal));
            total = total.add(subtotal);
        }
        return new Summary(List.copyOf(lines), total, !lines.isEmpty() && lines.stream().allMatch(Line::available));
    }
    public record Line(Long id, String name, BigDecimal price, int quantity, boolean available, BigDecimal subtotal) {}
    public record Summary(List<Line> lines, BigDecimal total, boolean canCheckout) {}
}
