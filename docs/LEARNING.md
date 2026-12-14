# Học project theo từng bước

Đọc theo luồng **giao diện → controller → service → repository → entity/database → response**. Mỗi commit là một bước triển khai thật, có test trước khi push.

| Bước | Commit | Đọc từ đâu | Tự thử |
| --- | --- | --- | --- |
| 1. Khởi tạo | `4c77368` | `EshopApplication`, `HomeController`, `HealthController` | Mở `/`, gọi `/api/health` |
| 2. Catalog | `791cae5` | `home.html` → `HomeController` → `CatalogService` → `ProductRepository` | Tìm “sổ”, chọn danh mục, đổi sắp xếp giá |
| 3. Tài khoản | `7498632` | `SecurityConfig`, `AccountController`, `AccountService`, `AppUser` | Đăng ký, đăng nhập; CUSTOMER mở `/admin` phải 403 |
| 4. Mua hàng | `ad3da68` | `product.html` → `CartController` → `OrderController` → `OrderService` | Thêm 2 sản phẩm, đặt COD, kiểm tra tồn kho giảm 2 |
| 5. Quản trị | `477ff04` | `AdminController`, `AdminCatalogService`, `OrderService.transition` | Hủy đơn và kiểm tra hoàn kho; không nhảy thẳng PENDING → COMPLETED |
| 6. AI | Xem commit `feat: add optional Ollama shopping assistant with RAG` | `assistant.js` → `AiController` → `AiShoppingService` → `CatalogIndex` → `CatalogSnapshots` | Khi chưa bật AI, cửa hàng vẫn chạy; khi bật đủ dịch vụ, index rồi hỏi |

## Các lớp đáng hiểu trước

- `Product`: entity sản phẩm, có `@ManyToOne` tới `Category`, `@Version` chống cập nhật cũ. Giảm/hoàn kho chỉ đổi dữ liệu bên trong transaction của service.
- `ProductRepository`: JPQL dùng tên entity/thuộc tính Java, không dùng tên bảng. `PageRequest` quyết định số trang, kích thước trang và sắp xếp. Truy vấn `findLocked` dùng khóa ghi khi đặt hàng.
- `CatalogService`: giới hạn đầu vào, chọn cột sắp xếp từ danh sách cho phép, chuyển entity thành `ProductView` trong transaction để không lộ entity và không phụ thuộc Open Session in View.
- `AccountService`: chuẩn hóa email, băm BCrypt; người đăng ký luôn CUSTOMER. Spring Security gọi `loadUserByUsername` khi xử lý POST `/login`, nên controller không tự kiểm tra mật khẩu.
- `SecurityConfig`: URL đọc catalog công khai; `/admin/**` và `/api/admin/**` cần ADMIN; đặt hàng cần đăng nhập. Form dùng cookie session nên giữ CSRF.
- `SessionCart`: chỉ giữ ID và số lượng, không giữ giá từ trình duyệt. Mỗi session có giỏ riêng, giới hạn 20 mặt hàng × 99 sản phẩm.
- `OrderService.place`: khóa tài khoản → tìm request key cũ → kiểm tra giỏ → khóa từng sản phẩm theo ID → kiểm tra tồn kho → lưu đơn và giá lúc mua → commit. Sai ở giữa thì rollback cả đơn lẫn tồn kho.
- `OrderService.transition`: kiểm tra trạng thái hiện tại, từ chối chuyển sai luồng. Hủy chỉ hoàn kho khi chuyển sang CANCELLED lần đầu; gọi lại cùng trạng thái không làm lại.
- `AdminCatalogService`: validation từ form trước, service kiểm tra quan hệ và version; ngừng bán thay vì xóa sản phẩm đã có lịch sử.
- `AiConfiguration`: tạo kết nối vector độc lập bên trong bean VectorStore, không thay DataSource chính của JPA/Flyway.
- `CatalogIndex`: tìm gần nghĩa bằng vector rồi lấy lại sản phẩm hiện tại. Dữ liệu vector cũ không được dùng làm giá/tồn kho chính thức.
- `ReadOnlyProductTools`: chỉ tìm/xem sản phẩm. Không có tool ghi đơn, thanh toán hoặc sửa tồn kho.
- `AiController`: kiểm tra form JSON, quyền/CSRF từ Security, giới hạn tần suất và trả thông báo an toàn khi AI lỗi.

## Câu hỏi nên tự trả lời

1. Nếu trình duyệt gửi `total=1`, vì sao đơn vẫn đúng tiền? Vì `OrderService` tính lại từ `Product.price` trong database.
2. Nếu đặt hai món mà món thứ hai hết hàng, món thứ nhất có mất kho không? Không: toàn bộ `place` là một transaction và exception làm rollback.
3. Hai khách cùng mua món cuối thì sao? Khóa ghi khiến lượt sau đọc lại tồn kho sau lượt trước; chỉ một đơn được chấp nhận. Xem test đồng thời trong `CheckoutIntegrationTest`.
4. Vì sao cả `@Version` và khóa ghi? Version phát hiện form quản trị cũ; khóa ghi bảo vệ chuỗi đọc–kiểm tra–cập nhật tồn kho trong giao dịch.
5. Vì sao đơn lưu `unitPrice` riêng? Giá catalog có thể đổi; hóa đơn cũ vẫn phải phản ánh giá đã mua.
6. Vì sao không tắt CSRF? Đăng nhập dùng cookie session tự gửi theo trình duyệt. CSRF token bảo vệ các thao tác thay đổi dữ liệu.
7. Giá trong vector cũ thì sao? Index chủ yếu lưu mô tả; sau tìm kiếm, hệ thống đọc lại giá và trạng thái bán từ database bán hàng.
8. Test AI có chứng minh model thật hoạt động không? Chưa: bộ test dùng mock để kiểm tra luồng phần mềm; vẫn cần chạy Ollama và pgvector thật theo README.

## Tự luyện thay đổi nhỏ

1. Đổi kích thước trang catalog từ 12 thành 6 trong `CatalogService`, chạy test, kiểm tra phân trang trên giao diện.
2. Thêm giới hạn giá tối thiểu/tối đa: thêm request parameter trong controller, điều kiện JPQL, rồi trường lọc trong form; kiểm tra cả giá âm và min lớn hơn max.
3. Thêm trường thương hiệu: migration mới V4, entity, form, mapper và template. Không sửa migration V1 đã chạy.
4. Thêm điều kiện chỉ được hủy PENDING trong 30 phút: sửa kiểm tra tại service, không chỉ ẩn nút giao diện; test đơn quá hạn và quyền sở hữu.
5. Thay giới hạn câu hỏi AI: đổi hằng số `AiQuestion.MAX_LENGTH`, cập nhật test biên. Template và thông báo dùng cùng hằng số nên đi theo.

Mỗi lần sửa: xác định dữ liệu vào → tìm lớp quyết định quy tắc → sửa phần cần thiết → kiểm tra trường hợp hợp lệ và không hợp lệ → chạy `mvn test` → xem diff trước commit.
