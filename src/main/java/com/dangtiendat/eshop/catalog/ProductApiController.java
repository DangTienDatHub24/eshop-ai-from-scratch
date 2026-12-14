package com.dangtiendat.eshop.catalog;

import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
public class ProductApiController {
    private final CatalogService catalog;
    public ProductApiController(CatalogService catalog) { this.catalog = catalog; }

    @GetMapping
    public ProductPage list(@RequestParam(defaultValue = "") String q,
                           @RequestParam(required = false) Long category,
                           @RequestParam(defaultValue = "0") int page,
                           @RequestParam(defaultValue = "name") String sort) {
        var result = catalog.search(q, category, page, sort);
        return new ProductPage(result.getContent(), result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    @GetMapping("/{id}")
    public ProductView detail(@PathVariable Long id) { return catalog.detail(id); }

    public record ProductPage(List<ProductView> content, int page, int totalPages, long totalElements) {}
}
