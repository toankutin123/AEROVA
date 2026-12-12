package com.airline.controller.booking;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.booking.LegacyBookingDtos.Booking;
import com.airline.service.booking.LegacyBookingService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: LegacyBookingController.
 *
 * <p>Duy trì API đặt vé phiên bản cũ để tương thích với dữ liệu và giao diện trước đây.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class LegacyBookingController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final LegacyBookingService service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public LegacyBookingController(LegacyBookingService service) {
    this.service = service;
  }

  @GetMapping("/bookings")
  // Thực hiện thao tác bookings trong phạm vi duy trì API đặt vé phiên bản cũ để tương thích với dữ liệu và giao diện trước đây.
  public Object bookings(@AuthenticationPrincipal SessionUser user) {
    return service.bookings(user.id(), false);
  }

  @PostMapping("/bookings")
  // Thực hiện thao tác book trong phạm vi duy trì API đặt vé phiên bản cũ để tương thích với dữ liệu và giao diện trước đây.
  public Object book(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody Booking b
  ) {
    return service.book(
      user.id(),
      b.flightId(),
      b.passengers(),
      b.requestKey()
    );
  }

  @GetMapping("/admin/bookings")
  // Thực hiện thao tác adminBookings trong phạm vi duy trì API đặt vé phiên bản cũ để tương thích với dữ liệu và giao diện trước đây.
  public Object adminBookings() {
    return service.bookings(0, true);
  }
}
