# Kết quả kiểm tra Flight Booking V2

Kiểm tra ngày 21/09/2026 trên bản mã nguồn đi kèm.

| Nhóm | Kết quả |
|---|---|
| Backend Spring Boot / H2 | 34 test đạt, 0 lỗi, 0 bỏ qua |
| Trong đó BookingV2FlowTest | 8 test đạt |
| Frontend logic hiện có | 9 test đạt |
| Vite production build | Thành công |
| Trình duyệt Chromium | Không có page error trong các luồng bên dưới |

Môi trường kiểm tra backend: Java 17 với `-Djava.version=17`, Maven 3.9.9. Cấu hình dự án mặc định là Java 21. Frontend: Node 24. Bản build còn cảnh báo bundle lớn hơn 500 KB; chưa tối ưu tách bundle trong phạm vi V2.

## Luồng đã thử trực tiếp trên trình duyệt

- Khách chọn chuyến khứ hồi → thông tin hành khách → Economy chặng đi/Business chặng về → ghế → giữ chỗ 15 phút.
- Thử thanh toán thất bại → thanh toán thành công → vé QR → in PDF → mở đặt xe với tham số từ vé.
- Xác minh QR khi vé còn hiệu lực → hủy và hoàn tiền demo → QR không còn hiệu lực.
- Tài xế mở báo cáo tháng → đổi sang tháng trước → xuất CSV → lọc nhật ký hoàn thành → lọc đánh giá 5 sao.
- Admin xem năm thẻ tài xế có thống kê và mở báo cáo tài xế.
- Giao diện 1440 px và 390 px: không tràn ngang toàn trang; bảng/tab có cuộn ngang trong vùng riêng.
- PDF cho vé khứ hồi một hành khách: 1 trang, không có trang trắng thừa.

## Ảnh kiểm tra

- `v2-admin-drivers.png`: số cuốc, đánh giá trên thẻ tài xế.
- `v2-driver-dashboard.png`: doanh thu và biểu đồ.
- `v2-driver-reviews.png`, `v2-driver-mobile.png`: đánh giá khách hàng và giao diện điện thoại.
- `v2-seat-selection.png`: chọn ghế hai chặng.
- `v2-ticket.png`: vé QR và lịch sử đơn.
- `v2-flight-mobile.png`: chọn chuyến trên điện thoại.

Ảnh và số liệu là dữ liệu mô phỏng; PNR/mã giao dịch trong ảnh sinh riêng cho lần kiểm tra. Không chứng nhận tích hợp hãng bay/cổng thanh toán thật hoặc khả năng chịu tải production.
