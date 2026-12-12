# Giao diện AEROVA bằng tiếng Việt

## Thay đổi

- Việt hóa các nhãn và nội dung giao diện do ứng dụng cung cấp: trang chủ, đăng nhập/đăng ký, chuyến bay, kỳ nghỉ, tài khoản, đưa đón, tài xế, trợ lý AI và quản trị.
- Dùng Noto Sans cho giao diện; Noto Serif thường/nghiêng cho tiêu đề. Font được lưu tại `frontend/public/fonts` và phục vụ cùng ứng dụng, không cần gọi Google Fonts khi mở web. Giấy phép đi kèm các tệp `*-OFL.txt`.
- Chừa thêm khoảng dòng cho dấu tiếng Việt, giảm độ ép chữ ở tiêu đề nghiêng, điều chỉnh kích thước tiêu đề trên điện thoại.
- Thay biểu tượng thời tiết dạng ký tự bằng SVG để không bị ô vuông khi thiếu glyph.
- `src/shared/i18n/vi.js` dịch các nhãn mẫu cũ trong dữ liệu trả về (bộ sưu tập, nơi lưu trú, sân bay). Không cần chạy lại seed hoặc sửa các đơn đã lưu.
- Các mã `USER/ADMIN`, `ECONOMY/BUSINESS`, `SEDAN/SUV/MPV/VAN`, trạng thái thanh toán, mã vé và khóa cấu hình được giữ cho API. Tên riêng, địa chỉ thư điện tử và bình luận người dùng được giữ nguyên.
- Giữ bản sửa Nginx: tải lại `/holidays` không chuyển sang cổng nội bộ của container.

## Áp dụng bản vá

1. Giải nén bản vá, chép các thư mục `frontend` và `docs` vào thư mục gốc project hiện tại, đồng ý ghi đè các file tương ứng. Phải chép cả `frontend/public/fonts`, `frontend/index.html` và `frontend/nginx.conf`.
2. Trong thư mục có `docker-compose.yml`, chạy:

```powershell
docker compose up -d --build --pull always
```

3. Mở `http://localhost:5173` và nhấn Ctrl+F5 để bỏ cache CSS/JS cũ.

Không xóa volume PostgreSQL, không cần thay `.env` hoặc API key. Cấu hình hiện tại được giữ: PostgreSQL 5433, backend 8080, frontend 5173, Adminer 8081 và múi giờ Asia/Ho_Chi_Minh.

Nếu đang chạy Vite trực tiếp, dừng phiên cũ rồi chạy `npm run dev -- --host 0.0.0.0 --port 5173` trong thư mục `frontend`.

## Cấu trúc phần ngôn ngữ

- `src/shared/styles/fonts.css`: khai báo font WOFF2 theo nhóm Latin, Latin mở rộng và tiếng Việt.
- `src/shared/styles/vietnamese-typography.css`: font chung và khoảng cách cho chữ có dấu.
- `src/shared/i18n/vi.js`: bảng nhãn vai trò/hạng vé/loại xe và nhãn dữ liệu mẫu cũ; chỉ phục vụ hiển thị.
- `src/shared/services/auth.js`: áp dụng chuyển đổi nhãn khi nhận phản hồi thành công; request và thông tin CSRF giữ nguyên.
- `tests/vietnamese-display.test.mjs`: kiểm tra nhãn dịch, NFC, giữ nguyên giá/cấu hình/mã API và không sửa dữ liệu đầu vào.

## Kiểm tra

- 24 bài kiểm tra nghiệp vụ/frontend đạt, gồm 3 bài kiểm tra phần tiếng Việt.
- Build Vite thành công. Cảnh báo kích thước bundle lớn vẫn có do Three.js và các trang hiện có; không phải lỗi biên dịch.
- Font được kiểm tra có đủ 102 chữ cái tiếng Việt trong cả Noto Sans thường, Noto Serif thường và Noto Serif nghiêng.
- Kiểm tra trình duyệt dùng API mẫu: chữ nghiêng thực sự tải font cục bộ, luồng chọn chuyến/hành khách/ghế, phản hồi thanh toán có mã vé, nhãn danh mục cũ, lọc vai trò, bố cục màn hình lớn và nhỏ. Kết quả chi tiết trong `docs/vietnamese-ui-results.json`.
- Không thực hiện thanh toán thật, thay đổi database thật hoặc chạy Docker trên máy Windows của người dùng.
