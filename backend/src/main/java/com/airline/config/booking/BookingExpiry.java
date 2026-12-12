package com.airline.config.booking;

import com.airline.service.booking.BookingV2Service;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

/**
 * LỚP CẤU HÌNH: BookingExpiry.
 *
 * <p>Tác vụ nền của nghiệp vụ booking, định kỳ giải phóng các đơn và ghế đã quá hạn thanh toán.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Spring quản lý cấu hình này; các annotation quyết định khi nào bean hoặc tác vụ nền được bật.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
// @Configuration: đăng ký đây là lớp cấu hình do Spring quản lý.
@Configuration
// @EnableScheduling: bật bộ lập lịch để Spring nhận các hàm có @Scheduled.
@EnableScheduling
// Chỉ tạo tác vụ khi app.booking-expiry.enabled=true; nếu không khai báo thì mặc định vẫn bật.
@ConditionalOnProperty(
  name = "app.booking-expiry.enabled",
  havingValue = "true",
  matchIfMissing = true
)
public class BookingExpiry {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final BookingV2Service service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public BookingExpiry(BookingV2Service service) {
    this.service = service;
  }

  // fixedDelay = 30.000 ms: đợi 30 giây sau khi lần chạy trước kết thúc rồi mới chạy lại.
  // Cách này tránh hai lượt quét chồng lên nhau nếu xử lý mất nhiều thời gian.
  // initialDelay = 60.000 ms: đợi 60 giây sau khi ứng dụng khởi động mới chạy lần đầu,
  // để database, dữ liệu seed và các bean khác có thời gian sẵn sàng.
  @Scheduled(fixedDelay = 30000, initialDelay = 60000)
  // Quét booking quá hạn và gọi service trả ghế về kho để người khác có thể đặt.
  public void releaseExpired() {
    service.expireDue();
  }
}
