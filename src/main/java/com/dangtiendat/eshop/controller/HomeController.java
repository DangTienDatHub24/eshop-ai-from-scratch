package com.dangtiendat.eshop.controller;

import org.springframework.stereotype.Controller;
import com.dangtiendat.eshop.catalog.CatalogService;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {
    private final CatalogService catalog;
    public HomeController(CatalogService catalog) { this.catalog = catalog; }
    @GetMapping("/")
    public String home(@RequestParam(defaultValue = "") String q,
                       @RequestParam(required = false) Long category,
                       @RequestParam(defaultValue = "0") int page,
                       @RequestParam(defaultValue = "name") String sort, Model model) {
        model.addAttribute("products", catalog.search(q, category, page, sort));
        model.addAttribute("categories", catalog.categories());
        model.addAttribute("q", q);
        model.addAttribute("category", category);
        model.addAttribute("sort", sort);
        return "home";
    }

    @GetMapping("/products/{id}")
    public String product(@PathVariable Long id, Model model) {
        model.addAttribute("product", catalog.detail(id));
        return "product";
    }
}
