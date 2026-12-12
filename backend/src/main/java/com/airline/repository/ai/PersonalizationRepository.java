package com.airline.repository.ai;

import com.airline.dto.ai.AiDtos.Preferences;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/**
 * LỚP REPOSITORY / TRUY CẬP DATABASE: PersonalizationRepository.
 *
 * <p>Truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Repository đăng ký lớp truy cập dữ liệu; mọi câu SQL trong lớp này chỉ làm việc với database.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Repository
public class PersonalizationRepository {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final ObjectMapper json;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public PersonalizationRepository(JdbcTemplate db, ObjectMapper json) {
    this.db = db;
    this.json = json;
  }

  // Thực hiện thao tác lock trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public void lock(long user) {
    db.queryForList("SELECT id FROM app_users WHERE id=? FOR UPDATE", user);
  }

  // Lấy một bản ghi và báo lỗi nếu không tồn tại hoặc không được phép xem.
  public Preferences get(long user) {
    return db
      .query(
        "SELECT payload FROM user_travel_preferences WHERE user_id=?",
        (rs, n) -> {
          try {
            return json.readValue(rs.getString(1), Preferences.class);
          } catch (Exception e) {
            throw new IllegalStateException("Invalid preference data", e);
          }
        },
        user
      )
      .stream()
      .findFirst()
      .orElse(
        new Preferences(true, false, "", 0, List.of(), "ANY", "ANY", false, 0)
      );
  }

  // Kiểm tra và lưu dữ liệu; tùy lớp có thể dùng version để ngăn ghi đè từ tab cũ.
  public void save(long user, Preferences p) {
    String value;
    try {
      value = json.writeValueAsString(p);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    if (
      db.update(
        "UPDATE user_travel_preferences SET payload=?,version=?,updated_at=CURRENT_TIMESTAMP WHERE user_id=?",
        value,
        p.version(),
        user
      ) == 0
    ) db.update(
      "INSERT INTO user_travel_preferences(user_id,payload,version) VALUES(?,?,?)",
      user,
      value,
      p.version()
    );
  }

  // Thực hiện thao tác signals trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public List<Map<String, Object>> signals(long user) {
    return db.queryForList(
      "SELECT package_id,liked,hidden FROM user_recommendation_events WHERE user_id=?",
      user
    );
  }

  // Thực hiện thao tác signal trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public void signal(long user, String id, boolean liked, boolean hidden) {
    if (
      db.update(
        "UPDATE user_recommendation_events SET liked=?,hidden=?,updated_at=CURRENT_TIMESTAMP WHERE user_id=? AND package_id=?",
        liked,
        hidden,
        user,
        id
      ) == 0
    ) db.update(
      "INSERT INTO user_recommendation_events(user_id,package_id,liked,hidden) VALUES(?,?,?,?)",
      user,
      id,
      liked,
      hidden
    );
  }

  // Thực hiện thao tác clearLikes trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public void clearLikes(long user) {
    db.update(
      "DELETE FROM user_recommendation_events WHERE user_id=? AND hidden=FALSE",
      user
    );
    db.update(
      "UPDATE user_recommendation_events SET liked=FALSE WHERE user_id=?",
      user
    );
  }

  // Thực hiện thao tác clearSignals trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public void clearSignals(long user) {
    db.update("DELETE FROM user_recommendation_events WHERE user_id=?", user);
  }

  // Thực hiện thao tác clearDrafts trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public void clearDrafts(long user) {
    db.update("DELETE FROM ai_memory_proposals WHERE user_id=?", user);
  }

  // Tạo bản nháp thay đổi để người dùng xem trước; chưa ghi vào sở thích chính.
  public String propose(long user, Preferences p) {
    clearDrafts(user);
    String id = UUID.randomUUID().toString();
    try {
      db.update(
        "INSERT INTO ai_memory_proposals(id,user_id,payload,base_version,expires_at) VALUES(?,?,?,?,?)",
        id,
        user,
        json.writeValueAsString(p),
        p.version(),
        java.time.OffsetDateTime.now().plusMinutes(30)
      );
    } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
      throw new IllegalStateException(e);
    }
    return id;
  }

  // Thực hiện thao tác draft trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public Preferences draft(long user, String id) {
    return db
      .query(
        "SELECT payload FROM ai_memory_proposals WHERE id=? AND user_id=? AND expires_at>CURRENT_TIMESTAMP",
        (rs, n) -> {
          try {
            return json.readValue(rs.getString(1), Preferences.class);
          } catch (Exception e) {
            throw new IllegalStateException(e);
          }
        },
        id,
        user
      )
      .stream()
      .findFirst()
      .orElseThrow(() ->
        new org.springframework.web.server.ResponseStatusException(
          org.springframework.http.HttpStatus.NOT_FOUND,
          "Đề xuất đã hết hạn hoặc không thuộc tài khoản này."
        )
      );
  }

  // Thực hiện thao tác consume trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public void consume(long user, String id) {
    db.update(
      "DELETE FROM ai_memory_proposals WHERE id=? AND user_id=?",
      id,
      user
    );
  }

  // Thực hiện thao tác countUsage trong phạm vi truy cập dữ liệu sở thích, phản hồi gợi ý, đề xuất chờ xác nhận và quota AI theo tài khoản.
  public boolean countUsage(long user, int maximum) {
    var day = java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
    db.update("DELETE FROM ai_daily_usage WHERE usage_day<?", day.minusDays(7));
    var count = db.queryForList(
      "SELECT requests FROM ai_daily_usage WHERE user_id=? AND usage_day=?",
      user,
      day
    );
    if (count.isEmpty()) {
      db.update(
        "INSERT INTO ai_daily_usage(user_id,usage_day,requests) VALUES(?,?,1)",
        user,
        day
      );
      return true;
    }
    return (
      db.update(
        "UPDATE ai_daily_usage SET requests=requests+1 WHERE user_id=? AND usage_day=? AND requests<?",
        user,
        day,
        maximum
      ) == 1
    );
  }
}
