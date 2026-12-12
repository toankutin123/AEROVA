# Hướng dẫn đọc các lớp backend

Tài liệu này là mục lục. Comment chi tiết nằm trực tiếp trong từng file Java.

## Cách đọc luồng

1. `Controller` nhận request, lấy tài khoản từ session và kiểm tra DTO với `@Valid`.
2. `Service` kiểm tra quyền, trạng thái và quy tắc nghiệp vụ; các thao tác nhiều bước dùng `@Transactional`.
3. `Repository` hoặc `JdbcTemplate` đọc/ghi PostgreSQL/H2.
4. `DTO` giới hạn dữ liệu đầu vào; dữ liệu trả về được Spring chuyển thành JSON.
5. `Config` bật bảo mật, lịch nền và dữ liệu demo.

## Ý nghĩa annotation thường gặp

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

## Danh mục lớp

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
