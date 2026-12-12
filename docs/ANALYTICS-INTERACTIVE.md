# Biểu đồ và doanh thu theo ngày

Trong Admin → Tổng quan:
- Rê chuột trên vùng biểu đồ để xem ngày và số liệu của điểm gần nhất. Tooltip doanh thu hiển thị đầy đủ VNĐ; các biểu đồ người dùng, đơn mới và xu hướng cũng có tooltip.
- Có thể dùng Tab để chọn biểu đồ, phím trái/phải để chuyển ngày và Home/End để tới đầu/cuối kỳ.
- Chọn **Xem một ngày** hoặc **Hôm nay**; hoặc dùng **Từ ngày / Đến ngày → Áp dụng** để xem cả khoảng (tối đa 366 ngày).
- Dữ liệu cập nhật mỗi 10 giây, khi quay lại tab/cửa sổ, hoặc khi bấm **Làm mới**. Đây là tải định kỳ từ máy chủ, không phải kết nối đẩy tức thì.
- Ngày doanh thu tính theo Asia/Ho_Chi_Minh, theo ngày thu/hoàn tiền, không theo ngày bay. Doanh thu bằng tiền thanh toán thành công trừ tiền hoàn. Tạo đơn chờ thanh toán không tăng doanh thu.

## Thử thay đổi doanh thu
1. Đăng nhập admin, mở Tổng quan và chọn Hôm nay; ghi lại doanh thu.
2. Dùng trình duyệt khác hoặc cửa sổ ẩn danh để đăng nhập user. Đặt vé cho một ngày bay còn mở bán.
3. Thanh toán demo thất bại: doanh thu không đổi.
4. Thanh toán thành công: trở lại tab admin hoặc chờ tối đa một chu kỳ 10 giây (cộng thời gian phản hồi mạng), doanh thu tăng đúng số tiền đã thu.
5. Gửi lại cùng giao dịch không cộng trùng. Hoàn tiền được trừ vào ngày phát sinh hoàn tiền.
6. Chọn một ngày cũ: giao dịch hôm nay không được cộng vào ngày đó.

Đã kiểm tra production build và 8 bài CommerceFlowTest, gồm ca mới kiểm tra doanh thu hôm nay trước/sau thanh toán thất bại, thành công và gửi trùng.
