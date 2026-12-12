package com.airline.service.analytics;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * LỚP SERVICE / NGHIỆP VỤ: AnalyticsService.
 *
 * <p>Tổng hợp doanh thu, hoàn tiền, người dùng, đơn hàng, điểm đến và đánh giá theo khoảng ngày.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class AnalyticsService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;
  private final JdbcTemplate db;

  // A financial event has one service, one amount and its actual posting time.
  // Keep original receipts even after a later refund; never move revenue to the refund date.
  private static final String LEDGER = """
  SELECT CASE WHEN booking_id IS NOT NULL THEN 'FLIGHT' ELSE 'TRANSFER' END AS service,
    amount AS gross, CAST(0 AS BIGINT) AS refund, paid_at AS occurred_at
  FROM payments WHERE status='SUCCEEDED'
  UNION ALL
  SELECT CASE WHEN p.booking_id IS NOT NULL THEN 'FLIGHT' ELSE 'TRANSFER' END,
    CAST(0 AS BIGINT), r.amount, r.refunded_at
  FROM payment_refunds r JOIN payments p ON p.id=r.payment_id WHERE p.status='SUCCEEDED'
  UNION ALL
  SELECT 'HOLIDAY', amount, CAST(0 AS BIGINT), paid_at FROM holiday_payments WHERE status='SUCCEEDED'
  UNION ALL
  SELECT 'HOLIDAY', CAST(0 AS BIGINT), amount, refunded_at
  FROM holiday_payments WHERE status='SUCCEEDED' AND refunded_at IS NOT NULL
  """;
  // V2 children are flight legs, not additional customer orders.
  private static final String ORDERS = """
  SELECT 'FLIGHT' AS service, status, created_at FROM booking_orders
  UNION ALL SELECT 'FLIGHT', status, created_at FROM flight_bookings WHERE order_id IS NULL
  UNION ALL SELECT 'TRANSFER', status, created_at FROM transfer_requests
  UNION ALL SELECT 'HOLIDAY', status, created_at FROM holiday_orders
  """;
  // TO_CHAR giữ đúng ngày tại múi giờ chỉ định trên cả Postgres và H2; CAST DATE của H2 dùng múi giờ session.
  private static final String DAY =
    "TO_CHAR(occurred_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD')";

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AnalyticsService(CommerceSupport data, JdbcTemplate db) {
    this.data = data;
    this.db = db;
  }

  /** Xếp hạng theo số tiền thực thu trong tháng Việt Nam; hoàn tiền ghi vào tháng phát sinh. */
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  public Object topCustomers(YearMonth month) {
    if (month == null) month = YearMonth.from(today());
    if (month.isBefore(YearMonth.of(2020, 1)) || month.isAfter(YearMonth.from(today()).plusYears(1)))
      throw error(BAD_REQUEST, "Tháng thống kê không hợp lệ.");
    var start = month.atDay(1).atStartOfDay(ZONE).toOffsetDateTime();
    var end = month.plusMonths(1).atDay(1).atStartOfDay(ZONE).toOffsetDateTime();
    return Map.of("month", month.toString(), "customers", customerRows(start,end));
  }

  /** Top khách trong kỳ được admin chọn; chỉ đưa tên hiển thị và số liệu vào ngữ cảnh AI. */
  @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
  public List<Map<String,Object>> customersInPeriod(LocalDate from,LocalDate to) {
    if(from==null || to==null || to.isBefore(from) || java.time.temporal.ChronoUnit.DAYS.between(from,to)>365)
      throw error(BAD_REQUEST,"Chọn khoảng thời gian từ 1 đến 366 ngày.");
    return customerRows(from.atStartOfDay(ZONE).toOffsetDateTime(),to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime())
      .stream().map(row->{var safe=new LinkedHashMap<String,Object>(row);safe.remove("email");return (Map<String,Object>)safe;}).toList();
  }

  // Một công thức dùng chung cho xếp hạng tháng và AI theo kỳ, tránh tính trùng chặng khứ hồi.
  private List<Map<String,Object>> customerRows(OffsetDateTime start,OffsetDateTime end) {
    return data.rows("""
      SELECT u.id AS user_id,u.display_name,u.email,
        SUM(e.gross) AS gross,SUM(e.refund) AS refunds,
        SUM(e.gross-e.refund) AS net_spend,SUM(e.receipts) AS transactions
      FROM (
        SELECT user_id,amount AS gross,CAST(0 AS BIGINT) AS refund,1 AS receipts,paid_at AS occurred_at
          FROM payments WHERE status='SUCCEEDED'
        UNION ALL SELECT p.user_id,CAST(0 AS BIGINT),r.amount,0,r.refunded_at
          FROM payment_refunds r JOIN payments p ON p.id=r.payment_id WHERE p.status='SUCCEEDED'
        UNION ALL SELECT user_id,amount,CAST(0 AS BIGINT),1,paid_at
          FROM holiday_payments WHERE status='SUCCEEDED'
        UNION ALL SELECT user_id,CAST(0 AS BIGINT),amount,0,refunded_at
          FROM holiday_payments WHERE status='SUCCEEDED' AND refunded_at IS NOT NULL
      ) e JOIN app_users u ON u.id=e.user_id
      WHERE e.occurred_at>=? AND e.occurred_at<? AND u.role='USER'
      GROUP BY u.id,u.display_name,u.email
      HAVING SUM(e.gross-e.refund)>0
      ORDER BY net_spend DESC,transactions DESC,u.id
      LIMIT 10
      """, start, end);
  }

  // One consistent DB snapshot: receipts arriving during a request cannot make totals disagree.
  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
  // Tổng hợp các chỉ số trong khoảng thời gian đã kiểm tra.
  public Object analytics(LocalDate from, LocalDate to) {
    if (from == null) from = today().minusDays(29);
    if (to == null) to = today();
    if (
      to.isBefore(from) ||
      java.time.temporal.ChronoUnit.DAYS.between(from, to) > 365
    ) throw error(BAD_REQUEST, "Chọn khoảng thời gian từ 1 đến 366 ngày.");
    var start = from.atStartOfDay(ZONE).toOffsetDateTime();
    var end = to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
    // Group in SQL once per range, rather than issuing many queries for each calendar day.
    var money = byDate(
      data.rows(
        "SELECT " +
          DAY +
          " AS date, SUM(gross) AS gross, SUM(refund) AS refunds " +
          "FROM (" +
          LEDGER +
          ") e WHERE occurred_at>=? AND occurred_at<? GROUP BY " +
          DAY,
        start.minusDays(1),
        end
      )
    );
    var users = byDate(
      data.rows(
        "SELECT TO_CHAR(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD') AS date, COUNT(*) AS total " +
          "FROM app_users WHERE role='USER' AND created_at>=? AND created_at<? GROUP BY date",
        start,
        end
      )
    );
    var orders = byDate(
      data.rows(
        "SELECT TO_CHAR(created_at AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD') AS date, COUNT(*) AS total " +
          "FROM (" +
          ORDERS +
          ") o WHERE created_at>=? AND created_at<? GROUP BY date",
        start,
        end
      )
    );
    var daily = new ArrayList<Map<String, Object>>();
    long totalGross = 0,
      totalRefunds = 0,
      totalNew = 0,
      totalOrders = 0;
    for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
      long gross = metric(money, d, "gross"),
        refunds = metric(money, d, "refunds");
      long revenue = gross - refunds;
      long previous =
        metric(money, d.minusDays(1), "gross") -
        metric(money, d.minusDays(1), "refunds");
      long newUsers = metric(users, d, "total"),
        newOrders = metric(orders, d, "total");
      var row = new LinkedHashMap<String, Object>();
      row.put("date", d.toString());
      row.put("grossRevenue", gross);
      row.put("refunds", refunds);
      row.put("revenue", revenue);
      row.put("newUsers", newUsers);
      row.put("orders", newOrders);
      // A negative/zero base has no meaningful conventional revenue growth rate.
      row.put(
        "growth",
        previous <= 0
          ? null
          : Math.round(((revenue - previous) * 10000.0) / previous) / 100.0
      );
      daily.add(row);
      totalGross += gross;
      totalRefunds += refunds;
      totalNew += newUsers;
      totalOrders += newOrders;
    }
    var result = new LinkedHashMap<String, Object>();
    result.put("from", from.toString());
    result.put("to", to.toString());
    result.put("generatedAt", OffsetDateTime.now(ZONE).toString());
    result.put("timezone", ZONE.toString());
    result.put("daily", daily);
    result.put(
      "users",
      count("SELECT COUNT(*) FROM app_users WHERE role='USER'")
    );
    result.put("newUsers", totalNew);
    result.put("orders", totalOrders);
    result.put("grossRevenue", totalGross);
    result.put("refunds", totalRefunds);
    result.put("revenue", totalGross - totalRefunds);
    result.put(
      "allRevenue",
      count("SELECT COALESCE(SUM(gross-refund),0) FROM (" + LEDGER + ") e")
    );
    var services = data.rows(
      "SELECT service, SUM(gross) AS gross, SUM(refund) AS refunds, SUM(gross-refund) AS revenue " +
        "FROM (" +
        LEDGER +
        ") e WHERE occurred_at>=? AND occurred_at<? GROUP BY service ORDER BY service",
      start,
      end
    );
    result.put("services", services);
    for (String service : List.of("FLIGHT", "TRANSFER", "HOLIDAY")) {
      var row = services
        .stream()
        .filter(r -> service.equals(r.get("service")))
        .findFirst()
        .orElse(Map.of());
      String prefix = service.toLowerCase(Locale.ROOT);
      result.put(prefix + "Revenue", row.getOrDefault("revenue", 0L));
      result.put(prefix + "Refunds", row.getOrDefault("refunds", 0L));
    }
    result.put(
      "orderStatuses",
      data.rows(
        "SELECT service, status, COUNT(*) AS orders FROM (" +
          ORDERS +
          ") o WHERE created_at>=? AND created_at<? GROUP BY service,status ORDER BY service,status",
        start,
        end
      )
    );
    result.put(
      "completedTransfers",
      count(
        "SELECT COUNT(*) FROM transfer_requests WHERE status='COMPLETED' AND updated_at>=? AND updated_at<?",
        start,
        end
      )
    );
    result.put(
      "destinations",
      data.rows(
        """
        SELECT f.origin,f.destination, COUNT(*) AS bookings, SUM(b.passengers) AS passengers
        FROM flight_bookings b JOIN flights f ON f.id=b.flight_id
        WHERE b.status='CONFIRMED' AND EXISTS(SELECT 1 FROM payments p WHERE p.booking_id=b.id
          AND p.status='SUCCEEDED' AND p.paid_at>=? AND p.paid_at<?)
        GROUP BY f.origin,f.destination ORDER BY passengers DESC,f.origin,f.destination
        """,
        start,
        end
      )
    );
    result.put(
      "ratings",
      data
        .rows(
          """
          SELECT COUNT(*) AS reviews, AVG(CAST(driver_rating AS DOUBLE PRECISION)) AS driver_rating,
            AVG(CAST(quality_rating AS DOUBLE PRECISION)) AS quality_rating
          FROM trip_reviews WHERE created_at>=? AND created_at<?
          """,
          start,
          end
        )
        .get(0)
    );
    result.put(
      "destinationDaily",
      data.rows(
        """
        SELECT TO_CHAR(f.departure AT TIME ZONE 'Asia/Ho_Chi_Minh', 'YYYY-MM-DD') AS travel_date,
          f.origin,f.destination,SUM(b.passengers) AS passengers
        FROM flight_bookings b JOIN flights f ON f.id=b.flight_id
        WHERE b.status='CONFIRMED' AND f.departure>=? AND f.departure<?
          AND EXISTS(SELECT 1 FROM payments p WHERE p.booking_id=b.id AND p.status='SUCCEEDED')
        GROUP BY travel_date,f.origin,f.destination ORDER BY travel_date,f.origin,f.destination
        """,
        start,
        end
      )
    );
    var operations = new LinkedHashMap<String, Object>(summary());
    operations.put(
      "flightImpacts",
      count(
        "SELECT COUNT(*) FROM flight_impacts WHERE status IN ('PENDING','REBOOK_REQUESTED')"
      )
    );
    operations.put(
      "unpaidTransfers",
      count(
        "SELECT COUNT(*) FROM transfer_requests t WHERE status='COMPLETED' AND NOT EXISTS (SELECT 1 FROM payments p WHERE p.transfer_id=t.id AND p.status='SUCCEEDED')"
      )
    );
    result.put("operations", operations);
    return result;
  }

  private Map<String, Map<String, Object>> byDate(
    List<Map<String, Object>> rows
  ) {
    var result = new HashMap<String, Map<String, Object>>();
    for (var row : rows) result.put(row.get("date").toString(), row);
    return result;
  }

  private long metric(
    Map<String, Map<String, Object>> rows,
    LocalDate day,
    String field
  ) {
    return (
      (Number) rows
        .getOrDefault(day.toString(), Map.of())
        .getOrDefault(field, 0L)
    ).longValue();
  }

  private long count(String sql, Object... args) {
    return db.queryForObject(sql, Long.class, args);
  }

  // Tổng hợp các chỉ số ngắn gọn cho màn hình tổng quan.
  public Map<String, Object> summary() {
    return Map.of(
      "users",
      db.queryForObject("SELECT COUNT(*) FROM app_users", Long.class),
      "locked",
      db.queryForObject(
        "SELECT COUNT(*) FROM app_users WHERE enabled=FALSE",
        Long.class
      ),
      "admins",
      db.queryForObject(
        "SELECT COUNT(*) FROM app_users WHERE role='ADMIN' AND enabled=TRUE",
        Long.class
      ),
      "packages",
      db.queryForObject("SELECT COUNT(*) FROM holiday_packages", Long.class),
      "published",
      db.queryForObject(
        "SELECT COUNT(*) FROM holiday_packages WHERE enabled=TRUE",
        Long.class
      ),
      "plans",
      db.queryForObject("SELECT COUNT(*) FROM saved_plans", Long.class),
      "driversPending",
      db.queryForObject(
        "SELECT COUNT(*) FROM driver_profiles WHERE status='PENDING'",
        Long.class
      ),
      "transfersWaiting",
      db.queryForObject(
        "SELECT COUNT(*) FROM transfer_requests WHERE status='WAITING_DRIVER'",
        Long.class
      )
    );
  }
}
