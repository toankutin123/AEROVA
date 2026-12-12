# Kiểm tra bản đưa đón sân bay — 20/09/2026

- `mvn -o -Djava.version=17 test`: **19 test đạt**, 0 lỗi (9 TransferFlowTest, 5 RoleFlowTest, 5 AuthFlowTest). Project mặc định JDK 21; môi trường kiểm tra dùng JDK 17.
- Frontend Vite build thành công. Có cảnh báo kích thước chunk Three.js, không phải lỗi build.
- Browser Chromium với 3 phiên riêng: admin duyệt tài xế; khách tạo/sửa đơn; tài xế nhận, chuyển trạng thái, nhập sai/đúng mã, hoàn thành; khách nhận thông báo và CCCD đã che; admin mở lại chuyến của tài xế bị tạm khóa; tài xế mới bật sẵn sàng; gửi hồ sơ 6 ảnh. **11 nhóm kiểm tra đạt**, không có lỗi JavaScript chưa xử lý.
- Bố cục được kiểm tra ở 320, 390, 768 và 1440px; không tràn ngang toàn trang. Bảng quản trị cuộn ngang bên trong vùng bảng.
- Test nhận đồng thời xác nhận mỗi đơn chỉ gán một tài xế; một tài xế không nhận được hai đơn trùng khoảng lịch. API xác nhận dữ liệu giấy tờ đầy đủ không ra DTO khách, không trả mã đón; chặn quyền sở hữu đơn, sai vùng đón và sai thứ tự trạng thái.
- Ảnh chụp của phần đưa đón có tiền tố `transfer-`. Avatar và giấy tờ có nhãn DEMO. Các báo cáo và ảnh khác bên dưới thuộc các lần kiểm tra tính năng trước.

Kết quả chi tiết: `transfers-backend-results.json`, `transfers-ui-results.json`. Browser QA chạy backend từ các class vừa biên dịch và thư viện của ứng dụng; không phát hành JAR dựng sẵn trong ZIP.

---

# Kiểm tra bản cập nhật — 19/09/2026

- Frontend: `npm run build` thành công.
- Backend: đóng gói thành công; 5 kiểm thử tích hợp `AuthFlowTest` đã qua, không lỗi, không bỏ qua.
- Môi trường kiểm tra: Node 24; Java 17 với `-Djava.version=17`. Cấu hình dự án vẫn giữ JDK 21 như bản gốc. Chưa chạy riêng bằng JDK 21 trong môi trường này.
- Trình duyệt Chromium: 13 kiểm tra luồng/thông báo đã qua, không có exception JavaScript ngoài dự kiến.

Các kiểm tra trình duyệt gồm chuyển hướng trang được bảo vệ; trường bắt buộc và mật khẩu xác nhận; đăng ký thật; từ chối mật khẩu sai; đăng nhập trở lại My trips; giữ phiên sau tải lại; cookie HttpOnly/SameSite=Lax; đăng xuất kết thúc phiên và về trang chủ; chỉ ghi nhớ email; gửi yêu cầu và dùng liên kết reset ở profile dev; đăng nhập bằng mật khẩu mới; bố cục 320px cuộn được và không tràn ngang; thông báo khi lỗi kết nối.

Luồng chức năng được kiểm tra thêm với WebGL bị tắt để xác nhận form vẫn sử dụng được trên thiết bị không hỗ trợ. Lần kiểm tra hình ảnh dùng WebGL thực qua bộ dựng phần mềm: desktop 1440×1000, điện thoại 390×844. Đã xác nhận cùng một canvas tồn tại khi chuyển Đăng nhập → Đăng ký, tổng cộng một canvas; không có exception JavaScript. Ảnh đính kèm trong thư mục này.

Các kiểm thử backend kiểm tra thêm token reset hết hạn/dùng lại, vô hiệu hóa phiên cũ sau reset, từ chối CSRF thiếu, email trùng không phân biệt hoa thường, không trả password hash và không báo gửi email thành công khi chưa cấu hình dịch vụ.

Chưa thử gửi email SMTP bên ngoài vì chưa có cấu hình tài khoản gửi. Chưa đo FPS trên thiết bị của người dùng; tốc độ 3D phụ thuộc GPU và trình duyệt. Vite còn cảnh báo chunk Three.js lớn hơn 500 kB; cảnh 3D đã được tách tải riêng khỏi form.

## Bản trang chủ cuộn khám phá

- Frontend production build thành công sau cập nhật.
- 14 kiểm tra trang chủ/Three.js đã qua; chi tiết ở `home-results.json`.
- Chạy lại 13 kiểm tra luồng tài khoản: tất cả qua; chi tiết ở `flow-results.json`. Backend không thay đổi trong bản trang chủ này.
- Kiểm tra điền form từ thẻ điểm đến/chuyến bay/hạng ghế; lọc điểm đến và vé mẫu; tìm kiếm đúng đường bay và trạng thái trống; gợi ý mẫu, lỗi đầu vào và giới hạn khi yêu cầu chưa hỗ trợ; mở FAQ.
- Các chiều rộng 320, 390, 768 px không tràn ngang. Kiểm tra chức năng với reduced motion và không có WebGL.
- Resize WebGL thực từ 963×670 lên 1908×947: CSS canvas và buffer đều đạt 1908×947 tại DPR 1. Chế độ Sunny/Storm hiển thị toàn viewport.
- Cuộn xuống rồi trở lại, chuyển Home → Login → Home vẫn giữ đúng một canvas. Không có exception JavaScript ngoài dự kiến.
- `home-webgl.png`, `home-storm.png`, `home-scroll.png`: WebGL thực dựng qua SwiftShader. `home-desktop.png`, `home-mobile.png`: toàn trang ở chế độ dự phòng không có WebGL, sau khi thử các tương tác; dùng để kiểm tra bố cục nội dung.
- Chưa đo hiệu năng trên GPU hoặc điện thoại thực. Trợ lý và chuyến bay là dữ liệu mẫu được ghi rõ trên giao diện; chưa có API AI, vé, thanh toán.

## Bản thời tiết theo vị trí

- Bốn kiểm thử Node: ánh xạ WMO (mưa nhẹ khác dông, tuyết, sương), múi giờ qua nửa đêm, kết hợp lượng mây với mô tả mưa, từ chối dữ liệu thiếu/sai/quá cũ/tương lai.
- 13 kiểm tra Chromium với tọa độ/API giả lập có kiểm soát: vị trí Hà Nội, đồng hồ và tự làm mới, preview rồi trở lại Auto, dông, ban đêm, lỗi mạng và trạng thái cũ, thành phố/múi giờ, di chuyển và lỗi tra tên, responsive, quyền bị từ chối và ghi nhớ thành phố. Chi tiết ở `weather-results.json`.
- Gọi HTTPS tới API Open-Meteo thật cho tọa độ Hà Nội thành công; phản hồi được parser của ứng dụng xử lý thành công. Chi tiết ở `weather-live-api-results.json`. Truy cập API ngoài từ Chromium trong môi trường kiểm tra chưa xác minh được; phần kiểm tra trình duyệt dùng phản hồi giả lập. Chưa thử quyền GPS trên thiết bị người dùng hay tra tên BigDataCloud trực tiếp bằng vị trí thiết bị thật.
- Ảnh `weather-rain-webgl.png`, `weather-night-webgl.png`, `weather-mobile-webgl.png` dùng điều kiện thời tiết giả lập và renderer Three.js thật qua SwiftShader; không phải ảnh xác nhận thời tiết hiện tại.
- `weather-mobile.png` là ảnh kiểm tra bố cục toàn trang khi không có WebGL. Bảng thời tiết không đè lên form tại 320, 390 và 768 px.
- Đã giữ các kết quả kiểm tra luồng tài khoản từ bản trước; backend và mã xác thực không thay đổi trong bản thời tiết.

- Bản cuối production build thành công, 4 kiểm thử thời tiết qua. Renderer vẫn duy nhất sau khi thay đổi thời tiết và resize 390×844; không có exception JavaScript. Ánh sáng khuếch tán cho cảnh mây/mưa giữ thân máy bay rõ thay vì phản xạ tối từ cubemap khí quyển.

## Bản AEROVA Holidays

- Frontend production build thành công. Cảnh báo chunk Three.js trên 500 kB vẫn còn; scene đã được tải riêng.
- 5 kiểm thử tính giá qua: giảm một lần mỗi gói, nâng hạng theo phòng × đêm, đưa đón theo xe, phụ thu cuối tuần theo khách, thay đổi nơi đi và chặn cấu hình/ngày sai. Chạy `node --test tests/holidays.test.mjs`.
- 15 kiểm tra Chromium qua, không có exception JavaScript: bộ lọc/sắp xếp, tìm kiếm và trạng thái trống, chuyển chi tiết giữ cấu hình, tính tổng, giới hạn sức chứa, gallery, dialog và tải kế hoạch, khôi phục lựa chọn từ URL, FAQ, route không tồn tại và liên kết từ trang chủ. Chi tiết trong `holidays-results.json`.
- Danh sách và chi tiết không tràn ngang ở 320, 390, 768 px. Ảnh desktop 1440×1000 và mobile 390×844 chụp toàn trang sau khi bố cục ổn định; thanh giá cố định xuất hiện tại vị trí viewport đầu trong ảnh toàn trang. Kiểm tra chức năng/bố cục dùng reduced motion và tắt WebGL.
- Kiểm tra WebGL thực qua SwiftShader xác nhận Home → Holidays → Home giữ cùng một canvas, không phát lệnh vẽ GPU khi Holidays mở, vẽ tiếp khi về Home và không có exception JavaScript. Chi tiết trong `holidays-scene-results.json`. Chưa đo FPS trên thiết bị thực.
- Toàn bộ giá, mức giảm, vé và nơi lưu trú là dữ liệu minh họa. Không có kiểm tra tồn kho, đặt vé/phòng hay thanh toán thật. Tệp kế hoạch ghi rõ chưa đặt và chưa thanh toán.
- Backend và luồng xác thực không thay đổi trong bản Holidays; kết quả kiểm tra backend/tài khoản phía trên thuộc các bản trước.

### Sửa gói ZIP thiếu dữ liệu Holidays

Bản ZIP trước loại nhầm mọi thư mục tên `data`, khiến `frontend/src/data/holidays.js` không được đóng gói dù build từ thư mục làm việc thành công. Đã thêm script `scripts/package_project.py`: chỉ loại `backend/data`, giữ dữ liệu nguồn frontend và kiểm tra toàn bộ file trong `frontend/src` có trong ZIP. Đã giải nén bản sửa sang thư mục riêng, dùng lại dependencies đã cài và chạy production build cùng 5 kiểm thử Holidays từ mã nguồn vừa giải nén: tất cả thành công. Không thay đổi nghiệp vụ hoặc backend.


## Bản ADMIN / USER — 20/09/2026

- 10 kiểm thử tích hợp backend qua: 5 `AuthFlowTest` và 5 `RoleFlowTest`, không lỗi/skip. Bộ RoleFlowTest kiểm tra các nhóm luồng phân quyền, seed idempotent, đăng ký không tự nâng quyền, CSRF, khóa/mở và thay đổi role làm phiên cũ hết hiệu lực, tự bảo vệ admin, tạo/sửa/ẩn combo, kiểm tra phiên bản tránh ghi đè, quyền sở hữu kế hoạch, tính giá ở backend, hồ sơ và đổi mật khẩu. Chi tiết số lượng ở `roles-backend-results.json`.
- 9 kiểm thử Node qua (5 giá Holidays, 4 thời tiết). Mã tính giá frontend giữ nguyên.
- 17 kiểm tra Chromium với backend demo thật (DB H2 in-memory riêng), không mock API tài khoản/combo: admin login, route guard, bộ lọc người dùng, tự bảo vệ admin, hồ sơ lưu bền qua refresh, USER bị chặn ở UI/API, kế hoạch cá nhân, sửa giá đồng bộ với public và tổng lưu ở backend, ẩn combo giữ snapshot, tạo combo mới, khóa/mở tài khoản, đổi mật khẩu, bỏ lưu và trạng thái trống. Chi tiết `roles-ui-results.json`.
- Kiểm tra responsive Admin/User không tràn ngang ở 320, 390, 768 px. Bảng người dùng và menu mobile cuộn ngang bên trong khi cần. Ảnh desktop 1440×1000, mobile 390×844 chụp toàn trang; số liệu/giá trong một số ảnh phản ánh các thao tác thử vừa thực hiện, không phải fixture ban đầu.
- Trình duyệt dùng reduced motion và tắt WebGL để kiểm tra chức năng. Bản này không đo FPS/GPU thật. Giữ cơ chế một scene của bản trước; trang Admin/User tạm dừng vẽ bằng scene mode Holidays.
- Backend kiểm tra và đóng gói bằng Java 17 (`-Djava.version=17`); cấu hình bàn giao vẫn JDK 21. Chưa kiểm tra lại riêng trên JDK 21 hoặc Windows; có hướng dẫn và `start-demo.bat` cho Windows.
- Giá, combo và kế hoạch vẫn minh họa. Chưa có giữ vé/phòng, thanh toán, đơn đặt hoặc doanh thu. Chế độ demo tách DB khỏi dữ liệu người dùng thông thường.
- Bản bàn giao đã được giải nén sang thư mục kiểm tra riêng: frontend production build và backend package đều thành công từ mã nguồn trong ZIP (dùng dependencies đã cài/cache; backend bỏ qua chạy lại tests ở bước đóng gói). Vite cảnh báo chunk chính khoảng 501 kB và Three.js khoảng 647 kB; chưa tối ưu thêm các chunk trong bản này.
- Script đóng gói kiểm tra toàn bộ `frontend/src` và `backend/src` có trong ZIP, bao gồm `frontend/src/data/holidays.js`, schema và seed JSON. Chỉ loại DB chạy thực ở `backend/data`, node_modules, target và dist.
