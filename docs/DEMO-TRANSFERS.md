# AEROVA — kiểm tra luồng đưa đón sân bay

## Chạy bản mẫu

Giải nén toàn bộ ZIP vào thư mục riêng, chạy `start-demo.bat`, rồi mở http://localhost:5173/login. Cần Node.js 22.12+ hoặc 24, JDK 21 và Maven 3.9+. Hai terminal backend/frontend phải chạy xong; dùng cùng hostname `localhost`.

Trên macOS/Linux, chạy hai terminal:

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

```bash
cd frontend
npm ci
npm run dev
```

Đây là dữ liệu giả để thử logic. Không gọi điện tới số mẫu, không dùng giấy tờ mẫu để xác minh danh tính thật. Tài khoản demo chỉ được tạo khi bật profile `demo`.

## Tài khoản

| Email | Mật khẩu ban đầu | Dùng để kiểm tra |
|---|---|---|
| admin@aerova.demo | AdminDemo123! | Duyệt hồ sơ, quản lý chuyến, bảng giá và tài khoản |
| user@aerova.demo | UserDemo123! | Lưu Thế Toàn — đặt xe, xem tài xế, nhận thông báo trạng thái |
| anh@aerova.demo | UserDemo123! | Minh Anh — khách thứ hai để thử quyền riêng tư hoặc đăng ký tài xế mới |
| driver@aerova.demo | DriverDemo123! | Nguyễn Văn An — đã duyệt, sẵn sàng tại HAN |
| driver2@aerova.demo | DriverDemo123! | Lê Thanh Bình — đã duyệt, sẵn sàng tại HAN; thử nhận trùng đơn |
| pending.driver@aerova.demo | DriverDemo123! | Trần Hải Nam — chờ duyệt tại DAD |
| needs.driver@aerova.demo | DriverDemo123! | Phạm Hữu Phúc — cần bổ sung tại SGN |
| suspended.driver@aerova.demo | DriverDemo123! | Vũ Quang Minh — bị tạm khóa nhận chuyến; vẫn đăng nhập được |
| locked@aerova.demo | UserDemo123! | Tài khoản bị khóa toàn bộ — không đăng nhập được |

Tài xế là tài khoản USER có hồ sơ được duyệt, vẫn sử dụng được chức năng khách hàng. Đăng ký công khai không thể tự cấp ADMIN hoặc tự duyệt tài xế.

Dùng **ba hồ sơ trình duyệt riêng**, ví dụ Chrome thường cho admin, Chrome ẩn danh cho khách, Edge cho tài xế. Các tab trong cùng hồ sơ chia sẻ cookie nên không đăng nhập ba tài khoản độc lập được.

## Dữ liệu xe và tài xế

Tất cả xe mẫu là MPV, tối đa **6 khách, không tính ghế tài xế**, 6 vali lớn, có ghế trẻ em; ngày sinh mẫu 15/05/1990, bằng lái mẫu còn hạn 3 năm từ lần tạo dữ liệu.

| Tài xế | Điện thoại giả | Xe / màu | Biển số giả | Sân bay | CCCD khách nhìn thấy |
|---|---|---|---|---|---|
| Nguyễn Văn An | 0901112233 | Toyota Innova Cross / Trắng | 30A-123.45 | HAN | 123***89 |
| Lê Thanh Bình | 0902223344 | Kia Carens / Xanh | 30K-456.78 | HAN | 234***78 |
| Trần Hải Nam | 0905556677 | Mitsubishi Xpander / Đen | 43A-678.90 | DAD | 098***89 |
| Phạm Hữu Phúc | 0903334455 | Suzuki XL7 / Bạc | 51K-345.67 | SGN | 345***67 |
| Vũ Quang Minh | 0904445566 | Toyota Veloz / Đỏ | 30H-234.56 | HAN | 456***56 |

CCCD đầy đủ và ảnh giấy tờ chỉ xem được trong hồ sơ của chính tài xế hoặc trang quản trị. Các ảnh có nhãn DEMO, không mô phỏng giấy tờ thật.

## 9 chuyến có sẵn

`D` là ngày chạy demo lần đầu, theo giờ Việt Nam. Mã đơn tự tăng nên hãy tìm theo lịch, khách và trạng thái thay vì cố định số #1.

| Khách | Lịch đón | Sân bay | Trạng thái / tài xế | Mục đích |
|---|---|---|---|---|
| Toàn | D+5, 08:00 | HAN | Đang tìm tài xế | An/Bình có thể nhận |
| Toàn | D+6, 14:30 | HAN | Đã nhận / An | Xem thông tin tài xế đã che CCCD |
| Toàn | D−1, 09:00 | HAN | Hoàn thành / An | Xem lịch sử |
| Minh Anh | D+7, 09:00 | HAN | Đang đến / An | Thử chuyển sang đã đến |
| Toàn | D+8, 10:00 | HAN | Đã đến / Bình | Bấm Khách đã lên xe, không cần mã |
| Minh Anh | D+9, 10:00 | HAN | Đang thực hiện / Bình | Thử hoàn thành chuyến |
| Toàn | D+4, 16:00 | HAN | Đã hủy | Kiểm tra trạng thái kết thúc |
| Toàn | D+10, 11:00 | HAN | Đã nhận / Minh bị tạm khóa | Admin lọc “Cần xử lý”, mở lại để đổi xe |
| Toàn | D+6, 08:00 | DAD | Đang tìm tài xế | Duyệt Nam và bật sẵn sàng để nhận |

Không tạo, hiển thị hoặc yêu cầu mã đón khách. Tài xế đã nhận đơn xác nhận **Khách đã lên xe** sau bước **Thông báo đã đến**.

## Luồng kiểm tra chính

1. **Khách:** mở menu tên tài khoản → **Đặt xe sân bay**. Chọn Hà Nội / Nội Bài, tuyến Cầu Giấy (28,5 km), MPV, ngày D+12, 08:00, 3 khách, 2 vali lớn, không ghế trẻ em. Điểm đón `99 Duy Tân, Cầu Giấy, Hà Nội`; điểm trả `Nhà ga T2, Sân bay Nội Bài`; điện thoại mẫu `0901234567`. Giá mẫu 613.000₫ = 28,5 × 18.000₫/km + 100.000₫ phụ phí sân bay.
2. Gửi yêu cầu: trạng thái **Đang tìm tài xế**. Mở chi tiết, có thể **Sửa yêu cầu** khi chưa có tài xế.
3. **An:** vào **Khu vực tài xế**, bật sẵn sàng nếu đang nghỉ. Danh sách mở chỉ có khu vực, lịch đón, số khách/hành lý và giá; chưa có địa chỉ cụ thể hay số điện thoại.
4. Bấm **Nhận chuyến**. Địa chỉ và số điện thoại mở cho An. Khách nhận thông báo **Đăng ký xe đưa đón thành công**, thấy tên, ảnh mẫu, điện thoại, biển số, dòng/màu xe và CCCD `123***89`.
5. Tài xế lần lượt **Bắt đầu đến điểm đón → Thông báo đã đến → Khách đã lên xe**. Xác nhận trong hộp thoại, không nhập mã. Chuyến chuyển sang **Đang thực hiện**; bấm **Hoàn thành chuyến** để kết thúc.
6. Trang khách, danh sách chuyến và thông báo tự làm mới mỗi 15 giây khi tab đang hiển thị; có thể tải lại ngay khi muốn kiểm tra.

## Luồng duyệt tài xế

1. Đăng nhập `pending.driver@aerova.demo`: hồ sơ chờ duyệt, chưa thể bật sẵn sàng hoặc nhận đơn.
2. Admin → **Hồ sơ tài xế** → Nam → **Kiểm tra hồ sơ**. Xem điện thoại, CCCD, bằng lái, ngày sinh, biển số, chỗ ngồi, hành lý, ảnh giấy tờ.
3. Chọn **Yêu cầu bổ sung** và lý do. Nam nhận phản hồi, sửa và gửi lại. Có thể dùng `needs.driver@aerova.demo` để thử ngay trạng thái này.
4. Admin chọn **Duyệt hồ sơ**, đánh dấu đã liên hệ điện thoại và đối chiếu tài liệu, xác nhận. Đây là xác nhận thao tác thủ công; hệ thống không tự gọi điện hoặc xác minh giấy tờ với cơ quan nhà nước.
5. Nam vào khu vực tài xế, bật **Sẵn sàng nhận chuyến**. Đơn DAD có sẵn sẽ xuất hiện.
6. Thử **Tạm khóa quyền nhận chuyến**: tài xế vẫn đăng nhập được nhưng không nhận/cập nhật chuyến. Admin xử lý các chuyến đang giữ tại **Chuyến đưa đón → Cần xử lý**.

Muốn đăng ký mới: dùng Minh Anh hoặc tự đăng ký USER, mở **Đăng ký làm tài xế**, điền đủ các trường và tải 6 ảnh PNG/JPEG dưới 1,5 MB/ảnh. Có thể dùng ảnh có nhãn DEMO trong `docs/demo-uploads/` cho bài kiểm tra. Hệ thống kiểm tra dữ liệu ảnh thật; đổi đuôi file văn bản sang `.png` sẽ bị từ chối.

## Các nhánh cần thử

| Thao tác | Kết quả |
|---|---|
| Hai tài xế bấm nhận cùng một đơn | Chỉ một người nhận thành công; người còn lại nhận thông báo xung đột |
| Một tài xế nhận hai đơn cách nhau dưới 3 giờ | Đơn thứ hai bị chặn; danh sách phù hợp cũng lọc lịch bận |
| Đơn sai sân bay/loại xe, vượt số khách/vali hoặc cần ghế trẻ em mà xe không có | Không hiển thị là đơn phù hợp, API cũng chặn |
| Chưa duyệt, tạm khóa, khóa tài khoản hoặc bằng lái hết hạn | Không thể nhận chuyến |
| Khách khác mở URL đơn của Toàn | Không thấy dữ liệu đơn; API trả 404 |
| Khách hủy khi đang chờ hoặc đã có tài xế | Đơn hủy và thông báo cho tài xế nếu có |
| Tài xế báo không thể thực hiện trước khi đón | Gỡ tài xế, mở lại đơn trong cùng vùng, thông báo khách chưa có xe thay thế |
| Đã quá giờ đón | Không thể nhận/mở lại đơn; admin có thể hủy, khách đặt lịch mới |
| Tài xế Hà Nội nhận đơn Đà Nẵng, kể cả gọi API trực tiếp | Không xuất hiện trong danh sách; API nhận đơn cũng từ chối |
| Tài xế sửa hồ sơ đã duyệt | Nếu còn chuyến đang nhận thì bị chặn; nếu không, gửi lại để duyệt, tắt sẵn sàng |
| Hai admin duyệt cùng phiên bản hồ sơ | Lần ghi cũ bị chặn, phải mở lại hồ sơ |
| Admin sửa bảng giá | Đơn cũ giữ giá; form dùng bảng giá cũ phải tải lại trước khi gửi |

## Dữ liệu và giới hạn

DB demo là `backend/data/aerova-demo.mv.db`; DB thường là `backend/data/aerova.mv.db`. Seeder chỉ bổ sung bộ đưa đón một lần, không đặt lại tài khoản hoặc thay đổi cũ. Có thể mở bản này bằng DB demo phiên bản trước; tài khoản và kế hoạch cũ được giữ. Nếu tài khoản demo đã đổi mật khẩu thì dùng mật khẩu đã đổi.

Muốn reset: dừng backend, **đổi tên** DB demo để giữ bản sao rồi khởi động lại. Không sửa/xóa file DB khi đang chạy. Nếu dữ liệu mẫu đã quá ngày đón, sửa đơn đang chờ sang ngày tương lai hoặc tạo lại DB demo như trên.

Giấy tờ được mã hóa AES-GCM. Các cột mã đón cũ giữ lại để tương thích dữ liệu, không còn sử dụng trong nghiệp vụ. Khi chưa đặt `DOCUMENT_SECRET` (ít nhất 32 ký tự), backend tạo khóa ngẫu nhiên tại `backend/data/document.key`. **Sao lưu DB cùng khóa; không xóa/đổi khóa khi giữ DB cũ.** Có thể đặt `DOCUMENT_KEY_FILE` để chọn vị trí khác. ZIP không chứa DB hay khóa. Mật khẩu dùng PBKDF2, cookie HttpOnly, CSRF bật, quyền thực thi tại server.

Giá tính theo km của 19 tuyến mẫu do backend quản lý, chưa tích hợp API đo quãng đường thực. Đã có thanh toán demo sau hoàn thành; chưa có thanh toán thật, GPS trực tiếp, SMS/Zalo, kiểm tra giấy tờ tự động hoặc điều phối tự động. Thông báo nằm trong ứng dụng, cập nhật theo chu kỳ; mở bản đồ là liên kết Google Maps sau khi có địa chỉ. Combo Holidays có tùy chọn đưa đón trong kế hoạch tham khảo; tùy chọn đó chưa tự tạo đơn đưa đón sân bay.

## Phân vùng và bảng giá theo km

Xem chi tiết bản cập nhật, công thức giá và cách cập nhật database tại [TRANSFER-REGIONS-KM.md](TRANSFER-REGIONS-KM.md). Vùng tài xế gồm Hà Nội, TP. Hồ Chí Minh, Đà Nẵng, Phú Quốc, Đà Lạt – Liên Khương. Hồ sơ chọn một vùng, đổi vùng cần gửi lại để admin duyệt và chỉ được sửa khi đã xử lý hết chuyến đang nhận.
