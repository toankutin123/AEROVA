package com.airline.config.seed;

import com.airline.dto.holidays.HolidayDtos.PlanConfig;
import com.airline.dto.holidays.HolidayOrderDtos.Create;
import com.airline.dto.holidays.HolidayOrderDtos.Pay;
import com.airline.dto.holidays.HolidayOrderDtos.HolidayReview;
import com.airline.service.common.CommerceSupport;
import com.airline.service.holidays.HolidayOrderService;
import com.airline.service.holidays.HolidayService;
import com.airline.service.holidays.HolidayReviewService;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/** Real persisted demo orders, never precomputed dashboard numbers. Called inside DemoData's transaction. */
/**
 * LỚP CẤU HÌNH: AnalyticsDemoData.
 *
 * <p>Tạo dữ liệu thống kê mẫu theo ngày để kiểm tra biểu đồ doanh thu và số đơn.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Spring quản lý cấu hình này; các annotation quyết định khi nào bean hoặc tác vụ nền được bật.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Component
public class AnalyticsDemoData {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final HolidayOrderService holidays;
  private final HolidayService catalog;
  private final HolidayReviewService reviews;
  private final boolean demoPayments;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public AnalyticsDemoData(
    JdbcTemplate db,
    HolidayOrderService holidays,
    HolidayService catalog,
    HolidayReviewService reviews,
    @Value("${app.demo-payments:false}") boolean demoPayments
  ) {
    this.db = db;
    this.holidays = holidays;
    this.catalog = catalog;
    this.reviews = reviews;
    this.demoPayments = demoPayments;
  }

  // Thực hiện thao tác seed trong phạm vi tạo dữ liệu thống kê mẫu theo ngày để kiểm tra biểu đồ doanh thu và số đơn.
  public void seed() {
    if (
      !demoPayments ||
      db.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='analytics-db-seeded-v1'",
        Integer.class
      ) > 0
    ) return;
    // Respect an administrator who has removed/hidden the sample package.
    if (
      db.queryForObject(
        "SELECT COUNT(*) FROM holiday_packages WHERE id='danang' AND enabled=TRUE",
        Integer.class
      ) == 0
    ) return;
    long user = db.queryForObject(
      "SELECT id FROM app_users WHERE email='user@aerova.demo'",
      Long.class
    );
    var today = CommerceSupport.today();
    for (int i = 0; i < 12; i++) {
      String key = "analytics-holiday-v1-" + i;
      // Build the complete price snapshot and event trail through the normal business service.
      var created = (Map<?, ?>) holidays.create(
        user,
        new Create(
          "danang",
          new PlanConfig(
            "HAN",
            today.plusDays(14 + i).toString(),
            2,
            1,
            "standard",
            false
          ),
          key,
          "Khách dữ liệu mẫu",
          "user@aerova.demo",
          "0901234567"
        )
      );
      long id = ((Number) created.get("id")).longValue();
      boolean paid = i % 4 != 3;
      boolean refunded = i % 4 == 2;
      if (paid) holidays.pay(user, id, new Pay("DEMO_BANK", "SUCCESS"));
      if (refunded || !paid) holidays.cancel(user, id);
      var at = today
        .minusDays(1 + i * 7)
        .atTime(9, 0)
        .atZone(CommerceSupport.ZONE)
        .toOffsetDateTime();
      db.update(
        "UPDATE holiday_orders SET created_at=?,updated_at=?,expires_at=? WHERE id=?",
        at,
        refunded ? at.plusDays(1) : at.plusMinutes(5),
        at.plusMinutes(30),
        id
      );
      db.update(
        "UPDATE holiday_payments SET paid_at=?,refunded_at=? WHERE holiday_order_id=?",
        at.plusMinutes(2),
        refunded ? at.plusDays(1) : null,
        id
      );
      db.update(
        "UPDATE holiday_order_events SET created_at=CASE WHEN event_type='CREATED' THEN ? WHEN event_type='REFUNDED' THEN ? ELSE ? END WHERE order_id=?",
        at,
        at.plusDays(1),
        at.plusMinutes(2),
        id
      );
    }
    db.update(
      "INSERT INTO app_settings(setting_key,setting_value) VALUES('analytics-db-seeded-v1',?)",
      today.toString()
    );
  }

  // Một combo đã dùng thật trong dữ liệu demo để khách thử đánh giá mà không mở khóa vé tương lai.
  @SuppressWarnings("unchecked")
  public void seedCompletedHoliday() {
    if (!demoPayments || db.queryForObject(
      "SELECT COUNT(*) FROM app_settings WHERE setting_key='completed-holiday-demo-v1'", Integer.class) > 0) return;
    if (db.queryForObject("SELECT COUNT(*) FROM holiday_packages WHERE id='danang' AND enabled=TRUE", Integer.class) == 0) return;
    long user = db.queryForObject("SELECT id FROM app_users WHERE email='user@aerova.demo'", Long.class);
    var today = CommerceSupport.today();
    var created = (Map<String, Object>) holidays.create(user, new Create(
      "danang", new PlanConfig("HAN", today.plusDays(20).toString(), 2, 1, "standard", false),
      "completed-holiday-demo-v1", "Khách dữ liệu mẫu", "user@aerova.demo", "0901234567"));
    long id = ((Number) created.get("id")).longValue();
    holidays.pay(user, id, new Pay("DEMO_BANK", "SUCCESS"));
    var snapshot = new LinkedHashMap<>((Map<String, Object>) created.get("snapshot"));
    var config = new LinkedHashMap<>((Map<String, Object>) snapshot.get("config"));
    var departure = today.minusDays(12);
    config.put("date", departure.toString());
    snapshot.put("config", config);
    snapshot.put("returnDate", departure.plusDays(((Number) snapshot.get("nights")).longValue()).toString());
    var paidAt = departure.minusDays(8).atTime(10, 0).atZone(CommerceSupport.ZONE).toOffsetDateTime();
    db.update("UPDATE holiday_orders SET snapshot=?,departure_date=?,created_at=?,updated_at=?,expires_at=? WHERE id=?",
      catalog.encode(snapshot), departure, paidAt.minusMinutes(2), paidAt, paidAt.plusMinutes(30), id);
    db.update("UPDATE holiday_payments SET paid_at=? WHERE holiday_order_id=?", paidAt, id);
    db.update("UPDATE holiday_order_events SET created_at=CASE WHEN event_type='CREATED' THEN ? ELSE ? END WHERE order_id=?",
      paidAt.minusMinutes(2), paidAt, id);
    db.update("INSERT INTO app_settings(setting_key,setting_value) VALUES('completed-holiday-demo-v1',?)", today.toString());
  }

  // Bốn nhận xét minh họa đến từ bốn đơn đã đi/đã thanh toán của tài khoản demo khác.
  // Đơn Đà Nẵng của user@aerova.demo ở trên vẫn để trống cho khách thử tự đánh giá.
  @SuppressWarnings("unchecked")
  public void seedHolidaySocialProof() {
    if (!demoPayments || db.queryForObject(
      "SELECT COUNT(*) FROM app_settings WHERE setting_key='holiday-social-demo-v1'", Integer.class) > 0) return;
    long user = db.queryForObject("SELECT id FROM app_users WHERE email='anh@aerova.demo'", Long.class);
    var today = CommerceSupport.today();
    var examples = Map.of(
      "danang", "Lịch trình thoải mái, thích buổi chiều dạo biển.",
      "phuquoc", "Biển đẹp, thời gian nghỉ vừa đủ cho cả nhà.",
      "dalat", "Không khí dễ chịu và lịch trình rất nhẹ nhàng.",
      "quynhon", "Một chuyến đi yên bình, đáng để thử thêm lần nữa."
    );
    for (var packageId : List.of("danang", "phuquoc", "dalat", "quynhon")) {
      if (db.queryForObject("SELECT COUNT(*) FROM holiday_packages WHERE id=? AND enabled=TRUE",
        Integer.class, packageId) == 0) continue;
      var pkg = catalog.get(packageId, false);
      String origin = "HAN".equals(pkg.get("airport")) ? "SGN" : "HAN";
      var created = (Map<String, Object>) holidays.create(user, new Create(
        packageId, new PlanConfig(origin, today.plusDays(20).toString(), 2, 1, "standard", false),
        "holiday-social-demo-v1-" + packageId, "Khách demo", "anh@aerova.demo", "0901234567"));
      long id = ((Number) created.get("id")).longValue();
      holidays.pay(user, id, new Pay("DEMO_BANK", "SUCCESS"));
      var snapshot = new LinkedHashMap<>((Map<String, Object>) created.get("snapshot"));
      var config = new LinkedHashMap<>((Map<String, Object>) snapshot.get("config"));
      var departure = today.minusDays(15);
      config.put("date", departure.toString());
      snapshot.put("config", config);
      snapshot.put("returnDate", departure.plusDays(((Number) snapshot.get("nights")).longValue()).toString());
      var paidAt = departure.minusDays(5).atTime(10, 0).atZone(CommerceSupport.ZONE).toOffsetDateTime();
      db.update("UPDATE holiday_orders SET snapshot=?,departure_date=?,created_at=?,updated_at=?,expires_at=? WHERE id=?",
        catalog.encode(snapshot), departure, paidAt.minusMinutes(2), paidAt, paidAt.plusMinutes(30), id);
      db.update("UPDATE holiday_payments SET paid_at=? WHERE holiday_order_id=?", paidAt, id);
      reviews.review(user, id, new HolidayReview(5, 5, examples.get(packageId)));
    }
    db.update("INSERT INTO app_settings(setting_key,setting_value) VALUES('holiday-social-demo-v1',?)", today.toString());
  }
}
