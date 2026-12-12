AEROVA — SỬA TRANG KỲ NGHỈ BỊ TRỐNG

Chép frontend/ và docs/ vào gốc project, đồng ý ghi đè các file tương ứng.
Không thay .env hoặc API key; không xóa volume database.
Bản vá kèm toàn bộ frontend/src và font để tránh thiếu module khi chép.
Chạy trong thư mục chứa docker-compose.yml:
docker compose up -d --build --pull always --no-deps --force-recreate frontend
Mở http://127.0.0.1:5173/holidays, nhấn Ctrl+F5.
Chi tiết: docs/HOLIDAYS-BLANK-PAGE-FIX.md
