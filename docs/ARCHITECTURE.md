# Kiến trúc và hướng dẫn đọc mã nguồn

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [docs/PROJECT-STRUCTURE.md](#source-docs-project-structure-md)
- [docs/BACKEND-CODE-GUIDE.md](#source-docs-backend-code-guide-md)
- [docs/SOURCE-FILES.md](#source-docs-source-files-md)
- [database/PROJECT-STRUCTURE.md](#source-database-project-structure-md)
- [backend/README.md](#source-backend-readme-md)


---

<a id="source-docs-project-structure-md"></a>

## docs/PROJECT-STRUCTURE.md

### Cấu trúc AEROVA theo vai trò và nghiệp vụ

#### Frontend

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

#### Backend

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

#### Các file lớn đã tách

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

Bảng kê toàn bộ file mới nằm ở [SOURCE-FILES.md](ARCHITECTURE.md#source-docs-source-files-md). Các tài liệu hướng dẫn cũ có thể nhắc tên file trước khi tách; dùng bảng trên để tìm vị trí mới.

#### Cập nhật dự án đang dùng

**Không chép đè trộn hai cây `src` cũ và mới.** File đã di chuyển sẽ không tự mất ở vị trí cũ; Spring Boot có thể nhận hai bean/controller cùng chức năng.

Cách giữ nguyên dự án và database đang sử dụng:

1. Giải nén bản mới vào **một thư mục tạm khác** để lấy source.
2. Dừng frontend/backend đang chạy từ IDE. Nếu dùng Docker, mở terminal ở dự án hiện tại và chạy `docker compose stop frontend backend`.
3. Sao lưu rồi thay **toàn bộ** `frontend/src`, `backend/src` và `frontend/tests` bằng ba thư mục tương ứng của bản mới. Đặt bản sao lưu **bên ngoài** hai thư mục `src` (ví dụ `backups/structure-before/`). Không để file Java cũ trong `backend/src/main/java`.
4. Chép bản mới của thư mục `scripts`, thư mục `docs`, [database/PROJECT-STRUCTURE.md](ARCHITECTURE.md#source-database-project-structure-md) và [README.md](HISTORY.md#source-readme-md) để đồng bộ tài liệu/công cụ đóng gói.
5. Giữ nguyên `.env`, `backend/data`, các volume `postgres_data`, `backend_data` và tên Compose project hiện tại. Bản này không yêu cầu thay schema hoặc seed lại DB.
6. Trong thư mục dự án hiện tại, chạy:

```powershell
docker compose up -d --build --pull always
```

Các cổng tiếp tục là PostgreSQL **5433**, backend **8080**, frontend **5173**, Adminer **8081**; timezone **Asia/Ho_Chi_Minh**.

Nếu chạy bằng IDE: dùng JDK 21 theo `pom.xml`, chạy `mvn clean test` trong backend để xóa class ở package cũ; frontend chạy `npm run build` hoặc `npm run dev`. Khi IntelliJ chưa nhận đường dẫn mới, reload Maven project.

#### Quy ước khi thêm chức năng

1. Màn dành riêng khách/tài xế → `user`; màn quản trị → `admin`; chỉ đưa vào `shared` khi có mục đích tái sử dụng.
2. Controller chỉ nhận request và gọi service; record request/response đặt trong DTO của đúng nghiệp vụ.
3. Quy tắc trạng thái, tiền, quyền truy cập, khóa và transaction đặt ở service; truy vấn tách thêm đặt trong repository cùng nghiệp vụ.
4. Không đưa API quản trị vào frontend như một cơ chế bảo vệ duy nhất; backend vẫn phải kiểm tra quyền.
5. Test backend đặt dưới `backend/src/test/java/com/airline/<nghiep-vu>`; test frontend hiện có nằm trong `frontend/tests`.

---

<a id="source-docs-backend-code-guide-md"></a>

## docs/BACKEND-CODE-GUIDE.md

### Hướng dẫn đọc các lớp backend

Tài liệu này là mục lục. Comment chi tiết nằm trực tiếp trong từng file Java.

#### Cách đọc luồng

1. `Controller` nhận request, lấy tài khoản từ session và kiểm tra DTO với `@Valid`.
2. `Service` kiểm tra quyền, trạng thái và quy tắc nghiệp vụ; các thao tác nhiều bước dùng `@Transactional`.
3. `Repository` hoặc `JdbcTemplate` đọc/ghi PostgreSQL/H2.
4. `DTO` giới hạn dữ liệu đầu vào; dữ liệu trả về được Spring chuyển thành JSON.
5. `Config` bật bảo mật, lịch nền và dữ liệu demo.

#### Ý nghĩa annotation thường gặp

| Annotation | Mục đích |
| --- | --- |
| `@RestController` | Đăng ký lớp API; giá trị trả về được chuyển thành JSON. |
| `@RequestMapping` | Đặt đường dẫn gốc cho controller. |
| `@Service` | Đăng ký lớp xử lý nghiệp vụ. |
| `@Repository` | Đăng ký lớp truy cập database và chuyển lỗi SQL sang lỗi Spring. |
| `@Transactional` | Gom nhiều thay đổi database thành một đơn vị: cùng commit hoặc cùng rollback. |
| `@Valid` | Kích hoạt validation trên DTO trước khi chạy nghiệp vụ. |
| `@AuthenticationPrincipal` | Lấy người dùng đang đăng nhập từ Spring Security; không nhận userId tùy ý từ client. |
| `@Scheduled` | Chạy một hàm nền theo chu kỳ. |
| `@Value` | Đọc cấu hình từ properties hoặc biến môi trường. |
| `@ConditionalOnProperty` | Chỉ tạo bean khi cấu hình có giá trị phù hợp. |

#### Danh mục lớp

| File | Vai trò |
| --- | --- |
| `AirlineApplication.java` | Điểm khởi động Spring Boot, bật lập lịch nền và nạp toàn bộ bean của hệ thống AEROVA. |
| `config/booking/BookingExpiry.java` | Tác vụ nền của nghiệp vụ booking, định kỳ giải phóng các đơn và ghế đã quá hạn thanh toán. |
| `config/security/SecurityConfig.java` | Cấu hình Spring Security: phân quyền URL, phiên đăng nhập, CSRF, CORS, mật khẩu và xử lý đăng xuất. |
| `config/seed/AnalyticsDemoData.java` | Tạo dữ liệu thống kê mẫu theo ngày để kiểm tra biểu đồ doanh thu và số đơn. |
| `config/seed/CommerceDemoData.java` | Tạo dữ liệu mẫu cho thanh toán, đơn combo, đánh giá và các nghiệp vụ thương mại. |
| `config/seed/DemoData.java` | Điều phối quá trình seed dữ liệu demo và tạo các tài khoản mẫu khi chạy profile demo. |
| `config/seed/V2DemoData.java` | Tạo chuyến bay, sơ đồ ghế và booking mẫu cho luồng đặt vé Flight Booking V2. |
| `controller/account/AccountController.java` | Cung cấp API hồ sơ tài khoản, đổi mật khẩu, danh sách người dùng và thao tác quản trị tài khoản. |
| `controller/ai/AiController.java` | Cung cấp API sở thích, phản hồi gợi ý, đề xuất combo và hội thoại AEROVA AI theo tài khoản. |
| `controller/analytics/AnalyticsController.java` | Cung cấp API thống kê quản trị theo khoảng ngày và số liệu tổng quan. |
| `controller/auth/AuthController.java` | Cung cấp API đăng ký, đăng nhập, đăng xuất, phiên hiện tại, CSRF và khôi phục mật khẩu. |
| `controller/booking/BookingV2Controller.java` | Cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán. |
| `controller/booking/LegacyBookingController.java` | Duy trì API đặt vé phiên bản cũ để tương thích với dữ liệu và giao diện trước đây. |
| `controller/common/ApiErrors.java` | Chuẩn hóa lỗi validation, lỗi nghiệp vụ và lỗi hệ thống thành JSON an toàn cho frontend. |
| `controller/driver/DriverController.java` | Cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón. |
| `controller/driver/DriverInsightsController.java` | Cung cấp API doanh thu, đánh giá và số liệu hoạt động dành cho tài xế. |
| `controller/flight/FlightOpsController.java` | Cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách. |
| `controller/flight/FlightSearchController.java` | Cung cấp API tìm chuyến bay công khai theo điểm đi, điểm đến và ngày bay. |
| `controller/holidays/HolidayController.java` | Cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo. |
| `controller/holidays/HolidayOrderController.java` | Cung cấp API tạo, thanh toán, hủy và quản trị đơn combo Holidays. |
| `controller/notification/NotificationController.java` | Cung cấp API đọc thông báo, đếm chưa đọc và đánh dấu thông báo theo tài khoản. |
| `controller/payment/PaymentController.java` | Cung cấp API thanh toán demo, hoàn tiền và truy vấn giao dịch của booking. |
| `controller/review/ReviewController.java` | Cung cấp API gửi đánh giá chuyến đi và quản trị nội dung đánh giá. |
| `controller/transfer/TransferController.java` | Cung cấp API đặt xe sân bay, sửa/hủy yêu cầu, báo giá theo km và theo dõi chuyến. |
| `dto/account/AccountDtos.java` | Nhóm DTO định nghĩa dữ liệu vào/ra và ràng buộc validation của tài khoản. |
| `dto/ai/AiDtos.java` | Nhóm DTO định nghĩa sở thích, tiêu chí tìm kiếm, hội thoại và phản hồi cá nhân hóa. |
| `dto/auth/AuthDtos.java` | Nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu. |
| `dto/booking/BookingDemoDtos.java` | Nhóm DTO phục vụ thao tác thanh toán và dữ liệu demo của booking. |
| `dto/booking/BookingV2Dtos.java` | Nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến. |
| `dto/booking/LegacyBookingDtos.java` | Nhóm DTO cho API booking cũ, giữ khả năng tương thích với client trước đây. |
| `dto/flight/FlightOpsDtos.java` | Nhóm DTO cho quản trị chuyến bay, đổi lịch, hủy chuyến và xử lý vé bị ảnh hưởng. |
| `dto/holidays/HolidayDtos.java` | Nhóm DTO cấu hình combo Holidays, số khách, phòng, xe đưa đón và lưu kế hoạch. |
| `dto/holidays/HolidayOrderDtos.java` | Nhóm DTO tạo đơn, thanh toán, hủy và cập nhật trạng thái đơn Holidays. |
| `dto/payment/PaymentDtos.java` | Nhóm DTO định nghĩa yêu cầu thanh toán, kết quả giao dịch và hoàn tiền. |
| `dto/review/ReviewDtos.java` | Nhóm DTO định nghĩa nội dung, điểm số và trạng thái duyệt đánh giá. |
| `dto/transfer/TransferDtos.java` | Nhóm DTO cho hồ sơ tài xế, yêu cầu xe, tuyến đón, khoảng cách và trạng thái chuyến. |
| `entity/account/Account.java` | Entity miền tài khoản dùng để biểu diễn thông tin người dùng lấy từ cơ sở dữ liệu. |
| `repository/account/AccountRepository.java` | Truy cập dữ liệu tài khoản bằng JDBC; cô lập câu SQL khỏi lớp nghiệp vụ. |
| `repository/ai/PersonalizationRepository.java` | Truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản. |
| `repository/common/SqlQueryRepository.java` | Thực thi truy vấn dùng chung và chuẩn hóa tên cột SQL thành camelCase cho API. |
| `repository/notification/NotificationRepository.java` | Truy cập dữ liệu thông báo: tạo, lấy danh sách, đếm và đánh dấu đã đọc. |
| `service/account/AccountService.java` | Xử lý nghiệp vụ hồ sơ, đổi mật khẩu, khóa/mở tài khoản và phân quyền người dùng. |
| `service/ai/AiAssistantService.java` | Điều phối hội thoại AI: gửi ngữ cảnh tối thiểu, kiểm tra kết quả, gọi gợi ý và tạo đề xuất ghi nhớ. |
| `service/ai/OpenRouterClient.java` | Client server-to-server gọi OpenRouter bằng JSON Schema, timeout và xử lý lỗi an toàn. |
| `service/ai/PreferenceService.java` | Xử lý lưu/xóa sở thích có kiểm tra phiên bản, phản hồi combo và xác nhận đề xuất AI. |
| `service/ai/RecommendationService.java` | Lọc và xếp hạng combo theo nhu cầu hiện tại, sở thích, ngân sách và phản hồi của người dùng. |
| `service/analytics/AnalyticsService.java` | Tổng hợp doanh thu, hoàn tiền, người dùng, đơn hàng, điểm đến và đánh giá theo khoảng ngày. |
| `service/auth/AuthRateLimiter.java` | Giới hạn số lần đăng nhập/khôi phục mật khẩu để giảm dò mật khẩu và lạm dụng API. |
| `service/auth/AuthService.java` | Xử lý đăng ký, đăng nhập, phiên, xác thực mật khẩu và trạng thái tài khoản. |
| `service/auth/ResetPasswordService.java` | Tạo token đặt lại mật khẩu, gửi email và đổi mật khẩu khi token còn hiệu lực. |
| `service/booking/BookingV2Service.java` | Xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn. |
| `service/booking/FlightTicketService.java` | Phát hành mã vé điện tử duy nhất cho từng hành khách và từng chặng bay. |
| `service/booking/LegacyBookingService.java` | Xử lý nghiệp vụ booking cũ và chuyển dữ liệu phù hợp cho API tương thích. |
| `service/common/CommerceSupport.java` | Cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi. |
| `service/driver/DriverInsightsService.java` | Tính doanh thu, số chuyến và điểm đánh giá cho dashboard tài xế. |
| `service/flight/FlightOpsService.java` | Xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán. |
| `service/flight/FlightSearchService.java` | Tìm chuyến bay theo hành trình/ngày và trả về giá cùng số ghế còn trống. |
| `service/flight/SeatInventory.java` | Quản lý sơ đồ ghế, trạng thái giữ/đã bán và kiểm tra ghế theo hạng vé. |
| `service/holidays/HolidayOrderService.java` | Xử lý tạo đơn combo, snapshot giá, thanh toán, hết hạn, hủy và hoàn tiền. |
| `service/holidays/HolidayService.java` | Quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ. |
| `service/notification/NotificationService.java` | Đóng gói nghiệp vụ tạo và đọc thông báo theo đúng tài khoản nhận. |
| `service/payment/PaymentService.java` | Xử lý thanh toán booking, chống thanh toán lặp, đối soát số tiền và hoàn tiền. |
| `service/review/ReviewService.java` | Kiểm tra điều kiện đánh giá, lưu điểm/nội dung và hỗ trợ admin duyệt đánh giá. |
| `service/security/DocumentCrypto.java` | Mã hóa và giải mã giấy tờ nhạy cảm của tài xế bằng khóa lưu riêng ngoài database. |
| `service/transfer/FlightTransferSupport.java` | Liên kết vé máy bay với yêu cầu xe, suy ra sân bay, chiều đón và thời gian phù hợp. |
| `service/transfer/TransferRoutes.java` | Danh mục tuyến/khu vực sân bay và công thức tính khoảng cách, loại xe, giá theo km. |
| `service/transfer/TransferService.java` | Xử lý đăng ký tài xế theo vùng, báo giá, đặt xe, ghép tài xế và vòng đời chuyến đưa đón. |

---

<a id="source-docs-source-files-md"></a>

## docs/SOURCE-FILES.md

### Danh mục source sau khi chia cấu trúc

#### Frontend

Gốc: `frontend/src`

| Thư mục | File |
|---|---|
| `admin/components` | `TransferAdminUI.jsx` |
| `admin/features/account` | `UsersAdmin.jsx` |
| `admin/features/analytics` | `AnalyticsDashboard.jsx`, `Overview.jsx` |
| `admin/features/driver` | `DriversAdmin.jsx` |
| `admin/features/flights` | `FlightOperations.jsx` |
| `admin/features/holidays` | `HolidaysAdmin.jsx` |
| `admin/features/payment` | `PaymentsAdmin.jsx` |
| `admin/features/review` | `ReviewsAdmin.jsx` |
| `admin/features/transfers` | `TransfersAdmin.jsx` |
| `admin/hooks` | `useAdminData.jsx` |
| `admin/pages` | `AdminPage.jsx` |
| `app` | `App.jsx` |
| `.` | `main.jsx` |
| `shared/auth` | `RouteGuards.jsx` |
| `shared/components` | `AccountMenu.jsx`, `Icon.jsx` |
| `shared/components/commerce` | `CommerceUI.jsx` |
| `shared/context` | `AuthContext.jsx` |
| `shared/data` | `commerce.js`, `holidayFilters.js`, `holidays.js`, `transfers.js` |
| `shared/features/booking` | `BookingDetail.jsx`, `BookingHistory.jsx`, `BookingList.jsx`, `bookingHelpers.jsx` |
| `shared/features/driver` | `DriverDashboardContent.jsx` |
| `shared/features/flights` | `FlightImpacts.jsx`, `flightHelpers.jsx` |
| `shared/features/holidays` | `HolidayOrders.jsx`, `OrderSummary.jsx` |
| `shared/features/notification` | `DailyNotifications.jsx` |
| `shared/features/payment` | `PaymentBox.jsx` |
| `shared/features/transfers` | `TransferFeedback.jsx`, `TransferFare.jsx` |
| `shared/hooks` | `useCatalog.js`, `useCommerce.js` |
| `shared/layouts` | `AuthLayout.jsx`, `PortalLayout.jsx` |
| `shared/services` | `auth.js`, `weather.js` |
| `shared/styles` | `booking-v2.css`, `commerce.css`, `flight-operations.css`, `portal.css`, `styles.css` |
| `user/components/flights` | `FlightExperience.jsx` |
| `user/components/home` | `AirplaneScene.jsx`, `DestinationWindow.jsx`, `LocalWeather.jsx` |
| `user/hooks` | `useLocalWeather.js` |
| `user/pages/account` | `MemberPage.jsx` |
| `user/pages/auth` | `AuthPage.jsx` |
| `user/pages/driver` | `DriverDashboard.jsx` |
| `user/pages/flights` | `BookingDetailPage.jsx`, `FlightBookingPage.jsx`, `LegacyFlightsPage.jsx`, `TicketCheckPage.jsx` |
| `user/pages/holidays` | `HolidayCheckout.jsx`, `HolidaysPage.jsx` |
| `user/pages/home` | `HomePage.jsx` |
| `user/pages/transfers` | `TransferPage.jsx` |
| `user/styles` | `auth.css`, `destination-window.css`, `flight-experience.css`, `holidays.css`, `home.css`, `weather.css` |

#### Backend

Gốc: `backend/src/main/java/com/airline`

| Thư mục | File |
|---|---|
| `.` | `AirlineApplication.java` |
| `config/booking` | `BookingExpiry.java` |
| `config/security` | `SecurityConfig.java` |
| `config/seed` | `CommerceDemoData.java`, `DemoData.java`, `V2DemoData.java` |
| `controller/account` | `AccountController.java` |
| `controller/analytics` | `AnalyticsController.java` |
| `controller/auth` | `AuthController.java` |
| `controller/booking` | `BookingV2Controller.java`, `LegacyBookingController.java` |
| `controller/common` | `ApiErrors.java` |
| `controller/driver` | `DriverController.java`, `DriverInsightsController.java` |
| `controller/flight` | `FlightOpsController.java`, `FlightSearchController.java` |
| `controller/holidays` | `HolidayController.java`, `HolidayOrderController.java` |
| `controller/notification` | `NotificationController.java` |
| `controller/payment` | `PaymentController.java` |
| `controller/review` | `ReviewController.java` |
| `controller/transfer` | `TransferController.java` |
| `dto/account` | `AccountDtos.java` |
| `dto/auth` | `AuthDtos.java` |
| `dto/booking` | `BookingDemoDtos.java`, `BookingV2Dtos.java`, `LegacyBookingDtos.java` |
| `dto/flight` | `FlightOpsDtos.java` |
| `dto/holidays` | `HolidayDtos.java`, `HolidayOrderDtos.java` |
| `dto/payment` | `PaymentDtos.java` |
| `dto/review` | `ReviewDtos.java` |
| `dto/transfer` | `TransferDtos.java` |
| `entity/account` | `Account.java` |
| `repository/account` | `AccountRepository.java` |
| `repository/common` | `SqlQueryRepository.java` |
| `repository/notification` | `NotificationRepository.java` |
| `service/account` | `AccountService.java` |
| `service/analytics` | `AnalyticsService.java` |
| `service/auth` | `AuthRateLimiter.java`, `AuthService.java`, `ResetPasswordService.java` |
| `service/booking` | `BookingV2Service.java`, `FlightTicketService.java`, `LegacyBookingService.java` |
| `service/common` | `CommerceSupport.java` |
| `service/driver` | `DriverInsightsService.java` |
| `service/flight` | `FlightOpsService.java`, `FlightSearchService.java`, `SeatInventory.java` |
| `service/holidays` | `HolidayOrderService.java`, `HolidayService.java` |
| `service/notification` | `NotificationService.java` |
| `service/payment` | `PaymentService.java` |
| `service/review` | `ReviewService.java` |
| `service/security` | `DocumentCrypto.java` |
| `service/transfer` | `TransferService.java`, `TransferRoutes.java` |

#### Backend tests

Gốc: `backend/src/test/java/com/airline`

| Thư mục | File |
|---|---|
| `account` | `RoleFlowTest.java` |
| `auth` | `AuthFlowTest.java` |
| `booking` | `BookingV2FlowTest.java` |
| `flight` | `FlightOpsFlowTest.java` |
| `holidays` | `HolidayPaymentTest.java` |
| `payment` | `CommerceFlowTest.java` |
| `transfer` | `TransferFlowTest.java` |


Bổ sung kiểm thử frontend: `frontend/tests/driver-jobs.test.mjs` (bộ lọc trạng thái, thứ tự lịch sử và không thay đổi dữ liệu gốc).

---

<a id="source-database-project-structure-md"></a>

## database/PROJECT-STRUCTURE.md

### Cấu trúc dự án

Source đã được chia lại theo vai trò và nghiệp vụ. Xem [hướng dẫn cấu trúc hiện tại](ARCHITECTURE.md#source-docs-project-structure-md) và [danh mục file](ARCHITECTURE.md#source-docs-source-files-md).

SQL PostgreSQL vẫn ở `backend/src/main/resources`; schema, dữ liệu và tên bảng không thay đổi trong lần chia cấu trúc này.

---

<a id="source-backend-readme-md"></a>

## backend/README.md

### PostgreSQL Docker

Xem [../DOCKER-SETUP.md](SETUP.md#source-docker-setup-md) để chạy DB, seed và backend bằng Docker. Cấu hình mới dùng PostgreSQL 16 và giữ khóa mã hóa trong volume `backend_data`. Tài liệu H2 bên dưới vẫn áp dụng cho chế độ local cũ.

### AEROVA account API

Chạy với JDK 21 và Maven: `mvn spring-boot:run -Dspring-boot.run.profiles=dev`.
Hướng dẫn đầy đủ trong [../README.md](HISTORY.md#source-readme-md).

| Phương thức | Endpoint                    | Nội dung                             |
| ----------- | --------------------------- | ------------------------------------ |
| GET         | `/api/auth/csrf`            | Lấy token + headerName cho POST      |
| POST        | `/api/auth/register`        | `{name,email,password}`              |
| POST        | `/api/auth/login`           | `{email,password}`; tạo phiên cookie |
| GET         | `/api/auth/me`              | Thông tin người dùng đang đăng nhập  |
| POST        | `/api/auth/logout`          | Kết thúc phiên                       |
| POST        | `/api/auth/forgot-password` | `{email}`                            |
| POST        | `/api/auth/reset-password`  | `{token,password}`                   |

Mọi POST phải có CSRF header. Vite proxy `/api` nên không cần mở CORS. SMTP mặc định tắt; profile dev chỉ in liên kết vào console. Chạy `mvn test` để kiểm tra API.

#### API quản trị và tài khoản

| Phương thức | Endpoint | Quyền / nội dung |
|---|---|---|
| GET | `/api/holidays` | Công khai, chỉ combo đang hiển thị |
| GET | `/api/holidays/{id}` | Công khai, combo ẩn trả 404 |
| GET | `/api/admin/summary` | ADMIN, số liệu DB |
| GET | `/api/admin/users` | ADMIN, không trả password hash |
| PUT | `/api/admin/users/{id}/access` | ADMIN, `{role, enabled}` |
| GET | `/api/admin/holidays` | ADMIN, gồm bản nháp |
| POST | `/api/admin/holidays` | ADMIN, tạo combo |
| PUT | `/api/admin/holidays/{id}` | ADMIN, sửa và kiểm tra `version` |
| PUT | `/api/account/profile` | Phiên hiện tại, `{name, phone}` |
| POST | `/api/account/password` | `{currentPassword, password}`, kết thúc mọi phiên cũ |
| GET | `/api/account/plans` | Chỉ kế hoạch của phiên hiện tại |
| POST | `/api/account/plans` | `{packageId, config}`, tính giá tại backend |
| DELETE | `/api/account/plans/{id}` | Chỉ chủ sở hữu; người khác trả 404 |

POST/PUT/DELETE đều cần CSRF token. Dùng profile `demo` để tạo tài khoản mẫu, DB riêng và kế hoạch tham khảo; xem [../docs/DEMO-ROLES.md](DEMO.md#source-docs-demo-roles-md). Bảng mới được tạo và cột role/enabled/phone được thêm bằng schema.sql; các tài khoản cũ giữ dữ liệu và mặc định USER. Không chạy tài khoản mật khẩu demo trên hệ thống công khai.


#### API tài xế và đưa đón

Mọi endpoint dưới đây cần phiên; POST/PUT cần CSRF. Chức năng tài xế xét hồ sơ APPROVED, trạng thái tài khoản, hạn bằng lái và tính phù hợp của xe tại server.

| Phương thức | Endpoint | Nội dung |
|---|---|---|
| GET / POST | `/api/driver/profile` | Hồ sơ riêng / gửi đơn, có version và 6 ảnh PNG/JPEG dạng data URI |
| PUT | `/api/driver/ready` | `{ready}`; chỉ tài xế đủ điều kiện |
| GET | `/api/driver/available` | Đơn phù hợp, chưa có liên hệ hoặc địa chỉ cụ thể |
| GET | `/api/driver/jobs` | Đơn đã giao cho chính tài xế |
| POST | `/api/driver/jobs/{id}/accept` | Gán tài xế nguyên tử, kiểm tra lịch bận |
| PUT | `/api/driver/jobs/{id}/status` | `{status,pickupCode,reason}`, đúng trình tự trạng thái |
| GET / POST | `/api/transfers` | Danh sách riêng / tạo đơn, gồm rateVersion |
| GET | `/api/transfers/{id}` | Chi tiết thuộc chủ đơn; mã đón chỉ có cho khách |
| PUT | `/api/transfers/{id}?version=N` | Sửa yêu cầu đang tìm tài xế, tính lại giá |
| PUT | `/api/transfers/{id}/cancel` | Chủ đơn hủy với lý do |
| GET | `/api/transfers/rates` | Bảng giá và phiên bản |
| GET | `/api/notifications`, `/api/notifications/unread` | Thông báo riêng / số chưa đọc |
| PUT | `/api/notifications/{id}/read` | Đánh dấu đã đọc của chính người nhận |
| GET | `/api/admin/drivers` | ADMIN; gồm dữ liệu giấy tờ để đối chiếu |
| PUT | `/api/admin/drivers/{id}/review` | ADMIN; `{status,reason,version,phoneConfirmed}` |
| GET | `/api/admin/transfers` | ADMIN; các chuyến, cờ needsAttention |
| PUT | `/api/admin/transfers/{id}/resolve` | ADMIN; `{action:REOPEN/CANCEL,reason,version}` |
| PUT | `/api/admin/transfers/rates` | ADMIN; cập nhật bảng giá có version |

Hồ sơ dùng AES-GCM; khóa sinh ngẫu nhiên tại `data/document.key` hoặc `DOCUMENT_SECRET` tối thiểu 32 ký tự. Sao lưu DB cùng khóa; cấu hình `DOCUMENT_KEY_FILE` nếu cần. Không dùng khóa mặc định chung. Public driver DTO là allowlist, không chứa ảnh giấy tờ, địa chỉ, số bằng lái hay CCCD nguyên vẹn. Chuyến lưu snapshot thông tin xe đã nhận để hồ sơ thay đổi sau này không làm đổi lịch sử.

Các thao tác ghi đưa đón dùng khóa hàng `transport_mutex` trong transaction H2 để tránh nhận trùng đơn/lịch, kể cả khi khóa tài khoản. Đây là cách tuần tự hóa dành cho bản chạy cục bộ; nếu mở rộng tải lớn cần chuyển sang khóa theo tài xế/chuyến và DB phù hợp. Mã 4 số mã hóa, giới hạn 5 lần nhập sai/15 phút theo đơn. Kiểm thử tích hợp bằng `mvn test`; dữ liệu riêng trong H2 in-memory.
