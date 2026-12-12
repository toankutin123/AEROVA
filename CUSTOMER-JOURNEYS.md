# Hành trình và chi tiêu của khách hàng

Mở **Tài khoản → Hành trình & chi tiêu** (`/my-trips`) để xem tổng số tiền đã chi, vé bay, combo và các tuyến bay thường đi. Các tab **Lịch sử chuyến bay** và **Lịch sử combo** lọc theo đã trải nghiệm, sắp tới và trạng thái khác. Tab **Quản lý đặt vé** giữ nguyên màn thao tác đơn vé V2 và vé cũ.

`GET /api/account/journeys` dùng ID từ phiên đăng nhập; truy vấn theo `user_id`. Tiền vé được cộng từ từng `payments.status='SUCCEEDED'` sau khi trừ `payment_refunds.amount`. Tiền combo lấy từ `holiday_payments.status='SUCCEEDED'`, đơn có `refunded_at` không tính vào tiền đã chi. Các đơn giữ chỗ/chưa thanh toán không được cộng; chi phí xe đưa đón không nằm trong tổng này. Biểu đồ đếm chặng bay **đã đến nơi**, đã xác nhận và thanh toán theo tháng khởi hành trong sáu tháng; top tuyến dùng cùng điều kiện và phân biệt đầy đủ điểm đi → điểm đến.

Khách chỉ đánh giá chặng vé thuộc tài khoản của mình sau khi chuyến bay đã đến, chặng vẫn xác nhận và giao dịch thành công. Cùng biểu mẫu hiện ở chi tiết vé và ngay trong lịch sử. Một chặng chỉ được gửi một lần qua `flight_reviews`.

Combo có `GET/POST /api/holiday-orders/{id}/review`. Chỉ đơn thuộc khách đó, trạng thái `CONFIRMED`, đã thanh toán, chưa hoàn tiền và qua **ngày về** trong snapshot mới được đánh giá. Mỗi đơn có tối đa một dòng `holiday_reviews`. Khách chấm điểm tổng thể, lưu trú và viết nhận xét; có thể mở từ lịch sử hoặc chi tiết đơn combo. Nhận xét combo hiện trong tài khoản của người đặt, không công khai cho tài khoản khác.

## Kiểm tra demo

Chạy từ thư mục `airline-project`: `docker compose up -d --build --pull always`. Đăng nhập `user@aerova.demo` và mở **Hành trình & chi tiêu**. Trong tab vé có một chặng `AVREV · Hà Nội → Đà Nẵng` đã bay nhưng chưa đánh giá. Trong tab combo có một đơn `danang` đã kết thúc và chưa đánh giá. Mẫu được ghi qua các đơn/giao dịch thật trong database demo và chỉ thêm một lần bằng marker, kể cả sau khi khởi động lại. Hai bảng schema PostgreSQL và H2 dùng `CREATE TABLE IF NOT EXISTS` để nâng cấp dữ liệu cũ mà không xóa volume.
