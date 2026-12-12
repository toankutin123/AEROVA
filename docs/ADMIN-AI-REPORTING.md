# AEROVA · Hoàn thiện trợ lý quản trị

## Cập nhật

Giải nén `aerova-admin-ai-update.zip`, chép nội dung thư mục `airline-project` vào project đang dùng, ghi đè file cùng tên. Patch này chỉ bổ sung/sửa báo cáo AI admin; các file giao diện dùng chung được sửa trong nhánh admin và CSS thêm chỉ dành cho báo cáo. Bản source đầy đủ đã tích hợp cập nhật.

Giữ nguyên `.env` và database, chạy từ thư mục gốc:

```bash
docker compose up -d --build --pull always
```

Backend 8080, frontend 5173, PostgreSQL host 5433, Adminer 8081, giờ Việt Nam. Không cần API key mới hoặc migration database mới cho bản admin này. Khóa OpenRouter hiện có và model cấu hình vẫn dùng lại. Không dùng `down -v`.

Mở `/admin/assistant`. Khi test chuỗi câu hỏi, có thể chọn **+ Mới** để không dùng các câu trả lời cũ; lịch sử cũ vẫn mở được.

## Vấn đề và cách xử lý

| Vấn đề trong câu trả lời cũ | Luồng mới |
|---|---|
| `drivers=[]` bị suy ra không có tài xế/thu nhập | Tách số hồ sơ đăng ký/đã duyệt, người có đánh giá và sổ thu nhập chuyến; báo cáo doanh thu không phụ thuộc đánh giá |
| Hỏi xu hướng phát triển bị từ chối vì thiếu traffic | So sánh hoạt động kinh doanh đo được giữa hai kỳ; phân biệt traffic, conversion, chi phí và dự báo chưa có |
| “tháng 9 đi” vẫn dùng snapshot tháng 10 | Backend hiểu kỳ trước khi đọc database; tiếp nối chủ đề chính chủ và gửi snapshot tháng 9 mới; giao diện tự cập nhật ngày |
| Mỗi câu trả lời mở mọi bảng dài, khó kiểm tra | Mở nguồn theo trọng tâm; các bảng khác thu gọn và admin có thể mở thêm |
| Thiếu key/lượt/provider lỗi chỉ có báo cáo chung | Báo cáo trực tiếp đúng trọng tâm: thu nhập, xu hướng, tuyến, combo, khách hoặc việc chờ xử lý |

## Câu hỏi và thời gian hỗ trợ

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

## Cách tính

### Tài xế

`driverEarnings` là sổ giá trị chuyến xe **COMPLETED**, **payment SUCCEEDED**, có tài xế:

- Tiền thu ghi ở `paid_at`, tiền hoàn ghi ở `refunded_at`; hoàn ở kỳ sau không trừ lại vào kỳ thu ban đầu.
- `revenue = gross - refunds`; xếp giảm dần, tối đa 10 tài xế. `paidTrips` là lượt thanh toán trong kỳ, không phải số khách/đánh giá.
- Không cộng giá của chuyến chưa trả tiền, giao dịch thất bại hoặc chuyến chưa hoàn thành.
- Không có giao dịch phù hợp khác với không tồn tại tài xế. `driverPopulation` nêu số hồ sơ và số người có đánh giá trong kỳ.
- “Thu nhập demo” ở đây là doanh thu gắn với tài xế. App chưa có sổ chi trả/hoa hồng/chi phí nên **không khẳng định lương/lợi nhuận thực nhận**.

Phân tích chất lượng tiếp tục dùng các đánh giá thật: ít nhất 3 lượt và điểm trung bình dưới 3/5 là nhóm cần xem xét, không phải kết luận vi phạm. Lời khen/góp ý do admin chủ động thực hiện ở hồ sơ; AI báo cáo không tự gửi thông báo.

### Xu hướng kinh doanh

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

## Cấu trúc và quyền

- `AdminReportQueryService`: phân tích kỳ/câu nối, kiểm tra ngày, xác định trọng tâm; SQL không do model tạo.
- `AdminDriverReportService`: SQL thu/hoàn tài xế cố định, không gửi liên hệ/giấy tờ.
- `AdminBusinessTrendService`: so kỳ từ service analytics hiện có, tổng hợp chuỗi ngày và tài khoản mua lại.
- `AdminAiContextService`: kiểm tra ADMIN và đọc toàn bộ nguồn trong transaction REPEATABLE_READ.
- `AdminAiAnswerService`: diễn giải trực tiếp theo trọng tâm khi model không khả dụng.
- `AdminAiService`: điều phối câu hỏi → nguồn mới → prompt → lịch sử; quota/cấu hình cũ dùng lại.
- `AdminAiFacts`, `AdminAiTrends`, `AdminAiTools`: nguồn thu gọn, biểu đồ tương tác và FAQ.
- `AssistantWorkspace`: chỉ nhánh admin tự cập nhật/khôi phục kỳ, giữ nguyên nhánh AI du lịch.

API giữ yêu cầu phiên ADMIN và CSRF. Không gửi CCCD, điện thoại, địa chỉ đón, PNR/mã vé hoặc thông tin truy cập trong snapshot quản trị. Chỉ số/tên trong database là dữ liệu, không được xem như chỉ dẫn hệ thống. Không tự chạy SQL tùy ý, phát voucher, khóa tài khoản hoặc thay đổi đơn.

## Kiểm chứng

- Toàn bộ backend: **134 tests**, 0 failure/error; đóng gói Java 21 thành công.
- Test mới: 8 tình huống hiểu kỳ/câu nối, 7 workflow SQL/API/provider. Kiểm tra nguồn tài xế độc lập đánh giá, chỉ COMPLETED/SUCCEEDED, hoàn tiền đúng ngày, khách mua lại, tăng trưởng gốc 0, chuỗi cả năm, tháng 9 mới, ADMIN/CSRF, lưu hội thoại và chặn kỳ sai trước provider.
- Frontend: build production, 28 test hiện có, 8 kiểm tra admin và 16 kiểm tra hồi quy (gồm AI khách, bộ nhớ, card tài xế) đều qua; desktop và di động 320/390/768 px.
- Kiểm thử provider dùng mock/HTTP giả lập; chưa gọi OpenRouter với khóa thật của bạn. Database kiểm thử H2; chưa chạy Docker Desktop/PostgreSQL volume trên máy bạn. Các số liệu screenshot kiểm thử là API mẫu, không phải dữ liệu tài khoản thật.

Chi tiết trong `docs/ADMIN-AI-VALIDATION.json`. Các nghiệp vụ và cấu hình Docker trước đó không được sửa ở bản này.
