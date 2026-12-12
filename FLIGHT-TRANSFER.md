# Đặt xe sân bay từ vé đã thanh toán

## Cách chạy

Giữ nguyên `.env`, cùng project Compose và volume DB cũ. Trong thư mục `airline-project`:

```powershell
docker compose up -d --build
```

Mở http://localhost:5173. Không dùng `docker compose down -v` nếu muốn giữ dữ liệu.

Đăng nhập tài khoản demo `user@aerova.demo` / `UserDemo123!`, mở **Chuyến đi của tôi**, chọn vé đã xác nhận, bấm **Đặt xe ra sân bay** hoặc **Đặt xe đón tại…** ở từng chặng. Cũng có thể mở **Đặt xe sân bay** rồi chọn vé trong danh sách.

Vé demo khứ hồi được tạo theo ngày seed lần đầu. Nếu đã quá lịch bay, hãy đặt/thanh toán một vé tương lai mới rồi thử tính năng. Không tự dời ngày của các vé lịch sử.

## Luồng mới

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

## Kiểm tra ở backend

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

## Khi lịch bay thay đổi sau khi đặt xe

Bản chụp lịch bay được lưu cùng yêu cầu xe. Lúc xem, nhận chuyến hoặc bắt đầu phục vụ, backend đối chiếu lại vé/lịch hiện tại.

- Lịch đổi, đổi chặng, hủy vé, hoàn tiền hoặc phát sinh ảnh hưởng cần xử lý: hiện cảnh báo cho khách/Admin; không để tài xế mới nhận theo lịch cũ.
- Yêu cầu còn đang chờ: khách vào **Sửa yêu cầu**, tải lại vé/bảng giá và xác nhận lịch mới.
- Đã phân tài xế: liên hệ Admin để hủy hoặc mở lại sau khi trao đổi các bên. Không tự đổi giờ tài xế đã nhận.
- Nếu đã chở khách, tài xế vẫn được hoàn thành chuyến; không chặn kết thúc một chuyến xe thực tế chỉ vì vé vừa thay đổi.
- Không tự hủy chuyến xe khi hủy vé; cần xử lý riêng. Trạng thái và giá lịch sử được giữ để đối soát.

## Gợi ý xe và hướng AI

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

## Mã nguồn/API/DB

- `GET /api/transfers/flight-tickets`: các chặng đã thanh toán thuộc tài khoản hiện tại.
- `POST /api/transfers/from-flight/preview`: tính lịch, loại xe và giá.
- `POST /api/transfers/from-flight`: tạo yêu cầu gắn vé.
- `PUT /api/transfers/{id}/from-flight?version=...`: sửa yêu cầu gắn vé.
- `FlightTransferSupport.java`: quyền sở hữu vé, thông tin chuyến, giờ đón và kiểm tra thay đổi.
- `FlightTransferBooking.jsx`: biểu mẫu mới; liên kết từ từng chặng trong `BookingDetail.jsx`.
- Bổ sung `booking_id`, `flight_snapshot`, `vehicle_recommendation` và index vào `transfer_requests` ở cả H2/PostgreSQL. Schema cập nhật tự động khi backend khởi động, không cần xóa DB.
- Giữ API tạo xe thủ công cũ để tương thích dữ liệu/demo/client cũ; giao diện đặt mới dùng hoàn toàn API theo vé. Các chuyến cũ không liên kết vé vẫn có thể xem/sửa qua biểu mẫu cũ.
- Phần thống kê Admin từ DB của bản trước được giữ nguyên.

## Kết quả kiểm tra

- Toàn bộ **83 tests backend đạt**, 0 failures, 0 errors; gồm 12 tests mới cho liên kết vé/đưa đón.
- Build backend và frontend thành công.
- Kiểm tra Chromium với API thật và DB H2 demo: liên kết từ vé tự chọn đúng chặng, tạo hai chiều, đổi hành lý đổi loại xe đề xuất, sửa yêu cầu liên kết và mobile không tràn ngang. Không có JavaScript page error.
- Ảnh trong `docs/flight-transfer-outgoing-desktop.png` và `docs/flight-transfer-arriving-mobile.png`.
- Môi trường kiểm tra dùng Java 17/H2; cấu hình dự án/Docker vẫn Java 21. Chưa chạy trực tiếp PostgreSQL Docker trong môi trường này; cần xác nhận trên máy bạn bằng lệnh phía trên.
