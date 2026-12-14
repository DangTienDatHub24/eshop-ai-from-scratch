package com.dangtiendat.eshop.config;

import com.dangtiendat.eshop.catalog.*;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true")
public class DemoCatalog implements CommandLineRunner {
    private final CategoryRepository categories;
    private final ProductRepository products;
    public DemoCatalog(CategoryRepository categories, ProductRepository products) {
        this.categories = categories;
        this.products = products;
    }

    @Override @Transactional
    public void run(String... args) {
        if (categories.count() != 0 || products.count() != 0) return;
        Category desk = categories.save(new Category("Góc làm việc"));
        Category travel = categories.save(new Category("Di chuyển"));
        Category home = categories.save(new Category("Đời sống"));
        products.saveAll(List.of(
                new Product("Đèn bàn tối giản", "Ánh sáng dịu với ba mức sáng cho góc học tập và làm việc.", new BigDecimal("329000"), 20, desk),
                new Product("Sổ tay chấm bi A5", "Giấy 100 gsm, bìa cứng, 160 trang để ghi chép mỗi ngày.", new BigDecimal("89000"), 50, desk),
                new Product("Bàn phím cơ mini", "Bố cục 68 phím, kết nối USB-C, phù hợp không gian nhỏ.", new BigDecimal("790000"), 12, desk),
                new Product("Bình giữ nhiệt 500 ml", "Bình inox hai lớp, nắp kín, thuận tiện mang theo.", new BigDecimal("219000"), 30, travel),
                new Product("Túi tote canvas", "Chất vải dày, ngăn trong có khóa, dùng đi học hoặc đi làm.", new BigDecimal("159000"), 25, travel),
                new Product("Ly gốm thủ công", "Dung tích 350 ml, men trắng kem, tay cầm chắc chắn.", new BigDecimal("129000"), 18, home)
        ));
    }
}
