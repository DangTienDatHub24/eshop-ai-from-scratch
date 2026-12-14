package com.dangtiendat.eshop.order;

import com.dangtiendat.eshop.cart.*;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.security.Principal;
import java.util.UUID;

@Controller
public class OrderController {
    private final OrderService orders;
    private final CartService carts;
    private final SessionCart cart;
    public OrderController(OrderService orders, CartService carts, SessionCart cart) { this.orders = orders; this.carts = carts; this.cart = cart; }

    @GetMapping("/checkout")
    public String checkout(Model model, HttpSession session) {
        String key = UUID.randomUUID().toString();
        session.setAttribute("checkoutKey", key);
        model.addAttribute("request", new CheckoutRequest("", "", "", key));
        model.addAttribute("cart", carts.summary());
        return "checkout";
    }

    @PostMapping("/checkout")
    public String place(@Valid @ModelAttribute("request") CheckoutRequest request, BindingResult errors,
                        Principal principal, HttpSession session, Model model) {
        if (request.requestKey() == null || !request.requestKey().equals(session.getAttribute("checkoutKey"))) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Phiên đặt hàng đã thay đổi. Vui lòng tải lại trang");
        if (!errors.hasErrors()) {
            try {
                Long id = orders.place(principal.getName(), request, cart.snapshot());
                cart.clear();
                return "redirect:/orders/" + id;
            } catch (ResponseStatusException invalid) { errors.reject("checkout", invalid.getReason()); }
        }
        model.addAttribute("cart", carts.summary());
        return "checkout";
    }

    @GetMapping("/orders")
    public String mine(Principal principal, @RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("orders", orders.mine(principal.getName(), page)); return "orders";
    }
    @GetMapping("/orders/{id}")
    public String detail(@PathVariable Long id, Principal principal, Model model) {
        model.addAttribute("order", orders.detail(principal.getName(), id)); return "order";
    }
    @PostMapping("/orders/{id}/cancel")
    public String cancel(@PathVariable Long id, Principal principal, RedirectAttributes flash) {
        try { orders.cancelMine(principal.getName(), id); flash.addFlashAttribute("message", "Đã hủy đơn hàng và hoàn tồn kho"); }
        catch (ResponseStatusException invalid) { flash.addFlashAttribute("message", invalid.getReason()); }
        return "redirect:/orders/" + id;
    }
}
