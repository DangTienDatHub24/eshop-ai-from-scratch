package com.dangtiendat.eshop.ai;

import com.dangtiendat.eshop.catalog.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;

@Service @Transactional(readOnly = true)
public class CatalogSnapshots {
    private final ProductRepository products;
    public CatalogSnapshots(ProductRepository products) { this.products = products; }

    public List<ProductView> indexable() {
        if (products.countByActiveTrue() > 1000) throw new ResponseStatusException(HttpStatus.CONFLICT, "Bản demo hỗ trợ lập chỉ mục tối đa 1000 sản phẩm");
        return products.findByActiveTrueOrderByIdAsc(PageRequest.of(0, 1000)).stream().map(ProductView::from).toList();
    }
    public List<ProductView> current(Collection<Long> ids) {
        return products.findAllById(ids).stream().filter(Product::isActive).map(ProductView::from).toList();
    }
}
