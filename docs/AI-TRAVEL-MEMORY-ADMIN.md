# AEROVA · Trợ lý du lịch, bộ nhớ cá nhân và AI quản trị

## Cập nhật và chạy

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

## Trợ lý khách hàng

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

## Trợ lý quản trị

Đăng nhập `admin@aerova.demo` / `AdminDemo123!` trong môi trường demo; mở `/admin/assistant` từ menu **Trợ lý AI quản trị**. Tài khoản khách không có mục này và bị chặn ở API.

Chọn từ ngày/đến ngày hoặc nói kỳ ngay trong câu hỏi; kỳ trong câu hỏi được ưu tiên và bộ chọn ngày tự cập nhật. Ví dụ “tháng 9 đi” tiếp nối chủ đề gần nhất trong hội thoại và lấy snapshot tháng 9 mới, không cần thao tác lại bộ lọc. Có tháng này/tháng trước, tuần, ngày, quý, năm và khoảng ngày; tối đa 366 ngày. Tháng không ghi năm dùng năm trên bộ chọn, tháng/năm hiện tại tính tới hôm nay. Chi tiết: `docs/ADMIN-AI-REPORTING.md`.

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

## AI phân tích tài xế

Ở `/admin/drivers`, mỗi card có nút **Phân tích đánh giá tài xế**:

- Số lượt, điểm trung bình, lượt 1–2 sao lấy thật từ database, trên toàn bộ đánh giá của tài xế.
- Chủ đề lấy từ tối đa 30 đánh giá gần nhất; gửi số sao và nhãn chủ đề ẩn danh. Không gửi nguyên văn bình luận, CCCD, điện thoại, địa chỉ hay tên khách tới provider.
- Hiển thị điểm tích cực, điểm cần kiểm tra, hướng coaching. Có fallback theo quy tắc khi thiếu khóa, provider lỗi hoặc mẫu quá ít.
- Khác với trợ lý admin theo khoảng ngày, card tài xế ghi rõ phạm vi toàn bộ đánh giá và mẫu chủ đề gần nhất.
- Admin tự nhập nội dung rồi nhấn **Gửi lời khen** hoặc **Gửi góp ý cải thiện** để tạo thông báo/lịch sử. AI không tự gửi. Cần ít nhất ba đánh giá; backend ngăn gửi trùng cùng loại cho cùng số lượt đánh giá trong bảy ngày.

## Cấu trúc lớp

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

## Kiểm thử

Kiểm tra mới trong `AiExpansionFlowTest`: kế hoạch quốc tế dài, lịch sử server, quyền sở hữu/phạm vi, bộ nhớ xác nhận/sửa/tắt/xóa, đề xuất hết hạn/thông tin nhạy cảm, ADMIN/CSRF, thanh toán làm tăng doanh thu và lọc đúng ngày, fallback provider, dữ liệu tài xế ẩn danh và không tự hành động; công tắc lịch sử riêng được xác nhận ở API/provider, yêu cầu phiên đăng nhập và CSRF. `TravelHistoryTest` kiểm tra tổng hợp đúng chủ tài khoản, dữ liệu tối thiểu, tắt cá nhân hóa/công tắc riêng và loại chuyến chưa trả tiền/hoàn đủ. `AnalyticsServiceTest` kiểm tra xếp hạng khách theo kỳ gồm ngày hoàn tiền, không gửi email.

Kết quả mở rộng ban đầu trong `docs/AI-VALIDATION.json`; cập nhật admin mới nhất có 134 kiểm thử backend và 24 kiểm tra trình duyệt, ghi trong `docs/ADMIN-AI-VALIDATION.json`. Kiểm thử dùng provider mock/HTTP giả lập để không tiêu tiền API; chưa gọi OpenRouter thật bằng khóa của bạn và chưa chạy Docker Desktop/volume PostgreSQL trên máy bạn. Giao diện được kiểm tra bằng bản production và API mẫu, trên desktop và di động.

Tham khảo API chính thức: https://openrouter.ai/docs/guides/features/structured-outputs · https://openrouter.ai/google/gemini-3.1-flash-lite
