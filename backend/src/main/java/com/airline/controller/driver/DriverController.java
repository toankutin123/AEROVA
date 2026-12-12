package com.airline.controller.driver;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.transfer.TransferDtos;
import com.airline.dto.transfer.TransferDtos.DriverApplication;
import com.airline.service.transfer.TransferService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: DriverController.
 *
 * <p>Cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class DriverController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final TransferService transfers;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public DriverController(TransferService transfers) {
    this.transfers = transfers;
  }

  @GetMapping("/driver/profile")
  // Thực hiện thao tác driverProfile trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object driverProfile(@AuthenticationPrincipal SessionUser user) {
    return transfers.profile(user.id(), true);
  }

  @GetMapping("/driver/access")
  public Object driverAccess(@AuthenticationPrincipal SessionUser user) {
    return transfers.driverAccess(user.id());
  }

  @PostMapping("/driver/profile")
  // Thực hiện thao tác driverApply trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object driverApply(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.DriverApplication r
  ) {
    return transfers.apply(user.id(), r);
  }

  @PutMapping("/driver/ready")
  // Thực hiện thao tác driverReady trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object driverReady(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.ReadyRequest r
  ) {
    return transfers.ready(user.id(), r);
  }

  @GetMapping("/driver/available")
  // Thực hiện thao tác availableTransfers trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object availableTransfers(@AuthenticationPrincipal SessionUser user) {
    return transfers.available(user.id());
  }

  @GetMapping("/driver/opportunities")
  // Thực hiện thao tác driverOpportunities trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object driverOpportunities(@AuthenticationPrincipal SessionUser user) {
    return transfers.opportunities(user.id());
  }

  @GetMapping("/driver/jobs")
  // Thực hiện thao tác driverJobs trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object driverJobs(@AuthenticationPrincipal SessionUser user) {
    return transfers.driverTrips(user.id());
  }

  @PostMapping("/driver/jobs/{id}/accept")
  // Thực hiện thao tác acceptTransfer trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object acceptTransfer(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id
  ) {
    return transfers.accept(user.id(), id);
  }

  @PutMapping("/driver/jobs/{id}/status")
  // Thực hiện thao tác transferStatus trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object transferStatus(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.StatusRequest r
  ) {
    return transfers.updateStatus(user.id(), id, r);
  }

  @GetMapping("/admin/drivers")
  // Thực hiện thao tác adminDrivers trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object adminDrivers() {
    return transfers.adminProfiles();
  }

  @PutMapping("/admin/drivers/{id}/review")
  // Thực hiện thao tác reviewDriver trong phạm vi cung cấp API đăng ký tài xế, duyệt hồ sơ, tìm/nhận chuyến và cập nhật trạng thái đưa đón.
  public Object reviewDriver(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @Valid @RequestBody com.airline.dto.transfer.TransferDtos.ReviewRequest r
  ) {
    return transfers.review(user.id(), id, r);
  }
}
