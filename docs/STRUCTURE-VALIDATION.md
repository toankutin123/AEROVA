> Báo cáo bên dưới là lần chia cấu trúc trước. Kết quả cập nhật đưa đón hiện tại: [TRANSFER-REGIONS-KM.md](TRANSFER-REGIONS-KM.md) — 62 test backend và 16 test frontend đạt.

# Kết quả kiểm tra sau khi chia cấu trúc

## Backend

Chạy `mvn clean test`: **57/57 đạt**, không lỗi và không bỏ qua test. Môi trường kiểm tra dùng Java 17 với `-Djava.version=17` và database H2 của bộ test; `pom.xml` và Dockerfile vẫn giữ Java 21 của dự án. Chưa chạy Docker/PostgreSQL thực tế trong lần kiểm tra này.

| Nhóm test | Số test | Failures | Errors |
|---|---:|---:|---:|
| com.airline.account.RoleFlowTest | 8 | 0 | 0 |
| com.airline.auth.AuthFlowTest | 5 | 0 | 0 |
| com.airline.booking.BookingV2FlowTest | 11 | 0 | 0 |
| com.airline.flight.FlightOpsFlowTest | 11 | 0 | 0 |
| com.airline.holidays.HolidayPaymentTest | 5 | 0 | 0 |
| com.airline.payment.CommerceFlowTest | 8 | 0 | 0 |
| com.airline.transfer.TransferFlowTest | 9 | 0 | 0 |

Đối chiếu mapping controller trước/sau: giữ nguyên **78 endpoint**, không thiếu hoặc thêm route ngoài yêu cầu. Toàn bộ package Java khớp vị trí thư mục. SQL schema, seed payload và cấu hình kết nối database không đổi.

## Frontend

- `npm run build`: thành công. Vite còn cảnh báo bundle lớn như trước; đây không phải lỗi build.
- `node --test tests/*.test.mjs`: **16/16 đạt** (combo, bộ lọc, giá, thời tiết và múi giờ).
- Import của test và script đóng gói đã cập nhật theo đường dẫn mới.

## Kiểm tra trình duyệt với backend demo H2

- Luồng đặt vé khứ hồi, 2 hành khách, đổi hạng vé, chọn ghế, quay lại bước trước và đối chiếu tổng tiền: đạt.
- Thanh toán thất bại rồi thử lại thành công; phát hành 4 mã vé AVT: đạt.
- Màn đặt vé ở các kích thước 320, 390, 768 và 1440 px; đổi điểm đến, trạng thái rỗng và chế độ giảm chuyển động: đạt.
- Các trang tài khoản, kế hoạch đã lưu, thông báo, đơn holiday, đặt xe và đăng ký tài xế: mở thành công.
- Các màn admin: tổng quan, chuyến bay, tạo chuyến, vé ảnh hưởng, tài khoản, combo, tạo combo, đơn holiday, đặt vé, thanh toán, đánh giá, tài xế và đưa đón: mở thành công.
- Admin tạo vé demo ngẫu nhiên đã thanh toán: đạt. Không ghi nhận lỗi JavaScript chưa được xử lý.

Công cụ tạo SQL đã cập nhật đường dẫn mới; danh mục sân bay được lưu riêng tại `backend/src/main/resources/demo/airports.json` để không phụ thuộc widget trang chủ. Không ghi đè file SQL hiện tại khi kiểm tra.
