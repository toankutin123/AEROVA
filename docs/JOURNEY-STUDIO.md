# AEROVA Journey Studio — cập nhật giao diện

## Những phần đã hoàn thiện

- Giao diện chung xanh đêm, xanh biển và điểm nhấn cam hoàng hôn; ảnh điểm đến ở đầu không gian khách hàng và admin.
- Menu chia nhóm theo nghiệp vụ. Trên điện thoại dùng ngăn kéo có nền mờ, giữ focus bàn phím, đóng bằng Escape và tự đóng khi chuyển sang desktop.
- Ô nhập có nền trắng, viền tương phản, bóng nhẹ và vòng focus xanh. Nhóm thông tin đặt vé có nền riêng để dễ nhận biết.
- Thẻ nâng khi hover, ảnh phóng nhẹ, nút có phản hồi; hiệu ứng xuất hiện khi cuộn và chuyển trang/chuyển bước bằng Framer Motion.
- Chuyến đi của tôi có thẻ hành trình gần nhất từ vé hoặc combo đã thanh toán, đếm ngày theo múi giờ Việt Nam, mở đúng vé/combo và có lối đặt xe sân bay.
- Admin có thẻ KPI, bộ lọc ngày rõ hơn, bảng dễ đọc và huy hiệu top khách hàng.
- Holidays đồng bộ thẻ ảnh, form tìm kiếm và nút đặt. Đăng nhập có khung nhập sáng hơn.
- Trang chủ có ba lối vào đặt vé, combo và xe sân bay; FAQ cập nhật theo nghiệp vụ đang có.
- Tôn trọng cài đặt giảm chuyển động của hệ điều hành. Hiệu ứng hover dùng cho thiết bị có con trỏ.

## Áp dụng bản patch vào project đang sử dụng

1. Giải nén `aerova-journey-studio-patch.zip`.
2. Chép thư mục `frontend` trong ZIP vào thư mục gốc `airline-project` của bạn, chọn ghi đè các file trùng tên. Chép thêm `docs` nếu muốn lưu tài liệu này.
3. Chạy tại thư mục có `docker-compose.yml`:

   ```bash
   docker compose up -d --build --pull always
   ```

4. Mở `http://localhost:5173`; dùng Ctrl+F5 nếu trình duyệt vẫn giữ CSS cũ.

Patch chỉ cập nhật source frontend và tài liệu. Cấu hình, API key và dữ liệu PostgreSQL của bản đang chạy được giữ nguyên. Không cần migration hoặc seed lại database cho thay đổi giao diện này.

Cấu hình Docker hiện dùng: PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081; múi giờ Asia/Ho_Chi_Minh. Không chạy `docker compose down -v` để cập nhật giao diện.

## Nếu dùng bản source đầy đủ

`aerova-journey-studio.zip` có thư mục gốc `airline-project`. Bản này lấy bản source đã sửa lỗi biên dịch VoucherService làm nền và bổ sung giao diện mới. Dùng lại `.env` của bản đang chạy. ZIP chỉ có `.env.example`, không chứa API key cá nhân.

## Cấu trúc phần giao diện mới

| File | Vai trò |
| --- | --- |
| `frontend/src/shared/styles/journey-studio.css` | Màu sắc, layout, khung nhập, thẻ, responsive, transform và giảm chuyển động |
| `frontend/src/shared/hooks/useJourneyMotion.js` | Quan sát thẻ khi cuộn; hiện lần lượt và dọn observer khi đổi trang |
| `frontend/src/shared/layouts/PortalLayout.jsx` | Menu theo nhóm, banner ảnh và điều hướng mobile |
| `frontend/src/shared/components/Icon.jsx` | Bộ biểu tượng dùng chung |
| `frontend/src/app/App.jsx` | Chuyển trang và kích hoạt hiệu ứng thẻ |
| `frontend/src/main.jsx` | Nạp stylesheet mới sau stylesheet nền |
| `frontend/src/user/components/flights/FlightExperience.jsx` | Hero điểm đến, dải hành trình và chuyển bước đặt vé |
| `frontend/src/user/components/account/UpcomingJourney.jsx` | Hành trình sắp khởi hành từ dữ liệu thực của tài khoản |
| `frontend/src/user/pages/account/TravelHub.jsx` | Tích hợp thẻ hành trình sắp tới |
| `frontend/src/user/pages/home/HomePage.jsx` | Lối vào dịch vụ và FAQ |
| `frontend/src/admin/features/analytics/AnalyticsDashboard.jsx` | Huy hiệu thứ hạng khách hàng |

## Kiểm tra đã thực hiện

- `npm run build`: thành công.
- `node --test tests/*.test.mjs`: cả 5 file test hiện có đạt.
- Chromium, desktop 1440×1000 và điện thoại 390×844: không có lỗi JavaScript khi mở đặt vé, hành trình, Holidays, đăng nhập và thống kê.
- Chọn chuyến → thông tin hành khách; vòng focus của ô nhập; liên kết đúng mã đơn của thẻ hành trình.
- Menu điện thoại, Escape, nội dung inert khi mở, tự đóng khi đổi sang desktop; không tràn ngang ở các trang đã kiểm tra.
- Tooltip biểu đồ bằng phím mũi tên; thẻ vẫn hiển thị khi bật chế độ giảm chuyển động; lối vào dịch vụ ở trang chủ chuyển đúng trang.

Các kiểm tra trình duyệt và ảnh xem trước dùng phản hồi API mẫu. Chưa kiểm tra với database Docker hoặc thực hiện thanh toán trên máy người dùng. Dữ liệu mẫu này nằm trong bộ kiểm tra tạm, không được thêm vào source chạy ứng dụng.
