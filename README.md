# AEROVA

Ứng dụng web quản lý hành trình du lịch với backend Java / Spring Boot và frontend React. Dự án bao gồm tìm chuyến bay, đặt vé, chọn ghế, combo kỳ nghỉ, đưa đón sân bay và giao diện quản trị.

## Công nghệ

- Backend dùng Java 21, Spring Boot, Spring Security và Spring JDBC.
- Cơ sở dữ liệu dùng PostgreSQL 16 với Docker hoặc H2 cho chế độ phát triển cục bộ.
- Frontend dùng React, Vite, Three.js và Framer Motion.
- AI dùng OpenRouter khi được cấu hình khóa và mô hình phù hợp.

## Chạy nhanh bằng Docker

Cài Docker Desktop và mở terminal ở thư mục gốc dự án. Sao chép cấu hình mẫu nếu chưa có file môi trường.

```bash
cp .env.example .env
docker compose up -d --build
```

Trên PowerShell, dùng `Copy-Item .env.example .env` thay cho lệnh sao chép ở trên. Nếu đã có `.env`, giữ lại cấu hình hiện có.

| Thành phần | Địa chỉ mặc định |
| --- | --- |
| Website | http://localhost:5173 |
| Backend | http://localhost:8080/api/holidays |
| Adminer | http://localhost:8081 |
| PostgreSQL | localhost:5433 |

Xem [hướng dẫn cài đặt](docs/SETUP.md) để cấu hình cổng, dữ liệu, khóa mã hóa, sao lưu và xử lý lỗi. Tài khoản demo được ghi trong hướng dẫn và chỉ dùng cho môi trường học tập cục bộ.

## Chạy để phát triển

Cần JDK 21, Maven và Node.js phù hợp với Vite trong `frontend/package.json`. Chạy backend và frontend trong hai terminal riêng từ thư mục gốc.

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

```bash
cd frontend
npm ci
npm run dev
```

Chế độ local mặc định có thể dùng H2. Xem cấu hình PostgreSQL và profile Docker trong [tài liệu cài đặt](docs/SETUP.md).

## Tài liệu

Bắt đầu tại [danh mục tài liệu](docs/README.md).

| Chủ đề | Hướng dẫn |
| --- | --- |
| Cài đặt, Docker và vận hành | [SETUP](docs/SETUP.md) |
| Kiến trúc và API | [ARCHITECTURE](docs/ARCHITECTURE.md) |
| Chuyến bay, vé, thanh toán và thống kê | [BOOKING](docs/BOOKING.md) |
| Tài xế và xe sân bay | [TRANSFERS](docs/TRANSFERS.md) |
| AI và cá nhân hóa | [AI](docs/AI.md) |
| Cơ sở dữ liệu | [DATABASE](docs/DATABASE.md) |
| Dữ liệu và kịch bản demo | [DEMO](docs/DEMO.md) |
| Giao diện và nguồn ảnh | [UI](docs/UI.md) |
| Kiểm thử | [TESTING](docs/TESTING.md) |
| Ghi chú phát triển trước đây | [HISTORY](docs/HISTORY.md) |

## Kiểm thử

```bash
cd backend
mvn test
```

```bash
cd frontend
npm ci
npm run build
node --test tests/*.test.mjs
```

Một số kịch bản dùng bộ dữ liệu lớn. Tạo dữ liệu từ thư mục gốc trước khi chạy các kịch bản tương ứng.

```bash
python scripts/generate_large_demo.py
```

File JSON lớn được sinh tự động và không lưu trong Git. Xem [DEMO](docs/DEMO.md) để chọn profile và quy trình nạp phù hợp.

## Phạm vi demo

Thanh toán trong dự án là mô phỏng. Dữ liệu mẫu, lịch bay và tài khoản demo phục vụ học tập và kiểm thử. Kết nối AI, SMTP và dữ liệu bên ngoài phụ thuộc cấu hình thực tế. Các báo cáo kiểm thử cũ trong tài liệu không thay thế việc chạy lại trên môi trường hiện tại.

Không đưa `.env`, khóa API, dữ liệu cá nhân hoặc khóa mã hóa cục bộ lên repository.
