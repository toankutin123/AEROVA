# Kiểm chứng bản OpenRouter / cá nhân hóa

## Đã xác minh

- Backend compile/package thành công với Java 17 override trong môi trường kiểm thử; project và Docker vẫn giữ cấu hình Java 21 như bản gốc.
- 13 test mới: `PersonalizationFlowTest` (10) và `OpenRouterClientTest` (3) đều đạt.
- Test HTTP provider dùng server cục bộ: xác minh Bearer header, model, strict JSON Schema, response parsing và xử lý lỗi 401/402/429/500; không gọi OpenRouter thật.
- Test service/API dùng H2 và mock provider: login/CSRF, sở thích tách theo tài khoản, cập nhật version, không tự lưu bản nháp, chống xác nhận chéo tài khoản, hết hạn/không phát lại đề xuất, hủy bản nháp khi sửa tay, xóa/tắt cá nhân hóa, bounds đầu vào, quota, fallback khi thiếu key, giá từ HolidayService, loại combo ẩn/ngừng công khai và yêu cầu hiện tại ưu tiên hơn sở thích.
- Frontend production build đạt. Vite vẫn có cảnh báo kích thước chunk >500 kB; không phải lỗi build.
- Trình duyệt desktop 1440 px và mobile 390 px: lưu sở thích/tải lại, card Holidays lấy API backend thật, ẩn combo, trạng thái chưa có key. Đã sửa xung đột CSS khiến checkbox lấy độ rộng input của Portal.
- UI chat và bước xác nhận được kiểm tra bằng response mô phỏng ở trình duyệt; lưu/xác nhận thực qua backend được xác minh riêng trong integration tests. Không mô tả đây là test end-to-end với OpenRouter thật.
- Không có key thật trong project hoặc gói bàn giao. Source frontend chỉ gọi backend `/api/personalization`, không gọi OpenRouter trực tiếp.

## Kiểm thử hồi quy toàn project

Tổng cộng 96 test: 86 đạt, 10 lỗi assertion, không có test error. Các lỗi nằm ở:

| Bộ test | Tổng | Lỗi |
| --- | ---: | ---: |
| AnalyticsServiceTest | 7 | 6 |
| HolidayPaymentTest | 5 | 2 |
| CommerceFlowTest | 8 | 2 |

Đã giải nén riêng **bản gốc aerova-flight-linked-transfers.zip** và chạy lại ba bộ test này (không có code AI). Bản gốc tái hiện cùng 10 lỗi. Các assertion về doanh thu/đơn theo ngày nhận 0 thay vì giá trị mong đợi. Phần thống kê, repository dùng chung và nghiệp vụ thanh toán không được sửa trong lần tích hợp AI này. Đây là vấn đề còn tồn tại cần xử lý riêng, không khẳng định toàn project đã xanh test.

## Chưa xác minh trực tiếp

- Chưa có API key nên chưa gọi model OpenRouter thật; quyền model, credit và phản hồi thực tế cần kiểm tra sau khi thêm key.
- Không có Docker/PostgreSQL runtime trong môi trường kiểm thử. Schema PostgreSQL được bổ sung cùng cấu trúc với H2 và giữ cơ chế init/migration của project, nhưng chưa chạy stack Compose trực tiếp.
- Chưa thử tải nhiều instance. Khóa sở thích/quota nằm trong DB; giới hạn một request AI đang chạy là khóa trong từng instance.

## Cách test nhanh với key thật

1. Làm theo `AI-SETUP.md`, thêm key ở `.env` và chạy `docker compose up -d --build --pull always`.
2. Đăng nhập `user@aerova.demo`, vào `/assistant`.
3. Gửi: “Tôi thường bay từ Hà Nội, thích biển và đi cùng gia đình. Hãy ghi nhớ.”
4. Mở `/preferences` ở tab khác trước khi xác nhận: hồ sơ chưa thay đổi. Quay lại bấm **Lưu sở thích này**, tải lại trang sở thích: thấy giá trị mới.
5. Tìm combo với một nhu cầu khác và kiểm tra card dẫn sang chi tiết đúng ngày/số khách; giá checkout vẫn được xác minh lại bởi backend.
