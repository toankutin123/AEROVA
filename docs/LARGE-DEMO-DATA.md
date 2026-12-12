# Bộ dữ liệu kiểm thử du lịch Việt Nam lớn

Một file dữ liệu quan hệ: `backend/src/main/resources/demo/aerova-vietnam-large.json` (UTF-8). Bộ nạp Spring Boot đọc file này, mã hóa thông tin giấy tờ bằng khóa của ứng dụng và ghi vào database trong một transaction. File chỉ chứa dữ liệu giả định; ảnh địa danh là ảnh chụp thật. Không phải lịch khai thác, giá thương mại hay đánh giá của người thật.

## Cài bản cập nhật

**Cách nhanh trên Windows:** chạy `start-large-demo.bat` sau khi chép bản cập nhật. Script tự bật cờ cho lần chạy này, chờ seed xong, không sửa `.env`. Linux/macOS dùng `bash start-large-demo.sh`. Tài khoản và bảng kết quả mong đợi: `docs/LARGE-DEMO-TEST-CASES.md`.

Cách nạp thủ công vẫn dùng các bước sau:

1. Giải nén bản cập nhật. Chép nội dung thư mục `airline-project` vào project hiện tại, ghi đè các file cùng tên.
2. Giữ `.env` và database đang có. Thêm hoặc sửa đúng một dòng trong `.env`:

```dotenv
LARGE_DEMO_DATA=true
```

3. Tại thư mục có `docker-compose.yml`, chạy lệnh bạn đang dùng:

```shell
docker compose up -d --build --pull always
```

4. Theo dõi seed hoàn tất:

```shell
docker compose logs db-seed
```

Khi thấy “Hoàn tất bộ dữ liệu lớn”, mở `http://localhost:5173`. Seed lớn có thể làm lần khởi động này lâu hơn bình thường. Bộ nạp ghi marker `aerova-vietnam-large-v1` vào `app_settings`; lần khởi động sau tự bỏ qua, không nhân đôi. Bạn có thể đổi `LARGE_DEMO_DATA=false` sau lần nạp thành công.

Cờ chỉ được đưa vào dịch vụ `db-seed` chạy profile `docker,demo`. Backend thường không tự nạp bộ mẫu. Cấu hình mẫu giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081 và múi giờ Asia/Ho_Chi_Minh. Giữ cấu hình/API key hiện có; không cần sửa OpenRouter.

Nếu chỉ muốn nạp sau khi đã build, có thể chạy `docker compose run --rm -e LARGE_DEMO_DATA=true db-seed` rồi `docker compose up -d`.

## Quy mô

| Nhóm | Số lượng mới |
| --- | ---: |
| Chuyến bay | 88,480 |
| Sân bay | 14 |
| Tuyến có hướng đi/về | 56 |
| Booking V2 | 3,375 |
| Chặng đã đặt | 4,244 |
| Hành khách trong booking | 6,635 |
| Số vé riêng theo chặng/hành khách | 8,004 |
| Đánh giá chuyến bay | 3,050 |
| Combo mới | 42 |
| Đơn combo | 1,515 |
| Đánh giá combo | 1,025 |
| Hồ sơ tài xế | 18 |
| Chuyến xe | 1,602 |
| Đánh giá tài xế | 1,558 |
| Tài khoản | 418 |

Lịch bay: **01/04/2026–30/04/2027**, 13 tháng. Mỗi tuyến có 4 khung giờ mỗi ngày, khoảng sáng sớm, buổi sáng, chiều và tối; có chuyến qua nửa đêm. Có hạng phổ thông/thương gia và trạng thái đã bay, mở bán, chậm chuyến, hủy chuyến. Đây là các tuyến giả định phục vụ kiểm thử, gồm cả tuyến có thể không được khai thác thật.

Dữ liệu thanh toán và trải nghiệm phát sinh chủ yếu tháng 4–9/2026, có thêm hoạt động tới ngày 07/10/2026 và đơn đã đặt cho tương lai. Mốc hiện tại của bộ mẫu là 07/10/2026. Khách tăng dần theo tháng, nhu cầu theo tuyến thay đổi và có tiền hoàn để AI đọc được xu hướng từ sổ giao dịch, thay vì số tổng gán tay.

Chuyến có booking xác nhận được dựng đủ 120 ghế (18 thương gia, 102 phổ thông). Tổng ghế được dựng khi nạp là 303,360; các chuyến còn lại tạo sơ đồ ghế khi cần theo nghiệp vụ hiện có, để tránh nạp hơn 10 triệu ghế trống. `flight_seats` trong JSON chỉ ghi ghế đã mua; importer khôi phục đầy đủ sơ đồ.

## Tài khoản để kiểm tra

- Khách: **bulk001@aerova.demo / UserDemo123!**. Có lịch sử vé, combo, xe, chi tiêu và đơn sắp tới; một số chuyến đã đi chưa đánh giá để bạn tự thử viết nhận xét. PNR đã đi có thể dùng: **LG00003375**.
- Khách khác: `bulk002@aerova.demo` đến `bulk400@aerova.demo`, cùng mật khẩu **UserDemo123!**.
- Admin demo giữ nguyên: **admin@aerova.demo / AdminDemo123!**, nếu bạn chưa đổi mật khẩu tài khoản này.
- Tất cả tài xế mới: mật khẩu **DriverDemo123!**. Tài xế là tài khoản USER có hồ sơ riêng, đúng cơ chế role hiện có.

| Email tài xế | Khu vực | Nhóm | Số đánh giá | Trung bình /5 |
| --- | --- | --- | ---: | ---: |
| driver.han.low@aerova.demo | Hà Nội | Đánh giá thấp | 105 | 1.89 |
| driver.han.medium@aerova.demo | Hà Nội | Trung bình | 103 | 3.31 |
| driver.han.high@aerova.demo | Hà Nội | Đánh giá cao | 103 | 4.82 |
| driver.sgn.low@aerova.demo | TP. Hồ Chí Minh | Đánh giá thấp | 105 | 1.88 |
| driver.sgn.medium@aerova.demo | TP. Hồ Chí Minh | Trung bình | 103 | 3.31 |
| driver.sgn.high@aerova.demo | TP. Hồ Chí Minh | Đánh giá cao | 103 | 4.82 |
| driver.dad.low@aerova.demo | Đà Nẵng | Đánh giá thấp | 106 | 1.87 |
| driver.dad.medium@aerova.demo | Đà Nẵng | Trung bình | 103 | 3.31 |
| driver.dad.high@aerova.demo | Đà Nẵng | Đánh giá cao | 102 | 4.81 |
| driver.pqc.low@aerova.demo | Phú Quốc | Đánh giá thấp | 106 | 1.87 |
| driver.pqc.medium@aerova.demo | Phú Quốc | Trung bình | 103 | 3.31 |
| driver.pqc.high@aerova.demo | Phú Quốc | Đánh giá cao | 104 | 4.82 |
| driver.dli.low@aerova.demo | Đà Lạt | Đánh giá thấp | 107 | 1.86 |
| driver.dli.medium@aerova.demo | Đà Lạt | Trung bình | 101 | 3.31 |
| driver.dli.high@aerova.demo | Đà Lạt | Đánh giá cao | 102 | 4.81 |
| driver.han.new@aerova.demo | Hà Nội | Chưa đủ mẫu | 2 | 3.50 |
| driver.han.pending.17@aerova.demo | Hà Nội | Chờ duyệt | 0 | — |
| driver.han.pending.18@aerova.demo | Hà Nội | Chờ duyệt | 0 | — |

15 tài xế đã duyệt được chia đều Hà Nội, TP. Hồ Chí Minh, Đà Nẵng, Phú Quốc, Đà Lạt; mỗi vùng có đủ mức thấp/trung bình/cao. Có thêm một tài xế mới đã duyệt tại Hà Nội và hai hồ sơ chờ duyệt. Avatar/giấy tờ chỉ là PNG có nhãn DEMO, không dùng giấy tờ thật. Hồ sơ được mã hóa khi nạp; khách xem thông tin tài xế chỉ được thấy CCCD đã che.

Có **20 đơn xe đang mở**, 4 đơn mỗi vùng, ngày 09–12/10/2026. Tài xế đã duyệt bật sẵn sàng, xe MPV tối đa 6 khách. Đơn khớp vùng và loại xe; giá được tính theo km + phí sân bay + tùy chọn hành lý/ghế trẻ em. Không có đọc mã lên xe. Tài xế mới không có lịch tương lai bận, thuận tiện thử nhận đơn.

## Combo và ảnh

42 combo = 14 điểm đến × 3 phong cách cuối tuần/khám phá/nghỉ dài: Hà Nội, Sài Gòn, Đà Nẵng, Hội An, Huế, Nha Trang, Quy Nhơn, Phú Quốc, Đà Lạt, Cần Thơ, Hạ Long, Ninh Bình, Sa Pa, Phong Nha. Có khác biệt số đêm, ngân sách, số phòng, nâng phòng, đưa đón và giảm giá.

Sân bay cửa ngõ được ghi rõ: Hội An qua Đà Nẵng, Nha Trang qua Cam Ranh, Quy Nhơn qua Phù Cát, Hạ Long qua Vân Đồn, Sa Pa/Ninh Bình qua Nội Bài, Phong Nha qua Đồng Hới. Lịch trình ghi chặng đường bộ. Người ở Hà Nội cần chọn khởi hành từ SGN để xem các combo qua HAN, đúng bộ lọc tránh bay cùng điểm đi/đến.

Ảnh combo đều là JPEG; **không dùng SVG làm ảnh điểm đến mới**. Bổ sung 11 ảnh thật từ Wikimedia Commons, có tác giả, giấy phép và đường dẫn nguồn trong `frontend/public/holidays/vietnam/CREDITS.json`; trang chi tiết hiển thị credit cạnh ảnh. Đà Nẵng, Phú Quốc, Đà Lạt dùng ảnh chụp có sẵn của project. Ảnh minh họa điểm đến, không đại diện cho khách sạn hay dịch vụ đã ký hợp đồng. Các SVG trang trí/biểu tượng của giao diện được giữ nguyên.

## Kịch bản nên thử

1. Tìm vé HAN → CXR, HUI, UIH, VCA hoặc VDH ngày 17/10/2026; đổi ngày và lọc khung giờ/giá. Thử khứ hồi, thương gia, chọn ghế, thanh toán; kiểm tra mã vé từng hành khách/chặng.
2. Tìm combo `ha noi`, `Sa Pa`, `Hội An`, `Phong Nha`; đổi nơi khởi hành, ngân sách, số khách, phòng, nâng hạng, đưa đón. Vào chi tiết xem ảnh/lịch trình/đánh giá; đặt combo mới và thanh toán.
3. Đăng nhập bulk001 → lịch sử của tôi → chọn vé/combo đã đi chưa đánh giá → thêm nhận xét. Kiểm tra tổng số người đã đi, số đánh giá và điểm trên danh mục.
4. Đăng nhập driver.han.high → đơn phù hợp: có các đơn Hà Nội, không nhận đơn Đà Nẵng. Nhận đơn, xem tài khoản khách được gán tài xế và CCCD che; chuyển trạng thái theo luồng đang có.
5. Admin → hồ sơ tài xế → nút phân tích AI: so sánh LOW/MEDIUM/HIGH/NEW. Nhóm NEW chỉ có 2 đánh giá, không đủ mẫu kết luận.
6. Admin AI hỏi: “Tài xế bị đánh giá kém tháng 9”, “Tài xế có thu nhập cao nhất tháng 9”, “Tuyến bay nào bán chạy nhất tháng 9”, “Combo bán chạy tháng 9”, “Phân tích xu hướng kinh doanh từ tháng 4 tới tháng 9”, rồi “tháng 8 đi”.
7. Gửi “chào”, “cảm ơn”, câu hỏi kiến thức: AI tiếp tục trả lời bình thường, không tự kéo bảng dữ liệu.
8. Thử doanh thu trước/sau một thanh toán mới, hoàn tiền, xem thống kê theo kỳ. Thu nhập tài xế là tiền thu các chuyến hoàn thành trừ hoàn tiền, không phải lương/lợi nhuận thực.

## Tính toàn vẹn và tái tạo

- Bộ nạp chỉ INSERT trong không gian ID từ 10.000.001; dữ liệu trùng khóa/email gây rollback, không dùng upsert để sửa dữ liệu khách.
- Nạp có mutex và marker; concurrent startup không nhân đôi. Marker chỉ được ghi sau khi toàn bộ dữ liệu thành công. PostgreSQL sequence được nâng tới max(id), không hạ sequence đang cao hơn.
- Mọi đánh giá liên kết đúng tài khoản, đơn/chặng/tài xế đã đi; mỗi đơn chỉ có một đánh giá theo ràng buộc hiện có. Tiền thu/hoàn theo ngày và Asia/Ho_Chi_Minh.
- Ngoại lệ cập nhật duy nhất cho danh mục cũ: sáu ảnh SVG mặc định Hà Nội/Sài Gòn/Huế/Nha Trang/Quy Nhơn/Cần Thơ được đổi sang JPEG địa danh cùng vùng. Giữ giá/nội dung đã chỉnh, kiểm tra version; không đổi snapshot đơn đã mua.
- Không xóa volume/database. Không chứa `.env`, API key của bạn, khóa mã hóa hiện tại hoặc dữ liệu khách thật trong gói cập nhật.
- Không cần chạy SQL thủ công hoặc migration schema; dùng schema hiện có.

Muốn tạo bộ mẫu có mốc ngày khác trước lần nạp đầu, dùng Python 3:

```shell
python scripts/generate_large_demo.py --anchor 2026-11-01
```

Đã nạp rồi thì generator không tự thêm một bộ thứ hai: marker v1 vẫn chặn. Việc thay mốc nên thử trên database demo riêng. File manifest `database/large-demo-manifest.json` mô tả tổng số, tài khoản và vùng; `docs/LARGE-DEMO-VALIDATION.json` ghi kiểm thử bản phát hành.
