package com.airline.controller.account;

import com.airline.dto.account.AccountDtos.AccessRequest;
import com.airline.dto.account.AccountDtos.PasswordRequest;
import com.airline.dto.account.AccountDtos.ProfileRequest;
import com.airline.dto.auth.AuthDtos.Message;
import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.account.AccountService;
import com.airline.service.account.TravelHistoryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: AccountController.
 *
 * <p>Cung cấp API hồ sơ tài khoản, đổi mật khẩu, danh sách người dùng và thao tác quản trị tài khoản.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class AccountController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final AccountService portal;
  private final TravelHistoryService travel;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AccountController(AccountService portal, TravelHistoryService travel) {
    this.portal = portal;
    this.travel = travel;
  }

  // Vé, combo, xu hướng tuyến và chi tiêu chỉ thuộc tài khoản đang đăng nhập.
  @GetMapping("/account/journeys")
  public Object journeys(@AuthenticationPrincipal SessionUser user) {
    return travel.journeys(user.id());
  }

  @GetMapping("/admin/users")
  // Thực hiện thao tác users trong phạm vi cung cấp API hồ sơ tài khoản, đổi mật khẩu, danh sách người dùng và thao tác quản trị tài khoản.
  public Object users() {
    return portal.users();
  }

  @PutMapping("/admin/users/{id}/access")
  // Thực hiện thao tác access trong phạm vi cung cấp API hồ sơ tài khoản, đổi mật khẩu, danh sách người dùng và thao tác quản trị tài khoản.
  public Object access(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @Valid @RequestBody AccessRequest r
  ) {
    return portal.access(user.id(), id, r);
  }

  @PutMapping("/account/profile")
  // Thực hiện thao tác profile trong phạm vi cung cấp API hồ sơ tài khoản, đổi mật khẩu, danh sách người dùng và thao tác quản trị tài khoản.
  public Object profile(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody ProfileRequest r
  ) {
    return portal.profile(user.id(), r);
  }

  @PostMapping("/account/password")
  // Thực hiện thao tác password trong phạm vi cung cấp API hồ sơ tài khoản, đổi mật khẩu, danh sách người dùng và thao tác quản trị tài khoản.
  public Object password(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody PasswordRequest r,
    HttpServletRequest req
  ) {
    portal.password(user.id(), r);
    var s = req.getSession(false);
    if (s != null) s.invalidate();
    SecurityContextHolder.clearContext();
    return new Message(
      "Đã đổi mật khẩu. Vui lòng đăng nhập lại trên các thiết bị."
    );
  }
}
