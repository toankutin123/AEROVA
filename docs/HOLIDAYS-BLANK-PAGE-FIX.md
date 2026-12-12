# Sửa trang kỳ nghỉ chỉ còn nền trống

## Chẩn đoán

Ảnh người dùng cho thấy `/holidays` giữ cổng 5173, tiêu đề đã được React cập nhật nhưng không có giao diện. Ảnh không chứa lỗi Console nên chưa xác nhận được ngoại lệ cụ thể trên máy người dùng.

Đã tái hiện hai lỗi trong source trước khi sửa:

- API `/api/holidays` trả `null`: `Cannot read properties of null (reading 'length')`.
- Gói kỳ nghỉ có `tags: null`: `p.tags is not iterable`.

Cả hai làm root React bị rỗng, chỉ còn màu nền giống ảnh.

## Thay đổi

- `readHolidayCatalog`: kiểm tra danh sách trước khi render; các mảng mô tả null/thiếu được chuẩn hóa. Không tự tạo giá, sửa tuyến hoặc ghi lại database.
- `useCatalog`: báo lỗi tiếng Việt kèm nút tải lại với dữ liệu sai định dạng hoặc thiếu giá.
- `AppErrorBoundary`: bắt lỗi render/effect React, hiện nội dung lỗi và nút thử lại thay vì nền trống. Không xóa cookie, phiên đăng nhập hoặc dữ liệu đơn.
- `bootstrap.js`: hiện thông báo dễ đọc khi tải module ứng dụng thất bại, thường gặp khi file JS/CSS của bản build không còn có sẵn.
- Trang kỳ nghỉ không khởi tạo cảnh máy bay Three.js vốn bị CSS ẩn. Ảnh, sticker, carousel và hiệu ứng CSS/Framer Motion vẫn hoạt động.
- Nginx không cache HTML; file `/assets/` thiếu trả 404 thay vì trả HTML giả làm JavaScript. Giữ bản sửa reload không mất cổng 5173.

## Áp dụng

Bản vá `aerova-holidays-blank-page-fix.zip` gồm toàn bộ source frontend hiện tại, font, cấu hình và các tệp cần thiết để tránh chép thiếu module. Chép thư mục `frontend` và `docs` vào gốc project, đồng ý ghi đè các file tương ứng. Giữ nguyên `.env`, API key và volume database.

Trong thư mục chứa `docker-compose.yml`, chạy:

```powershell
docker compose up -d --build --pull always --no-deps --force-recreate frontend
```

Mở `http://127.0.0.1:5173/holidays` và nhấn Ctrl+F5.

Nếu dùng Vite trực tiếp, dừng phiên cũ, chạy `npm ci` rồi `npm run dev -- --host 127.0.0.1 --port 5173` trong `frontend`.

Nếu vẫn gặp lỗi, mở F12 → Console và gửi dòng đỏ đầu tiên. Với bản sửa mới, lỗi render còn được hiển thị ở mục “Xem nội dung lỗi”; lỗi dữ liệu danh mục hiện ngay trên trang. Điều này giúp xác định đúng lỗi máy người dùng thay vì suy đoán từ ảnh nền trống.

## Kiểm tra

- 28 bài kiểm tra frontend/nghiệp vụ đạt.
- 12 trường hợp trình duyệt trên bản build production đạt: dữ liệu hợp lệ/thiếu mảng/null/sai định dạng/thiếu giá/rỗng, API không truy cập được, thử tải lại sau lỗi, lỗi React có thể phục hồi và module ứng dụng bị thiếu. Kiểm tra thông báo trên 320/390/768 px.
- Các kiểm tra trình duyệt chạy với WebGL tắt và API mẫu; không thực hiện thanh toán thật hoặc đọc database người dùng.
- 43 kiểm tra Nginx đạt: reload các route giữ nguyên origin/cổng; asset, API proxy, header cache và missing JS trả 404.
- Build Vite thành công; cảnh báo bundle lớn vẫn có do Three.js và cấu trúc ứng dụng hiện tại.
- Backend và Docker Compose không thay đổi.

Kết quả: `docs/holidays-blank-page-results.json`.
