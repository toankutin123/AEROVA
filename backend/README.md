# PostgreSQL Docker

Xem `../DOCKER-SETUP.md` để chạy DB, seed và backend bằng Docker. Cấu hình mới dùng PostgreSQL 16 và giữ khóa mã hóa trong volume `backend_data`. Tài liệu H2 bên dưới vẫn áp dụng cho chế độ local cũ.

# AEROVA account API

Chạy với JDK 21 và Maven: `mvn spring-boot:run -Dspring-boot.run.profiles=dev`.
Hướng dẫn đầy đủ trong `../README.md`.

| Phương thức | Endpoint                    | Nội dung                             |
| ----------- | --------------------------- | ------------------------------------ |
| GET         | `/api/auth/csrf`            | Lấy token + headerName cho POST      |
| POST        | `/api/auth/register`        | `{name,email,password}`              |
| POST        | `/api/auth/login`           | `{email,password}`; tạo phiên cookie |
| GET         | `/api/auth/me`              | Thông tin người dùng đang đăng nhập  |
| POST        | `/api/auth/logout`          | Kết thúc phiên                       |
| POST        | `/api/auth/forgot-password` | `{email}`                            |
| POST        | `/api/auth/reset-password`  | `{token,password}`                   |

Mọi POST phải có CSRF header. Vite proxy `/api` nên không cần mở CORS. SMTP mặc định tắt; profile dev chỉ in liên kết vào console. Chạy `mvn test` để kiểm tra API.

## API quản trị và tài khoản

| Phương thức | Endpoint | Quyền / nội dung |
|---|---|---|
| GET | `/api/holidays` | Công khai, chỉ combo đang hiển thị |
| GET | `/api/holidays/{id}` | Công khai, combo ẩn trả 404 |
| GET | `/api/admin/summary` | ADMIN, số liệu DB |
| GET | `/api/admin/users` | ADMIN, không trả password hash |
| PUT | `/api/admin/users/{id}/access` | ADMIN, `{role, enabled}` |
| GET | `/api/admin/holidays` | ADMIN, gồm bản nháp |
| POST | `/api/admin/holidays` | ADMIN, tạo combo |
| PUT | `/api/admin/holidays/{id}` | ADMIN, sửa và kiểm tra `version` |
| PUT | `/api/account/profile` | Phiên hiện tại, `{name, phone}` |
| POST | `/api/account/password` | `{currentPassword, password}`, kết thúc mọi phiên cũ |
| GET | `/api/account/plans` | Chỉ kế hoạch của phiên hiện tại |
| POST | `/api/account/plans` | `{packageId, config}`, tính giá tại backend |
| DELETE | `/api/account/plans/{id}` | Chỉ chủ sở hữu; người khác trả 404 |

POST/PUT/DELETE đều cần CSRF token. Dùng profile `demo` để tạo tài khoản mẫu, DB riêng và kế hoạch tham khảo; xem `../docs/DEMO-ROLES.md`. Bảng mới được tạo và cột role/enabled/phone được thêm bằng schema.sql; các tài khoản cũ giữ dữ liệu và mặc định USER. Không chạy tài khoản mật khẩu demo trên hệ thống công khai.


## API tài xế và đưa đón

Mọi endpoint dưới đây cần phiên; POST/PUT cần CSRF. Chức năng tài xế xét hồ sơ APPROVED, trạng thái tài khoản, hạn bằng lái và tính phù hợp của xe tại server.

| Phương thức | Endpoint | Nội dung |
|---|---|---|
| GET / POST | `/api/driver/profile` | Hồ sơ riêng / gửi đơn, có version và 6 ảnh PNG/JPEG dạng data URI |
| PUT | `/api/driver/ready` | `{ready}`; chỉ tài xế đủ điều kiện |
| GET | `/api/driver/available` | Đơn phù hợp, chưa có liên hệ hoặc địa chỉ cụ thể |
| GET | `/api/driver/jobs` | Đơn đã giao cho chính tài xế |
| POST | `/api/driver/jobs/{id}/accept` | Gán tài xế nguyên tử, kiểm tra lịch bận |
| PUT | `/api/driver/jobs/{id}/status` | `{status,pickupCode,reason}`, đúng trình tự trạng thái |
| GET / POST | `/api/transfers` | Danh sách riêng / tạo đơn, gồm rateVersion |
| GET | `/api/transfers/{id}` | Chi tiết thuộc chủ đơn; mã đón chỉ có cho khách |
| PUT | `/api/transfers/{id}?version=N` | Sửa yêu cầu đang tìm tài xế, tính lại giá |
| PUT | `/api/transfers/{id}/cancel` | Chủ đơn hủy với lý do |
| GET | `/api/transfers/rates` | Bảng giá và phiên bản |
| GET | `/api/notifications`, `/api/notifications/unread` | Thông báo riêng / số chưa đọc |
| PUT | `/api/notifications/{id}/read` | Đánh dấu đã đọc của chính người nhận |
| GET | `/api/admin/drivers` | ADMIN; gồm dữ liệu giấy tờ để đối chiếu |
| PUT | `/api/admin/drivers/{id}/review` | ADMIN; `{status,reason,version,phoneConfirmed}` |
| GET | `/api/admin/transfers` | ADMIN; các chuyến, cờ needsAttention |
| PUT | `/api/admin/transfers/{id}/resolve` | ADMIN; `{action:REOPEN/CANCEL,reason,version}` |
| PUT | `/api/admin/transfers/rates` | ADMIN; cập nhật bảng giá có version |

Hồ sơ dùng AES-GCM; khóa sinh ngẫu nhiên tại `data/document.key` hoặc `DOCUMENT_SECRET` tối thiểu 32 ký tự. Sao lưu DB cùng khóa; cấu hình `DOCUMENT_KEY_FILE` nếu cần. Không dùng khóa mặc định chung. Public driver DTO là allowlist, không chứa ảnh giấy tờ, địa chỉ, số bằng lái hay CCCD nguyên vẹn. Chuyến lưu snapshot thông tin xe đã nhận để hồ sơ thay đổi sau này không làm đổi lịch sử.

Các thao tác ghi đưa đón dùng khóa hàng `transport_mutex` trong transaction H2 để tránh nhận trùng đơn/lịch, kể cả khi khóa tài khoản. Đây là cách tuần tự hóa dành cho bản chạy cục bộ; nếu mở rộng tải lớn cần chuyển sang khóa theo tài xế/chuyến và DB phù hợp. Mã 4 số mã hóa, giới hạn 5 lần nhập sai/15 phút theo đơn. Kiểm thử tích hợp bằng `mvn test`; dữ liệu riêng trong H2 in-memory.
