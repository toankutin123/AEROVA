# AEROVA — Giao diện đặt vé mới

Trang `/flights` dùng bố cục riêng theo phong cách Holidays: thanh điều hướng AEROVA, ảnh điểm đến lớn, tông xanh navy / trắng / kem và nội dung đặt vé ở ngay bên dưới. Người dùng vẫn đăng nhập để đặt vé như trước.

## Thay đổi

- Ảnh đầu trang đổi theo điểm đến, chuyển ảnh nhẹ nhàng. Ảnh và minh họa nằm sẵn trong `frontend/public/holidays`, không phụ thuộc dịch vụ ảnh bên ngoài.
- Bốn màn chọn chuyến → hành khách → chọn ghế → xác nhận chuyển bằng Framer Motion; chuyển bước cuộn về đầu phần nghiệp vụ và đặt focus vào tiêu đề. Chỉ được quay về bước đã hoàn thành.
- Thẻ chuyến bay hiển thị giờ đi/đến, thời gian bay, sân bay, giá phổ thông và trạng thái. Chuyến không thể đặt bị vô hiệu hóa. Kết quả trống có hướng dẫn đổi ngày/tuyến.
- Tóm tắt hành trình cập nhật theo chuyến, hạng vé, số khách và ghế đã chọn; trên desktop nằm ở cột bên phải.
- Gợi ý Đà Nẵng / Phú Quốc / Đà Lạt có ảnh, bấm để đổi điểm đến trong bộ tìm kiếm hiện tại. Chọn điểm đi trùng điểm đến sẽ hoán đổi tuyến; ngày về được điều chỉnh nếu sớm hơn ngày đi.
- Bố cục thích ứng điện thoại và tablet; tắt chuyển động trang trí khi hệ điều hành bật giảm chuyển động.

## Nghiệp vụ

API và backend không đổi. Giá, chuyến và ghế lấy từ backend hiện có. Đổi chuyến hoặc hạng vé sẽ bỏ lựa chọn ghế tương ứng. Xác nhận vẫn gọi `POST /api/v2/bookings`, giữ chỗ 15 phút và chuyển đến `/my-trips/:id` để thanh toán. Vé chỉ được phát hành sau khi thanh toán thành công; mã vé, QR và lịch sử vẫn nằm trong trang chi tiết vé hiện có.

Các bước nằm trong một phiên `/flights`; quay lại bằng thanh tiến trình hoặc nút trong trang sẽ giữ thông tin đã nhập. Tải lại trang trước khi xác nhận sẽ bắt đầu một lượt đặt mới. Dữ liệu hành khách chưa gửi không được ghi vào URL hoặc localStorage.

## Chạy bản cập nhật với dữ liệu hiện có

Giải nén mã nguồn vào dự án đang dùng; giữ `.env`, tên Compose project, `postgres_data` và `backend_data` hiện có.

Kiểm tra `.env`:

```dotenv
POSTGRES_DB=aerova
POSTGRES_USER=aerova
POSTGRES_PASSWORD=aerova123
POSTGRES_PORT=5433
BACKEND_PORT=8080
FRONTEND_PORT=5173
ADMINER_PORT=8081
```

Nếu DB đang dùng mật khẩu riêng, giữ mật khẩu đó. Timezone của PostgreSQL và backend là `Asia/Ho_Chi_Minh`; backend kết nối DB nội bộ qua `postgres:5432`.

```powershell
docker compose up -d --build --pull always
```

Mở `http://localhost:5173/flights`. Không cần xóa hoặc tạo lại database cho thay đổi giao diện này.

## Tự kiểm tra

Đăng nhập `user@aerova.demo` / `UserDemo123!`:

1. Chọn Hà Nội → Đà Nẵng, chọn một chuyến đang mở bán. Có thể đổi ngày nếu dữ liệu mẫu cũ không còn chuyến tương lai.
2. Thử khứ hồi, chọn cả chiều đi và chiều về; kiểm tra không thể tiếp tục khi còn thiếu chuyến.
3. Nhập hai hành khách bằng thông tin demo; tiếp tục chọn ghế.
4. Đổi hạng vé, chọn hai ghế cho mỗi chiều. Quay lại đổi hạng và kiểm tra ghế đã chọn được xóa, tổng giá được cập nhật.
5. Xác nhận giữ chỗ; thử kịch bản thanh toán thất bại rồi thanh toán thành công. Hai khách × hai chiều phải có bốn mã vé điện tử.
6. Quay lại `/flights`, bấm thẻ Phú Quốc để đổi tuyến; chọn ngày không có chuyến để xem trạng thái trống. Thử liên kết Holidays và menu tài khoản.

Tệp giao diện chính: `frontend/src/components/FlightExperience.jsx`, `frontend/src/flight-experience.css`, `frontend/src/pages/BookingV2.jsx`.

## Kết quả kiểm tra bản cập nhật

- `npm run build`: thành công.
- Chromium ở 320, 390, 768 và 1440 px: không tràn ngang; ảnh hiển thị đúng.
- Luồng thực với Spring Boot demo + H2 tạm: khứ hồi hai khách, thay hạng vé, bỏ ghế cũ, giữ chỗ, thử thanh toán thất bại rồi thành công, phát hành bốn mã vé `AVT-…`. Tổng giá ở màn xác nhận và tóm tắt khớp nhau.
- Kiểm tra trạng thái chưa chọn chuyến / không có lịch, thẻ điểm đến, giảm chuyển động và chuyển sang Holidays: đạt. Không có lỗi JavaScript chưa xử lý trong lượt kiểm tra.
- Không chạy Docker/PostgreSQL thực tế trong môi trường kiểm tra này. Backend và schema không thay đổi trong bản cập nhật giao diện.

Ảnh: [Desktop](flight-experience-desktop.png), [Điện thoại](flight-experience-390.png), [Chọn ghế](flight-seats-desktop.png).
