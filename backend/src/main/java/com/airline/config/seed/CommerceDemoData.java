package com.airline.config.seed;

import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * LỚP CẤU HÌNH: CommerceDemoData.
 *
 * <p>Tạo dữ liệu mẫu cho thanh toán, đơn combo, đánh giá và các nghiệp vụ thương mại.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Spring quản lý cấu hình này; các annotation quyết định khi nào bean hoặc tác vụ nền được bật.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Component
public class CommerceDemoData {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final PasswordEncoder passwords;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public CommerceDemoData(JdbcTemplate db, PasswordEncoder passwords) {
    this.db = db;
    this.passwords = passwords;
  }

  private long id(String email) {
    return db.queryForObject(
      "SELECT id FROM app_users WHERE email=?",
      Long.class,
      email
    );
  }

  // Thực hiện thao tác seed trong phạm vi tạo dữ liệu mẫu cho thanh toán, đơn combo, đánh giá và các nghiệp vụ thương mại.
  public void seed() {
    if (
      db.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='commerce-seeded-v1'",
        Integer.class
      ) > 0
    ) return;
    LocalDate today = CommerceSupport.today();
    String hash = passwords.encode("UserDemo123!");
    String[] names = {
      "Nguyễn Minh Anh",
      "Trần Đức Huy",
      "Lê Thu Hà",
      "Phạm Gia Bảo",
      "Hoàng Ngọc Linh",
      "Đỗ Quang Minh",
      "Vũ Thanh Mai",
      "Bùi Hải Nam",
    };
    for (int i = 1; i <= 60; i++) {
      db.update(
        "INSERT INTO app_users(display_name,email,password_hash,role,created_at,phone) SELECT ?,?,?,'USER',?,? WHERE NOT EXISTS(SELECT 1 FROM app_users WHERE email=?)",
        names[(i - 1) % names.length] + " " + i,
        "traveler" + i + "@aerova.demo",
        hash,
        today
          .minusDays((60 - i) / 2)
          .atTime(9 + (i % 10), 0)
          .atZone(CommerceSupport.ZONE)
          .toOffsetDateTime(),
        "090" + String.format("%07d", i),
        "traveler" + i + "@aerova.demo"
      );
    }
    long user = id("user@aerova.demo"),
      admin = id("admin@aerova.demo"),
      driver = id("driver@aerova.demo");
    String[] destinations = { "DAD", "PQC", "DLI", "SGN", "HAN", "DAD" };
    for (int offset = -29; offset <= 30; offset++) for (
      int route = 0;
      route < 6;
      route++
    ) {
      LocalDate day = today.plusDays(offset);
      String origin = route == 4 || route == 5 ? "SGN" : "HAN",
        dest = destinations[route],
        code = "AV" + (201 + route);
      var departure = day
        .atTime(7 + route * 2, 20)
        .atZone(CommerceSupport.ZONE)
        .toOffsetDateTime();
      long price =
        850000L +
        route * 180000L +
        (day.getDayOfWeek().getValue() >= 5 ? 200000 : 0);
      db.update(
        "INSERT INTO flights(code,origin,destination,departure,arrival,price,seats) SELECT ?,?,?,?,?,?,120 WHERE NOT EXISTS(SELECT 1 FROM flights WHERE code=? AND departure=?)",
        code,
        origin,
        dest,
        departure,
        departure.plusMinutes(95 + route * 10),
        price,
        code,
        departure
      );
      long flight = db.queryForObject(
        "SELECT id FROM flights WHERE code=? AND departure=?",
        Long.class,
        code,
        departure
      );
      if (offset > 0) continue;
      int orders = 1 + (offset + 29) / 10 + (route == 0 ? 2 : 0);
      for (int j = 0; j < orders; j++) {
        long customer =
          (route + j) % 3 == 0
            ? user
            : id(
                "traveler" +
                  (1 + Math.floorMod(offset * 7 + route * 3 + j, 60)) +
                  "@aerova.demo"
              );
        int passengers = 1 + ((route + j) % 3);
        String key = "sample-" + day + "-" + route + "-" + j;
        var at = day
          .atTime(0, 10 + j)
          .atZone(CommerceSupport.ZONE)
          .toOffsetDateTime();
        boolean confirmed = !(route == 3 && j == 0);
        db.update(
          "INSERT INTO flight_bookings(user_id,flight_id,passengers,total,status,request_key,created_at) VALUES(?,?,?,?,?,?,?)",
          customer,
          flight,
          passengers,
          price * passengers,
          confirmed ? "CONFIRMED" : "CANCELLED",
          key,
          at
        );
        long booking = db.queryForObject(
          "SELECT id FROM flight_bookings WHERE user_id=? AND request_key=?",
          Long.class,
          customer,
          key
        );
        if (confirmed) {
          db.update(
            "UPDATE flights SET seats=seats-? WHERE id=?",
            passengers,
            flight
          );
          db.update(
            "INSERT INTO payments(user_id,booking_id,amount,method,status,reference,paid_at) VALUES(?,?,?,'DEMO_BANK','SUCCEEDED',?,?)",
            customer,
            booking,
            price * passengers,
            "DEMO-SEED-F-" + booking,
            at.plusMinutes(2)
          );
        }
      }
    }
    String[] comments = {
      "Tài xế đúng giờ, lái xe an toàn. Xe sạch và mát.",
      "Hỗ trợ hành lý nhiệt tình, chuyến đi thoải mái.",
      "Trải nghiệm tốt, mong tài xế gọi xác nhận sớm hơn.",
      "Xe sạch, phục vụ lịch sự. Sẽ đặt lại.",
    };
    for (int i = 0; i < 45; i++) {
      LocalDate day = today.minusDays(i % 30);
      var at = day.atTime(0, 5).atZone(CommerceSupport.ZONE).toOffsetDateTime();
      long customer =
        i % 2 == 0 ? user : id("traveler" + (i + 1) + "@aerova.demo");
      String note = "COMMERCE-DEMO-" + i;
      long price = 450000L + (i % 4) * 100000L;
      db.update(
        "INSERT INTO transfer_requests(customer_id,driver_id,direction,airport,pickup_date,pickup_time,pickup_address,dropoff_address,passengers,vehicle_type,contact_name,contact_phone,price,status,pickup_code_hash,note,created_at,updated_at,accepted_at) VALUES(?,?,'TO_AIRPORT','HAN',?,'00:10','12 phố Huế, Hà Nội','Sân bay Nội Bài',2,'MPV','Khách minh họa','0901234567',?,'COMPLETED','demo-completed',?,?,?,?)",
        customer,
        driver,
        day,
        price,
        note,
        at.minusMinutes(20),
        at.plusMinutes(50),
        at.minusMinutes(10)
      );
      long trip = db.queryForObject(
        "SELECT id FROM transfer_requests WHERE note=?",
        Long.class,
        note
      );
      db.update(
        "INSERT INTO payments(user_id,transfer_id,amount,method,status,reference,paid_at) VALUES(?,?,?,'DEMO_WALLET','SUCCEEDED',?,?)",
        customer,
        trip,
        price,
        "DEMO-SEED-T-" + trip,
        at.plusMinutes(55)
      );
      if (i % 5 != 0) db.update(
        "INSERT INTO trip_reviews(transfer_id,customer_id,driver_id,driver_rating,quality_rating,comment,created_at) VALUES(?,?,?,?,?,?,?)",
        trip,
        customer,
        driver,
        4 + (i % 2),
        3 + (i % 3),
        comments[i % 4],
        at.plusMinutes(58)
      );
    }
    for (int d = 0; d < 30; d++) for (long recipient : List.of(
      user,
      admin,
      driver
    )) {
      var at = today
        .minusDays(d)
        .atTime(0, 1)
        .atZone(CommerceSupport.ZONE)
        .toOffsetDateTime();
      for (String category : List.of(
        "FLIGHT",
        "TRANSFER",
        "PAYMENT",
        "REVIEW",
        "SYSTEM"
      )) {
        String title = switch (category) {
          case "FLIGHT" -> "Lịch bay trong ngày";
          case "TRANSFER" -> "Cập nhật chuyến đưa đón";
          case "PAYMENT" -> "Đối soát thanh toán demo";
          case "REVIEW" -> "Phản hồi chất lượng chuyến đi";
          default -> "Bản tin AEROVA";
        };
        String link =
          recipient == admin
            ? category.equals("REVIEW")
              ? "/admin/reviews"
              : "/admin"
            : category.equals("FLIGHT") || category.equals("PAYMENT")
              ? "/my-trips"
              : recipient == driver
                ? "/driver/jobs"
                : "/transfers";
        db.update(
          "INSERT INTO app_notifications(user_id,category,title,message,link,is_read,created_at) VALUES(?,?,?,?,?,?,?)",
          recipient,
          category,
          title,
          "Dữ liệu mẫu ngày " +
            today.minusDays(d) +
            ". Các thay đổi thật trong ứng dụng sẽ tạo thông báo mới tự động.",
          link,
          d > 4,
          at
        );
      }
    }
    // Categorize legacy notifications without changing their content.
    db.update(
      "UPDATE app_notifications SET category=CASE WHEN link LIKE '%driver%' THEN 'DRIVER' WHEN link LIKE '%transfer%' THEN 'TRANSFER' ELSE category END WHERE category='SYSTEM'"
    );
    db.update(
      "INSERT INTO app_settings(setting_key,setting_value) VALUES('commerce-seeded-v1',?)",
      today.toString()
    );
  }
}
