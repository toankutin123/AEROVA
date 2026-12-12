# Holidays & Airport Companion

Bản cập nhật giao diện cho Holidays, combo của tôi và đặt xe sân bay. Thiết kế trang chủ, Flight, backend và dữ liệu hiện có được giữ lại.

## Giao diện mới

- Holidays có nền phong cảnh, postcard nhiều lớp, băng dán, tem đúng mã sân bay và ảnh mở rộng khi chuyển vào chi tiết.
- Bộ lọc phong cách có sticker SVG tự vẽ: vali, đảo, núi, máy ảnh và người đồng hành. Thẻ combo có ảnh, tem địa danh, tuyến khởi hành → điểm đến, đánh giá và giá theo cấu hình đang chọn.
- Chi tiết có nhật ký từng ngày: ảnh gợi mở điểm đến, ngày thực tế theo ngày khởi hành và nội dung lịch trình. Ảnh không đại diện cho khách sạn/phòng đã phát hành.
- Khung cấu hình combo giữ vị trí khi cuộn trên desktop, có nền sáng, viền rõ, tổng tiền và nút đặt/thanh toán demo hiện có. Combo đã đặt dùng thẻ postcard có sticker.
- Đặt xe có banner xe/vali, bốn bước, đồng hồ minh họa, lựa chọn xe bằng thẻ có hình và thẻ hành trình cập nhật theo dữ liệu nhập.

## Chuyển động

Sticker nổi và nghiêng nhẹ; quai vali đung đưa; sóng, cây dừa, mây và bánh xe chuyển động; máy ảnh có ánh sáng dịu; nhân vật vẫy tay. Postcard trôi, lớp giấy nghiêng, thẻ nâng khi hover; ảnh zoom, lịch trình xuất hiện khi cuộn; chuyển bước, vẽ đường minh họa, đổi xe và cập nhật tổng tiền có chuyển động.

Nút **Hiệu ứng** hiện có cho phép dừng/bật. Sticker dừng khi ngoài khung nhìn hoặc tab bị ẩn; chế độ giảm chuyển động của hệ điều hành dùng cảnh tĩnh. Chuyển động không di chuyển các ô đang nhập. Phần trang trí được bỏ khi in.

## Luồng đặt xe

1. **Điểm đón:** chọn vé đã thanh toán, chiều đưa đón, tuyến thuộc sân bay tương ứng và địa chỉ chi tiết.
2. **Ngày & giờ:** xem giờ đón backend tính từ lịch bay; nhập hành lý và ghế trẻ em. Không nhập thời gian tùy ý để tránh lệch vé liên kết.
3. **Chọn xe:** backend lọc xe đủ khách/hành lý, đề xuất xe phù hợp và báo giá theo tuyến/km. Chọn xe khác sẽ tải lại báo giá.
4. **Xác nhận:** kiểm tra người liên hệ, điện thoại, ghi chú, giờ đón và giá; gửi yêu cầu tìm tài xế. Thông tin tài xế chỉ xuất hiện khi API trả về người nhận thực tế, giữ CCCD che một phần.

Preview được chờ 250 ms và đối chiếu toàn bộ dữ liệu nhập. Phản hồi cũ không mở nút xác nhận cho dữ liệu mới. Giá, loại xe, flightId, flightVersion và rateVersion trong yêu cầu lấy từ preview hiện tại. Khi API từ chối vì giá/lịch thay đổi, tải lại vé và bảng giá rồi xác nhận lại. Sửa đơn dùng version hiện tại; chỉ sửa đơn WAITING_DRIVER. Đơn cũ chưa liên kết vé vẫn dùng trình sửa cũ.

Hình đường trong thẻ tóm tắt là minh họa khu vực. Không biểu diễn định vị GPS hay thông báo tài xế nhận giả. Thanh toán xe vẫn theo nghiệp vụ sau khi hoàn thành chuyến hiện có.

## Cài đặt

**Bản nhẹ:** giải nén `aerova-holidays-transfer-patch.zip`, chép thư mục `frontend` vào project đang dùng và ghi đè file trùng tên. Patch gồm các thay đổi Journey Studio, Cinematic và Holidays/Transfer kể từ bản monthly-top-vouchers-fixed. Có thể dùng nếu đã cài các bản giao diện trước.

**Bản đầy đủ:** `aerova-holidays-transfer.zip` có thư mục gốc `airline-project`. Dùng lại `.env` của bạn; ZIP chỉ có `.env.example`.

Chạy ở thư mục có `docker-compose.yml`:

```bash
docker compose up -d --build --pull always
```

Sau đó mở `http://localhost:5173/holidays` hoặc `http://localhost:5173/transfers/new` và Ctrl+F5. Đặt xe cần tài khoản có vé đã thanh toán.

Giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081, timezone Asia/Ho_Chi_Minh. Không cần migration/seed cho cập nhật này; không xóa volume. Patch không có backend, database hay API key cá nhân.

## Trách nhiệm trong source

| File | Mục đích |
| --- | --- |
| `shared/components/illustrations/TravelSticker.jsx` | SVG theo loại sticker, xe theo loại xe; pause khi ngoài màn hình/tab ẩn |
| `user/components/transfers/TransferVisuals.jsx` | Banner, tuyến minh họa, tóm tắt vé/báo giá và kết quả gửi yêu cầu |
| `user/pages/transfers/FlightTransferBooking.jsx` | Bốn bước, validation, preview, đối chiếu dữ liệu và POST/PUT hiện có |
| `user/pages/holidays/HolidaysPage.jsx` | Postcard, bộ lọc, tem, nhật ký và cấu hình combo |
| `shared/features/holidays/HolidayOrders.jsx` | Thẻ combo đã đặt có ảnh/sticker, giữ chi tiết và thanh toán |
| `user/pages/transfers/TransferPage.jsx` | Sticker xe trên đơn và sticker tài xế khi đã có người nhận |
| `shared/layouts/PortalLayout.jsx` | Cho phép trang đặt xe truyền banner riêng |
| `shared/styles/travel-studio.css` | Keyframes, nền giấy, tương phản ô nhập, responsive và cảnh tĩnh |

Các khối mới có comment trực tiếp trong source.

## Kiểm tra

Build Vite và 18 bài kiểm tra nghiệp vụ frontend đã qua. `travel-motion-ui-results.json` ghi các kiểm tra trình duyệt desktop, 390px, 320px; tìm kiếm/lọc combo, gallery/nhật ký, bốn bước đặt xe, tương thích hành lý, báo giá mới, xung đột giá, sửa đơn và chế độ giảm chuyển động.

Kiểm tra trình duyệt dùng phản hồi API mẫu. Không kết nối database Docker của người dùng, không thu tiền hoặc chạy lại seed. Build còn cảnh báo kích thước chunk Three.js/app của Vite; không có lỗi build.
