# Tìm chuyến, chờ lịch bay và đánh giá AEROVA

## Tìm chuyến theo ngày giờ

Trang **Chuyến bay** cho phép chọn sân bay đi/đến, ngày đi hoặc khứ hồi, khung giờ cất cánh theo giờ Việt Nam, ngân sách tối đa mỗi khách và thứ tự hiển thị. Các kiểu sắp xếp: cất cánh, giá, thời lượng, điểm đánh giá tuyến. Danh sách chỉ gồm chuyến đang mở, còn ghế và cách giờ khởi hành tối thiểu một giờ. Nhãn điểm là trung bình từ **những vé đã bay và được đánh giá trên cùng tuyến**, không phải đánh giá riêng chuyến sắp bay.

Phần **Mọi người đang bay đến đâu?** hiển thị tối đa sáu tuyến theo số hành khách từ các booking `CONFIRMED` có thanh toán `SUCCEEDED` trong 90 ngày qua. Vé hủy hoặc hoàn không được tính. Bấm tuyến sẽ điền ngay sân bay đi và đến vào biểu mẫu tìm kiếm; ngày và bộ lọc vẫn do khách kiểm soát. Không có doanh số thật thì phần này hiển thị trạng thái trống, không dựng số liệu giả.

Nếu bộ lọc không trả về chuyến, khách nhấn **Báo tôi khi có chuyến**. Bản ghi theo dõi lưu tuyến, ngày, hai đầu khoảng giờ và ngân sách tùy chọn vào `flight_watches`. Khi admin tạo/sửa chuyến hoặc lượt quét nền 30 giây phát hiện chuyến phù hợp còn ghế, hệ thống chuyển yêu cầu sang `MATCHED` và gửi **một thông báo trong tài khoản** có liên kết giữ nguyên khung giờ và ngân sách trên trang đặt vé. Giá và ghế được kiểm tra lại khi khách bấm đặt. Có thể hủy yêu cầu đang chờ ngay cả khi tuyến đã xuất hiện chuyến; yêu cầu quá giờ chuyển `EXPIRED`.

## Đánh giá chuyến bay và xe đưa đón

Khách chỉ gửi một đánh giá cho mỗi chặng vé **của mình**, đã thanh toán thành công, trạng thái xác nhận và thời gian đến đã qua. Biểu mẫu ở chi tiết vé gồm điểm trải nghiệm, điểm thoải mái và nhận xét. Admin xem đánh giá tại **Đánh giá**. Đánh giá xe đã có sẵn trên chi tiết chuyến xe hoàn tất, gồm điểm tài xế và chất lượng chuyến đi.

Ngay ở phần chọn chuyến, khách có thể mở **Đọc đánh giá chuyến bay** để xem điểm trung bình toàn tuyến và tối đa 12 nhận xét mới nhất đã được đồng ý chia sẻ. Biểu mẫu đánh giá có ô chọn chia sẻ (mặc định tắt). API công khai không trả tên khách, tài khoản hoặc mã đặt chỗ; email và số điện thoại có trong bình luận được che. Các nhận xét cũ của khách giữ riêng tư. Nhận xét demo do seed tạo được mở công khai để thử luồng.

Trong môi trường demo, seed thêm đánh giá chuyến bay từ các booking mẫu thực sự đã thanh toán và có thời gian hạ cánh trong quá khứ. Seed kiểm tra `booking_id` nên chạy lại không nhân đôi. Đánh giá của booking do khách tạo mới chỉ mở sau thời gian đến; không mở sớm để tránh phản hồi sai thời điểm.

## Phân tích phản hồi tài xế

Admin xem điểm trung bình, số lượt đánh giá thấp và nhấn **Xem phân tích**. Khi có ít nhất ba đánh giá và `OPENROUTER_API_KEY` đã được cấu hình, backend chỉ gửi điểm và nhãn chủ đề rút ra từ tối đa 12 nhận xét để mô hình tóm tắt. Không gửi nguyên văn bình luận, tên khách, biển số hay số giấy tờ. Điểm và hướng gợi ý được tính theo quy tắc trong backend; nếu AI chưa cấu hình hoặc lỗi, giao diện ghi rõ là tổng hợp theo quy tắc.

Nút **Phân tích đánh giá tài xế** có trực tiếp trên từng card tại **Admin → Tài xế**. Kết quả hiển thị trong chính card đó. Card chưa có đánh giá vô hiệu hóa nút; admin vẫn có màn đánh giá tập trung để đưa ra quyết định sau khi xem xét.

Sau khi xem xét, **admin tự chọn** gửi lời khen hoặc góp ý tới tài xế. Hành động ghi vào `driver_review_actions` cùng người duyệt, số đánh giá và điểm tại lúc duyệt; tài xế nhận thông báo và xem lại ở tab **Đánh giá của khách** trên dashboard. Cần ít nhất ba đánh giá, cùng loại quyết định cho cùng tập đánh giá không được gửi lặp trong bảy ngày. AI không tự kỷ luật tài xế.

## Kiểm tra trong bản demo

1. Từ thư mục project, chạy `docker compose up -d --build --pull always`. Cấu hình mặc định giữ PostgreSQL host `5433`, backend `8080`, frontend `5173`, Adminer `8081`, timezone `Asia/Ho_Chi_Minh`.
2. Đăng nhập tài khoản khách demo và thử bấm một tuyến trong **Mọi người đang bay đến đâu?**. Đọc đánh giá công khai ngay dưới tiêu đề kết quả, đổi thứ tự sang giá thấp, bay nhanh, đánh giá tuyến; thay giờ và ngân sách để kiểm tra kết quả.
3. Chọn một ngày tương lai và khung giờ chưa có chuyến, đăng ký báo chuyến. Trong tài khoản admin, tạo chuyến đúng tuyến/ngày/giờ và giá không vượt ngân sách. Tải lại thông báo tài khoản khách và bấm liên kết để đặt vé; yêu cầu chờ chuyển sang `MATCHED`.
4. Mở phần **Đánh giá** của admin để xem đánh giá chuyến bay mẫu, đánh giá xe, phân tích tài xế và thử gửi phản hồi duyệt tay. Kiểm tra thông báo trong tài khoản tài xế.

Schema H2 và PostgreSQL được cập nhật bằng `CREATE TABLE IF NOT EXISTS`/`ALTER TABLE ... IF NOT EXISTS`, nên có thể nâng cấp database demo hiện tại mà không xóa volume.
