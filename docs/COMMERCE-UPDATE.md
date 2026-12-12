# AEROVA — Vé bay, thanh toán, thống kê và đánh giá

Bản cập nhật ngày 21/09/2026. Tài liệu này mô tả tính năng mới; các ảnh và báo cáo VALIDATION/DEMO cũ mô tả bản trước cập nhật.

## Chạy trên Windows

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

Mở http://localhost:5173. Backend dùng cổng 8080. Không cần Docker hoặc MySQL: ứng dụng dùng H2, lưu dữ liệu tại `backend/data/aerova-demo.mv.db` khi chạy từ thư mục backend. Hai file `.bat` ở thư mục gốc hỗ trợ mở từng phần.

Không xóa thư mục `backend/data` khi cập nhật từ bản trước. Schema bổ sung bảng và cột; dữ liệu cũ được giữ lại. Cần giữ nguyên khóa `data/document.key` để đọc hồ sơ tài xế cũ.

## Tài khoản demo

| Vai trò | Email | Mật khẩu |
|---|---|---|
| Quản trị | admin@aerova.demo | AdminDemo123! |
| Khách có nhiều chuyến mẫu | user@aerova.demo | UserDemo123! |
| Khách thứ hai | anh@aerova.demo | UserDemo123! |
| Tài xế đã duyệt | driver@aerova.demo | DriverDemo123! |
| 60 khách bổ sung | traveler1@aerova.demo … traveler60@aerova.demo | UserDemo123! |

Chỉ profile `demo` tạo các tài khoản và dữ liệu giả này. Các hồ sơ tài xế mẫu cũ vẫn giữ nguyên.

## Các tính năng đã thêm

- `/flights`: lọc ngày, điểm đi, điểm đến; chọn 1–9 khách; tạo đơn vé một chiều; tính giá ở backend.
- `/my-trips`: danh sách vé có phân trang, tìm mã đơn/tên/mã chuyến, lọc trạng thái và thanh toán lại đơn chờ.
- `/admin`: tổng doanh thu toàn thời gian; doanh thu theo kỳ, vé bay/xe; người dùng USER, người dùng mới, đơn phát sinh, chuyến xe hoàn thành; điểm đánh giá trung bình. Có bộ lọc ngày, biểu đồ doanh thu/người dùng/đơn, xu hướng khách theo điểm đến và bảng tăng trưởng ngày.
- `/admin/bookings`, `/admin/payments`, `/admin/reviews`: xem đơn vé, giao dịch thành công, đánh giá với bộ lọc và phân trang.
- `/transfers`: lọc trạng thái/ngày đón, phân trang; chuyến hoàn thành có thanh toán demo và biểu mẫu đánh giá tài xế, chất lượng chuyến đi riêng từ 1–5 sao, kèm nhận xét.
- `/driver/jobs`: tài xế nhìn thấy phản hồi của khách trên chuyến đã hoàn thành.
- `/notifications`: chọn ngày, loại thông báo, trạng thái đã/chưa đọc; đánh dấu từng thông báo hoặc toàn bộ kết quả lọc. Phân loại: chuyến bay, chuyến xe, thanh toán, đánh giá, tài xế, hệ thống. Bộ lọc ngày dùng múi giờ Việt Nam.
- Thông báo mới được lưu khi tạo đơn, thanh toán, gửi đánh giá và thay đổi trạng thái chuyến xe. Trang thông báo cập nhật mỗi 15 giây; dashboard cập nhật mỗi 30 giây khi đang mở. Nếu đang xem hôm nay khi qua nửa đêm, trang tự chuyển sang ngày mới. Không cần cron để phát sinh thông báo từ các thao tác này.

## Dữ liệu mẫu

Lần đầu chạy profile demo sau cập nhật:

- Thêm 60 tài khoản người dùng, phân bổ ngày tham gia trong 30 ngày.
- 360 chuyến bay (60 ngày × 6 tuyến): từ 29 ngày trước đến 30 ngày sau ngày khởi tạo, qua Hà Nội, TP.HCM, Đà Nẵng, Phú Quốc và Đà Lạt.
- 420 đơn vé lịch sử: 390 đã xác nhận, 30 đã hủy; 390 giao dịch vé thành công.
- Thêm 45 chuyến xe hoàn thành, 45 thanh toán và 36 đánh giá; các chuyến chưa đánh giá được giữ để thao tác thử.
- Thêm 450 thông báo (30 ngày × 5 loại × 3 tài khoản khách chính, admin, tài xế), ngoài thông báo do các luồng cũ tạo.
- Marker `commerce-seeded-v1` ngăn tạo trùng khi khởi động lại. Ngày mẫu tính theo ngày khởi tạo, không tự dịch chuyển dữ liệu lịch sử mỗi lần chạy.

Toàn bộ số liệu là giả lập cho học tập/trình diễn. Biểu đồ đọc dữ liệu trong cơ sở dữ liệu, không dùng con số cố định trong giao diện.

## Demo nhanh

1. Đăng nhập admin → Tổng quan → chọn 7 ngày hoặc khoảng ngày tùy ý. Xem tổng tiền, biểu đồ và bảng tăng trưởng.
2. Mở Thanh toán, Vé máy bay, Đánh giá chuyến đi để đối chiếu số liệu.
3. Đăng nhập `user@aerova.demo` → Đặt vé máy bay → chọn ngày mai → đặt vé → chọn phương thức demo → xác nhận. Chuyến xuất hiện ở Chuyến đi của tôi.
4. Tạo đơn khác và chọn kịch bản Thất bại hoặc Hủy thao tác. Không ghi nhận tiền hoặc trừ ghế; có thể trả lại qua Chuyến đi của tôi.
5. Mở Chuyến xe của tôi → lọc Hoàn thành → tìm chuyến chưa có nhận xét → chấm tài xế và chất lượng, gửi đánh giá. Đăng nhập tài xế để xem phản hồi.
6. Thử luồng tài xế cũ: nhận chuyến → đến điểm đón → xác nhận Khách đã lên xe (không cần mã) → hoàn thành. Khách nhận thông báo và được mở đánh giá ngay sau hoàn thành.
7. Mở Thông báo → chọn hôm nay/hôm trước → đổi loại → lọc chưa đọc → đánh dấu đã đọc. Tài khoản chỉ xem/đánh dấu thông báo của chính mình.

## Quy tắc số liệu

- Tiền dùng số nguyên VNĐ. Tổng doanh thu = tổng `payments.amount` với trạng thái `SUCCEEDED`.
- Khoảng ngày có bao gồm ngày cuối, quy đổi ranh giới 00:00 theo `Asia/Ho_Chi_Minh`.
- Tăng trưởng doanh thu ngày = `(doanh thu hôm nay − hôm qua) / hôm qua × 100%`. Nếu hôm qua bằng 0, hiển thị `—`, không tạo phần trăm vô nghĩa.
- Đơn phát sinh gồm đơn vé và yêu cầu xe theo ngày tạo, kể cả đơn đã hủy; doanh thu chỉ gồm đã trả tiền.
- “Người dùng” là tài khoản vai trò USER (gồm tài xế), kể cả tài khoản khóa, không bao gồm ADMIN. Trang quản lý tài khoản cũ vẫn hiển thị tất cả vai trò.
- Biểu đồ xu hướng: hành khách trên đơn đã thanh toán theo ngày khởi hành. Biểu đồ điểm đến: hành khách theo ngày thanh toán. Hai chỉ số có mô tả riêng trên giao diện.
- Điểm trung bình chỉ tính đánh giá trong khoảng ngày chọn. Danh sách quản lý đánh giá hiển thị toàn bộ lịch sử và có lọc điểm/từ khóa.

## Thanh toán: phạm vi chính xác

Đây là **luồng thanh toán demo trong ứng dụng**, chưa phải kết nối VNPay/MoMo/ngân hàng. Các phương thức thẻ/chuyển khoản/ví đều mô phỏng, không thu thập số thẻ, không thu tiền và không phát hành vé hãng bay. Chỉ được bật bằng `app.demo-payments=true` trong profile demo; mặc định tắt.

- Chỉ chủ đơn được thanh toán. Giá lấy từ backend, không nhận số tiền do trình duyệt gửi.
- Ghế chưa giữ khi tạo đơn; kiểm tra lại và trừ ghế trong giao dịch khi thanh toán thành công. Không giữ ghế chờ vô thời hạn.
- Một đơn có tối đa một giao dịch thành công, nhấn lại/retry không cộng tiền hoặc trừ ghế hai lần.
- Thất bại/hủy thao tác tạo thông báo; chưa lưu thành giao dịch tài chính và không hủy đơn vé, cho phép thử lại.
- Thanh toán xe sau khi hoàn thành; chưa hỗ trợ hoàn tiền, hủy vé đã trả tiền hay đổi vé.
- Muốn thu tiền thật cần tài khoản merchant, khóa cổng thanh toán, callback HTTPS xác minh chữ ký, đối soát và hoàn tiền. Không dùng endpoint `/payments/demo` để xử lý tiền thật.

## Kiểm thử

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
