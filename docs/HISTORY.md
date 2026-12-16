# Ghi chú phát triển trước khi tổ chức lại tài liệu

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các kết quả và ghi chú dưới đây được giữ từ tài liệu cũ. Chúng phản ánh thời điểm ghi nhận, không phải kết quả kiểm thử mới của lần tổ chức tài liệu này.

## Nội dung

- [README.md](#source-readme-md)
- [docs/HOLIDAYS-BLANK-PAGE-FIX.md](#source-docs-holidays-blank-page-fix-md)
- [README-HOLIDAYS-BLANK-PAGE.txt](#source-readme-holidays-blank-page-txt)
- [README-VIETNAMESE.txt](#source-readme-vietnamese-txt)


---

<a id="source-readme-md"></a>

## README.md

> **Đặt xe theo vé:** xem [FLIGHT-TRANSFER.md](TRANSFERS.md#source-flight-transfer-md) cho luồng hai chiều, giờ đón tự tính, gợi ý xe và hướng dẫn chạy.

> **Cập nhật Admin:** xem [ADMIN-STATISTICS.md](BOOKING.md#source-admin-statistics-md) để chạy bản thống kê DB, quy tắc tính thu/hoàn, seed bổ sung và kết quả kiểm tra.

#### Cập nhật danh sách nhận chuyến tài xế

Đã hiển thị lý do đơn cùng vùng chưa thể nhận (loại xe, lịch bận, sức chứa…), thêm bộ lọc trạng thái và phân trang Chuyến của tôi. Xem [hướng dẫn thử lại](TRANSFERS.md#source-docs-driver-queue-update-md).

#### Cập nhật đưa đón theo khu vực và km

Đã bỏ mã đón khách; tài xế nhận đơn trong vùng đã đăng ký. Giá mới tính theo km tuyến mẫu và lưu chi tiết giá vào đơn; thanh toán giữ giá đã chốt. Database tự bổ sung cột khi backend khởi động, không cần xóa dữ liệu. Xem [hướng dẫn và giới hạn quãng đường](TRANSFERS.md#source-docs-transfer-regions-km-md).

### Cấu trúc source mới: user / admin và backend theo nghiệp vụ

Xem **[PROJECT-STRUCTURE.md](ARCHITECTURE.md#source-docs-project-structure-md)** để tra thư mục, trách nhiệm từng lớp và cách cập nhật. **Thay nguyên cây `frontend/src` và `backend/src`, không chép đè trộn file cũ/mới.** Giữ `.env`, database và volumes hiện có.

### Ô cửa điểm đến trên trang chủ

Khung tìm vé được thay bằng ô cửa máy bay với cảnh Phú Quốc, Đà Nẵng, Đà Lạt và Hà Nội. Tự chuyển mỗi 5 giây, có nút trước/sau và tạm dừng; ngừng khi rê chuột, focus, tab ẩn hoặc ngoài màn hình. Giảm chuyển động sẽ tắt tự chạy. Ánh sáng quanh ô cửa đổi theo cảnh. “Bay đến đây” chuyển điểm đến qua cả bước đăng nhập sang `/flights`. Ảnh chụp và minh họa được đóng gói sẵn (Hà Nội dùng minh họa SVG).

Không cần thay đổi schema hoặc reset DB.

### Giao diện đặt vé mới — AEROVA Flight Experience

Trang `/flights` có ảnh điểm đến, bốn bước chuyển mượt, thẻ chuyến bay, sơ đồ ghế và tóm tắt giá theo phong cách Holidays. Xem [hướng dẫn giao diện và luồng kiểm tra](UI.md#source-docs-flight-experience-md).

Cấu hình Docker mặc định: PostgreSQL **5433**, backend **8080**, frontend **5173**, Adminer **8081**, timezone **Asia/Ho_Chi_Minh**. Nếu dùng `.env` cũ, kiểm tra lại các cổng trong file đó. Cập nhật bằng `docker compose up -d --build --pull always` trong dự án hiện có; giữ nguyên volumes và tên Compose project.

### Cập nhật nghiệp vụ vé và thanh toán combo

Xem [hướng dẫn mã vé và demo ngẫu nhiên](BOOKING.md#source-docs-ticket-business-md) và [thanh toán combo Holidays](BOOKING.md#source-docs-holiday-payments-md). Giữ nguyên cấu hình PostgreSQL/Docker của bản bạn gửi. Khởi động lại backend để bổ sung bảng, không reset DB. Các mô tả combo chỉ lưu kế hoạch ở tài liệu cũ đã được thay thế bằng luồng thanh toán demo mới.

### Chạy AEROVA với PostgreSQL Docker

Bản cập nhật DB: **[DOCKER-SETUP.md](SETUP.md#source-docker-setup-md)**. Mở Docker Desktop rồi chạy `docker compose up -d --build`, hoặc `docker compose up -d --build --pull always`.

- Website: http://localhost:5173 — Adminer: http://localhost:8081.
- 24 bảng, dữ liệu mẫu theo chương trình, seed tự động không tạo trùng.
- [Cấu trúc dự án](ARCHITECTURE.md#source-database-project-structure-md) · [Schema và nguồn dữ liệu](DATABASE.md#source-database-schema-md) · [Kết quả kiểm tra](TESTING.md#source-database-validation-md).
Chế độ local dùng profile `demo` hoặc `dev` với H2. Chế độ Docker dùng PostgreSQL. Xem [lệnh chạy trực tiếp](SETUP.md#chay-truc-tiep-trong-terminal).

---

### Bổ sung 12 combo tại 6 điểm đến mới

Hà Nội, TP. Hồ Chí Minh, Huế, Nha Trang, Quy Nhơn, Cần Thơ; tổng 30 combo công khai. Xem [hướng dẫn điểm đến mới](DEMO.md#source-docs-new-destinations-md). Khởi chạy demo để bổ sung dữ liệu tự động; không reset DB.

### Bổ sung 15 combo để kiểm tra Holidays

Chạy chế độ demo theo hướng dẫn SETUP để tự thêm dữ liệu vào DB demo đang dùng. Xem [bảng combo và kịch bản kiểm tra](DEMO.md#source-docs-demo-combos-15-md). Có tìm kiếm không dấu, lọc theo nhóm điểm đến và sắp xếp giá tăng/giảm. Thanh toán demo vé/xe giữ theo bản gốc; combo hiện tính giá và lưu kế hoạch.

> **Flight Operations — 22/09/2026:** thêm quản lý chuyến bay, giá riêng từng hạng, xem trước ảnh hưởng khi đổi lịch/hủy chuyến, lựa chọn xử lý cho khách và đổi chuyến/hoàn tiền demo. Bắt đầu tại **[hướng dẫn điều hành chuyến bay](BOOKING.md#source-docs-flight-operations-md)**.
>
> **Flight Booking V2 — 21/09/2026:** đặt vé khứ hồi, nhiều hành khách, hạng vé/sơ đồ ghế, giữ chỗ 15 phút, PNR/QR, in vé và hủy/hoàn tiền demo. Tài xế có doanh thu theo tháng, nhật ký, đánh giá và xuất CSV; thẻ tài xế hiển thị số cuốc/số đánh giá. Xem **[hướng dẫn V2](BOOKING.md#source-docs-booking-v2-md)**. Những mô tả “chưa có đặt vé/thanh toán” bên dưới thuộc bản gốc; thanh toán thật vẫn chưa được kết nối.

### AEROVA — React + Spring Boot

Bản cập nhật đăng ký tài xế và đặt xe sân bay: duyệt hồ sơ, nhận chuyến, xác nhận đón bằng mã, thông báo và điều phối; giữ phân quyền ADMIN/USER, Holidays, trang chủ Three.js và thời tiết theo vị trí.

Ảnh giao diện và kết quả kiểm tra nằm trong thư mục `docs/`.

#### Mới: Tài xế & đưa đón sân bay

Chạy **chế độ demo theo hướng dẫn SETUP** để có **9 tài khoản, 5 hồ sơ tài xế và 9 chuyến mẫu**. Hướng dẫn đăng nhập, bảng tài xế/xe và các bước thử nằm tại **[docs/DEMO-TRANSFERS.md](DEMO.md#source-docs-demo-transfers-md)**.

- Menu tên tài khoản có **Đặt xe sân bay**, **Chuyến xe của tôi**, **Đăng ký làm tài xế**, **Khu vực tài xế** và chuông thông báo.
- `/driver/register`: thông tin cá nhân, CCCD, bằng lái, xe, số khách, khu vực, ảnh giấy tờ; chờ admin xác nhận số điện thoại.
- `/transfers/new`: đặt xe hai chiều, ngày/giờ Việt Nam, địa điểm/nhà ga, chuyến bay, liên hệ, hành lý, ghế trẻ em và giá lấy từ server.
- `/driver/jobs`: bật sẵn sàng, nhận đơn phù hợp, cập nhật đón/trả. Mỗi đơn chỉ được một tài xế nhận; chặn trùng lịch trong 3 giờ.
- `/transfers`: chỉ đơn của người đăng nhập; sau khi có tài xế, hiển thị CCCD dạng `123***89`. Mã đón khách chỉ có ở tài khoản khách.
- `/admin/drivers`, `/admin/transfers`: kiểm tra giấy tờ, duyệt/yêu cầu bổ sung/từ chối/tạm khóa, xử lý chuyến và chỉnh bảng giá.
- `/notifications`: thông báo riêng theo tài khoản, tự làm mới 15 giây; chưa gửi SMS/Zalo.

| Email tài xế | Mật khẩu | Trạng thái |
|---|---|---|
| driver@aerova.demo | DriverDemo123! | Đã duyệt, HAN |
| driver2@aerova.demo | DriverDemo123! | Đã duyệt, HAN |
| pending.driver@aerova.demo | DriverDemo123! | Chờ duyệt, DAD |
| needs.driver@aerova.demo | DriverDemo123! | Cần bổ sung, SGN |
| suspended.driver@aerova.demo | DriverDemo123! | Tạm khóa nhận chuyến |

#### Mới: Admin / User và dữ liệu mẫu

**Để kiểm tra bản này trên Windows, chạy chế độ demo theo hướng dẫn SETUP**, sau đó mở http://localhost:5173/login. Backend dùng profile `demo`, tạo DB mẫu riêng, không ghi đè dữ liệu tài khoản cũ.

| Vai trò | Email mẫu | Mật khẩu ban đầu |
|---|---|---|
| ADMIN | admin@aerova.demo | AdminDemo123! |
| USER | user@aerova.demo | UserDemo123! |
| USER thứ hai | anh@aerova.demo | UserDemo123! |
| USER bị khóa | locked@aerova.demo | UserDemo123! |

Admin được đưa vào `/admin`; USER vào `/account` hoặc trang cá nhân/chi tiết combo đang yêu cầu đăng nhập. Đăng ký công khai luôn tạo USER. Quyền được kiểm tra trên API; đổi role hoặc khóa tài khoản làm phiên cũ hết hiệu lực.

- `/admin`: số liệu tài khoản, combo và kế hoạch lấy từ DB.
- `/admin/users`: tìm/lọc, khóa/mở tài khoản, nâng/hạ quyền; không tự khóa/hạ quyền của chính mình.
- `/admin/holidays`: danh sách cả combo công khai lẫn bản nháp; tạo/sửa nội dung, giá, ảnh từ bộ có sẵn và trạng thái hiển thị. Sửa có kiểm tra phiên bản để tránh ghi đè đồng thời.
- `/account`: sửa họ tên, điện thoại; `/account/password`: đổi mật khẩu và kết thúc các phiên cũ.
- `/saved`: các kế hoạch thuộc tài khoản hiện tại. Từ combo → Xem kế hoạch → Lưu vào tài khoản. Backend tính giá lại, không tin giá hoặc userId tự gửi từ client.
- Holidays nay lấy dữ liệu từ backend. Nếu backend chưa chạy, giao diện báo lỗi tải và cho thử lại; không dùng danh sách cũ để che lỗi.

**Hướng dẫn 20 bước thử luồng và reset demo:** [docs/DEMO-ROLES.md](DEMO.md#source-docs-demo-roles-md). Ba combo ban đầu đang hiển thị; một combo nháp; hai kế hoạch mẫu thuộc hai USER khác nhau. Kế hoạch và giá là minh họa, chưa đặt vé/phòng hoặc thanh toán.

#### Chạy thông thường (không tạo tài khoản demo)

Cần Node.js 22.12+ (hoặc 24), JDK 21 và Maven 3.9+. Mở hai terminal từ thư mục `airline-project`.

**Terminal 1 — backend**

```bash
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

**Terminal 2 — frontend**

```bash
cd frontend
npm ci
npm run dev
```

Mở **http://localhost:5173**. Backend chạy ở cổng **8080**; Vite chuyển tiếp `/api` đến backend. Dùng cùng một hostname trong toàn bộ luồng: `localhost`.

Trên Windows, mở hai terminal và chạy backend/frontend theo [hướng dẫn cài đặt](SETUP.md#chay-truc-tiep-trong-terminal). Chờ cả hai khởi động xong rồi mở trình duyệt.

#### Các trang đã liên kết

| Đường dẫn                   | Chức năng                                                   |
| --------------------------- | ----------------------------------------------------------- |
| `/`                         | Máy bay 3D, điểm đến, hành trình mẫu, hạng ghế, gợi ý và FAQ |
| `/login`                    | Đăng nhập, hiện/ẩn mật khẩu, ghi nhớ email                  |
| `/register`                 | Đăng ký, kiểm tra email và xác nhận mật khẩu                |
| `/forgot-password`          | Yêu cầu liên kết khôi phục                                  |
| `/reset-password#token=...` | Đổi mật khẩu bằng liên kết có hiệu lực 15 phút              |
| `/account`                  | Thông tin tài khoản, đăng xuất; yêu cầu đăng nhập           |
| `/my-trips`                 | Trang được bảo vệ, hiện trạng thái chưa có chức năng đặt vé |

Luồng: Trang chủ → Đăng ký → Đăng nhập → Tài khoản → Đăng xuất → Trang chủ.
Nếu mở My trips khi chưa đăng nhập, đăng nhập thành công sẽ quay lại My trips. Các liên kết có thể mở trực tiếp hoặc dùng Back/Forward.

#### Khám phá trang chủ

- Cuộn xuống từ hero để thấy bộ minh họa Đà Nẵng, Phú Quốc, Hà Nội và Tokyo. Bộ lọc Biển/Thành phố hoạt động; bấm thẻ sẽ điền điểm đến vào form đầu trang.
- Chuyến bay có bộ lọc Giá tốt (3 giá mẫu thấp nhất), Cuối tuần, Bay thẳng và Tất cả. Chọn thẻ để điền cả điểm đi và điểm đến. Submit form lọc các thẻ mẫu theo đường bay; ngày đi, số khách và hạng ghế được hiển thị trong phần yêu cầu, chưa được tra cứu trong hệ thống đặt vé.
- Nếu không có đường bay mẫu, giao diện hiện trạng thái trống và nút xem lại tất cả. Không hiển thị dữ liệu giả như vé đang bán.
- Chọn Economy/Premium Economy/Business trong phần trải nghiệm rồi bấm nút để điền lựa chọn vào form.
- Góc trợ lý hiện là **gợi ý mẫu theo từ khóa**, chưa kết nối mô hình AI. Hỗ trợ 4 điểm đến ở trên, từ khóa biển/nghỉ dưỡng/đảo/hoàng hôn hoặc thành phố/ẩm thực/văn hóa/phố cổ. Mỗi điểm có lịch trình 3 ngày cố định. Yêu cầu ngoài phạm vi được thông báo rõ; ngân sách, số ngày và tình trạng vé chưa được xử lý. Nút chọn điểm đến liên kết về form.
- FAQ dùng accordion HTML hỗ trợ bàn phím. Các CTA cuối trang dẫn đến tìm kiếm, đăng ký và tài khoản.
- Toàn bộ minh họa SVG được tạo riêng cho giao diện, đóng gói tại `frontend/public/destinations`; không cần tải ảnh từ dịch vụ bên ngoài.

#### AEROVA Holidays — vé bay & kỳ nghỉ

Mở **http://localhost:5173/holidays** hoặc chọn **Holidays** trên menu. Trên điện thoại có liên kết Holidays bên cạnh tài khoản. Từ Holidays có thể trở lại Home qua logo hoặc liên kết Home.

- `/holidays`: ban đầu có 3 combo mẫu Đà Nẵng, Phú Quốc, Đà Lạt; tìm theo nơi khởi hành, điểm đến, ngày và số người lớn; lọc phong cách, ngân sách; sắp xếp giá. Trạng thái không có kết quả có nút xóa bộ lọc.
- `/holidays/danang`, `/holidays/phuquoc`, `/holidays/dalat`: ảnh điểm đến, mô tả gói, nơi lưu trú giả định, lựa chọn phòng, lịch trình gợi ý và điều kiện. Đà Nẵng/Phú Quốc có 2 góc ảnh có thể chuyển đổi.
- Bảng tính giá tách vé khứ hồi, số phòng × số đêm, đưa đón và giảm giá cho cả gói. Hỗ trợ 1–6 người lớn, tối đa 3 phòng, tối đa 2 người lớn/phòng. Chưa có giá trẻ em.
- Ngày khởi hành thứ Sáu/thứ Bảy có phụ thu mẫu 250.000₫/người; phòng nâng hạng tính theo phòng/đêm. Đưa đón tính 1 xe cho tối đa 3 khách, đơn giá là cho hai chiều. Mức giảm mẫu áp dụng đúng một lần cho cả gói.
- Ngày gần kề cho phép so sánh giá mẫu. Ngày về được tính từ số đêm của gói. Ngày khởi hành hỗ trợ từ hôm nay đến 180 ngày tới.
- **Xem kế hoạch** mở bảng tổng hợp; **Tải kế hoạch (.txt)** tải bản tham khảo. Lựa chọn đã xem được giữ trên URL để có thể tải lại/chia sẻ liên kết. Không có đặt vé, giữ phòng, thanh toán hoặc mã đặt chỗ giả.
- Combo, nơi lưu trú, tiện ích và giảm giá là dữ liệu minh họa, được ghi rõ trên giao diện. Giá mẫu đã gộp thuế/phí giả định. Không dùng số lượng vé còn lại, đánh giá khách hàng hoặc đếm ngược khuyến mãi giả.
- Ảnh được đóng gói trong `frontend/public/holidays`; nguồn/tác giả tại [docs/HOLIDAYS-PHOTOS.md](UI.md#source-docs-holidays-photos-md). Đây là ảnh điểm đến, không phải ảnh khách sạn đối tác.
- Trang Holidays dùng nền ảnh và nội dung riêng; Three.js giữ nguyên renderer nhưng bỏ qua cập nhật/vẽ GPU khi trang này che toàn bộ cảnh. Trở về Home sẽ tiếp tục cảnh 3D và thời tiết.

Kiểm tra bộ tính giá:

```bash
cd frontend
node --test tests/holidays.test.mjs
```

#### Thời tiết tự động theo vị trí

Trang chủ mặc định dùng **Tự động**. Trình duyệt xin quyền vị trí; sau khi được cho phép, ứng dụng lấy tọa độ từ Geolocation, gọi Open-Meteo để lấy thời tiết hiện tại và BigDataCloud để xác định tên thành phố. Bảng góc trái dưới hero hiển thị `Hà Nội — 08:00`, nhiệt độ, mô tả như `Mây nhiều · mưa nhẹ` và giờ của mẫu dữ liệu.

- Đồng hồ chạy theo múi giờ API trả về, cập nhật mỗi 15 giây. Thời tiết tự làm mới mỗi 10 phút khi trang đang hiển thị, hoặc khi quay lại trang sau khoảng thời gian đó. Có nút cập nhật thủ công.
- Theo dõi thay đổi vị trí khi trang đang mở; chỉ đổi vùng thời tiết khi tọa độ lệch khoảng 0,025 độ để tránh gọi API liên tục do GPS dao động. Yêu cầu thời tiết làm tròn tọa độ đến 2 chữ số thập phân. Không lưu tọa độ vào DB, localStorage hay tài khoản.
- Nếu từ chối quyền hoặc không lấy được vị trí, mở **Vị trí** để chọn Hà Nội, TP. Hồ Chí Minh, Đà Nẵng, Phú Quốc hoặc Tokyo. Chỉ lựa chọn thành phố thủ công được nhớ trên thiết bị. Không tự gán Hà Nội làm vị trí của người dùng.
- Khi không lấy được tên thành phố nhưng vẫn có tọa độ, bảng ghi “Vị trí của bạn” và thông báo rõ; thời tiết vẫn dùng tọa độ thiết bị. Khi mất mạng, dữ liệu trước đó giữ nguyên với thông báo lỗi. Mẫu cũ hơn 30 phút được đánh dấu “Đã cũ” và không tiếp tục điều khiển cảnh như dữ liệu hiện tại.
- Mã WMO quyết định nắng/mây/sương mù/mưa/tuyết/dông; mưa nhẹ không có sấm chớp. `is_day` điều khiển cảnh ngày/đêm. Ánh sáng được nội suy khi cập nhật; dùng lại cùng renderer, không tải lại máy bay.
- Trong **Vị trí → Xem thử hiệu ứng**, có thể xem Nắng/Dông. Bảng vẫn ghi rõ đang xem thử; bấm **Tự động** để trở lại dữ liệu thời tiết.
- Trên điện thoại, bảng nằm dưới form trong phần hero và có thể cuộn tới; các thông báo dài không đè lên form.

Chạy cục bộ qua `http://localhost:5173`. Khi đưa lên mạng, Geolocation cần HTTPS và quyền vị trí của trình duyệt; iframe phải được host cho phép quyền `geolocation`. API được gọi trực tiếp từ trình duyệt, không cần thay đổi backend hoặc cấu hình key để thử. Người dùng cần kết nối tới `api.open-meteo.com` và `api.bigdatacloud.net`; thông tin về việc gửi vị trí được hiển thị trong bảng cài đặt.

“Hiện tại” là dữ liệu mô hình của Open-Meteo theo khoảng 15 phút, không phải cảm biến tại chỗ hoặc luồng đo từng giây. Bản phát triển dùng API Open-Meteo miễn phí cho mục đích phi thương mại; khi triển khai dịch vụ thương mại cần cấu hình gói phù hợp và giữ khóa trả phí ở backend. BigDataCloud client API chỉ được gọi bằng vị trí thật do trình duyệt cung cấp; không dùng để tra hàng loạt hay tra tọa độ các thành phố thủ công.

Nguồn và tài liệu: [Open-Meteo API](https://open-meteo.com/en/docs), [điều khoản Open-Meteo](https://open-meteo.com/en/terms), [BigDataCloud client reverse geocoding](https://www.bigdatacloud.com/free-api/free-reverse-geocode-to-city-api), [Geolocation watchPosition](https://developer.mozilla.org/en-US/docs/Web/API/Geolocation/watchPosition).

#### Cơ sở dữ liệu và phiên đăng nhập

Backend tự tạo cơ sở dữ liệu H2 tại `backend/data/aerova.mv.db`, không cần cài PostgreSQL/MySQL để thử. Tài khoản tồn tại sau khi tắt và chạy lại backend. Ngoài profile `demo`, không có tài khoản hoặc mật khẩu mặc định; hãy đăng ký trên giao diện. Profile `demo` dùng DB riêng tại `backend/data/aerova-demo.mv.db` và tài khoản trong bảng phía trên.

Mật khẩu được băm bằng PBKDF2 với salt. Phiên nằm ở server, cookie HttpOnly/SameSite=Lax; không lưu mật khẩu hoặc token đăng nhập trong localStorage. Checkbox chỉ ghi nhớ email. Phiên hết hạn sau 30 phút không hoạt động. Đăng xuất kết thúc phiên; đặt lại mật khẩu vô hiệu hóa các phiên cũ. CSRF vẫn bật, API trả dữ liệu tài khoản không chứa password hash.

#### Thử quên mật khẩu

Profile `dev` ở lệnh chạy trên chỉ dùng thử cục bộ: liên kết được in trong terminal backend với nhãn **LOCAL RESET LINK**; không có email thật được gửi. Đăng ký bằng một email → Quên mật khẩu → nhập email đó → sao chép liên kết ở terminal → đặt mật khẩu mới → đăng nhập lại. Token hết hạn sau 15 phút, dùng một lần và chỉ lưu bản băm trong DB.

Chạy không có profile `dev` thì tính năng gửi liên kết mặc định tắt và form thông báo dịch vụ chưa sẵn sàng. Để gửi email thật, cấu hình biến môi trường rồi chạy backend không có profile dev:

```text
MAIL_MODE=smtp
SMTP_HOST=<máy-chủ-SMTP>
SMTP_PORT=587
SMTP_USERNAME=<tài-khoản-SMTP>
SMTP_PASSWORD=<mật-khẩu-SMTP>
MAIL_FROM=<địa-chỉ-gửi-hợp-lệ>
FRONTEND_URL=http://localhost:5173
```

Các biến này đọc từ môi trường của Java; không tự nạp file `.env`. Trên PowerShell, ví dụ: `$env:MAIL_MODE="smtp"`. Khi chạy HTTPS, đặt `COOKIE_SECURE=true`, cấu hình `FRONTEND_URL` chính xác và dùng proxy cùng origin cho frontend/backend.

#### Hiệu ứng và giao diện

Giữ mô hình máy bay GLB, trời/mây và bảng màu xanh trời/navy của bản gốc. Chỉ có một WebGL renderer xuyên suốt các trang. Góc máy ảnh nội suy bằng `THREE.MathUtils.damp`; form dùng Framer Motion để mờ/trượt nhẹ lúc chuyển route. Đổi thời tiết không tải lại mô hình. GLB tải muộn sau unmount được giải phóng; WebGL không khả dụng vẫn sử dụng được form trên nền gradient. Phần Three.js được tải riêng để giao diện không chờ toàn bộ mã 3D.

Giao diện hỗ trợ điện thoại, cuộn các form dài, điều hướng bàn phím và `prefers-reduced-motion`. Khi cuộn hero, máy bay thu nhỏ và bay xa dần; nội dung xuất hiện nhẹ theo cuộn. Cuộn vẫn dùng hành vi tự nhiên của trình duyệt. Vòng lặp bỏ qua việc cập nhật cảnh và vẽ GPU khi nội dung bên dưới đã che hero.

Đã sửa lỗi cover sau khi đổi kích thước cửa sổ: `renderer.setSize(w, h)` cập nhật cả buffer lẫn kích thước CSS; `ResizeObserver` đồng bộ theo vùng chứa. Canvas luôn bám viewport, không kéo dài theo toàn bộ trang.

#### Kiểm tra

```bash
cd frontend
npm run build
node --test tests/weather.test.mjs
```

```bash
cd backend
mvn test
```

`TransferFlowTest` kiểm tra quyền riêng tư, phân vùng, giá theo km, vòng đời chuyến không cần mã, nhận đồng thời, chặn trùng lịch, khóa tài xế, giá và phiên bản dữ liệu.

`AuthFlowTest` kiểm tra đăng ký/đăng nhập/đăng xuất, CSRF, email trùng, mật khẩu không hợp lệ, token hết hạn/dùng lại và việc vô hiệu hóa phiên sau đặt lại mật khẩu. Chỉ chạy các kiểm thử này trên cơ sở dữ liệu H2 trong bộ nhớ riêng.

#### Phạm vi bản cập nhật

Đã triển khai tài khoản, phân quyền admin/user, quản lý combo, lưu kế hoạch, đăng ký/duyệt tài xế, đặt/nhận/quản lý chuyến đưa đón và thông báo trong ứng dụng. Tìm kiếm chỉ lọc dữ liệu mẫu theo đường bay; chưa có API chuyến bay, đặt vé, thanh toán hoặc AI Agent thật. Gửi email SMTP cần thông tin của bạn; chưa tích hợp OAuth hay xác minh email đăng ký.

Bản này phù hợp chạy cục bộ. Trước khi triển khai nhiều máy chủ, cần cấu hình DB/phiên dùng chung, giới hạn yêu cầu ở hạ tầng và quy trình xác minh email. Rate limiter hiện áp dụng trong bộ nhớ từng backend.

Tham khảo kỹ thuật: [Spring Security session](https://docs.spring.io/spring-security/reference/servlet/authentication/session-management.html), [CSRF](https://docs.spring.io/spring-security/reference/servlet/exploits/csrf.html), [Three.js MathUtils](https://threejs.org/docs/pages/MathUtils.html).

#### OpenRouter và cá nhân hóa

Xem [AI-SETUP.md](AI.md#source-ai-setup-md) để thêm API key trong `.env`, sử dụng Sở thích của tôi, gợi ý Holidays và AEROVA AI. Key chỉ dùng tại backend.

#### Comment và tài liệu lớp backend

Toàn bộ 67 file Java trong `backend/src/main/java` đã có comment tiếng Việt giải thích vai trò lớp, dependency, constructor, khối nghiệp vụ chính, transaction và lịch nền. Xem mục lục tại [docs/BACKEND-CODE-GUIDE.md](ARCHITECTURE.md#source-docs-backend-code-guide-md).
#### Tìm chuyến, chờ lịch bay và đánh giá

Hướng dẫn luồng nghiệp vụ và kiểm thử nằm trong [FLIGHT-DISCOVERY.md](BOOKING.md#source-flight-discovery-md).


#### Regenerate the large synthetic demo dataset

The large generated JSON dataset is excluded from Git. Before enabling the large demo seed, run from the repository root using Python 3.

```bash
python scripts/generate_large_demo.py
```

Local environment files, databases, build outputs, and private keys are excluded. Copy `.env.example` for Docker configuration and supply your own credentials.

---

<a id="source-docs-holidays-blank-page-fix-md"></a>

## docs/HOLIDAYS-BLANK-PAGE-FIX.md

### Sửa trang kỳ nghỉ chỉ còn nền trống

#### Chẩn đoán

Ảnh người dùng cho thấy `/holidays` giữ cổng 5173, tiêu đề đã được React cập nhật nhưng không có giao diện. Ảnh không chứa lỗi Console nên chưa xác nhận được ngoại lệ cụ thể trên máy người dùng.

Đã tái hiện hai lỗi trong source trước khi sửa:

- API `/api/holidays` trả `null`: `Cannot read properties of null (reading 'length')`.
- Gói kỳ nghỉ có `tags: null`: `p.tags is not iterable`.

Cả hai làm root React bị rỗng, chỉ còn màu nền giống ảnh.

#### Thay đổi

- `readHolidayCatalog`: kiểm tra danh sách trước khi render; các mảng mô tả null/thiếu được chuẩn hóa. Không tự tạo giá, sửa tuyến hoặc ghi lại database.
- `useCatalog`: báo lỗi tiếng Việt kèm nút tải lại với dữ liệu sai định dạng hoặc thiếu giá.
- `AppErrorBoundary`: bắt lỗi render/effect React, hiện nội dung lỗi và nút thử lại thay vì nền trống. Không xóa cookie, phiên đăng nhập hoặc dữ liệu đơn.
- `bootstrap.js`: hiện thông báo dễ đọc khi tải module ứng dụng thất bại, thường gặp khi file JS/CSS của bản build không còn có sẵn.
- Trang kỳ nghỉ không khởi tạo cảnh máy bay Three.js vốn bị CSS ẩn. Ảnh, sticker, carousel và hiệu ứng CSS/Framer Motion vẫn hoạt động.
- Nginx không cache HTML; file `/assets/` thiếu trả 404 thay vì trả HTML giả làm JavaScript. Giữ bản sửa reload không mất cổng 5173.

#### Áp dụng

Bản vá `aerova-holidays-blank-page-fix.zip` gồm toàn bộ source frontend hiện tại, font, cấu hình và các tệp cần thiết để tránh chép thiếu module. Chép thư mục `frontend` và `docs` vào gốc project, đồng ý ghi đè các file tương ứng. Giữ nguyên `.env`, API key và volume database.

Trong thư mục chứa `docker-compose.yml`, chạy:

```powershell
docker compose up -d --build --pull always --no-deps --force-recreate frontend
```

Mở `http://127.0.0.1:5173/holidays` và nhấn Ctrl+F5.

Nếu dùng Vite trực tiếp, dừng phiên cũ, chạy `npm ci` rồi `npm run dev -- --host 127.0.0.1 --port 5173` trong `frontend`.

Nếu vẫn gặp lỗi, mở F12 → Console và gửi dòng đỏ đầu tiên. Với bản sửa mới, lỗi render còn được hiển thị ở mục “Xem nội dung lỗi”; lỗi dữ liệu danh mục hiện ngay trên trang. Điều này giúp xác định đúng lỗi máy người dùng thay vì suy đoán từ ảnh nền trống.

#### Kiểm tra

- 28 bài kiểm tra frontend/nghiệp vụ đạt.
- 12 trường hợp trình duyệt trên bản build production đạt: dữ liệu hợp lệ/thiếu mảng/null/sai định dạng/thiếu giá/rỗng, API không truy cập được, thử tải lại sau lỗi, lỗi React có thể phục hồi và module ứng dụng bị thiếu. Kiểm tra thông báo trên 320/390/768 px.
- Các kiểm tra trình duyệt chạy với WebGL tắt và API mẫu; không thực hiện thanh toán thật hoặc đọc database người dùng.
- 43 kiểm tra Nginx đạt: reload các route giữ nguyên origin/cổng; asset, API proxy, header cache và missing JS trả 404.
- Build Vite thành công; cảnh báo bundle lớn vẫn có do Three.js và cấu trúc ứng dụng hiện tại.
- Backend và Docker Compose không thay đổi.

Kết quả: `docs/holidays-blank-page-results.json`.

---

<a id="source-readme-holidays-blank-page-txt"></a>

## README-HOLIDAYS-BLANK-PAGE.txt

AEROVA — SỬA TRANG KỲ NGHỈ BỊ TRỐNG

Chép frontend/ và docs/ vào gốc project, đồng ý ghi đè các file tương ứng.
Không thay .env hoặc API key; không xóa volume database.
Bản vá kèm toàn bộ frontend/src và font để tránh thiếu module khi chép.
Chạy trong thư mục chứa docker-compose.yml:
docker compose up -d --build --pull always --no-deps --force-recreate frontend
Mở http://127.0.0.1:5173/holidays, nhấn Ctrl+F5.
Chi tiết: docs/HOLIDAYS-BLANK-PAGE-FIX.md

---

<a id="source-readme-vietnamese-txt"></a>

## README-VIETNAMESE.txt

AEROVA — BẢN VÁ TIẾNG VIỆT

Chép frontend/ và docs/ vào thư mục project, đồng ý ghi đè file tương ứng.
Chép cả public/fonts; không thay .env và không xóa volume database.
Trong thư mục chứa docker-compose.yml, chạy:
docker compose up -d --build --pull always
Sau đó mở http://localhost:5173 và nhấn Ctrl+F5.
Chi tiết: docs/VIETNAMESE-UI.md
