# Thanh toán combo Holidays

Mở combo → **Đặt combo & thanh toán demo** → nhập liên hệ và đồng ý điều kiện → tạo đơn → kiểm tra giá đã chốt và thanh toán. Người dùng xem lại ở menu **Đơn combo của tôi**; admin xem **Đơn combo** và **Thanh toán**.

- Backend tự tính giá, lưu snapshot và giữ giá 30 phút. Thay đổi giá/ẩn combo sau khi tạo đơn không làm đổi giá đơn đã chốt.
- Thành công xác nhận đơn, ghi một giao dịch, thông báo và tăng doanh thu Combo. Thất bại/hủy thao tác cho phép thử lại trước khi hết hạn.
- Hủy đơn chưa thanh toán miễn phí; đơn đã trả tiền được hoàn đủ demo trước ngày khởi hành theo giờ Việt Nam. Hết hạn phải tạo đơn mới. Không hoàn từ ngày khởi hành.
- Doanh thu ghi ngày thanh toán; hoàn tiền trừ vào ngày hoàn, có thể làm doanh thu ngày đó âm. Dashboard tách vé/xe/combo.
- Các đơn thuộc tài khoản, backend chặn đọc/thanh toán/hủy đơn của người khác. Gửi trùng hoặc đồng thời không thu hai lần.
- Combo là nghiệp vụ đặt đơn/thanh toán mô phỏng riêng: chưa giữ ghế chuyến bay thực tế, phòng khách sạn hoặc tự tạo cuốc xe. Không tự phát hành mã vé AVT từ đơn combo.

Chạy start-demo.bat hoặc cấu hình demo payments trên môi trường Docker đang sử dụng. Tài khoản mẫu user@aerova.demo / UserDemo123!, admin@aerova.demo / AdminDemo123! nếu đã bật seed demo. Không reset DB để thêm chức năng.
