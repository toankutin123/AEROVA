package com.airline.controller.flight;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.flight.FlightOpsDtos.FlightInput;
import com.airline.dto.flight.FlightOpsDtos.Rebook;
import com.airline.dto.flight.FlightOpsDtos.Response;
import com.airline.service.booking.BookingV2Service;
import com.airline.service.flight.FlightOpsService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: FlightOpsController.
 *
 * <p>Cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class FlightOpsController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final FlightOpsService service;
  private final BookingV2Service booking;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public FlightOpsController(
    FlightOpsService service,
    BookingV2Service booking
  ) {
    this.service = service;
    this.booking = booking;
  }

  @GetMapping("/admin/flights")
  // Lấy danh sách trong phạm vi quyền của người gọi.
  public Object list(
    @AuthenticationPrincipal SessionUser u,
    @RequestParam(required = false) LocalDate from,
    @RequestParam(required = false) LocalDate to
  ) {
    return service.list(u.id(), from, to);
  }

  @GetMapping("/admin/flights/{id}")
  // Thực hiện thao tác detail trong phạm vi cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.
  public Object detail(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id
  ) {
    booking.expireDue();
    return service.detail(u.id(), id);
  }

  @PostMapping("/admin/flights")
  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Object create(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody FlightInput r
  ) {
    return service.create(u.id(), r);
  }

  @PostMapping("/admin/flights/{id}/preview")
  // Thực hiện thao tác preview trong phạm vi cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.
  public Object preview(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody FlightInput r
  ) {
    booking.expireDue();
    return service.preview(u.id(), id, r);
  }

  @PutMapping("/admin/flights/{id}")
  // Kiểm tra quyền, version và trạng thái trước khi cập nhật.
  public Object update(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody FlightInput r
  ) {
    booking.expireDue();
    return service.update(u.id(), id, r);
  }

  @GetMapping("/admin/flight-impacts")
  // Thực hiện thao tác adminImpacts trong phạm vi cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.
  public Object adminImpacts(@AuthenticationPrincipal SessionUser u) {
    return service.impacts(u.id(), true);
  }

  @GetMapping("/flight-impacts")
  // Thực hiện thao tác impacts trong phạm vi cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.
  public Object impacts(@AuthenticationPrincipal SessionUser u) {
    return service.impacts(u.id(), false);
  }

  @PostMapping("/flight-impacts/{id}/respond")
  // Thực hiện thao tác respond trong phạm vi cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.
  public Object respond(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody Response r
  ) {
    return service.respond(u.id(), id, r);
  }

  @PostMapping("/admin/flight-impacts/{id}/rebook")
  // Thực hiện thao tác rebook trong phạm vi cung cấp API quản trị chuyến bay, đổi lịch/hủy chuyến, vé bị ảnh hưởng và xử lý phản hồi khách.
  public Object rebook(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable long id,
    @Valid @RequestBody Rebook r
  ) {
    return service.rebook(u.id(), id, r);
  }
}
