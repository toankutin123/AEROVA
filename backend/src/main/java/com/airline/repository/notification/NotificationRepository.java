package com.airline.repository.notification;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * LỚP REPOSITORY / TRUY CẬP DATABASE: NotificationRepository.
 *
 * <p>Truy cập dữ liệu thông báo: tạo, lấy danh sách, đếm và đánh dấu đã đọc.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Repository đăng ký lớp truy cập dữ liệu; mọi câu SQL trong lớp này chỉ làm việc với database.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Repository
public class NotificationRepository {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public NotificationRepository(JdbcTemplate db) {
    this.db = db;
  }

  // Tạo thông báo cho đúng tài khoản nhận.
  public void notify(
    long user,
    String category,
    String title,
    String message,
    String link
  ) {
    db.update(
      "INSERT INTO app_notifications(user_id,category,title,message,link) VALUES(?,?,?,?,?)",
      user,
      category,
      title,
      message,
      link
    );
  }

  // Thực hiện thao tác unread trong phạm vi truy cập dữ liệu thông báo: tạo, lấy danh sách, đếm và đánh dấu đã đọc.
  public long unread(long user) {
    return db.queryForObject(
      "SELECT COUNT(*) FROM app_notifications WHERE user_id=? AND is_read=FALSE",
      Long.class,
      user
    );
  }

  // Thực hiện thao tác markRead trong phạm vi truy cập dữ liệu thông báo: tạo, lấy danh sách, đếm và đánh dấu đã đọc.
  public int markRead(long user, long id) {
    return db.update(
      "UPDATE app_notifications SET is_read=TRUE WHERE id=? AND user_id=?",
      id,
      user
    );
  }
}
