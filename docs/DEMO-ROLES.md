# AEROVA — thử luồng ADMIN / USER

## Chạy nhanh trên Windows

1. Giải nén toàn bộ ZIP mới vào một thư mục riêng. Cần Node.js 22.12+ (hoặc 24), JDK 21 và Maven 3.9+ trong PATH.
2. Dừng backend/frontend cũ nếu đang chiếm cổng 8080/5173.
3. Chạy `start-demo.bat` ở thư mục `airline-project`. Chờ backend báo `Started AirlineApplication` và Vite hiển thị địa chỉ.
4. Mở http://localhost:5173/login.

Chạy thủ công bằng hai terminal:

```powershell
cd backend
mvn spring-boot:run "-Dspring-boot.run.profiles=demo"
```

```powershell
cd frontend
npm ci
npm run dev
```

`start-demo.bat` chỉ tự cài npm khi chưa có node_modules; sau khi thay package-lock.json, chạy `npm ci` lại. Frontend cần backend để lấy danh sách Holidays. Nếu backend chưa chạy, trang báo lỗi và có nút thử lại; không tự đưa combo đã ẩn trở lại bằng dữ liệu frontend cũ.

## Tài khoản mẫu

| Email | Mật khẩu ban đầu | Quyền / trạng thái |
|---|---|---|
| admin@aerova.demo | AdminDemo123! | ADMIN, hoạt động |
| user@aerova.demo | UserDemo123! | USER, Lưu Thế Toàn |
| anh@aerova.demo | UserDemo123! | USER, Minh Anh |
| locked@aerova.demo | UserDemo123! | USER, đã khóa |

Đây là tài khoản giả lập chỉ được tạo khi bật profile `demo`. Mật khẩu lưu bằng PBKDF2, không lưu dạng rõ trong DB. Profile `dev` hoặc mặc định không tạo tài khoản demo.

Demo dùng DB riêng `backend/data/aerova-demo.mv.db`; chế độ thông thường dùng `backend/data/aerova.mv.db`. Không ghi đè tài khoản hiện có trong DB thông thường. Lần đầu demo tạo 9 tài khoản (gồm 5 tài xế; xem [DEMO-TRANSFERS.md](DEMO-TRANSFERS.md)), 3 combo đang hiển thị, 1 combo nháp `danang-draft` và 2 kế hoạch: Đà Nẵng của Toàn, Phú Quốc của Minh Anh.

Các thay đổi vẫn còn khi khởi động lại. Seeder chỉ chạy một lần, không đặt lại mật khẩu, quyền hoặc giá đã sửa. Muốn thử lại từ đầu: dừng backend demo, đổi tên `aerova-demo.mv.db` thành một bản sao dự phòng, rồi chạy `start-demo.bat`. Không đổi tên/xóa DB khi backend đang mở. Ngày kế hoạch mẫu được tạo theo ngày chạy lần đầu; nếu giữ DB quá lâu, hãy mở combo và chọn ngày mới.

## Kịch bản kiểm tra thủ công

Dùng cửa sổ thường cho admin và cửa sổ ẩn danh cho USER để giữ hai phiên độc lập. Dùng hai tab trong cùng cửa sổ sẽ chia sẻ cookie đăng nhập.

| Bước | Thao tác | Kết quả mong đợi |
|---|---|---|
| 1 | Chưa đăng nhập, mở `/admin` | Chuyển tới đăng nhập. |
| 2 | Đăng nhập admin mẫu | Vào `/admin`; tổng quan có 9 tài khoản, 3/4 combo hiển thị, 2 kế hoạch, 1 tài khoản bị khóa. |
| 3 | Mở Người dùng, tìm `locked@` | Chỉ còn tài khoản bị khóa. |
| 4 | Đăng nhập USER trong cửa sổ ẩn danh | Vào `/account`, thấy hồ sơ cá nhân. |
| 5 | USER mở `/admin` | Trang báo không đủ quyền; API `/api/admin/users` trả 403. |
| 6 | USER mở Kỳ nghỉ đã lưu | Chỉ thấy kế hoạch Đà Nẵng, không thấy kế hoạch của Minh Anh. |
| 7 | USER sửa tên/điện thoại rồi tải lại | Dữ liệu mới vẫn còn; email và vai trò không chỉnh được. |
| 8 | Admin đổi giá phòng Đà Nẵng thành 1.790.000₫ và lưu | Mở lại Holidays có giá mới. Chọn ngày thứ Hai, HAN, 2 người, 1 phòng tiêu chuẩn, không đưa đón: tổng 7.180.000₫. |
| 9 | USER chọn Xem kế hoạch → Lưu vào tài khoản | Backend tự tính giá; kế hoạch Đà Nẵng được cập nhật, không tạo bản trùng cho cùng combo. |
| 10 | Admin chuyển Đà Nẵng sang Ẩn / Bản nháp | Danh sách và URL công khai không còn truy cập combo; bản kế hoạch cũ vẫn giữ giá tại lúc lưu và báo combo ngừng hiển thị. |
| 11 | Admin mở lại combo | Tải lại Holidays hoặc quay lại cửa sổ sẽ lấy dữ liệu hiện tại. |
| 12 | Admin tạo combo mã `danang-test`, điền đủ thông tin, để ẩn rồi lưu | Có trong quản trị; chưa xuất hiện công khai. Mở lại và chọn Hiển thị để công bố. |
| 13 | Admin khóa `user@aerova.demo` khi USER đang đăng nhập | Yêu cầu API kế tiếp của USER bị từ chối; vào trang tài khoản lại phải đăng nhập. Đúng mật khẩu vẫn báo bị khóa. |
| 14 | Admin mở khóa USER | Đăng nhập lại thành công. |
| 15 | Admin đổi USER sang ADMIN | Phiên cũ hết hiệu lực. Đăng nhập lại vào dashboard admin. Hạ lại USER bằng admin gốc rồi đăng nhập lại: không còn quyền admin. |
| 16 | Admin quản lý tài khoản của chính mình | Không được tự khóa/hạ quyền. Backend cũng chặn; luôn giữ ít nhất một admin hoạt động. |
| 17 | USER đổi mật khẩu với mật khẩu hiện tại sai | Báo lỗi, mật khẩu không đổi. Nhập đúng và xác nhận: đăng xuất các phiên cũ; dùng mật khẩu mới để đăng nhập. |
| 18 | USER bỏ lưu một kế hoạch | Kế hoạch biến mất khỏi tài khoản của người đó; không ảnh hưởng tài khoản khác. |
| 19 | Hai cửa sổ admin mở cùng một combo; cửa sổ 1 lưu rồi cửa sổ 2 lưu | Cửa sổ 2 báo nội dung đã thay đổi, yêu cầu tải lại; không ghi đè âm thầm. |
| 20 | Đăng ký tài khoản mới | Luôn là USER, chưa có kế hoạch. |

## Quy tắc và phạm vi

- Dashboard thống kê từ DB: tài khoản, combo, kế hoạch. Chưa thống kê doanh thu vì chưa có thanh toán.
- Combo có mã cố định; dùng ẩn thay vì xóa để không phá kế hoạch đã lưu. Tạo/sửa hỗ trợ nội dung, giá, ảnh trong bộ ảnh có sẵn, thẻ phong cách, số đêm và lịch trình từng ngày. Ảnh chưa có tính năng upload.
- Giá giảm áp dụng một lần mỗi gói; phòng nâng hạng tính theo phòng × đêm; đưa đón theo xe tối đa 3 người; thứ Sáu/thứ Bảy cộng 250.000₫/khách. Mức giảm nhỏ hơn giá gói thấp nhất để tổng giá luôn dương.
- Lưu kế hoạch là thao tác cá nhân, chưa đặt vé/phòng hoặc thanh toán. Backend bỏ qua `userId`, `role`, `total` do client tự thêm vào các yêu cầu cá nhân và lấy người dùng từ phiên.
- Thay đổi role/khóa tài khoản tăng phiên bản phiên, có hiệu lực trên yêu cầu tiếp theo. Không có WebSocket để đẩy trạng thái vào trang đang đứng yên.
- Kế hoạch lưu giá tại thời điểm lưu. Mở lại combo dùng giá hiện tại; bấm lưu lại để cập nhật giá. Bộ lọc và giá phía frontend là trải nghiệm tham khảo; giá bản lưu luôn do backend tính lại.
- `/my-trips` có trạng thái chưa có đơn đặt thật; không biến kế hoạch mẫu thành vé đã xác nhận. Đưa đón và thông báo có tại `/transfers` và `/notifications`; chưa có đơn vé máy bay, thanh toán hay mã khuyến mại riêng.
- Cookie HttpOnly/SameSite và CSRF được giữ; quyền được kiểm tra ở backend. Form đăng ký không nhận quyền ADMIN.

## Kiểm thử tự động

```powershell
cd backend
mvn test
```

`AuthFlowTest`: đăng ký, phiên, đăng nhập/đăng xuất và reset mật khẩu.
`RoleFlowTest`: tài khoản demo, phân quyền, khóa/mở, nâng/hạ quyền, tự bảo vệ admin, tạo/sửa/ẩn combo, xung đột phiên bản, giá tính trên server, quyền sở hữu kế hoạch, hồ sơ và đổi mật khẩu.

```powershell
cd frontend
npm run build
node --test tests/holidays.test.mjs tests/weather.test.mjs
```

Backend test chạy H2 in-memory riêng, không sửa DB demo hoặc DB cá nhân.
