package com.airline.repository.common;

import static org.springframework.http.HttpStatus.*;

import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * LỚP REPOSITORY / TRUY CẬP DATABASE: SqlQueryRepository.
 *
 * <p>Thực thi truy vấn dùng chung và chuẩn hóa tên cột SQL thành camelCase cho API.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Repository đăng ký lớp truy cập dữ liệu; mọi câu SQL trong lớp này chỉ làm việc với database.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Repository
public class SqlQueryRepository {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public SqlQueryRepository(JdbcTemplate db) {
    this.db = db;
  }

  // Normalize SQL labels in one place; clients receive predictable camelCase fields.
  // Thực hiện thao tác rows trong phạm vi thực thi truy vấn dùng chung và chuẩn hóa tên cột SQL thành camelCase cho API.
  public List<Map<String, Object>> rows(String sql, Object... args) {
    return db.query(
      sql,
      (rs, n) -> {
        var result = new LinkedHashMap<String, Object>();
        var meta = rs.getMetaData();
        for (int i = 1; i <= meta.getColumnCount(); i++) {
          String[] parts = meta
            .getColumnLabel(i)
            .toLowerCase(Locale.ROOT)
            .split("_");
          String key = parts[0];
          for (int j = 1; j < parts.length; j++) key +=
            Character.toUpperCase(parts[j].charAt(0)) + parts[j].substring(1);
          Object value = rs.getObject(i);
          // JDBC Date cũ chứa epoch có thể lệch một ngày khi múi giờ JVM khác database.
          // Đọc SQL DATE bằng LocalDate để giữ nguyên ngày lịch của truy vấn thống kê.
          if (value instanceof java.sql.Date) value = rs.getObject(i, LocalDate.class);
          if (value instanceof java.sql.Time) value = rs.getObject(i, LocalTime.class);
          // PostgreSQL JDBC returns TIMESTAMPTZ as java.sql.Timestamp. Its
          // toString() has no offset and cannot be parsed by OffsetDateTime.
          if (value instanceof java.sql.Timestamp ts) value = ts
            .toInstant()
            .atOffset(ZoneOffset.UTC);
          result.put(
            key,
            value instanceof java.time.temporal.TemporalAccessor ||
              value instanceof java.util.Date
              ? value.toString()
              : value
          );
        }
        return result;
      },
      args
    );
  }
}
