package com.airline.controller.holidays;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.holidays.HolidayDtos.HolidayInput;
import com.airline.dto.holidays.HolidayDtos.SavePlanRequest;
import com.airline.service.holidays.HolidayService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: HolidayController.
 *
 * <p>Cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class HolidayController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final HolidayService holidays;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public HolidayController(HolidayService holidays) {
    this.holidays = holidays;
  }

  @GetMapping("/holidays")
  // Thực hiện thao tác packages trong phạm vi cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.
  public Object packages() {
    return holidays.list(false);
  }

  @GetMapping("/holidays/{id}")
  // Thực hiện thao tác holiday trong phạm vi cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.
  public Object holiday(@PathVariable String id) {
    return holidays.get(id, false);
  }

  @GetMapping("/holidays/{id}/reviews")
  public Object reviews(@PathVariable String id) {
    return holidays.publicReviews(id);
  }

  @GetMapping("/admin/holidays")
  // Thực hiện thao tác allPackages trong phạm vi cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.
  public Object allPackages() {
    return holidays.list(true);
  }

  @PostMapping("/admin/holidays")
  @ResponseStatus(HttpStatus.CREATED)
  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Object create(@Valid @RequestBody HolidayInput r) {
    return holidays.save(r, true);
  }

  @PutMapping("/admin/holidays/{id}")
  // Kiểm tra quyền, version và trạng thái trước khi cập nhật.
  public Object update(
    @PathVariable String id,
    @Valid @RequestBody HolidayInput r
  ) {
    if (
      !id.equals(r.id())
    ) throw new org.springframework.web.server.ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Không thể đổi mã combo."
    );
    return holidays.save(r, false);
  }

  @GetMapping("/account/plans")
  // Thực hiện thao tác plans trong phạm vi cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.
  public Object plans(@AuthenticationPrincipal SessionUser user) {
    return holidays.plans(user.id());
  }

  @PostMapping("/account/plans")
  // Thực hiện thao tác savePlan trong phạm vi cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.
  public Object savePlan(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody SavePlanRequest r
  ) {
    return holidays.savePlan(user.id(), r);
  }

  @DeleteMapping("/account/plans/{id}")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  // Thực hiện thao tác deletePlan trong phạm vi cung cấp API danh mục combo Holidays, chi tiết, cấu hình giá, lưu/xóa kỳ nghỉ và quản trị combo.
  public void deletePlan(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id
  ) {
    holidays.deletePlan(user.id(), id);
  }
}
