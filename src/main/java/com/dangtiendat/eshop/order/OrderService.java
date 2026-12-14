package com.dangtiendat.eshop.order;

import com.dangtiendat.eshop.account.*;
import com.dangtiendat.eshop.catalog.*;
import jakarta.persistence.EntityManager;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service
public class OrderService {
    private final OrderRepository orders;
    private final ProductRepository products;
    private final UserRepository users;
    private final EntityManager entityManager;
    public OrderService(OrderRepository orders, ProductRepository products, UserRepository users, EntityManager entityManager) {
        this.orders = orders; this.products = products; this.users = users; this.entityManager = entityManager;
    }

    @Transactional
    public Long place(String email, CheckoutRequest request, Map<Long, Integer> cart) {
        // Serialize checkout for one account before checking its idempotency key.
        AppUser customer = users.findLockedByEmail(email).orElseThrow(() -> error(HttpStatus.UNAUTHORIZED, "Vui lòng đăng nhập lại"));
        var existing = orders.findByCustomerIdAndRequestKey(customer.getId(), request.requestKey());
        if (existing.isPresent()) return existing.get().getId();
        if (cart.isEmpty() || cart.size() > 20) throw error(HttpStatus.BAD_REQUEST, "Giỏ hàng không hợp lệ");
        ShopOrder order = new ShopOrder(customer, request);
        // Stable lock order prevents two multi-product checkouts locking in opposite order.
        for (var item : new TreeMap<>(cart).entrySet()) {
            if (item.getValue() == null || item.getValue() < 1 || item.getValue() > 99) throw error(HttpStatus.BAD_REQUEST, "Số lượng không hợp lệ");
            Product product = products.findLocked(item.getKey()).orElseThrow(() -> error(HttpStatus.CONFLICT, "Sản phẩm không còn bán"));
            entityManager.refresh(product);
            if (!product.isActive() || product.getStock() < item.getValue()) throw error(HttpStatus.CONFLICT, "Sản phẩm không đủ tồn kho: " + product.getName());
            order.add(product, item.getValue()); // Snapshot price and name from the database, never from the browser.
            product.decreaseStock(item.getValue());
        }
        return orders.saveAndFlush(order).getId();
    }

    @Transactional(readOnly = true)
    public Page<OrderView> mine(String email, int page) {
        if (page < 0 || page > 10000) throw error(HttpStatus.BAD_REQUEST, "Trang không hợp lệ");
        return orders.findByCustomerEmailIgnoreCaseOrderByCreatedAtDesc(email, PageRequest.of(page, 10)).map(OrderView::from);
    }
    @Transactional(readOnly = true)
    public OrderView detail(String email, Long id) {
        ShopOrder order = orders.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        if (!order.getCustomer().getEmail().equalsIgnoreCase(email)) throw error(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        return OrderView.from(order);
    }

    @Transactional(readOnly = true)
    public Page<OrderView> all(int page) {
        if (page < 0 || page > 10000) throw error(HttpStatus.BAD_REQUEST, "Trang không hợp lệ");
        return orders.findAll(PageRequest.of(page, 20, Sort.by("createdAt").descending())).map(OrderView::from);
    }
    @Transactional
    public void changeStatus(Long id, OrderStatus target) { transition(lockedOrder(id), target); }

    @Transactional
    public void cancelMine(String email, Long id) {
        ShopOrder order = lockedOrder(id);
        if (!order.getCustomer().getEmail().equalsIgnoreCase(email)) throw error(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng");
        if (order.getStatus() == OrderStatus.CANCELLED) return;
        if (order.getStatus() != OrderStatus.PENDING) throw error(HttpStatus.CONFLICT, "Chỉ hủy được đơn đang chờ xác nhận");
        transition(order, OrderStatus.CANCELLED);
    }
    private ShopOrder lockedOrder(Long id) {
        ShopOrder order = orders.findLocked(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy đơn hàng"));
        entityManager.refresh(order);
        return order;
    }
    private void transition(ShopOrder order, OrderStatus target) {
        OrderStatus current = order.getStatus();
        if (current == target) return;
        boolean allowed = switch (current) {
            case PENDING -> target == OrderStatus.CONFIRMED || target == OrderStatus.CANCELLED;
            case CONFIRMED -> target == OrderStatus.SHIPPING || target == OrderStatus.CANCELLED;
            case SHIPPING -> target == OrderStatus.COMPLETED;
            case COMPLETED, CANCELLED -> false;
        };
        if (!allowed) throw error(HttpStatus.CONFLICT, "Không thể chuyển trạng thái đơn hàng theo cách này");
        if (target == OrderStatus.CANCELLED) {
            var sorted = order.getItems().stream().sorted(Comparator.comparing(line -> line.getProduct().getId())).toList();
            for (OrderItem item : sorted) {
                Product product = products.findLocked(item.getProduct().getId()).orElseThrow();
                entityManager.refresh(product);
                product.restoreStock(item.getQuantity());
            }
        }
        order.changeStatus(target);
    }
    private ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }
}
