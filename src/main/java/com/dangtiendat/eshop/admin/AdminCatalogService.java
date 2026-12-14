package com.dangtiendat.eshop.admin;

import com.dangtiendat.eshop.catalog.*;
import jakarta.persistence.EntityManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;

@Service @Transactional
public class AdminCatalogService {
    private final ProductRepository products;
    private final CategoryRepository categories;
    private final EntityManager entityManager;
    public AdminCatalogService(ProductRepository products, CategoryRepository categories, EntityManager entityManager) {
        this.products = products; this.categories = categories; this.entityManager = entityManager;
    }
    @Transactional(readOnly = true)
    public Page<Row> list(int page) {
        if (page < 0 || page > 10000) throw error(HttpStatus.BAD_REQUEST, "Trang không hợp lệ");
        return products.findAll(PageRequest.of(page, 20, Sort.by("id").descending()))
                .map(p -> new Row(p.getId(), p.getName(), p.getPrice(), p.getStock(), p.isActive(), p.getVersion()));
    }
    @Transactional(readOnly = true)
    public ProductForm edit(Long id) { return ProductForm.from(products.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"))); }

    public Long create(ProductForm form) {
        Product product = new Product(form.name().strip(), form.description().strip(), form.price(), form.stock(), category(form.categoryId()));
        if (Boolean.FALSE.equals(form.active())) product.deactivate();
        return products.saveAndFlush(product).getId();
    }
    public void update(Long id, ProductForm form) {
        Product product = locked(id, form.version());
        product.revise(form.name().strip(), form.description().strip(), form.price(), form.stock(), category(form.categoryId()), Boolean.TRUE.equals(form.active()));
        products.flush();
    }
    public void deactivate(Long id, Long version) { locked(id, version).deactivate(); }
    private Product locked(Long id, Long expectedVersion) {
        Product product = products.findLocked(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Không tìm thấy sản phẩm"));
        entityManager.refresh(product);
        if (expectedVersion == null || !expectedVersion.equals(product.getVersion())) throw error(HttpStatus.CONFLICT, "Sản phẩm vừa thay đổi. Hãy tải lại trước khi sửa");
        return product;
    }
    private Category category(Long id) { return categories.findById(id).orElseThrow(() -> error(HttpStatus.NOT_FOUND, "Danh mục không tồn tại")); }

    public void saveCategory(Long id, CategoryForm form) {
        String name = form.name().strip();
        boolean duplicate = id == null ? categories.existsByNameIgnoreCase(name) : categories.existsByNameIgnoreCaseAndIdNot(name, id);
        if (duplicate) throw error(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại");
        Category category = id == null ? new Category(name) : category(id);
        category.rename(name);
        try { categories.saveAndFlush(category); }
        catch (DataIntegrityViolationException conflict) { throw error(HttpStatus.CONFLICT, "Tên danh mục đã tồn tại"); }
    }
    public void deleteCategory(Long id) {
        Category category = category(id);
        if (products.existsByCategoryId(id)) throw error(HttpStatus.CONFLICT, "Danh mục có sản phẩm nên không thể xóa");
        try { categories.delete(category); categories.flush(); }
        catch (DataIntegrityViolationException conflict) { throw error(HttpStatus.CONFLICT, "Danh mục đang được sử dụng"); }
    }
    private ResponseStatusException error(HttpStatus status, String message) { return new ResponseStatusException(status, message); }
    public record Row(Long id, String name, BigDecimal price, int stock, boolean active, Long version) {}
}
