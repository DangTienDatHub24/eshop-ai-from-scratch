package com.dangtiendat.eshop.ai;

import com.dangtiendat.eshop.catalog.*;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Component
public class ReadOnlyProductTools {
    private final CatalogService catalog;
    public ReadOnlyProductTools(CatalogService catalog) { this.catalog = catalog; }
    @Tool(description = "Read current catalog products by a short Vietnamese product-name keyword; returns at most 5 products. No order changes.")
    public List<ProductView> searchProducts(String keyword) {
        if (keyword == null || keyword.length() > 100) return List.of();
        return catalog.search(keyword, null, 0, "name").getContent().stream().limit(5).toList();
    }
    @Tool(description = "Read current price, stock and description of an active product by its numeric ID. Returns null if unavailable.")
    public ProductView productDetails(Long id) {
        if (id == null || id < 1) return null;
        try { return catalog.detail(id); }
        catch (ResponseStatusException unavailable) { return null; }
    }
}
