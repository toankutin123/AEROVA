package com.airline.service.account;

import com.airline.service.common.CommerceSupport;
import com.airline.service.holidays.HolidayService;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Lịch sử và số liệu chi tiêu riêng của tài khoản đang đăng nhập. */
@Service
public class TravelHistoryService {
  private final CommerceSupport data;
  private final HolidayService holidays;

  public TravelHistoryService(CommerceSupport data, HolidayService holidays) {
    this.data = data;
    this.holidays = holidays;
  }

  private long amount(Object value) {
    return value instanceof Number n ? n.longValue() : 0;
  }

  private boolean paid(Map<String, Object> row) {
    return "SUCCEEDED".equals(row.get("paymentStatus"));
  }

  // Tính tiền thực còn chi sau hoàn, theo từng giao dịch chặng vé/combo; không cộng giá giữ chỗ.
  @Transactional(readOnly = true)
  public Map<String, Object> journeys(long user) {
    var flights = data.rows("""
      SELECT b.id,b.order_id,o.pnr,b.status,b.passengers,b.total,b.created_at,
        f.code,f.origin,f.destination,f.departure,f.arrival,
        p.status AS payment_status,p.amount AS paid_amount,COALESCE(pr.amount,0) AS refunded_amount,
        fr.rating AS review_rating
      FROM flight_bookings b JOIN flights f ON f.id=b.flight_id
      LEFT JOIN booking_orders o ON o.id=b.order_id
      LEFT JOIN payments p ON p.booking_id=b.id
      LEFT JOIN payment_refunds pr ON pr.payment_id=p.id
      LEFT JOIN flight_reviews fr ON fr.booking_id=b.id
      WHERE b.user_id=? ORDER BY f.departure DESC,b.id DESC
      """, user);
    var packages = data.rows("""
      SELECT o.id,o.package_id,CAST(o.snapshot AS VARCHAR(100000)) AS snapshot,
        o.departure_date,o.created_at,o.status,o.total,
        p.status AS payment_status,p.amount AS paid_amount,p.refunded_at,
        r.rating AS review_rating
      FROM holiday_orders o
      LEFT JOIN holiday_payments p ON p.holiday_order_id=o.id
      LEFT JOIN holiday_reviews r ON r.order_id=o.id
      WHERE o.user_id=? ORDER BY o.departure_date DESC,o.id DESC
      """, user);

    long flightSpend = 0, holidaySpend = 0;
    int completedFlights = 0, completedHolidays = 0, reviewableFlights = 0, reviewableHolidays = 0;
    var routeCounts = new HashMap<String, Map<String, Object>>();
    var monthCounts = new LinkedHashMap<String, Integer>();
    YearMonth current = YearMonth.now(CommerceSupport.ZONE);
    for (int i = 5; i >= 0; i--) monthCounts.put(current.minusMonths(i).toString(), 0);

    for (var flight : flights) {
      if (paid(flight)) flightSpend += Math.max(0, amount(flight.get("paidAmount")) - amount(flight.get("refundedAmount")));
      boolean completed = paid(flight) && "CONFIRMED".equals(flight.get("status")) &&
        amount(flight.get("paidAmount")) > amount(flight.get("refundedAmount")) &&
        OffsetDateTime.parse(flight.get("arrival").toString()).isBefore(OffsetDateTime.now());
      flight.put("completed", completed);
      if (!completed) continue;
      completedFlights++;
      if (flight.get("reviewRating") == null) reviewableFlights++;
      String origin = flight.get("origin").toString(), destination = flight.get("destination").toString();
      String key = origin + "-" + destination;
      var route = routeCounts.computeIfAbsent(key, k -> {
        var entry = new LinkedHashMap<String, Object>();
        entry.put("origin", origin);
        entry.put("destination", destination);
        entry.put("flights", 0);
        return entry;
      });
      route.put("flights", ((Integer) route.get("flights")) + 1);
      String month = YearMonth.from(OffsetDateTime.parse(flight.get("departure").toString()).atZoneSameInstant(CommerceSupport.ZONE)).toString();
      if (monthCounts.containsKey(month)) monthCounts.put(month, monthCounts.get(month) + 1);
    }

    for (var order : packages) {
      if (paid(order)) holidaySpend += order.get("refundedAt") == null ? amount(order.get("paidAmount")) : 0;
      var snapshot = holidays.decode(order.get("snapshot").toString());
      var config = (Map<?, ?>) snapshot.get("config");
      String returnDate = snapshot.get("returnDate").toString();
      order.remove("snapshot"); // Không trả snapshot dài và thông tin đặt chỗ không cần thiết cho dashboard.
      order.put("title", snapshot.getOrDefault("title", snapshot.getOrDefault("city", order.get("packageId"))));
      order.put("image", snapshot.getOrDefault("image", "/holidays/danang.jpg"));
      order.put("city", snapshot.getOrDefault("city", snapshot.get("airport")));
      order.put("travelers", config.get("adults") == null ? 1 : config.get("adults"));
      order.put("nights", snapshot.getOrDefault("nights", 0));
      order.put("origin", config.get("origin"));
      order.put("destination", snapshot.get("airport"));
      order.put("returnDate", returnDate);
      boolean completed = paid(order) && "CONFIRMED".equals(order.get("status")) &&
        order.get("refundedAt") == null && LocalDate.parse(returnDate).isBefore(CommerceSupport.today());
      order.put("completed", completed);
      if (completed) {
        completedHolidays++;
        if (order.get("reviewRating") == null) reviewableHolidays++;
      }
    }

    var routes = routeCounts.values().stream()
      .sorted(Comparator.<Map<String, Object>>comparingInt(r -> (Integer) r.get("flights")).reversed()
        .thenComparing(r -> r.get("origin") + "-" + r.get("destination")))
      .limit(5).toList();
    var monthly = new ArrayList<Map<String, Object>>();
    monthCounts.forEach((month, count) -> monthly.add(Map.of("month", month, "flights", count)));
    return Map.of(
      "summary", Map.of("flightSpend", flightSpend, "holidaySpend", holidaySpend,
        "totalSpend", flightSpend + holidaySpend, "completedFlights", completedFlights,
        "completedHolidays", completedHolidays, "reviewableFlights", reviewableFlights,
        "reviewableHolidays", reviewableHolidays),
      "flights", flights, "holidays", packages, "routes", routes, "monthly", monthly
    );
  }
}
