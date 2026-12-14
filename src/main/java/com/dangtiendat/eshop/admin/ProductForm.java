package com.dangtiendat.eshop.admin;

import com.dangtiendat.eshop.catalog.Product;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductForm(
        @NotBlank @Size(max = 200) String name,
        @NotBlank @Size(max = 2000) String description,
        @NotNull @DecimalMin("0") @Digits(integer = 10, fraction = 2) BigDecimal price,
        @NotNull @Min(0) @Max(1000000) Integer stock,
        @NotNull Long categoryId, Boolean active, Long version) {
    public static ProductForm from(Product product) {
        return new ProductForm(product.getName(), product.getDescription(), product.getPrice(),
                product.getStock(), product.getCategory().getId(), product.isActive(), product.getVersion());
    }
}
