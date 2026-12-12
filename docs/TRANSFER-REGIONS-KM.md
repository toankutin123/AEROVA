# Cập nhật đưa đón: vùng hoạt động và giá theo km

## Nghiệp vụ

- Khách đặt xe → tìm tài xế cùng vùng → tài xế nhận → đang đến → đã đến → **Khách đã lên xe** → hoàn thành → khách thanh toán demo/đánh giá. Không tạo hoặc yêu cầu mã đón. Không cho bỏ qua trạng thái hoặc cập nhật đơn của tài xế khác. Giấy tờ vẫn được che, ví dụ `123***89`.
- Hồ sơ tài xế chọn một vùng: Hà Nội (`HAN`), TP. Hồ Chí Minh (`SGN`), Đà Nẵng (`DAD`), Phú Quốc (`PQC`), Đà Lạt – Liên Khương (`DLI`). Đây là vùng khai thác sân bay, không phải bộ dữ liệu ranh giới hành chính.
- Khách chọn vùng/sân bay và tuyến trong vùng ở cả hai chiều. Backend kiểm tra `pickupRegion`, `airport`, `routeId` thuộc cùng vùng. Tài xế chỉ thấy và nhận đơn có vùng đón khớp vùng đăng ký. Những điều kiện loại xe, số khách, hành lý, ghế trẻ em, bằng lái và lịch bận vẫn áp dụng.
- Đổi vùng hồ sơ cần admin duyệt lại; hồ sơ trở về PENDING và tắt nhận chuyến. Không cho sửa khi còn chuyến đang nhận.

## Giá theo km

`Tổng tiền = km × đơn giá loại xe + phụ phí sân bay + ghế trẻ em (nếu chọn) + phụ phí trên 4 vali lớn`.

| Xe | Đơn giá mặc định |
|---|---:|
| Sedan | 12.000 VNĐ/km |
| SUV | 15.000 VNĐ/km |
| MPV | 18.000 VNĐ/km |
| Van | 22.000 VNĐ/km |

Phụ phí giữ theo bảng giá hiện có: Nội Bài/Tân Sơn Nhất 100.000đ; Đà Nẵng 50.000đ; Phú Quốc/Liên Khương 80.000đ; ghế trẻ em 50.000đ; trên 4 vali lớn 100.000đ một lần. Admin chỉnh đơn giá/km và phụ phí ở trang quản lý đưa đón. Tiền làm tròn đến VNĐ, theo HALF_UP ở backend.

Ví dụ MPV, Cầu Giấy ↔ Nội Bài, 28,5 km, 2 vali, không ghế trẻ em: `28,5 × 18.000 + 100.000 = 613.000đ`. Cùng xe trên tuyến Hải Châu ↔ sân bay Đà Nẵng: `5 × 18.000 + 50.000 = 140.000đ`.

Backend lấy km từ danh mục tuyến và tự tính tiền; không tin `price` hoặc `distanceKm` do client gửi. Lưu km, đơn giá, từng phụ phí, tổng tiền và phiên bản giá vào đơn. Đổi bảng giá không đổi giá đơn đã đặt. Chỉnh đơn đang tìm tài xế sẽ tính lại theo tuyến và bảng giá hiện tại. Bảng giá cũ bị từ chối với 409 để khách tải lại và xem giá trước khi gửi.

Thanh toán lấy giá đã lưu, chỉ thực hiện khi chuyến hoàn thành; gọi lại thanh toán không thu lần thứ hai.

## Quãng đường và giới hạn

**19 tuyến có km mẫu để kiểm tra nghiệp vụ, không phải số km đo trực tiếp từ địa chỉ hoặc GPS.** Tên các khu vực như Cầu Giấy, Hoàn Kiếm, Quận 1 là nhãn vùng phục vụ. Dữ liệu nằm tại `backend/src/main/java/com/airline/service/transfer/TransferRoutes.java`. Giao diện ghi rõ nguồn tuyến mẫu; backend trả danh mục qua `/api/transfers/rates`. Khách cần chọn đúng vùng và nhập địa chỉ chi tiết thuộc tuyến; hiện chưa tự kiểm chứng vị trí của địa chỉ nhập tự do. Khi tích hợp bản đồ thật, cần geocode địa chỉ, xác minh vùng ở backend, tính đường đi bằng routing API rồi tạo báo giá trước khi đặt. Không dùng khoảng cách đường chim bay làm km đường bộ.

## Cập nhật project đã có database

1. Sao lưu DB và khóa `document.key`; giữ `.env`, tên Compose project và volume hiện tại.
2. Cập nhật `frontend/src` và `backend/src` từ bản ZIP, kèm các thư mục test/docs tương ứng. Dùng cấu trúc user/admin/shared của bản trước.
3. Tại thư mục có `docker-compose.yml`, chạy:

```bash
docker compose up -d --build --pull always
```

Giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081, timezone Asia/Ho_Chi_Minh. Không cần xóa volume hay seed lại.

`schema-postgres.sql` và `schema.sql` có các lệnh `ADD COLUMN IF NOT EXISTS`; Spring SQL init chạy lúc khởi động. Thêm `pickup_region`, `route_id`, `distance_km`, `fare_snapshot` vào đơn; thêm 4 cột đơn giá/km vào bảng giá. Không cập nhật lại giá, trạng thái hay dữ liệu thanh toán của đơn cũ. Đơn cũ chưa có km hiển thị giữ giá đã chốt; vùng đón dùng sân bay cũ. Các cột mã đón và giá cố định cũ được giữ để tương thích DB, không còn dùng để tính giá mới.

## Dữ liệu thử

- Khách: `user@aerova.demo` / `UserDemo123!`.
- Tài xế Hà Nội: `driver@aerova.demo` / `DriverDemo123!`; xe MPV.
- Tài xế Đà Nẵng chờ duyệt: `pending.driver@aerova.demo` / `DriverDemo123!`. Admin duyệt rồi tài xế bật sẵn sàng.
- Admin: `admin@aerova.demo` / `AdminDemo123!`.

Đặt cùng ngày tương lai hai đơn Hà Nội và Đà Nẵng, xe MPV: tài xế Hà Nội chỉ thấy đơn Hà Nội. Hoàn thành đơn, thử sửa giá admin rồi thanh toán để kiểm tra tiền đã chốt. Tài khoản chỉ được seed ở profile demo; mật khẩu đã đổi thì không bị reset.

## Kết quả kiểm tra bản này

- Backend: `mvn test`, **62/62 đạt**, trong đó 14 test đưa đón. Kiểm tra nhận đơn khác vùng ở cả hai chiều, sửa vùng cần duyệt lại, không tin km/giá từ client, giữ chi tiết giá của đơn, không thanh toán trước hoàn thành, thanh toán lặp không ghi nhận hai lần và tương thích đơn cũ.
- Frontend: build thành công; 16/16 test hiện có đạt. Vite vẫn báo bundle lớn, không phải lỗi build.
- Trình duyệt: đặt MPV Cầu Giấy 28,5 km giá 613.000đ; chuyển sang TP.HCM làm trống tuyến/địa chỉ cũ; giá tuyến Quận 1 đúng 244.000đ; nhận xe và hoàn thành không nhập mã; admin đổi MPV lên 19.000đ/km rồi thanh toán đơn cũ vẫn 613.000đ; kiểm tra form vùng tài xế và giao diện 390px. Không có lỗi JavaScript chưa xử lý.
- Kiểm thử backend dùng Java 17 với `-Djava.version=17`, H2; cấu hình project/Docker giữ Java 21. Chưa chạy Docker/PostgreSQL thực tế trong môi trường kiểm tra này.
