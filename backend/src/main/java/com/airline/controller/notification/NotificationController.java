package com.airline.controller.notification;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.notification.NotificationService;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: NotificationController.
 *
 * <p>Cung cấp API đọc thông báo, đếm chưa đọc và đánh dấu thông báo theo tài khoản.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class NotificationController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final NotificationService commerce;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public NotificationController(NotificationService commerce) {
    this.commerce = commerce;
  }

  @GetMapping("/notifications")
  // Thực hiện thao tác notifications trong phạm vi cung cấp API đọc thông báo, đếm chưa đọc và đánh dấu thông báo theo tài khoản.
  public Object notifications(
    @AuthenticationPrincipal SessionUser user,
    @RequestParam(required = false) java.time.LocalDate date,
    @RequestParam(defaultValue = "") String category,
    @RequestParam(defaultValue = "false") boolean unread
  ) {
    return commerce.notifications(user.id(), date, category, unread);
  }

  @PutMapping("/notifications/{id}/read")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  // Thực hiện thao tác readNotification trong phạm vi cung cấp API đọc thông báo, đếm chưa đọc và đánh dấu thông báo theo tài khoản.
  public void readNotification(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id
  ) {
    commerce.read(user.id(), id);
  }

  @GetMapping("/notifications/unread")
  // Thực hiện thao tác unreadNotifications trong phạm vi cung cấp API đọc thông báo, đếm chưa đọc và đánh dấu thông báo theo tài khoản.
  public Object unreadNotifications(@AuthenticationPrincipal SessionUser user) {
    return commerce.unread(user.id());
  }
}
