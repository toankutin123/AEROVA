# Kiểm tra nhanh bộ dữ liệu lớn

## Nạp bằng một lần chạy

Windows: mở Docker Desktop, chép bản cập nhật vào project, chạy **start-large-demo.bat** ở thư mục gốc. Linux/macOS: chạy `bash start-large-demo.sh`.

Script dùng lệnh build đang có `docker compose up -d --build --pull always`, chờ `db-seed` kết thúc và kiểm tra exit code thực của container. Cờ `LARGE_DEMO_DATA=true` chỉ bật trong tiến trình script; không ghi đè `.env`, API key, port hoặc volume. Nếu chưa có `.env`, script sao chép `.env.example`. Chạy lại không nhân đôi dữ liệu vì marker seed đã có. Giữ Docker Compose có hỗ trợ `docker compose wait` (Docker Desktop hiện tại).

Mở http://localhost:5173 hoặc port frontend đã cấu hình. Nếu thất bại, script hiển thị log để sửa lỗi; không báo thành công trước khi seed xong. Không chạy `docker compose down -v`.

## Tài khoản và kết quả mong đợi

Tất cả thông tin là dữ liệu giả định. Mốc mẫu 07/10/2026; thử lịch sử tháng 9/2026 và chuyến sắp tới 09–17/10/2026.

| Mục tiêu | Tài khoản | Kết quả mong đợi |
| --- | --- | --- |
| Lịch sử vé, combo, xe và chi tiêu | bulk001@aerova.demo / UserDemo123! | Có các đơn lịch sử đã thanh toán, đơn sắp tới, chuyến đã đi chưa đánh giá |
| Tài xế đánh giá thấp tại Hà Nội | driver.han.low@aerova.demo / DriverDemo123! | Điểm khoảng 1,9/5; AI gợi ý admin xem xét và trao đổi |
| Tài xế trung bình tại Hà Nội | driver.han.medium@aerova.demo / DriverDemo123! | Điểm khoảng 3,3/5; AI gợi ý theo dõi và hỗ trợ |
| Tài xế điểm cao tại Hà Nội | driver.han.high@aerova.demo / DriverDemo123! | Điểm khoảng 4,8/5; AI đề xuất khen ngợi |
| Tài xế mới | driver.han.new@aerova.demo / DriverDemo123! | Chỉ 2 đánh giá; AI nêu chưa đủ mẫu |
| Hồ sơ chờ duyệt | driver.han.pending.17@aerova.demo / DriverDemo123! | Không nhận chuyến khi chưa được duyệt |
| Quản trị | admin@aerova.demo / AdminDemo123! nếu chưa đổi | Xem báo cáo và phân tích AI; người dùng thường không truy cập API admin |

Các tài xế TP. Hồ Chí Minh/Đà Nẵng/Phú Quốc/Đà Lạt dùng mẫu `driver.sgn.*`, `driver.dad.*`, `driver.pqc.*`, `driver.dli.*`, dấu `*` thay bằng `low`, `medium`, `high`. Danh sách đầy đủ: LARGE-DEMO-DATA.md.

## Các luồng kiểm tra

| Thao tác | Kết quả cần thấy |
| --- | --- |
| Tìm HAN → CXR ngày 17/10/2026 | Có nhiều khung giờ; ghi rõ Hà Nội → Nha Trang/Cam Ranh |
| Đặt vé, chọn ghế, thanh toán thành công | Đơn xác nhận, mã vé riêng cho từng hành khách/chặng; ghế được giữ đúng |
| Chọn từ SGN, tìm `ha noi` | Đúng các combo Hà Nội; không lẫn combo vì chữ “khám phá / nơi lưu trú” |
| Xem Sa Pa, Ninh Bình hoặc Phong Nha | Có ảnh thật, nguồn ảnh, sân bay cửa ngõ và chặng đường bộ trong lịch trình |
| Combo Hội An: 4 khách, 2 phòng, nâng phòng, thêm đưa đón | Giá gồm vé × số khách, phòng × số đêm, nâng phòng và đúng số xe; giảm giá áp dụng một lần |
| Chọn thanh toán thất bại | Không có biên nhận thành công; doanh thu không tăng; có thể thử lại trong hạn giữ giá |
| Thử lại thanh toán thành công | Đơn được xác nhận; doanh thu tăng đúng số tiền đã thanh toán |
| Gửi lại yêu cầu thanh toán | Cùng biên nhận; không cộng thêm doanh thu |
| Hủy combo đã trả tiền trước ngày khởi hành | Đơn REFUNDED; hoàn đúng tổng tiền; thực thu giảm đúng số tiền hoàn |
| Hủy lại combo đã hoàn | Không tạo thêm lần hoàn hoặc giảm doanh thu lần nữa |
| Đánh giá combo/chuyến bay đã đi của bulk001 | Lưu được một đánh giá; cập nhật số lượt/điểm công khai |
| Đánh giá combo sắp đi hoặc đã hoàn tiền | Bị chặn theo điều kiện sử dụng thực tế |
| driver.han.high nhận đơn Hà Nội | Nhận được đơn khớp vùng; không nhận đơn Đà Nẵng; khách thấy tài xế và CCCD đã che |
| Admin hỏi “Tài xế bị đánh giá kém tháng 9” | Có 5 tài xế mới thuộc nhóm ít nhất 3 đánh giá và điểm trung bình dưới 3/5 |
| Admin hỏi “Thu nhập tài xế tháng 9” | Có bảng xếp hạng từ biên nhận các chuyến hoàn thành trừ hoàn tiền |
| Admin hỏi “Tuyến bay bán chạy tháng 9”, rồi “tháng 8 đi” | Ghi rõ điểm xuất phát/đích đến; câu hỏi nối đổi kỳ dữ liệu |
| Admin hỏi “chào”, “cảm ơn” | Trả lời hội thoại, không đính kèm báo cáo |

## So sánh doanh thu sau giao dịch

1. Đăng nhập admin ở cửa sổ riêng, mở thống kê và chọn ngày hôm nay (Asia/Ho_Chi_Minh). Ghi tổng thu, hoàn tiền và thực thu.
2. Đăng nhập bulk001 ở cửa sổ khác. Tạo combo mới và chọn thanh toán thất bại: số doanh thu giữ nguyên.
3. Thử lại thành công: tổng thu và thực thu tăng đúng giá đơn. Làm mới báo cáo nếu trang chưa lấy lại dữ liệu.
4. Hủy đơn trước khởi hành: tổng thu giữ biên nhận gốc, hoàn tiền tăng đúng số tiền, thực thu trở về mức trước giao dịch.
5. Bấm lại thanh toán/hủy không được nhân đôi tiền thu/hoàn.

Nếu có giao dịch từ tài khoản khác cùng lúc, tổng ngày còn bao gồm giao dịch đó; kiểm tra số đơn và biên nhận để đối chiếu. AI đọc số liệu báo cáo mới khi được yêu cầu, không dùng số tổng gán tay.
