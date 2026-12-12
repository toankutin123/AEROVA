package com.airline.repository.account;

import com.airline.entity.account.Account;
import java.time.OffsetDateTime;
import java.util.Optional;
import org.springframework.jdbc.core.*;
import org.springframework.stereotype.Repository;

/**
 * LỚP REPOSITORY / TRUY CẬP DATABASE: AccountRepository.
 *
 * <p>Truy cập dữ liệu tài khoản bằng JDBC; cô lập câu SQL khỏi lớp nghiệp vụ.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Repository đăng ký lớp truy cập dữ liệu; mọi câu SQL trong lớp này chỉ làm việc với database.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Repository
public class AccountRepository {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate jdbc;
  private static final RowMapper<Account> MAPPER = (rs, n) ->
    new Account(
      rs.getLong("id"),
      rs.getString("display_name"),
      rs.getString("email"),
      rs.getString("password_hash"),
      rs.getInt("session_version"),
      rs.getString("role"),
      rs.getBoolean("enabled"),
      rs.getString("phone"),
      rs.getObject("created_at", OffsetDateTime.class)
    );

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AccountRepository(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  // Thực hiện thao tác byEmail trong phạm vi truy cập dữ liệu tài khoản bằng JDBC; cô lập câu SQL khỏi lớp nghiệp vụ.
  public Optional<Account> byEmail(String email) {
    return jdbc
      .query("SELECT * FROM app_users WHERE email=?", MAPPER, email)
      .stream()
      .findFirst();
  }

  // Thực hiện thao tác byId trong phạm vi truy cập dữ liệu tài khoản bằng JDBC; cô lập câu SQL khỏi lớp nghiệp vụ.
  public Optional<Account> byId(long id) {
    return jdbc
      .query("SELECT * FROM app_users WHERE id=?", MAPPER, id)
      .stream()
      .findFirst();
  }

  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Account create(String name, String email, String hash) {
    jdbc.update(
      "INSERT INTO app_users(display_name,email,password_hash) VALUES(?,?,?)",
      name,
      email,
      hash
    );
    return byEmail(email).orElseThrow();
  }
}
