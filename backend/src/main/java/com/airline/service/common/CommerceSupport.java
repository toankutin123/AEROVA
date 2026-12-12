package com.airline.service.common;

import com.airline.repository.common.SqlQueryRepository;
import com.airline.repository.notification.NotificationRepository;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/** Common JDBC mapping and notification writing shared by transactional workflows. */
/**
 * LỚP SERVICE / NGHIỆP VỤ: CommerceSupport.
 *
 * <p>Cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class CommerceSupport {

  public static final ZoneId ZONE = ZoneId.of("Asia/Ho_Chi_Minh");
  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final SqlQueryRepository queries;
  private final NotificationRepository notifications;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public CommerceSupport(
    SqlQueryRepository queries,
    NotificationRepository notifications
  ) {
    this.queries = queries;
    this.notifications = notifications;
  }

  // Thực hiện thao tác today trong phạm vi cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi.
  public static LocalDate today() {
    return LocalDate.now(ZONE);
  }

  // Thực hiện thao tác rows trong phạm vi cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi.
  public List<Map<String, Object>> rows(String sql, Object... args) {
    return queries.rows(sql, args);
  }

  // Tạo thông báo cho đúng tài khoản nhận.
  public void notify(
    long user,
    String category,
    String title,
    String message,
    String link
  ) {
    notifications.notify(user, category, title, message, link);
  }

  // Thực hiện thao tác one trong phạm vi cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi.
  public Map<String, Object> one(String sql, Object... args) {
    var found = rows(sql, args);
    if (found.isEmpty()) throw error(
      org.springframework.http.HttpStatus.NOT_FOUND,
      "Không tìm thấy dữ liệu."
    );
    return found.get(0);
  }

  // Thực hiện thao tác number trong phạm vi cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi.
  public static long number(Map<String, Object> row, String key) {
    return ((Number) row.get(key)).longValue();
  }

  // Thực hiện thao tác error trong phạm vi cung cấp hàm dùng chung cho nghiệp vụ thương mại: truy vấn, thời gian, thông báo và lỗi.
  public static org.springframework.web.server.ResponseStatusException error(
    org.springframework.http.HttpStatus status,
    String message
  ) {
    return new org.springframework.web.server.ResponseStatusException(
      status,
      message
    );
  }
}
