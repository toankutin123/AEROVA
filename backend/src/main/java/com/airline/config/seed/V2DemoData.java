package com.airline.config.seed;

import com.airline.dto.booking.BookingV2Dtos.Hold;
import com.airline.dto.booking.BookingV2Dtos.Leg;
import com.airline.dto.booking.BookingV2Dtos.Passenger;
import com.airline.dto.booking.BookingV2Dtos.Pay;
import com.airline.service.booking.BookingV2Service;
import com.airline.service.common.CommerceSupport;
import java.sql.Timestamp;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * LỚP CẤU HÌNH: V2DemoData.
 *
 * <p>Tạo chuyến bay, sơ đồ ghế và booking mẫu cho luồng đặt vé Flight Booking V2.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Spring quản lý cấu hình này; các annotation quyết định khi nào bean hoặc tác vụ nền được bật.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Component
public class V2DemoData {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final BookingV2Service booking;
  private final boolean demoPayments;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public V2DemoData(
    JdbcTemplate db,
    BookingV2Service booking,
    @Value("${app.demo-payments:false}") boolean demoPayments
  ) {
    this.db = db;
    this.booking = booking;
    this.demoPayments = demoPayments;
  }

  private OffsetDateTime asOffsetDateTime(Object value) {
    if (value == null) return null;
    if (value instanceof OffsetDateTime odt) return odt;
    if (value instanceof Instant instant) return instant.atOffset(
      ZoneOffset.UTC
    );
    if (value instanceof Timestamp ts) return ts
      .toInstant()
      .atOffset(ZoneOffset.UTC);
    if (value instanceof java.util.Date date) return date
      .toInstant()
      .atOffset(ZoneOffset.UTC);
    if (value instanceof LocalDateTime ldt) return ldt.atOffset(ZoneOffset.UTC);
    return OffsetDateTime.parse(value.toString());
  }

  // Thực hiện thao tác backfill trong phạm vi tạo chuyến bay, sơ đồ ghế và booking mẫu cho luồng đặt vé Flight Booking V2.
  public void backfill() {
    db.update(
      "INSERT INTO driver_activity(driver_id,transfer_id,event_type,message,created_at) SELECT t.driver_id,t.id,'ACCEPTED','Đã nhận chuyến (dữ liệu lịch sử)',COALESCE(t.accepted_at,t.created_at) FROM transfer_requests t WHERE t.driver_id IS NOT NULL AND NOT EXISTS(SELECT 1 FROM driver_activity a WHERE a.transfer_id=t.id AND a.driver_id=t.driver_id AND a.event_type='ACCEPTED')"
    );
    db.update(
      "INSERT INTO driver_activity(driver_id,transfer_id,event_type,message,created_at) SELECT t.driver_id,t.id,'COMPLETED','Hoàn thành chuyến (dữ liệu lịch sử)',t.updated_at FROM transfer_requests t WHERE t.driver_id IS NOT NULL AND t.status='COMPLETED' AND NOT EXISTS(SELECT 1 FROM driver_activity a WHERE a.transfer_id=t.id AND a.driver_id=t.driver_id AND a.event_type='COMPLETED')"
    );
  }

  // Thực hiện thao tác seed trong phạm vi tạo chuyến bay, sơ đồ ghế và booking mẫu cho luồng đặt vé Flight Booking V2.
  public void seed() {
    if (
      db.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='booking-v2-seeded'",
        Integer.class
      ) > 0
    ) {
      backfill();
      return;
    }
    LocalDate today = CommerceSupport.today();
    // Reverse flights allow a real outbound/return selection for every demo route.
    for (int day = 1; day <= 30; day++) {
      var start = today
        .plusDays(day)
        .atStartOfDay(CommerceSupport.ZONE)
        .toOffsetDateTime();
      var originals = db.queryForList(
        "SELECT * FROM flights WHERE departure>=? AND departure<? AND code LIKE 'AV2%'",
        start,
        start.plusDays(1)
      );
      for (var f : originals) {
        var departure = asOffsetDateTime(f.get("DEPARTURE")).plusHours(2);
        String code = "RT" + f.get("CODE");
        db.update(
          "INSERT INTO flights(code,origin,destination,departure,arrival,price,seats) SELECT ?,?,?,?,?,?,120 WHERE NOT EXISTS(SELECT 1 FROM flights WHERE code=? AND departure=?)",
          code,
          f.get("DESTINATION"),
          f.get("ORIGIN"),
          departure,
          departure.plusHours(2),
          f.get("PRICE"),
          code,
          departure
        );
      }
    }
    long user = db.queryForObject(
      "SELECT id FROM app_users WHERE email='user@aerova.demo'",
      Long.class
    );
    long driver = db.queryForObject(
      "SELECT id FROM app_users WHERE email='driver@aerova.demo'",
      Long.class
    );
    for (int month = 0; month < 3; month++) for (int i = 0; i < 4; i++) {
      LocalDate day = YearMonth.from(today)
        .minusMonths(month)
        .atDay(Math.min(3 + i * 4, month == 0 ? today.getDayOfMonth() : 28));
      var at = day.atTime(0, 0).atZone(CommerceSupport.ZONE).toOffsetDateTime();
      String note = "V2-MONTH-" + month + "-" + i;
      long amount = 400000L + month * 50000L + i * 75000L;
      db.update(
        "INSERT INTO transfer_requests(customer_id,driver_id,direction,airport,pickup_date,pickup_time,pickup_address,dropoff_address,passengers,vehicle_type,contact_name,contact_phone,price,status,pickup_code_hash,note,created_at,accepted_at,updated_at) VALUES(?,?,'TO_AIRPORT','HAN',?,'00:10','Trung tâm Hà Nội','Sân bay Nội Bài',2,'MPV','Khách demo V2','0901234567',?,'COMPLETED','demo-history',?,?,?,?)",
        user,
        driver,
        day,
        amount,
        note,
        at.minusHours(2),
        at.minusHours(1),
        at.plusHours(1)
      );
      long trip = db.queryForObject(
        "SELECT id FROM transfer_requests WHERE note=?",
        Long.class,
        note
      );
      if (i != 3) db.update(
        "INSERT INTO payments(user_id,transfer_id,amount,method,status,reference,paid_at) VALUES(?,?,?,'DEMO_BANK','SUCCEEDED',?,?)",
        user,
        trip,
        amount,
        "V2-MONTH-PAY-" + trip,
        at.plusHours(1)
      );
      db.update(
        "INSERT INTO trip_reviews(transfer_id,customer_id,driver_id,driver_rating,quality_rating,comment,created_at) VALUES(?,?,?,?,?,?,?)",
        trip,
        user,
        driver,
        3 + (i % 3),
        4 + (i % 2),
        List.of(
          "Tài xế thân thiện, hỗ trợ hành lý.",
          "Xe sạch, đi đúng giờ.",
          "Chuyến đi tốt, nên báo điểm đón rõ hơn.",
          "Lái xe an toàn, cảm ơn anh."
        ).get(i),
        at.plusHours(2)
      );
    }
    backfill();
    long out = db.queryForObject(
      "SELECT MIN(id) FROM flights WHERE code='AV201' AND departure>=?",
      Long.class,
      today.plusDays(5).atStartOfDay(CommerceSupport.ZONE).toOffsetDateTime()
    );
    long back = db.queryForObject(
      "SELECT MIN(id) FROM flights WHERE code='RTAV201' AND departure>=?",
      Long.class,
      today.plusDays(8).atStartOfDay(CommerceSupport.ZONE).toOffsetDateTime()
    );
    var request = new Hold(
      "v2-seed-roundtrip",
      "Khách demo V2",
      "user@aerova.demo",
      "0901234567",
      List.of(
        new Passenger(
          "Nguyễn Minh An",
          LocalDate.of(2000, 5, 10),
          "OTHER",
          "DEMO123456"
        )
      ),
      List.of(
        new Leg(out, "ECONOMY", List.of("10A")),
        new Leg(back, "ECONOMY", List.of("10A"))
      )
    );
    var order = (Map<?, ?>) booking.hold(user, request);
    if (demoPayments) booking.pay(
      user,
      ((Number) order.get("id")).longValue(),
      new Pay("DEMO_BANK", "SUCCESS")
    );
    db.update(
      "INSERT INTO app_settings(setting_key,setting_value) VALUES('booking-v2-seeded',?)",
      today.toString()
    );
  }
}
