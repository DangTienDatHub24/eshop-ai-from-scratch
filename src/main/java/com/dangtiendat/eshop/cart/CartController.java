package com.dangtiendat.eshop.cart;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;

@Controller @RequestMapping("/cart")
public class CartController {
    private final CartService carts;
    public CartController(CartService carts) { this.carts = carts; }
    @GetMapping public String view(Model model) { model.addAttribute("cart", carts.summary()); return "cart"; }

    @PostMapping("/add/{id}")
    public String add(@PathVariable Long id, @RequestParam(defaultValue = "1") int quantity, RedirectAttributes flash) {
        try { carts.add(id, quantity); flash.addFlashAttribute("message", "Đã thêm vào giỏ hàng"); }
        catch (ResponseStatusException invalid) { flash.addFlashAttribute("message", invalid.getReason()); }
        return "redirect:/cart";
    }
    @PostMapping("/update/{id}")
    public String update(@PathVariable Long id, @RequestParam int quantity, RedirectAttributes flash) {
        try { carts.update(id, quantity); }
        catch (ResponseStatusException invalid) { flash.addFlashAttribute("message", invalid.getReason()); }
        return "redirect:/cart";
    }
}
