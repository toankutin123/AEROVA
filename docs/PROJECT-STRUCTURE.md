# Cấu trúc AEROVA theo vai trò và nghiệp vụ

## Frontend

`frontend/src/main.jsx` là điểm khởi động; `app/App.jsx` khai báo route, hiệu ứng chuyển trang và khung ứng dụng. Hai khu vực chính là `user` và `admin`; `shared` chứa thành phần dùng chung, không phụ thuộc ngược vào hai khu vực này.

| Thư mục trong frontend/src | Trách nhiệm |
|---|---|
| `user/pages/home` | Trang chủ và nội dung khám phá |
| `user/pages/auth` | Đăng nhập, đăng ký, quên/đổi lại mật khẩu |
| `user/pages/account` | Hồ sơ, kế hoạch đã lưu, hành trình cá nhân |
| `user/pages/flights` | Đặt vé, màn chi tiết vé, kiểm tra mã vé |
| `user/pages/holidays` | Tìm combo, chi tiết combo, đặt combo |
| `user/pages/transfers` | Đặt xe, hồ sơ tài xế, nhận và thực hiện chuyến xe |
| `user/pages/driver` | Trang doanh thu/đánh giá của tài xế |
| `user/components/home` | Máy bay Three.js, ô cửa điểm đến, thời tiết |
| `user/components/flights` | Khung giao diện đặt vé |
| `user/hooks`, `user/styles` | Hook thời tiết và CSS khu vực khách |
| `admin/pages` | Trang điều hướng các chức năng quản trị |
| `admin/features/account` | Quản lý tài khoản |
| `admin/features/flights` | Tạo chuyến, đổi lịch/giá/trạng thái, sơ đồ ghế |
| `admin/features/holidays` | Quản lý combo và form chỉnh sửa |
| `admin/features/payment` | Danh sách giao dịch |
| `admin/features/review` | Quản lý đánh giá |
| `admin/features/analytics` | Dashboard, biểu đồ và thống kê |
| `admin/features/driver`, `admin/features/transfers` | Duyệt tài xế, điều phối xe và bảng giá |
| `admin/components`, `admin/hooks` | Thành phần hỗ trợ dùng trong admin |
| `shared/auth`, `shared/context` | Chặn route theo phiên/vai trò, trạng thái đăng nhập |
| `shared/layouts`, `shared/components` | Khung tài khoản/quản trị, thông báo, menu, bảng/phân trang |
| `shared/features/booking` | Danh sách và chi tiết vé dùng cho cả khách/admin |
| `shared/features/flights` | Thông báo chuyến bay bị ảnh hưởng và xử lý phản hồi |
| `shared/features/holidays` | Danh sách/chi tiết đơn combo dùng cho khách/admin |
| `shared/features/payment` | Form thanh toán demo dùng cho nhiều nghiệp vụ |
| `shared/features/driver`, `shared/features/transfers` | Thống kê tài xế, đánh giá/thanh toán chuyến xe |
| `shared/features/notification` | Thông báo theo ngày |
| `shared/data`, `shared/hooks`, `shared/services`, `shared/styles` | Dữ liệu/hàm giá, hook tải dữ liệu, API client, CSS dùng chung |

Các component có cờ `admin` dùng chung chỉ quyết định cách hiển thị. Quyền truy cập dữ liệu vẫn được kiểm tra tại backend.

## Backend

Giữ kiến trúc theo lớp. Bên trong **mỗi lớp** chia tiếp theo nghiệp vụ; không đặt controller bên trong config.

Ví dụ thanh toán:

- `controller/payment/PaymentController.java`: nhận và kiểm tra request thanh toán.
- `dto/payment/PaymentDtos.java`: cấu trúc request, ràng buộc phương thức/kịch bản.
- `service/payment/PaymentService.java`: xử lý thanh toán vé cũ/chuyến xe, chống thanh toán trùng và danh sách giao dịch.
- `repository/common/SqlQueryRepository.java`: chuẩn hóa kết quả JDBC dùng chung.

| Lớp | Các nhóm hiện có |
|---|---|
| `controller` | account, analytics, auth, booking, common, driver, flight, holidays, notification, payment, review, transfer |
| `dto` | account, auth, booking, flight, holidays, payment, review, transfer |
| `service` | account, analytics, auth, booking, common, driver, flight, holidays, notification, payment, review, security, transfer |
| `repository` | account, common, notification |
| `entity` | account |
| `config` | security, booking, seed |

Đường dẫn gốc: `backend/src/main/java/com/airline/`.

- `config/security/SecurityConfig`: phân quyền, CSRF và phiên đăng nhập.
- `config/booking/BookingExpiry`: tác vụ giải phóng giữ chỗ hết hạn.
- `config/seed`: dữ liệu demo và cơ chế seed hiện có.
- `controller/common/ApiErrors`: xử lý lỗi API dùng chung.
- `service/common/CommerceSupport`: giờ Việt Nam, ánh xạ dữ liệu truy vấn, hỗ trợ ghi thông báo.
- `service/security/DocumentCrypto`: mã hóa/giải mã thông tin giấy tờ.
- `repository/notification/NotificationRepository`: ghi thông báo, đếm chưa đọc và đánh dấu đã đọc.

Dự án hiện dùng **Spring JDBC/JdbcTemplate**, chưa chuyển sang JPA. Phần lớn service đang thực hiện các câu SQL trong transaction như bản trước. Vì vậy không tạo entity/repository rỗng cho mọi bảng chỉ để lấp đầy thư mục. Những repository/entity thực sự tồn tại đã được phân nhóm; khi bổ sung lớp truy cập dữ liệu cho một nghiệp vụ, tạo trong `repository/<nghiep-vu>` và `entity/<nghiep-vu>` tương ứng.

Thanh toán toàn bộ đơn Booking V2 vẫn nằm trong `BookingV2Service`; thanh toán/hoàn tiền combo vẫn nằm trong `HolidayOrderService`. Đây là transaction gắn với đơn, giữ ghế/giá, phát hành vé và lịch sử; việc chia thư mục không tách rời transaction đó. Các đường dẫn API, ràng buộc dữ liệu và chính sách thanh toán được giữ nguyên.

## Các file lớn đã tách

| Trước | Sau |
|---|---|
| `frontend/src/pages/AdminPage.jsx` | Trang điều hướng + UsersAdmin + HolidaysAdmin + hook admin |
| `frontend/src/components/CommerceSections.jsx` | Hook/data/UI chung + PaymentBox + BookingHistory + TransferFeedback + AnalyticsDashboard + PaymentsAdmin + ReviewsAdmin |
| `frontend/src/pages/BookingV2.jsx` | FlightBookingPage + BookingDetailPage + TicketCheckPage + danh sách/chi tiết/helper dùng chung |
| `frontend/src/pages/FlightOperations.jsx` | FlightOperations của admin + FlightImpacts dùng chung |
| `frontend/src/pages/HolidayOrders.jsx` | HolidayCheckout của user + đơn/tóm tắt Holidays dùng chung |
| `frontend/src/components/AdminTransferSections.jsx` | DriversAdmin + TransfersAdmin + helper admin |
| `backend/.../controller/PortalController.java` | Controller tài khoản, Holidays, tài xế, xe, thông báo và thống kê |
| `backend/.../controller/CommerceController.java` | Controller tìm chuyến, đặt vé cũ, thanh toán, đánh giá và thống kê |
| `backend/.../service/CommerceService.java` | FlightSearchService, LegacyBookingService, PaymentService, ReviewService, AnalyticsService, NotificationService, CommerceSupport và repository chung |
| `backend/.../dto/PortalDtos.java` | AccountDtos và HolidayDtos |
| Request record lồng trong controller | HolidayOrderDtos, BookingDemoDtos, PaymentDtos, LegacyBookingDtos, ReviewDtos |

Bảng kê toàn bộ file mới nằm ở [SOURCE-FILES.md](SOURCE-FILES.md). Các tài liệu hướng dẫn cũ có thể nhắc tên file trước khi tách; dùng bảng trên để tìm vị trí mới.

## Cập nhật dự án đang dùng

**Không chép đè trộn hai cây `src` cũ và mới.** File đã di chuyển sẽ không tự mất ở vị trí cũ; Spring Boot có thể nhận hai bean/controller cùng chức năng.

Cách giữ nguyên dự án và database đang sử dụng:

1. Giải nén bản mới vào **một thư mục tạm khác** để lấy source.
2. Dừng frontend/backend đang chạy từ IDE. Nếu dùng Docker, mở terminal ở dự án hiện tại và chạy `docker compose stop frontend backend`.
3. Sao lưu rồi thay **toàn bộ** `frontend/src`, `backend/src` và `frontend/tests` bằng ba thư mục tương ứng của bản mới. Đặt bản sao lưu **bên ngoài** hai thư mục `src` (ví dụ `backups/structure-before/`). Không để file Java cũ trong `backend/src/main/java`.
4. Chép bản mới của thư mục `scripts`, thư mục `docs`, `database/PROJECT-STRUCTURE.md` và `README.md` để đồng bộ tài liệu/công cụ đóng gói.
5. Giữ nguyên `.env`, `backend/data`, các volume `postgres_data`, `backend_data` và tên Compose project hiện tại. Bản này không yêu cầu thay schema hoặc seed lại DB.
6. Trong thư mục dự án hiện tại, chạy:

```powershell
docker compose up -d --build --pull always
```

Các cổng tiếp tục là PostgreSQL **5433**, backend **8080**, frontend **5173**, Adminer **8081**; timezone **Asia/Ho_Chi_Minh**.

Nếu chạy bằng IDE: dùng JDK 21 theo `pom.xml`, chạy `mvn clean test` trong backend để xóa class ở package cũ; frontend chạy `npm run build` hoặc `npm run dev`. Khi IntelliJ chưa nhận đường dẫn mới, reload Maven project.

## Quy ước khi thêm chức năng

1. Màn dành riêng khách/tài xế → `user`; màn quản trị → `admin`; chỉ đưa vào `shared` khi có mục đích tái sử dụng.
2. Controller chỉ nhận request và gọi service; record request/response đặt trong DTO của đúng nghiệp vụ.
3. Quy tắc trạng thái, tiền, quyền truy cập, khóa và transaction đặt ở service; truy vấn tách thêm đặt trong repository cùng nghiệp vụ.
4. Không đưa API quản trị vào frontend như một cơ chế bảo vệ duy nhất; backend vẫn phải kiểm tra quyền.
5. Test backend đặt dưới `backend/src/test/java/com/airline/<nghiep-vu>`; test frontend hiện có nằm trong `frontend/tests`.
