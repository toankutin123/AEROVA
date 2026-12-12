package com.airline.controller.holidays;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.holidays.HolidayOrderDtos.Create;
import com.airline.dto.holidays.HolidayOrderDtos.Pay;
import com.airline.dto.holidays.HolidayOrderDtos.HolidayReview;
import com.airline.service.holidays.HolidayOrderService;
import com.airline.service.holidays.HolidayReviewService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: HolidayOrderController.
 *
 * <p>Cung cấp API tạo, thanh toán, hủy và quản trị đơn combo Holidays.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class HolidayOrderController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final HolidayOrderService service;
  private final HolidayReviewService reviews;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public HolidayOrderController(HolidayOrderService s, HolidayReviewService reviews) {
    service = s;
    this.reviews = reviews;
  }

  @GetMapping("/holiday-orders/{id}/review")
  public Object reviewFor(@AuthenticationPrincipal SessionUser u, @PathVariable long id) {
    return reviews.reviewFor(u.id(), id);
  }

  @PostMapping("/holiday-orders/{id}/review")
  public Object review(@AuthenticationPrincipal SessionUser u, @PathVariable long id,
                       @Valid @RequestBody HolidayReview input) {
    return reviews.review(u.id(), id, input);
  }

  @GetMapping("/holiday-orders")
  // Lấy danh sách trong phạm vi quyền của người gọi.
  public Object list(@AuthenticationPrincipal SessionUser u) {
    return service.list(u.id(), false);
  }

  @GetMapping("/holiday-orders/{id}")
  // Thực hiện thao tác detail trong phạm vi cung cấp API tạo, thanh toán, hủy và quản trị đơn combo Holidays.
  public Object detail(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id
  ) {
    return service.detail(u.id(), id, false);
  }

  @PostMapping("/holiday-orders")
  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Object create(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody Create r
  ) {
    return service.create(u.id(), r);
  }

  @PostMapping("/holiday-orders/{id}/pay")
  // Kiểm tra đơn/số tiền rồi ghi nhận giao dịch thanh toán idempotent.
  public Object pay(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody Pay r
  ) {
    return service.pay(u.id(), id, r);
  }

  @PostMapping("/holiday-orders/{id}/cancel")
  // Hủy đối tượng nếu trạng thái hiện tại cho phép và xử lý tiền/ghế liên quan.
  public Object cancel(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id
  ) {
    return service.cancel(u.id(), id);
  }

  @GetMapping("/admin/holiday-orders")
  // Thực hiện thao tác admin trong phạm vi cung cấp API tạo, thanh toán, hủy và quản trị đơn combo Holidays.
  public Object admin() {
    return service.list(0, true);
  }
}
