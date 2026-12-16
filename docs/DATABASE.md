# Cấu trúc cơ sở dữ liệu

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [database/SCHEMA.md](#source-database-schema-md)


---

<a id="source-database-schema-md"></a>

## database/SCHEMA.md

### Cấu trúc cơ sở dữ liệu AEROVA

Cơ sở dữ liệu PostgreSQL 16 được xây dựng theo truy vấn JDBC và dữ liệu tĩnh thực tế trong dự án. Giữ tên bảng/cột để các API hiện có dùng được ngay. Đơn vị tiền: số nguyên VNĐ (`BIGINT`); thời điểm dùng `TIMESTAMPTZ`; các truy vấn doanh thu nhóm ngày/tháng theo `Asia/Ho_Chi_Minh`.

#### 24 bảng

| Bảng | Nội dung / quan hệ chính |
|---|---|
| app_users | Tài khoản ADMIN/USER, mật khẩu PBKDF2, số phiên, trạng thái khóa |
| password_reset_tokens | Băm token khôi phục, hạn dùng, FK đến app_users |
| holiday_packages | ID combo, nội dung JSON dạng TEXT, bật/tắt, version |
| saved_plans | Kế hoạch và giá chốt tại thời điểm lưu; UNIQUE(user_id,package_id) |
| app_settings | Cấu hình và các marker seed; không phải dữ liệu hiển thị |
| driver_profiles | Mỗi tài khoản tối đa một hồ sơ; trạng thái duyệt, xe, khu vực, hồ sơ mã hóa |
| transfer_requests | Chuyến đưa đón: khách, tài xế, giờ đón, địa chỉ, giá, trạng thái, vùng đón, tuyến, km và chi tiết giá đã chốt |
| app_notifications | Thông báo riêng từng tài khoản, nhóm thông báo, trạng thái đọc |
| transport_mutex | Một hàng khóa để tuần tự hóa thao tác giữ/nhả ghế, nhận chuyến và seed |
| transfer_rates | Một bảng giá cấu hình: loại xe, sân bay, ghế trẻ em, hành lý, version |
| booking_orders | Đơn Booking V2, PNR, request key/hash, tổng tiền, hạn giữ, thông tin liên hệ |
| flights | Mỗi lần bay có code, tuyến, lịch, giá Economy/Business, ghế còn lại, trạng thái/version |
| flight_bookings | Đặt chỗ theo chặng; order_id NULL là vé cũ, có order_id là V2 |
| payments | Thanh toán gắn đúng một vé theo chặng hoặc chuyến xe (CHECK XOR), reference duy nhất |
| trip_reviews | Một đánh giá/chuyến xe, điểm tài xế/chất lượng 1–5 |
| booking_passengers | Hành khách của đơn V2; giấy tờ mã hóa, thứ tự hành khách duy nhất trong đơn |
| flight_seats | PK(flight_id,seat_code); cabin, blocked, order giữ ghế |
| passenger_seats | Ghế hành khách theo từng chặng; không trùng ghế trong cùng booking |
| payment_refunds | Một bản hoàn tiền/thanh toán; số tiền hoàn, phí, reference |
| driver_activity | Nhật ký nhận/đón/hoàn thành/bàn giao/thanh toán/đánh giá của tài xế |
| booking_events | Lịch sử của đơn V2 |
| flight_changes | Lịch sử đổi giờ/trạng thái chuyến bay, trước/sau, người thực hiện |
| flight_impacts | Vé bị ảnh hưởng và lựa chọn chấp nhận/hoàn/đổi chuyến |
| site_content | Bổ sung: 4 nhóm dữ liệu trang chủ gốc dạng JSONB cùng đường dẫn nguồn |

Schema chính xác (PK/FK/UNIQUE/CHECK/index và kiểu cột) ở `backend/src/main/resources/schema-postgres.sql`.

#### Quan hệ đặt vé

```mermaid
erDiagram
  app_users ||--o{ booking_orders : owns
  booking_orders ||--|{ booking_passengers : includes
  booking_orders ||--|{ flight_bookings : legs
  flights ||--o{ flight_bookings : booked
  flights ||--o{ flight_seats : has
  booking_orders o|--o{ flight_seats : reserves
  flight_bookings ||--o{ passenger_seats : assigns
  flight_bookings o|--o| payments : paid
  payments ||--o| payment_refunds : refunded
```

`booking_orders` là đơn nhiều chặng; `flight_bookings` là từng chặng. Bản cũ giữ order_id NULL. Ghế `blocked` thể hiện tồn ghế đã bán của vé cũ không có danh sách hành khách. Khi mở sơ đồ lần đầu, `SeatInventory` tạo 120 ghế và giữ đúng tồn kho đang có.

#### Quan hệ tài xế

```mermaid
erDiagram
  app_users ||--o| driver_profiles : profile
  app_users ||--o{ transfer_requests : customer_or_driver
  transfer_requests o|--o| payments : paid
  transfer_requests ||--o| trip_reviews : reviewed
  transfer_requests o|--o{ driver_activity : logged
```

Tài xế vẫn có role USER; quyền nhận chuyến phụ thuộc hồ sơ đã duyệt và trạng thái sẵn sàng. Không thêm role DRIVER làm sai luồng phân quyền có sẵn.

#### Nguồn dữ liệu và cách nạp

| Nguồn | Đích | Cơ chế |
|---|---|---|
| demo/holidays.json | 4 holiday_packages | SQL sinh từ JSON; có 1 bản nháp |
| demo/holidays-extra-15.json | 15 holiday_packages | SQL sinh từ JSON |
| demo/holidays-destinations.json | 12 holiday_packages | SQL sinh từ JSON |
| config/DemoData.java | 9 tài khoản gốc, 2 kế hoạch, 5 hồ sơ, 9 chuyến xe, thông báo | db-seed gọi service gốc |
| config/CommerceDemoData.java | 60 tài khoản thêm, 360 chuyến bay, 420 vé cũ, 45 chuyến xe, thanh toán, đánh giá | Seed theo ngày chạy đầu |
| config/V2DemoData.java | 180 chuyến chiều về, 12 chuyến xe theo 3 tháng, 1 đơn khứ hồi, nhật ký | Gọi dịch vụ giữ ghế/thanh toán thật của bản demo |
| HomePage.jsx: destinations/tickets/faqs | site_content | Lưu nguyên nội dung tham khảo; không phải lịch bay bán vé |
| BookingPanel.jsx: AIRPORTS | site_content | 8 sân bay lựa chọn tham khảo |
| schema-postgres.sql | transfer_rates | Bảng giá gốc của chương trình |

`frontend/src/data/holidays.js` còn 3 combo gốc phục vụ phép tính/test frontend. Danh sách Holidays trên giao diện lấy API và DB (`useCatalog`), không đọc PACKAGES để thay dữ liệu API.

Sinh lại SQL danh mục/nội dung từ mã nguồn:

```bash
node scripts/generate_static_sql.mjs
```

Chạy lại SQL chỉ thêm mục chưa có, không ghi đè nội dung admin đã sửa. Nếu chỉnh nguồn và muốn cập nhật dữ liệu đã tồn tại, cần UPDATE có chủ đích hoặc sửa bằng giao diện admin.

#### View kiểm tra

- `v_holiday_catalog`: giải JSON thành các cột city/title/airport/nights/room_rate/discount.
- `v_driver_monthly_revenue`: doanh thu thực nhận demo theo tháng thanh toán, số chuyến đã trả tiền.
- `v_driver_statistics`: số cuốc đã nhận, đã hoàn thành, số đánh giá và điểm tài xế. Tổng hợp riêng từng bảng để tránh nhân bản số liệu khi JOIN.

Payload combo/kế hoạch tiếp tục là TEXT để giữ tương thích JDBC hiện tại; view ép về JSONB khi truy vấn. Payload giấy tờ tài xế và giấy tờ hành khách dùng AES-GCM trong Java. PostgreSQL không cần extension pgcrypto. Không đặt mật khẩu plaintext vào app_users.

Các ràng buộc chuyển trạng thái, chủ sở hữu vé, khung giờ nhận xe và chống đặt trùng ghế được kiểm tra trong transaction của service. Schema không giả định mọi luật nghiệp vụ đã được diễn đạt bằng FK/CHECK.
