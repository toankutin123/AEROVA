AEROVA — BẢN VÁ TIẾNG VIỆT

Chép frontend/ và docs/ vào thư mục project, đồng ý ghi đè file tương ứng.
Chép cả public/fonts; không thay .env và không xóa volume database.
Trong thư mục chứa docker-compose.yml, chạy:
docker compose up -d --build --pull always
Sau đó mở http://localhost:5173 và nhấn Ctrl+F5.
Chi tiết: docs/VIETNAMESE-UI.md
