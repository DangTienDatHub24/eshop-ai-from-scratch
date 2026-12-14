package com.dangtiendat.eshop.account;

import jakarta.validation.constraints.*;

public record Registration(
        @NotBlank(message = "Nhập họ tên") @Size(max = 100) String fullName,
        @NotBlank @Email(message = "Email không hợp lệ") @Size(max = 120) String email,
        @NotBlank @Size(min = 8, max = 72, message = "Mật khẩu từ 8 đến 72 ký tự") String password) {}
