# Kết quả kiểm tra bản PostgreSQL Docker

Ngày xác minh: 23/09/2026 theo giờ Việt Nam.

## Đã thực thi

- Docker Compose 2.40.3: `config --quiet` thành công; xác nhận 5 service postgres/db-seed/backend/frontend/adminer, đường dẫn mount/build hợp lệ.
- Build backend thành công; build frontend production bằng `npm ci` + `npm run build` thành công.
- Backend: 49/49 test đạt trên H2; frontend: 16/16 test đạt.
- SQL PostgreSQL: thực thi schema, static SQL và views trên database trống bằng PostgreSQL engine của PGlite.
- Chạy Java Spring Boot seed qua PostgreSQL JDBC 42.7.7; seed hai lần, số hàng từng bảng hoàn toàn giữ nguyên.
- Chạy `database/verify.sql` sau seed và sau thao tác đặt vé/hoàn tiền: đạt.
- Khởi động backend lại với profile docker, dùng đúng khóa đã tạo; đăng nhập admin/user/driver thành công, giải mã được hồ sơ tài xế.
- HTTP/API: lấy 30 combo công khai, dashboard tài xế theo tháng, analytics admin, đọc vé khứ hồi seed, cập nhật kế hoạch không tạo thêm bản trùng, đọc 120 ghế, giữ ghế, lặp request không thêm đơn, thanh toán demo, hoàn tiền và nhả ghế, danh sách điều hành chuyến bay.
- Thời gian trả API parse được bằng ISO 8601 có offset; số tiền đối chiếu được với dữ liệu thanh toán.

| Nhóm backend | Tests | Failures | Errors |
|---|---:|---:|---:|
| AuthFlowTest | 5 | 0 | 0 |
| BookingV2FlowTest | 8 | 0 | 0 |
| CommerceFlowTest | 8 | 0 | 0 |
| FlightOpsFlowTest | 11 | 0 | 0 |
| RoleFlowTest | 8 | 0 | 0 |
| TransferFlowTest | 9 | 0 | 0 |

## Phạm vi môi trường kiểm thử

Môi trường thực thi không có Docker Engine nên **chưa build/chạy các container và chưa chạy PostgreSQL 16 native end-to-end**. Kiểm tra SQL/API dùng **PostgreSQL 18.3 (PGlite 0.5.8, WebAssembly)** qua giao thức PostgreSQL. Test này kiểm chứng câu lệnh, dữ liệu và driver; không thay thế kiểm thử image, Docker volumes/network, hoặc khóa đa kết nối của PostgreSQL 16 thực tế. Bộ H2 có kiểm thử tranh chấp ghế/nhận chuyến nhưng không đại diện cho kiểm thử cạnh tranh trên PostgreSQL 16.

Runtime kiểm tra có Java 17 nên Maven dùng `-Djava.version=17` trong lần chạy kiểm tra. `pom.xml` và Dockerfile bàn giao vẫn dùng **Java 21** theo dự án. Docker image và toàn bộ stack cần chạy lại bằng lệnh trong DOCKER-SETUP.md trên máy có Docker Desktop. Không có thao tác cài DB hoặc chạy Docker trên máy người dùng từ phiên này.

Frontend build còn cảnh báo chunk Three.js/giao diện lớn hơn 500 kB có sẵn; build vẫn thành công.

## Đối chiếu database mới

Xem `seed-counts.json` để có số hàng của toàn bộ 24 bảng ngay sau seed (trước các thao tác kiểm thử làm phát sinh thêm đơn/hoàn tiền). Có 496 thông báo và 138 bản ghi nhật ký tài xế trong lần kiểm tra này. Các số liệu phụ thuộc bộ seed hiện tại; người dùng thao tác tiếp thì số bản ghi sẽ tăng.

Các tài liệu/ảnh test cũ trong docs/ là lịch sử của dự án, không được dùng để khẳng định PostgreSQL Docker đã chạy ở lần này.
