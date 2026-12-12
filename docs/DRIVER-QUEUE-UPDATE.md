# Danh sách nhận chuyến và bộ lọc trạng thái tài xế

## Vì sao cùng Hà Nội nhưng chưa nhận được đơn?

Cùng vùng là một điều kiện. Form đặt xe mặc định Sedan, còn `driver@aerova.demo` đăng ký MPV. Hệ thống yêu cầu đúng loại xe mà khách chọn, đủ số khách, đủ hành lý, có ghế trẻ em nếu yêu cầu, tài xế được duyệt/bằng lái còn hạn và bật sẵn sàng. Tài xế không nhận hai chuyến cách giờ đón dưới 3 giờ; không nhận đơn đã qua giờ đón hoặc đơn do chính mình đặt.

Bản này không tự đổi Sedan thành MPV hay sửa giá/xe của khách. Thay đổi là đưa nguyên nhân trước đây bị ẩn ra giao diện để khách và tài xế biết cách xử lý.

## Giao diện mới

- **Chuyến đang mở phù hợp:** các đơn có thể nhận, kèm số lượng và nút Làm mới danh sách.
- **Cùng khu vực nhưng chưa thể nhận:** mở rộng để xem từng đơn và lý do cụ thể: sai loại xe, trùng lịch, quá giờ đón, tạm nghỉ, thiếu chỗ/hành lý/ghế trẻ em. Nút nhận bị vô hiệu hóa và API vẫn kiểm tra lại. Không hiển thị điện thoại, tên khách hay địa chỉ chi tiết cho tài xế chưa nhận đơn; không hiển thị đơn ngoài vùng.
- **Chuyến của tôi:** mặc định Cần thực hiện, gồm Đã nhận / Đang đến / Đã đến / Đang chở khách. Có thêm Hoàn thành / Đã hủy / Tất cả. Mỗi bộ lọc có số lượng, trạng thái rỗng và phân trang 6 chuyến/trang. Chuyến đang làm xếp giờ đón sớm trước; lịch sử hoàn thành/hủy xếp mới trước.
- Chuyển trạng thái sẽ cập nhật số lượng và nhóm của chuyến; làm mới tự động mỗi 15 giây hoặc bấm Làm mới danh sách.

## Thử lại đúng tình huống đã báo

1. Khách `user@aerova.demo` / `UserDemo123!` đặt xe Hà Nội, chọn Sedan, ngày tương lai không trùng lịch mẫu.
2. Đăng nhập `driver@aerova.demo` / `DriverDemo123!` ở trình duyệt riêng. Mở nhóm cùng khu vực chưa thể nhận: thấy đơn và lý do khách chọn Sedan, tài xế đăng ký MPV.
3. Khách mở đơn đang chờ → Sửa yêu cầu → đổi MPV → xem giá mới → Lưu thay đổi. Tài xế bấm Làm mới danh sách; nếu đủ các điều kiện khác, đơn chuyển sang nhóm phù hợp và nhận được.
4. Thực hiện từng bước đến Hoàn thành; kiểm tra đơn di chuyển qua từng bộ lọc, số lượng thay đổi và lịch sử được phân trang.

Nếu đã đặt MPV nhưng vẫn chưa nhận được, đọc lý do hiển thị: ví dụ thời điểm đón trùng chuyến mẫu. Không cần xóa hoặc sửa tay database.

## API và cập nhật

Thêm `GET /api/driver/opportunities` trả `available`, `unavailable`, `message`. API cũ `/api/driver/available` vẫn trả danh sách đơn đủ điều kiện. Các điều kiện loại xe dùng chung giữa danh sách lý do và thao tác nhận để tránh lệch logic. Chỉ hồ sơ đã duyệt và bằng lái hợp lệ được xem danh sách khu vực; hồ sơ khác nhận thông báo trạng thái.

Bản này không đổi schema database. Thay mã nguồn frontend/backend, giữ `.env` và volume, chạy `docker compose up -d --build --pull always`.

## Kiểm tra

- 16/16 test backend đưa đón đạt, bao gồm phân vùng, giải thích sai xe, không lộ dữ liệu khách, tạm nghỉ, trùng lịch, đổi xe trước khi nhận, giá/km và thanh toán. Bộ kiểm thử tách địa chỉ IP giả giữa các kịch bản đăng nhập độc lập để không cộng dồn giới hạn đăng nhập; cơ chế giới hạn thật giữ nguyên.
- 18/18 test frontend đạt; build thành công (cảnh báo bundle lớn như trước).
- Trình duyệt: tái hiện Sedan ở Hà Nội bị lệch hồ sơ MPV, kiểm tra lý do và nút bị khóa; khách sửa MPV thì nhận được; từng trạng thái xuất hiện đúng bộ lọc; phân trang lịch sử và nhóm rỗng đúng; không tràn ngang ở 390px, không lỗi JavaScript chưa xử lý.
- Backend kiểm tra bằng H2 và Java 17 override; cấu hình project/Docker vẫn Java 21. Chưa chạy Docker/PostgreSQL thực tế trong lần này.
