# AEROVA Cinematic — chuyển động cho các trang nghiệp vụ

## Những trải nghiệm mới

- **Đặt vé:** địa cầu Three.js với tọa độ sân bay và đường cung theo tuyến đang chọn; máy bay chạy trên cung. Địa cầu xoay sang tuyến mới, hành trình tóm tắt và tổng tiền theo lựa chọn hiện tại. Máy bay nhỏ di chuyển giữa các bước đặt vé.
- **Chọn ghế:** sơ đồ mở như khoang máy bay, có cửa kính buồng lái, hàng ghế xuất hiện lần lượt và ghế được chọn có phản hồi. Không thay đổi quy tắc giữ ghế của backend.
- **Holidays:** ánh sáng và mây trôi chậm trên ảnh, ảnh thẻ có chiều sâu khi rê chuột. Bấm ảnh hoặc tên combo để ảnh mở rộng thành cảnh điểm đến rồi chuyển đúng trang chi tiết. Gallery và lịch trình có hiệu ứng riêng.
- **Vé và combo đã thanh toán:** mở phong bì, hiện boarding pass và dấu xác nhận. Mã vé lấy từ dữ liệu server. Hiệu ứng diễn ra một lần mỗi đơn trong phiên trình duyệt; đơn chờ thanh toán, đã hủy hoặc hoàn tiền không có dấu xác nhận.
- **Chuyến đi của tôi:** bảng khởi hành kiểu split-flap của chuyến gần nhất đã thanh toán, ghi đúng mã chuyến và điểm đi → điểm đến.
- **Xe đưa đón:** xe trên thanh tiến trình chuyển qua các mốc theo trạng thái đơn từ API. Đây là tiến trình công việc, không phải định vị GPS.
- **Admin:** địa cầu hiển thị tối đa 5 tuyến phổ biến có tọa độ được hỗ trợ. Bấm tuyến để tập trung địa cầu và xem thống kê tuyến đó. KPI nội suy đến giá trị API; đường biểu đồ và thanh thống kê có chuyển động. Tooltip và bàn phím vẫn hoạt động.
- **Các trang tài khoản:** ánh sáng ở banner, chuyển trang, phản hồi focus, thẻ và khung trợ lý xuất hiện mượt; các ô nhập giữ vị trí ổn định.

Giao diện trang chủ giữ nguyên so với bản Journey Studio trước đó. Địa cầu là minh họa cách điệu, không biểu diễn vị trí chuyến bay thực tế. Các mã HAN, SGN, DAD, PQC, DLI được hỗ trợ; tuyến ngoài danh sách này vẫn có thống kê bình thường nhưng không vẽ cung trên địa cầu.

## Cài bản cập nhật

1. Giải nén **aerova-cinematic-patch.zip**.
2. Chép thư mục `frontend` vào project `airline-project` đang dùng, chọn ghi đè các file trùng tên. Patch gồm các thành phần giao diện Journey Studio và Cinematic cần thiết; không chứa backend, `.env` hoặc database.
3. Chạy tại thư mục có `docker-compose.yml`:

   ```bash
   docker compose up -d --build --pull always
   ```

4. Mở `http://localhost:5173`, dùng Ctrl+F5 nếu CSS cũ còn được lưu trong trình duyệt.

Không cần migration hoặc seed database cho cập nhật giao diện này. Dùng lại `.env` hiện có, giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081 và múi giờ Asia/Ho_Chi_Minh. Không xóa volume để cập nhật giao diện.

**aerova-cinematic.zip** là bản source đầy đủ, có thư mục gốc `airline-project`. Bản này giữ backend của bản đã sửa lỗi VoucherService và bổ sung frontend mới. ZIP chỉ có `.env.example`; dùng lại `.env` riêng của bạn. Node modules, bản build và API key cá nhân không được đóng gói.

## Điều khiển chuyển động và hiệu năng

- Nút **Hiệu ứng** ở thanh trên các trang nghiệp vụ dừng/bật chuyển động; lựa chọn được lưu trong trình duyệt.
- Khi hệ điều hành bật giảm chuyển động, ứng dụng hiển thị cảnh tĩnh và vô hiệu hóa nút bật hiệu ứng.
- Địa cầu tải qua dynamic import, dừng render khi ra khỏi khung nhìn hoặc tab bị ẩn, giới hạn mật độ điểm ảnh và giải phóng tài nguyên WebGL khi rời trang.
- Nếu WebGL không khả dụng hoặc mất context, dùng hình địa cầu SVG dự phòng.
- Hover theo con trỏ chỉ dùng trên thiết bị có chuột. Khi in vé, bỏ phần trang trí và cố định nội dung vé.

## Phân chia trách nhiệm trong source

| File/thư mục | Trách nhiệm |
| --- | --- |
| `shared/context/CinematicContext.jsx` | Tùy chọn chuyển động và chuyển cảnh ảnh combo |
| `shared/components/cinema/RouteGlobe.jsx` | Scene, tọa độ, đường cung, render và cleanup Three.js |
| `shared/components/cinema/RouteRibbon.jsx` | Điểm đi/đến lấy từ dữ liệu được truyền vào |
| `shared/components/cinema/AnimatedNumber.jsx` | Nội suy số hiển thị đến số liệu API, hỗ trợ screen reader |
| `shared/components/cinema/BoardingReveal.jsx` | Hiệu ứng mở vé khi có trạng thái xác nhận |
| `shared/components/cinema/TransferProgress.jsx` | Ánh xạ trạng thái đơn xe sang tiến trình hiển thị |
| `shared/hooks/useCinematicDepth.js` | Độ sâu ảnh theo vị trí con trỏ, không di chuyển khung nhập |
| `shared/styles/cinematic.css` | Keyframes, responsive, chế độ tĩnh và in vé |
| `user/components/account/DepartureBoard.jsx` | Bảng ký tự lật của hành trình cá nhân |
| `FlightExperience.jsx`, `FlightBookingPage.jsx` | Tích hợp globe, tiến trình bước, tóm tắt và khoang ghế |
| `HolidaysPage.jsx`, `HolidayOrders.jsx`, `BookingDetail.jsx` | Tích hợp chuyển ảnh, gallery, itinerary và boarding pass |
| `AnalyticsDashboard.jsx` | Globe tuyến phổ biến, KPI và biểu đồ dựa trên API |

Các khối mới có comment trực tiếp trong source. Không đổi endpoint hoặc hợp đồng dữ liệu backend cho hiệu ứng.

## Kiểm chứng

Chi tiết lượt kiểm tra cuối nằm trong `cinematic-ui-results.json`. Kiểm tra trình duyệt sử dụng phản hồi API mẫu để xác minh giao diện và chuyển trạng thái; không kết nối database Docker của người dùng hoặc thực hiện giao dịch thật.

Bản build vẫn có cảnh báo kích thước chunk của Vite ở Three.js và ứng dụng chính. Globe được tách tải riêng; cảnh báo không ngăn build.
