# eShop AI — Xây dựng từng bước

Dự án được khởi tạo mới và triển khai tuần tự. Mỗi bước có mã nguồn chạy được, kiểm tra phù hợp và một commit riêng; không nhập nguyên ứng dụng hoàn chỉnh từ ZIP vào commit đầu.

## Bước 1 — Khung ứng dụng

- Java 17, Spring Boot 3.5.15, Spring MVC và Thymeleaf.
- Trang chủ `/` và stylesheet responsive.
- API trạng thái `/api/health`.
- Kiểm tra khởi động ứng dụng, phản hồi HTTP, render template và tài nguyên CSS.

Chưa cần database hoặc dịch vụ AI để chạy bước này.

```text
mvn clean test
mvn spring-boot:run
```

Mở `http://localhost:8080`. Trong IntelliJ, mở `pom.xml`, tải Maven project và chạy `com.dangtiendat.eshop.EshopApplication`.

## Các bước tiếp theo

Bước 5 bổ sung quản trị danh mục, sản phẩm, tồn kho, đơn hàng và dashboard. Sản phẩm chỉ ngừng bán, giữ lịch sử đơn; version chống ghi đè dữ liệu cũ. Danh mục có sản phẩm không được xóa. Đơn chuyển theo luồng `PENDING → CONFIRMED → SHIPPING → COMPLETED`; ADMIN được hủy trước SHIPPING, khách chỉ hủy khi PENDING. Hủy hoàn kho một lần; doanh thu chỉ tính đơn COMPLETED.

Bước 4 bổ sung giỏ hàng theo session, đặt hàng COD, lưu giá lúc mua, lịch sử/chi tiết đơn riêng từng tài khoản. Checkout chạy trong transaction, khóa sản phẩm theo thứ tự ID, kiểm tra lại tồn kho, chống gửi lại cùng yêu cầu. Không nhận tổng tiền từ trình duyệt. Test tích hợp kiểm tra rollback toàn đơn, gửi đơn hai lần và hai khách tranh mua sản phẩm cuối cùng.

Bước 3 bổ sung đăng ký, đăng nhập bằng session, BCrypt, vai trò `CUSTOMER`/`ADMIN` và CSRF cho form POST. Khi chạy profile `demo`, tài khoản thử là `customer@eshop.test` hoặc `admin@eshop.test`, mật khẩu chung `LocalDemo!234`. Đây là tài khoản local công khai để thử ứng dụng; không bật profile demo khi triển khai. Người đăng ký mới luôn là CUSTOMER, không nhận role từ form.

Bước 2 đã bổ sung entity `Category`/`Product`, migration Flyway, tìm kiếm không phân biệt hoa thường, lọc danh mục, sắp xếp giá và phân trang. Trang chi tiết: `/products/{id}`; API: `/api/products?q=&category=&page=0&sort=name` và `/api/products/{id}`.

Chạy mặc định dùng H2 lưu trong `.data/eshop` và tạo 6 sản phẩm mẫu khi database rỗng. Dữ liệu không mất khi tắt ứng dụng. Bật profile `mariadb` cùng `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` để dùng MariaDB; database phải được tạo trước. Profile `demo` chỉ dành cho chạy thử, không bật khi đưa lên môi trường thật. Test tự dùng H2 trong bộ nhớ, không đụng database đang sử dụng.

1. Database, danh mục và sản phẩm.
2. Đăng ký, đăng nhập và phân quyền.
3. Giỏ hàng, đặt hàng và quản lý tồn kho.
4. Trang quản trị và API.
5. Trợ lý mua sắm với Ollama, RAG và pgvector.

Các mục trong lộ trình chưa được xem là đã hoàn thành. Ý tưởng và phạm vi chức năng tham khảo đề tài eShop; phần triển khai trong repository này được thực hiện mới theo từng bước.
