package com.airline.service.driver;

import static org.springframework.http.HttpStatus.*;

import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: DriverInsightsService.
 *
 * <p>Tính doanh thu, số chuyến và điểm đánh giá cho dashboard tài xế.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class DriverInsightsService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final CommerceSupport data;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public DriverInsightsService(JdbcTemplate db, CommerceSupport data) {
    this.db = db;
    this.data = data;
  }

  // Thực hiện thao tác log trong phạm vi tính doanh thu, số chuyến và điểm đánh giá cho dashboard tài xế.
  public static void log(
    JdbcTemplate db,
    long driver,
    Long trip,
    String type,
    String message
  ) {
    db.update(
      "INSERT INTO driver_activity(driver_id,transfer_id,event_type,message) VALUES(?,?,?,?)",
      driver,
      trip,
      type,
      message.substring(0, Math.min(message.length(), 500))
    );
  }

  // Thực hiện thao tác stats trong phạm vi tính doanh thu, số chuyến và điểm đánh giá cho dashboard tài xế.
  public static Map<String, Object> stats(JdbcTemplate db, long driver) {
    var m = new LinkedHashMap<String, Object>();
    m.put(
      "acceptedTrips",
      db.queryForObject(
        "SELECT COUNT(DISTINCT transfer_id) FROM driver_activity WHERE driver_id=? AND event_type='ACCEPTED'",
        Long.class,
        driver
      )
    );
    m.put(
      "completedTrips",
      db.queryForObject(
        "SELECT COUNT(*) FROM transfer_requests WHERE driver_id=? AND status='COMPLETED'",
        Long.class,
        driver
      )
    );
    m.put(
      "reviewCount",
      db.queryForObject(
        "SELECT COUNT(*) FROM trip_reviews WHERE driver_id=?",
        Long.class,
        driver
      )
    );
    m.put(
      "driverRating",
      db.queryForObject(
        "SELECT AVG(CAST(driver_rating AS DOUBLE PRECISION)) FROM trip_reviews WHERE driver_id=?",
        Double.class,
        driver
      )
    );
    m.put(
      "qualityRating",
      db.queryForObject(
        "SELECT AVG(CAST(quality_rating AS DOUBLE PRECISION)) FROM trip_reviews WHERE driver_id=?",
        Double.class,
        driver
      )
    );
    return m;
  }

  private long count(String sql, Object... args) {
    return db.queryForObject(sql, Long.class, args);
  }

  // Thực hiện thao tác monthly trong phạm vi tính doanh thu, số chuyến và điểm đánh giá cho dashboard tài xế.
  public Object monthly(long driver, String month) {
    if (
      count("SELECT COUNT(*) FROM driver_profiles WHERE user_id=?", driver) == 0
    ) throw new ResponseStatusException(
      FORBIDDEN,
      "Bạn cần có hồ sơ tài xế để xem trang này."
    );
    YearMonth ym;
    try {
      ym =
        month == null
          ? YearMonth.now(CommerceSupport.ZONE)
          : YearMonth.parse(month);
      if (
        ym.getYear() < 2000 || ym.getYear() > 2200
      ) throw new IllegalArgumentException();
    } catch (Exception e) {
      throw new ResponseStatusException(
        BAD_REQUEST,
        "Tháng phải có định dạng YYYY-MM, năm 2000–2200."
      );
    }
    var start = ym
      .atDay(1)
      .atStartOfDay(CommerceSupport.ZONE)
      .toOffsetDateTime();
    var end = ym
      .plusMonths(1)
      .atDay(1)
      .atStartOfDay(CommerceSupport.ZONE)
      .toOffsetDateTime();
    var payments = data.rows(
      "SELECT p.id,p.transfer_id,p.amount,p.method,p.reference,p.paid_at,t.pickup_date,t.airport FROM payments p JOIN transfer_requests t ON t.id=p.transfer_id WHERE t.driver_id=? AND p.status='SUCCEEDED' AND p.paid_at>=? AND p.paid_at<? ORDER BY p.paid_at DESC",
      driver,
      start,
      end
    );
    long revenue = payments
      .stream()
      .mapToLong(p -> ((Number) p.get("amount")).longValue())
      .sum();
    var previousStart = ym
      .minusMonths(1)
      .atDay(1)
      .atStartOfDay(CommerceSupport.ZONE)
      .toOffsetDateTime();
    long previous = count(
      "SELECT COALESCE(SUM(p.amount),0) FROM payments p JOIN transfer_requests t ON t.id=p.transfer_id WHERE t.driver_id=? AND p.status='SUCCEEDED' AND p.paid_at>=? AND p.paid_at<?",
      driver,
      previousStart,
      start
    );
    var result = new LinkedHashMap<String, Object>();
    result.put("month", ym.toString());
    result.put("lifetime", stats(db, driver));
    result.put("revenue", revenue);
    result.put("previousRevenue", previous);
    result.put(
      "growth",
      previous == 0
        ? null
        : Math.round(((revenue - previous) * 10000.0) / previous) / 100.0
    );
    result.put("paidTrips", payments.size());
    result.put(
      "acceptedTrips",
      count(
        "SELECT COUNT(DISTINCT transfer_id) FROM driver_activity WHERE driver_id=? AND event_type='ACCEPTED' AND created_at>=? AND created_at<?",
        driver,
        start,
        end
      )
    );
    result.put(
      "completedTrips",
      count(
        "SELECT COUNT(DISTINCT transfer_id) FROM driver_activity WHERE driver_id=? AND event_type='COMPLETED' AND created_at>=? AND created_at<?",
        driver,
        start,
        end
      )
    );
    result.put(
      "releasedTrips",
      count(
        "SELECT COUNT(DISTINCT transfer_id) FROM driver_activity WHERE driver_id=? AND event_type IN ('RELEASED','CANCELLED') AND created_at>=? AND created_at<?",
        driver,
        start,
        end
      )
    );
    result.put(
      "unpaidAmount",
      count(
        "SELECT COALESCE(SUM(t.price),0) FROM transfer_requests t LEFT JOIN payments p ON p.transfer_id=t.id WHERE t.driver_id=? AND t.status='COMPLETED' AND p.id IS NULL AND t.updated_at>=? AND t.updated_at<?",
        driver,
        start,
        end
      )
    );
    result.put("payments", payments);
    result.put(
      "reviews",
      data.rows(
        "SELECT r.id,r.transfer_id,r.driver_rating,r.quality_rating,r.comment,r.created_at,u.display_name AS customer_name,t.airport FROM trip_reviews r JOIN app_users u ON u.id=r.customer_id JOIN transfer_requests t ON t.id=r.transfer_id WHERE r.driver_id=? AND r.created_at>=? AND r.created_at<? ORDER BY r.created_at DESC",
        driver,
        start,
        end
      )
    );
    // Lời khen/góp ý đã được admin duyệt; tài xế thấy lại trong tháng tương ứng.
    result.put(
      "reviewActions",
      data.rows(
        "SELECT id,action_type,note,review_count,average_rating,created_at FROM driver_review_actions WHERE driver_id=? AND created_at>=? AND created_at<? ORDER BY created_at DESC,id DESC",
        driver,
        start,
        end
      )
    );
    result.put(
      "activities",
      data.rows(
        "SELECT id,transfer_id,event_type,message,created_at FROM driver_activity WHERE driver_id=? AND created_at>=? AND created_at<? ORDER BY created_at DESC,id DESC",
        driver,
        start,
        end
      )
    );
    var daily = new ArrayList<Map<String, Object>>();
    for (int d = 1; d <= ym.lengthOfMonth(); d++) {
      var day = ym.atDay(d);
      long amount = payments
        .stream()
        .filter(p ->
          OffsetDateTime.parse(p.get("paidAt").toString())
            .atZoneSameInstant(CommerceSupport.ZONE)
            .toLocalDate()
            .equals(day)
        )
        .mapToLong(p -> ((Number) p.get("amount")).longValue())
        .sum();
      daily.add(Map.of("date", day.toString(), "revenue", amount));
    }
    result.put("daily", daily);
    return result;
  }
}
