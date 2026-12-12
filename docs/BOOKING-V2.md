# AEROVA — Flight Booking V2 & tài khoản tài xế

> Bản điều hành 22/09/2026 bổ sung giá riêng theo hạng, đổi lịch, đổi chuyến và hoàn tiền do thay đổi lịch. Xem `FLIGHT-OPERATIONS.md`; mức Business 180% bên dưới là mặc định cho chuyến chưa được admin đặt giá riêng.

## Chạy và đăng nhập

Windows: chạy `start-demo.bat`. Hoặc mở hai terminal:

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

## Flight Booking V2

1. Vào `/flights`, chọn một chiều/khứ hồi, điểm đi/đến và ngày.
2. Chọn chuyến, nhập liên hệ và 1–9 hành khách từ 2 tuổi. Giấy tờ demo gồm 6–20 chữ/số; lưu mã hóa phía server, không trả về API chi tiết.
3. Chọn hạng vé riêng cho từng chặng và ghế theo thứ tự hành khách. Sơ đồ demo 120 ghế: 18 Business, 102 Economy. Economy theo giá niêm yết, Business bằng 180%, tính và làm tròn số nguyên tại server.
4. Xác nhận để giữ ghế 15 phút. PNR đại diện cả hành trình; chặng về phải ngược tuyến và cách giờ đến chặng đi hơn 2 giờ.
5. Thử kịch bản thanh toán thành công, thất bại hoặc hủy thao tác. Thất bại không tạo doanh thu và không gia hạn giữ chỗ. Thanh toán thành công tạo vé QR và biên nhận cho từng chặng.
6. Mở `/my-trips` để lọc theo PNR/tên/trạng thái, xem chi tiết, in vé/lưu PDF bằng trình duyệt. Mã QR chỉ dùng nội bộ: đăng nhập chủ vé hoặc admin mới kiểm tra được. Không phải vé lên máy bay.
7. Từ vé đã xác nhận, chọn “Đặt xe ra sân bay”: điền sẵn sân bay, mã chuyến và giờ đón đề xuất trước giờ bay 3 giờ; khách cần kiểm tra lại địa chỉ, ngày/giờ và giá xe.

Đơn phiên bản cũ được giữ riêng trong mục “Đơn vé phiên bản cũ”; thanh toán V1 và V2 dùng chung tồn ghế. Hai khách giữ cùng ghế chỉ một khách thành công. Khóa yêu cầu chống tạo đơn lặp; cùng khóa nhưng nội dung khác bị từ chối. Không thể thanh toán riêng một chặng V2 qua API V1.

Đơn hết hạn được giải phóng khi gọi API và bởi tác vụ nền mỗi 30 giây (bắt đầu sau 60 giây). Các thay đổi ghế/thanh toán/hủy đều trong giao dịch DB; gọi lại không trừ ghế hoặc hoàn tiền hai lần.

### Chính sách hủy demo

| Thời điểm so với chuyến đầu tiên | Phí |
|---|---|
| Chưa thanh toán | Miễn phí, trả ghế |
| Từ 24 giờ trở lên | Economy 20%; Business 10% trên từng chặng |
| Từ 4 giờ đến dưới 24 giờ | 50% mỗi chặng |
| Dưới 4 giờ | Không cho hủy vé đã thanh toán |

Hủy toàn bộ hành trình, không hủy riêng từng khách/chặng. Hiển thị phí, số tiền hoàn và yêu cầu xác nhận trước khi hủy. Tiền hoàn có bản ghi riêng, biên nhận gốc được giữ; QR mất hiệu lực và ghế được trả. Đây là quy tắc mô phỏng, không đại diện chính sách hãng bay.

`app.demo-payments=false` tắt thanh toán/hoàn tiền demo. Chưa kết nối cổng thanh toán thật, ngân hàng, GDS hay hệ thống xuất vé hãng bay.

## Tài xế, doanh thu và đánh giá

- `/admin/drivers`: mỗi thẻ có số cuốc đã nhận, cuốc hoàn thành, số đánh giá, điểm tài xế và điểm chất lượng; liên kết xem báo cáo từng tài xế. Giữ nguyên kiểm tra/duyệt hồ sơ.
- `/driver/dashboard`: chọn tháng; tổng doanh thu đã thanh toán, số cuốc nhận/hoàn thành, cuốc hủy/bàn giao, tiền của chuyến hoàn thành chưa được thanh toán; so sánh tháng trước và biểu đồ theo ngày.
- “Doanh thu chi tiết”: từng giao dịch và xuất CSV theo tháng.
- “Nhật ký hoạt động”: lọc loại và ngày trong tháng; ghi nhận nhận cuốc, thay đổi trạng thái, hoàn thành, hủy/bàn giao, thanh toán, đánh giá, cập nhật duyệt hồ sơ và sẵn sàng.
- “Đánh giá của khách”: tên khách, cuốc, ngày, nhận xét, điểm tài xế/chất lượng; lọc số sao. Khách chỉ được đánh giá chuyến của mình sau khi hoàn thành, một lần mỗi chuyến.
- `/driver/jobs`: hiện thống kê tổng và liên kết tới báo cáo.

### Định nghĩa số liệu

- **Cuốc đã nhận:** số mã chuyến khác nhau có sự kiện ACCEPTED của tài xế, kể cả cuốc sau đó bàn giao. Không phải số cuốc hoàn thành. Nhận lại cùng một cuốc không làm tăng số cuốc tổng.
- **Cuốc hoàn thành:** cuốc đã hoàn thành do tài xế phụ trách; số theo tháng dựa vào ngày hoàn thành.
- **Số đánh giá/điểm trên thẻ:** toàn bộ thời gian; tab đánh giá chỉ lấy đánh giá phát sinh trong tháng chọn. Chưa có đánh giá thì hiển thị “—”, không tự cho 5 sao.
- **Doanh thu tài xế:** tổng cước đã thanh toán thành công của các cuốc được giao, theo ngày thanh toán ở múi giờ Asia/Ho_Chi_Minh. Chưa trừ phí nền tảng/chi phí vận hành; không phải ví hay tiền có thể rút. Khoản chưa thanh toán dựa theo tháng hoàn thành nên có thể khác tháng doanh thu.
- **Doanh thu admin:** tiền thu thành công trừ tiền hoàn, theo ngày phát sinh từng giao dịch. Có thể âm vào ngày chỉ có tiền hoàn. “Đơn phát sinh” đếm đơn vé theo chặng, không phải số PNR.
- **Tăng trưởng:** so với kỳ trước; không có mẫu số (kỳ trước bằng 0) hiển thị “—”.

Phân quyền ở server: tài xế chỉ xem dữ liệu của chính mình; admin được xem báo cáo tài xế khác. Không trả số giấy tờ hay dữ liệu liên hệ riêng của khách trong báo cáo.

## Dữ liệu mẫu bổ sung

- Chuyến bay chiều về cho sáu đường bay demo trong 30 ngày tới.
- Một đơn V2 khứ hồi đã thanh toán demo cho `user@aerova.demo` (khi demo payment bật).
- 12 cuốc hoàn thành trải trên tháng hiện tại và hai tháng trước, 9 giao dịch, 12 đánh giá; cố ý để 3 cuốc chưa trả tiền để kiểm tra số liệu.
- Chuyển dữ liệu cuốc cũ có tài xế sang nhật ký ACCEPTED/COMPLETED với nhãn “dữ liệu lịch sử”. Không thể khôi phục đầy đủ các lần bàn giao trước khi có V2.
- Các tài khoản, giao dịch, đánh giá và thông báo mẫu của bản trước vẫn được giữ.

## Kiểm thử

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

## Phạm vi tiếp theo

Trước khi dùng thật cần nối lịch bay/giá/tồn ghế từ nhà cung cấp, cổng thanh toán với webhook được xác minh, đối soát hoàn tiền, kiểm soát lưu trữ giấy tờ, migration DB có phiên bản và kiểm thử tải. Chưa triển khai các tích hợp đó trong bản này.
