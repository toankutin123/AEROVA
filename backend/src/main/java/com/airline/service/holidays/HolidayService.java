package com.airline.service.holidays;

import static org.springframework.http.HttpStatus.*;

import com.airline.dto.holidays.HolidayDtos.HolidayInput;
import com.airline.dto.holidays.HolidayDtos.SavePlanRequest;
import com.airline.service.common.CommerceSupport;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: HolidayService.
 *
 * <p>Quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class HolidayService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate jdbc;
  private final ObjectMapper json;
  private static final Set<String> IMAGES = Set.of(
    "/holidays/danang.jpg",
    "/holidays/danang-beach.jpg",
    "/holidays/phuquoc.jpg",
    "/holidays/phuquoc-beach.jpg",
    "/holidays/dalat.jpg",
    "/holidays/hanoi.svg",
    "/holidays/saigon.svg",
    "/holidays/hue.svg",
    "/holidays/nhatrang.svg",
    "/holidays/quynhon.svg",
    "/holidays/cantho.svg",
    "/holidays/vietnam/hanoi.jpg",
    "/holidays/vietnam/hue.jpg",
    "/holidays/vietnam/nhatrang.jpg",
    "/holidays/vietnam/saigon.jpg",
    "/holidays/vietnam/quynhon.jpg",
    "/holidays/vietnam/cantho.jpg",
    "/holidays/vietnam/halong.jpg",
    "/holidays/vietnam/hoian.jpg",
    "/holidays/vietnam/ninhbinh.jpg",
    "/holidays/vietnam/sapa.jpg",
    "/holidays/vietnam/phongnha.jpg"
  );

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public HolidayService(JdbcTemplate j, ObjectMapper o) {
    jdbc = j;
    json = o;
  }

  // Thực hiện thao tác encode trong phạm vi quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ.
  public String encode(Object value) {
    try {
      return json.writeValueAsString(value);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  // Thực hiện thao tác decode trong phạm vi quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ.
  public Map<String, Object> decode(String value) {
    try {
      return json.readValue(value, new TypeReference<Map<String, Object>>() {});
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  // Lấy danh sách trong phạm vi quyền của người gọi.
  public List<Map<String, Object>> list(boolean admin) {
    var stats = packageStats();
    return jdbc.query(
      "SELECT * FROM holiday_packages" +
        (admin ? "" : " WHERE enabled=TRUE") +
        " ORDER BY id",
      (rs, n) -> {
        var p = decode(rs.getString("payload"));
        p.put("id", rs.getString("id"));
        p.put("enabled", rs.getBoolean("enabled"));
        p.put("version", rs.getInt("version"));
        p.put("social", stats.getOrDefault(rs.getString("id"), Map.of(
          "rating", 0.0, "reviewCount", 0, "travelers", 0)));
        return p;
      }
    );
  }

  // Chỉ đếm khách có đơn thanh toán thành công, không hoàn tiền và đã kết thúc kỳ nghỉ.
  // Số người lấy từ snapshot của từng đơn để việc sửa combo không làm đổi thống kê cũ.
  private Map<String, Map<String, Object>> packageStats() {
    var stats = new HashMap<String, Map<String, Object>>();
    jdbc.query("""
      SELECT o.package_id,CAST(o.snapshot AS VARCHAR(100000)) AS snapshot
      FROM holiday_orders o JOIN holiday_payments p ON p.holiday_order_id=o.id
      WHERE o.status='CONFIRMED' AND p.status='SUCCEEDED' AND p.refunded_at IS NULL
      """, rs -> {
      var snapshot = decode(rs.getString("snapshot"));
      var end = snapshot.get("returnDate");
      if (end == null || !LocalDate.parse(end.toString()).isBefore(CommerceSupport.today())) return;
      var config = snapshot.get("config") instanceof Map<?, ?> c ? c : Map.of();
      var adults = config.get("adults") instanceof Number n ? n.intValue() : 0;
      var packageId = rs.getString("package_id");
      var row = stats.computeIfAbsent(packageId, k -> new HashMap<>());
      row.put("travelers", ((Number) row.getOrDefault("travelers", 0)).intValue() + adults);
    });
    jdbc.query("""
      SELECT o.package_id,COUNT(*) AS review_count,AVG(r.rating) AS rating
      FROM holiday_reviews r JOIN holiday_orders o ON o.id=r.order_id
      WHERE o.status='CONFIRMED'
      GROUP BY o.package_id
      """, rs -> {
      var row = stats.computeIfAbsent(rs.getString("package_id"), k -> new HashMap<>());
      row.put("reviewCount", rs.getInt("review_count"));
      row.put("rating", Math.round(rs.getDouble("rating") * 10) / 10.0);
    });
    for (var row : stats.values()) {
      row.putIfAbsent("reviewCount", 0);
      row.putIfAbsent("rating", 0.0);
      row.putIfAbsent("travelers", 0);
    }
    return stats;
  }

  // Nhận xét công khai ẩn danh: không đưa thông tin liên hệ hoặc mã đơn của khách ra danh mục.
  public List<Map<String, Object>> publicReviews(String id) {
    get(id, false);
    return jdbc.query("""
      SELECT r.rating,r.stay_rating,r.comment,r.created_at
      FROM holiday_reviews r JOIN holiday_orders o ON o.id=r.order_id
      WHERE o.package_id=? AND o.status='CONFIRMED'
      ORDER BY r.created_at DESC,r.id DESC LIMIT 8
      """, (rs, n) -> Map.<String, Object>of(
        "rating", rs.getInt("rating"), "stayRating", rs.getInt("stay_rating"),
        "comment", rs.getString("comment"), "createdAt", rs.getTimestamp("created_at").toInstant().toString()), id);
  }

  // Lấy một bản ghi và báo lỗi nếu không tồn tại hoặc không được phép xem.
  public Map<String, Object> get(String id, boolean admin) {
    return list(admin)
      .stream()
      .filter(p -> id.equals(p.get("id")))
      .findFirst()
      .orElseThrow(() ->
        new ResponseStatusException(
          NOT_FOUND,
          "Combo không tồn tại hoặc đã ngừng hiển thị."
        )
      );
  }

  // Kiểm tra và lưu dữ liệu; tùy lớp có thể dùng version để ngăn ghi đè từ tab cũ.
  public Map<String, Object> save(HolidayInput input, boolean create) {
    if (
      !input.flights().keySet().equals(Set.of("HAN", "SGN")) ||
      input.itinerary().size() != input.nights() + 1 ||
      !IMAGES.contains(input.image()) ||
      !IMAGES.containsAll(input.gallery())
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Kiểm tra ảnh, giá hai nơi khởi hành và lịch trình đủ số ngày."
    );
    if (
      input.discount() >=
      Collections.min(input.flights().values()) +
        input.roomRate() * input.nights()
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Mức giảm phải nhỏ hơn giá gói thấp nhất (1 khách, 1 phòng)."
    );
    var p = json.convertValue(
      input,
      new TypeReference<Map<String, Object>>() {}
    );
    p.put("short", p.remove("shortText"));
    p.remove("enabled");
    p.remove("version");
    if (create) {
      if (
        jdbc.queryForObject(
          "SELECT COUNT(*) FROM holiday_packages WHERE id=?",
          Integer.class,
          input.id()
        ) > 0
      ) throw new ResponseStatusException(CONFLICT, "Mã combo đã tồn tại.");
      jdbc.update(
        "INSERT INTO holiday_packages(id,payload,enabled) VALUES(?,?,?)",
        input.id(),
        encode(p),
        input.enabled()
      );
    } else if (
      jdbc.update(
        "UPDATE holiday_packages SET payload=?,enabled=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND version=?",
        encode(p),
        input.enabled(),
        input.id(),
        input.version()
      ) == 0
    ) throw new ResponseStatusException(
      CONFLICT,
      "Combo đã được cập nhật ở nơi khác. Hãy tải lại trước khi sửa."
    );
    return get(input.id(), true);
  }

  // Thực hiện thao tác plans trong phạm vi quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ.
  public List<Map<String, Object>> plans(long userId) {
    return jdbc.query(
      "SELECT s.*, h.enabled FROM saved_plans s JOIN holiday_packages h ON s.package_id=h.id WHERE user_id=? ORDER BY saved_at DESC",
      (rs, n) -> {
        var p = decode(rs.getString("payload"));
        p.put("id", rs.getLong("id"));
        p.put("available", rs.getBoolean("enabled"));
        p.put("savedAt", rs.getString("saved_at"));
        return p;
      },
      userId
    );
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác savePlan trong phạm vi quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ.
  public Map<String, Object> savePlan(long userId, SavePlanRequest request) {
    var plan = priceSnapshot(request);
    if (
      jdbc.update(
        "UPDATE saved_plans SET payload=?,saved_at=CURRENT_TIMESTAMP WHERE user_id=? AND package_id=?",
        encode(plan),
        userId,
        request.packageId()
      ) == 0
    ) jdbc.update(
      "INSERT INTO saved_plans(user_id,package_id,payload,saved_at) VALUES(?,?,?,CURRENT_TIMESTAMP)",
      userId,
      request.packageId(),
      encode(plan)
    );
    return plans(userId)
      .stream()
      .filter(v -> v.get("packageId").equals(request.packageId()))
      .findFirst()
      .orElseThrow();
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Tính giá tại thời điểm đặt và tạo snapshot để thay đổi giá sau này không sửa đơn cũ.
  public Map<String, Object> priceSnapshot(SavePlanRequest request) {
    // Lock package while taking its price snapshot so a concurrent admin update cannot split it.
    jdbc.queryForList(
      "SELECT id FROM holiday_packages WHERE id=? FOR UPDATE",
      request.packageId()
    );
    var p = get(request.packageId(), false);
    var c = request.config();
    if (c.origin().equals(p.get("airport"))) throw new ResponseStatusException(
      BAD_REQUEST,
      "Nơi khởi hành phải khác điểm đến."
    );
    LocalDate date;
    try {
      date = LocalDate.parse(c.date());
    } catch (Exception e) {
      throw new ResponseStatusException(
        BAD_REQUEST,
        "Ngày khởi hành không hợp lệ."
      );
    }
    var today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    if (
      date.isBefore(today) ||
      date.isAfter(today.plusDays(180)) ||
      c.rooms() * 2 < c.adults() ||
      c.rooms() > c.adults()
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Kiểm tra ngày (trong 180 ngày) và số phòng (tối đa 2 người/phòng)."
    );
    var fares = (Map<?, ?>) p.get("flights");
    long fare = ((Number) fares.get(c.origin())).longValue();
    long surcharge =
      date.getDayOfWeek() == DayOfWeek.FRIDAY ||
      date.getDayOfWeek() == DayOfWeek.SATURDAY
        ? 250000
        : 0;
    long flights = (fare + surcharge) * c.adults();
    long nights = ((Number) p.get("nights")).longValue();
    long stay =
      (((Number) p.get("roomRate")).longValue() +
        (c.room().equals("premium")
          ? ((Number) p.get("roomUpgrade")).longValue()
          : 0)) *
      nights *
      c.rooms();
    long transfer = c.transfer()
      ? ((Number) p.get("transfer")).longValue() * ((c.adults() + 2) / 3)
      : 0;
    long discount = ((Number) p.get("discount")).longValue();
    var plan = new LinkedHashMap<String, Object>();
    plan.put("packageId", p.get("id"));
    plan.put("city", p.get("city"));
    plan.put("image", p.get("image"));
    plan.put("stay", p.get("stay"));
    plan.put("nights", nights);
    plan.put("config", c);
    plan.put("total", flights + stay + transfer - discount);
    plan.put("flights", flights);
    plan.put("stayTotal", stay);
    plan.put("transferTotal", transfer);
    plan.put("discount", discount);
    plan.put("packageVersion", p.get("version"));
    // The package row is already locked above. This upsert works on both
    // PostgreSQL and the H2 demo/test database, without a dialect-specific MERGE.
    plan.put("title", p.get("title"));
    plan.put("airport", p.get("airport"));
    plan.put("itinerary", p.get("itinerary"));
    plan.put("returnDate", date.plusDays(nights).toString());
    return plan;
  }

  // Thực hiện thao tác deletePlan trong phạm vi quản lý danh mục combo, tính giá từ cấu hình hiện tại và lưu kế hoạch kỳ nghỉ.
  public void deletePlan(long userId, long id) {
    if (
      jdbc.update(
        "DELETE FROM saved_plans WHERE id=? AND user_id=?",
        id,
        userId
      ) == 0
    ) throw new ResponseStatusException(
      NOT_FOUND,
      "Không tìm thấy kế hoạch của bạn."
    );
  }
}
