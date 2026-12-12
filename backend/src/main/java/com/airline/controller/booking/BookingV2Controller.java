package com.airline.controller.booking;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.booking.BookingDemoDtos.DemoRequest;
import com.airline.dto.booking.BookingV2Dtos.Cancel;
import com.airline.dto.booking.BookingV2Dtos.Hold;
import com.airline.dto.booking.BookingV2Dtos.Pay;
import com.airline.service.booking.BookingV2Service;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: BookingV2Controller.
 *
 * <p>Cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class BookingV2Controller {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final BookingV2Service service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public BookingV2Controller(BookingV2Service service) {
    this.service = service;
  }

  @GetMapping("/v2/flights/{id}/seats")
  // Thực hiện thao tác seats trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object seats(@PathVariable long id) {
    service.expireDue();
    return service.seats(id);
  }

  @GetMapping("/v2/bookings")
  // Lấy danh sách trong phạm vi quyền của người gọi.
  public Object list(@AuthenticationPrincipal SessionUser u) {
    service.expireDue();
    return service.list(u.id(), false);
  }

  @GetMapping("/admin/v2/bookings")
  // Thực hiện thao tác admin trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object admin(@AuthenticationPrincipal SessionUser u) {
    service.expireDue();
    return service.list(u.id(), true);
  }

  @GetMapping("/v2/bookings/{id}")
  // Thực hiện thao tác detail trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object detail(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id
  ) {
    service.expireDue();
    return service.detail(u.id(), id);
  }

  @PostMapping("/v2/bookings")
  // Thực hiện thao tác hold trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object hold(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody Hold request
  ) {
    service.expireDue();
    return service.hold(u.id(), request);
  }

  @PostMapping("/v2/bookings/{id}/pay")
  // Kiểm tra đơn/số tiền rồi ghi nhận giao dịch thanh toán idempotent.
  public Object pay(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody Pay request
  ) {
    service.expireDue();
    return service.pay(u.id(), id, request);
  }

  @PostMapping("/v2/bookings/{id}/cancel")
  // Hủy đối tượng nếu trạng thái hiện tại cho phép và xử lý tiền/ghế liên quan.
  public Object cancel(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody Cancel request
  ) {
    service.expireDue();
    return service.cancel(u.id(), id, request);
  }

  @PostMapping("/admin/v2/bookings/demo")
  // Thực hiện thao tác demo trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object demo(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody DemoRequest r
  ) {
    return service.randomDemo(u.id(), r.requestKey());
  }

  @GetMapping("/v2/tickets/lookup")
  // Thực hiện thao tác lookup trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object lookup(
    @AuthenticationPrincipal SessionUser u,
    @RequestParam String number
  ) {
    return service.verifyNumber(u.id(), number);
  }

  @GetMapping("/v2/tickets/verify")
  // Thực hiện thao tác verify trong phạm vi cung cấp API đặt vé V2 theo bốn bước: chọn chuyến, hành khách, ghế và xác nhận/thanh toán.
  public Object verify(
    @AuthenticationPrincipal SessionUser u,
    @RequestParam String token
  ) {
    return service.verify(u.id(), token);
  }
}
