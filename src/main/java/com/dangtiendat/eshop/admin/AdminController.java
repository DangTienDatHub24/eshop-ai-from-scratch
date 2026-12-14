package com.dangtiendat.eshop.admin;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import org.springframework.web.server.ResponseStatusException;
import com.dangtiendat.eshop.catalog.*;
import com.dangtiendat.eshop.order.*;
import jakarta.validation.Valid;
import java.math.BigDecimal;

@Controller
public class AdminController {
    private final AdminCatalogService admin;
    private final CatalogService catalog;
    private final OrderService orderService;
    private final ProductRepository products;
    private final OrderRepository orders;
    public AdminController(AdminCatalogService admin, CatalogService catalog, OrderService orderService, ProductRepository products, OrderRepository orders) {
        this.admin = admin; this.catalog = catalog; this.orderService = orderService; this.products = products; this.orders = orders;
    }
    @GetMapping("/admin")
    public String dashboard(Model model) { model.addAttribute("summary", summary()); return "admin/dashboard"; }

    @GetMapping("/api/admin/summary") @ResponseBody
    public Summary summary() { return new Summary(products.countByActiveTrue(), orders.count(), orders.countByStatus(OrderStatus.PENDING), orders.completedRevenue()); }
    public record Summary(long products, long orders, long pending, BigDecimal revenue) {}

    @GetMapping("/admin/products")
    public String products(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("products", admin.list(page)); return "admin/products";
    }
    @GetMapping("/admin/products/new")
    public String create(Model model) {
        model.addAttribute("product", new ProductForm("", "", BigDecimal.ZERO, 0, null, true, null));
        model.addAttribute("categories", catalog.categories()); model.addAttribute("productId", null); return "admin/product-form";
    }
    @GetMapping("/admin/products/{id}/edit")
    public String edit(@PathVariable Long id, Model model) {
        model.addAttribute("product", admin.edit(id)); model.addAttribute("categories", catalog.categories());
        model.addAttribute("productId", id); return "admin/product-form";
    }
    @PostMapping({"/admin/products", "/admin/products/{id}"})
    public String save(@PathVariable(required = false) Long id, @Valid @ModelAttribute("product") ProductForm form, BindingResult errors, Model model) {
        if (!errors.hasErrors()) {
            try { if (id == null) admin.create(form); else admin.update(id, form); return "redirect:/admin/products"; }
            catch (ResponseStatusException invalid) { errors.reject("product", invalid.getReason()); }
        }
        model.addAttribute("productId", id); model.addAttribute("categories", catalog.categories()); return "admin/product-form";
    }
    @PostMapping("/admin/products/{id}/hide")
    public String hide(@PathVariable Long id, @RequestParam Long version, RedirectAttributes flash) {
        try { admin.deactivate(id, version); flash.addFlashAttribute("message", "Đã ngừng bán sản phẩm"); }
        catch (ResponseStatusException invalid) { flash.addFlashAttribute("message", invalid.getReason()); }
        return "redirect:/admin/products";
    }

    @GetMapping("/admin/categories")
    public String categories(Model model) {
        model.addAttribute("categories", catalog.categories()); model.addAttribute("category", new CategoryForm("")); return "admin/categories";
    }
    @PostMapping({"/admin/categories", "/admin/categories/{id}"})
    public String category(@PathVariable(required = false) Long id, @Valid @ModelAttribute("category") CategoryForm form, BindingResult errors, Model model) {
        if (!errors.hasErrors()) {
            try { admin.saveCategory(id, form); return "redirect:/admin/categories"; }
            catch (ResponseStatusException invalid) { errors.reject("category", invalid.getReason()); }
        }
        model.addAttribute("categories", catalog.categories()); return "admin/categories";
    }
    @PostMapping("/admin/categories/{id}/delete")
    public String deleteCategory(@PathVariable Long id, RedirectAttributes flash) {
        try { admin.deleteCategory(id); }
        catch (ResponseStatusException invalid) { flash.addFlashAttribute("message", invalid.getReason()); }
        return "redirect:/admin/categories";
    }

    @GetMapping("/admin/orders")
    public String orders(@RequestParam(defaultValue = "0") int page, Model model) {
        model.addAttribute("orders", orderService.all(page)); model.addAttribute("statuses", OrderStatus.values()); return "admin/orders";
    }
    @PostMapping("/admin/orders/{id}/status")
    public String status(@PathVariable Long id, @RequestParam OrderStatus status, RedirectAttributes flash) {
        try { orderService.changeStatus(id, status); flash.addFlashAttribute("message", "Đã cập nhật đơn hàng"); }
        catch (ResponseStatusException invalid) { flash.addFlashAttribute("message", invalid.getReason()); }
        return "redirect:/admin/orders";
    }
}
