package com.dangtiendat.eshop.order;

import jakarta.validation.constraints.*;

public record CheckoutRequest(
        @NotBlank(message = "Nhập tên người nhận") @Size(max = 100) String recipient,
        @NotBlank @Pattern(regexp = "[+0-9 ()-]{8,20}", message = "Số điện thoại không hợp lệ") String phone,
        @NotBlank @Size(min = 10, max = 500, message = "Địa chỉ từ 10 đến 500 ký tự") String address,
        @NotNull @Pattern(regexp = "[a-f0-9]{8}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{4}-[a-f0-9]{12}") String requestKey) {}
