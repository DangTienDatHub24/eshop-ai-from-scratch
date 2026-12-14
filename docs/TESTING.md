# Phạm vi đã kiểm tra

Ngày chạy: **14/12/2026**. Java 17; Spring Boot 3.5.15; Spring AI 1.1.8.

## Kiểm tra tự động

Chạy `mvn test`: **25 tests, 0 failures, 0 errors, 0 skipped**.

| Bộ kiểm tra | Số test | Nội dung |
| --- | ---: | --- |
| `ApplicationSmokeTest` | 2 | Health, trang chủ, CSS |
| `CatalogIntegrationTest` | 2 | Tìm kiếm/lọc/sắp xếp trên H2 và lỗi đầu vào |
| `AccountSecurityTest` | 4 | Đăng ký, BCrypt, đăng nhập, quyền, CSRF, ứng dụng khi tắt AI |
| `AdminCatalogTest` | 4 | Render trang, validation, version, ngừng bán và danh mục |
| `CheckoutIntegrationTest` | 6 | Checkout, gửi lặp, rollback, mua đồng thời, quyền sở hữu, hủy và chuyển trạng thái |
| `AiHttpTest` | 3 | HTTP + security filter thật, model mock, giới hạn và lỗi upstream |
| `CatalogIndexTest` | 2 | Metadata, nguồn dữ liệu hiện tại, ID index ổn định |
| `AiShoppingServiceTest` | 2 | Đầu vào, prompt và tool chỉ đọc, ChatClient mock |

H2 trong bộ nhớ dành riêng cho test. Bộ test không đọc `.data/eshop` của người dùng. Các test checkout không bọc toàn bộ ca kiểm tra trong transaction của test: service được commit/rollback thực để xác minh tồn kho và cạnh tranh giữa hai transaction.

## Chạy trên trình duyệt

Đóng gói JAR bằng Maven, chạy trên cổng thử riêng với database H2 dưới `target/browser-smoke-data`. Chrome headless dùng profile riêng, không dùng profile duyệt web của người dùng.

Các bước đã hoàn thành:

1. Trang chủ hiển thị 6 sản phẩm mẫu; chụp ảnh desktop.
2. Khách chưa đăng nhập thêm 2 sản phẩm vào giỏ.
3. Mở checkout → chuyển tới login; đăng nhập CUSTOMER → quay lại checkout và giữ giỏ.
4. Điền thông tin giao hàng demo, gửi đơn COD, mở chi tiết đơn.
5. Gọi API sản phẩm để đối chiếu tồn kho giảm đúng 2.
6. Khách hủy đơn, đối chiếu tồn kho về số lượng ban đầu.
7. Trang trợ lý hiện trạng thái chưa sẵn sàng khi không bật AI.
8. Đăng xuất, đăng nhập ADMIN; mở dashboard, danh mục, sản phẩm và đơn đã hủy.
9. Đổi viewport 390 × 844, mở trang chủ; chiều rộng nội dung không vượt viewport.

Ảnh thật lưu tại `docs/images`. Các tiến trình thử đã được đóng sau khi chụp.

## Chưa kiểm tra

- MariaDB thật: migration được viết theo cú pháp chung H2 chế độ MariaDB/MariaDB, nhưng chưa chạy trên MariaDB server.
- PostgreSQL pgvector và Ollama/model thật: máy chưa có các dịch vụ này hoạt động. Test RAG và API dùng mock, không đánh giá chất lượng trả lời của model.
- Cổng thanh toán, vận chuyển và email: chưa có tích hợp trong phạm vi hiện tại.
- Triển khai production, hiệu năng tải lớn, độ bền session khi restart: chưa thực hiện.

## Tự kiểm tra nhanh

1. Chạy `EshopApplication`, đăng nhập `customer@eshop.test` / `LocalDemo!234`, tạo một đơn.
2. Đăng nhập `admin@eshop.test` / cùng mật khẩu; kiểm tra `/admin/orders` và cập nhật lần lượt CONFIRMED → SHIPPING → COMPLETED.
3. Dashboard phải tăng doanh thu đúng tổng của đơn hoàn thành. Đơn PENDING/CANCELLED không tính doanh thu.
4. Đổi tên/giá/tồn kho sản phẩm trong quản trị rồi mở lại trang khách; đơn cũ vẫn giữ tên/đơn giá lúc mua.
5. Nếu bật AI, làm đủ các bước cấu hình và index trong README; hỏi sản phẩm có thật, so sánh giá/tồn kho với trang chi tiết và thử hỏi sản phẩm không tồn tại.
