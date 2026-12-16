# Tài xế và đưa đón sân bay

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [FLIGHT-TRANSFER.md](#source-flight-transfer-md)
- [docs/TRANSFER-REGIONS-KM.md](#source-docs-transfer-regions-km-md)
- [docs/DRIVER-QUEUE-UPDATE.md](#source-docs-driver-queue-update-md)
- [DRIVER-NAVIGATION.md](#source-driver-navigation-md)


---

<a id="source-flight-transfer-md"></a>

## FLIGHT-TRANSFER.md

### Đặt xe sân bay từ vé đã thanh toán

#### Cách chạy

Giữ nguyên `.env`, cùng project Compose và volume DB cũ. Trong thư mục `airline-project`:

```powershell
docker compose up -d --build
```

Mở http://localhost:5173. Không dùng `docker compose down -v` nếu muốn giữ dữ liệu.

Đăng nhập tài khoản demo `user@aerova.demo` / `UserDemo123!`, mở **Chuyến đi của tôi**, chọn vé đã xác nhận, bấm **Đặt xe ra sân bay** hoặc **Đặt xe đón tại…** ở từng chặng. Cũng có thể mở **Đặt xe sân bay** rồi chọn vé trong danh sách.

Vé demo khứ hồi được tạo theo ngày seed lần đầu. Nếu đã quá lịch bay, hãy đặt/thanh toán một vé tương lai mới rồi thử tính năng. Không tự dời ngày của các vé lịch sử.

#### Luồng mới

1. Chọn một chặng của vé đã thanh toán và chiều đưa đón.
2. Hệ thống lấy mã chuyến, sân bay, giờ khởi hành/hạ cánh, số hành khách và thông tin liên hệ từ DB.
3. Khách chọn khu vực/địa chỉ đón hoặc trả, số vali lớn và hành lý nhỏ. Số khách giữ nguyên theo toàn bộ chặng vé; chưa hỗ trợ chia nhóm khách của một vé thành nhiều xe.
4. Hệ thống tính giờ đón và gợi ý xe đủ sức chứa với giá thấp nhất trong những loại phù hợp. Khách có thể chọn loại khác trong danh sách.
5. Xác nhận yêu cầu; tài xế phù hợp nhận chuyến. Khách thanh toán sau khi hoàn thành như luồng cũ.

| Nội dung | Nhà → Sân bay | Sân bay → Điểm đến |
|---|---|---|
| Sân bay | `origin` của chặng vé | `destination` của chặng vé |
| Địa chỉ tự điền | Nhà ga đi của sân bay | Nhà ga đến của sân bay |
| Khách nhập | Khu vực và địa chỉ đón | Khu vực và địa chỉ trả |
| Số khách | `flight_bookings.passengers` | `flight_bookings.passengers` |
| Giờ đón đề xuất | Giờ bay − 120 phút − thời gian di chuyển ước tính | Giờ hạ cánh + 45 phút |

Thời gian di chuyển hiện tính theo tuyến mẫu: `max(20, ceil(km × 2) + 15)` phút, tương ứng giả định 30 km/h và 15 phút đệm. Đây là quy tắc demo cho các tuyến nội địa đang phục vụ, không phải khuyến nghị chung của hãng bay hay dữ liệu giao thông trực tiếp. Lịch hiển thị theo giờ Việt Nam; phép tính hỗ trợ qua nửa đêm/đổi ngày. Vẫn yêu cầu đặt trước giờ đón ít nhất 2 giờ.

Vé khứ hồi có hai chặng riêng, mỗi chặng có thể tạo một yêu cầu mỗi chiều. Ví dụ HAN → DAD: đưa ra HAN hoặc đón tại DAD; chặng về DAD → HAN: đưa ra DAD hoặc đón tại HAN.

#### Kiểm tra ở backend

- Chỉ chủ vé dùng được vé đó; không nhận vé người khác qua ID tự sửa.
- Chỉ chặng CONFIRMED có thanh toán SUCCEEDED; vé hủy/hoàn tiền hoặc chuyến bay bị hủy không đủ điều kiện.
- Vé có thay đổi lịch bay đang chờ phản hồi phải được xác nhận ở phần vé trước.
- Sân bay/khu vực phải thuộc phạm vi hỗ trợ, tuyến phải đúng sân bay.
- Các trường sân bay, số khách, ngày/giờ và giá do backend tính lại; không tin dữ liệu tự điền từ trình duyệt.
- Bảng giá, phiên bản lịch bay và ID chuyến bay được đối chiếu lúc lưu. Nếu đã đổi giá/đổi chuyến sau khi xem gợi ý, trả 409 và yêu cầu tải lại.
- Chặn yêu cầu trùng cùng chặng và chiều nếu yêu cầu trước chưa hủy, kể cả yêu cầu đã hoàn thành. Cho phép đặt lại sau khi hủy yêu cầu cũ.
- Các thao tác tạo/sửa dùng transaction và khóa nghiệp vụ chung với đặt vé/điều hành; kiểm tra trùng và ghi DB trong cùng khóa.
- Chỉ chủ chuyến sửa yêu cầu đang WAITING_DRIVER và đúng `version`.
- API chỉnh sửa thủ công cũ không được ghi đè thông tin một chuyến đã liên kết vé.
- Xe quá ít ghế hoặc không đủ dung lượng hành lý bị loại khỏi gợi ý và bị từ chối khi gửi trực tiếp API.

#### Khi lịch bay thay đổi sau khi đặt xe

Bản chụp lịch bay được lưu cùng yêu cầu xe. Lúc xem, nhận chuyến hoặc bắt đầu phục vụ, backend đối chiếu lại vé/lịch hiện tại.

- Lịch đổi, đổi chặng, hủy vé, hoàn tiền hoặc phát sinh ảnh hưởng cần xử lý: hiện cảnh báo cho khách/Admin; không để tài xế mới nhận theo lịch cũ.
- Yêu cầu còn đang chờ: khách vào **Sửa yêu cầu**, tải lại vé/bảng giá và xác nhận lịch mới.
- Đã phân tài xế: liên hệ Admin để hủy hoặc mở lại sau khi trao đổi các bên. Không tự đổi giờ tài xế đã nhận.
- Nếu đã chở khách, tài xế vẫn được hoàn thành chuyến; không chặn kết thúc một chuyến xe thực tế chỉ vì vé vừa thay đổi.
- Không tự hủy chuyến xe khi hủy vé; cần xử lý riêng. Trạng thái và giá lịch sử được giữ để đối soát.

#### Gợi ý xe và hướng AI

Bản này dùng **quy tắc sức chứa và so sánh giá**, không có mô hình ML đã huấn luyện. Không báo độ chính xác giả hoặc gọi việc học lại nhãn của quy tắc là AI đã được kiểm chứng.

Dung lượng mẫu: 1 vali lớn = 2 đơn vị; 1 hành lý nhỏ = 1 đơn vị.

| Loại xe | Số khách tối đa | Đơn vị hành lý tối đa |
|---|---:|---:|
| Sedan | 3 | 4 |
| SUV | 4 | 6 |
| MPV | 6 | 8 |
| Van | 14 | 20 |

Đây là cấu hình phân loại đội xe demo, không đại diện cho mọi mẫu xe ngoài thực tế. Khi nhận chuyến liên kết vé, hệ thống còn đối chiếu sức chứa của tài xế đã đăng ký: số khách, tổng hành lý quy đổi, ghế trẻ em, vùng phục vụ và xung đột lịch. Gợi ý loại xe không đảm bảo ngay lúc đó có tài xế sẵn sàng.

`vehicle_recommendation` lưu phương pháp, loại gợi ý/đã chọn, dung lượng hành lý và các giá lựa chọn tại lúc đặt. Kết hợp với bảng chuyến, thanh toán, đánh giá và nhật ký tài xế có thể xây dựng dữ liệu cho ML sau này. Nên thu thập thêm xác nhận xe thực tế có đủ chỗ, lý do đổi xe/hủy, thời gian tìm tài xế, chi phí và đánh giá. Tập kiểm tra nên tách theo thời gian; luôn áp dụng ràng buộc sức chứa trước khi đưa ra kết quả. Dữ liệu mẫu hiện tại chưa đủ để đánh giá một mô hình cho sử dụng thực tế.

#### Mã nguồn/API/DB

- `GET /api/transfers/flight-tickets`: các chặng đã thanh toán thuộc tài khoản hiện tại.
- `POST /api/transfers/from-flight/preview`: tính lịch, loại xe và giá.
- `POST /api/transfers/from-flight`: tạo yêu cầu gắn vé.
- `PUT /api/transfers/{id}/from-flight?version=...`: sửa yêu cầu gắn vé.
- `FlightTransferSupport.java`: quyền sở hữu vé, thông tin chuyến, giờ đón và kiểm tra thay đổi.
- `FlightTransferBooking.jsx`: biểu mẫu mới; liên kết từ từng chặng trong `BookingDetail.jsx`.
- Bổ sung `booking_id`, `flight_snapshot`, `vehicle_recommendation` và index vào `transfer_requests` ở cả H2/PostgreSQL. Schema cập nhật tự động khi backend khởi động, không cần xóa DB.
- Giữ API tạo xe thủ công cũ để tương thích dữ liệu/demo/client cũ; giao diện đặt mới dùng hoàn toàn API theo vé. Các chuyến cũ không liên kết vé vẫn có thể xem/sửa qua biểu mẫu cũ.
- Phần thống kê Admin từ DB của bản trước được giữ nguyên.

#### Kết quả kiểm tra

- Toàn bộ **83 tests backend đạt**, 0 failures, 0 errors; gồm 12 tests mới cho liên kết vé/đưa đón.
- Build backend và frontend thành công.
- Kiểm tra Chromium với API thật và DB H2 demo: liên kết từ vé tự chọn đúng chặng, tạo hai chiều, đổi hành lý đổi loại xe đề xuất, sửa yêu cầu liên kết và mobile không tràn ngang. Không có JavaScript page error.
- Ảnh trong `docs/flight-transfer-outgoing-desktop.png` và `docs/flight-transfer-arriving-mobile.png`.
- Môi trường kiểm tra dùng Java 17/H2; cấu hình dự án/Docker vẫn Java 21. Chưa chạy trực tiếp PostgreSQL Docker trong môi trường này; cần xác nhận trên máy bạn bằng lệnh phía trên.

---

<a id="source-docs-transfer-regions-km-md"></a>

## docs/TRANSFER-REGIONS-KM.md

### Cập nhật đưa đón: vùng hoạt động và giá theo km

#### Nghiệp vụ

- Khách đặt xe → tìm tài xế cùng vùng → tài xế nhận → đang đến → đã đến → **Khách đã lên xe** → hoàn thành → khách thanh toán demo/đánh giá. Không tạo hoặc yêu cầu mã đón. Không cho bỏ qua trạng thái hoặc cập nhật đơn của tài xế khác. Giấy tờ vẫn được che, ví dụ `123***89`.
- Hồ sơ tài xế chọn một vùng: Hà Nội (`HAN`), TP. Hồ Chí Minh (`SGN`), Đà Nẵng (`DAD`), Phú Quốc (`PQC`), Đà Lạt – Liên Khương (`DLI`). Đây là vùng khai thác sân bay, không phải bộ dữ liệu ranh giới hành chính.
- Khách chọn vùng/sân bay và tuyến trong vùng ở cả hai chiều. Backend kiểm tra `pickupRegion`, `airport`, `routeId` thuộc cùng vùng. Tài xế chỉ thấy và nhận đơn có vùng đón khớp vùng đăng ký. Những điều kiện loại xe, số khách, hành lý, ghế trẻ em, bằng lái và lịch bận vẫn áp dụng.
- Đổi vùng hồ sơ cần admin duyệt lại; hồ sơ trở về PENDING và tắt nhận chuyến. Không cho sửa khi còn chuyến đang nhận.

#### Giá theo km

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

#### Quãng đường và giới hạn

**19 tuyến có km mẫu để kiểm tra nghiệp vụ, không phải số km đo trực tiếp từ địa chỉ hoặc GPS.** Tên các khu vực như Cầu Giấy, Hoàn Kiếm, Quận 1 là nhãn vùng phục vụ. Dữ liệu nằm tại `backend/src/main/java/com/airline/service/transfer/TransferRoutes.java`. Giao diện ghi rõ nguồn tuyến mẫu; backend trả danh mục qua `/api/transfers/rates`. Khách cần chọn đúng vùng và nhập địa chỉ chi tiết thuộc tuyến; hiện chưa tự kiểm chứng vị trí của địa chỉ nhập tự do. Khi tích hợp bản đồ thật, cần geocode địa chỉ, xác minh vùng ở backend, tính đường đi bằng routing API rồi tạo báo giá trước khi đặt. Không dùng khoảng cách đường chim bay làm km đường bộ.

#### Cập nhật project đã có database

1. Sao lưu DB và khóa `document.key`; giữ `.env`, tên Compose project và volume hiện tại.
2. Cập nhật `frontend/src` và `backend/src` từ bản ZIP, kèm các thư mục test/docs tương ứng. Dùng cấu trúc user/admin/shared của bản trước.
3. Tại thư mục có `docker-compose.yml`, chạy:

```bash
docker compose up -d --build --pull always
```

Giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081, timezone Asia/Ho_Chi_Minh. Không cần xóa volume hay seed lại.

`schema-postgres.sql` và `schema.sql` có các lệnh `ADD COLUMN IF NOT EXISTS`; Spring SQL init chạy lúc khởi động. Thêm `pickup_region`, `route_id`, `distance_km`, `fare_snapshot` vào đơn; thêm 4 cột đơn giá/km vào bảng giá. Không cập nhật lại giá, trạng thái hay dữ liệu thanh toán của đơn cũ. Đơn cũ chưa có km hiển thị giữ giá đã chốt; vùng đón dùng sân bay cũ. Các cột mã đón và giá cố định cũ được giữ để tương thích DB, không còn dùng để tính giá mới.

#### Dữ liệu thử

- Khách: `user@aerova.demo` / `UserDemo123!`.
- Tài xế Hà Nội: `driver@aerova.demo` / `DriverDemo123!`; xe MPV.
- Tài xế Đà Nẵng chờ duyệt: `pending.driver@aerova.demo` / `DriverDemo123!`. Admin duyệt rồi tài xế bật sẵn sàng.
- Admin: `admin@aerova.demo` / `AdminDemo123!`.

Đặt cùng ngày tương lai hai đơn Hà Nội và Đà Nẵng, xe MPV: tài xế Hà Nội chỉ thấy đơn Hà Nội. Hoàn thành đơn, thử sửa giá admin rồi thanh toán để kiểm tra tiền đã chốt. Tài khoản chỉ được seed ở profile demo; mật khẩu đã đổi thì không bị reset.

#### Kết quả kiểm tra bản này

- Backend: `mvn test`, **62/62 đạt**, trong đó 14 test đưa đón. Kiểm tra nhận đơn khác vùng ở cả hai chiều, sửa vùng cần duyệt lại, không tin km/giá từ client, giữ chi tiết giá của đơn, không thanh toán trước hoàn thành, thanh toán lặp không ghi nhận hai lần và tương thích đơn cũ.
- Frontend: build thành công; 16/16 test hiện có đạt. Vite vẫn báo bundle lớn, không phải lỗi build.
- Trình duyệt: đặt MPV Cầu Giấy 28,5 km giá 613.000đ; chuyển sang TP.HCM làm trống tuyến/địa chỉ cũ; giá tuyến Quận 1 đúng 244.000đ; nhận xe và hoàn thành không nhập mã; admin đổi MPV lên 19.000đ/km rồi thanh toán đơn cũ vẫn 613.000đ; kiểm tra form vùng tài xế và giao diện 390px. Không có lỗi JavaScript chưa xử lý.
- Kiểm thử backend dùng Java 17 với `-Djava.version=17`, H2; cấu hình project/Docker giữ Java 21. Chưa chạy Docker/PostgreSQL thực tế trong môi trường kiểm tra này.

---

<a id="source-docs-driver-queue-update-md"></a>

## docs/DRIVER-QUEUE-UPDATE.md

### Danh sách nhận chuyến và bộ lọc trạng thái tài xế

#### Vì sao cùng Hà Nội nhưng chưa nhận được đơn?

Cùng vùng là một điều kiện. Form đặt xe mặc định Sedan, còn `driver@aerova.demo` đăng ký MPV. Hệ thống yêu cầu đúng loại xe mà khách chọn, đủ số khách, đủ hành lý, có ghế trẻ em nếu yêu cầu, tài xế được duyệt/bằng lái còn hạn và bật sẵn sàng. Tài xế không nhận hai chuyến cách giờ đón dưới 3 giờ; không nhận đơn đã qua giờ đón hoặc đơn do chính mình đặt.

Bản này không tự đổi Sedan thành MPV hay sửa giá/xe của khách. Thay đổi là đưa nguyên nhân trước đây bị ẩn ra giao diện để khách và tài xế biết cách xử lý.

#### Giao diện mới

- **Chuyến đang mở phù hợp:** các đơn có thể nhận, kèm số lượng và nút Làm mới danh sách.
- **Cùng khu vực nhưng chưa thể nhận:** mở rộng để xem từng đơn và lý do cụ thể: sai loại xe, trùng lịch, quá giờ đón, tạm nghỉ, thiếu chỗ/hành lý/ghế trẻ em. Nút nhận bị vô hiệu hóa và API vẫn kiểm tra lại. Không hiển thị điện thoại, tên khách hay địa chỉ chi tiết cho tài xế chưa nhận đơn; không hiển thị đơn ngoài vùng.
- **Chuyến của tôi:** mặc định Cần thực hiện, gồm Đã nhận / Đang đến / Đã đến / Đang chở khách. Có thêm Hoàn thành / Đã hủy / Tất cả. Mỗi bộ lọc có số lượng, trạng thái rỗng và phân trang 6 chuyến/trang. Chuyến đang làm xếp giờ đón sớm trước; lịch sử hoàn thành/hủy xếp mới trước.
- Chuyển trạng thái sẽ cập nhật số lượng và nhóm của chuyến; làm mới tự động mỗi 15 giây hoặc bấm Làm mới danh sách.

#### Thử lại đúng tình huống đã báo

1. Khách `user@aerova.demo` / `UserDemo123!` đặt xe Hà Nội, chọn Sedan, ngày tương lai không trùng lịch mẫu.
2. Đăng nhập `driver@aerova.demo` / `DriverDemo123!` ở trình duyệt riêng. Mở nhóm cùng khu vực chưa thể nhận: thấy đơn và lý do khách chọn Sedan, tài xế đăng ký MPV.
3. Khách mở đơn đang chờ → Sửa yêu cầu → đổi MPV → xem giá mới → Lưu thay đổi. Tài xế bấm Làm mới danh sách; nếu đủ các điều kiện khác, đơn chuyển sang nhóm phù hợp và nhận được.
4. Thực hiện từng bước đến Hoàn thành; kiểm tra đơn di chuyển qua từng bộ lọc, số lượng thay đổi và lịch sử được phân trang.

Nếu đã đặt MPV nhưng vẫn chưa nhận được, đọc lý do hiển thị: ví dụ thời điểm đón trùng chuyến mẫu. Không cần xóa hoặc sửa tay database.

#### API và cập nhật

Thêm `GET /api/driver/opportunities` trả `available`, `unavailable`, `message`. API cũ `/api/driver/available` vẫn trả danh sách đơn đủ điều kiện. Các điều kiện loại xe dùng chung giữa danh sách lý do và thao tác nhận để tránh lệch logic. Chỉ hồ sơ đã duyệt và bằng lái hợp lệ được xem danh sách khu vực; hồ sơ khác nhận thông báo trạng thái.

Bản này không đổi schema database. Thay mã nguồn frontend/backend, giữ `.env` và volume, chạy `docker compose up -d --build --pull always`.

#### Kiểm tra

- 16/16 test backend đưa đón đạt, bao gồm phân vùng, giải thích sai xe, không lộ dữ liệu khách, tạm nghỉ, trùng lịch, đổi xe trước khi nhận, giá/km và thanh toán. Bộ kiểm thử tách địa chỉ IP giả giữa các kịch bản đăng nhập độc lập để không cộng dồn giới hạn đăng nhập; cơ chế giới hạn thật giữ nguyên.
- 18/18 test frontend đạt; build thành công (cảnh báo bundle lớn như trước).
- Trình duyệt: tái hiện Sedan ở Hà Nội bị lệch hồ sơ MPV, kiểm tra lý do và nút bị khóa; khách sửa MPV thì nhận được; từng trạng thái xuất hiện đúng bộ lọc; phân trang lịch sử và nhóm rỗng đúng; không tràn ngang ở 390px, không lỗi JavaScript chưa xử lý.
- Backend kiểm tra bằng H2 và Java 17 override; cấu hình project/Docker vẫn Java 21. Chưa chạy Docker/PostgreSQL thực tế trong lần này.

---

<a id="source-driver-navigation-md"></a>

## DRIVER-NAVIGATION.md

### Điều hướng tài xế

- `/api/driver/access` trả `registered`, `status`, `approved` của chính tài khoản. API không trả căn cước, bằng lái hay ảnh giấy tờ.
- Tài khoản thường không thấy menu tài xế ở thanh bên và dropdown. Lối đăng ký chỉ nằm trong **Tài khoản của tôi** để menu gọn hơn.
- Người đã nộp hồ sơ thấy **Hồ sơ tài xế** để xem tình trạng duyệt. Chỉ trạng thái `APPROVED` mới thấy **Khu vực tài xế** và **Doanh thu & đánh giá**.
- Đi thẳng tới `/driver/jobs` hay `/driver/dashboard` khi chưa được duyệt sẽ chuyển về hồ sơ đăng ký. Backend vẫn kiểm tra quyền với mỗi API nghiệp vụ tài xế.
- Sau khi nộp hồ sơ, menu cập nhật ngay; khi admin duyệt ở phiên khác, quay lại tab sẽ tải lại trạng thái.
