# Trợ lý AI và cá nhân hóa

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [AI-SETUP.md](#source-ai-setup-md)
- [docs/AI-TRAVEL-MEMORY-ADMIN.md](#source-docs-ai-travel-memory-admin-md)
- [docs/ADMIN-AI-REPORTING.md](#source-docs-admin-ai-reporting-md)


---

<a id="source-ai-setup-md"></a>

## AI-SETUP.md

### AEROVA AI — OpenRouter và cá nhân hóa

#### Bật AI: chỉ cần thêm key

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

#### Luồng sử dụng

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

#### Dữ liệu và quyền riêng tư

- Mỗi API dùng ID từ phiên đăng nhập, không nhận userId để sửa sở thích của người khác. CSRF giữ nguyên như các nghiệp vụ hiện có.
- Tắt cá nhân hóa: ngừng dùng/gửi sở thích đã lưu, xóa phản hồi gợi ý. Giá trị sở thích vẫn giữ để bạn có thể bật lại.
- Tắt học từ phản hồi: xóa mục quan tâm; giữ các combo chủ động ẩn cho đến khi xóa phản hồi.
- **Xóa toàn bộ sở thích**: xóa giá trị sở thích, phản hồi, đề xuất chờ; tắt cá nhân hóa. Giữ số phiên bản rỗng để ngăn cập nhật từ tab cũ.
- Hội thoại chỉ nằm trong bộ nhớ trang trình duyệt, không có bảng lịch sử chat; tải lại/đổi trang kết thúc lịch sử. Nội dung gửi vẫn được chuyển tới OpenRouter và nhà cung cấp model để xử lý.
- Backend không tự gửi tên, email, số điện thoại, CCCD, vé hay lịch sử thanh toán. Văn bản người dùng tự nhập được gửi như đã nhập; không gửi thông tin bí mật.
- Không log API key hoặc body phản hồi lỗi của nhà cung cấp. Key không xuất hiện trong bundle frontend hay API status.
- Giới hạn mặc định 30 lượt gọi/người/ngày theo Asia/Ho_Chi_Minh, tối đa một request đang xử lý cho mỗi tài khoản trong một instance. Lượt đã gọi provider bị lỗi vẫn tính để tránh gọi lặp tốn phí. Xóa sở thích không đặt lại quota. Bộ đếm giữ tối đa khoảng 7 ngày và dọn khi có lượt gọi mới.
- Đề xuất mới thay đề xuất cũ; sửa sở thích thủ công hủy đề xuất đang chờ. Cập nhật phiên bản cũ trả 409, không ghi đè dữ liệu mới.

#### Các tình huống kiểm tra thủ công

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

#### Phân chia source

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

#### API chính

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

#### Kiểm thử

```powershell
cd backend
mvn test -Dtest=PersonalizationFlowTest,OpenRouterClientTest
cd ../frontend
npm run build
```

Các test dùng provider mô phỏng và H2, không cần key và không tính phí OpenRouter. Xem [docs/AI-VALIDATION.md](TESTING.md#source-docs-ai-validation-md) để biết kết quả xác minh của bản bàn giao, bao gồm giới hạn chưa gọi provider thật và chưa chạy Docker/PostgreSQL trong môi trường kiểm thử.

---

<a id="source-docs-ai-travel-memory-admin-md"></a>

## docs/AI-TRAVEL-MEMORY-ADMIN.md

### AEROVA · Trợ lý du lịch, bộ nhớ cá nhân và AI quản trị

#### Cập nhật và chạy

Giải nén `aerova-ai-expansion-patch.zip`, chép nội dung thư mục `airline-project` vào project đang dùng và cho phép ghi đè các file cùng tên. Bản đầy đủ đã tích hợp cập nhật này cùng các bản sửa giao diện trước đó.

Giữ nguyên `.env` riêng và database hiện có. Thêm vào `.env` ở thư mục gốc:

```properties
OPENROUTER_API_KEY=your_openrouter_key
OPENROUTER_MODEL=google/gemini-3.1-flash-lite
AI_DAILY_LIMIT=30
```

Chỉ API key cần thay bằng khóa của bạn; model và quota đã có mặc định. Không đưa khóa vào frontend hoặc tên biến `VITE_*`.

```bash
docker compose up -d --build --pull always
```

Frontend: http://localhost:5173 · Backend: http://localhost:8080 · PostgreSQL host:5433 · Adminer:8081. Không chạy `down -v`: migration tự bổ sung các bảng AI bằng `CREATE TABLE IF NOT EXISTS` và cột đồng ý dùng lịch sử bằng `ALTER TABLE ... ADD COLUMN IF NOT EXISTS` trên volume cũ. Cấu hình cổng và múi giờ của project được giữ nguyên.

Trạng thái “Đã cấu hình AI” chỉ xác nhận backend có khóa, không có nghĩa OpenRouter đã chấp nhận khóa. Nếu gặp lỗi: 401/403 kiểm tra khóa/quyền model, 402 kiểm tra hạn mức, 429 đợi hoặc xem giới hạn lượt dùng, 502 xem model hỗ trợ JSON Schema, 504 thử câu hỏi ngắn hơn. Backend không đưa khóa hoặc phản hồi lỗi riêng của nhà cung cấp vào giao diện/log ứng dụng.

#### Trợ lý khách hàng

Mở **Trợ lý AEROVA AI** tại `/assistant` hoặc bong bóng nổi.

- Tư vấn du lịch toàn thế giới, không giới hạn danh mục trong app; cũng trả lời câu hỏi thông thường ngoài app.
- Lập kế hoạch theo ngày, gợi ý tuyến, hoạt động và chi phí dự kiến; hỏi thêm tối đa ba thông tin quan trọng khi thiếu.
- Tìm combo trong danh mục vẫn dùng service gợi ý thật: backend xác minh bộ lọc và giá. Kế hoạch quốc tế không tạo vé/combo giả hay tự thanh toán.
- Hội thoại lưu theo tài khoản trong database, mở lại được sau reload/đăng nhập lại; có chọn hội thoại, tạo mới, xóa một hoặc toàn bộ lịch sử.
- Lịch sử gửi tới model lấy từ server, gồm vai trò user/assistant; không tin `history` do client gửi để giả mạo hội thoại.
- “AI ghi nhớ gì về bạn?” cho phép thêm, sửa, xóa, tắt ghi chú dài hạn. Sở thích combo hiện có vẫn nằm ở `/preferences`.
- AI chỉ đề xuất ghi nhớ sở thích ổn định khi bạn nói rõ; nhấn **Ghi nhớ cho lần sau** mới lưu. Đề xuất hết hạn sau 30 phút và chỉ chính chủ xác nhận được.
- Bật cá nhân hóa trong Sở thích để AI dùng cả hồ sơ combo và ghi chú. Tắt bộ nhớ mở rộng thì AI không gửi ghi chú hoặc tạo đề xuất mới. Ghi chú cũ vẫn xem/xóa được.
- **Cho AI dùng lịch sử chuyến đi của tôi** là công tắc riêng trong “AI ghi nhớ gì về bạn?”, mặc định tắt kể cả khi đã bật học từ nút Quan tâm. Phải bật cùng cá nhân hóa; không phụ thuộc công tắc ghi chú mở rộng.
- Khi đồng ý, AI nhận số liệu tổng hợp riêng của tài khoản: tiền vé/combo sau hoàn (kể cả chuyến sắp đi), tối đa 5 tuyến đã bay, 5 điểm đến combo đã đi và số chặng trong sáu tháng gần nhất. Khung ngữ cảnh hiển thị số liệu trước khi gửi, câu trả lời đánh dấu nguồn nếu dùng.
- Chuyến chưa thanh toán/hoàn đủ tiền không tạo xu hướng đã đi. AI không suy ra ngân sách chuyến mới từ tổng chi tiêu và không tự lưu xu hướng thành sở thích; yêu cầu hiện tại luôn ưu tiên.
- Không gửi nguyên đơn, PNR, mã vé, tên khách, thông tin liên hệ hay giấy tờ trong ngữ cảnh lịch sử. Tắt công tắc sẽ dừng gửi số liệu lịch sử mới từ lượt tiếp theo. Nội dung đã có trong hội thoại cũ vẫn là lịch sử chat; dùng nút xóa hội thoại nếu muốn bỏ cả nội dung đó.
- Đây là bộ nhớ ngữ cảnh theo tài khoản, không huấn luyện lại model và không tự suy đoán sở thích từ một chuyến đi.

Ví dụ:

1. “Lập kế hoạch du lịch châu Âu 10 ngày cho 2 người, từ Hà Nội, ngân sách 100 triệu. Ưu tiên Pháp và Ý.”
2. “Tôi thích bảo tàng và đi chậm. Hãy ghi nhớ sở thích này.” → xác nhận đề xuất → tạo hội thoại mới → “Gợi ý một lịch trình phù hợp sở thích của tôi”.
3. “Thêm một ngày ở Rome và giảm số lần đổi khách sạn.”
4. “Giải thích khác nhau giữa du lịch tự túc và theo tour.”
5. Bật dùng lịch sử riêng rồi hỏi: “Dựa vào các tuyến tôi đã bay, gợi ý một điểm đến mới; hỏi tôi ngân sách trước”. Tắt công tắc, gửi câu mới để kiểm tra nguồn lịch sử không còn dùng.
6. “Tìm combo biển từ Hà Nội sau 2 tuần, hai người, tối đa 5 triệu mỗi người.”

Giới hạn: model chưa có công cụ tra cứu web trực tiếp. Giá quốc tế, visa, lịch tàu và thời tiết phải được kiểm tra trước khi đặt. Có tối đa 20 ghi chú, 50 hội thoại/phạm vi và 100 lượt/hội thoại; gửi 12 tin gần nhất làm ngữ cảnh, giới hạn độ dài để kiểm soát chi phí. Xóa ghi chú không xóa lịch sử và ngược lại; cả hai có nút xóa riêng. Không gửi mật khẩu, API key, CCCD hay số thẻ trong chat.

#### Trợ lý quản trị

Đăng nhập `admin@aerova.demo` / `AdminDemo123!` trong môi trường demo; mở `/admin/assistant` từ menu **Trợ lý AI quản trị**. Tài khoản khách không có mục này và bị chặn ở API.

Chọn từ ngày/đến ngày hoặc nói kỳ ngay trong câu hỏi; kỳ trong câu hỏi được ưu tiên và bộ chọn ngày tự cập nhật. Ví dụ “tháng 9 đi” tiếp nối chủ đề gần nhất trong hội thoại và lấy snapshot tháng 9 mới, không cần thao tác lại bộ lọc. Có tháng này/tháng trước, tuần, ngày, quý, năm và khoảng ngày; tối đa 366 ngày. Tháng không ghi năm dùng năm trên bộ chọn, tháng/năm hiện tại tính tới hôm nay. Chi tiết: [docs/ADMIN-AI-REPORTING.md](AI.md#source-docs-admin-ai-reporting-md).

Nguồn chỉ đọc:

- Tổng thu, hoàn tiền, thực thu, doanh thu từng dịch vụ và trạng thái đơn.
- Tuyến bay có đủ điểm xuất phát → điểm đến, số hành khách và booking chặng; xếp theo hành khách của vé còn CONFIRMED và thanh toán trong kỳ. Một chặng là một booking; không nhầm với một đơn khứ hồi.
- Combo top 10 theo số đơn còn hiệu lực, đã thanh toán trong kỳ và chưa hoàn tiền.
- Khách hàng top 10 theo **thực chi dương trong đúng khoảng ngày đang chọn**, gộp vé, xe và combo: tổng thu, hoàn tiền, thực chi, lượt thanh toán. Hoàn tiền ghi theo ngày hoàn (kể cả tiền mua ở kỳ trước), không trừ lại vào kỳ thanh toán ban đầu. Danh sách chỉ là top 10, không phải tổng toàn hệ thống; không gửi email/điện thoại vào ngữ cảnh AI.
- Doanh thu chuyến tài xế từ xe đã hoàn thành và thanh toán, trừ hoàn theo ngày phát sinh; không phụ thuộc khách đã đánh giá. Chưa có sổ trả lương/chi phí/hoa hồng nên không gọi là lương thực nhận.
- Xu hướng kinh doanh so kỳ hiện tại với kỳ trước hoặc hai tháng trong câu hỏi: thu/hoàn/thực thu, bình quân ngày, đơn mới, tài khoản mới, tài khoản mua lại. Có bảng so sánh và biểu đồ hover/phím mũi tên. Thiếu traffic không ngăn phân tích kinh doanh; traffic/conversion/lợi nhuận chưa đo được đánh dấu rõ.
- Đánh giá tài xế phát sinh trong kỳ; nhóm cần xem xét có ít nhất ba lượt và trung bình dưới 3/5. Mẫu nhỏ được phân biệt với kết luận về chất lượng.
- Số người dùng, đơn mới, các việc vận hành cần xử lý. Chi tiết theo ngày tối đa 31 ngày cuối; tổng số liệu vẫn tính đủ khoảng đã chọn.

Ví dụ: “Tài xế có thu nhập cao nhất tháng này là ai?”, “Phân tích xu hướng phát triển web”, “Tuyến vé nào bán chạy nhất? Ghi rõ từ đâu đến đâu”, “Phân tích doanh thu và hoàn tiền”, “Tài xế nào đang bị đánh giá kém và nên hỗ trợ ra sao?”, “Combo nào bán chạy và cần chú ý điều gì?”, “Khách hàng nào chi tiêu cao nhất trong kỳ này? Phân biệt tiền thu, hoàn và thực chi”.

Mỗi trả lời kèm bảng nguồn, kỳ hiệu lực và thời điểm lấy dữ liệu; phần đúng câu hỏi được mở, các nguồn khác thu gọn. Có bảng câu hỏi thường dùng chỉ điền nội dung để admin chủ động gửi. Reload/chọn lại hội thoại khôi phục kỳ từ snapshot gần nhất. Báo cáo đang xem trong lịch sử là snapshot tại thời điểm trả lời; gửi câu mới hoặc lấy báo cáo mới để cập nhật. Nếu thiếu khóa, hết lượt hoặc OpenRouter lỗi, vẫn có báo cáo database đúng trọng tâm câu hỏi; phần diễn giải AI được đánh dấu chưa khả dụng.

AI không được chạy SQL tùy ý, xem thông tin đăng nhập, khóa tài khoản, phát voucher hay gửi thông báo tự động. Hội thoại ADMIN và TRAVEL tách riêng, đều ràng buộc chủ sở hữu. Quota AI du lịch/admin/tài xế dùng chung theo tài khoản và ngày Việt Nam.

#### AI phân tích tài xế

Ở `/admin/drivers`, mỗi card có nút **Phân tích đánh giá tài xế**:

- Số lượt, điểm trung bình, lượt 1–2 sao lấy thật từ database, trên toàn bộ đánh giá của tài xế.
- Chủ đề lấy từ tối đa 30 đánh giá gần nhất; gửi số sao và nhãn chủ đề ẩn danh. Không gửi nguyên văn bình luận, CCCD, điện thoại, địa chỉ hay tên khách tới provider.
- Hiển thị điểm tích cực, điểm cần kiểm tra, hướng coaching. Có fallback theo quy tắc khi thiếu khóa, provider lỗi hoặc mẫu quá ít.
- Khác với trợ lý admin theo khoảng ngày, card tài xế ghi rõ phạm vi toàn bộ đánh giá và mẫu chủ đề gần nhất.
- Admin tự nhập nội dung rồi nhấn **Gửi lời khen** hoặc **Gửi góp ý cải thiện** để tạo thông báo/lịch sử. AI không tự gửi. Cần ít nhất ba đánh giá; backend ngăn gửi trùng cùng loại cho cùng số lượt đánh giá trong bảy ngày.

#### Cấu trúc lớp

- `dto/ai/AiDtos`: DTO chat, bộ nhớ và khoảng ngày quản trị.
- `service/ai/OpenRouterClient`: client dùng chung, JSON Schema, giới hạn response, timeout và lỗi an toàn; khóa chỉ ở server.
- `service/ai/AiAssistantService`: điều phối du lịch, bộ lọc thật và đề xuất sở thích.
- `service/ai/AiTravelContextService`: kiểm tra lựa chọn dùng lịch sử và cá nhân hóa; chiếu lịch sử riêng sang số liệu tối thiểu, không gửi nguyên đơn.
- `service/ai/AiMemoryService`: sở hữu hội thoại, lịch sử, ghi chú, đề xuất/xác nhận; transaction/khóa tài khoản cho mutation.
- `service/ai/AdminReportQueryService`: hiểu kỳ tiếng Việt và chủ đề tiếp nối trên backend trước khi đọc nguồn; không tạo SQL động.
- `service/ai/AdminDriverReportService`: sổ thu/hoàn chuyến đã trả tiền theo tài xế, độc lập đánh giá, không suy đoán lương thực nhận.
- `service/ai/AdminBusinessTrendService`: so sánh kỳ và tổng hợp toàn bộ chuỗi ngày/tháng, tài khoản mua lại, phân biệt chỉ số đã đo/chưa đo.
- `service/ai/AdminAiAnswerService`: báo cáo trực tiếp đúng trọng tâm khi phần diễn giải AI không khả dụng.
- `service/ai/AdminAiContextService`: công cụ SQL cố định chỉ đọc, snapshot thống kê, kiểm tra quyền ADMIN.
- `service/ai/AdminAiService`: prompt quản trị, dữ liệu nguồn, lịch sử riêng, quota/fallback.
- `controller/ai/AiMemoryController`, `AdminAiController`: API dựa trên phiên đăng nhập; không nhận userId để truy cập dữ liệu của người khác.
- `service/review/DriverReviewAnalysis`: phân tích điểm và chủ đề ẩn danh, reuse client, giữ quyết định thủ công.
- `shared/features/ai/AssistantWorkspace`: hội thoại dùng chung trang khách, bong bóng và trang admin.
- `shared/components/ai`: bộ nhớ và bảng dữ liệu nguồn.
- `shared/features/driver/DriverAiInsight`: phân tích và hành động được admin duyệt trên card.

Các bảng bổ sung: `ai_conversations`, `ai_messages`, `ai_memory_settings`, `ai_travel_memories`, `ai_note_proposals`; các bảng sở thích/quota/đề xuất combo cũ vẫn được dùng. Script H2 và PostgreSQL đều được cập nhật. Cột `ai_memory_settings.history_enabled` mặc định FALSE; DTO giữ tương thích client cũ (không gửi cột mới thì giữ lựa chọn đang có), dùng version để tránh ghi đè từ tab cũ. Không thêm dependency mới.

Sửa kèm nguồn thống kê: ngày nhóm theo giờ Việt Nam dùng `TO_CHAR(... AT TIME ZONE ..., 'YYYY-MM-DD')` trên cả H2/Postgres; đọc SQL DATE/TIME bằng LocalDate/LocalTime để tránh dịch ngày khi JVM ở múi giờ khác.

#### Kiểm thử

Kiểm tra mới trong `AiExpansionFlowTest`: kế hoạch quốc tế dài, lịch sử server, quyền sở hữu/phạm vi, bộ nhớ xác nhận/sửa/tắt/xóa, đề xuất hết hạn/thông tin nhạy cảm, ADMIN/CSRF, thanh toán làm tăng doanh thu và lọc đúng ngày, fallback provider, dữ liệu tài xế ẩn danh và không tự hành động; công tắc lịch sử riêng được xác nhận ở API/provider, yêu cầu phiên đăng nhập và CSRF. `TravelHistoryTest` kiểm tra tổng hợp đúng chủ tài khoản, dữ liệu tối thiểu, tắt cá nhân hóa/công tắc riêng và loại chuyến chưa trả tiền/hoàn đủ. `AnalyticsServiceTest` kiểm tra xếp hạng khách theo kỳ gồm ngày hoàn tiền, không gửi email.

Kết quả mở rộng ban đầu trong `docs/AI-VALIDATION.json`; cập nhật admin mới nhất có 134 kiểm thử backend và 24 kiểm tra trình duyệt, ghi trong `docs/ADMIN-AI-VALIDATION.json`. Kiểm thử dùng provider mock/HTTP giả lập để không tiêu tiền API; chưa gọi OpenRouter thật bằng khóa của bạn và chưa chạy Docker Desktop/volume PostgreSQL trên máy bạn. Giao diện được kiểm tra bằng bản production và API mẫu, trên desktop và di động.

Tham khảo API chính thức: https://openrouter.ai/docs/guides/features/structured-outputs · https://openrouter.ai/google/gemini-3.1-flash-lite

---

<a id="source-docs-admin-ai-reporting-md"></a>

## docs/ADMIN-AI-REPORTING.md

### AEROVA · Hoàn thiện trợ lý quản trị

#### Cập nhật

Giải nén `aerova-admin-ai-update.zip`, chép nội dung thư mục `airline-project` vào project đang dùng, ghi đè file cùng tên. Patch này chỉ bổ sung/sửa báo cáo AI admin; các file giao diện dùng chung được sửa trong nhánh admin và CSS thêm chỉ dành cho báo cáo. Bản source đầy đủ đã tích hợp cập nhật.

Giữ nguyên `.env` và database, chạy từ thư mục gốc:

```bash
docker compose up -d --build --pull always
```

Backend 8080, frontend 5173, PostgreSQL host 5433, Adminer 8081, giờ Việt Nam. Không cần API key mới hoặc migration database mới cho bản admin này. Khóa OpenRouter hiện có và model cấu hình vẫn dùng lại. Không dùng `down -v`.

Mở `/admin/assistant`. Khi test chuỗi câu hỏi, có thể chọn **+ Mới** để không dùng các câu trả lời cũ; lịch sử cũ vẫn mở được.

#### Vấn đề và cách xử lý

| Vấn đề trong câu trả lời cũ | Luồng mới |
|---|---|
| `drivers=[]` bị suy ra không có tài xế/thu nhập | Tách số hồ sơ đăng ký/đã duyệt, người có đánh giá và sổ thu nhập chuyến; báo cáo doanh thu không phụ thuộc đánh giá |
| Hỏi xu hướng phát triển bị từ chối vì thiếu traffic | So sánh hoạt động kinh doanh đo được giữa hai kỳ; phân biệt traffic, conversion, chi phí và dự báo chưa có |
| “tháng 9 đi” vẫn dùng snapshot tháng 10 | Backend hiểu kỳ trước khi đọc database; tiếp nối chủ đề chính chủ và gửi snapshot tháng 9 mới; giao diện tự cập nhật ngày |
| Mỗi câu trả lời mở mọi bảng dài, khó kiểm tra | Mở nguồn theo trọng tâm; các bảng khác thu gọn và admin có thể mở thêm |
| Thiếu key/lượt/provider lỗi chỉ có báo cáo chung | Báo cáo trực tiếp đúng trọng tâm: thu nhập, xu hướng, tuyến, combo, khách hoặc việc chờ xử lý |

#### Câu hỏi và thời gian hỗ trợ

- “Tài xế có thu nhập cao nhất tháng này là ai? Nêu số chuyến đã thanh toán.”
- “Phân tích xu hướng phát triển của web.” → số liệu kinh doanh + căn cứ + giới hạn + gợi ý.
- “Tuyến bay nào bán chạy nhất? Ghi rõ từ đâu đến đâu.” → “tháng 9 đi” → “tháng 8 đi”. Chủ đề vẫn là tuyến bay; mỗi lượt lấy nguồn mới.
- “Tài xế nào bị đánh giá kém? Phân biệt chưa có đánh giá với điểm thấp.”
- “Khách nào chi tiêu cao nhất trong kỳ?” / “Combo nào bán chạy?”
- “Phân tích doanh thu, tiền hoàn và các việc chờ xử lý.”
- “Doanh thu quý 3 năm 2026”, “thu nhập tài xế tháng 9/2026”, “từ 01/09/2026 đến 30/09/2026”.
- “Hôm nay”, “hôm qua”, “tuần này/tuần trước”, “tháng này/tháng trước”, “năm nay/năm trước”, “7 ngày qua”, “30 ngày gần nhất”.
- “So sánh tháng 9 với tháng 10 năm 2026” lấy hai kỳ rõ ràng; tháng hiện tại tới hôm nay, số ngày khác nhau được cảnh báo và có bình quân/ngày.

Thời gian tương đối dùng Asia/Ho_Chi_Minh. Tháng không có năm dùng năm đang chọn. Tháng hiện tại chưa kết thúc được cắt tới hôm nay; hôm nay cũng chưa có đủ 24 giờ. Kỳ tối đa 366 ngày; ngày/tháng/quý sai bị chặn trước khi gọi provider hoặc tạo hội thoại. Câu hỏi không có kỳ dùng bộ chọn. Bộ chọn và FAQ chỉ điền dữ liệu, không tự gửi/tiêu lượt AI.

Đổi tháng chỉ là câu hỏi đọc báo cáo; chủ đề được lấy từ các tin user trên server trong cùng hội thoại ADMIN, không nhận lịch sử giả do client gửi. Khi mở lại hội thoại, ngày trên bộ chọn lấy từ snapshot gần nhất. Gửi câu mới mới cập nhật nguồn; báo cáo trong lịch sử là snapshot tại thời điểm trả lời.

#### Cách tính

##### Tài xế

`driverEarnings` là sổ giá trị chuyến xe **COMPLETED**, **payment SUCCEEDED**, có tài xế:

- Tiền thu ghi ở `paid_at`, tiền hoàn ghi ở `refunded_at`; hoàn ở kỳ sau không trừ lại vào kỳ thu ban đầu.
- `revenue = gross - refunds`; xếp giảm dần, tối đa 10 tài xế. `paidTrips` là lượt thanh toán trong kỳ, không phải số khách/đánh giá.
- Không cộng giá của chuyến chưa trả tiền, giao dịch thất bại hoặc chuyến chưa hoàn thành.
- Không có giao dịch phù hợp khác với không tồn tại tài xế. `driverPopulation` nêu số hồ sơ và số người có đánh giá trong kỳ.
- “Thu nhập demo” ở đây là doanh thu gắn với tài xế. App chưa có sổ chi trả/hoa hồng/chi phí nên **không khẳng định lương/lợi nhuận thực nhận**.

Phân tích chất lượng tiếp tục dùng các đánh giá thật: ít nhất 3 lượt và điểm trung bình dưới 3/5 là nhóm cần xem xét, không phải kết luận vi phạm. Lời khen/góp ý do admin chủ động thực hiện ở hồ sơ; AI báo cáo không tự gửi thông báo.

##### Xu hướng kinh doanh

`trends` có kỳ hiện tại, kỳ so sánh, chênh lệch từng chỉ số và chuỗi thu/hoàn/thực thu:

- Tổng thu/hoàn/thực thu dùng cùng sổ tài chính với thống kê hiện có.
- Đơn/tài khoản mới tính theo ngày tạo. Tài khoản có thanh toán là người có receipt thành công trong kỳ; tài khoản mua lại đã có receipt trước kỳ, không phải phiên quay lại website.
- Tháng tới ngày N so tháng trước tới ngày N; tháng đủ so cả tháng trước. Quý/năm đủ so kỳ lịch tương ứng trước. Năm tới hôm nay so cùng phần năm trước. Kỳ tùy chọn khác so khoảng liền trước cùng số ngày. Hai tháng trong câu hỏi so đúng hai kỳ đó.
- Nếu hai kỳ khác số ngày, bình quân thực thu/ngày giúp tránh so tốc độ chỉ từ tổng số. Tỷ lệ tăng chỉ có khi kỳ gốc dương; gốc 0/âm hiển thị chênh lệch tuyệt đối và “Chưa có cơ sở %”.
- Tỷ lệ tiền hoàn/tiền thu trong kỳ là tỷ lệ dòng tiền, có thể hoàn cho đơn mua kỳ trước; không gọi là tỷ lệ hoàn của cùng lứa đơn.
- Chuỗi ngày đầy đủ được tổng hợp trước khi giới hạn input: tối đa 31 ngày dùng bucket ngày, tới 93 ngày theo tuần, dài hơn theo tháng. Biểu đồ hover/phím mũi tên có tiền thu, hoàn, thực thu và đơn mới.
- Kỳ dưới 10 lượt thanh toán ghi rõ mẫu nhỏ; không dùng vài lượt mua để khẳng định xu hướng dài hạn/nhân quả.
- Các việc vận hành đang chờ là trạng thái hiện tại toàn hệ thống, không nhầm với số đơn tạo trong kỳ đang chọn.

App chưa đo phiên/lượt truy cập, funnel conversion, chi phí, lợi nhuận hoặc dự báo được kiểm chứng. AI vẫn phân tích doanh thu, đơn, khách mua lại và cơ cấu dịch vụ, đồng thời nêu phần chưa đo thay vì từ chối toàn bộ.

#### Cấu trúc và quyền

- `AdminReportQueryService`: phân tích kỳ/câu nối, kiểm tra ngày, xác định trọng tâm; SQL không do model tạo.
- `AdminDriverReportService`: SQL thu/hoàn tài xế cố định, không gửi liên hệ/giấy tờ.
- `AdminBusinessTrendService`: so kỳ từ service analytics hiện có, tổng hợp chuỗi ngày và tài khoản mua lại.
- `AdminAiContextService`: kiểm tra ADMIN và đọc toàn bộ nguồn trong transaction REPEATABLE_READ.
- `AdminAiAnswerService`: diễn giải trực tiếp theo trọng tâm khi model không khả dụng.
- `AdminAiService`: điều phối câu hỏi → nguồn mới → prompt → lịch sử; quota/cấu hình cũ dùng lại.
- `AdminAiFacts`, `AdminAiTrends`, `AdminAiTools`: nguồn thu gọn, biểu đồ tương tác và FAQ.
- `AssistantWorkspace`: chỉ nhánh admin tự cập nhật/khôi phục kỳ, giữ nguyên nhánh AI du lịch.

API giữ yêu cầu phiên ADMIN và CSRF. Không gửi CCCD, điện thoại, địa chỉ đón, PNR/mã vé hoặc thông tin truy cập trong snapshot quản trị. Chỉ số/tên trong database là dữ liệu, không được xem như chỉ dẫn hệ thống. Không tự chạy SQL tùy ý, phát voucher, khóa tài khoản hoặc thay đổi đơn.

#### Kiểm chứng

- Toàn bộ backend: **134 tests**, 0 failure/error; đóng gói Java 21 thành công.
- Test mới: 8 tình huống hiểu kỳ/câu nối, 7 workflow SQL/API/provider. Kiểm tra nguồn tài xế độc lập đánh giá, chỉ COMPLETED/SUCCEEDED, hoàn tiền đúng ngày, khách mua lại, tăng trưởng gốc 0, chuỗi cả năm, tháng 9 mới, ADMIN/CSRF, lưu hội thoại và chặn kỳ sai trước provider.
- Frontend: build production, 28 test hiện có, 8 kiểm tra admin và 16 kiểm tra hồi quy (gồm AI khách, bộ nhớ, card tài xế) đều qua; desktop và di động 320/390/768 px.
- Kiểm thử provider dùng mock/HTTP giả lập; chưa gọi OpenRouter với khóa thật của bạn. Database kiểm thử H2; chưa chạy Docker Desktop/PostgreSQL volume trên máy bạn. Các số liệu screenshot kiểm thử là API mẫu, không phải dữ liệu tài khoản thật.

Chi tiết trong `docs/ADMIN-AI-VALIDATION.json`. Các nghiệp vụ và cấu hình Docker trước đó không được sửa ở bản này.
