# Chuyến bay, đặt vé và thanh toán

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [FLIGHT-DISCOVERY.md](#source-flight-discovery-md)
- [docs/BOOKING-V2.md](#source-docs-booking-v2-md)
- [docs/TICKET-BUSINESS.md](#source-docs-ticket-business-md)
- [docs/FLIGHT-OPERATIONS.md](#source-docs-flight-operations-md)
- [docs/HOLIDAY-PAYMENTS.md](#source-docs-holiday-payments-md)
- [docs/COMMERCE-UPDATE.md](#source-docs-commerce-update-md)
- [ADMIN-STATISTICS.md](#source-admin-statistics-md)
- [docs/ANALYTICS-INTERACTIVE.md](#source-docs-analytics-interactive-md)
- [CUSTOMER-JOURNEYS.md](#source-customer-journeys-md)
- [HOLIDAY-SOCIAL-CARDS.md](#source-holiday-social-cards-md)


---

<a id="source-flight-discovery-md"></a>

## FLIGHT-DISCOVERY.md

### Tìm chuyến, chờ lịch bay và đánh giá AEROVA

#### Tìm chuyến theo ngày giờ

Trang **Chuyến bay** cho phép chọn sân bay đi/đến, ngày đi hoặc khứ hồi, khung giờ cất cánh theo giờ Việt Nam, ngân sách tối đa mỗi khách và thứ tự hiển thị. Các kiểu sắp xếp: cất cánh, giá, thời lượng, điểm đánh giá tuyến. Danh sách chỉ gồm chuyến đang mở, còn ghế và cách giờ khởi hành tối thiểu một giờ. Nhãn điểm là trung bình từ **những vé đã bay và được đánh giá trên cùng tuyến**, không phải đánh giá riêng chuyến sắp bay.

Phần **Mọi người đang bay đến đâu?** hiển thị tối đa sáu tuyến theo số hành khách từ các booking `CONFIRMED` có thanh toán `SUCCEEDED` trong 90 ngày qua. Vé hủy hoặc hoàn không được tính. Bấm tuyến sẽ điền ngay sân bay đi và đến vào biểu mẫu tìm kiếm; ngày và bộ lọc vẫn do khách kiểm soát. Không có doanh số thật thì phần này hiển thị trạng thái trống, không dựng số liệu giả.

Nếu bộ lọc không trả về chuyến, khách nhấn **Báo tôi khi có chuyến**. Bản ghi theo dõi lưu tuyến, ngày, hai đầu khoảng giờ và ngân sách tùy chọn vào `flight_watches`. Khi admin tạo/sửa chuyến hoặc lượt quét nền 30 giây phát hiện chuyến phù hợp còn ghế, hệ thống chuyển yêu cầu sang `MATCHED` và gửi **một thông báo trong tài khoản** có liên kết giữ nguyên khung giờ và ngân sách trên trang đặt vé. Giá và ghế được kiểm tra lại khi khách bấm đặt. Có thể hủy yêu cầu đang chờ ngay cả khi tuyến đã xuất hiện chuyến; yêu cầu quá giờ chuyển `EXPIRED`.

#### Đánh giá chuyến bay và xe đưa đón

Khách chỉ gửi một đánh giá cho mỗi chặng vé **của mình**, đã thanh toán thành công, trạng thái xác nhận và thời gian đến đã qua. Biểu mẫu ở chi tiết vé gồm điểm trải nghiệm, điểm thoải mái và nhận xét. Admin xem đánh giá tại **Đánh giá**. Đánh giá xe đã có sẵn trên chi tiết chuyến xe hoàn tất, gồm điểm tài xế và chất lượng chuyến đi.

Ngay ở phần chọn chuyến, khách có thể mở **Đọc đánh giá chuyến bay** để xem điểm trung bình toàn tuyến và tối đa 12 nhận xét mới nhất đã được đồng ý chia sẻ. Biểu mẫu đánh giá có ô chọn chia sẻ (mặc định tắt). API công khai không trả tên khách, tài khoản hoặc mã đặt chỗ; email và số điện thoại có trong bình luận được che. Các nhận xét cũ của khách giữ riêng tư. Nhận xét demo do seed tạo được mở công khai để thử luồng.

Trong môi trường demo, seed thêm đánh giá chuyến bay từ các booking mẫu thực sự đã thanh toán và có thời gian hạ cánh trong quá khứ. Seed kiểm tra `booking_id` nên chạy lại không nhân đôi. Đánh giá của booking do khách tạo mới chỉ mở sau thời gian đến; không mở sớm để tránh phản hồi sai thời điểm.

#### Phân tích phản hồi tài xế

Admin xem điểm trung bình, số lượt đánh giá thấp và nhấn **Xem phân tích**. Khi có ít nhất ba đánh giá và `OPENROUTER_API_KEY` đã được cấu hình, backend chỉ gửi điểm và nhãn chủ đề rút ra từ tối đa 12 nhận xét để mô hình tóm tắt. Không gửi nguyên văn bình luận, tên khách, biển số hay số giấy tờ. Điểm và hướng gợi ý được tính theo quy tắc trong backend; nếu AI chưa cấu hình hoặc lỗi, giao diện ghi rõ là tổng hợp theo quy tắc.

Nút **Phân tích đánh giá tài xế** có trực tiếp trên từng card tại **Admin → Tài xế**. Kết quả hiển thị trong chính card đó. Card chưa có đánh giá vô hiệu hóa nút; admin vẫn có màn đánh giá tập trung để đưa ra quyết định sau khi xem xét.

Sau khi xem xét, **admin tự chọn** gửi lời khen hoặc góp ý tới tài xế. Hành động ghi vào `driver_review_actions` cùng người duyệt, số đánh giá và điểm tại lúc duyệt; tài xế nhận thông báo và xem lại ở tab **Đánh giá của khách** trên dashboard. Cần ít nhất ba đánh giá, cùng loại quyết định cho cùng tập đánh giá không được gửi lặp trong bảy ngày. AI không tự kỷ luật tài xế.

#### Kiểm tra trong bản demo

1. Từ thư mục project, chạy `docker compose up -d --build --pull always`. Cấu hình mặc định giữ PostgreSQL host `5433`, backend `8080`, frontend `5173`, Adminer `8081`, timezone `Asia/Ho_Chi_Minh`.
2. Đăng nhập tài khoản khách demo và thử bấm một tuyến trong **Mọi người đang bay đến đâu?**. Đọc đánh giá công khai ngay dưới tiêu đề kết quả, đổi thứ tự sang giá thấp, bay nhanh, đánh giá tuyến; thay giờ và ngân sách để kiểm tra kết quả.
3. Chọn một ngày tương lai và khung giờ chưa có chuyến, đăng ký báo chuyến. Trong tài khoản admin, tạo chuyến đúng tuyến/ngày/giờ và giá không vượt ngân sách. Tải lại thông báo tài khoản khách và bấm liên kết để đặt vé; yêu cầu chờ chuyển sang `MATCHED`.
4. Mở phần **Đánh giá** của admin để xem đánh giá chuyến bay mẫu, đánh giá xe, phân tích tài xế và thử gửi phản hồi duyệt tay. Kiểm tra thông báo trong tài khoản tài xế.

Schema H2 và PostgreSQL được cập nhật bằng `CREATE TABLE IF NOT EXISTS`/`ALTER TABLE ... IF NOT EXISTS`, nên có thể nâng cấp database demo hiện tại mà không xóa volume.

---

<a id="source-docs-booking-v2-md"></a>

## docs/BOOKING-V2.md

### AEROVA — Flight Booking V2 & tài khoản tài xế

> Bản điều hành 22/09/2026 bổ sung giá riêng theo hạng, đổi lịch, đổi chuyến và hoàn tiền do thay đổi lịch. Xem [FLIGHT-OPERATIONS.md](BOOKING.md#source-docs-flight-operations-md); mức Business 180% bên dưới là mặc định cho chuyến chưa được admin đặt giá riêng.

#### Chạy và đăng nhập

Windows: chạy chế độ demo theo hướng dẫn SETUP. Hoặc mở hai terminal:

```sh
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=demo
```

```sh
cd frontend
npm ci
npm run dev
```

Mở http://localhost:5173/login. Yêu cầu Node.js 22.12+ hoặc 24, Maven 3.9+, JDK 21. Có thể dùng JDK 17 với `-Djava.version=17` cho Maven.

Khi chép bản cập nhật vào thư mục cũ, chạy lại `npm ci` trong `frontend` để cài thư viện QR mới; script demo cũng tự cài khi thiếu thư viện này.

| Vai trò | Email | Mật khẩu demo |
|---|---|---|
| Khách | user@aerova.demo | UserDemo123! |
| Tài xế có dữ liệu ba tháng | driver@aerova.demo | DriverDemo123! |
| Tài xế thứ hai | driver2@aerova.demo | DriverDemo123! |
| Quản trị | admin@aerova.demo | AdminDemo123! |

Demo dùng DB riêng `backend/data/aerova-demo`. Không dùng tài khoản, giấy tờ hoặc thông tin thanh toán thật. Seed bổ sung chạy một lần, không xóa dữ liệu trước đó; lịch bay được tạo tương đối với ngày khởi tạo demo. Nếu DB demo đã cũ và hết lịch bay, sao lưu rồi đổi tên riêng các tệp DB `aerova-demo*` khi backend đã dừng để tạo bộ mẫu mới. Không xóa DB chính hoặc khóa mã hóa.

#### Flight Booking V2

1. Vào `/flights`, chọn một chiều/khứ hồi, điểm đi/đến và ngày.
2. Chọn chuyến, nhập liên hệ và 1–9 hành khách từ 2 tuổi. Giấy tờ demo gồm 6–20 chữ/số; lưu mã hóa phía server, không trả về API chi tiết.
3. Chọn hạng vé riêng cho từng chặng và ghế theo thứ tự hành khách. Sơ đồ demo 120 ghế: 18 Business, 102 Economy. Economy theo giá niêm yết, Business bằng 180%, tính và làm tròn số nguyên tại server.
4. Xác nhận để giữ ghế 15 phút. PNR đại diện cả hành trình; chặng về phải ngược tuyến và cách giờ đến chặng đi hơn 2 giờ.
5. Thử kịch bản thanh toán thành công, thất bại hoặc hủy thao tác. Thất bại không tạo doanh thu và không gia hạn giữ chỗ. Thanh toán thành công tạo vé QR và biên nhận cho từng chặng.
6. Mở `/my-trips` để lọc theo PNR/tên/trạng thái, xem chi tiết, in vé/lưu PDF bằng trình duyệt. Mã QR chỉ dùng nội bộ: đăng nhập chủ vé hoặc admin mới kiểm tra được. Không phải vé lên máy bay.
7. Từ vé đã xác nhận, chọn “Đặt xe ra sân bay”: điền sẵn sân bay, mã chuyến và giờ đón đề xuất trước giờ bay 3 giờ; khách cần kiểm tra lại địa chỉ, ngày/giờ và giá xe.

Đơn phiên bản cũ được giữ riêng trong mục “Đơn vé phiên bản cũ”; thanh toán V1 và V2 dùng chung tồn ghế. Hai khách giữ cùng ghế chỉ một khách thành công. Khóa yêu cầu chống tạo đơn lặp; cùng khóa nhưng nội dung khác bị từ chối. Không thể thanh toán riêng một chặng V2 qua API V1.

Đơn hết hạn được giải phóng khi gọi API và bởi tác vụ nền mỗi 30 giây (bắt đầu sau 60 giây). Các thay đổi ghế/thanh toán/hủy đều trong giao dịch DB; gọi lại không trừ ghế hoặc hoàn tiền hai lần.

##### Chính sách hủy demo

| Thời điểm so với chuyến đầu tiên | Phí |
|---|---|
| Chưa thanh toán | Miễn phí, trả ghế |
| Từ 24 giờ trở lên | Economy 20%; Business 10% trên từng chặng |
| Từ 4 giờ đến dưới 24 giờ | 50% mỗi chặng |
| Dưới 4 giờ | Không cho hủy vé đã thanh toán |

Hủy toàn bộ hành trình, không hủy riêng từng khách/chặng. Hiển thị phí, số tiền hoàn và yêu cầu xác nhận trước khi hủy. Tiền hoàn có bản ghi riêng, biên nhận gốc được giữ; QR mất hiệu lực và ghế được trả. Đây là quy tắc mô phỏng, không đại diện chính sách hãng bay.

`app.demo-payments=false` tắt thanh toán/hoàn tiền demo. Chưa kết nối cổng thanh toán thật, ngân hàng, GDS hay hệ thống xuất vé hãng bay.

#### Tài xế, doanh thu và đánh giá

- `/admin/drivers`: mỗi thẻ có số cuốc đã nhận, cuốc hoàn thành, số đánh giá, điểm tài xế và điểm chất lượng; liên kết xem báo cáo từng tài xế. Giữ nguyên kiểm tra/duyệt hồ sơ.
- `/driver/dashboard`: chọn tháng; tổng doanh thu đã thanh toán, số cuốc nhận/hoàn thành, cuốc hủy/bàn giao, tiền của chuyến hoàn thành chưa được thanh toán; so sánh tháng trước và biểu đồ theo ngày.
- “Doanh thu chi tiết”: từng giao dịch và xuất CSV theo tháng.
- “Nhật ký hoạt động”: lọc loại và ngày trong tháng; ghi nhận nhận cuốc, thay đổi trạng thái, hoàn thành, hủy/bàn giao, thanh toán, đánh giá, cập nhật duyệt hồ sơ và sẵn sàng.
- “Đánh giá của khách”: tên khách, cuốc, ngày, nhận xét, điểm tài xế/chất lượng; lọc số sao. Khách chỉ được đánh giá chuyến của mình sau khi hoàn thành, một lần mỗi chuyến.
- `/driver/jobs`: hiện thống kê tổng và liên kết tới báo cáo.

##### Định nghĩa số liệu

- **Cuốc đã nhận:** số mã chuyến khác nhau có sự kiện ACCEPTED của tài xế, kể cả cuốc sau đó bàn giao. Không phải số cuốc hoàn thành. Nhận lại cùng một cuốc không làm tăng số cuốc tổng.
- **Cuốc hoàn thành:** cuốc đã hoàn thành do tài xế phụ trách; số theo tháng dựa vào ngày hoàn thành.
- **Số đánh giá/điểm trên thẻ:** toàn bộ thời gian; tab đánh giá chỉ lấy đánh giá phát sinh trong tháng chọn. Chưa có đánh giá thì hiển thị “—”, không tự cho 5 sao.
- **Doanh thu tài xế:** tổng cước đã thanh toán thành công của các cuốc được giao, theo ngày thanh toán ở múi giờ Asia/Ho_Chi_Minh. Chưa trừ phí nền tảng/chi phí vận hành; không phải ví hay tiền có thể rút. Khoản chưa thanh toán dựa theo tháng hoàn thành nên có thể khác tháng doanh thu.
- **Doanh thu admin:** tiền thu thành công trừ tiền hoàn, theo ngày phát sinh từng giao dịch. Có thể âm vào ngày chỉ có tiền hoàn. “Đơn phát sinh” đếm đơn vé theo chặng, không phải số PNR.
- **Tăng trưởng:** so với kỳ trước; không có mẫu số (kỳ trước bằng 0) hiển thị “—”.

Phân quyền ở server: tài xế chỉ xem dữ liệu của chính mình; admin được xem báo cáo tài xế khác. Không trả số giấy tờ hay dữ liệu liên hệ riêng của khách trong báo cáo.

#### Dữ liệu mẫu bổ sung

- Chuyến bay chiều về cho sáu đường bay demo trong 30 ngày tới.
- Một đơn V2 khứ hồi đã thanh toán demo cho `user@aerova.demo` (khi demo payment bật).
- 12 cuốc hoàn thành trải trên tháng hiện tại và hai tháng trước, 9 giao dịch, 12 đánh giá; cố ý để 3 cuốc chưa trả tiền để kiểm tra số liệu.
- Chuyển dữ liệu cuốc cũ có tài xế sang nhật ký ACCEPTED/COMPLETED với nhãn “dữ liệu lịch sử”. Không thể khôi phục đầy đủ các lần bàn giao trước khi có V2.
- Các tài khoản, giao dịch, đánh giá và thông báo mẫu của bản trước vẫn được giữ.

#### Kiểm thử

```sh
cd backend
mvn test
```

```sh
cd frontend
node --test tests/*.test.mjs
npm run build
```

Test V2 bao gồm giữ ghế khứ hồi, giá hạng vé, mã hóa giấy tờ, idempotency, validation, tranh chấp ghế đồng thời, quyền chủ vé/admin, chống thanh toán tách chặng, thanh toán thất bại/thành công, hết hạn trả ghế, chính sách hủy, hoàn tiền/QR và đối chiếu báo cáo tài xế/admin.

#### Phạm vi tiếp theo

Trước khi dùng thật cần nối lịch bay/giá/tồn ghế từ nhà cung cấp, cổng thanh toán với webhook được xác minh, đối soát hoàn tiền, kiểm soát lưu trữ giấy tờ, migration DB có phiên bản và kiểm thử tải. Chưa triển khai các tích hợp đó trong bản này.

---

<a id="source-docs-ticket-business-md"></a>

## docs/TICKET-BUSINESS.md

### Hoàn thiện nghiệp vụ vé và mã vé

#### Sử dụng

1. Khởi động backend/frontend theo cách đang dùng. Cấu hình PostgreSQL và Docker được giữ nguyên.
2. Admin → Vé máy bay → **Tạo 1 vé demo ngẫu nhiên**. Hệ thống chọn một chuyến đang mở bán, còn ghế và khởi hành sau hơn 2 giờ; tạo 1 hành khách giả, giữ ghế và thanh toán mô phỏng qua luồng nghiệp vụ hiện có.
3. Nếu không có chuyến phù hợp, vào **Quản lý chuyến bay → Tạo chuyến**, nhập lịch tương lai và giá, rồi thử lại. Nút demo không tự tạo chuyến hoặc chỉnh lịch đang có.
4. Mở chi tiết: **PNR** là mã đặt chỗ toàn hành trình; **Mã vé AVT-…** là mã vé điện tử riêng cho từng hành khách và từng chặng.
5. Dùng ô tìm PNR/mã vé/tên ở danh sách để tìm lại đơn. Tại `/ticket-check`, nhập mã AVT để kiểm tra; QR hiện có kiểm tra cả hành trình.
6. **In vé / Lưu PDF** bao gồm các mã vé. Chỉ đơn xác nhận và không chờ xử lý thay đổi lịch mới có nút in/QR.

#### Quy tắc nghiệp vụ

- Tạo đơn → giữ ghế 15 phút → thanh toán thành công → phát hành mã vé. Đơn chờ thanh toán, giao dịch thất bại hoặc bị hủy thao tác không phát hành mã vé.
- Mỗi cặp chặng/hành khách chỉ có một mã, ràng buộc UNIQUE tại DB. Thanh toán lại hoặc tải lại không phát hành thêm hoặc thu tiền lần hai.
- Vé xác nhận cũ chưa có mã được bổ sung khi mở chi tiết/danh sách; không tạo thêm giao dịch thanh toán.
- Đổi chuyến cùng nghiệp vụ Flight Operations: giữ mã vé, cập nhật chuyến/ghế hiện tại. Vé đang chờ khách phản hồi đổi lịch tạm thời không hợp lệ khi tra cứu.
- Hủy/hoàn tiền giữ mã để đối soát nhưng tra cứu trả về không còn hiệu lực. Chủ vé và admin mới được xem/tra cứu, tài khoản khác nhận 404.
- Nút demo chỉ cho admin và yêu cầu `app.demo-payments=true` (profile Docker hiện đã lấy từ DEMO_PAYMENTS). Giao dịch và vé tạo ra thuộc tài khoản admin bấm nút, có đánh dấu demo trong lịch sử và được tính vào doanh thu demo.
- Giá, ghế và trạng thái đều xác nhận tại backend trong transaction; không nhận mã vé hoặc giá thanh toán do client tự đặt.

#### Database

- Thêm `flight_tickets` vào cả `schema.sql` (H2) và `schema-postgres.sql` (PostgreSQL).
- Thêm `holiday_orders`, `holiday_payments`, `holiday_order_events` cho phần thanh toán combo.
- Script khởi tạo dùng CREATE TABLE IF NOT EXISTS, có thể khởi động lại mà không tạo trùng bảng/mã vé. Không chạy reset database hoặc xóa Docker volume.
- Giữ file `.env`, mật khẩu và database/volume đang dùng khi cập nhật source. Không đóng gói database runtime hoặc mật khẩu môi trường.

#### API mới

- `POST /api/admin/v2/bookings/demo` với `{"requestKey":"UUID-do-client-tao"}`: tạo một vé demo. Gửi lại cùng key của cùng admin trả lại đơn cũ.
- `GET /api/v2/tickets/lookup?number=AVT-...`: kiểm tra mã vé theo quyền chủ vé/admin.
- API chi tiết đơn có `legs[].tickets[]` (ticketNumber, passengerIndex, issuedAt); danh sách có ticketNumbers.

#### Kiểm tra

Kiểm tra trình duyệt với Spring Boot + H2: tạo demo, mã giữ nguyên sau reload, tra cứu admin, chặn tài khoản khác, tìm theo mã và bố cục mobile/in. Các bài kiểm thử API bao gồm mã vé trước/sau thanh toán, tính duy nhất, trả tiền lặp, bổ sung mã cho đơn cũ, giữ mã khi đổi chuyến và vô hiệu sau hoàn tiền. Schema PostgreSQL được bổ sung tương ứng; chưa chạy kiểm thử trực tiếp với PostgreSQL của người dùng.

Kết quả bản bàn giao: 57 bài kiểm thử backend đạt, frontend production build thành công. Kiểm thử trình duyệt dùng backend thật với H2; chưa chạy PostgreSQL trực tiếp.

---

<a id="source-docs-flight-operations-md"></a>

## docs/FLIGHT-OPERATIONS.md

### Điều hành chuyến bay và xử lý vé bị ảnh hưởng

Bản tiếp theo của Flight Booking V2, ngày 22/09/2026. Giữ nguyên các chức năng đặt vé, xe sân bay, tài xế và báo cáo của bản trước.

#### Chạy bản cập nhật

Giải nén và chạy chế độ demo theo hướng dẫn SETUP trên Windows, hoặc chạy hai terminal như hướng dẫn [BOOKING-V2.md](BOOKING.md#source-docs-booking-v2-md). Cần Node.js 22.12+/24, Maven 3.9+, JDK 21; môi trường Java 17 dùng thêm `-Djava.version=17` cho Maven.

Khi nâng cấp dự án cũ: dừng backend/frontend, sao lưu thư mục `backend/data` cùng khóa mã hóa; chép mã nguồn mới, giữ DB và khóa cũ, chạy `npm ci` trong `frontend`, rồi khởi động lại. Không chạy đồng thời hai backend trên cùng DB file. `schema.sql` bổ sung cột/bảng nếu chưa có; không xóa đơn cũ. Đây vẫn là cơ chế schema cho demo, chưa thay thế migration production có phiên bản.

| Tài khoản | Mật khẩu |
|---|---|
| admin@aerova.demo | AdminDemo123! |
| user@aerova.demo | UserDemo123! |
| anh@aerova.demo | UserDemo123! |
| driver@aerova.demo | DriverDemo123! |

#### Các màn hình mới

| Đường dẫn | Chức năng |
|---|---|
| `/admin/flights` | Lọc khoảng ngày, mã chuyến/tuyến, trạng thái; xem giá theo hạng, tồn ghế và số đơn chặng đã thanh toán |
| `/admin/flights/new` | Tạo chuyến mới, giờ Việt Nam, giá Economy/Business |
| `/admin/flights/{id}` | Sửa giờ/giá/trạng thái; xem trước ảnh hưởng; xem sơ đồ ghế và lịch sử thay đổi |
| `/admin/flight-impacts` | Lọc vé bị ảnh hưởng theo mã/khách/ngày/trạng thái; xử lý yêu cầu đổi chuyến |
| `/my-trips` | Khách xem toàn bộ thông báo thay đổi lịch cho vé của mình, gồm vé phiên bản cũ |
| `/my-trips/{id}` | Xem lịch cũ/mới, lý do và chọn phương án cho hành trình V2 |

#### Quy tắc điều hành

- Chuyến mới có trạng thái **Mở bán**, khởi hành sau ít nhất 1 giờ. Giờ đến phải sau giờ đi và cách dưới 24 giờ. Giá là số nguyên VNĐ; Business không thấp hơn Economy.
- Trạng thái gồm **Mở bán**, **Hoãn / đổi lịch**, **Đã hủy**, **Hoàn thành**. Chuyến hoãn có giờ mới rõ ràng vẫn được đặt theo lịch mới nếu còn ghế và đủ thời gian.
- **Giá mới chỉ áp dụng cho đơn tạo mới.** Đơn đang giữ và đơn đã thanh toán giữ nguyên tổng tiền. Giá Business được admin đặt riêng; chuyến từ bản V2 chưa có giá riêng dùng mức 180% Economy làm mặc định.
- Mã chuyến và tuyến cố định sau khi tạo. Nếu cần tuyến khác, tạo chuyến mới. Sơ đồ cố định 120 ghế, 18 Business/102 Economy; trang admin hiện trạng thái ghế để tra cứu, chưa hỗ trợ đổi cấu hình tàu bay hoặc khóa ghế thủ công.
- Sửa giờ bay hoặc chuyển sang trạng thái hoãn tạo thông báo cho các vé còn hoạt động. Thay đổi chỉ giá không tạo yêu cầu phản hồi.
- Chỉ đánh dấu **Hoàn thành** sau giờ đến, không đồng thời sửa giờ, và không còn vé chờ phản hồi/đổi chuyến. Chuyến đã hủy/hoàn thành không được mở lại hoặc sửa trực tiếp.

##### Xem trước rồi xác nhận

Admin nhập thay đổi và lý do → “Xem trước ảnh hưởng” → xem danh sách khách/PNR, số khách, trạng thái thanh toán → “Xác nhận cập nhật chuyến bay”.

Server kiểm tra phiên bản chuyến bay và dấu vân tay danh sách vé. Nếu một admin khác sửa chuyến hoặc có đơn/thanh toán phát sinh giữa hai bước, thao tác bị chặn và yêu cầu xem trước lại. Không ghi đè âm thầm. Lịch sử lưu giờ đi/đến cũ và mới, trạng thái cũ/mới, lý do, người thực hiện và thời điểm.

#### Khách xử lý lịch bay thay đổi

| Lựa chọn / tình huống | Kết quả |
|---|---|
| Chấp nhận lịch mới | Giữ nguyên giá và ghế; mở lại QR nếu không còn thay đổi nào chờ xử lý |
| Yêu cầu đổi chuyến | Khách ghi ngày/giờ mong muốn; admin chọn chuyến khác cùng tuyến, cấp đủ ghế cùng hạng, giữ nguyên giá đã mua |
| Hoàn đủ tiền demo | Hủy toàn bộ hành trình V2 chưa bay, hoàn toàn bộ khoản đã thanh toán, không thu phí; trả ghế và vô hiệu QR |
| Đơn chưa thanh toán bị đổi lịch | Hủy giữ chỗ, trả ghế nếu đã giữ, báo khách đặt lại theo lịch mới |
| Admin hủy chuyến | Tự hủy đơn chưa trả tiền và hoàn đủ tiền demo cho hành trình chưa bay có vé đã trả tiền |
| Lịch thay đổi lần nữa | Yêu cầu đang chờ ở lịch cũ được đánh dấu “Đã có cập nhật mới”; chỉ yêu cầu mới được xử lý |

Yêu cầu đổi/hoàn và thao tác admin cấp chuyến thay thế phải thực hiện trước giờ khởi hành của tất cả các chặng. Bản demo chặn xử lý cả hành trình đã bay một phần. Khi lịch đi/về không còn cách nhau hơn 2 giờ sau giờ đến chặng đi, khách không thể chấp nhận lịch đó; cần đổi chuyến phù hợp hoặc hoàn tiền.

Trong lúc chờ phản hồi/đổi chuyến, QR và nút in vé tạm ẩn; API kiểm tra QR báo vé đang chờ xử lý thay đổi. Không cho hủy thường có phí để thay thế lựa chọn hoàn miễn phí khi còn yêu cầu thay đổi đang mở.

##### Admin cấp chuyến thay thế

1. Mở “Vé bị ảnh hưởng”, lọc **Yêu cầu đổi chuyến**.
2. Đọc ghi chú khách, chọn ngày và chuyến cùng tuyến.
3. Xác nhận đổi chuyến. Server kiểm tra giờ bay, số ghế thực tế của đúng hạng, tương thích chặng còn lại.
4. Ghế cũ được trả, ghế mới được cấp tự động theo số hành khách; giá, PNR và khoản đã thanh toán giữ nguyên. Không tạo giao dịch thanh toán mới.
5. Khách nhận thông báo và xem lại vé để biết mã chuyến/giờ/ghế mới.

Số ghế trống ở danh sách chuyến thay thế là tổng hai hạng; server có thể từ chối nếu hạng vé khách đã mua không còn đủ ghế. Khách có thể chuyển từ yêu cầu đổi chuyến sang chấp nhận hoặc hoàn tiền trước khi admin xử lý.

#### Thông báo, hoàn tiền và dữ liệu cũ

- Thông báo được lưu trong ứng dụng theo tài khoản, phân loại FLIGHT và ngày phát sinh; chưa gửi email/SMS. Thời điểm “Thông báo trong ứng dụng” là thời điểm tạo thông báo, không phải xác nhận khách đã đọc.
- Vé phiên bản cũ cũng được đưa vào danh sách ảnh hưởng; hỗ trợ chấp nhận, hoàn tiền và đổi chuyến. Vé cũ chưa có định danh ghế cá nhân nên trả/cấp lại số ghế tương ứng trong phần tồn ghế cũ.
- Hoàn tiền là bản ghi riêng, không xóa biên nhận gốc. Doanh thu admin trừ tiền hoàn theo ngày hoàn. Gọi lại không tạo khoản hoàn hoặc trả ghế lần hai.
- Cập nhật chuyến, vé, tồn ghế, tiền hoàn và thông báo nằm trong cùng giao dịch DB. Lỗi sẽ hủy toàn bộ thay đổi.
- `app.demo-payments=false` chặn thao tác cần hoàn tiền. Chưa có cổng thanh toán thật hay kết nối lịch bay hãng.
- Chưa tự cập nhật/điều phối đơn xe theo lịch bay. Giao diện nhắc khách kiểm tra lại giờ đón; đây là phần phát triển tiếp theo.

#### Kịch bản thử nhanh với hai cửa sổ trình duyệt

1. Đăng nhập khách, đặt một chuyến sau vài ngày và thanh toán demo. Ghi lại mã chuyến/ngày hoặc dùng đơn khứ hồi V2 mẫu có sẵn.
2. Mở cửa sổ riêng đăng nhập admin → Quản lý chuyến bay → tìm đúng mã/ngày → thay giờ đi/đến, ghi lý do → xem trước → xác nhận.
3. Khách mở lại chi tiết vé: so sánh lịch cũ/mới và thử chấp nhận. QR xuất hiện lại khi tất cả chặng đã xử lý.
4. Admin đổi lịch lần nữa; khách yêu cầu đổi chuyến. Admin tạo/chọn chuyến cùng tuyến ngày phù hợp và xử lý yêu cầu. Đối chiếu giá trước/sau và ghế mới.
5. Với vé khác, thử khách chọn hoàn đủ tiền hoặc admin hủy chuyến. Kiểm tra thông báo, ghế, khoản hoàn và doanh thu.

Lịch bay demo được tạo theo ngày khởi tạo DB. Bản này không tự đổi/hủy dữ liệu mẫu đang có; các thay đổi phát sinh khi bạn thực hiện kịch bản trên.

#### Kiểm thử

`backend`: `mvn test` (Java 17 thêm `-Djava.version=17`). `frontend`: `node --test tests/*.test.mjs` và `npm run build`.

`FlightOpsFlowTest` kiểm tra quyền/CSRF, tạo chuyến, giá giữ nguyên, đổi lịch và quyền chủ vé, hoàn tiền không phí/idempotency, vé cũ/V2, đổi chuyến và tồn ghế, bản xem trước lỗi thời, lịch mới thay lịch cũ, điều kiện hoàn thành, khứ hồi xung đột, hạng ghế hết chỗ và chặn hoàn cả hành trình đã khởi hành.

Ảnh thử giao diện trong `docs/ops-*.png` dùng dữ liệu kiểm thử riêng, không phải các chuyến mặc định được seed. Giao diện được thử ở 1440 px và 390 px. Kiểm thử không thay thế kiểm thử tải hoặc chứng nhận tích hợp thanh toán thật.

---

<a id="source-docs-holiday-payments-md"></a>

## docs/HOLIDAY-PAYMENTS.md

### Thanh toán combo Holidays

Mở combo → **Đặt combo & thanh toán demo** → nhập liên hệ và đồng ý điều kiện → tạo đơn → kiểm tra giá đã chốt và thanh toán. Người dùng xem lại ở menu **Đơn combo của tôi**; admin xem **Đơn combo** và **Thanh toán**.

- Backend tự tính giá, lưu snapshot và giữ giá 30 phút. Thay đổi giá/ẩn combo sau khi tạo đơn không làm đổi giá đơn đã chốt.
- Thành công xác nhận đơn, ghi một giao dịch, thông báo và tăng doanh thu Combo. Thất bại/hủy thao tác cho phép thử lại trước khi hết hạn.
- Hủy đơn chưa thanh toán miễn phí; đơn đã trả tiền được hoàn đủ demo trước ngày khởi hành theo giờ Việt Nam. Hết hạn phải tạo đơn mới. Không hoàn từ ngày khởi hành.
- Doanh thu ghi ngày thanh toán; hoàn tiền trừ vào ngày hoàn, có thể làm doanh thu ngày đó âm. Dashboard tách vé/xe/combo.
- Các đơn thuộc tài khoản, backend chặn đọc/thanh toán/hủy đơn của người khác. Gửi trùng hoặc đồng thời không thu hai lần.
- Combo là nghiệp vụ đặt đơn/thanh toán mô phỏng riêng: chưa giữ ghế chuyến bay thực tế, phòng khách sạn hoặc tự tạo cuốc xe. Không tự phát hành mã vé AVT từ đơn combo.

Chạy chế độ demo theo hướng dẫn SETUP hoặc cấu hình demo payments trên môi trường Docker đang sử dụng. Tài khoản mẫu user@aerova.demo / UserDemo123!, admin@aerova.demo / AdminDemo123! nếu đã bật seed demo. Không reset DB để thêm chức năng.

---

<a id="source-docs-commerce-update-md"></a>

## docs/COMMERCE-UPDATE.md

### AEROVA — Vé bay, thanh toán, thống kê và đánh giá

Bản cập nhật ngày 21/09/2026. Tài liệu này mô tả tính năng mới; các ảnh và báo cáo VALIDATION/DEMO cũ mô tả bản trước cập nhật.

#### Chạy trên Windows

Yêu cầu: Java 21 theo cấu hình gốc, Maven, Node.js 20.19+ hoặc 22.12+.

Mở terminal thứ nhất trong `airline-project/backend`:

```powershell
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

Mở terminal thứ hai trong `airline-project/frontend`:

```powershell
npm ci
npm run dev
```

Mở http://localhost:5173. Backend dùng cổng 8080. Không cần Docker hoặc MySQL: ứng dụng dùng H2, lưu dữ liệu tại `backend/data/aerova-demo.mv.db` khi chạy từ thư mục backend. Chạy từng phần trong hai terminal theo các lệnh phía trên.

Không xóa thư mục `backend/data` khi cập nhật từ bản trước. Schema bổ sung bảng và cột; dữ liệu cũ được giữ lại. Cần giữ nguyên khóa `data/document.key` để đọc hồ sơ tài xế cũ.

#### Tài khoản demo

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Quản trị | admin@aerova.demo | AdminDemo123! |
| Khách có nhiều chuyến mẫu | user@aerova.demo | UserDemo123! |
| Khách thứ hai | anh@aerova.demo | UserDemo123! |
| Tài xế đã duyệt | driver@aerova.demo | DriverDemo123! |
| 60 khách bổ sung | traveler1@aerova.demo … traveler60@aerova.demo | UserDemo123! |

Chỉ profile `demo` tạo các tài khoản và dữ liệu giả này. Các hồ sơ tài xế mẫu cũ vẫn giữ nguyên.

#### Các tính năng đã thêm

- `/flights`: lọc ngày, điểm đi, điểm đến; chọn 1–9 khách; tạo đơn vé một chiều; tính giá ở backend.
- `/my-trips`: danh sách vé có phân trang, tìm mã đơn/tên/mã chuyến, lọc trạng thái và thanh toán lại đơn chờ.
- `/admin`: tổng doanh thu toàn thời gian; doanh thu theo kỳ, vé bay/xe; người dùng USER, người dùng mới, đơn phát sinh, chuyến xe hoàn thành; điểm đánh giá trung bình. Có bộ lọc ngày, biểu đồ doanh thu/người dùng/đơn, xu hướng khách theo điểm đến và bảng tăng trưởng ngày.
- `/admin/bookings`, `/admin/payments`, `/admin/reviews`: xem đơn vé, giao dịch thành công, đánh giá với bộ lọc và phân trang.
- `/transfers`: lọc trạng thái/ngày đón, phân trang; chuyến hoàn thành có thanh toán demo và biểu mẫu đánh giá tài xế, chất lượng chuyến đi riêng từ 1–5 sao, kèm nhận xét.
- `/driver/jobs`: tài xế nhìn thấy phản hồi của khách trên chuyến đã hoàn thành.
- `/notifications`: chọn ngày, loại thông báo, trạng thái đã/chưa đọc; đánh dấu từng thông báo hoặc toàn bộ kết quả lọc. Phân loại: chuyến bay, chuyến xe, thanh toán, đánh giá, tài xế, hệ thống. Bộ lọc ngày dùng múi giờ Việt Nam.
- Thông báo mới được lưu khi tạo đơn, thanh toán, gửi đánh giá và thay đổi trạng thái chuyến xe. Trang thông báo cập nhật mỗi 15 giây; dashboard cập nhật mỗi 30 giây khi đang mở. Nếu đang xem hôm nay khi qua nửa đêm, trang tự chuyển sang ngày mới. Không cần cron để phát sinh thông báo từ các thao tác này.

#### Dữ liệu mẫu

Lần đầu chạy profile demo sau cập nhật:

- Thêm 60 tài khoản người dùng, phân bổ ngày tham gia trong 30 ngày.
- 360 chuyến bay (60 ngày × 6 tuyến): từ 29 ngày trước đến 30 ngày sau ngày khởi tạo, qua Hà Nội, TP.HCM, Đà Nẵng, Phú Quốc và Đà Lạt.
- 420 đơn vé lịch sử: 390 đã xác nhận, 30 đã hủy; 390 giao dịch vé thành công.
- Thêm 45 chuyến xe hoàn thành, 45 thanh toán và 36 đánh giá; các chuyến chưa đánh giá được giữ để thao tác thử.
- Thêm 450 thông báo (30 ngày × 5 loại × 3 tài khoản khách chính, admin, tài xế), ngoài thông báo do các luồng cũ tạo.
- Marker `commerce-seeded-v1` ngăn tạo trùng khi khởi động lại. Ngày mẫu tính theo ngày khởi tạo, không tự dịch chuyển dữ liệu lịch sử mỗi lần chạy.

Toàn bộ số liệu là giả lập cho học tập/trình diễn. Biểu đồ đọc dữ liệu trong cơ sở dữ liệu, không dùng con số cố định trong giao diện.

#### Demo nhanh

1. Đăng nhập admin → Tổng quan → chọn 7 ngày hoặc khoảng ngày tùy ý. Xem tổng tiền, biểu đồ và bảng tăng trưởng.
2. Mở Thanh toán, Vé máy bay, Đánh giá chuyến đi để đối chiếu số liệu.
3. Đăng nhập `user@aerova.demo` → Đặt vé máy bay → chọn ngày mai → đặt vé → chọn phương thức demo → xác nhận. Chuyến xuất hiện ở Chuyến đi của tôi.
4. Tạo đơn khác và chọn kịch bản Thất bại hoặc Hủy thao tác. Không ghi nhận tiền hoặc trừ ghế; có thể trả lại qua Chuyến đi của tôi.
5. Mở Chuyến xe của tôi → lọc Hoàn thành → tìm chuyến chưa có nhận xét → chấm tài xế và chất lượng, gửi đánh giá. Đăng nhập tài xế để xem phản hồi.
6. Thử luồng tài xế cũ: nhận chuyến → đến điểm đón → xác nhận Khách đã lên xe (không cần mã) → hoàn thành. Khách nhận thông báo và được mở đánh giá ngay sau hoàn thành.
7. Mở Thông báo → chọn hôm nay/hôm trước → đổi loại → lọc chưa đọc → đánh dấu đã đọc. Tài khoản chỉ xem/đánh dấu thông báo của chính mình.

#### Quy tắc số liệu

- Tiền dùng số nguyên VNĐ. Tổng doanh thu = tổng `payments.amount` với trạng thái `SUCCEEDED`.
- Khoảng ngày có bao gồm ngày cuối, quy đổi ranh giới 00:00 theo `Asia/Ho_Chi_Minh`.
- Tăng trưởng doanh thu ngày = `(doanh thu hôm nay − hôm qua) / hôm qua × 100%`. Nếu hôm qua bằng 0, hiển thị `—`, không tạo phần trăm vô nghĩa.
- Đơn phát sinh gồm đơn vé và yêu cầu xe theo ngày tạo, kể cả đơn đã hủy; doanh thu chỉ gồm đã trả tiền.
- “Người dùng” là tài khoản vai trò USER (gồm tài xế), kể cả tài khoản khóa, không bao gồm ADMIN. Trang quản lý tài khoản cũ vẫn hiển thị tất cả vai trò.
- Biểu đồ xu hướng: hành khách trên đơn đã thanh toán theo ngày khởi hành. Biểu đồ điểm đến: hành khách theo ngày thanh toán. Hai chỉ số có mô tả riêng trên giao diện.
- Điểm trung bình chỉ tính đánh giá trong khoảng ngày chọn. Danh sách quản lý đánh giá hiển thị toàn bộ lịch sử và có lọc điểm/từ khóa.

#### Thanh toán: phạm vi chính xác

Đây là **luồng thanh toán demo trong ứng dụng**, chưa phải kết nối VNPay/MoMo/ngân hàng. Các phương thức thẻ/chuyển khoản/ví đều mô phỏng, không thu thập số thẻ, không thu tiền và không phát hành vé hãng bay. Chỉ được bật bằng `app.demo-payments=true` trong profile demo; mặc định tắt.

- Chỉ chủ đơn được thanh toán. Giá lấy từ backend, không nhận số tiền do trình duyệt gửi.
- Ghế chưa giữ khi tạo đơn; kiểm tra lại và trừ ghế trong giao dịch khi thanh toán thành công. Không giữ ghế chờ vô thời hạn.
- Một đơn có tối đa một giao dịch thành công, nhấn lại/retry không cộng tiền hoặc trừ ghế hai lần.
- Thất bại/hủy thao tác tạo thông báo; chưa lưu thành giao dịch tài chính và không hủy đơn vé, cho phép thử lại.
- Thanh toán xe sau khi hoàn thành; chưa hỗ trợ hoàn tiền, hủy vé đã trả tiền hay đổi vé.
- Muốn thu tiền thật cần tài khoản merchant, khóa cổng thanh toán, callback HTTPS xác minh chữ ký, đối soát và hoàn tiền. Không dùng endpoint `/payments/demo` để xử lý tiền thật.

#### Kiểm thử

```powershell
# backend
mvn test
# frontend
npm run build
node --test tests/holidays.test.mjs tests/weather.test.mjs
```

Bộ test mới `CommerceFlowTest`: chủ đơn/CSRF, giá tính ở server, idempotency tạo đơn và thanh toán, kiểm tra ghế lúc thanh toán, thất bại/hủy, đánh giá đúng chủ và đúng trạng thái, chống đánh giá lặp, ranh giới ngày Việt Nam, lọc chưa đọc, đối chiếu tổng doanh thu, khoảng ngày rỗng và dữ liệu mẫu không bị nhân đôi.

Môi trường kiểm tra hiện tại có Java 17 nên sử dụng `mvn -Djava.version=17 test package`; cấu hình Java 21 gốc được giữ nguyên.

Kết quả kiểm tra bản cập nhật: **26 test backend đạt, 9 test frontend đạt; Vite build thành công**. Vite có cảnh báo kích thước bundle >500 KB từ giao diện/Three.js, không chặn build.

Kiểm tra trình duyệt: dashboard và bộ lọc 7 ngày; các trang quản trị vé/thanh toán/đánh giá; lọc thông báo; đặt vé và thanh toán demo; lịch sử vé; gửi đánh giá chuyến đã hoàn thành đều chạy thành công. Không ghi nhận lỗi JavaScript hoặc API trong các luồng này. Kết quả ở `commerce-ui-results.json`; ảnh minh họa giao diện desktop nằm cùng thư mục. Trang tài khoản/quản trị không còn khởi tạo cảnh Three.js nền bị ẩn.

---

<a id="source-admin-statistics-md"></a>

## ADMIN-STATISTICS.md

### Admin — Thống kê từ cơ sở dữ liệu

#### Chạy bản cập nhật

1. Giải nén, dùng mã nguồn mới trong thư mục `airline-project` và giữ nguyên file `.env` của bạn.
2. Mở Docker Desktop. Trong thư mục có `docker-compose.yml`, chạy:

   ```powershell
   docker compose up -d --build
   docker compose ps -a
   ```

3. Đợi `db-seed` kết thúc với mã 0, `backend` healthy; mở http://localhost:5173/admin.
4. Tài khoản demo: `admin@aerova.demo` / `AdminDemo123!`.

Nếu backend port 8080 đang bị ứng dụng khác sử dụng, đặt `BACKEND_PORT=8000` trong `.env` trước khi chạy. PostgreSQL mặc định dùng cổng máy chủ 5433. Frontend gọi API thông qua proxy nên không cần sửa URL frontend.

**DB đang có dữ liệu:** giữ cùng tên project Compose/thư mục hoặc dùng `docker compose -p <tên-project-cũ> up -d --build` để tiếp tục dùng volume cũ. Không chạy `docker compose down -v` khi muốn giữ DB. Schema được bổ sung index khi backend khởi động; không xóa hay thay thế các giao dịch đã có.

Nếu cần chạy lại riêng bước seed trên volume hiện tại:

```powershell
docker compose stop backend
docker compose run --rm db-seed
docker compose up -d backend frontend
```

#### Luồng nghiệp vụ đã rà soát

- Khách tạo đơn → ghi đơn vào DB → số đơn mới tăng, doanh thu chưa tăng.
- Thanh toán thành công → ghi sổ thu → doanh thu tăng. Thanh toán thất bại/hủy thao tác không được cộng.
- Hủy đơn có hoàn tiền → giữ nguyên khoản thu gốc → ghi khoản hoàn vào ngày hoàn tiền. Doanh thu ròng của ngày chỉ có hoàn tiền có thể âm.
- Booking V2 một chiều/khứ hồi được đếm theo `booking_orders`; các `flight_bookings` thuộc V2 là chặng, không đếm thêm thành đơn. Vé cũ không có `order_id` vẫn được thống kê.
- Tài xế hoàn thành chuyến → số chuyến hoàn thành tăng. Chỉ khi khách thanh toán thành công mới tăng doanh thu xe. Dashboard có liên kết tới danh sách xe chưa thu tiền.
- Khách đánh giá sau chuyến đi → tính số lượt đánh giá và điểm trung bình từ `trip_reviews`. Liên kết từ dashboard giữ nguyên khoảng ngày sang trang đánh giá.
- Admin duyệt tài xế/điều phối xe/xử lý ảnh hưởng chuyến bay → các số chờ xử lý đọc từ DB hiện tại, không giới hạn bởi kỳ thống kê.
- Các API `/api/admin/**` tiếp tục chỉ dành cho ADMIN. Không đổi cơ chế đăng nhập/phân quyền.

#### Ý nghĩa chỉ số

| Chỉ số | Nguồn và quy tắc |
|---|---|
| Thu thành công | `payments.status='SUCCEEDED'` + `holiday_payments.status='SUCCEEDED'`, theo `paid_at` |
| Tiền hoàn | `payment_refunds` nối về thanh toán thành công + `holiday_payments.refunded_at`, theo ngày hoàn |
| Doanh thu ròng | Thu thành công − tiền hoàn; chia vé bay/xe/combo theo giao dịch gốc |
| Lũy kế | Cùng quy tắc thu − hoàn trên toàn DB |
| Đơn phát sinh | V2 cha + vé cũ + xe + combo, theo `created_at`, bao gồm các trạng thái |
| Trạng thái đơn | Trạng thái **hiện tại** của những đơn được tạo trong kỳ, không phải lịch sử trạng thái tại cuối kỳ |
| Người dùng | Tài khoản hiện có vai trò USER; tài khoản mới lọc thêm `created_at` |
| Tuyến bay được lựa chọn | Gộp theo **điểm đi → điểm đến** của chặng CONFIRMED có thanh toán thành công trong kỳ; không cộng vé đã hủy/hoàn |
| Xu hướng tuyến bay | Tối đa năm tuyến nhiều khách nhất theo ngày khởi hành, tách riêng các điểm đi dù cùng điểm đến |
| Chuyến hoàn thành | Xe COMPLETED, lọc theo `updated_at` đang được nghiệp vụ ghi nhận lúc hoàn thành |
| Tăng trưởng ngày | So với doanh thu ròng ngày trước; hiển thị “—” nếu ngày trước ≤ 0 |

Mọi ngày được quy về `Asia/Ho_Chi_Minh`. Ngày đầu bao gồm 00:00; ngày cuối kết thúc trước 00:00 ngày kế tiếp. Bộ lọc hỗ trợ một ngày, một tháng, 7 ngày và khoảng tùy chọn tối đa 366 ngày. Ngày không có dữ liệu trả 0; không có đánh giá hiển thị “—”. Không có dữ liệu giả dự phòng khi API lỗi.

API tổng hợp theo nhóm ngày tại DB, số truy vấn không tăng theo số ngày chọn. Một yêu cầu dùng transaction chỉ đọc `REPEATABLE_READ` để các bảng tổng/biểu đồ cùng một snapshot dữ liệu. Giao diện tự tải lại mỗi 10 giây, khi quay lại cửa sổ hoặc bấm Làm mới. Nếu lần tự tải lại lỗi, thông báo lỗi và thời điểm lần tải thành công vẫn hiển thị.

#### Dữ liệu có sẵn

Giữ seed vé bay, khách hàng, xe và đánh giá đã có. Thêm `AnalyticsDemoData` tạo 12 đơn combo qua dịch vụ nghiệp vụ, phân bố trong 78 ngày gần thời điểm chạy seed lần đầu:

- 6 đơn đã thanh toán, chưa hoàn.
- 3 đơn đã thanh toán và hoàn tiền vào ngày tiếp theo.
- 3 đơn hủy trước thanh toán.
- Tổng 9 bản ghi thanh toán combo, kèm snapshot giá và sự kiện đơn.

Chỉ chạy trong profile `demo` khi thanh toán demo bật. Docker hiện có dịch vụ `db-seed` dùng `docker,demo`. Marker `analytics-db-seeded-v1` trong `app_settings` và transaction/khóa seed chung giúp không chèn lặp khi restart. Nếu combo mẫu `danang` đã bị ẩn/xóa, bỏ qua seed bổ sung để tôn trọng thay đổi của Admin. Giá mẫu lấy từ catalog DB tại lúc tạo đơn; không hardcode số tổng doanh thu.

Các ngày lịch sử được lưu cố định trong DB sau seed; không tự dời chúng mỗi lần mở dashboard. Nếu mở dự án sau nhiều tháng, chọn kỳ chứa ngày seed để xem lịch sử. Thanh toán hiện tại của ứng dụng vẫn là mô phỏng; bản này không tích hợp cổng thu tiền thật.

#### Các tệp chính thay đổi

- Backend: `AnalyticsService.java`, `AnalyticsDemoData.java`, `DemoData.java`, `PaymentService.java`.
- DB: index bổ sung ở cả `schema.sql` và `schema-postgres.sql`.
- Frontend: `AnalyticsDashboard.jsx`, `Overview.jsx`, `PaymentsAdmin.jsx`, `ReviewsAdmin.jsx`.
- Kiểm thử: thêm `AnalyticsServiceTest`; cập nhật các phép đối soát cũ để tính cả sổ combo và kiểm tra đúng đơn đang thử.
- `database/seed-counts.json` / [database/VALIDATION.md](TESTING.md#source-database-validation-md) là báo cáo lịch sử của bản trước, không phải số liệu dashboard hoặc cam kết số dòng của bản mới.

#### Kiểm tra trên môi trường thực hiện

- **71/71 kiểm thử backend đạt**, 0 lỗi. Chi tiết tại [docs/ADMIN-TEST-RESULTS.md](TESTING.md#source-docs-admin-test-results-md).
- Build frontend Vite thành công.
- Đã kiểm tra giao diện với Chromium: desktop/mobile, lọc tháng, chuyển sang đánh giá theo kỳ, ngày không có dữ liệu và đối soát với API thật đều đạt.
- Backend biên dịch và kiểm thử với Java 17/H2 trong môi trường kiểm tra; `pom.xml` và Dockerfile vẫn giữ Java 21 như dự án gốc.
- Bao phủ: DB thay đổi thì báo cáo đổi; khứ hồi một đơn; vé cũ; thu thất bại không tính; hoàn khác ngày; phân loại hoàn xe/vé/combo; mốc 0 giờ Việt Nam; khoảng trống; ngày nhuận; giới hạn 366 ngày; seed không trùng; phân quyền ADMIN; thanh toán/hoàn tiền lặp không nhân đôi.
- Môi trường này không có Docker/PostgreSQL server, nên chưa chạy trực tiếp stack PostgreSQL Docker. Câu SQL và schema PostgreSQL đã được rà soát; nên chạy lệnh Docker phía trên để xác nhận trên máy bạn.

---

<a id="source-docs-analytics-interactive-md"></a>

## docs/ANALYTICS-INTERACTIVE.md

### Biểu đồ và doanh thu theo ngày

Trong Admin → Tổng quan:
- Rê chuột trên vùng biểu đồ để xem ngày và số liệu của điểm gần nhất. Tooltip doanh thu hiển thị đầy đủ VNĐ; các biểu đồ người dùng, đơn mới và xu hướng cũng có tooltip.
- Có thể dùng Tab để chọn biểu đồ, phím trái/phải để chuyển ngày và Home/End để tới đầu/cuối kỳ.
- Chọn **Xem một ngày** hoặc **Hôm nay**; hoặc dùng **Từ ngày / Đến ngày → Áp dụng** để xem cả khoảng (tối đa 366 ngày).
- Dữ liệu cập nhật mỗi 10 giây, khi quay lại tab/cửa sổ, hoặc khi bấm **Làm mới**. Đây là tải định kỳ từ máy chủ, không phải kết nối đẩy tức thì.
- Ngày doanh thu tính theo Asia/Ho_Chi_Minh, theo ngày thu/hoàn tiền, không theo ngày bay. Doanh thu bằng tiền thanh toán thành công trừ tiền hoàn. Tạo đơn chờ thanh toán không tăng doanh thu.

#### Thử thay đổi doanh thu
1. Đăng nhập admin, mở Tổng quan và chọn Hôm nay; ghi lại doanh thu.
2. Dùng trình duyệt khác hoặc cửa sổ ẩn danh để đăng nhập user. Đặt vé cho một ngày bay còn mở bán.
3. Thanh toán demo thất bại: doanh thu không đổi.
4. Thanh toán thành công: trở lại tab admin hoặc chờ tối đa một chu kỳ 10 giây (cộng thời gian phản hồi mạng), doanh thu tăng đúng số tiền đã thu.
5. Gửi lại cùng giao dịch không cộng trùng. Hoàn tiền được trừ vào ngày phát sinh hoàn tiền.
6. Chọn một ngày cũ: giao dịch hôm nay không được cộng vào ngày đó.

Đã kiểm tra production build và 8 bài CommerceFlowTest, gồm ca mới kiểm tra doanh thu hôm nay trước/sau thanh toán thất bại, thành công và gửi trùng.

---

<a id="source-customer-journeys-md"></a>

## CUSTOMER-JOURNEYS.md

### Hành trình và chi tiêu của khách hàng

Mở **Tài khoản → Hành trình & chi tiêu** (`/my-trips`) để xem tổng số tiền đã chi, vé bay, combo và các tuyến bay thường đi. Các tab **Lịch sử chuyến bay** và **Lịch sử combo** lọc theo đã trải nghiệm, sắp tới và trạng thái khác. Tab **Quản lý đặt vé** giữ nguyên màn thao tác đơn vé V2 và vé cũ.

`GET /api/account/journeys` dùng ID từ phiên đăng nhập; truy vấn theo `user_id`. Tiền vé được cộng từ từng `payments.status='SUCCEEDED'` sau khi trừ `payment_refunds.amount`. Tiền combo lấy từ `holiday_payments.status='SUCCEEDED'`, đơn có `refunded_at` không tính vào tiền đã chi. Các đơn giữ chỗ/chưa thanh toán không được cộng; chi phí xe đưa đón không nằm trong tổng này. Biểu đồ đếm chặng bay **đã đến nơi**, đã xác nhận và thanh toán theo tháng khởi hành trong sáu tháng; top tuyến dùng cùng điều kiện và phân biệt đầy đủ điểm đi → điểm đến.

Khách chỉ đánh giá chặng vé thuộc tài khoản của mình sau khi chuyến bay đã đến, chặng vẫn xác nhận và giao dịch thành công. Cùng biểu mẫu hiện ở chi tiết vé và ngay trong lịch sử. Một chặng chỉ được gửi một lần qua `flight_reviews`.

Combo có `GET/POST /api/holiday-orders/{id}/review`. Chỉ đơn thuộc khách đó, trạng thái `CONFIRMED`, đã thanh toán, chưa hoàn tiền và qua **ngày về** trong snapshot mới được đánh giá. Mỗi đơn có tối đa một dòng `holiday_reviews`. Khách chấm điểm tổng thể, lưu trú và viết nhận xét; có thể mở từ lịch sử hoặc chi tiết đơn combo. Nhận xét combo hiện trong tài khoản của người đặt, không công khai cho tài khoản khác.

#### Kiểm tra demo

Chạy từ thư mục `airline-project`: `docker compose up -d --build --pull always`. Đăng nhập `user@aerova.demo` và mở **Hành trình & chi tiêu**. Trong tab vé có một chặng `AVREV · Hà Nội → Đà Nẵng` đã bay nhưng chưa đánh giá. Trong tab combo có một đơn `danang` đã kết thúc và chưa đánh giá. Mẫu được ghi qua các đơn/giao dịch thật trong database demo và chỉ thêm một lần bằng marker, kể cả sau khi khởi động lại. Hai bảng schema PostgreSQL và H2 dùng `CREATE TABLE IF NOT EXISTS` để nâng cấp dữ liệu cũ mà không xóa volume.

---

<a id="source-holiday-social-cards-md"></a>

## HOLIDAY-SOCIAL-CARDS.md

### Đánh giá combo và thẻ đơn đã đặt

- Danh mục `/holidays`, trang chi tiết combo và khu gợi ý cá nhân hiển thị điểm trung bình, số đánh giá và số khách đã đi lấy từ cơ sở dữ liệu. Chưa có đánh giá thì hiển thị rõ "Chưa có đánh giá"; không tạo điểm sao giả.
- Khách đã đi là tổng số người lớn theo snapshot của các đơn `CONFIRMED`, thanh toán thành công, chưa hoàn tiền và đã qua ngày trở về. Mỗi khách đặt trong đơn được tính một lần.
- Đánh giá công khai trên trang chi tiết chỉ gồm điểm chuyến đi, điểm lưu trú, nội dung và ngày; không trả tên, liên hệ hay mã đơn. Chỉ chủ đơn hoàn tất mới được gửi một đánh giá.
- `/holiday-orders` hiển thị thẻ ảnh lấy từ snapshot thời điểm đặt. Chọn "Xem chi tiết" mở `/holiday-orders/:id` với ảnh, lịch trình, tách giá, thanh toán, hành động và lịch sử. `/my-trips` > "Lịch sử combo" cũng có ảnh và liên kết này.
- Khi bật dữ liệu demo, bốn combo Đà Nẵng, Phú Quốc, Đà Lạt, Quy Nhơn có một đánh giá từ đơn hoàn tất của `anh@aerova.demo` nếu combo tồn tại và đang mở. Đơn Đà Nẵng của `user@aerova.demo` vẫn chưa đánh giá để thử tính năng. Khởi tạo demo có marker nên chạy lại không tạo trùng.

Chạy tại máy có Docker: `docker compose up -d --build --pull always`. PostgreSQL 5433 ở host, backend 8080, frontend 5173, Adminer 8081. Không xóa volume database khi cập nhật.
