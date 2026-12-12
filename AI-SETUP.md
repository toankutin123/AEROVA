# AEROVA AI — OpenRouter và cá nhân hóa

## Bật AI: chỉ cần thêm key

Tại thư mục chứa `docker-compose.yml`, mở `.env`. Nếu chưa có file này, sao chép `.env.example` thành `.env`. Nếu đã có, giữ nguyên cấu hình database hiện tại và thêm dòng sau:

```dotenv
OPENROUTER_API_KEY=dan_api_key_cua_ban_vao_day
```

Không thêm dấu nháy quanh key. Không đặt key trong frontend hay biến `VITE_*`. Không gửi key lên chat hoặc commit Git.

Chạy tại thư mục gốc:

```powershell
docker compose up -d --build --pull always
```

Sau khi backend healthy, mở `http://localhost:5173`. Bong bóng **Hỏi AEROVA AI** ở góc phải dùng chung nghiệp vụ với trang `/assistant`; khách chưa đăng nhập được hướng dẫn đăng nhập. Trạng thái đã cấu hình chỉ xác nhận backend có key, còn key/model có dùng được hay không được kiểm tra khi gửi câu hỏi. Docker giữ cổng PostgreSQL 5433, backend 8080, frontend 5173, Adminer 8081 và timezone Asia/Ho_Chi_Minh. Database mặc định aerova, tài khoản aerova/aerova123. Không cần xóa volume database.

Các biến tùy chọn đã có giá trị mặc định:

```dotenv
OPENROUTER_MODEL=google/gemini-3.1-flash-lite
AI_DAILY_LIMIT=30
```

Model thay thế phải hỗ trợ structured outputs với JSON Schema. Key cần có quyền dùng model và đủ hạn mức OpenRouter. Backend không tự chuyển sang model khác hoặc tự thử lại request bị lỗi. Đổi `.env` xong chạy lại lệnh compose để cập nhật container; `docker compose restart` đơn thuần không nạp lại biến môi trường đã thay đổi.

Khi chạy backend trực tiếp từ thư mục `backend/` hoặc thư mục gốc, Spring cũng đọc `.env` ở thư mục gốc. Có thể dùng biến môi trường `OPENROUTER_API_KEY` để ghi đè. Không có key vẫn khởi động được và vẫn dùng được sở thích/gợi ý combo từ database.

## Luồng sử dụng

1. Mở **Sở thích của tôi** (`/preferences`): chọn nơi khởi hành, ngân sách mỗi người, phong cách du lịch, người đi cùng. Lưu theo tài khoản đang đăng nhập.
2. Mở **Holidays**: mục **Dành cho bạn** lấy combo đang công khai từ database, loại điểm đến trùng nơi khởi hành, lọc ngân sách, sắp xếp theo sở thích. Mỗi card có lý do, ngày minh họa, số khách, phòng, giá mỗi người và tổng nhóm.
3. Chọn **Quan tâm** nếu đã bật học từ phản hồi; **Không phù hợp** để ẩn combo. Có thể xóa phản hồi trong trang sở thích. Không tự thu thập lượt xem hoặc lịch sử đặt chỗ để suy đoán.
4. Mở **AEROVA AI** (`/assistant`), mô tả chuyến đi. Backend gửi nhu cầu hiện tại, tối đa 6 tin nhắn gần đây của người dùng và sở thích đang bật tới OpenRouter.
   Bong bóng AI trên các trang người dùng cũng dùng endpoint này; đóng rồi mở lại trong cùng trang vẫn giữ hội thoại. Trang quản trị và trang đăng nhập không hiển thị bong bóng.
5. Model trả ý định/bộ lọc, đề xuất ghi nhớ và câu trợ giúp ngắn bằng tiếng Việt trong JSON có cấu trúc. Backend kiểm tra dữ liệu rồi gọi nghiệp vụ Holidays hiện có để lấy giá. Giá, trạng thái đơn, liên kết và hành động do ứng dụng quản lý; trợ lý không tự xác nhận giao dịch.
6. Khi nói về sở thích thường xuyên, AI có thể hiện **Đề xuất ghi nhớ**. Chỉ bấm **Lưu sở thích này** mới ghi vào database. Bấm **Không lưu** không thay đổi hồ sơ. Đề xuất hết hạn sau 30 phút, chỉ dùng một lần và chỉ tài khoản tạo được xác nhận.
7. Bấm **Xem combo** tiếp tục vào luồng chi tiết và thanh toán hiện có; hệ thống kiểm tra giá lại ở nghiệp vụ checkout. AI không tự tạo đơn hay thanh toán.

**Ưu tiên:** yêu cầu cụ thể trong lần tìm hiện tại → sở thích đã lưu khi cá nhân hóa bật → giá trị mặc định. Tiêu chí mới chỉ dùng cho lần tìm đó; không tự ghi đè sở thích.

Nếu chưa có tiêu chí, gợi ý Holidays minh họa ngày hiện tại + 14 ngày, 2 khách, một phòng tiêu chuẩn, khởi hành HAN nếu chưa lưu nơi đi. Phòng minh họa là `ceil(số khách/2)`. Giá mỗi người là tổng nhóm chia số khách, làm tròn lên. Ngân sách là giới hạn cho giá này, không phải giá vé lẻ. Có thể thay cấu hình tại chi tiết combo.

Giờ bay và ưu tiên bay thẳng được lưu, gửi làm ngữ cảnh cho AI khi bật cá nhân hóa, nhưng chưa lọc lịch bay thực tế của combo. Chat hiện tìm **combo Holidays**, hướng người dùng sang trang nghiệp vụ cho vé lẻ/xe sân bay; chưa có AI tự tìm ghế trống hoặc tự điều phối tài xế.

## Dữ liệu và quyền riêng tư

- Mỗi API dùng ID từ phiên đăng nhập, không nhận userId để sửa sở thích của người khác. CSRF giữ nguyên như các nghiệp vụ hiện có.
- Tắt cá nhân hóa: ngừng dùng/gửi sở thích đã lưu, xóa phản hồi gợi ý. Giá trị sở thích vẫn giữ để bạn có thể bật lại.
- Tắt học từ phản hồi: xóa mục quan tâm; giữ các combo chủ động ẩn cho đến khi xóa phản hồi.
- **Xóa toàn bộ sở thích**: xóa giá trị sở thích, phản hồi, đề xuất chờ; tắt cá nhân hóa. Giữ số phiên bản rỗng để ngăn cập nhật từ tab cũ.
- Hội thoại chỉ nằm trong bộ nhớ trang trình duyệt, không có bảng lịch sử chat; tải lại/đổi trang kết thúc lịch sử. Nội dung gửi vẫn được chuyển tới OpenRouter và nhà cung cấp model để xử lý.
- Backend không tự gửi tên, email, số điện thoại, CCCD, vé hay lịch sử thanh toán. Văn bản người dùng tự nhập được gửi như đã nhập; không gửi thông tin bí mật.
- Không log API key hoặc body phản hồi lỗi của nhà cung cấp. Key không xuất hiện trong bundle frontend hay API status.
- Giới hạn mặc định 30 lượt gọi/người/ngày theo Asia/Ho_Chi_Minh, tối đa một request đang xử lý cho mỗi tài khoản trong một instance. Lượt đã gọi provider bị lỗi vẫn tính để tránh gọi lặp tốn phí. Xóa sở thích không đặt lại quota. Bộ đếm giữ tối đa khoảng 7 ngày và dọn khi có lượt gọi mới.
- Đề xuất mới thay đề xuất cũ; sửa sở thích thủ công hủy đề xuất đang chờ. Cập nhật phiên bản cũ trả 409, không ghi đè dữ liệu mới.

## Các tình huống kiểm tra thủ công

Dùng tài khoản demo `user@aerova.demo` / `UserDemo123!` và `anh@aerova.demo` / `UserDemo123!` để kiểm tra độc lập hai hồ sơ. Các tài khoản này thuộc seed demo hiện có.

| Tình huống | Kết quả mong đợi |
| --- | --- |
| Lưu HAN, thích biển, 7 triệu/người; mở Holidays | Có lý do hợp sở thích/ngân sách, hiển thị cấu hình tính giá |
| “Tôi thường thích núi và đi cùng gia đình, hãy nhớ điều này.” | Hiện đề xuất; hồ sơ chưa đổi trước khi bấm lưu |
| Từ chối đề xuất rồi tải lại Sở thích | Sở thích cũ được giữ |
| Xác nhận đề xuất rồi mở lại Sở thích | Giá trị được lưu theo đúng tài khoản |
| “Lần này tìm combo Đà Lạt từ TP.HCM, 4 người, đi sau 2 tuần, tối đa 10 triệu mỗi người.” | Lần tìm dùng SGN/DLI/4 khách thay cho sở thích cũ; không tự đổi hồ sơ |
| “Tìm combo biển dưới 1 đồng mỗi người, đi sau 2 tuần.” | Không có kết quả; không bịa combo hoặc giá |
| Tắt cá nhân hóa | Gợi ý chung, AI không nhận hồ sơ đã lưu |
| Đăng nhập tài khoản thứ hai | Không thấy sở thích hoặc phản hồi tài khoản thứ nhất |
| Key trống, key sai, hết credit hoặc provider lỗi | Báo lỗi phù hợp; không giả câu trả lời AI, không lưu đề xuất |

## Phân chia source

- `backend/.../controller/ai/AiController.java`: API sở thích, phản hồi, gợi ý, chat và xác nhận.
- `backend/.../dto/ai/AiDtos.java`: dữ liệu và giới hạn validation.
- `backend/.../repository/ai/PersonalizationRepository.java`: lưu sở thích, feedback, bản nháp và quota theo tài khoản.
- `backend/.../service/ai/PreferenceService.java`: cập nhật có phiên bản, xác nhận/từ chối/xóa.
- `backend/.../service/ai/RecommendationService.java`: lọc/ranking combo, tái sử dụng `HolidayService.priceSnapshot`.
- `backend/.../service/ai/OpenRouterClient.java`: HTTP server-to-server, JSON Schema, timeout và thông báo lỗi đã lọc.
- `backend/.../service/ai/AiAssistantService.java`: prompt tiếng Việt, điều phối model → validation → nghiệp vụ → đề xuất. Lời giải thích trợ giúp được giới hạn độ dài; giá, đặt chỗ và trạng thái riêng luôn lấy từ backend hoặc dẫn tới trang nghiệp vụ.
- `frontend/src/user/pages/ai/`: trang sở thích và trợ lý.
- `frontend/src/shared/features/ai/`: mục gợi ý và card dùng chung.
- `frontend/src/shared/data/personalization.js`: nhãn hiển thị.
- `frontend/src/user/styles/personalization.css`: giao diện desktop/mobile.

Bốn bảng mới `user_travel_preferences`, `user_recommendation_events`, `ai_memory_proposals`, `ai_daily_usage` được tạo bổ sung bằng `CREATE TABLE IF NOT EXISTS`. Cả H2 và PostgreSQL đều có schema; profile Docker chạy schema khi backend khởi động nên database có sẵn không cần reset.

## API chính

Tất cả dưới `/api/personalization`, yêu cầu đăng nhập. Các request thay đổi dữ liệu dùng CSRF.

| Method | Path | Mục đích |
| --- | --- | --- |
| GET / PUT / DELETE | `/preferences` | Đọc, lưu có version, xóa/tắt |
| POST / DELETE | `/feedback` | Ghi phản hồi / xóa phản hồi của mình |
| POST | `/recommendations` | Lọc và gợi ý từ database |
| GET | `/ai/status` | Trạng thái đã cấu hình key, model, quota; không gọi provider |
| POST | `/ai/chat` | Phân tích nhu cầu, tìm combo, đề xuất nhớ |
| POST | `/ai/proposals/{id}/confirm` | Xác nhận ghi nhớ |
| DELETE | `/ai/proposals/{id}` | Từ chối |

`/ai/status` chỉ cho biết có key, không xác minh key hoạt động. Key được xác thực khi gửi yêu cầu thực tế. Lỗi 401/403 từ OpenRouter → thông báo cấu hình key; 402 → hạn mức; 429 → giới hạn provider; timeout → thử lại. Không tự retry các request AI để tránh phát sinh thêm phí.

Tài liệu tham khảo chính thức:
- https://openrouter.ai/docs/quickstart
- https://openrouter.ai/docs/guides/features/structured-outputs
- https://openrouter.ai/google/gemini-3.1-flash-lite

## Kiểm thử

```powershell
cd backend
mvn test -Dtest=PersonalizationFlowTest,OpenRouterClientTest
cd ../frontend
npm run build
```

Các test dùng provider mô phỏng và H2, không cần key và không tính phí OpenRouter. Xem `docs/AI-VALIDATION.md` để biết kết quả xác minh của bản bàn giao, bao gồm giới hạn chưa gọi provider thật và chưa chạy Docker/PostgreSQL trong môi trường kiểm thử.
