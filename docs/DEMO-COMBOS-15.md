# 15 combo bổ sung — dữ liệu thử Holidays

Chạy `start-demo.bat`. Backend tự thêm 15 combo vào DB demo hiện có ở lần khởi động đầu sau cập nhật; không cần reset DB. Không sửa combo cũ, mật khẩu, vé hoặc lịch bay. Lần chạy sau không ghi đè giá/ẩn hiện admin đã chỉnh.

Tổng mặc định: **18 combo công khai + 1 bản nháp cũ**. Bộ bổ sung chỉ tự tạo ở profile `demo`.

Các combo dùng ảnh đúng điểm đến đã đóng gói. Tên nơi ở và giá là giả định.

Giá bảng: HAN, ngày thứ Hai, 2 người lớn, 1 phòng tiêu chuẩn, không đưa đón. Đơn vị VNĐ, giá cho cả nhóm.

| Mã | Tên combo | Đêm | Tổng giá | Mỗi khách |
|---|---|---:|---:|---:|
| danang-budget | Đà Nẵng — Biển xanh tiết kiệm | 1 | 3,200,000 | 1,600,000 |
| danang-family | Đà Nẵng — Gia đình bên biển | 2 | 7,000,000 | 3,500,000 |
| danang-romance | Đà Nẵng — Hẹn hò bên sóng | 3 | 9,000,000 | 4,500,000 |
| danang-longstay | Đà Nẵng — Một tuần chạm biển | 6 | 9,600,000 | 4,800,000 |
| danang-premium | Đà Nẵng — Kỳ nghỉ biển cao cấp | 4 | 17,800,000 | 8,900,000 |
| phuquoc-budget | Phú Quốc — Đảo xanh vừa túi tiền | 2 | 4,800,000 | 2,400,000 |
| phuquoc-family | Phú Quốc — Cả nhà ra đảo | 4 | 10,200,000 | 5,100,000 |
| phuquoc-honeymoon | Phú Quốc — Tuần trăng mật trên đảo | 5 | 18,400,000 | 9,200,000 |
| phuquoc-premium | Phú Quốc — Hoàng hôn nghỉ dưỡng | 3 | 10,000,000 | 5,000,000 |
| phuquoc-longstay | Phú Quốc — Bảy đêm giữa biển xanh | 7 | 13,300,000 | 6,650,000 |
| dalat-budget | Đà Lạt — Một đêm giữa đồi thông | 1 | 3,750,000 | 1,875,000 |
| dalat-family | Đà Lạt — Gia đình giữa rừng thông | 3 | 7,250,000 | 3,625,000 |
| dalat-romance | Đà Lạt — Hẹn nhau mùa sương | 2 | 7,100,000 | 3,550,000 |
| dalat-workation | Đà Lạt — Năm đêm sống chậm | 5 | 8,900,000 | 4,450,000 |
| dalat-premium | Đà Lạt — Biệt thự giữa sắc xanh | 4 | 17,000,000 | 8,500,000 |

## Các tình huống thử

- Tìm `gia dinh`, `TIET KIEM`, `Đà Lạt`, tên nơi ở; thử từ khóa không tồn tại rồi xóa bộ lọc.
- Chọn `Đà Nẵng · tất cả combo`: có 6 gói; chọn một gói cụ thể: có 1 gói. Tương tự mỗi điểm đến còn lại có 6 gói.
- Kết hợp điểm đến + phong cách + ngân sách. Sắp xếp giá tăng/giảm sau khi đổi nơi khởi hành HAN/SGN.
- `danang-family` đúng 3.500.000đ/khách theo cấu hình bảng: phải có trong bộ lọc tối đa 3,5 triệu. `phuquoc-premium` đúng 5.000.000đ/khách: phải có trong bộ lọc tối đa 5 triệu.
- Thứ Sáu/thứ Bảy phụ thu 250.000đ/người; ngày khác không phụ thu. Giá/người có thể vượt ngưỡng lọc sau khi đổi ngày.
- 1, 2, 3, 4, 6 khách; phòng tương ứng tối thiểu 1, 1, 2, 2, 3. Không cho 3 khách ở 1 phòng.
- Nâng phòng: cộng `roomUpgrade × nights × rooms`. `dalat-workation` không phụ phí nâng phòng.
- Bật đưa đón: `transfer × ceil(adults / 3)`. `danang-longstay` có giá đưa đón mẫu bằng 0. Thử 3 khách/4 khách để chuyển từ 1 xe sang 2 xe.
- `phuquoc-longstay` và `dalat-workation` không giảm giá. Các gói khác giảm đúng một lần cho cả nhóm.
- Lưu kế hoạch, tải lại tài khoản; backend tự tính giá. Sửa giá bằng admin rồi lưu lại kế hoạch để kiểm tra giá mới. Ẩn combo: không còn trên danh sách công khai.

## Phạm vi thanh toán

Trong bản người dùng cung cấp, thanh toán demo đã có cho **vé máy bay và chuyến xe**, gồm thành công/thất bại/hủy. Holidays hiện chỉ **tính giá và lưu kế hoạch**, chưa có đơn combo hoặc nút thanh toán combo. Bộ 15 gói này phục vụ thử tìm kiếm, bộ lọc và thành phần giá trước thanh toán; không tự tạo vé/phòng hay giao dịch đã trả tiền. Khi kiểm tra thanh toán, dùng các luồng vé/xe sẵn có. Muốn thanh toán trọn combo cần bổ sung nghiệp vụ đặt đơn combo riêng.

## Kiểm tra đã thực hiện

- Frontend production build thành công.
- 5 nhóm kiểm tra Node: dữ liệu/ảnh, tìm kiếm và điểm đến, biên ngân sách, sắp xếp, phụ phí và sức chứa phòng. Chạy từ thư mục project: `node --test frontend/tests/holiday-combos.test.mjs`.
- 45 bài kiểm tra backend sẵn có đạt; chạy lại `RoleFlowTest` gồm 7 bài đạt sau khi thêm kiểm tra migration bảo toàn sửa đổi và lưu giá cả 15 combo bằng backend.
- Kiểm tra trình duyệt với API catalogue giả lập từ chính JSON mẫu: 18 thẻ, tìm không dấu, không kết quả/xóa lọc, 6 gói mỗi điểm đến, mở chi tiết gói mới; không tràn ngang ở 320, 390, 768, 1440px; không lỗi JavaScript.
- Các file nghiệp vụ quản lý chuyến bay/thanh toán không thay đổi so với ZIP đầu vào.
