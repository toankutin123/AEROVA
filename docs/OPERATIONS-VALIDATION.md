# Kiểm tra bản Flight Operations — 22/09/2026

| Nhóm | Kết quả |
|---|---|
| Backend | 45 test đạt, 0 lỗi, 0 bỏ qua |
| FlightOpsFlowTest mới | 11 test đạt |
| Frontend logic | 9 test đạt |
| Build frontend | Thành công; còn cảnh báo bundle trên 500 KB |
| Thử giao diện Chromium | Các luồng dưới đây đạt; không có page error |

Backend chạy Maven 3.9.9, Java 17 với `-Djava.version=17`; dự án mặc định dùng Java 21. Frontend chạy Node 24 và Vite.

Đã thử trực tiếp tạo chuyến bằng form admin; tạo vé đã trả tiền; admin đổi giờ và xem trước hai đơn bị ảnh hưởng; khách chấp nhận để mở lại QR; đổi lịch lần nữa; khách gửi yêu cầu đổi chuyến; admin cấp chuyến thay thế cùng tuyến với giá niêm yết cao hơn nhưng giá đã mua giữ nguyên; khách khác yêu cầu hoàn tiền; admin hủy chuyến thay thế để kiểm tra tự hoàn đủ tiền. Tất cả dùng dữ liệu và thanh toán mô phỏng.

Giao diện kiểm tra ở 1440 px và 390 px, không có tràn ngang toàn trang. Sơ đồ ghế và bảng so sánh lịch cũ/mới được kiểm tra bằng ảnh. Chưa kiểm thử tải, email/SMS hoặc tích hợp hãng bay/cổng thanh toán thật.

Ảnh: `ops-admin-flights.png`, `ops-change-preview.png`, `ops-customer-change.png`, `ops-admin-rebooking.png`, `ops-customer-mobile.png`, `ops-admin-mobile.png`.
