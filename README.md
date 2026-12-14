# eShop AI

Ứng dụng mua sắm viết bằng **Java 17, Spring Boot, Thymeleaf và Spring AI**. Project được khởi tạo mới và phát triển lần lượt: khung ứng dụng → catalog → tài khoản → mua hàng → quản trị → trợ lý AI.

![Giao diện cửa hàng](docs/images/storefront-desktop.png)

[Xem giao diện điện thoại](docs/images/storefront-mobile.png) · [Giỏ hàng](docs/images/cart-desktop.png) · [Đặt hàng](docs/images/checkout-desktop.png) · [Quản trị](docs/images/admin-desktop.png)

## Chức năng

| Khách hàng | Quản trị |
| --- | --- |
| Tìm kiếm, lọc danh mục, sắp xếp giá, phân trang | Thêm/sửa/ngừng bán sản phẩm, chỉnh tồn kho |
| Xem sản phẩm, giỏ hàng theo session | Thêm/đổi tên/xóa danh mục trống |
| Đăng ký và đăng nhập | Xử lý đơn theo luồng trạng thái |
| Đặt hàng COD, xem lịch sử và hủy đơn đang chờ | Tổng số đơn, đơn chờ và doanh thu đơn hoàn thành |
| Trợ lý gợi ý sản phẩm khi bật AI | Cập nhật chỉ mục sản phẩm cho RAG |

Đây là bản thực hành: thanh toán COD, miễn phí vận chuyển trong demo; chưa tích hợp cổng thanh toán, đơn vị vận chuyển hoặc email. AI tư vấn, không được đặt đơn hay thay đổi dữ liệu.

## Chạy nhanh trong IntelliJ

1. Mở `pom.xml` thành Maven project, chọn JDK 17 trở lên.
2. Tải các dependency Maven.
3. Chạy `com.dangtiendat.eshop.EshopApplication`.
4. Mở **http://localhost:8080**.

Mặc định dùng H2 lưu tại `.data/eshop` và profile `demo`: không cần cài database hoặc AI để thử cửa hàng. Flyway tự tạo bảng; Hibernate kiểm tra mapping với schema. Dữ liệu còn sau khi tắt ứng dụng.

Tài khoản **chỉ dùng local**, mật khẩu chung `LocalDemo!234`:

| Vai trò | Email |
| --- | --- |
| Khách hàng | `customer@eshop.test` |
| Quản trị | `admin@eshop.test` |

Profile demo tạo 6 sản phẩm khi database trống. **Không bật demo khi triển khai thật**; chưa có cấu hình triển khai production trong repo.

```powershell
.\mvnw.cmd clean test
.\mvnw.cmd spring-boot:run
```

macOS/Linux dùng `./mvnw`. Wrapper tự tải Maven 3.9.16 ở lần đầu, cần Internet. Vẫn có thể dùng `mvn` nếu đã cài Maven.

## MariaDB thay H2

Tạo database rỗng `eshop`, hoặc dùng Compose. Sao chép `.env.example` thành `.env`, thay các mật khẩu, sau đó:

```powershell
docker compose up -d mariadb
```

Trong IntelliJ Run Configuration, đặt **Active profiles** = `mariadb` và environment variables:

```text
DB_URL=jdbc:mariadb://localhost:3306/eshop
DB_USERNAME=eshop
DB_PASSWORD=<mật khẩu đã đặt>
```

Spring Boot **không tự đọc `.env`**; Compose đọc file đó, còn ứng dụng cần biến môi trường trong Run Configuration hoặc shell. Chỉ bật thêm `demo` nếu muốn dữ liệu thử: `mariadb,demo`.

## Bật trợ lý AI

AI dùng **Ollama local** và **PostgreSQL có extension pgvector**; không dùng API key OpenAI. Database vector độc lập với database bán hàng.

1. Cài/chạy Ollama, tải model:

   ```powershell
   ollama pull llama3.2
   ollama pull nomic-embed-text
   ```

2. Điền `VECTOR_DB_PASSWORD` trong `.env`, chạy PostgreSQL pgvector:

   ```powershell
   docker compose --profile ai up -d vectors
   ```

3. Trong IntelliJ chọn profile `demo,ai` để thử với H2, hoặc `mariadb,demo,ai` để thử với MariaDB. Điền các biến `VECTOR_DB_*`, `OLLAMA_*` theo `.env.example`. Embedding `nomic-embed-text` dùng **768 chiều**; thay model phải chỉnh dimensions và tạo bảng vector tương ứng.
4. Đăng nhập ADMIN → **Quản trị → Cập nhật chỉ mục sản phẩm**.
5. Đăng nhập khách hàng → **Trợ lý AI**. Thử: “Gợi ý đồ dùng cho góc học tập dưới 300.000 đồng”.

Luồng RAG: câu hỏi → embedding → tìm sản phẩm trong pgvector → đọc lại giá/tồn kho/trạng thái từ database bán hàng → đưa dữ liệu vào prompt → Ollama trả lời. Model có thêm tool chỉ đọc catalog. Chỉ mục hỗ trợ tối đa 1.000 sản phẩm trong bản demo, upsert theo ID ổn định; sản phẩm ngừng bán bị loại khi đọc lại dữ liệu. Khi đổi mô tả, ADMIN cập nhật lại chỉ mục. Câu hỏi tối đa 350 ký tự, 12 lần/phút/session. Mỗi câu hỏi độc lập, chưa lưu lịch sử hội thoại.

## Kiểm tra

`.\mvnw.cmd test` chạy **25 bài kiểm tra**, không cần MariaDB, Ollama hoặc pgvector:

- Catalog: truy vấn thật trên H2, lọc, sắp xếp và render Thymeleaf.
- Tài khoản: BCrypt, đăng nhập, quyền ADMIN và CSRF qua filter thật.
- Đơn hàng: giá từ database, gửi lặp, rollback, hai khách tranh mua món cuối, quyền sở hữu, hủy và hoàn kho đúng một lần.
- Quản trị: validation, version chống sửa đè, quy tắc danh mục và trạng thái đơn.
- AI: kiểm tra HTTP, RAG, metadata, nguồn dữ liệu mới nhất, giới hạn đầu vào và tần suất; model/vector store được mock.

**Chưa kiểm thử AI với Ollama/model thật và pgvector đang chạy; chưa kiểm thử trên MariaDB thật.** Test H2 và mock không thay thế những lần chạy đó.

Đã chạy thêm bản JAR trên Chrome với database demo riêng: thêm giỏ khi chưa đăng nhập → đăng nhập giữ giỏ → đặt COD → tồn kho giảm → hủy → tồn kho hoàn lại; kiểm tra trang quản trị và giao diện 390 px không tràn ngang. Ảnh phía trên được chụp từ bản chạy này. Xem [phạm vi kiểm tra](docs/TESTING.md).

## Cấu trúc

```text
com.dangtiendat.eshop
├── account       # Tài khoản, đăng ký, dữ liệu đăng nhập
├── catalog       # Danh mục, sản phẩm, tìm kiếm và API đọc
├── cart          # Giỏ hàng trong session
├── order         # Checkout, đơn hàng, trạng thái và tồn kho
├── admin         # Giao diện quản trị
├── ai            # Spring AI, RAG, pgvector và tool chỉ đọc
├── config        # Security và dữ liệu demo
└── controller    # Trang chủ, trang sản phẩm và health API
```

Database: `categories → products → order_items ← shop_orders ← app_users`. Một danh mục có nhiều sản phẩm; một tài khoản có nhiều đơn; một đơn có nhiều dòng hàng. Dòng hàng giữ tên/đơn giá lúc mua. Ngừng bán giữ sản phẩm và lịch sử đơn.

Session cookie HttpOnly + SameSite Lax, CSRF giữ bật, mật khẩu BCrypt. Checkout lấy giá từ database và khóa sản phẩm theo ID tăng dần trong transaction; request key chống tạo đơn lặp. Đơn hoàn thành mới tính doanh thu.

Xem [hướng dẫn học theo từng bước](docs/LEARNING.md) và lịch sử commit để theo dõi phần được thêm ở mỗi mốc. Phạm vi đề tài tham khảo ứng dụng eShop được cung cấp; repo này triển khai mới theo từng bước, không nhập nguyên ZIP làm commit nền.
