# Kiểm tra cập nhật Admin statistics — 23/09/2026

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
