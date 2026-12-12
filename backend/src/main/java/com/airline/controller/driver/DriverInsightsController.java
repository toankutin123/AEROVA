package com.airline.controller.driver;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.driver.DriverInsightsService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: DriverInsightsController.
 *
 * <p>Cung cấp API doanh thu, đánh giá và số liệu hoạt động dành cho tài xế.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class DriverInsightsController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final DriverInsightsService service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public DriverInsightsController(DriverInsightsService service) {
    this.service = service;
  }

  @GetMapping("/driver/dashboard")
  // Thực hiện thao tác own trong phạm vi cung cấp API doanh thu, đánh giá và số liệu hoạt động dành cho tài xế.
  public Object own(
    @AuthenticationPrincipal SessionUser u,
    @RequestParam(required = false) String month
  ) {
    return service.monthly(u.id(), month);
  }

  @GetMapping("/admin/drivers/{id}/dashboard")
  // Thực hiện thao tác admin trong phạm vi cung cấp API doanh thu, đánh giá và số liệu hoạt động dành cho tài xế.
  public Object admin(
    @PathVariable long id,
    @RequestParam(required = false) String month
  ) {
    return service.monthly(id, month);
  }
}
