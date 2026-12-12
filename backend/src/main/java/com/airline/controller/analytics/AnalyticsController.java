package com.airline.controller.analytics;

import com.airline.service.analytics.AnalyticsService;
import java.time.LocalDate;
import java.time.YearMonth;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: AnalyticsController.
 *
 * <p>Cung cấp API thống kê quản trị theo khoảng ngày và số liệu tổng quan.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class AnalyticsController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final AnalyticsService service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AnalyticsController(AnalyticsService service) {
    this.service = service;
  }

  @GetMapping("/admin/summary")
  // Tổng hợp các chỉ số ngắn gọn cho màn hình tổng quan.
  public Object summary() {
    return service.summary();
  }

  @GetMapping("/admin/analytics")
  // Tổng hợp các chỉ số trong khoảng thời gian đã kiểm tra.
  public Object analytics(
    @RequestParam(required = false) LocalDate from,
    @RequestParam(required = false) LocalDate to
  ) {
    return service.analytics(from, to);
  }

  @GetMapping("/admin/analytics/top-customers")
  public Object topCustomers(@RequestParam(required = false) @DateTimeFormat(pattern = "yyyy-MM") YearMonth month) {
    return service.topCustomers(month);
  }
}
