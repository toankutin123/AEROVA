# Điều hành chuyến bay và xử lý vé bị ảnh hưởng

Bản tiếp theo của Flight Booking V2, ngày 22/09/2026. Giữ nguyên các chức năng đặt vé, xe sân bay, tài xế và báo cáo của bản trước.

## Chạy bản cập nhật

Giải nén và chạy `start-demo.bat` trên Windows, hoặc chạy hai terminal như hướng dẫn `BOOKING-V2.md`. Cần Node.js 22.12+/24, Maven 3.9+, JDK 21; môi trường Java 17 dùng thêm `-Djava.version=17` cho Maven.

Khi nâng cấp dự án cũ: dừng backend/frontend, sao lưu thư mục `backend/data` cùng khóa mã hóa; chép mã nguồn mới, giữ DB và khóa cũ, chạy `npm ci` trong `frontend`, rồi khởi động lại. Không chạy đồng thời hai backend trên cùng DB file. `schema.sql` bổ sung cột/bảng nếu chưa có; không xóa đơn cũ. Đây vẫn là cơ chế schema cho demo, chưa thay thế migration production có phiên bản.

| Tài khoản | Mật khẩu |
|---|---|
| admin@aerova.demo | AdminDemo123! |
| user@aerova.demo | UserDemo123! |
| anh@aerova.demo | UserDemo123! |
| driver@aerova.demo | DriverDemo123! |

## Các màn hình mới

| Đường dẫn | Chức năng |
|---|---|
| `/admin/flights` | Lọc khoảng ngày, mã chuyến/tuyến, trạng thái; xem giá theo hạng, tồn ghế và số đơn chặng đã thanh toán |
| `/admin/flights/new` | Tạo chuyến mới, giờ Việt Nam, giá Economy/Business |
| `/admin/flights/{id}` | Sửa giờ/giá/trạng thái; xem trước ảnh hưởng; xem sơ đồ ghế và lịch sử thay đổi |
| `/admin/flight-impacts` | Lọc vé bị ảnh hưởng theo mã/khách/ngày/trạng thái; xử lý yêu cầu đổi chuyến |
| `/my-trips` | Khách xem toàn bộ thông báo thay đổi lịch cho vé của mình, gồm vé phiên bản cũ |
| `/my-trips/{id}` | Xem lịch cũ/mới, lý do và chọn phương án cho hành trình V2 |

## Quy tắc điều hành

- Chuyến mới có trạng thái **Mở bán**, khởi hành sau ít nhất 1 giờ. Giờ đến phải sau giờ đi và cách dưới 24 giờ. Giá là số nguyên VNĐ; Business không thấp hơn Economy.
- Trạng thái gồm **Mở bán**, **Hoãn / đổi lịch**, **Đã hủy**, **Hoàn thành**. Chuyến hoãn có giờ mới rõ ràng vẫn được đặt theo lịch mới nếu còn ghế và đủ thời gian.
- **Giá mới chỉ áp dụng cho đơn tạo mới.** Đơn đang giữ và đơn đã thanh toán giữ nguyên tổng tiền. Giá Business được admin đặt riêng; chuyến từ bản V2 chưa có giá riêng dùng mức 180% Economy làm mặc định.
- Mã chuyến và tuyến cố định sau khi tạo. Nếu cần tuyến khác, tạo chuyến mới. Sơ đồ cố định 120 ghế, 18 Business/102 Economy; trang admin hiện trạng thái ghế để tra cứu, chưa hỗ trợ đổi cấu hình tàu bay hoặc khóa ghế thủ công.
- Sửa giờ bay hoặc chuyển sang trạng thái hoãn tạo thông báo cho các vé còn hoạt động. Thay đổi chỉ giá không tạo yêu cầu phản hồi.
- Chỉ đánh dấu **Hoàn thành** sau giờ đến, không đồng thời sửa giờ, và không còn vé chờ phản hồi/đổi chuyến. Chuyến đã hủy/hoàn thành không được mở lại hoặc sửa trực tiếp.

### Xem trước rồi xác nhận

Admin nhập thay đổi và lý do → “Xem trước ảnh hưởng” → xem danh sách khách/PNR, số khách, trạng thái thanh toán → “Xác nhận cập nhật chuyến bay”.

Server kiểm tra phiên bản chuyến bay và dấu vân tay danh sách vé. Nếu một admin khác sửa chuyến hoặc có đơn/thanh toán phát sinh giữa hai bước, thao tác bị chặn và yêu cầu xem trước lại. Không ghi đè âm thầm. Lịch sử lưu giờ đi/đến cũ và mới, trạng thái cũ/mới, lý do, người thực hiện và thời điểm.

## Khách xử lý lịch bay thay đổi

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

### Admin cấp chuyến thay thế

1. Mở “Vé bị ảnh hưởng”, lọc **Yêu cầu đổi chuyến**.
2. Đọc ghi chú khách, chọn ngày và chuyến cùng tuyến.
3. Xác nhận đổi chuyến. Server kiểm tra giờ bay, số ghế thực tế của đúng hạng, tương thích chặng còn lại.
4. Ghế cũ được trả, ghế mới được cấp tự động theo số hành khách; giá, PNR và khoản đã thanh toán giữ nguyên. Không tạo giao dịch thanh toán mới.
5. Khách nhận thông báo và xem lại vé để biết mã chuyến/giờ/ghế mới.

Số ghế trống ở danh sách chuyến thay thế là tổng hai hạng; server có thể từ chối nếu hạng vé khách đã mua không còn đủ ghế. Khách có thể chuyển từ yêu cầu đổi chuyến sang chấp nhận hoặc hoàn tiền trước khi admin xử lý.

## Thông báo, hoàn tiền và dữ liệu cũ

- Thông báo được lưu trong ứng dụng theo tài khoản, phân loại FLIGHT và ngày phát sinh; chưa gửi email/SMS. Thời điểm “Thông báo trong ứng dụng” là thời điểm tạo thông báo, không phải xác nhận khách đã đọc.
- Vé phiên bản cũ cũng được đưa vào danh sách ảnh hưởng; hỗ trợ chấp nhận, hoàn tiền và đổi chuyến. Vé cũ chưa có định danh ghế cá nhân nên trả/cấp lại số ghế tương ứng trong phần tồn ghế cũ.
- Hoàn tiền là bản ghi riêng, không xóa biên nhận gốc. Doanh thu admin trừ tiền hoàn theo ngày hoàn. Gọi lại không tạo khoản hoàn hoặc trả ghế lần hai.
- Cập nhật chuyến, vé, tồn ghế, tiền hoàn và thông báo nằm trong cùng giao dịch DB. Lỗi sẽ hủy toàn bộ thay đổi.
- `app.demo-payments=false` chặn thao tác cần hoàn tiền. Chưa có cổng thanh toán thật hay kết nối lịch bay hãng.
- Chưa tự cập nhật/điều phối đơn xe theo lịch bay. Giao diện nhắc khách kiểm tra lại giờ đón; đây là phần phát triển tiếp theo.

## Kịch bản thử nhanh với hai cửa sổ trình duyệt

1. Đăng nhập khách, đặt một chuyến sau vài ngày và thanh toán demo. Ghi lại mã chuyến/ngày hoặc dùng đơn khứ hồi V2 mẫu có sẵn.
2. Mở cửa sổ riêng đăng nhập admin → Quản lý chuyến bay → tìm đúng mã/ngày → thay giờ đi/đến, ghi lý do → xem trước → xác nhận.
3. Khách mở lại chi tiết vé: so sánh lịch cũ/mới và thử chấp nhận. QR xuất hiện lại khi tất cả chặng đã xử lý.
4. Admin đổi lịch lần nữa; khách yêu cầu đổi chuyến. Admin tạo/chọn chuyến cùng tuyến ngày phù hợp và xử lý yêu cầu. Đối chiếu giá trước/sau và ghế mới.
5. Với vé khác, thử khách chọn hoàn đủ tiền hoặc admin hủy chuyến. Kiểm tra thông báo, ghế, khoản hoàn và doanh thu.

Lịch bay demo được tạo theo ngày khởi tạo DB. Bản này không tự đổi/hủy dữ liệu mẫu đang có; các thay đổi phát sinh khi bạn thực hiện kịch bản trên.

## Kiểm thử

`backend`: `mvn test` (Java 17 thêm `-Djava.version=17`). `frontend`: `node --test tests/*.test.mjs` và `npm run build`.

`FlightOpsFlowTest` kiểm tra quyền/CSRF, tạo chuyến, giá giữ nguyên, đổi lịch và quyền chủ vé, hoàn tiền không phí/idempotency, vé cũ/V2, đổi chuyến và tồn ghế, bản xem trước lỗi thời, lịch mới thay lịch cũ, điều kiện hoàn thành, khứ hồi xung đột, hạng ghế hết chỗ và chặn hoàn cả hành trình đã khởi hành.

Ảnh thử giao diện trong `docs/ops-*.png` dùng dữ liệu kiểm thử riêng, không phải các chuyến mặc định được seed. Giao diện được thử ở 1440 px và 390 px. Kiểm thử không thay thế kiểm thử tải hoặc chứng nhận tích hợp thanh toán thật.
