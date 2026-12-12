# Admin — Thống kê từ cơ sở dữ liệu

## Chạy bản cập nhật

1. Giải nén, dùng mã nguồn mới trong thư mục `airline-project` và giữ nguyên file `.env` của bạn.
2. Mở Docker Desktop. Trong thư mục có `docker-compose.yml`, chạy:

   ```powershell
   docker compose up -d --build
   docker compose ps -a
   ```

3. Đợi `db-seed` kết thúc với mã 0, `backend` healthy; mở http://localhost:5173/admin.
4. Tài khoản demo: `admin@aerova.demo` / `AdminDemo123!`.

Nếu backend port 8080 đang bị ứng dụng khác sử dụng, đặt `BACKEND_PORT=8000` trong `.env` trước khi chạy. PostgreSQL mặc định dùng cổng máy chủ 5433. Frontend gọi API thông qua proxy nên không cần sửa URL frontend.

**DB đang có dữ liệu:** giữ cùng tên project Compose/thư mục hoặc dùng `docker compose -p <tên-project-cũ> up -d --build` để tiếp tục dùng volume cũ. Không chạy `docker compose down -v` khi muốn giữ DB. Schema được bổ sung index khi backend khởi động; không xóa hay thay thế các giao dịch đã có.

Nếu cần chạy lại riêng bước seed trên volume hiện tại:

```powershell
docker compose stop backend
docker compose run --rm db-seed
docker compose up -d backend frontend
```

## Luồng nghiệp vụ đã rà soát

- Khách tạo đơn → ghi đơn vào DB → số đơn mới tăng, doanh thu chưa tăng.
- Thanh toán thành công → ghi sổ thu → doanh thu tăng. Thanh toán thất bại/hủy thao tác không được cộng.
- Hủy đơn có hoàn tiền → giữ nguyên khoản thu gốc → ghi khoản hoàn vào ngày hoàn tiền. Doanh thu ròng của ngày chỉ có hoàn tiền có thể âm.
- Booking V2 một chiều/khứ hồi được đếm theo `booking_orders`; các `flight_bookings` thuộc V2 là chặng, không đếm thêm thành đơn. Vé cũ không có `order_id` vẫn được thống kê.
- Tài xế hoàn thành chuyến → số chuyến hoàn thành tăng. Chỉ khi khách thanh toán thành công mới tăng doanh thu xe. Dashboard có liên kết tới danh sách xe chưa thu tiền.
- Khách đánh giá sau chuyến đi → tính số lượt đánh giá và điểm trung bình từ `trip_reviews`. Liên kết từ dashboard giữ nguyên khoảng ngày sang trang đánh giá.
- Admin duyệt tài xế/điều phối xe/xử lý ảnh hưởng chuyến bay → các số chờ xử lý đọc từ DB hiện tại, không giới hạn bởi kỳ thống kê.
- Các API `/api/admin/**` tiếp tục chỉ dành cho ADMIN. Không đổi cơ chế đăng nhập/phân quyền.

## Ý nghĩa chỉ số

| Chỉ số | Nguồn và quy tắc |
|---|---|
| Thu thành công | `payments.status='SUCCEEDED'` + `holiday_payments.status='SUCCEEDED'`, theo `paid_at` |
| Tiền hoàn | `payment_refunds` nối về thanh toán thành công + `holiday_payments.refunded_at`, theo ngày hoàn |
| Doanh thu ròng | Thu thành công − tiền hoàn; chia vé bay/xe/combo theo giao dịch gốc |
| Lũy kế | Cùng quy tắc thu − hoàn trên toàn DB |
| Đơn phát sinh | V2 cha + vé cũ + xe + combo, theo `created_at`, bao gồm các trạng thái |
| Trạng thái đơn | Trạng thái **hiện tại** của những đơn được tạo trong kỳ, không phải lịch sử trạng thái tại cuối kỳ |
| Người dùng | Tài khoản hiện có vai trò USER; tài khoản mới lọc thêm `created_at` |
| Tuyến bay được lựa chọn | Gộp theo **điểm đi → điểm đến** của chặng CONFIRMED có thanh toán thành công trong kỳ; không cộng vé đã hủy/hoàn |
| Xu hướng tuyến bay | Tối đa năm tuyến nhiều khách nhất theo ngày khởi hành, tách riêng các điểm đi dù cùng điểm đến |
| Chuyến hoàn thành | Xe COMPLETED, lọc theo `updated_at` đang được nghiệp vụ ghi nhận lúc hoàn thành |
| Tăng trưởng ngày | So với doanh thu ròng ngày trước; hiển thị “—” nếu ngày trước ≤ 0 |

Mọi ngày được quy về `Asia/Ho_Chi_Minh`. Ngày đầu bao gồm 00:00; ngày cuối kết thúc trước 00:00 ngày kế tiếp. Bộ lọc hỗ trợ một ngày, một tháng, 7 ngày và khoảng tùy chọn tối đa 366 ngày. Ngày không có dữ liệu trả 0; không có đánh giá hiển thị “—”. Không có dữ liệu giả dự phòng khi API lỗi.

API tổng hợp theo nhóm ngày tại DB, số truy vấn không tăng theo số ngày chọn. Một yêu cầu dùng transaction chỉ đọc `REPEATABLE_READ` để các bảng tổng/biểu đồ cùng một snapshot dữ liệu. Giao diện tự tải lại mỗi 10 giây, khi quay lại cửa sổ hoặc bấm Làm mới. Nếu lần tự tải lại lỗi, thông báo lỗi và thời điểm lần tải thành công vẫn hiển thị.

## Dữ liệu có sẵn

Giữ seed vé bay, khách hàng, xe và đánh giá đã có. Thêm `AnalyticsDemoData` tạo 12 đơn combo qua dịch vụ nghiệp vụ, phân bố trong 78 ngày gần thời điểm chạy seed lần đầu:

- 6 đơn đã thanh toán, chưa hoàn.
- 3 đơn đã thanh toán và hoàn tiền vào ngày tiếp theo.
- 3 đơn hủy trước thanh toán.
- Tổng 9 bản ghi thanh toán combo, kèm snapshot giá và sự kiện đơn.

Chỉ chạy trong profile `demo` khi thanh toán demo bật. Docker hiện có dịch vụ `db-seed` dùng `docker,demo`. Marker `analytics-db-seeded-v1` trong `app_settings` và transaction/khóa seed chung giúp không chèn lặp khi restart. Nếu combo mẫu `danang` đã bị ẩn/xóa, bỏ qua seed bổ sung để tôn trọng thay đổi của Admin. Giá mẫu lấy từ catalog DB tại lúc tạo đơn; không hardcode số tổng doanh thu.

Các ngày lịch sử được lưu cố định trong DB sau seed; không tự dời chúng mỗi lần mở dashboard. Nếu mở dự án sau nhiều tháng, chọn kỳ chứa ngày seed để xem lịch sử. Thanh toán hiện tại của ứng dụng vẫn là mô phỏng; bản này không tích hợp cổng thu tiền thật.

## Các tệp chính thay đổi

- Backend: `AnalyticsService.java`, `AnalyticsDemoData.java`, `DemoData.java`, `PaymentService.java`.
- DB: index bổ sung ở cả `schema.sql` và `schema-postgres.sql`.
- Frontend: `AnalyticsDashboard.jsx`, `Overview.jsx`, `PaymentsAdmin.jsx`, `ReviewsAdmin.jsx`.
- Kiểm thử: thêm `AnalyticsServiceTest`; cập nhật các phép đối soát cũ để tính cả sổ combo và kiểm tra đúng đơn đang thử.
- `database/seed-counts.json` / `database/VALIDATION.md` là báo cáo lịch sử của bản trước, không phải số liệu dashboard hoặc cam kết số dòng của bản mới.

## Kiểm tra trên môi trường thực hiện

- **71/71 kiểm thử backend đạt**, 0 lỗi. Chi tiết tại `docs/ADMIN-TEST-RESULTS.md`.
- Build frontend Vite thành công.
- Đã kiểm tra giao diện với Chromium: desktop/mobile, lọc tháng, chuyển sang đánh giá theo kỳ, ngày không có dữ liệu và đối soát với API thật đều đạt.
- Backend biên dịch và kiểm thử với Java 17/H2 trong môi trường kiểm tra; `pom.xml` và Dockerfile vẫn giữ Java 21 như dự án gốc.
- Bao phủ: DB thay đổi thì báo cáo đổi; khứ hồi một đơn; vé cũ; thu thất bại không tính; hoàn khác ngày; phân loại hoàn xe/vé/combo; mốc 0 giờ Việt Nam; khoảng trống; ngày nhuận; giới hạn 366 ngày; seed không trùng; phân quyền ADMIN; thanh toán/hoàn tiền lặp không nhân đôi.
- Môi trường này không có Docker/PostgreSQL server, nên chưa chạy trực tiếp stack PostgreSQL Docker. Câu SQL và schema PostgreSQL đã được rà soát; nên chạy lệnh Docker phía trên để xác nhận trên máy bạn.
