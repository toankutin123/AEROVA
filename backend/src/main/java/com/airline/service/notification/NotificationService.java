package com.airline.service.notification;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/**
 * LỚP SERVICE / NGHIỆP VỤ: NotificationService.
 *
 * <p>Đóng gói nghiệp vụ tạo và đọc thông báo theo đúng tài khoản nhận.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class NotificationService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;
  private final com.airline.repository.notification.NotificationRepository repository;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public NotificationService(
    CommerceSupport data,
    com.airline.repository.notification.NotificationRepository repository
  ) {
    this.data = data;
    this.repository = repository;
  }

  // Thực hiện thao tác notifications trong phạm vi đóng gói nghiệp vụ tạo và đọc thông báo theo đúng tài khoản nhận.
  public Object notifications(
    long user,
    LocalDate day,
    String category,
    boolean unread
  ) {
    var start = (day == null ? LocalDate.of(2000, 1, 1) : day)
      .atStartOfDay(ZONE)
      .toOffsetDateTime();
    var end = (day == null ? LocalDate.of(2200, 1, 1) : day.plusDays(1))
      .atStartOfDay(ZONE)
      .toOffsetDateTime();
    return data.rows(
      "SELECT id,title,message,link,is_read AS read,category,created_at FROM app_notifications WHERE user_id=? AND created_at>=? AND created_at<? AND (?='' OR category=?) AND (?=FALSE OR is_read=FALSE) ORDER BY created_at DESC,id DESC",
      user,
      start,
      end,
      category,
      category,
      unread
    );
  }

  // Thực hiện thao tác unread trong phạm vi đóng gói nghiệp vụ tạo và đọc thông báo theo đúng tài khoản nhận.
  public Map<String, Object> unread(long user) {
    return Map.of("count", repository.unread(user));
  }

  // Thực hiện thao tác read trong phạm vi đóng gói nghiệp vụ tạo và đọc thông báo theo đúng tài khoản nhận.
  public void read(long user, long id) {
    if (repository.markRead(user, id) == 0) throw error(
      NOT_FOUND,
      "Không tìm thấy thông báo."
    );
  }
}
