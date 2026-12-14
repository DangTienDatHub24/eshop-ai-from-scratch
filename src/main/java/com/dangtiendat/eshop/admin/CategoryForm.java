package com.dangtiendat.eshop.admin;

import jakarta.validation.constraints.*;

public record CategoryForm(@NotBlank(message = "Tên danh mục không được trống") @Size(max = 100) String name) {}
