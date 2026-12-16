# Giao diện, chuyển động và nguồn ảnh

[Danh mục tài liệu](README.md) · [Trang dự án](../README.md)

Các hướng dẫn được gom theo chủ đề. Những phần mô tả bản cập nhật hoặc kết quả kiểm tra trong từng chương là ghi nhận lịch sử; cấu hình đang chạy cần đối chiếu với mã nguồn và môi trường của bạn.

## Nội dung

- [docs/FLIGHT-EXPERIENCE.md](#source-docs-flight-experience-md)
- [docs/CINEMATIC.md](#source-docs-cinematic-md)
- [docs/HOLIDAYS-TRANSFER-MOTION.md](#source-docs-holidays-transfer-motion-md)
- [docs/JOURNEY-STUDIO.md](#source-docs-journey-studio-md)
- [docs/HOLIDAYS-PHOTOS.md](#source-docs-holidays-photos-md)
- [docs/VIETNAMESE-UI.md](#source-docs-vietnamese-ui-md)


---

<a id="source-docs-flight-experience-md"></a>

## docs/FLIGHT-EXPERIENCE.md

### AEROVA — Giao diện đặt vé mới

Trang `/flights` dùng bố cục riêng theo phong cách Holidays: thanh điều hướng AEROVA, ảnh điểm đến lớn, tông xanh navy / trắng / kem và nội dung đặt vé ở ngay bên dưới. Người dùng vẫn đăng nhập để đặt vé như trước.

#### Thay đổi

- Ảnh đầu trang đổi theo điểm đến, chuyển ảnh nhẹ nhàng. Ảnh và minh họa nằm sẵn trong `frontend/public/holidays`, không phụ thuộc dịch vụ ảnh bên ngoài.
- Bốn màn chọn chuyến → hành khách → chọn ghế → xác nhận chuyển bằng Framer Motion; chuyển bước cuộn về đầu phần nghiệp vụ và đặt focus vào tiêu đề. Chỉ được quay về bước đã hoàn thành.
- Thẻ chuyến bay hiển thị giờ đi/đến, thời gian bay, sân bay, giá phổ thông và trạng thái. Chuyến không thể đặt bị vô hiệu hóa. Kết quả trống có hướng dẫn đổi ngày/tuyến.
- Tóm tắt hành trình cập nhật theo chuyến, hạng vé, số khách và ghế đã chọn; trên desktop nằm ở cột bên phải.
- Gợi ý Đà Nẵng / Phú Quốc / Đà Lạt có ảnh, bấm để đổi điểm đến trong bộ tìm kiếm hiện tại. Chọn điểm đi trùng điểm đến sẽ hoán đổi tuyến; ngày về được điều chỉnh nếu sớm hơn ngày đi.
- Bố cục thích ứng điện thoại và tablet; tắt chuyển động trang trí khi hệ điều hành bật giảm chuyển động.

#### Nghiệp vụ

API và backend không đổi. Giá, chuyến và ghế lấy từ backend hiện có. Đổi chuyến hoặc hạng vé sẽ bỏ lựa chọn ghế tương ứng. Xác nhận vẫn gọi `POST /api/v2/bookings`, giữ chỗ 15 phút và chuyển đến `/my-trips/:id` để thanh toán. Vé chỉ được phát hành sau khi thanh toán thành công; mã vé, QR và lịch sử vẫn nằm trong trang chi tiết vé hiện có.

Các bước nằm trong một phiên `/flights`; quay lại bằng thanh tiến trình hoặc nút trong trang sẽ giữ thông tin đã nhập. Tải lại trang trước khi xác nhận sẽ bắt đầu một lượt đặt mới. Dữ liệu hành khách chưa gửi không được ghi vào URL hoặc localStorage.

#### Chạy bản cập nhật với dữ liệu hiện có

Giải nén mã nguồn vào dự án đang dùng; giữ `.env`, tên Compose project, `postgres_data` và `backend_data` hiện có.

Kiểm tra `.env`:

```dotenv
POSTGRES_DB=aerova
POSTGRES_USER=aerova
POSTGRES_PASSWORD=aerova123
POSTGRES_PORT=5433
BACKEND_PORT=8080
FRONTEND_PORT=5173
ADMINER_PORT=8081
```

Nếu DB đang dùng mật khẩu riêng, giữ mật khẩu đó. Timezone của PostgreSQL và backend là `Asia/Ho_Chi_Minh`; backend kết nối DB nội bộ qua `postgres:5432`.

```powershell
docker compose up -d --build --pull always
```

Mở `http://localhost:5173/flights`. Không cần xóa hoặc tạo lại database cho thay đổi giao diện này.

#### Tự kiểm tra

Đăng nhập `user@aerova.demo` / `UserDemo123!`:

1. Chọn Hà Nội → Đà Nẵng, chọn một chuyến đang mở bán. Có thể đổi ngày nếu dữ liệu mẫu cũ không còn chuyến tương lai.
2. Thử khứ hồi, chọn cả chiều đi và chiều về; kiểm tra không thể tiếp tục khi còn thiếu chuyến.
3. Nhập hai hành khách bằng thông tin demo; tiếp tục chọn ghế.
4. Đổi hạng vé, chọn hai ghế cho mỗi chiều. Quay lại đổi hạng và kiểm tra ghế đã chọn được xóa, tổng giá được cập nhật.
5. Xác nhận giữ chỗ; thử kịch bản thanh toán thất bại rồi thanh toán thành công. Hai khách × hai chiều phải có bốn mã vé điện tử.
6. Quay lại `/flights`, bấm thẻ Phú Quốc để đổi tuyến; chọn ngày không có chuyến để xem trạng thái trống. Thử liên kết Holidays và menu tài khoản.

Tệp giao diện chính: `frontend/src/components/FlightExperience.jsx`, `frontend/src/flight-experience.css`, `frontend/src/pages/BookingV2.jsx`.

#### Kết quả kiểm tra bản cập nhật

- `npm run build`: thành công.
- Chromium ở 320, 390, 768 và 1440 px: không tràn ngang; ảnh hiển thị đúng.
- Luồng thực với Spring Boot demo + H2 tạm: khứ hồi hai khách, thay hạng vé, bỏ ghế cũ, giữ chỗ, thử thanh toán thất bại rồi thành công, phát hành bốn mã vé `AVT-…`. Tổng giá ở màn xác nhận và tóm tắt khớp nhau.
- Kiểm tra trạng thái chưa chọn chuyến / không có lịch, thẻ điểm đến, giảm chuyển động và chuyển sang Holidays: đạt. Không có lỗi JavaScript chưa xử lý trong lượt kiểm tra.
- Không chạy Docker/PostgreSQL thực tế trong môi trường kiểm tra này. Backend và schema không thay đổi trong bản cập nhật giao diện.

Ảnh: Desktop (`flight-experience-desktop.png`, ảnh không có trong repository), Điện thoại (`flight-experience-390.png`, ảnh không có trong repository), Chọn ghế (`flight-seats-desktop.png`, ảnh không có trong repository).

---

<a id="source-docs-cinematic-md"></a>

## docs/CINEMATIC.md

### AEROVA Cinematic — chuyển động cho các trang nghiệp vụ

#### Những trải nghiệm mới

- **Đặt vé:** địa cầu Three.js với tọa độ sân bay và đường cung theo tuyến đang chọn; máy bay chạy trên cung. Địa cầu xoay sang tuyến mới, hành trình tóm tắt và tổng tiền theo lựa chọn hiện tại. Máy bay nhỏ di chuyển giữa các bước đặt vé.
- **Chọn ghế:** sơ đồ mở như khoang máy bay, có cửa kính buồng lái, hàng ghế xuất hiện lần lượt và ghế được chọn có phản hồi. Không thay đổi quy tắc giữ ghế của backend.
- **Holidays:** ánh sáng và mây trôi chậm trên ảnh, ảnh thẻ có chiều sâu khi rê chuột. Bấm ảnh hoặc tên combo để ảnh mở rộng thành cảnh điểm đến rồi chuyển đúng trang chi tiết. Gallery và lịch trình có hiệu ứng riêng.
- **Vé và combo đã thanh toán:** mở phong bì, hiện boarding pass và dấu xác nhận. Mã vé lấy từ dữ liệu server. Hiệu ứng diễn ra một lần mỗi đơn trong phiên trình duyệt; đơn chờ thanh toán, đã hủy hoặc hoàn tiền không có dấu xác nhận.
- **Chuyến đi của tôi:** bảng khởi hành kiểu split-flap của chuyến gần nhất đã thanh toán, ghi đúng mã chuyến và điểm đi → điểm đến.
- **Xe đưa đón:** xe trên thanh tiến trình chuyển qua các mốc theo trạng thái đơn từ API. Đây là tiến trình công việc, không phải định vị GPS.
- **Admin:** địa cầu hiển thị tối đa 5 tuyến phổ biến có tọa độ được hỗ trợ. Bấm tuyến để tập trung địa cầu và xem thống kê tuyến đó. KPI nội suy đến giá trị API; đường biểu đồ và thanh thống kê có chuyển động. Tooltip và bàn phím vẫn hoạt động.
- **Các trang tài khoản:** ánh sáng ở banner, chuyển trang, phản hồi focus, thẻ và khung trợ lý xuất hiện mượt; các ô nhập giữ vị trí ổn định.

Giao diện trang chủ giữ nguyên so với bản Journey Studio trước đó. Địa cầu là minh họa cách điệu, không biểu diễn vị trí chuyến bay thực tế. Các mã HAN, SGN, DAD, PQC, DLI được hỗ trợ; tuyến ngoài danh sách này vẫn có thống kê bình thường nhưng không vẽ cung trên địa cầu.

#### Cài bản cập nhật

1. Giải nén **aerova-cinematic-patch.zip**.
2. Chép thư mục `frontend` vào project `airline-project` đang dùng, chọn ghi đè các file trùng tên. Patch gồm các thành phần giao diện Journey Studio và Cinematic cần thiết; không chứa backend, `.env` hoặc database.
3. Chạy tại thư mục có `docker-compose.yml`:

   ```bash
   docker compose up -d --build --pull always
   ```

4. Mở `http://localhost:5173`, dùng Ctrl+F5 nếu CSS cũ còn được lưu trong trình duyệt.

Không cần migration hoặc seed database cho cập nhật giao diện này. Dùng lại `.env` hiện có, giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081 và múi giờ Asia/Ho_Chi_Minh. Không xóa volume để cập nhật giao diện.

**aerova-cinematic.zip** là bản source đầy đủ, có thư mục gốc `airline-project`. Bản này giữ backend của bản đã sửa lỗi VoucherService và bổ sung frontend mới. ZIP chỉ có `.env.example`; dùng lại `.env` riêng của bạn. Node modules, bản build và API key cá nhân không được đóng gói.

#### Điều khiển chuyển động và hiệu năng

- Nút **Hiệu ứng** ở thanh trên các trang nghiệp vụ dừng/bật chuyển động; lựa chọn được lưu trong trình duyệt.
- Khi hệ điều hành bật giảm chuyển động, ứng dụng hiển thị cảnh tĩnh và vô hiệu hóa nút bật hiệu ứng.
- Địa cầu tải qua dynamic import, dừng render khi ra khỏi khung nhìn hoặc tab bị ẩn, giới hạn mật độ điểm ảnh và giải phóng tài nguyên WebGL khi rời trang.
- Nếu WebGL không khả dụng hoặc mất context, dùng hình địa cầu SVG dự phòng.
- Hover theo con trỏ chỉ dùng trên thiết bị có chuột. Khi in vé, bỏ phần trang trí và cố định nội dung vé.

#### Phân chia trách nhiệm trong source

| File/thư mục | Trách nhiệm |
| --- | --- |
| `shared/context/CinematicContext.jsx` | Tùy chọn chuyển động và chuyển cảnh ảnh combo |
| `shared/components/cinema/RouteGlobe.jsx` | Scene, tọa độ, đường cung, render và cleanup Three.js |
| `shared/components/cinema/RouteRibbon.jsx` | Điểm đi/đến lấy từ dữ liệu được truyền vào |
| `shared/components/cinema/AnimatedNumber.jsx` | Nội suy số hiển thị đến số liệu API, hỗ trợ screen reader |
| `shared/components/cinema/BoardingReveal.jsx` | Hiệu ứng mở vé khi có trạng thái xác nhận |
| `shared/components/cinema/TransferProgress.jsx` | Ánh xạ trạng thái đơn xe sang tiến trình hiển thị |
| `shared/hooks/useCinematicDepth.js` | Độ sâu ảnh theo vị trí con trỏ, không di chuyển khung nhập |
| `shared/styles/cinematic.css` | Keyframes, responsive, chế độ tĩnh và in vé |
| `user/components/account/DepartureBoard.jsx` | Bảng ký tự lật của hành trình cá nhân |
| `FlightExperience.jsx`, `FlightBookingPage.jsx` | Tích hợp globe, tiến trình bước, tóm tắt và khoang ghế |
| `HolidaysPage.jsx`, `HolidayOrders.jsx`, `BookingDetail.jsx` | Tích hợp chuyển ảnh, gallery, itinerary và boarding pass |
| `AnalyticsDashboard.jsx` | Globe tuyến phổ biến, KPI và biểu đồ dựa trên API |

Các khối mới có comment trực tiếp trong source. Không đổi endpoint hoặc hợp đồng dữ liệu backend cho hiệu ứng.

#### Kiểm chứng

Chi tiết lượt kiểm tra cuối nằm trong `cinematic-ui-results.json`. Kiểm tra trình duyệt sử dụng phản hồi API mẫu để xác minh giao diện và chuyển trạng thái; không kết nối database Docker của người dùng hoặc thực hiện giao dịch thật.

Bản build vẫn có cảnh báo kích thước chunk của Vite ở Three.js và ứng dụng chính. Globe được tách tải riêng; cảnh báo không ngăn build.

---

<a id="source-docs-holidays-transfer-motion-md"></a>

## docs/HOLIDAYS-TRANSFER-MOTION.md

### Holidays & Airport Companion

Bản cập nhật giao diện cho Holidays, combo của tôi và đặt xe sân bay. Thiết kế trang chủ, Flight, backend và dữ liệu hiện có được giữ lại.

#### Giao diện mới

- Holidays có nền phong cảnh, postcard nhiều lớp, băng dán, tem đúng mã sân bay và ảnh mở rộng khi chuyển vào chi tiết.
- Bộ lọc phong cách có sticker SVG tự vẽ: vali, đảo, núi, máy ảnh và người đồng hành. Thẻ combo có ảnh, tem địa danh, tuyến khởi hành → điểm đến, đánh giá và giá theo cấu hình đang chọn.
- Chi tiết có nhật ký từng ngày: ảnh gợi mở điểm đến, ngày thực tế theo ngày khởi hành và nội dung lịch trình. Ảnh không đại diện cho khách sạn/phòng đã phát hành.
- Khung cấu hình combo giữ vị trí khi cuộn trên desktop, có nền sáng, viền rõ, tổng tiền và nút đặt/thanh toán demo hiện có. Combo đã đặt dùng thẻ postcard có sticker.
- Đặt xe có banner xe/vali, bốn bước, đồng hồ minh họa, lựa chọn xe bằng thẻ có hình và thẻ hành trình cập nhật theo dữ liệu nhập.

#### Chuyển động

Sticker nổi và nghiêng nhẹ; quai vali đung đưa; sóng, cây dừa, mây và bánh xe chuyển động; máy ảnh có ánh sáng dịu; nhân vật vẫy tay. Postcard trôi, lớp giấy nghiêng, thẻ nâng khi hover; ảnh zoom, lịch trình xuất hiện khi cuộn; chuyển bước, vẽ đường minh họa, đổi xe và cập nhật tổng tiền có chuyển động.

Nút **Hiệu ứng** hiện có cho phép dừng/bật. Sticker dừng khi ngoài khung nhìn hoặc tab bị ẩn; chế độ giảm chuyển động của hệ điều hành dùng cảnh tĩnh. Chuyển động không di chuyển các ô đang nhập. Phần trang trí được bỏ khi in.

#### Luồng đặt xe

1. **Điểm đón:** chọn vé đã thanh toán, chiều đưa đón, tuyến thuộc sân bay tương ứng và địa chỉ chi tiết.
2. **Ngày & giờ:** xem giờ đón backend tính từ lịch bay; nhập hành lý và ghế trẻ em. Không nhập thời gian tùy ý để tránh lệch vé liên kết.
3. **Chọn xe:** backend lọc xe đủ khách/hành lý, đề xuất xe phù hợp và báo giá theo tuyến/km. Chọn xe khác sẽ tải lại báo giá.
4. **Xác nhận:** kiểm tra người liên hệ, điện thoại, ghi chú, giờ đón và giá; gửi yêu cầu tìm tài xế. Thông tin tài xế chỉ xuất hiện khi API trả về người nhận thực tế, giữ CCCD che một phần.

Preview được chờ 250 ms và đối chiếu toàn bộ dữ liệu nhập. Phản hồi cũ không mở nút xác nhận cho dữ liệu mới. Giá, loại xe, flightId, flightVersion và rateVersion trong yêu cầu lấy từ preview hiện tại. Khi API từ chối vì giá/lịch thay đổi, tải lại vé và bảng giá rồi xác nhận lại. Sửa đơn dùng version hiện tại; chỉ sửa đơn WAITING_DRIVER. Đơn cũ chưa liên kết vé vẫn dùng trình sửa cũ.

Hình đường trong thẻ tóm tắt là minh họa khu vực. Không biểu diễn định vị GPS hay thông báo tài xế nhận giả. Thanh toán xe vẫn theo nghiệp vụ sau khi hoàn thành chuyến hiện có.

#### Cài đặt

**Bản nhẹ:** giải nén `aerova-holidays-transfer-patch.zip`, chép thư mục `frontend` vào project đang dùng và ghi đè file trùng tên. Patch gồm các thay đổi Journey Studio, Cinematic và Holidays/Transfer kể từ bản monthly-top-vouchers-fixed. Có thể dùng nếu đã cài các bản giao diện trước.

**Bản đầy đủ:** `aerova-holidays-transfer.zip` có thư mục gốc `airline-project`. Dùng lại `.env` của bạn; ZIP chỉ có `.env.example`.

Chạy ở thư mục có `docker-compose.yml`:

```bash
docker compose up -d --build --pull always
```

Sau đó mở `http://localhost:5173/holidays` hoặc `http://localhost:5173/transfers/new` và Ctrl+F5. Đặt xe cần tài khoản có vé đã thanh toán.

Giữ PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081, timezone Asia/Ho_Chi_Minh. Không cần migration/seed cho cập nhật này; không xóa volume. Patch không có backend, database hay API key cá nhân.

#### Trách nhiệm trong source

| File | Mục đích |
| --- | --- |
| `shared/components/illustrations/TravelSticker.jsx` | SVG theo loại sticker, xe theo loại xe; pause khi ngoài màn hình/tab ẩn |
| `user/components/transfers/TransferVisuals.jsx` | Banner, tuyến minh họa, tóm tắt vé/báo giá và kết quả gửi yêu cầu |
| `user/pages/transfers/FlightTransferBooking.jsx` | Bốn bước, validation, preview, đối chiếu dữ liệu và POST/PUT hiện có |
| `user/pages/holidays/HolidaysPage.jsx` | Postcard, bộ lọc, tem, nhật ký và cấu hình combo |
| `shared/features/holidays/HolidayOrders.jsx` | Thẻ combo đã đặt có ảnh/sticker, giữ chi tiết và thanh toán |
| `user/pages/transfers/TransferPage.jsx` | Sticker xe trên đơn và sticker tài xế khi đã có người nhận |
| `shared/layouts/PortalLayout.jsx` | Cho phép trang đặt xe truyền banner riêng |
| `shared/styles/travel-studio.css` | Keyframes, nền giấy, tương phản ô nhập, responsive và cảnh tĩnh |

Các khối mới có comment trực tiếp trong source.

#### Kiểm tra

Build Vite và 18 bài kiểm tra nghiệp vụ frontend đã qua. `travel-motion-ui-results.json` ghi các kiểm tra trình duyệt desktop, 390px, 320px; tìm kiếm/lọc combo, gallery/nhật ký, bốn bước đặt xe, tương thích hành lý, báo giá mới, xung đột giá, sửa đơn và chế độ giảm chuyển động.

Kiểm tra trình duyệt dùng phản hồi API mẫu. Không kết nối database Docker của người dùng, không thu tiền hoặc chạy lại seed. Build còn cảnh báo kích thước chunk Three.js/app của Vite; không có lỗi build.

---

<a id="source-docs-journey-studio-md"></a>

## docs/JOURNEY-STUDIO.md

### AEROVA Journey Studio — cập nhật giao diện

#### Những phần đã hoàn thiện

- Giao diện chung xanh đêm, xanh biển và điểm nhấn cam hoàng hôn; ảnh điểm đến ở đầu không gian khách hàng và admin.
- Menu chia nhóm theo nghiệp vụ. Trên điện thoại dùng ngăn kéo có nền mờ, giữ focus bàn phím, đóng bằng Escape và tự đóng khi chuyển sang desktop.
- Ô nhập có nền trắng, viền tương phản, bóng nhẹ và vòng focus xanh. Nhóm thông tin đặt vé có nền riêng để dễ nhận biết.
- Thẻ nâng khi hover, ảnh phóng nhẹ, nút có phản hồi; hiệu ứng xuất hiện khi cuộn và chuyển trang/chuyển bước bằng Framer Motion.
- Chuyến đi của tôi có thẻ hành trình gần nhất từ vé hoặc combo đã thanh toán, đếm ngày theo múi giờ Việt Nam, mở đúng vé/combo và có lối đặt xe sân bay.
- Admin có thẻ KPI, bộ lọc ngày rõ hơn, bảng dễ đọc và huy hiệu top khách hàng.
- Holidays đồng bộ thẻ ảnh, form tìm kiếm và nút đặt. Đăng nhập có khung nhập sáng hơn.
- Trang chủ có ba lối vào đặt vé, combo và xe sân bay; FAQ cập nhật theo nghiệp vụ đang có.
- Tôn trọng cài đặt giảm chuyển động của hệ điều hành. Hiệu ứng hover dùng cho thiết bị có con trỏ.

#### Áp dụng bản patch vào project đang sử dụng

1. Giải nén `aerova-journey-studio-patch.zip`.
2. Chép thư mục `frontend` trong ZIP vào thư mục gốc `airline-project` của bạn, chọn ghi đè các file trùng tên. Chép thêm `docs` nếu muốn lưu tài liệu này.
3. Chạy tại thư mục có `docker-compose.yml`:

   ```bash
   docker compose up -d --build --pull always
   ```

4. Mở `http://localhost:5173`; dùng Ctrl+F5 nếu trình duyệt vẫn giữ CSS cũ.

Patch chỉ cập nhật source frontend và tài liệu. Cấu hình, API key và dữ liệu PostgreSQL của bản đang chạy được giữ nguyên. Không cần migration hoặc seed lại database cho thay đổi giao diện này.

Cấu hình Docker hiện dùng: PostgreSQL host 5433, backend 8080, frontend 5173, Adminer 8081; múi giờ Asia/Ho_Chi_Minh. Không chạy `docker compose down -v` để cập nhật giao diện.

#### Nếu dùng bản source đầy đủ

`aerova-journey-studio.zip` có thư mục gốc `airline-project`. Bản này lấy bản source đã sửa lỗi biên dịch VoucherService làm nền và bổ sung giao diện mới. Dùng lại `.env` của bản đang chạy. ZIP chỉ có `.env.example`, không chứa API key cá nhân.

#### Cấu trúc phần giao diện mới

| File | Vai trò |
| --- | --- |
| `frontend/src/shared/styles/journey-studio.css` | Màu sắc, layout, khung nhập, thẻ, responsive, transform và giảm chuyển động |
| `frontend/src/shared/hooks/useJourneyMotion.js` | Quan sát thẻ khi cuộn; hiện lần lượt và dọn observer khi đổi trang |
| `frontend/src/shared/layouts/PortalLayout.jsx` | Menu theo nhóm, banner ảnh và điều hướng mobile |
| `frontend/src/shared/components/Icon.jsx` | Bộ biểu tượng dùng chung |
| `frontend/src/app/App.jsx` | Chuyển trang và kích hoạt hiệu ứng thẻ |
| `frontend/src/main.jsx` | Nạp stylesheet mới sau stylesheet nền |
| `frontend/src/user/components/flights/FlightExperience.jsx` | Hero điểm đến, dải hành trình và chuyển bước đặt vé |
| `frontend/src/user/components/account/UpcomingJourney.jsx` | Hành trình sắp khởi hành từ dữ liệu thực của tài khoản |
| `frontend/src/user/pages/account/TravelHub.jsx` | Tích hợp thẻ hành trình sắp tới |
| `frontend/src/user/pages/home/HomePage.jsx` | Lối vào dịch vụ và FAQ |
| `frontend/src/admin/features/analytics/AnalyticsDashboard.jsx` | Huy hiệu thứ hạng khách hàng |

#### Kiểm tra đã thực hiện

- `npm run build`: thành công.
- `node --test tests/*.test.mjs`: cả 5 file test hiện có đạt.
- Chromium, desktop 1440×1000 và điện thoại 390×844: không có lỗi JavaScript khi mở đặt vé, hành trình, Holidays, đăng nhập và thống kê.
- Chọn chuyến → thông tin hành khách; vòng focus của ô nhập; liên kết đúng mã đơn của thẻ hành trình.
- Menu điện thoại, Escape, nội dung inert khi mở, tự đóng khi đổi sang desktop; không tràn ngang ở các trang đã kiểm tra.
- Tooltip biểu đồ bằng phím mũi tên; thẻ vẫn hiển thị khi bật chế độ giảm chuyển động; lối vào dịch vụ ở trang chủ chuyển đúng trang.

Các kiểm tra trình duyệt và ảnh xem trước dùng phản hồi API mẫu. Chưa kiểm tra với database Docker hoặc thực hiện thanh toán trên máy người dùng. Dữ liệu mẫu này nằm trong bộ kiểm tra tạm, không được thêm vào source chạy ứng dụng.

---

<a id="source-docs-holidays-photos-md"></a>

## docs/HOLIDAYS-PHOTOS.md

### Ảnh điểm đến — AEROVA Holidays

Ảnh được tải về và đóng gói cục bộ, không yêu cầu trình duyệt gọi dịch vụ ảnh. Đây là ảnh điểm đến; không đại diện cho các nơi lưu trú giả định Coastal Stay, Island Retreat hoặc Pine House.

| Tệp | Tác giả | Nguồn |
| --- | --- | --- |
| `danang.jpg` | Andreea Popa | [Cầu Vàng, Đà Nẵng — Unsplash](https://unsplash.com/photos/PknaOrb1lVo) |
| `danang-beach.jpg` | jet dela cruz | [Góc nhìn trên cao Cầu Vàng — Unsplash](https://unsplash.com/photos/5QbZIJV8k4E) |
| `phuquoc-beach.jpg` | Vivu Vietnam | [Phú Quốc lúc hoàng hôn — Unsplash](https://unsplash.com/photos/TlYBF6NW7Fg) |
| `phuquoc.jpg` | Ondrej Bocek | [Kênh đào và kiến trúc ở Phú Quốc — Unsplash](https://unsplash.com/photos/SJSbL1evhIc) |
| `dalat.jpg` | Điệp Zader | [Hồ Tuyền Lâm, Đà Lạt — Unsplash](https://unsplash.com/photos/forest-bordering-a-lake-on-a-beautiful-bright-day-qI7p5OMWqB4) |

Các ảnh được cung cấp dưới [Unsplash License](https://unsplash.com/license). Tên tệp `danang-beach.jpg` được dùng nội bộ cho ảnh thứ hai của Đà Nẵng; nội dung là Cầu Vàng, không phải bãi biển. Các hình SVG dự phòng được tạo riêng cho dự án.

---

<a id="source-docs-vietnamese-ui-md"></a>

## docs/VIETNAMESE-UI.md

### Giao diện AEROVA bằng tiếng Việt

#### Thay đổi

- Việt hóa các nhãn và nội dung giao diện do ứng dụng cung cấp: trang chủ, đăng nhập/đăng ký, chuyến bay, kỳ nghỉ, tài khoản, đưa đón, tài xế, trợ lý AI và quản trị.
- Dùng Noto Sans cho giao diện; Noto Serif thường/nghiêng cho tiêu đề. Font được lưu tại `frontend/public/fonts` và phục vụ cùng ứng dụng, không cần gọi Google Fonts khi mở web. Giấy phép đi kèm các tệp `*-OFL.txt`.
- Chừa thêm khoảng dòng cho dấu tiếng Việt, giảm độ ép chữ ở tiêu đề nghiêng, điều chỉnh kích thước tiêu đề trên điện thoại.
- Thay biểu tượng thời tiết dạng ký tự bằng SVG để không bị ô vuông khi thiếu glyph.
- `src/shared/i18n/vi.js` dịch các nhãn mẫu cũ trong dữ liệu trả về (bộ sưu tập, nơi lưu trú, sân bay). Không cần chạy lại seed hoặc sửa các đơn đã lưu.
- Các mã `USER/ADMIN`, `ECONOMY/BUSINESS`, `SEDAN/SUV/MPV/VAN`, trạng thái thanh toán, mã vé và khóa cấu hình được giữ cho API. Tên riêng, địa chỉ thư điện tử và bình luận người dùng được giữ nguyên.
- Giữ bản sửa Nginx: tải lại `/holidays` không chuyển sang cổng nội bộ của container.

#### Áp dụng bản vá

1. Giải nén bản vá, chép các thư mục `frontend` và `docs` vào thư mục gốc project hiện tại, đồng ý ghi đè các file tương ứng. Phải chép cả `frontend/public/fonts`, `frontend/index.html` và `frontend/nginx.conf`.
2. Trong thư mục có `docker-compose.yml`, chạy:

```powershell
docker compose up -d --build --pull always
```

3. Mở `http://localhost:5173` và nhấn Ctrl+F5 để bỏ cache CSS/JS cũ.

Không xóa volume PostgreSQL, không cần thay `.env` hoặc API key. Cấu hình hiện tại được giữ: PostgreSQL 5433, backend 8080, frontend 5173, Adminer 8081 và múi giờ Asia/Ho_Chi_Minh.

Nếu đang chạy Vite trực tiếp, dừng phiên cũ rồi chạy `npm run dev -- --host 0.0.0.0 --port 5173` trong thư mục `frontend`.

#### Cấu trúc phần ngôn ngữ

- `src/shared/styles/fonts.css`: khai báo font WOFF2 theo nhóm Latin, Latin mở rộng và tiếng Việt.
- `src/shared/styles/vietnamese-typography.css`: font chung và khoảng cách cho chữ có dấu.
- `src/shared/i18n/vi.js`: bảng nhãn vai trò/hạng vé/loại xe và nhãn dữ liệu mẫu cũ; chỉ phục vụ hiển thị.
- `src/shared/services/auth.js`: áp dụng chuyển đổi nhãn khi nhận phản hồi thành công; request và thông tin CSRF giữ nguyên.
- `tests/vietnamese-display.test.mjs`: kiểm tra nhãn dịch, NFC, giữ nguyên giá/cấu hình/mã API và không sửa dữ liệu đầu vào.

#### Kiểm tra

- 24 bài kiểm tra nghiệp vụ/frontend đạt, gồm 3 bài kiểm tra phần tiếng Việt.
- Build Vite thành công. Cảnh báo kích thước bundle lớn vẫn có do Three.js và các trang hiện có; không phải lỗi biên dịch.
- Font được kiểm tra có đủ 102 chữ cái tiếng Việt trong cả Noto Sans thường, Noto Serif thường và Noto Serif nghiêng.
- Kiểm tra trình duyệt dùng API mẫu: chữ nghiêng thực sự tải font cục bộ, luồng chọn chuyến/hành khách/ghế, phản hồi thanh toán có mã vé, nhãn danh mục cũ, lọc vai trò, bố cục màn hình lớn và nhỏ. Kết quả chi tiết trong `docs/vietnamese-ui-results.json`.
- Không thực hiện thanh toán thật, thay đổi database thật hoặc chạy Docker trên máy Windows của người dùng.
