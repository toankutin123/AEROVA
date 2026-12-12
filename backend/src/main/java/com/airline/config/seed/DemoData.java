package com.airline.config.seed;

import com.airline.dto.holidays.HolidayDtos.PlanConfig;
import com.airline.dto.holidays.HolidayDtos.SavePlanRequest;
import com.airline.dto.transfer.TransferDtos.CancelRequest;
import com.airline.dto.transfer.TransferDtos.DriverApplication;
import com.airline.dto.transfer.TransferDtos.ReadyRequest;
import com.airline.dto.transfer.TransferDtos.ReviewRequest;
import com.airline.dto.transfer.TransferDtos.StatusRequest;
import com.airline.dto.transfer.TransferDtos.TransferCreate;
import com.airline.repository.account.AccountRepository;
import com.airline.service.holidays.HolidayService;
import com.airline.service.transfer.TransferService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.*;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.env.Environment;
import org.springframework.core.env.Profiles;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * LỚP CẤU HÌNH: DemoData.
 *
 * <p>Điều phối quá trình seed dữ liệu demo và tạo các tài khoản mẫu khi chạy profile demo.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Spring quản lý cấu hình này; các annotation quyết định khi nào bean hoặc tác vụ nền được bật.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Component
public class DemoData implements ApplicationRunner {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate jdbc;
  private final ObjectMapper json;
  private final AccountRepository accounts;
  private final PasswordEncoder passwords;
  private final Environment env;
  private final HolidayService holidays;
  private final TransferService transfers;
  private final CommerceDemoData commerce;
  private final V2DemoData v2;
  private final AnalyticsDemoData analytics;
  private final LargeDemoData large;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public DemoData(
    JdbcTemplate j,
    ObjectMapper o,
    AccountRepository a,
    PasswordEncoder p,
    Environment e,
    HolidayService h,
    TransferService t,
    CommerceDemoData commerce,
    V2DemoData v2,
    AnalyticsDemoData analytics,
    LargeDemoData large
  ) {
    jdbc = j;
    json = o;
    accounts = a;
    passwords = p;
    env = e;
    holidays = h;
    transfers = t;
    this.commerce = commerce;
    this.v2 = v2;
    this.analytics = analytics;
    this.large = large;
  }

  @Override
  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Chạy khối khởi tạo dữ liệu khi ứng dụng đã sẵn sàng.
  public void run(ApplicationArguments args) throws Exception {
    // Same lock order as normal mutations; concurrent startups cannot seed twice.
    transfers.lock();
    if (
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='catalog-seeded'",
        Integer.class
      ) == 0
    ) {
      try (
        var in = new ClassPathResource("demo/holidays.json").getInputStream()
      ) {
        var rows = json.readValue(
          in,
          new TypeReference<List<Map<String, Object>>>() {}
        );
        for (var p : rows)
          if (
            jdbc.queryForObject(
              "SELECT COUNT(*) FROM holiday_packages WHERE id=?",
              Integer.class,
              p.get("id")
            ) == 0
          ) jdbc.update(
            "INSERT INTO holiday_packages(id,payload,enabled) VALUES(?,?,?)",
            p.get("id"),
            json.writeValueAsString(p),
            p.getOrDefault("enabled", true)
          );
      }
      jdbc.update("INSERT INTO app_settings VALUES('catalog-seeded','1')");
    }
    if (!env.acceptsProfiles(Profiles.of("demo"))) {
      v2.backfill();
      return;
    }
    seedExtraHolidays();
    seedDestinationHolidays();
    boolean coreSeeded =
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='demo-seeded'",
        Integer.class
      ) > 0;
    if (!coreSeeded) {
      seed(
        "Quản trị AEROVA",
        "admin@aerova.demo",
        "AdminDemo123!",
        "ADMIN",
        true
      );
      seed("Lưu Thế Toàn", "user@aerova.demo", "UserDemo123!", "USER", true);
      seed("Minh Anh", "anh@aerova.demo", "UserDemo123!", "USER", true);
      seed(
        "Tài khoản kiểm tra khóa",
        "locked@aerova.demo",
        "UserDemo123!",
        "USER",
        false
      );
      var config = new PlanConfig(
        "HAN",
        LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
          .plusDays(14)
          .toString(),
        2,
        1,
        "standard",
        false
      );
      holidays.savePlan(
        accounts.byEmail("user@aerova.demo").orElseThrow().id(),
        new SavePlanRequest("danang", config)
      );
      holidays.savePlan(
        accounts.byEmail("anh@aerova.demo").orElseThrow().id(),
        new SavePlanRequest("phuquoc", config)
      );
      jdbc.update("INSERT INTO app_settings VALUES('demo-seeded','1')");
    }
    seedTransport();
    commerce.seed();
    v2.seed();
    seedFlightReviews();
    seedReviewableFlight();
    analytics.seed();
    analytics.seedCompletedHoliday();
    analytics.seedHolidaySocialProof();
    // Chỉ nạp bộ mẫu lớn khi bật cờ; chạy sau dữ liệu demo cũ để giữ đủ khóa liên kết.
    large.seed();
  }

  // Mẫu đánh giá lấy từ vé demo thật đã thanh toán và chuyến đã hạ cánh; chạy lại không nhân đôi.
  private void seedFlightReviews() {
    var completed = jdbc.queryForList(
      "SELECT b.id AS booking_id,b.flight_id,b.user_id FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.status='CONFIRMED' AND b.request_key<>'review-flight-demo-v1' AND f.arrival<CURRENT_TIMESTAMP AND EXISTS(SELECT 1 FROM payments p WHERE p.booking_id=b.id AND p.status='SUCCEEDED') ORDER BY f.arrival DESC,b.id LIMIT 36"
    );
    String[] comments = {"Bay đúng giờ, trải nghiệm tốt.", "Nhân viên chu đáo, ghế thoải mái.", "Thủ tục nhanh, mong thêm lựa chọn đồ ăn.", "Chuyến bay ổn, cần cải thiện thời gian chờ."};
    int index = 0;
    for (var booking : completed) {
      int rating = index % 7 == 0 ? 3 : index % 5 == 0 ? 4 : 5;
      jdbc.update(
        "INSERT INTO flight_reviews(booking_id,flight_id,user_id,rating,comfort_rating,comment,public_comment) SELECT ?,?,?,?,?,?,TRUE WHERE NOT EXISTS(SELECT 1 FROM flight_reviews WHERE booking_id=?)",
        booking.get("BOOKING_ID"),booking.get("FLIGHT_ID"),booking.get("USER_ID"),rating,rating,comments[index % comments.length],booking.get("BOOKING_ID")
      );
      index++;
    }
    // Chỉ mở công khai các nhận xét mẫu cố định do seed tạo trước lần nâng cấp.
    jdbc.update("UPDATE flight_reviews SET public_comment=TRUE WHERE public_comment=FALSE AND booking_id IN (SELECT id FROM flight_bookings WHERE request_key LIKE 'sample-%') AND comment IN ('Bay đúng giờ, trải nghiệm tốt.','Nhân viên chu đáo, ghế thoải mái.','Thủ tục nhanh, mong thêm lựa chọn đồ ăn.','Chuyến bay ổn, cần cải thiện thời gian chờ.')");
  }

  // Vé mẫu đã bay/chưa đánh giá giúp kiểm tra luồng khách mà không nới điều kiện đánh giá thật.
  private void seedReviewableFlight() {
    if (jdbc.queryForObject("SELECT COUNT(*) FROM app_settings WHERE setting_key='review-flight-demo-v1'", Integer.class) > 0) return;
    long user = accounts.byEmail("user@aerova.demo").orElseThrow().id();
    var departure = java.time.LocalDate.now(com.airline.service.common.CommerceSupport.ZONE)
      .minusDays(4).atTime(8, 0).atZone(com.airline.service.common.CommerceSupport.ZONE).toOffsetDateTime();
    jdbc.update("INSERT INTO flights(code,origin,destination,departure,arrival,price,seats,status) VALUES('AVREV','HAN','DAD',?,?,1250000,99,'SCHEDULED')",
      departure, departure.plusHours(1).plusMinutes(25));
    long flight = jdbc.queryForObject("SELECT id FROM flights WHERE code='AVREV' AND departure=?", Long.class, departure);
    jdbc.update("INSERT INTO flight_bookings(user_id,flight_id,passengers,total,status,request_key,created_at) VALUES(?,?,1,1250000,'CONFIRMED','review-flight-demo-v1',?)",
      user, flight, departure.minusDays(10));
    long booking = jdbc.queryForObject("SELECT id FROM flight_bookings WHERE user_id=? AND request_key='review-flight-demo-v1'", Long.class, user);
    jdbc.update("INSERT INTO payments(user_id,booking_id,amount,method,status,reference,paid_at) VALUES(?,?,1250000,'DEMO_BANK','SUCCEEDED',?,?)",
      user, booking, "FLIGHT-REVIEW-DEMO-" + booking, departure.minusDays(10).plusMinutes(2));
    jdbc.update("INSERT INTO app_settings(setting_key,setting_value) VALUES('review-flight-demo-v1','1')");
  }

  // Separate migration marker also upgrades existing demo databases without replacing edits.
  private void seedExtraHolidays() throws Exception {
    if (
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='holidays-extra-15-v1'",
        Integer.class
      ) > 0
    ) return;
    try (
      var in = new ClassPathResource(
        "demo/holidays-extra-15.json"
      ).getInputStream()
    ) {
      var rows = json.readValue(
        in,
        new TypeReference<List<Map<String, Object>>>() {}
      );
      for (var p : rows) {
        jdbc.update(
          "INSERT INTO holiday_packages(id,payload,enabled) SELECT ?,?,? WHERE NOT EXISTS (SELECT 1 FROM holiday_packages WHERE id=?)",
          p.get("id"),
          json.writeValueAsString(p),
          p.get("enabled"),
          p.get("id")
        );
      }
    }
    jdbc.update(
      "INSERT INTO app_settings(setting_key,setting_value) VALUES('holidays-extra-15-v1','1')"
    );
  }

  private void seedDestinationHolidays() throws Exception {
    if (
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='holidays-destinations-v1'",
        Integer.class
      ) > 0
    ) return;
    try (
      var in = new ClassPathResource(
        "demo/holidays-destinations.json"
      ).getInputStream()
    ) {
      var rows = json.readValue(
        in,
        new TypeReference<List<Map<String, Object>>>() {}
      );
      for (var p : rows) {
        jdbc.update(
          "INSERT INTO holiday_packages(id,payload,enabled) SELECT ?,?,? WHERE NOT EXISTS (SELECT 1 FROM holiday_packages WHERE id=?)",
          p.get("id"),
          json.writeValueAsString(p),
          p.get("enabled"),
          p.get("id")
        );
      }
    }
    jdbc.update(
      "INSERT INTO app_settings(setting_key,setting_value) VALUES('holidays-destinations-v1','1')"
    );
  }

  private void seedTransport() {
    if (
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM app_settings WHERE setting_key='transport-seeded'",
        Integer.class
      ) > 0
    ) return;
    long admin = id("admin@aerova.demo"),
      user = id("user@aerova.demo"),
      other = id("anh@aerova.demo");
    long an = driver(
      admin,
      "Nguyễn Văn An",
      "driver@aerova.demo",
      "0901112233",
      "123456789089",
      "30A-123.45",
      "Toyota",
      "Innova Cross",
      "Trắng",
      "HAN",
      "APPROVED"
    );
    long binh = driver(
      admin,
      "Lê Thanh Bình",
      "driver2@aerova.demo",
      "0902223344",
      "234567890178",
      "30K-456.78",
      "Kia",
      "Carens",
      "Xanh",
      "HAN",
      "APPROVED"
    );
    driver(
      admin,
      "Trần Hải Nam",
      "pending.driver@aerova.demo",
      "0905556677",
      "098765432189",
      "43A-678.90",
      "Mitsubishi",
      "Xpander",
      "Đen",
      "DAD",
      "PENDING"
    );
    driver(
      admin,
      "Phạm Hữu Phúc",
      "needs.driver@aerova.demo",
      "0903334455",
      "345678901267",
      "51K-345.67",
      "Suzuki",
      "XL7",
      "Bạc",
      "SGN",
      "NEEDS_INFO"
    );
    long minh = driver(
      admin,
      "Vũ Quang Minh",
      "suspended.driver@aerova.demo",
      "0904445566",
      "456789012356",
      "30H-234.56",
      "Toyota",
      "Veloz",
      "Đỏ",
      "HAN",
      "APPROVED"
    );
    LocalDate day = LocalDate.now(
      java.time.ZoneId.of("Asia/Ho_Chi_Minh")
    ).plusDays(5);
    sampleTrip(
      user,
      day,
      "08:00",
      "HAN",
      false,
      "Gọi trước 10 phút. Đơn chờ tài xế nhận."
    );
    var assigned = sampleTrip(
      user,
      day.plusDays(1),
      "14:30",
      "HAN",
      true,
      "Đón tại cột số 8, nhà ga T1."
    );
    transfers.accept(an, tripId(assigned));
    var completed = sampleTrip(
      user,
      day.minusDays(2),
      "09:00",
      "HAN",
      false,
      "Chuyến mẫu đã hoàn thành."
    );
    progress(an, completed, "COMPLETED");
    jdbc.update(
      "UPDATE transfer_requests SET pickup_date=? WHERE id=?",
      day.minusDays(6),
      tripId(completed)
    );
    progress(
      an,
      sampleTrip(
        other,
        day.plusDays(2),
        "09:00",
        "HAN",
        false,
        "Tài xế đang đến đón khách."
      ),
      "EN_ROUTE"
    );
    progress(
      binh,
      sampleTrip(
        user,
        day.plusDays(3),
        "10:00",
        "HAN",
        true,
        "Tài xế xác nhận khi khách đã lên xe, không cần mã."
      ),
      "ARRIVED"
    );
    progress(
      binh,
      sampleTrip(
        other,
        day.plusDays(4),
        "10:00",
        "HAN",
        false,
        "Chuyến mẫu đang thực hiện."
      ),
      "IN_PROGRESS"
    );
    var cancelled = sampleTrip(
      user,
      day.minusDays(1),
      "16:00",
      "HAN",
      false,
      "Yêu cầu đã hủy."
    );
    transfers.cancelCustomer(
      user,
      tripId(cancelled),
      new CancelRequest("Khách thay đổi lịch bay (dữ liệu mẫu).")
    );
    var needsSupport = sampleTrip(
      user,
      day.plusDays(5),
      "11:00",
      "HAN",
      false,
      "Admin cần bố trí lại xe sau khi tài xế bị tạm khóa."
    );
    transfers.accept(minh, tripId(needsSupport));
    transfers.review(
      admin,
      minh,
      new ReviewRequest(
        "SUSPENDED",
        "Tạm khóa để kiểm tra lại giấy tờ xe mẫu.",
        ((Number) transfers.profile(minh, true).get("version")).intValue(),
        false
      )
    );
    sampleTrip(
      user,
      day.plusDays(1),
      "08:00",
      "DAD",
      false,
      "Duyệt tài xế Nam rồi bật sẵn sàng để nhận đơn này."
    );
    jdbc.update("INSERT INTO app_settings VALUES('transport-seeded','1')");
  }

  private long id(String email) {
    return accounts.byEmail(email).orElseThrow().id();
  }

  private long tripId(Map<String, Object> trip) {
    return ((Number) trip.get("id")).longValue();
  }

  private long driver(
    long admin,
    String name,
    String email,
    String phone,
    String citizen,
    String plate,
    String brand,
    String model,
    String color,
    String area,
    String status
  ) {
    seed(name, email, "DriverDemo123!", "USER", true);
    long uid = id(email);
    String image = demoImage(name, "DRIVER DEMO"),
      doc = demoImage("SAMPLE DOCUMENT", "NOT A REAL DOCUMENT"),
      car = demoImage(brand + " " + model, plate + " / DEMO");
    transfers.apply(
      uid,
      new DriverApplication(
        name,
        phone,
        area + " - Địa chỉ mẫu",
        "1990-05-15",
        citizen,
        "DEMO-LICENSE-" + uid,
        "B2",
        LocalDate.now().plusYears(3).toString(),
        plate,
        brand,
        model,
        color,
        "MPV",
        6,
        area,
        6,
        true,
        0,
        image,
        doc,
        doc,
        doc,
        doc,
        car
      )
    );
    if (!"PENDING".equals(status)) transfers.review(
      admin,
      uid,
      new ReviewRequest(
        status,
        "APPROVED".equals(status)
          ? "Đã xác nhận điện thoại và giấy tờ mẫu."
          : "Ảnh bằng lái mẫu cần bổ sung rõ hơn.",
        0,
        true
      )
    );
    if ("APPROVED".equals(status)) transfers.ready(uid, new ReadyRequest(true));
    return uid;
  }

  private Map<String, Object> sampleTrip(
    long customer,
    LocalDate date,
    String time,
    String airport,
    boolean from,
    String note
  ) {
    var account = accounts.byId(customer).orElseThrow();
    String home = airport.equals("DAD")
      ? "25 Bạch Đằng, Hải Châu, Đà Nẵng"
      : "12 Trần Duy Hưng, Cầu Giấy, Hà Nội";
    String terminal = airport.equals("DAD")
      ? "Nhà ga T1, Sân bay Đà Nẵng"
      : "Nhà ga T1, Sân bay Nội Bài";
    return transfers.create(
      customer,
      new TransferCreate(
        from ? "FROM_AIRPORT" : "TO_AIRPORT",
        airport,
        airport,
        airport.equals("DAD") ? "DAD_HAI_CHAU" : "HAN_CAU_GIAY",
        date.toString(),
        time,
        from ? terminal : home,
        from ? home : terminal,
        "VN214",
        3,
        2,
        1,
        "MPV",
        account.displayName(),
        "0901234567",
        from,
        note,
        ((Number) transfers.rates().get("version")).intValue()
      )
    );
  }

  private void progress(long driver, Map<String, Object> trip, String target) {
    long id = tripId(trip);
    transfers.accept(driver, id);
    for (String next : List.of(
      "EN_ROUTE",
      "ARRIVED",
      "IN_PROGRESS",
      "COMPLETED"
    )) {
      transfers.updateStatus(driver, id, new StatusRequest(next, ""));
      if (next.equals(target)) break;
    }
  }

  private String demoImage(String title, String subtitle) {
    try {
      var img = new java.awt.image.BufferedImage(
        640,
        360,
        java.awt.image.BufferedImage.TYPE_INT_RGB
      );
      var g = img.createGraphics();
      g.setColor(new java.awt.Color(225, 238, 246));
      g.fillRect(0, 0, 640, 360);
      g.setColor(new java.awt.Color(22, 55, 80));
      g.fillRoundRect(24, 24, 592, 312, 26, 26);
      g.setColor(new java.awt.Color(133, 205, 193));
      g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 26));
      g.drawString("AEROVA / DEMO", 56, 92);
      g.setColor(java.awt.Color.WHITE);
      g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 24));
      g.drawString(title, 56, 164);
      g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 19));
      g.drawString(subtitle, 56, 218);
      g.setColor(new java.awt.Color(195, 210, 220));
      g.setFont(new java.awt.Font("SansSerif", java.awt.Font.PLAIN, 16));
      g.drawString(
        "FICTIONAL TEST DATA - DO NOT USE AS IDENTIFICATION",
        56,
        294
      );
      g.dispose();
      var bytes = new java.io.ByteArrayOutputStream();
      javax.imageio.ImageIO.write(img, "png", bytes);
      return (
        "data:image/png;base64," +
        Base64.getEncoder().encodeToString(bytes.toByteArray())
      );
    } catch (Exception e) {
      throw new IllegalStateException("Cannot create demo image", e);
    }
  }

  private void seed(
    String name,
    String email,
    String password,
    String role,
    boolean enabled
  ) {
    if (accounts.byEmail(email).isPresent()) return;
    var a = accounts.create(name, email, passwords.encode(password));
    jdbc.update(
      "UPDATE app_users SET role=?,enabled=? WHERE id=?",
      role,
      enabled,
      a.id()
    );
  }
}
