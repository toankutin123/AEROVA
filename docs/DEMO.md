# Dữ liệu demo và kịch bản thực hành

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [docs/DEMO-ROLES.md](#source-docs-demo-roles-md)
- [docs/DEMO-TRANSFERS.md](#source-docs-demo-transfers-md)
- [docs/LARGE-DEMO-DATA.md](#source-docs-large-demo-data-md)
- [docs/LARGE-DEMO-TEST-CASES.md](#source-docs-large-demo-test-cases-md)
- [docs/DEMO-COMBOS-15.md](#source-docs-demo-combos-15-md)
- [docs/NEW-DESTINATIONS.md](#source-docs-new-destinations-md)
- [docs/demo-uploads/README.md](#source-docs-demo-uploads-readme-md)


---

<a id="source-docs-demo-roles-md"></a>

## docs/DEMO-ROLES.md

### AEROVA — thử luồng ADMIN / USER

#### Chạy nhanh trên Windows

1. Giải nén toàn bộ ZIP mới vào một thư mục riêng. Cần Node.js 22.12+ (hoặc 24), JDK 21 và Maven 3.9+ trong PATH.
2. Dừng backend/frontend cũ nếu đang chiếm cổng 8080/5173.
3. Chạy `start-demo.bat` ở thư mục `airline-project`. Chờ backend báo `Started AirlineApplication` và Vite hiển thị địa chỉ.
4. Mở http://localhost:5173/login.

Chạy thủ công bằng hai terminal:

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

```powershell
cd frontend
npm ci
npm run dev
```

`start-demo.bat` chỉ tự cài npm khi chưa có node_modules; sau khi thay package-lock.json, chạy `npm ci` lại. Frontend cần backend để lấy danh sách Holidays. Nếu backend chưa chạy, trang báo lỗi và có nút thử lại; không tự đưa combo đã ẩn trở lại bằng dữ liệu frontend cũ.

#### Tài khoản mẫu

| Email | Mật khẩu ban đầu | Quyền / trạng thái |
|---|---|---|
| admin@aerova.demo | AdminDemo123! | ADMIN, hoạt động |
| user@aerova.demo | UserDemo123! | USER, Lưu Thế Toàn |
| anh@aerova.demo | UserDemo123! | USER, Minh Anh |
| locked@aerova.demo | UserDemo123! | USER, đã khóa |

Đây là tài khoản giả lập chỉ được tạo khi bật profile `demo`. Mật khẩu lưu bằng PBKDF2, không lưu dạng rõ trong DB. Profile `dev` hoặc mặc định không tạo tài khoản demo.

Demo dùng DB riêng `backend/data/aerova-demo.mv.db`; chế độ thông thường dùng `backend/data/aerova.mv.db`. Không ghi đè tài khoản hiện có trong DB thông thường. Lần đầu demo tạo 9 tài khoản (gồm 5 tài xế; xem [DEMO-TRANSFERS.md](DEMO.md#source-docs-demo-transfers-md)), 3 combo đang hiển thị, 1 combo nháp `danang-draft` và 2 kế hoạch: Đà Nẵng của Toàn, Phú Quốc của Minh Anh.

Các thay đổi vẫn còn khi khởi động lại. Seeder chỉ chạy một lần, không đặt lại mật khẩu, quyền hoặc giá đã sửa. Muốn thử lại từ đầu: dừng backend demo, đổi tên `aerova-demo.mv.db` thành một bản sao dự phòng, rồi chạy `start-demo.bat`. Không đổi tên/xóa DB khi backend đang mở. Ngày kế hoạch mẫu được tạo theo ngày chạy lần đầu; nếu giữ DB quá lâu, hãy mở combo và chọn ngày mới.

#### Kịch bản kiểm tra thủ công

Dùng cửa sổ thường cho admin và cửa sổ ẩn danh cho USER để giữ hai phiên độc lập. Dùng hai tab trong cùng cửa sổ sẽ chia sẻ cookie đăng nhập.

| Bước | Thao tác | Kết quả mong đợi |
|---|---|---|
| 1 | Chưa đăng nhập, mở `/admin` | Chuyển tới đăng nhập. |
| 2 | Đăng nhập admin mẫu | Vào `/admin`; tổng quan có 9 tài khoản, 3/4 combo hiển thị, 2 kế hoạch, 1 tài khoản bị khóa. |
| 3 | Mở Người dùng, tìm `locked@` | Chỉ còn tài khoản bị khóa. |
| 4 | Đăng nhập USER trong cửa sổ ẩn danh | Vào `/account`, thấy hồ sơ cá nhân. |
| 5 | USER mở `/admin` | Trang báo không đủ quyền; API `/api/admin/users` trả 403. |
| 6 | USER mở Kỳ nghỉ đã lưu | Chỉ thấy kế hoạch Đà Nẵng, không thấy kế hoạch của Minh Anh. |
| 7 | USER sửa tên/điện thoại rồi tải lại | Dữ liệu mới vẫn còn; email và vai trò không chỉnh được. |
| 8 | Admin đổi giá phòng Đà Nẵng thành 1.790.000₫ và lưu | Mở lại Holidays có giá mới. Chọn ngày thứ Hai, HAN, 2 người, 1 phòng tiêu chuẩn, không đưa đón: tổng 7.180.000₫. |
| 9 | USER chọn Xem kế hoạch → Lưu vào tài khoản | Backend tự tính giá; kế hoạch Đà Nẵng được cập nhật, không tạo bản trùng cho cùng combo. |
| 10 | Admin chuyển Đà Nẵng sang Ẩn / Bản nháp | Danh sách và URL công khai không còn truy cập combo; bản kế hoạch cũ vẫn giữ giá tại lúc lưu và báo combo ngừng hiển thị. |
| 11 | Admin mở lại combo | Tải lại Holidays hoặc quay lại cửa sổ sẽ lấy dữ liệu hiện tại. |
| 12 | Admin tạo combo mã `danang-test`, điền đủ thông tin, để ẩn rồi lưu | Có trong quản trị; chưa xuất hiện công khai. Mở lại và chọn Hiển thị để công bố. |
| 13 | Admin khóa `user@aerova.demo` khi USER đang đăng nhập | Yêu cầu API kế tiếp của USER bị từ chối; vào trang tài khoản lại phải đăng nhập. Đúng mật khẩu vẫn báo bị khóa. |
| 14 | Admin mở khóa USER | Đăng nhập lại thành công. |
| 15 | Admin đổi USER sang ADMIN | Phiên cũ hết hiệu lực. Đăng nhập lại vào dashboard admin. Hạ lại USER bằng admin gốc rồi đăng nhập lại: không còn quyền admin. |
| 16 | Admin quản lý tài khoản của chính mình | Không được tự khóa/hạ quyền. Backend cũng chặn; luôn giữ ít nhất một admin hoạt động. |
| 17 | USER đổi mật khẩu với mật khẩu hiện tại sai | Báo lỗi, mật khẩu không đổi. Nhập đúng và xác nhận: đăng xuất các phiên cũ; dùng mật khẩu mới để đăng nhập. |
| 18 | USER bỏ lưu một kế hoạch | Kế hoạch biến mất khỏi tài khoản của người đó; không ảnh hưởng tài khoản khác. |
| 19 | Hai cửa sổ admin mở cùng một combo; cửa sổ 1 lưu rồi cửa sổ 2 lưu | Cửa sổ 2 báo nội dung đã thay đổi, yêu cầu tải lại; không ghi đè âm thầm. |
| 20 | Đăng ký tài khoản mới | Luôn là USER, chưa có kế hoạch. |

#### Quy tắc và phạm vi

- Dashboard thống kê từ DB: tài khoản, combo, kế hoạch. Chưa thống kê doanh thu vì chưa có thanh toán.
- Combo có mã cố định; dùng ẩn thay vì xóa để không phá kế hoạch đã lưu. Tạo/sửa hỗ trợ nội dung, giá, ảnh trong bộ ảnh có sẵn, thẻ phong cách, số đêm và lịch trình từng ngày. Ảnh chưa có tính năng upload.
- Giá giảm áp dụng một lần mỗi gói; phòng nâng hạng tính theo phòng × đêm; đưa đón theo xe tối đa 3 người; thứ Sáu/thứ Bảy cộng 250.000₫/khách. Mức giảm nhỏ hơn giá gói thấp nhất để tổng giá luôn dương.
- Lưu kế hoạch là thao tác cá nhân, chưa đặt vé/phòng hoặc thanh toán. Backend bỏ qua `userId`, `role`, `total` do client tự thêm vào các yêu cầu cá nhân và lấy người dùng từ phiên.
- Thay đổi role/khóa tài khoản tăng phiên bản phiên, có hiệu lực trên yêu cầu tiếp theo. Không có WebSocket để đẩy trạng thái vào trang đang đứng yên.
- Kế hoạch lưu giá tại thời điểm lưu. Mở lại combo dùng giá hiện tại; bấm lưu lại để cập nhật giá. Bộ lọc và giá phía frontend là trải nghiệm tham khảo; giá bản lưu luôn do backend tính lại.
- `/my-trips` có trạng thái chưa có đơn đặt thật; không biến kế hoạch mẫu thành vé đã xác nhận. Đưa đón và thông báo có tại `/transfers` và `/notifications`; chưa có đơn vé máy bay, thanh toán hay mã khuyến mại riêng.
- Cookie HttpOnly/SameSite và CSRF được giữ; quyền được kiểm tra ở backend. Form đăng ký không nhận quyền ADMIN.

#### Kiểm thử tự động

```powershell
cd backend
mvn test
```

`AuthFlowTest`: đăng ký, phiên, đăng nhập/đăng xuất và reset mật khẩu.
`RoleFlowTest`: tài khoản demo, phân quyền, khóa/mở, nâng/hạ quyền, tự bảo vệ admin, tạo/sửa/ẩn combo, xung đột phiên bản, giá tính trên server, quyền sở hữu kế hoạch, hồ sơ và đổi mật khẩu.

```powershell
cd frontend
npm run build
node --test tests/holidays.test.mjs tests/weather.test.mjs
```

Backend test chạy H2 in-memory riêng, không sửa DB demo hoặc DB cá nhân.

---

<a id="source-docs-demo-transfers-md"></a>

## docs/DEMO-TRANSFERS.md

### AEROVA — kiểm tra luồng đưa đón sân bay

#### Chạy bản mẫu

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

#### Tài khoản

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

#### Dữ liệu xe và tài xế

Tất cả xe mẫu là MPV, tối đa **6 khách, không tính ghế tài xế**, 6 vali lớn, có ghế trẻ em; ngày sinh mẫu 15/05/1990, bằng lái mẫu còn hạn 3 năm từ lần tạo dữ liệu.

| Tài xế | Điện thoại giả | Xe / màu | Biển số giả | Sân bay | CCCD khách nhìn thấy |
|---|---|---|---|---|---|
| Nguyễn Văn An | 0901112233 | Toyota Innova Cross / Trắng | 30A-123.45 | HAN | 123***89 |
| Lê Thanh Bình | 0902223344 | Kia Carens / Xanh | 30K-456.78 | HAN | 234***78 |
| Trần Hải Nam | 0905556677 | Mitsubishi Xpander / Đen | 43A-678.90 | DAD | 098***89 |
| Phạm Hữu Phúc | 0903334455 | Suzuki XL7 / Bạc | 51K-345.67 | SGN | 345***67 |
| Vũ Quang Minh | 0904445566 | Toyota Veloz / Đỏ | 30H-234.56 | HAN | 456***56 |

CCCD đầy đủ và ảnh giấy tờ chỉ xem được trong hồ sơ của chính tài xế hoặc trang quản trị. Các ảnh có nhãn DEMO, không mô phỏng giấy tờ thật.

#### 9 chuyến có sẵn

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

#### Luồng kiểm tra chính

1. **Khách:** mở menu tên tài khoản → **Đặt xe sân bay**. Chọn Hà Nội / Nội Bài, tuyến Cầu Giấy (28,5 km), MPV, ngày D+12, 08:00, 3 khách, 2 vali lớn, không ghế trẻ em. Điểm đón `99 Duy Tân, Cầu Giấy, Hà Nội`; điểm trả `Nhà ga T2, Sân bay Nội Bài`; điện thoại mẫu `0901234567`. Giá mẫu 613.000₫ = 28,5 × 18.000₫/km + 100.000₫ phụ phí sân bay.
2. Gửi yêu cầu: trạng thái **Đang tìm tài xế**. Mở chi tiết, có thể **Sửa yêu cầu** khi chưa có tài xế.
3. **An:** vào **Khu vực tài xế**, bật sẵn sàng nếu đang nghỉ. Danh sách mở chỉ có khu vực, lịch đón, số khách/hành lý và giá; chưa có địa chỉ cụ thể hay số điện thoại.
4. Bấm **Nhận chuyến**. Địa chỉ và số điện thoại mở cho An. Khách nhận thông báo **Đăng ký xe đưa đón thành công**, thấy tên, ảnh mẫu, điện thoại, biển số, dòng/màu xe và CCCD `123***89`.
5. Tài xế lần lượt **Bắt đầu đến điểm đón → Thông báo đã đến → Khách đã lên xe**. Xác nhận trong hộp thoại, không nhập mã. Chuyến chuyển sang **Đang thực hiện**; bấm **Hoàn thành chuyến** để kết thúc.
6. Trang khách, danh sách chuyến và thông báo tự làm mới mỗi 15 giây khi tab đang hiển thị; có thể tải lại ngay khi muốn kiểm tra.

#### Luồng duyệt tài xế

1. Đăng nhập `pending.driver@aerova.demo`: hồ sơ chờ duyệt, chưa thể bật sẵn sàng hoặc nhận đơn.
2. Admin → **Hồ sơ tài xế** → Nam → **Kiểm tra hồ sơ**. Xem điện thoại, CCCD, bằng lái, ngày sinh, biển số, chỗ ngồi, hành lý, ảnh giấy tờ.
3. Chọn **Yêu cầu bổ sung** và lý do. Nam nhận phản hồi, sửa và gửi lại. Có thể dùng `needs.driver@aerova.demo` để thử ngay trạng thái này.
4. Admin chọn **Duyệt hồ sơ**, đánh dấu đã liên hệ điện thoại và đối chiếu tài liệu, xác nhận. Đây là xác nhận thao tác thủ công; hệ thống không tự gọi điện hoặc xác minh giấy tờ với cơ quan nhà nước.
5. Nam vào khu vực tài xế, bật **Sẵn sàng nhận chuyến**. Đơn DAD có sẵn sẽ xuất hiện.
6. Thử **Tạm khóa quyền nhận chuyến**: tài xế vẫn đăng nhập được nhưng không nhận/cập nhật chuyến. Admin xử lý các chuyến đang giữ tại **Chuyến đưa đón → Cần xử lý**.

Muốn đăng ký mới: dùng Minh Anh hoặc tự đăng ký USER, mở **Đăng ký làm tài xế**, điền đủ các trường và tải 6 ảnh PNG/JPEG dưới 1,5 MB/ảnh. Có thể dùng ảnh có nhãn DEMO trong `docs/demo-uploads/` cho bài kiểm tra. Hệ thống kiểm tra dữ liệu ảnh thật; đổi đuôi file văn bản sang `.png` sẽ bị từ chối.

#### Các nhánh cần thử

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

#### Dữ liệu và giới hạn

DB demo là `backend/data/aerova-demo.mv.db`; DB thường là `backend/data/aerova.mv.db`. Seeder chỉ bổ sung bộ đưa đón một lần, không đặt lại tài khoản hoặc thay đổi cũ. Có thể mở bản này bằng DB demo phiên bản trước; tài khoản và kế hoạch cũ được giữ. Nếu tài khoản demo đã đổi mật khẩu thì dùng mật khẩu đã đổi.

Muốn reset: dừng backend, **đổi tên** DB demo để giữ bản sao rồi khởi động lại. Không sửa/xóa file DB khi đang chạy. Nếu dữ liệu mẫu đã quá ngày đón, sửa đơn đang chờ sang ngày tương lai hoặc tạo lại DB demo như trên.

Giấy tờ được mã hóa AES-GCM. Các cột mã đón cũ giữ lại để tương thích dữ liệu, không còn sử dụng trong nghiệp vụ. Khi chưa đặt `DOCUMENT_SECRET` (ít nhất 32 ký tự), backend tạo khóa ngẫu nhiên tại `backend/data/document.key`. **Sao lưu DB cùng khóa; không xóa/đổi khóa khi giữ DB cũ.** Có thể đặt `DOCUMENT_KEY_FILE` để chọn vị trí khác. ZIP không chứa DB hay khóa. Mật khẩu dùng PBKDF2, cookie HttpOnly, CSRF bật, quyền thực thi tại server.

Giá tính theo km của 19 tuyến mẫu do backend quản lý, chưa tích hợp API đo quãng đường thực. Đã có thanh toán demo sau hoàn thành; chưa có thanh toán thật, GPS trực tiếp, SMS/Zalo, kiểm tra giấy tờ tự động hoặc điều phối tự động. Thông báo nằm trong ứng dụng, cập nhật theo chu kỳ; mở bản đồ là liên kết Google Maps sau khi có địa chỉ. Combo Holidays có tùy chọn đưa đón trong kế hoạch tham khảo; tùy chọn đó chưa tự tạo đơn đưa đón sân bay.

#### Phân vùng và bảng giá theo km

Xem chi tiết bản cập nhật, công thức giá và cách cập nhật database tại [TRANSFER-REGIONS-KM.md](TRANSFERS.md#source-docs-transfer-regions-km-md). Vùng tài xế gồm Hà Nội, TP. Hồ Chí Minh, Đà Nẵng, Phú Quốc, Đà Lạt – Liên Khương. Hồ sơ chọn một vùng, đổi vùng cần gửi lại để admin duyệt và chỉ được sửa khi đã xử lý hết chuyến đang nhận.

---

<a id="source-docs-large-demo-data-md"></a>

## docs/LARGE-DEMO-DATA.md

### Bộ dữ liệu kiểm thử du lịch Việt Nam lớn

Một file dữ liệu quan hệ: `backend/src/main/resources/demo/aerova-vietnam-large.json` (UTF-8). Bộ nạp Spring Boot đọc file này, mã hóa thông tin giấy tờ bằng khóa của ứng dụng và ghi vào database trong một transaction. File chỉ chứa dữ liệu giả định; ảnh địa danh là ảnh chụp thật. Không phải lịch khai thác, giá thương mại hay đánh giá của người thật.

#### Cài bản cập nhật

**Cách nhanh trên Windows:** chạy `start-large-demo.bat` sau khi chép bản cập nhật. Script tự bật cờ cho lần chạy này, chờ seed xong, không sửa `.env`. Linux/macOS dùng `bash start-large-demo.sh`. Tài khoản và bảng kết quả mong đợi: [docs/LARGE-DEMO-TEST-CASES.md](DEMO.md#source-docs-large-demo-test-cases-md).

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

#### Quy mô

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

#### Tài khoản để kiểm tra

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

#### Combo và ảnh

42 combo = 14 điểm đến × 3 phong cách cuối tuần/khám phá/nghỉ dài: Hà Nội, Sài Gòn, Đà Nẵng, Hội An, Huế, Nha Trang, Quy Nhơn, Phú Quốc, Đà Lạt, Cần Thơ, Hạ Long, Ninh Bình, Sa Pa, Phong Nha. Có khác biệt số đêm, ngân sách, số phòng, nâng phòng, đưa đón và giảm giá.

Sân bay cửa ngõ được ghi rõ: Hội An qua Đà Nẵng, Nha Trang qua Cam Ranh, Quy Nhơn qua Phù Cát, Hạ Long qua Vân Đồn, Sa Pa/Ninh Bình qua Nội Bài, Phong Nha qua Đồng Hới. Lịch trình ghi chặng đường bộ. Người ở Hà Nội cần chọn khởi hành từ SGN để xem các combo qua HAN, đúng bộ lọc tránh bay cùng điểm đi/đến.

Ảnh combo đều là JPEG; **không dùng SVG làm ảnh điểm đến mới**. Bổ sung 11 ảnh thật từ Wikimedia Commons, có tác giả, giấy phép và đường dẫn nguồn trong `frontend/public/holidays/vietnam/CREDITS.json`; trang chi tiết hiển thị credit cạnh ảnh. Đà Nẵng, Phú Quốc, Đà Lạt dùng ảnh chụp có sẵn của project. Ảnh minh họa điểm đến, không đại diện cho khách sạn hay dịch vụ đã ký hợp đồng. Các SVG trang trí/biểu tượng của giao diện được giữ nguyên.

#### Kịch bản nên thử

1. Tìm vé HAN → CXR, HUI, UIH, VCA hoặc VDH ngày 17/10/2026; đổi ngày và lọc khung giờ/giá. Thử khứ hồi, thương gia, chọn ghế, thanh toán; kiểm tra mã vé từng hành khách/chặng.
2. Tìm combo `ha noi`, `Sa Pa`, `Hội An`, `Phong Nha`; đổi nơi khởi hành, ngân sách, số khách, phòng, nâng hạng, đưa đón. Vào chi tiết xem ảnh/lịch trình/đánh giá; đặt combo mới và thanh toán.
3. Đăng nhập bulk001 → lịch sử của tôi → chọn vé/combo đã đi chưa đánh giá → thêm nhận xét. Kiểm tra tổng số người đã đi, số đánh giá và điểm trên danh mục.
4. Đăng nhập driver.han.high → đơn phù hợp: có các đơn Hà Nội, không nhận đơn Đà Nẵng. Nhận đơn, xem tài khoản khách được gán tài xế và CCCD che; chuyển trạng thái theo luồng đang có.
5. Admin → hồ sơ tài xế → nút phân tích AI: so sánh LOW/MEDIUM/HIGH/NEW. Nhóm NEW chỉ có 2 đánh giá, không đủ mẫu kết luận.
6. Admin AI hỏi: “Tài xế bị đánh giá kém tháng 9”, “Tài xế có thu nhập cao nhất tháng 9”, “Tuyến bay nào bán chạy nhất tháng 9”, “Combo bán chạy tháng 9”, “Phân tích xu hướng kinh doanh từ tháng 4 tới tháng 9”, rồi “tháng 8 đi”.
7. Gửi “chào”, “cảm ơn”, câu hỏi kiến thức: AI tiếp tục trả lời bình thường, không tự kéo bảng dữ liệu.
8. Thử doanh thu trước/sau một thanh toán mới, hoàn tiền, xem thống kê theo kỳ. Thu nhập tài xế là tiền thu các chuyến hoàn thành trừ hoàn tiền, không phải lương/lợi nhuận thực.

#### Tính toàn vẹn và tái tạo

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

---

<a id="source-docs-large-demo-test-cases-md"></a>

## docs/LARGE-DEMO-TEST-CASES.md

### Kiểm tra nhanh bộ dữ liệu lớn

#### Nạp bằng một lần chạy

Windows: mở Docker Desktop, chép bản cập nhật vào project, chạy **start-large-demo.bat** ở thư mục gốc. Linux/macOS: chạy `bash start-large-demo.sh`.

Script dùng lệnh build đang có `docker compose up -d --build --pull always`, chờ `db-seed` kết thúc và kiểm tra exit code thực của container. Cờ `LARGE_DEMO_DATA=true` chỉ bật trong tiến trình script; không ghi đè `.env`, API key, port hoặc volume. Nếu chưa có `.env`, script sao chép `.env.example`. Chạy lại không nhân đôi dữ liệu vì marker seed đã có. Giữ Docker Compose có hỗ trợ `docker compose wait` (Docker Desktop hiện tại).

Mở http://localhost:5173 hoặc port frontend đã cấu hình. Nếu thất bại, script hiển thị log để sửa lỗi; không báo thành công trước khi seed xong. Không chạy `docker compose down -v`.

#### Tài khoản và kết quả mong đợi

Tất cả thông tin là dữ liệu giả định. Mốc mẫu 07/10/2026; thử lịch sử tháng 9/2026 và chuyến sắp tới 09–17/10/2026.

| Mục tiêu | Tài khoản | Kết quả mong đợi |
| --- | --- | --- |
| Lịch sử vé, combo, xe và chi tiêu | bulk001@aerova.demo / UserDemo123! | Có các đơn lịch sử đã thanh toán, đơn sắp tới, chuyến đã đi chưa đánh giá |
| Tài xế đánh giá thấp tại Hà Nội | driver.han.low@aerova.demo / DriverDemo123! | Điểm khoảng 1,9/5; AI gợi ý admin xem xét và trao đổi |
| Tài xế trung bình tại Hà Nội | driver.han.medium@aerova.demo / DriverDemo123! | Điểm khoảng 3,3/5; AI gợi ý theo dõi và hỗ trợ |
| Tài xế điểm cao tại Hà Nội | driver.han.high@aerova.demo / DriverDemo123! | Điểm khoảng 4,8/5; AI đề xuất khen ngợi |
| Tài xế mới | driver.han.new@aerova.demo / DriverDemo123! | Chỉ 2 đánh giá; AI nêu chưa đủ mẫu |
| Hồ sơ chờ duyệt | driver.han.pending.17@aerova.demo / DriverDemo123! | Không nhận chuyến khi chưa được duyệt |
| Quản trị | admin@aerova.demo / AdminDemo123! nếu chưa đổi | Xem báo cáo và phân tích AI; người dùng thường không truy cập API admin |

Các tài xế TP. Hồ Chí Minh/Đà Nẵng/Phú Quốc/Đà Lạt dùng mẫu `driver.sgn.*`, `driver.dad.*`, `driver.pqc.*`, `driver.dli.*`, dấu `*` thay bằng `low`, `medium`, `high`. Danh sách đầy đủ: LARGE-DEMO-DATA.md.

#### Các luồng kiểm tra

| Thao tác | Kết quả cần thấy |
| --- | --- |
| Tìm HAN → CXR ngày 17/10/2026 | Có nhiều khung giờ; ghi rõ Hà Nội → Nha Trang/Cam Ranh |
| Đặt vé, chọn ghế, thanh toán thành công | Đơn xác nhận, mã vé riêng cho từng hành khách/chặng; ghế được giữ đúng |
| Chọn từ SGN, tìm `ha noi` | Đúng các combo Hà Nội; không lẫn combo vì chữ “khám phá / nơi lưu trú” |
| Xem Sa Pa, Ninh Bình hoặc Phong Nha | Có ảnh thật, nguồn ảnh, sân bay cửa ngõ và chặng đường bộ trong lịch trình |
| Combo Hội An: 4 khách, 2 phòng, nâng phòng, thêm đưa đón | Giá gồm vé × số khách, phòng × số đêm, nâng phòng và đúng số xe; giảm giá áp dụng một lần |
| Chọn thanh toán thất bại | Không có biên nhận thành công; doanh thu không tăng; có thể thử lại trong hạn giữ giá |
| Thử lại thanh toán thành công | Đơn được xác nhận; doanh thu tăng đúng số tiền đã thanh toán |
| Gửi lại yêu cầu thanh toán | Cùng biên nhận; không cộng thêm doanh thu |
| Hủy combo đã trả tiền trước ngày khởi hành | Đơn REFUNDED; hoàn đúng tổng tiền; thực thu giảm đúng số tiền hoàn |
| Hủy lại combo đã hoàn | Không tạo thêm lần hoàn hoặc giảm doanh thu lần nữa |
| Đánh giá combo/chuyến bay đã đi của bulk001 | Lưu được một đánh giá; cập nhật số lượt/điểm công khai |
| Đánh giá combo sắp đi hoặc đã hoàn tiền | Bị chặn theo điều kiện sử dụng thực tế |
| driver.han.high nhận đơn Hà Nội | Nhận được đơn khớp vùng; không nhận đơn Đà Nẵng; khách thấy tài xế và CCCD đã che |
| Admin hỏi “Tài xế bị đánh giá kém tháng 9” | Có 5 tài xế mới thuộc nhóm ít nhất 3 đánh giá và điểm trung bình dưới 3/5 |
| Admin hỏi “Thu nhập tài xế tháng 9” | Có bảng xếp hạng từ biên nhận các chuyến hoàn thành trừ hoàn tiền |
| Admin hỏi “Tuyến bay bán chạy tháng 9”, rồi “tháng 8 đi” | Ghi rõ điểm xuất phát/đích đến; câu hỏi nối đổi kỳ dữ liệu |
| Admin hỏi “chào”, “cảm ơn” | Trả lời hội thoại, không đính kèm báo cáo |

#### So sánh doanh thu sau giao dịch

1. Đăng nhập admin ở cửa sổ riêng, mở thống kê và chọn ngày hôm nay (Asia/Ho_Chi_Minh). Ghi tổng thu, hoàn tiền và thực thu.
2. Đăng nhập bulk001 ở cửa sổ khác. Tạo combo mới và chọn thanh toán thất bại: số doanh thu giữ nguyên.
3. Thử lại thành công: tổng thu và thực thu tăng đúng giá đơn. Làm mới báo cáo nếu trang chưa lấy lại dữ liệu.
4. Hủy đơn trước khởi hành: tổng thu giữ biên nhận gốc, hoàn tiền tăng đúng số tiền, thực thu trở về mức trước giao dịch.
5. Bấm lại thanh toán/hủy không được nhân đôi tiền thu/hoàn.

Nếu có giao dịch từ tài khoản khác cùng lúc, tổng ngày còn bao gồm giao dịch đó; kiểm tra số đơn và biên nhận để đối chiếu. AI đọc số liệu báo cáo mới khi được yêu cầu, không dùng số tổng gán tay.

---

<a id="source-docs-demo-combos-15-md"></a>

## docs/DEMO-COMBOS-15.md

### 15 combo bổ sung — dữ liệu thử Holidays

Chạy `start-demo.bat`. Backend tự thêm 15 combo vào DB demo hiện có ở lần khởi động đầu sau cập nhật; không cần reset DB. Không sửa combo cũ, mật khẩu, vé hoặc lịch bay. Lần chạy sau không ghi đè giá/ẩn hiện admin đã chỉnh.

Tổng mặc định: **18 combo công khai + 1 bản nháp cũ**. Bộ bổ sung chỉ tự tạo ở profile `demo`.

Các combo dùng ảnh đúng điểm đến đã đóng gói. Tên nơi ở và giá là giả định.

Giá bảng: HAN, ngày thứ Hai, 2 người lớn, 1 phòng tiêu chuẩn, không đưa đón. Đơn vị VNĐ, giá cho cả nhóm.

| Mã | Tên combo | Đêm | Tổng giá | Mỗi khách |
|---|---|---:|---:|---:|
| danang-budget | Đà Nẵng — Biển xanh tiết kiệm | 1 | 3,200,000 | 1,600,000 |
| danang-family | Đà Nẵng — Gia đình bên biển | 2 | 7,000,000 | 3,500,000 |
| danang-romance | Đà Nẵng — Hẹn hò bên sóng | 3 | 9,000,000 | 4,500,000 |
| danang-longstay | Đà Nẵng — Một tuần chạm biển | 6 | 9,600,000 | 4,800,000 |
| danang-premium | Đà Nẵng — Kỳ nghỉ biển cao cấp | 4 | 17,800,000 | 8,900,000 |
| phuquoc-budget | Phú Quốc — Đảo xanh vừa túi tiền | 2 | 4,800,000 | 2,400,000 |
| phuquoc-family | Phú Quốc — Cả nhà ra đảo | 4 | 10,200,000 | 5,100,000 |
| phuquoc-honeymoon | Phú Quốc — Tuần trăng mật trên đảo | 5 | 18,400,000 | 9,200,000 |
| phuquoc-premium | Phú Quốc — Hoàng hôn nghỉ dưỡng | 3 | 10,000,000 | 5,000,000 |
| phuquoc-longstay | Phú Quốc — Bảy đêm giữa biển xanh | 7 | 13,300,000 | 6,650,000 |
| dalat-budget | Đà Lạt — Một đêm giữa đồi thông | 1 | 3,750,000 | 1,875,000 |
| dalat-family | Đà Lạt — Gia đình giữa rừng thông | 3 | 7,250,000 | 3,625,000 |
| dalat-romance | Đà Lạt — Hẹn nhau mùa sương | 2 | 7,100,000 | 3,550,000 |
| dalat-workation | Đà Lạt — Năm đêm sống chậm | 5 | 8,900,000 | 4,450,000 |
| dalat-premium | Đà Lạt — Biệt thự giữa sắc xanh | 4 | 17,000,000 | 8,500,000 |

#### Các tình huống thử

- Tìm `gia dinh`, `TIET KIEM`, `Đà Lạt`, tên nơi ở; thử từ khóa không tồn tại rồi xóa bộ lọc.
- Chọn `Đà Nẵng · tất cả combo`: có 6 gói; chọn một gói cụ thể: có 1 gói. Tương tự mỗi điểm đến còn lại có 6 gói.
- Kết hợp điểm đến + phong cách + ngân sách. Sắp xếp giá tăng/giảm sau khi đổi nơi khởi hành HAN/SGN.
- `danang-family` đúng 3.500.000đ/khách theo cấu hình bảng: phải có trong bộ lọc tối đa 3,5 triệu. `phuquoc-premium` đúng 5.000.000đ/khách: phải có trong bộ lọc tối đa 5 triệu.
- Thứ Sáu/thứ Bảy phụ thu 250.000đ/người; ngày khác không phụ thu. Giá/người có thể vượt ngưỡng lọc sau khi đổi ngày.
- 1, 2, 3, 4, 6 khách; phòng tương ứng tối thiểu 1, 1, 2, 2, 3. Không cho 3 khách ở 1 phòng.
- Nâng phòng: cộng `roomUpgrade × nights × rooms`. `dalat-workation` không phụ phí nâng phòng.
- Bật đưa đón: `transfer × ceil(adults / 3)`. `danang-longstay` có giá đưa đón mẫu bằng 0. Thử 3 khách/4 khách để chuyển từ 1 xe sang 2 xe.
- `phuquoc-longstay` và `dalat-workation` không giảm giá. Các gói khác giảm đúng một lần cho cả nhóm.
- Lưu kế hoạch, tải lại tài khoản; backend tự tính giá. Sửa giá bằng admin rồi lưu lại kế hoạch để kiểm tra giá mới. Ẩn combo: không còn trên danh sách công khai.

#### Phạm vi thanh toán

Trong bản người dùng cung cấp, thanh toán demo đã có cho **vé máy bay và chuyến xe**, gồm thành công/thất bại/hủy. Holidays hiện chỉ **tính giá và lưu kế hoạch**, chưa có đơn combo hoặc nút thanh toán combo. Bộ 15 gói này phục vụ thử tìm kiếm, bộ lọc và thành phần giá trước thanh toán; không tự tạo vé/phòng hay giao dịch đã trả tiền. Khi kiểm tra thanh toán, dùng các luồng vé/xe sẵn có. Muốn thanh toán trọn combo cần bổ sung nghiệp vụ đặt đơn combo riêng.

#### Kiểm tra đã thực hiện

- Frontend production build thành công.
- 5 nhóm kiểm tra Node: dữ liệu/ảnh, tìm kiếm và điểm đến, biên ngân sách, sắp xếp, phụ phí và sức chứa phòng. Chạy từ thư mục project: `node --test frontend/tests/holiday-combos.test.mjs`.
- 45 bài kiểm tra backend sẵn có đạt; chạy lại `RoleFlowTest` gồm 7 bài đạt sau khi thêm kiểm tra migration bảo toàn sửa đổi và lưu giá cả 15 combo bằng backend.
- Kiểm tra trình duyệt với API catalogue giả lập từ chính JSON mẫu: 18 thẻ, tìm không dấu, không kết quả/xóa lọc, 6 gói mỗi điểm đến, mở chi tiết gói mới; không tràn ngang ở 320, 390, 768, 1440px; không lỗi JavaScript.
- Các file nghiệp vụ quản lý chuyến bay/thanh toán không thay đổi so với ZIP đầu vào.

---

<a id="source-docs-new-destinations-md"></a>

## docs/NEW-DESTINATIONS.md

### 12 combo tại 6 điểm đến mới

Mỗi nơi có 2 gói: Hà Nội, TP. Hồ Chí Minh, Huế, Nha Trang, Quy Nhơn, Cần Thơ. Tổng 30 combo công khai, 1 bản nháp. Chạy start-demo.bat để tự bổ sung vào DB demo hiện có; không reset DB, không ghi đè combo admin đã sửa.

Để thấy combo Hà Nội, chọn nơi khởi hành TP. Hồ Chí Minh; để thấy combo TP. Hồ Chí Minh, chọn Hà Nội. Gói trùng sân bay đi/đến bị loại khỏi danh sách và backend từ chối lưu. Mở thẳng chi tiết sẽ chọn nơi khởi hành phù hợp.

Ảnh mới là tranh vector minh họa được đóng gói sẵn, không phải ảnh chụp địa điểm hoặc khách sạn thật. Giá, lưu trú và lịch trình là dữ liệu mẫu. Các tuyến là giá combo giả định, không bổ sung chuyến bay hay tài xế thực tế; combo vẫn dừng ở tính giá/lưu kế hoạch.

---

<a id="source-docs-demo-uploads-readme-md"></a>

## docs/demo-uploads/README.md

Các ảnh trong thư mục này là dữ liệu giả để thử chức năng upload. Có thể chọn sample-document.png cho bốn trường giấy tờ, sample-avatar.png cho ảnh đại diện và sample-vehicle.png cho ảnh xe. Không dùng chúng làm giấy tờ xác minh thật.
