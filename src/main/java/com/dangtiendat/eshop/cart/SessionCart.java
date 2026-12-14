package com.dangtiendat.eshop.cart;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Component @SessionScope
public class SessionCart {
    private final Map<Long, Integer> items = new TreeMap<>();

    public synchronized void add(Long productId, int quantity) {
        if (quantity < 1 || quantity > 99) throw invalid();
        int updated = items.getOrDefault(productId, 0) + quantity;
        set(productId, updated);
    }
    public synchronized void set(Long productId, int quantity) {
        if (quantity < 0 || quantity > 99 || (quantity > 0 && !items.containsKey(productId) && items.size() >= 20)) throw invalid();
        if (quantity == 0) items.remove(productId);
        else items.put(productId, quantity);
    }
    public synchronized Map<Long, Integer> snapshot() { return new TreeMap<>(items); }
    public synchronized void clear() { items.clear(); }
    private ResponseStatusException invalid() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Giỏ hàng tối đa 20 mặt hàng, mỗi mặt hàng tối đa 99 sản phẩm");
    }
}
