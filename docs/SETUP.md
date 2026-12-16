# Cài đặt và chạy dự án

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [DOCKER-SETUP.md](#source-docker-setup-md)
- [frontend/README.md](#source-frontend-readme-md)


---

<a id="source-docker-setup-md"></a>

## DOCKER-SETUP.md

### AEROVA — PostgreSQL 16 + Docker

#### Khởi chạy trên Windows

1. Mở Docker Desktop (Linux containers), chờ engine hoạt động.
2. Giải nén dự án; mở PowerShell trong thư mục có `docker-compose.yml`.
3. Chạy:

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
# Nếu đã có .env: đặt POSTGRES_PORT=5433, BACKEND_PORT=8080; giữ thông tin DB hiện có.
docker compose up -d --build --pull always
```

Khi chạy toàn bộ bằng Docker, máy không cần cài Java, Maven, Node.js hay PostgreSQL riêng. Lần đầu cần Internet để tải image và dependencies.

| Thành phần | Địa chỉ mặc định |
|---|---|
| Website React | http://localhost:5173 |
| Backend | http://localhost:8080/api/holidays |
| Adminer, xem/sửa DB | http://localhost:8081 |
| PostgreSQL từ Windows/DBeaver | localhost:5433 |

Adminer: **System = PostgreSQL**, **Server = postgres**, **Username = aerova**, **Password = aerova123**, **Database = aerova**. Nếu dùng DBeaver/pgAdmin cài trên Windows thì host là `localhost`, không phải `postgres`.

Cấu hình mặc định: PostgreSQL 5433 (tránh trùng PostgreSQL cài trên Windows), backend 8080, frontend 5173, Adminer 8081; timezone Asia/Ho_Chi_Minh. Khi cập nhật dự án cũ, giữ nguyên tên Compose project và volumes để dùng lại dữ liệu.

Đổi cổng hoặc thông tin DB trong `.env` trước lần đầu khởi tạo. Cổng PostgreSQL bên trong Docker luôn là 5432. Thay POSTGRES_PORT không ảnh hưởng kết nối backend → DB.

#### Quy trình tạo DB

1. `postgres` tạo database/user, chạy schema **24 bảng**, nạp 31 combo và 4 nhóm dữ liệu tham khảo trang chủ, tạo 3 view.
2. `db-seed` chạy Spring Boot với `docker,demo`: sử dụng chính `DemoData`, `CommerceDemoData`, `V2DemoData` để tạo tài khoản, vé, chuyến xe, thanh toán, đánh giá và nhật ký. Seed chạy trong transaction và dùng marker để không tạo trùng khi chạy lại.
3. `db-seed` kết thúc thành công (Exited 0); backend mới chạy, frontend chờ backend sẵn sàng. `db-seed` là tác vụ chạy một lần, **Exited (0) là bình thường**.
4. Ngày mẫu tính theo ngày chạy lần đầu tại múi giờ Asia/Ho_Chi_Minh; chuyến bay có lịch 30 ngày gần đây và 30 ngày tiếp theo, lịch chiều về 30 ngày tiếp theo. Khởi động lại không dời ngày hoặc ghi đè các chỉnh sửa.

Khóa `document.key` được sinh ngẫu nhiên trong volume `backend_data`; cả `db-seed` và `backend` dùng cùng volume. Không thay khóa khi đã có giấy tờ/mã đón khách được mã hóa trong DB.

#### Chỉ cần database có đầy đủ dữ liệu

```powershell
docker compose up -d postgres adminer
docker compose run --rm --build db-seed
```

Lệnh đầu tạo bảng, catalog và nội dung tham khảo. Lệnh thứ hai tạo **toàn bộ dữ liệu nghiệp vụ**, không cần mở web/backend thường trực. Dùng Adminer để xem.

Kiểm tra sau seed:

```powershell
docker compose ps -a
docker compose logs --tail=80 db-seed
docker compose exec postgres sh -c 'psql -v ON_ERROR_STOP=1 -U "$POSTGRES_USER" -d "$POSTGRES_DB" -f /checks/verify.sql'
```

Nếu terminal xử lý dấu nháy khác, với thông tin mặc định có thể dùng:

```powershell
docker compose exec postgres psql -U aerova -d aerova -v ON_ERROR_STOP=1 -f /checks/verify.sql
```

Xem thêm `database/queries.sql` và [database/SCHEMA.md](DATABASE.md#source-database-schema-md).

#### Tài khoản demo

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Quản trị | admin@aerova.demo | AdminDemo123! |
| Khách hàng | user@aerova.demo | UserDemo123! |
| Khách hàng khác | anh@aerova.demo | UserDemo123! |
| Tài xế đã duyệt | driver@aerova.demo | DriverDemo123! |
| Tài xế đã duyệt thứ hai | driver2@aerova.demo | DriverDemo123! |

Có thêm tài khoản bị khóa, tài xế chờ duyệt/cần bổ sung/tạm khóa và `traveler1@aerova.demo` đến `traveler60@aerova.demo` (UserDemo123!). Tất cả thanh toán là demo, không trừ tiền thật. Thông tin này dành cho môi trường học tập cục bộ.

#### Số liệu dự kiến trên database mới

| Dữ liệu | Số lượng |
|---|---:|
| Tài khoản | 69 |
| Combo | 31 (30 công khai, 1 nháp) |
| Kế hoạch đã lưu | 2 |
| Chuyến bay | 540 |
| Đơn vé theo chặng | 422 |
| Đơn Booking V2 | 1 khứ hồi, 2 chặng |
| Hồ sơ tài xế | 5 |
| Chuyến xe | 66 |
| Thanh toán demo | 446 |
| Đánh giá chuyến xe | 48 |
| Nội dung tham khảo | 4 nhóm: 4 điểm đến, 4 thẻ giá, 5 FAQ, 8 sân bay |

Các bảng hoàn tiền, thay đổi lịch bay, phản hồi ảnh hưởng và token đặt lại mật khẩu ban đầu để trống vì chương trình gốc không tạo dữ liệu mẫu cho chúng. Ghế được tạo khi mở sơ đồ/đặt vé; seed V2 khởi tạo 240 ghế cho hai chuyến, không cần tạo trước 120 ghế cho mọi chuyến bay.

`site_content` lưu nguyên các mảng tĩnh của HomePage/BookingPanel để truy vấn và phát triển sau; frontend vẫn dùng các mảng đó. Các màn nghiệp vụ Holidays/đặt vé/tài xế/doanh thu đã lấy DB qua API. Không biến giá minh họa ở trang chủ thành tồn vé thật.

#### Chạy backend/frontend bằng IDE với DB Docker

Chạy hai lệnh trong phần “Chỉ cần database” trước. Sau đó dừng backend/frontend Docker nếu đang chạy để tránh trùng cổng:

```powershell
docker compose stop backend frontend
```

Backend, cần JDK 21/Maven:

```powershell
cd backend
$env:SPRING_PROFILES_ACTIVE = "docker"
$env:DB_URL = "jdbc:postgresql://localhost:5433/aerova"
$env:DB_USERNAME = "aerova"
$env:DB_PASSWORD = "aerova123"
$env:DB_DRIVER_CLASS_NAME = "org.postgresql.Driver"
# Sao chép đúng khóa của DB Docker vào file riêng (không dùng khóa H2 cũ).
New-Item -ItemType Directory -Force data | Out-Null
docker compose -f ../docker-compose.yml run --rm --no-deps --entrypoint cat db-seed /app/data/document.key | Set-Content -Encoding ascii data/postgres-document.key
$env:DOCUMENT_KEY_FILE = "./data/postgres-document.key"
mvn spring-boot:run
```

Frontend, cần Node.js 22.12+:

```powershell
cd frontend
npm ci
npm run dev
```

File `.env` chỉ được Docker Compose nạp tự động; Java chạy qua Maven không tự đọc `.env`. Nếu đổi BACKEND_PORT và chạy frontend Vite local, chỉnh proxy trong `frontend/vite.config.js` theo cổng đã chọn.

#### Lưu dữ liệu, sao lưu, khôi phục

`docker compose stop` hoặc `docker compose down` giữ lại dữ liệu. Lần sau chạy `docker compose up -d`.

Sao lưu cả DB và khóa mã hóa, dùng file trong container để tránh lỗi encoding của Windows PowerShell 5:

```powershell
New-Item -ItemType Directory -Force backups | Out-Null
docker compose exec postgres sh -c 'pg_dump -U "$POSTGRES_USER" -d "$POSTGRES_DB" -Fc -f /tmp/aerova.dump'
docker compose cp postgres:/tmp/aerova.dump ./backups/aerova.dump
docker compose cp backend:/app/data/document.key ./backups/document.key
```

Để bản sao DB và khóa nhất quán, không đổi khóa mã hóa trong khi vận hành. Không chia sẻ thư mục backups vì có dữ liệu tài khoản/giấy tờ.

Khôi phục vào **một dự án/thư mục Docker mới**:

1. Chép file backup vào thư mục `backups` của bản dự án mới.
2. `docker compose up -d postgres`; chờ healthy.
3. `docker compose cp ./backups/aerova.dump postgres:/tmp/aerova.dump`.
4. `docker compose exec postgres sh -c 'pg_restore -U "$POSTGRES_USER" -d "$POSTGRES_DB" --clean --if-exists --no-owner --exit-on-error /tmp/aerova.dump'` — thay dữ liệu trong DB đích; chỉ dùng với DB đích đã chọn để khôi phục.
5. Tạo container chưa chạy: `docker compose create --build db-seed`; rồi `docker compose cp ./backups/document.key db-seed:/app/data/document.key` để phục hồi đúng khóa vào volume chung.
6. `docker compose up -d --build --pull always`. Marker đã được restore nên seed không tạo lại dữ liệu mẫu.

#### DB/volume đã tồn tại

PostgreSQL chỉ chạy `/docker-entrypoint-initdb.d` khi volume dữ liệu trống. Backend/db-seed cũng chạy schema và static SQL có `IF NOT EXISTS`/`ON CONFLICT DO NOTHING`, nên có thể bổ sung bảng/seed khi volume đã tồn tại; dữ liệu hiện có không bị xóa. Cơ chế này không thay thế công cụ migration cho thay đổi kiểu cột về sau.

Nếu DB PostgreSQL cũ đã có hồ sơ được mã hóa nhưng container backend cũ không lưu volume, **giữ container cũ và lấy `/app/data/document.key` trước khi thay**; đưa khóa vào `backend_data` như bước phục hồi trên. Chỉ một DB dump không khôi phục được khóa đã mất. File H2 đi kèm bản upload không được nhập vào PostgreSQL: yêu cầu này tái tạo dữ liệu tĩnh từ mã nguồn, không chuyển dữ liệu người dùng cũ.

Không chạy `docker compose down -v` để sửa lỗi thông thường: lệnh đó xóa cả DB lẫn khóa. Nếu muốn bộ demo mới theo ngày hiện tại, dùng một tên Compose project khác, ví dụ `docker compose -p aerova_demo_moi up -d --build` sau khi dừng stack cũ để nhường cổng.

#### Khắc phục lỗi

- Cổng 5433/8080/5173/8081 đang dùng: đổi cổng tương ứng trong `.env`, chạy lại Compose.
- `db-seed` Exited khác 0: `docker compose logs db-seed`; sửa lỗi rồi `docker compose up -d --build --pull always`. Không xóa volume.
- Đổi mật khẩu trong `.env` sau khi DB đã có dữ liệu không tự đổi mật khẩu PostgreSQL. Giữ mật khẩu cũ hoặc đổi role bằng SQL trước rồi đồng bộ cấu hình.
- Không giải mã được hồ sơ: kiểm tra volume/khóa gốc, không tạo khóa thay thế.
- Không tìm thấy chuyến bay khi dùng lại demo sau hơn 30 ngày: mở quản trị tạo chuyến mới; seed không tự thay lịch đã lưu.

Nguồn chính thức về init/persistence: https://docs.docker.com/guides/postgresql/immediate-setup-and-data-persistence/

---

<a id="source-frontend-readme-md"></a>

## frontend/README.md

### AEROVA frontend

React + Vite + Three.js + React Router + Framer Motion.

Chạy `npm ci` và `npm run dev`, mở http://localhost:5173. Chạy backend ở cổng 8080 để sử dụng tài khoản. `npm run build` tạo bản production; `npm run preview` cũng chuyển tiếp `/api` tới backend khi thử tại máy.

Các trang mới nằm trong `src/pages`, trạng thái tài khoản trong `src/context/AuthContext.jsx`, API trong `src/services/auth.js`, kiểu dáng mới trong `src/auth.css`.

`AirplaneScene.jsx` luôn được giữ trên App khi đổi route. Props `sceneMode` và `weatherMode` đi qua ref, camera đổi góc nhẹ bằng nội suy; mô hình GLB không tải lại sau mỗi chuyển trang. Chuyển cảnh form nằm trong `App.jsx`.

Xem [../README.md](HISTORY.md#source-readme-md) để biết toàn bộ hướng dẫn, luồng đặt lại mật khẩu và giới hạn hiện tại. Khi deploy riêng frontend, máy chủ phải fallback các route về `index.html` và proxy `/api` tới Spring Boot.


## Chạy trực tiếp trong terminal

Các launcher Windows đã được loại bỏ. Dùng lệnh bên dưới từ thư mục gốc. Nếu đã có `.env`, giữ cấu hình hiện tại.

### Backend và frontend cục bộ

Mở hai terminal riêng. Backend demo dùng profile `demo`; thay bằng `dev` để chạy chế độ phát triển thông thường.

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

```powershell
cd frontend
npm ci
npm run dev
```

### PostgreSQL và toàn bộ ứng dụng bằng Docker

Khởi động Docker Desktop. Chỉ sao chép file mẫu nếu chưa có `.env`.

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
docker compose up -d --build
docker compose ps -a
```

### Bộ dữ liệu lớn trên Windows

Tạo dataset trước khi build image để backend có đủ tài nguyên demo. Cần Python 3 và Docker Desktop.

```powershell
python scripts/generate_large_demo.py
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
$env:LARGE_DEMO_DATA = "true"
docker compose up -d --build
docker compose wait db-seed
docker compose logs --tail 30 db-seed
Remove-Item Env:LARGE_DEMO_DATA
```

Chỉ tiếp tục kiểm tra demo khi container `db-seed` kết thúc với mã 0. Nếu gặp lỗi, xem `docker compose logs --tail 60 db-seed backend postgres`. Biến môi trường trên chỉ dùng trong terminal hiện tại, không sửa `.env` hoặc xóa volume. Linux/macOS vẫn có thể dùng `bash start-large-demo.sh` sau khi tạo dataset.
