# Đánh giá combo và thẻ đơn đã đặt

- Danh mục `/holidays`, trang chi tiết combo và khu gợi ý cá nhân hiển thị điểm trung bình, số đánh giá và số khách đã đi lấy từ cơ sở dữ liệu. Chưa có đánh giá thì hiển thị rõ "Chưa có đánh giá"; không tạo điểm sao giả.
- Khách đã đi là tổng số người lớn theo snapshot của các đơn `CONFIRMED`, thanh toán thành công, chưa hoàn tiền và đã qua ngày trở về. Mỗi khách đặt trong đơn được tính một lần.
- Đánh giá công khai trên trang chi tiết chỉ gồm điểm chuyến đi, điểm lưu trú, nội dung và ngày; không trả tên, liên hệ hay mã đơn. Chỉ chủ đơn hoàn tất mới được gửi một đánh giá.
- `/holiday-orders` hiển thị thẻ ảnh lấy từ snapshot thời điểm đặt. Chọn "Xem chi tiết" mở `/holiday-orders/:id` với ảnh, lịch trình, tách giá, thanh toán, hành động và lịch sử. `/my-trips` > "Lịch sử combo" cũng có ảnh và liên kết này.
- Khi bật dữ liệu demo, bốn combo Đà Nẵng, Phú Quốc, Đà Lạt, Quy Nhơn có một đánh giá từ đơn hoàn tất của `anh@aerova.demo` nếu combo tồn tại và đang mở. Đơn Đà Nẵng của `user@aerova.demo` vẫn chưa đánh giá để thử tính năng. Khởi tạo demo có marker nên chạy lại không tạo trùng.

Chạy tại máy có Docker: `docker compose up -d --build --pull always`. PostgreSQL 5433 ở host, backend 8080, frontend 5173, Adminer 8081. Không xóa volume database khi cập nhật.
