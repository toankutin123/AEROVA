# Hoàn thiện nghiệp vụ vé và mã vé

## Sử dụng

1. Khởi động backend/frontend theo cách đang dùng. Cấu hình PostgreSQL, Docker và script start-postgres.bat được giữ nguyên.
2. Admin → Vé máy bay → **Tạo 1 vé demo ngẫu nhiên**. Hệ thống chọn một chuyến đang mở bán, còn ghế và khởi hành sau hơn 2 giờ; tạo 1 hành khách giả, giữ ghế và thanh toán mô phỏng qua luồng nghiệp vụ hiện có.
3. Nếu không có chuyến phù hợp, vào **Quản lý chuyến bay → Tạo chuyến**, nhập lịch tương lai và giá, rồi thử lại. Nút demo không tự tạo chuyến hoặc chỉnh lịch đang có.
4. Mở chi tiết: **PNR** là mã đặt chỗ toàn hành trình; **Mã vé AVT-…** là mã vé điện tử riêng cho từng hành khách và từng chặng.
5. Dùng ô tìm PNR/mã vé/tên ở danh sách để tìm lại đơn. Tại `/ticket-check`, nhập mã AVT để kiểm tra; QR hiện có kiểm tra cả hành trình.
6. **In vé / Lưu PDF** bao gồm các mã vé. Chỉ đơn xác nhận và không chờ xử lý thay đổi lịch mới có nút in/QR.

## Quy tắc nghiệp vụ

- Tạo đơn → giữ ghế 15 phút → thanh toán thành công → phát hành mã vé. Đơn chờ thanh toán, giao dịch thất bại hoặc bị hủy thao tác không phát hành mã vé.
- Mỗi cặp chặng/hành khách chỉ có một mã, ràng buộc UNIQUE tại DB. Thanh toán lại hoặc tải lại không phát hành thêm hoặc thu tiền lần hai.
- Vé xác nhận cũ chưa có mã được bổ sung khi mở chi tiết/danh sách; không tạo thêm giao dịch thanh toán.
- Đổi chuyến cùng nghiệp vụ Flight Operations: giữ mã vé, cập nhật chuyến/ghế hiện tại. Vé đang chờ khách phản hồi đổi lịch tạm thời không hợp lệ khi tra cứu.
- Hủy/hoàn tiền giữ mã để đối soát nhưng tra cứu trả về không còn hiệu lực. Chủ vé và admin mới được xem/tra cứu, tài khoản khác nhận 404.
- Nút demo chỉ cho admin và yêu cầu `app.demo-payments=true` (profile Docker hiện đã lấy từ DEMO_PAYMENTS). Giao dịch và vé tạo ra thuộc tài khoản admin bấm nút, có đánh dấu demo trong lịch sử và được tính vào doanh thu demo.
- Giá, ghế và trạng thái đều xác nhận tại backend trong transaction; không nhận mã vé hoặc giá thanh toán do client tự đặt.

## Database

- Thêm `flight_tickets` vào cả `schema.sql` (H2) và `schema-postgres.sql` (PostgreSQL).
- Thêm `holiday_orders`, `holiday_payments`, `holiday_order_events` cho phần thanh toán combo.
- Script khởi tạo dùng CREATE TABLE IF NOT EXISTS, có thể khởi động lại mà không tạo trùng bảng/mã vé. Không chạy reset database hoặc xóa Docker volume.
- Giữ file `.env`, mật khẩu và database/volume đang dùng khi cập nhật source. Không đóng gói database runtime hoặc mật khẩu môi trường.

## API mới

- `POST /api/admin/v2/bookings/demo` với `{"requestKey":"UUID-do-client-tao"}`: tạo một vé demo. Gửi lại cùng key của cùng admin trả lại đơn cũ.
- `GET /api/v2/tickets/lookup?number=AVT-...`: kiểm tra mã vé theo quyền chủ vé/admin.
- API chi tiết đơn có `legs[].tickets[]` (ticketNumber, passengerIndex, issuedAt); danh sách có ticketNumbers.

## Kiểm tra

Kiểm tra trình duyệt với Spring Boot + H2: tạo demo, mã giữ nguyên sau reload, tra cứu admin, chặn tài khoản khác, tìm theo mã và bố cục mobile/in. Các bài kiểm thử API bao gồm mã vé trước/sau thanh toán, tính duy nhất, trả tiền lặp, bổ sung mã cho đơn cũ, giữ mã khi đổi chuyến và vô hiệu sau hoàn tiền. Schema PostgreSQL được bổ sung tương ứng; chưa chạy kiểm thử trực tiếp với PostgreSQL của người dùng.

Kết quả bản bàn giao: 57 bài kiểm thử backend đạt, frontend production build thành công. Kiểm thử trình duyệt dùng backend thật với H2; chưa chạy PostgreSQL trực tiếp.
