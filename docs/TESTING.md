# Kiểm thử và kết quả đã ghi nhận

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các kết quả và ghi chú dưới đây được giữ từ tài liệu cũ. Chúng phản ánh thời điểm ghi nhận, không phải kết quả kiểm thử mới của lần tổ chức tài liệu này.

## Chạy kiểm thử trên môi trường hiện tại

Từ thư mục gốc, chạy backend rồi kiểm tra frontend trong terminal riêng.

```bash
cd backend
mvn test
```

```bash
cd frontend
npm ci
npm run build
node --test tests/*.test.mjs
```

Các kịch bản dữ liệu lớn cần tạo dataset theo [DEMO](DEMO.md) trước. Các kết quả ở những chương tiếp theo là báo cáo cũ, chưa được chạy lại trong lần tổ chức tài liệu này.

## Nội dung

- [docs/ADMIN-TEST-RESULTS.md](#source-docs-admin-test-results-md)
- [docs/AI-VALIDATION.md](#source-docs-ai-validation-md)
- [docs/OPERATIONS-VALIDATION.md](#source-docs-operations-validation-md)
- [docs/STRUCTURE-VALIDATION.md](#source-docs-structure-validation-md)
- [docs/V2-VALIDATION.md](#source-docs-v2-validation-md)
- [docs/VALIDATION.md](#source-docs-validation-md)
- [database/VALIDATION.md](#source-database-validation-md)


---

<a id="source-docs-admin-test-results-md"></a>

## docs/ADMIN-TEST-RESULTS.md

### Kiểm tra cập nhật Admin statistics — 23/09/2026

Tổng hợp kết quả lần chạy cuối của từng lớp: **71 tests, 0 failures, 0 errors, 0 skipped**.

| Lớp kiểm thử | Tests | Failures | Errors |
|---|---:|---:|---:|
| RoleFlowTest | 8 | 0 | 0 |
| AnalyticsServiceTest | 7 | 0 | 0 |
| AuthFlowTest | 5 | 0 | 0 |
| BookingV2FlowTest | 11 | 0 | 0 |
| FlightOpsFlowTest | 11 | 0 | 0 |
| HolidayPaymentTest | 5 | 0 | 0 |
| CommerceFlowTest | 8 | 0 | 0 |
| TransferFlowTest | 16 | 0 | 0 |

- Frontend `npm run build`: thành công. Có cảnh báo kích thước chunk >500 kB của dự án.
- Backend package: thành công. Môi trường kiểm tra Java 17, Maven 3.9.9, H2; dự án vẫn cấu hình Java 21.
- Kiểm tra Chromium với backend/API thật trên DB H2 demo: đăng nhập Admin, render desktop 1440 px, mobile 390 px không tràn ngang, bộ lọc tháng, liên kết sang đánh giá giữ ngày lọc, ngày trống, và đối soát tổng doanh thu: đạt. Không có JavaScript page error.
- PostgreSQL/Docker chưa được chạy trong môi trường kiểm tra này vì không có server Docker/PostgreSQL.

Ảnh giao diện: `admin-analytics-db-desktop.png`, `admin-analytics-db-mobile.png` trong cùng thư mục.

Có 3 phép khẳng định của test cũ được cập nhật vì DB demo trước đây không có combo: tổng thu phải bao gồm cả sổ combo; kiểm tra đơn hết hạn phải kiểm tra giao dịch của chính đơn đó. Sau cập nhật, cả các ca hoàn tiền V2 và hoàn tiền do đổi lịch đều đạt.

---

<a id="source-docs-ai-validation-md"></a>

## docs/AI-VALIDATION.md

### Kiểm chứng bản OpenRouter / cá nhân hóa

#### Đã xác minh

- Backend compile/package thành công với Java 17 override trong môi trường kiểm thử; project và Docker vẫn giữ cấu hình Java 21 như bản gốc.
- 13 test mới: `PersonalizationFlowTest` (10) và `OpenRouterClientTest` (3) đều đạt.
- Test HTTP provider dùng server cục bộ: xác minh Bearer header, model, strict JSON Schema, response parsing và xử lý lỗi 401/402/429/500; không gọi OpenRouter thật.
- Test service/API dùng H2 và mock provider: login/CSRF, sở thích tách theo tài khoản, cập nhật version, không tự lưu bản nháp, chống xác nhận chéo tài khoản, hết hạn/không phát lại đề xuất, hủy bản nháp khi sửa tay, xóa/tắt cá nhân hóa, bounds đầu vào, quota, fallback khi thiếu key, giá từ HolidayService, loại combo ẩn/ngừng công khai và yêu cầu hiện tại ưu tiên hơn sở thích.
- Frontend production build đạt. Vite vẫn có cảnh báo kích thước chunk >500 kB; không phải lỗi build.
- Trình duyệt desktop 1440 px và mobile 390 px: lưu sở thích/tải lại, card Holidays lấy API backend thật, ẩn combo, trạng thái chưa có key. Đã sửa xung đột CSS khiến checkbox lấy độ rộng input của Portal.
- UI chat và bước xác nhận được kiểm tra bằng response mô phỏng ở trình duyệt; lưu/xác nhận thực qua backend được xác minh riêng trong integration tests. Không mô tả đây là test end-to-end với OpenRouter thật.
- Không có key thật trong project hoặc gói bàn giao. Source frontend chỉ gọi backend `/api/personalization`, không gọi OpenRouter trực tiếp.

#### Kiểm thử hồi quy toàn project

Tổng cộng 96 test: 86 đạt, 10 lỗi assertion, không có test error. Các lỗi nằm ở:

| Bộ test | Tổng | Lỗi |
| --- | ---: | ---: |
| AnalyticsServiceTest | 7 | 6 |
| HolidayPaymentTest | 5 | 2 |
| CommerceFlowTest | 8 | 2 |

Đã giải nén riêng **bản gốc aerova-flight-linked-transfers.zip** và chạy lại ba bộ test này (không có code AI). Bản gốc tái hiện cùng 10 lỗi. Các assertion về doanh thu/đơn theo ngày nhận 0 thay vì giá trị mong đợi. Phần thống kê, repository dùng chung và nghiệp vụ thanh toán không được sửa trong lần tích hợp AI này. Đây là vấn đề còn tồn tại cần xử lý riêng, không khẳng định toàn project đã xanh test.

#### Chưa xác minh trực tiếp

- Chưa có API key nên chưa gọi model OpenRouter thật; quyền model, credit và phản hồi thực tế cần kiểm tra sau khi thêm key.
- Không có Docker/PostgreSQL runtime trong môi trường kiểm thử. Schema PostgreSQL được bổ sung cùng cấu trúc với H2 và giữ cơ chế init/migration của project, nhưng chưa chạy stack Compose trực tiếp.
- Chưa thử tải nhiều instance. Khóa sở thích/quota nằm trong DB; giới hạn một request AI đang chạy là khóa trong từng instance.

#### Cách test nhanh với key thật

1. Làm theo [AI-SETUP.md](AI.md#source-ai-setup-md), thêm key ở `.env` và chạy `docker compose up -d --build --pull always`.
2. Đăng nhập `user@aerova.demo`, vào `/assistant`.
3. Gửi: “Tôi thường bay từ Hà Nội, thích biển và đi cùng gia đình. Hãy ghi nhớ.”
4. Mở `/preferences` ở tab khác trước khi xác nhận: hồ sơ chưa thay đổi. Quay lại bấm **Lưu sở thích này**, tải lại trang sở thích: thấy giá trị mới.
5. Tìm combo với một nhu cầu khác và kiểm tra card dẫn sang chi tiết đúng ngày/số khách; giá checkout vẫn được xác minh lại bởi backend.

---

<a id="source-docs-operations-validation-md"></a>

## docs/OPERATIONS-VALIDATION.md

### Kiểm tra bản Flight Operations — 22/09/2026

| Nhóm | Kết quả |
|---|---|
| Backend | 45 test đạt, 0 lỗi, 0 bỏ qua |
| FlightOpsFlowTest mới | 11 test đạt |
| Frontend logic | 9 test đạt |
| Build frontend | Thành công; còn cảnh báo bundle trên 500 KB |
| Thử giao diện Chromium | Các luồng dưới đây đạt; không có page error |

Backend chạy Maven 3.9.9, Java 17 với `-Djava.version=17`; dự án mặc định dùng Java 21. Frontend chạy Node 24 và Vite.

Đã thử trực tiếp tạo chuyến bằng form admin; tạo vé đã trả tiền; admin đổi giờ và xem trước hai đơn bị ảnh hưởng; khách chấp nhận để mở lại QR; đổi lịch lần nữa; khách gửi yêu cầu đổi chuyến; admin cấp chuyến thay thế cùng tuyến với giá niêm yết cao hơn nhưng giá đã mua giữ nguyên; khách khác yêu cầu hoàn tiền; admin hủy chuyến thay thế để kiểm tra tự hoàn đủ tiền. Tất cả dùng dữ liệu và thanh toán mô phỏng.

Giao diện kiểm tra ở 1440 px và 390 px, không có tràn ngang toàn trang. Sơ đồ ghế và bảng so sánh lịch cũ/mới được kiểm tra bằng ảnh. Chưa kiểm thử tải, email/SMS hoặc tích hợp hãng bay/cổng thanh toán thật.

Ảnh: `ops-admin-flights.png`, `ops-change-preview.png`, `ops-customer-change.png`, `ops-admin-rebooking.png`, `ops-customer-mobile.png`, `ops-admin-mobile.png`.

---

<a id="source-docs-structure-validation-md"></a>

## docs/STRUCTURE-VALIDATION.md

> Báo cáo bên dưới là lần chia cấu trúc trước. Kết quả cập nhật đưa đón hiện tại: [TRANSFER-REGIONS-KM.md](TRANSFERS.md#source-docs-transfer-regions-km-md) — 62 test backend và 16 test frontend đạt.

### Kết quả kiểm tra sau khi chia cấu trúc

#### Backend

Chạy `mvn clean test`: **57/57 đạt**, không lỗi và không bỏ qua test. Môi trường kiểm tra dùng Java 17 với `-Djava.version=17` và database H2 của bộ test; `pom.xml` và Dockerfile vẫn giữ Java 21 của dự án. Chưa chạy Docker/PostgreSQL thực tế trong lần kiểm tra này.

| Nhóm test | Số test | Failures | Errors |
|---|---:|---:|---:|
| com.airline.account.RoleFlowTest | 8 | 0 | 0 |
| com.airline.auth.AuthFlowTest | 5 | 0 | 0 |
| com.airline.booking.BookingV2FlowTest | 11 | 0 | 0 |
| com.airline.flight.FlightOpsFlowTest | 11 | 0 | 0 |
| com.airline.holidays.HolidayPaymentTest | 5 | 0 | 0 |
| com.airline.payment.CommerceFlowTest | 8 | 0 | 0 |
| com.airline.transfer.TransferFlowTest | 9 | 0 | 0 |

Đối chiếu mapping controller trước/sau: giữ nguyên **78 endpoint**, không thiếu hoặc thêm route ngoài yêu cầu. Toàn bộ package Java khớp vị trí thư mục. SQL schema, seed payload và cấu hình kết nối database không đổi.

#### Frontend

- `npm run build`: thành công. Vite còn cảnh báo bundle lớn như trước; đây không phải lỗi build.
- `node --test tests/*.test.mjs`: **16/16 đạt** (combo, bộ lọc, giá, thời tiết và múi giờ).
- Import của test và script đóng gói đã cập nhật theo đường dẫn mới.

#### Kiểm tra trình duyệt với backend demo H2

- Luồng đặt vé khứ hồi, 2 hành khách, đổi hạng vé, chọn ghế, quay lại bước trước và đối chiếu tổng tiền: đạt.
- Thanh toán thất bại rồi thử lại thành công; phát hành 4 mã vé AVT: đạt.
- Màn đặt vé ở các kích thước 320, 390, 768 và 1440 px; đổi điểm đến, trạng thái rỗng và chế độ giảm chuyển động: đạt.
- Các trang tài khoản, kế hoạch đã lưu, thông báo, đơn holiday, đặt xe và đăng ký tài xế: mở thành công.
- Các màn admin: tổng quan, chuyến bay, tạo chuyến, vé ảnh hưởng, tài khoản, combo, tạo combo, đơn holiday, đặt vé, thanh toán, đánh giá, tài xế và đưa đón: mở thành công.
- Admin tạo vé demo ngẫu nhiên đã thanh toán: đạt. Không ghi nhận lỗi JavaScript chưa được xử lý.

Công cụ tạo SQL đã cập nhật đường dẫn mới; danh mục sân bay được lưu riêng tại `backend/src/main/resources/demo/airports.json` để không phụ thuộc widget trang chủ. Không ghi đè file SQL hiện tại khi kiểm tra.

---

<a id="source-docs-v2-validation-md"></a>

## docs/V2-VALIDATION.md

### Kết quả kiểm tra Flight Booking V2

Kiểm tra ngày 21/09/2026 trên bản mã nguồn đi kèm.

| Nhóm | Kết quả |
|---|---|
| Backend Spring Boot / H2 | 34 test đạt, 0 lỗi, 0 bỏ qua |
| Trong đó BookingV2FlowTest | 8 test đạt |
| Frontend logic hiện có | 9 test đạt |
| Vite production build | Thành công |
| Trình duyệt Chromium | Không có page error trong các luồng bên dưới |

Môi trường kiểm tra backend: Java 17 với `-Djava.version=17`, Maven 3.9.9. Cấu hình dự án mặc định là Java 21. Frontend: Node 24. Bản build còn cảnh báo bundle lớn hơn 500 KB; chưa tối ưu tách bundle trong phạm vi V2.

#### Luồng đã thử trực tiếp trên trình duyệt

- Khách chọn chuyến khứ hồi → thông tin hành khách → Economy chặng đi/Business chặng về → ghế → giữ chỗ 15 phút.
- Thử thanh toán thất bại → thanh toán thành công → vé QR → in PDF → mở đặt xe với tham số từ vé.
- Xác minh QR khi vé còn hiệu lực → hủy và hoàn tiền demo → QR không còn hiệu lực.
- Tài xế mở báo cáo tháng → đổi sang tháng trước → xuất CSV → lọc nhật ký hoàn thành → lọc đánh giá 5 sao.
- Admin xem năm thẻ tài xế có thống kê và mở báo cáo tài xế.
- Giao diện 1440 px và 390 px: không tràn ngang toàn trang; bảng/tab có cuộn ngang trong vùng riêng.
- PDF cho vé khứ hồi một hành khách: 1 trang, không có trang trắng thừa.

#### Ảnh kiểm tra

- `v2-admin-drivers.png`: số cuốc, đánh giá trên thẻ tài xế.
- `v2-driver-dashboard.png`: doanh thu và biểu đồ.
- `v2-driver-reviews.png`, `v2-driver-mobile.png`: đánh giá khách hàng và giao diện điện thoại.
- `v2-seat-selection.png`: chọn ghế hai chặng.
- `v2-ticket.png`: vé QR và lịch sử đơn.
- `v2-flight-mobile.png`: chọn chuyến trên điện thoại.

Ảnh và số liệu là dữ liệu mô phỏng; PNR/mã giao dịch trong ảnh sinh riêng cho lần kiểm tra. Không chứng nhận tích hợp hãng bay/cổng thanh toán thật hoặc khả năng chịu tải production.

---

<a id="source-docs-validation-md"></a>

## docs/VALIDATION.md

### Kiểm tra bản đưa đón sân bay — 20/09/2026

- `mvn -o -Djava.version=17 test`: **19 test đạt**, 0 lỗi (9 TransferFlowTest, 5 RoleFlowTest, 5 AuthFlowTest). Project mặc định JDK 21; môi trường kiểm tra dùng JDK 17.
- Frontend Vite build thành công. Có cảnh báo kích thước chunk Three.js, không phải lỗi build.
- Browser Chromium với 3 phiên riêng: admin duyệt tài xế; khách tạo/sửa đơn; tài xế nhận, chuyển trạng thái, nhập sai/đúng mã, hoàn thành; khách nhận thông báo và CCCD đã che; admin mở lại chuyến của tài xế bị tạm khóa; tài xế mới bật sẵn sàng; gửi hồ sơ 6 ảnh. **11 nhóm kiểm tra đạt**, không có lỗi JavaScript chưa xử lý.
- Bố cục được kiểm tra ở 320, 390, 768 và 1440px; không tràn ngang toàn trang. Bảng quản trị cuộn ngang bên trong vùng bảng.
- Test nhận đồng thời xác nhận mỗi đơn chỉ gán một tài xế; một tài xế không nhận được hai đơn trùng khoảng lịch. API xác nhận dữ liệu giấy tờ đầy đủ không ra DTO khách, không trả mã đón; chặn quyền sở hữu đơn, sai vùng đón và sai thứ tự trạng thái.
- Ảnh chụp của phần đưa đón có tiền tố `transfer-`. Avatar và giấy tờ có nhãn DEMO. Các báo cáo và ảnh khác bên dưới thuộc các lần kiểm tra tính năng trước.

Kết quả chi tiết: `transfers-backend-results.json`, `transfers-ui-results.json`. Browser QA chạy backend từ các class vừa biên dịch và thư viện của ứng dụng; không phát hành JAR dựng sẵn trong ZIP.

---

### Kiểm tra bản cập nhật — 19/09/2026

- Frontend: `npm run build` thành công.
- Backend: đóng gói thành công; 5 kiểm thử tích hợp `AuthFlowTest` đã qua, không lỗi, không bỏ qua.
- Môi trường kiểm tra: Node 24; Java 17 với `-Djava.version=17`. Cấu hình dự án vẫn giữ JDK 21 như bản gốc. Chưa chạy riêng bằng JDK 21 trong môi trường này.
- Trình duyệt Chromium: 13 kiểm tra luồng/thông báo đã qua, không có exception JavaScript ngoài dự kiến.

Các kiểm tra trình duyệt gồm chuyển hướng trang được bảo vệ; trường bắt buộc và mật khẩu xác nhận; đăng ký thật; từ chối mật khẩu sai; đăng nhập trở lại My trips; giữ phiên sau tải lại; cookie HttpOnly/SameSite=Lax; đăng xuất kết thúc phiên và về trang chủ; chỉ ghi nhớ email; gửi yêu cầu và dùng liên kết reset ở profile dev; đăng nhập bằng mật khẩu mới; bố cục 320px cuộn được và không tràn ngang; thông báo khi lỗi kết nối.

Luồng chức năng được kiểm tra thêm với WebGL bị tắt để xác nhận form vẫn sử dụng được trên thiết bị không hỗ trợ. Lần kiểm tra hình ảnh dùng WebGL thực qua bộ dựng phần mềm: desktop 1440×1000, điện thoại 390×844. Đã xác nhận cùng một canvas tồn tại khi chuyển Đăng nhập → Đăng ký, tổng cộng một canvas; không có exception JavaScript. Ảnh đính kèm trong thư mục này.

Các kiểm thử backend kiểm tra thêm token reset hết hạn/dùng lại, vô hiệu hóa phiên cũ sau reset, từ chối CSRF thiếu, email trùng không phân biệt hoa thường, không trả password hash và không báo gửi email thành công khi chưa cấu hình dịch vụ.

Chưa thử gửi email SMTP bên ngoài vì chưa có cấu hình tài khoản gửi. Chưa đo FPS trên thiết bị của người dùng; tốc độ 3D phụ thuộc GPU và trình duyệt. Vite còn cảnh báo chunk Three.js lớn hơn 500 kB; cảnh 3D đã được tách tải riêng khỏi form.

#### Bản trang chủ cuộn khám phá

- Frontend production build thành công sau cập nhật.
- 14 kiểm tra trang chủ/Three.js đã qua; chi tiết ở `home-results.json`.
- Chạy lại 13 kiểm tra luồng tài khoản: tất cả qua; chi tiết ở `flow-results.json`. Backend không thay đổi trong bản trang chủ này.
- Kiểm tra điền form từ thẻ điểm đến/chuyến bay/hạng ghế; lọc điểm đến và vé mẫu; tìm kiếm đúng đường bay và trạng thái trống; gợi ý mẫu, lỗi đầu vào và giới hạn khi yêu cầu chưa hỗ trợ; mở FAQ.
- Các chiều rộng 320, 390, 768 px không tràn ngang. Kiểm tra chức năng với reduced motion và không có WebGL.
- Resize WebGL thực từ 963×670 lên 1908×947: CSS canvas và buffer đều đạt 1908×947 tại DPR 1. Chế độ Sunny/Storm hiển thị toàn viewport.
- Cuộn xuống rồi trở lại, chuyển Home → Login → Home vẫn giữ đúng một canvas. Không có exception JavaScript ngoài dự kiến.
- `home-webgl.png`, `home-storm.png`, `home-scroll.png`: WebGL thực dựng qua SwiftShader. `home-desktop.png`, `home-mobile.png`: toàn trang ở chế độ dự phòng không có WebGL, sau khi thử các tương tác; dùng để kiểm tra bố cục nội dung.
- Chưa đo hiệu năng trên GPU hoặc điện thoại thực. Trợ lý và chuyến bay là dữ liệu mẫu được ghi rõ trên giao diện; chưa có API AI, vé, thanh toán.

#### Bản thời tiết theo vị trí

- Bốn kiểm thử Node: ánh xạ WMO (mưa nhẹ khác dông, tuyết, sương), múi giờ qua nửa đêm, kết hợp lượng mây với mô tả mưa, từ chối dữ liệu thiếu/sai/quá cũ/tương lai.
- 13 kiểm tra Chromium với tọa độ/API giả lập có kiểm soát: vị trí Hà Nội, đồng hồ và tự làm mới, preview rồi trở lại Auto, dông, ban đêm, lỗi mạng và trạng thái cũ, thành phố/múi giờ, di chuyển và lỗi tra tên, responsive, quyền bị từ chối và ghi nhớ thành phố. Chi tiết ở `weather-results.json`.
- Gọi HTTPS tới API Open-Meteo thật cho tọa độ Hà Nội thành công; phản hồi được parser của ứng dụng xử lý thành công. Chi tiết ở `weather-live-api-results.json`. Truy cập API ngoài từ Chromium trong môi trường kiểm tra chưa xác minh được; phần kiểm tra trình duyệt dùng phản hồi giả lập. Chưa thử quyền GPS trên thiết bị người dùng hay tra tên BigDataCloud trực tiếp bằng vị trí thiết bị thật.
- Ảnh `weather-rain-webgl.png`, `weather-night-webgl.png`, `weather-mobile-webgl.png` dùng điều kiện thời tiết giả lập và renderer Three.js thật qua SwiftShader; không phải ảnh xác nhận thời tiết hiện tại.
- `weather-mobile.png` là ảnh kiểm tra bố cục toàn trang khi không có WebGL. Bảng thời tiết không đè lên form tại 320, 390 và 768 px.
- Đã giữ các kết quả kiểm tra luồng tài khoản từ bản trước; backend và mã xác thực không thay đổi trong bản thời tiết.

- Bản cuối production build thành công, 4 kiểm thử thời tiết qua. Renderer vẫn duy nhất sau khi thay đổi thời tiết và resize 390×844; không có exception JavaScript. Ánh sáng khuếch tán cho cảnh mây/mưa giữ thân máy bay rõ thay vì phản xạ tối từ cubemap khí quyển.

#### Bản AEROVA Holidays

- Frontend production build thành công. Cảnh báo chunk Three.js trên 500 kB vẫn còn; scene đã được tải riêng.
- 5 kiểm thử tính giá qua: giảm một lần mỗi gói, nâng hạng theo phòng × đêm, đưa đón theo xe, phụ thu cuối tuần theo khách, thay đổi nơi đi và chặn cấu hình/ngày sai. Chạy `node --test tests/holidays.test.mjs`.
- 15 kiểm tra Chromium qua, không có exception JavaScript: bộ lọc/sắp xếp, tìm kiếm và trạng thái trống, chuyển chi tiết giữ cấu hình, tính tổng, giới hạn sức chứa, gallery, dialog và tải kế hoạch, khôi phục lựa chọn từ URL, FAQ, route không tồn tại và liên kết từ trang chủ. Chi tiết trong `holidays-results.json`.
- Danh sách và chi tiết không tràn ngang ở 320, 390, 768 px. Ảnh desktop 1440×1000 và mobile 390×844 chụp toàn trang sau khi bố cục ổn định; thanh giá cố định xuất hiện tại vị trí viewport đầu trong ảnh toàn trang. Kiểm tra chức năng/bố cục dùng reduced motion và tắt WebGL.
- Kiểm tra WebGL thực qua SwiftShader xác nhận Home → Holidays → Home giữ cùng một canvas, không phát lệnh vẽ GPU khi Holidays mở, vẽ tiếp khi về Home và không có exception JavaScript. Chi tiết trong `holidays-scene-results.json`. Chưa đo FPS trên thiết bị thực.
- Toàn bộ giá, mức giảm, vé và nơi lưu trú là dữ liệu minh họa. Không có kiểm tra tồn kho, đặt vé/phòng hay thanh toán thật. Tệp kế hoạch ghi rõ chưa đặt và chưa thanh toán.
- Backend và luồng xác thực không thay đổi trong bản Holidays; kết quả kiểm tra backend/tài khoản phía trên thuộc các bản trước.

##### Sửa gói ZIP thiếu dữ liệu Holidays

Bản ZIP trước loại nhầm mọi thư mục tên `data`, khiến `frontend/src/data/holidays.js` không được đóng gói dù build từ thư mục làm việc thành công. Đã thêm script `scripts/package_project.py`: chỉ loại `backend/data`, giữ dữ liệu nguồn frontend và kiểm tra toàn bộ file trong `frontend/src` có trong ZIP. Đã giải nén bản sửa sang thư mục riêng, dùng lại dependencies đã cài và chạy production build cùng 5 kiểm thử Holidays từ mã nguồn vừa giải nén: tất cả thành công. Không thay đổi nghiệp vụ hoặc backend.


#### Bản ADMIN / USER — 20/09/2026

- 10 kiểm thử tích hợp backend qua: 5 `AuthFlowTest` và 5 `RoleFlowTest`, không lỗi/skip. Bộ RoleFlowTest kiểm tra các nhóm luồng phân quyền, seed idempotent, đăng ký không tự nâng quyền, CSRF, khóa/mở và thay đổi role làm phiên cũ hết hiệu lực, tự bảo vệ admin, tạo/sửa/ẩn combo, kiểm tra phiên bản tránh ghi đè, quyền sở hữu kế hoạch, tính giá ở backend, hồ sơ và đổi mật khẩu. Chi tiết số lượng ở `roles-backend-results.json`.
- 9 kiểm thử Node qua (5 giá Holidays, 4 thời tiết). Mã tính giá frontend giữ nguyên.
- 17 kiểm tra Chromium với backend demo thật (DB H2 in-memory riêng), không mock API tài khoản/combo: admin login, route guard, bộ lọc người dùng, tự bảo vệ admin, hồ sơ lưu bền qua refresh, USER bị chặn ở UI/API, kế hoạch cá nhân, sửa giá đồng bộ với public và tổng lưu ở backend, ẩn combo giữ snapshot, tạo combo mới, khóa/mở tài khoản, đổi mật khẩu, bỏ lưu và trạng thái trống. Chi tiết `roles-ui-results.json`.
- Kiểm tra responsive Admin/User không tràn ngang ở 320, 390, 768 px. Bảng người dùng và menu mobile cuộn ngang bên trong khi cần. Ảnh desktop 1440×1000, mobile 390×844 chụp toàn trang; số liệu/giá trong một số ảnh phản ánh các thao tác thử vừa thực hiện, không phải fixture ban đầu.
- Trình duyệt dùng reduced motion và tắt WebGL để kiểm tra chức năng. Bản này không đo FPS/GPU thật. Giữ cơ chế một scene của bản trước; trang Admin/User tạm dừng vẽ bằng scene mode Holidays.
- Backend kiểm tra và đóng gói bằng Java 17 (`-Djava.version=17`); cấu hình bàn giao vẫn JDK 21. Chưa kiểm tra lại riêng trên JDK 21 hoặc Windows; xem hướng dẫn chạy demo trên Windows trong SETUP.
- Giá, combo và kế hoạch vẫn minh họa. Chưa có giữ vé/phòng, thanh toán, đơn đặt hoặc doanh thu. Chế độ demo tách DB khỏi dữ liệu người dùng thông thường.
- Bản bàn giao đã được giải nén sang thư mục kiểm tra riêng: frontend production build và backend package đều thành công từ mã nguồn trong ZIP (dùng dependencies đã cài/cache; backend bỏ qua chạy lại tests ở bước đóng gói). Vite cảnh báo chunk chính khoảng 501 kB và Three.js khoảng 647 kB; chưa tối ưu thêm các chunk trong bản này.
- Script đóng gói kiểm tra toàn bộ `frontend/src` và `backend/src` có trong ZIP, bao gồm `frontend/src/data/holidays.js`, schema và seed JSON. Chỉ loại DB chạy thực ở `backend/data`, node_modules, target và dist.

---

<a id="source-database-validation-md"></a>

## database/VALIDATION.md

### Kết quả kiểm tra bản PostgreSQL Docker

Ngày xác minh: 23/09/2026 theo giờ Việt Nam.

#### Đã thực thi

- Docker Compose 2.40.3: `config --quiet` thành công; xác nhận 5 service postgres/db-seed/backend/frontend/adminer, đường dẫn mount/build hợp lệ.
- Build backend thành công; build frontend production bằng `npm ci` + `npm run build` thành công.
- Backend: 49/49 test đạt trên H2; frontend: 16/16 test đạt.
- SQL PostgreSQL: thực thi schema, static SQL và views trên database trống bằng PostgreSQL engine của PGlite.
- Chạy Java Spring Boot seed qua PostgreSQL JDBC 42.7.7; seed hai lần, số hàng từng bảng hoàn toàn giữ nguyên.
- Chạy `database/verify.sql` sau seed và sau thao tác đặt vé/hoàn tiền: đạt.
- Khởi động backend lại với profile docker, dùng đúng khóa đã tạo; đăng nhập admin/user/driver thành công, giải mã được hồ sơ tài xế.
- HTTP/API: lấy 30 combo công khai, dashboard tài xế theo tháng, analytics admin, đọc vé khứ hồi seed, cập nhật kế hoạch không tạo thêm bản trùng, đọc 120 ghế, giữ ghế, lặp request không thêm đơn, thanh toán demo, hoàn tiền và nhả ghế, danh sách điều hành chuyến bay.
- Thời gian trả API parse được bằng ISO 8601 có offset; số tiền đối chiếu được với dữ liệu thanh toán.

| Nhóm backend | Tests | Failures | Errors |
|---|---:|---:|---:|
| AuthFlowTest | 5 | 0 | 0 |
| BookingV2FlowTest | 8 | 0 | 0 |
| CommerceFlowTest | 8 | 0 | 0 |
| FlightOpsFlowTest | 11 | 0 | 0 |
| RoleFlowTest | 8 | 0 | 0 |
| TransferFlowTest | 9 | 0 | 0 |

#### Phạm vi môi trường kiểm thử

Môi trường thực thi không có Docker Engine nên **chưa build/chạy các container và chưa chạy PostgreSQL 16 native end-to-end**. Kiểm tra SQL/API dùng **PostgreSQL 18.3 (PGlite 0.5.8, WebAssembly)** qua giao thức PostgreSQL. Test này kiểm chứng câu lệnh, dữ liệu và driver; không thay thế kiểm thử image, Docker volumes/network, hoặc khóa đa kết nối của PostgreSQL 16 thực tế. Bộ H2 có kiểm thử tranh chấp ghế/nhận chuyến nhưng không đại diện cho kiểm thử cạnh tranh trên PostgreSQL 16.

Runtime kiểm tra có Java 17 nên Maven dùng `-Djava.version=17` trong lần chạy kiểm tra. `pom.xml` và Dockerfile bàn giao vẫn dùng **Java 21** theo dự án. Docker image và toàn bộ stack cần chạy lại bằng lệnh trong DOCKER-SETUP.md trên máy có Docker Desktop. Không có thao tác cài DB hoặc chạy Docker trên máy người dùng từ phiên này.

Frontend build còn cảnh báo chunk Three.js/giao diện lớn hơn 500 kB có sẵn; build vẫn thành công.

#### Đối chiếu database mới

Xem `seed-counts.json` để có số hàng của toàn bộ 24 bảng ngay sau seed (trước các thao tác kiểm thử làm phát sinh thêm đơn/hoàn tiền). Có 496 thông báo và 138 bản ghi nhật ký tài xế trong lần kiểm tra này. Các số liệu phụ thuộc bộ seed hiện tại; người dùng thao tác tiếp thì số bản ghi sẽ tăng.

Các tài liệu/ảnh test cũ trong docs/ là lịch sử của dự án, không được dùng để khẳng định PostgreSQL Docker đã chạy ở lần này.
