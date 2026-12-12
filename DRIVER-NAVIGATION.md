# Điều hướng tài xế

- `/api/driver/access` trả `registered`, `status`, `approved` của chính tài khoản. API không trả căn cước, bằng lái hay ảnh giấy tờ.
- Tài khoản thường không thấy menu tài xế ở thanh bên và dropdown. Lối đăng ký chỉ nằm trong **Tài khoản của tôi** để menu gọn hơn.
- Người đã nộp hồ sơ thấy **Hồ sơ tài xế** để xem tình trạng duyệt. Chỉ trạng thái `APPROVED` mới thấy **Khu vực tài xế** và **Doanh thu & đánh giá**.
- Đi thẳng tới `/driver/jobs` hay `/driver/dashboard` khi chưa được duyệt sẽ chuyển về hồ sơ đăng ký. Backend vẫn kiểm tra quyền với mỗi API nghiệp vụ tài xế.
- Sau khi nộp hồ sơ, menu cập nhật ngay; khi admin duyệt ở phiên khác, quay lại tab sẽ tải lại trạng thái.
