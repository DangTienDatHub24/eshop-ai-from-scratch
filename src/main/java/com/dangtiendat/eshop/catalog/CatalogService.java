package com.dangtiendat.eshop.catalog;

import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final ProductRepository products;
    private final CategoryRepository categories;

    public CatalogService(ProductRepository products, CategoryRepository categories) {
        this.products = products;
        this.categories = categories;
    }

    public Page<ProductView> search(String query, Long category, int page, String sort) {
        String keyword = query == null ? "" : query.strip();
        if (keyword.length() > 100 || page < 0 || page > 10000) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Từ khóa hoặc số trang không hợp lệ");
        }
        Sort ordering = switch (sort) {
            case "price-asc" -> Sort.by("price").ascending().and(Sort.by("id"));
            case "price-desc" -> Sort.by("price").descending().and(Sort.by("id"));
            case "name" -> Sort.by("name").ascending().and(Sort.by("id"));
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cách sắp xếp không hợp lệ");
        };
        return products.search(keyword, category, PageRequest.of(page, 12, ordering)).map(ProductView::from);
    }

    public ProductView detail(Long id) {
        return products.findById(id).filter(Product::isActive).map(ProductView::from)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
    }

    public List<Category> categories() { return categories.findAllByOrderByNameAsc(); }
}
