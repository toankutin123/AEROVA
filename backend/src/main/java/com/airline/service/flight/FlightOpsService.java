package com.airline.service.flight;

import static org.springframework.http.HttpStatus.*;

import com.airline.dto.flight.FlightOpsDtos.FlightInput;
import com.airline.dto.flight.FlightOpsDtos.Rebook;
import com.airline.dto.flight.FlightOpsDtos.Response;
import com.airline.service.booking.BookingV2Service;
import com.airline.service.common.CommerceSupport;
import com.airline.service.transfer.TransferService;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: FlightOpsService.
 *
 * <p>Xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class FlightOpsService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final CommerceSupport data;
  private final TransferService mutex;
  private final BookingV2Service booking;
  private final boolean demo;
  private final FlightDiscoveryService discovery;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public FlightOpsService(
    JdbcTemplate db,
    CommerceSupport data,
    TransferService mutex,
    BookingV2Service booking,
    FlightDiscoveryService discovery,
    @Value("${app.demo-payments:false}") boolean demo
  ) {
    this.db = db;
    this.data = data;
    this.mutex = mutex;
    this.booking = booking;
    this.discovery = discovery;
    this.demo = demo;
  }

  private void require(boolean ok, String message) {
    if (!ok) throw new ResponseStatusException(CONFLICT, message);
  }

  private long n(Map<String, Object> r, String k) {
    return ((Number) r.get(k)).longValue();
  }

  private OffsetDateTime time(Object x) {
    return OffsetDateTime.parse(x.toString());
  }

  private Map<String, Object> one(String sql, Object... args) {
    var r = data.rows(sql, args);
    if (r.isEmpty()) throw new ResponseStatusException(
      NOT_FOUND,
      "Không tìm thấy chuyến bay hoặc vé."
    );
    return r.get(0);
  }

  private long count(String sql, Object... args) {
    return db.queryForObject(sql, Long.class, args);
  }

  private void admin(long user) {
    if (
      count(
        "SELECT COUNT(*) FROM app_users WHERE id=? AND enabled=TRUE AND role='ADMIN'",
        user
      ) != 1
    ) throw new ResponseStatusException(
      FORBIDDEN,
      "Chỉ quản trị viên được điều hành chuyến bay."
    );
  }

  private Map<String, Object> flight(long id) {
    return one(
      "SELECT f.*,COALESCE(business_price,price*180/100) AS business_price FROM flights f WHERE id=?",
      id
    );
  }

  // Lấy danh sách trong phạm vi quyền của người gọi.
  public Object list(long user, LocalDate from, LocalDate to) {
    admin(user);
    if (from == null) from = CommerceSupport.today().minusDays(7);
    if (to == null) to = CommerceSupport.today().plusDays(30);
    if (
      to.isBefore(from) || to.isAfter(from.plusDays(366))
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Chọn khoảng ngày không quá 367 ngày."
    );
    return data.rows(
      "SELECT f.*,COALESCE(business_price,price*180/100) AS business_price,(SELECT COUNT(*) FROM flight_bookings b WHERE b.flight_id=f.id AND b.status='CONFIRMED') AS confirmed_bookings FROM flights f WHERE departure>=? AND departure<? ORDER BY departure,id",
      from.atStartOfDay(CommerceSupport.ZONE).toOffsetDateTime(),
      to.plusDays(1).atStartOfDay(CommerceSupport.ZONE).toOffsetDateTime()
    );
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác detail trong phạm vi xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán.
  public Object detail(long user, long id) {
    admin(user);
    mutex.lock();
    var f = flight(id);
    f.put("seatMap", booking.seats(id));
    f.put(
      "history",
      data.rows(
        "SELECT c.*,u.display_name AS actor_name FROM flight_changes c LEFT JOIN app_users u ON u.id=c.actor_id WHERE flight_id=? ORDER BY c.id DESC",
        id
      )
    );
    return f;
  }

  private List<Map<String, Object>> affected(long id) {
    return data.rows(
      "SELECT b.id,b.user_id,b.order_id,b.passengers,b.total,b.status,u.display_name,o.pnr FROM flight_bookings b JOIN app_users u ON u.id=b.user_id LEFT JOIN booking_orders o ON o.id=b.order_id WHERE b.flight_id=? AND b.status IN ('PENDING_PAYMENT','CONFIRMED') ORDER BY b.id",
      id
    );
  }

  private String token(List<Map<String, Object>> rows) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          rows.toString().getBytes(StandardCharsets.UTF_8)
        )
      );
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private boolean changesSchedule(Map<String, Object> old, FlightInput r) {
    return (
      !time(old.get("departure")).isEqual(r.departure()) ||
      !time(old.get("arrival")).isEqual(r.arrival()) ||
      r.status().equals("CANCELLED") ||
      (r.status().equals("DELAYED") && !old.get("status").equals("DELAYED"))
    );
  }

  private void validate(Map<String, Object> old, FlightInput r) {
    require(
      !r.origin().equals(r.destination()),
      "Điểm đi và điểm đến phải khác nhau."
    );
    require(
      r.arrival().isAfter(r.departure()) &&
        r.arrival().isBefore(r.departure().plusHours(24)),
      "Giờ đến phải sau giờ đi và trong vòng 24 giờ."
    );
    require(
      r.businessPrice() >= r.price(),
      "Giá thương gia không được thấp hơn phổ thông."
    );
    if (old == null) {
      require(
        r.status().equals("SCHEDULED"),
        "Chuyến mới bắt đầu ở trạng thái mở bán."
      );
      require(
        r.departure().isAfter(OffsetDateTime.now().plusHours(1)),
        "Chuyến mới phải khởi hành sau ít nhất 1 giờ."
      );
      return;
    }
    require(
      n(old, "version") == r.version(),
      "Chuyến bay đã được sửa. Tải lại trước khi tiếp tục."
    );
    require(
      !Set.of("CANCELLED", "COMPLETED").contains(old.get("status")),
      "Không sửa chuyến đã hủy hoặc hoàn thành."
    );
    require(
      old.get("code").equals(r.code()) &&
        old.get("origin").equals(r.origin()) &&
        old.get("destination").equals(r.destination()),
      "Mã chuyến và tuyến cố định; hãy tạo chuyến mới nếu cần tuyến khác."
    );
    if (r.status().equals("COMPLETED")) {
      require(
        time(old.get("arrival")).isBefore(OffsetDateTime.now()),
        "Chỉ hoàn thành sau giờ đến hiện tại."
      );
      require(
        time(old.get("departure")).isEqual(r.departure()) &&
          time(old.get("arrival")).isEqual(r.arrival()),
        "Không sửa giờ khi đánh dấu hoàn thành."
      );
      require(
        count(
          "SELECT COUNT(*) FROM flight_impacts i JOIN flight_bookings b ON b.id=i.booking_id WHERE b.flight_id=? AND i.status IN ('PENDING','REBOOK_REQUESTED')",
          old.get("id")
        ) == 0,
        "Cần xử lý các vé bị ảnh hưởng trước khi hoàn thành chuyến."
      );
    } else if (!r.status().equals("CANCELLED")) require(
      r.departure().isAfter(OffsetDateTime.now().plusHours(1)),
      "Lịch mới phải khởi hành sau ít nhất 1 giờ."
    );
    if (changesSchedule(old, r)) {
      require(
        time(old.get("departure")).isAfter(OffsetDateTime.now()),
        "Bản demo không đổi/hủy chuyến đã đến giờ khởi hành."
      );
      require(
        count(
          "SELECT COUNT(*) FROM flight_bookings b JOIN flight_bookings leg ON leg.order_id=b.order_id JOIN flights f ON f.id=leg.flight_id WHERE b.flight_id=? AND b.status='CONFIRMED' AND f.departure<=CURRENT_TIMESTAMP",
          old.get("id")
        ) == 0,
        "Bản demo chưa hỗ trợ thay đổi hành trình đã bay một chặng."
      );
    }
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Object create(long user, FlightInput r) {
    admin(user);
    mutex.lock();
    validate(null, r);
    unique(0, r);
    var key = new org.springframework.jdbc.support.GeneratedKeyHolder();
    db.update(connection -> {
      var statement = connection.prepareStatement(
        "INSERT INTO flights(code,origin,destination,departure,arrival,price,business_price,seats,status) VALUES(?,?,?,?,?,?,?,120,'SCHEDULED')",
        new String[] { "id" }
      );
      statement.setString(1, r.code());
      statement.setString(2, r.origin());
      statement.setString(3, r.destination());
      statement.setObject(4, r.departure());
      statement.setObject(5, r.arrival());
      statement.setLong(6, r.price());
      statement.setLong(7, r.businessPrice());
      return statement;
    }, key);
    discovery.matchPending();
    return flight(key.getKey().longValue());
  }

  private void unique(long id, FlightInput r) {
    require(
      count(
        "SELECT COUNT(*) FROM flights WHERE code=? AND departure=? AND id<>?",
        r.code(),
        r.departure(),
        id
      ) == 0,
      "Mã chuyến và giờ khởi hành đã tồn tại."
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác preview trong phạm vi xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán.
  public Object preview(long user, long id, FlightInput r) {
    admin(user);
    mutex.lock();
    var f = flight(id);
    validate(f, r);
    unique(id, r);
    var rows = changesSchedule(f, r)
      ? affected(id)
      : List.<Map<String, Object>>of();
    return Map.of(
      "affected",
      rows,
      "impactToken",
      token(rows),
      "scheduleChanged",
      changesSchedule(f, r),
      "version",
      f.get("version")
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Kiểm tra quyền, version và trạng thái trước khi cập nhật.
  public Object update(long user, long id, FlightInput r) {
    admin(user);
    mutex.lock();
    var f = flight(id);
    validate(f, r);
    unique(id, r);
    boolean changed = changesSchedule(f, r);
    var rows = changed ? affected(id) : List.<Map<String, Object>>of();
    require(
      token(rows).equals(r.impactToken()),
      "Danh sách vé đã thay đổi hoặc chưa xem trước. Hãy xem trước lại rồi xác nhận."
    );
    if (
      r.status().equals("CANCELLED") &&
      !demo &&
      rows.stream().anyMatch(b -> b.get("status").equals("CONFIRMED"))
    ) throw new ResponseStatusException(
      SERVICE_UNAVAILABLE,
      "Không thể hủy chuyến có vé đã trả tiền khi hoàn tiền demo đang tắt."
    );
    db.update(
      "UPDATE flights SET departure=?,arrival=?,price=?,business_price=?,status=?,version=version+1 WHERE id=?",
      r.departure(),
      r.arrival(),
      r.price(),
      r.businessPrice(),
      r.status(),
      id
    );
    db.update(
      "INSERT INTO flight_changes(flight_id,old_departure,old_arrival,new_departure,new_arrival,old_status,new_status,reason,actor_id) VALUES(?,?,?,?,?,?,?,?,?)",
      id,
      time(f.get("departure")),
      time(f.get("arrival")),
      r.departure(),
      r.arrival(),
      f.get("status"),
      r.status(),
      r.reason().strip(),
      user
    );
    long change = db.queryForObject(
      "SELECT MAX(id) FROM flight_changes WHERE flight_id=?",
      Long.class,
      id
    );
    if (changed) {
      for (var b : rows) {
        db.update(
          "UPDATE flight_impacts SET status='SUPERSEDED',responded_at=CURRENT_TIMESTAMP WHERE booking_id=? AND status IN ('PENDING','REBOOK_REQUESTED')",
          b.get("id")
        );
        db.update(
          "INSERT INTO flight_impacts(change_id,booking_id) VALUES(?,?)",
          change,
          b.get("id")
        );
      }
      for (var b : rows) {
        if (
          r.status().equals("CANCELLED") ||
          b.get("status").equals("PENDING_PAYMENT")
        ) refund(b, "Thay đổi chuyến " + r.code() + ": " + r.reason());
        else notifyImpact(
          b,
          "Chuyến " + r.code() + " thay đổi",
          "Lịch bay đã thay đổi: " +
            r.reason() +
            ". Vui lòng chọn chấp nhận, đổi chuyến hoặc hoàn đủ tiền demo."
        );
      }
    }
    discovery.matchPending();
    return detail(user, id);
  }

  private String link(Map<String, Object> b) {
    return b.get("orderId") == null
      ? "/my-trips"
      : "/my-trips/" + b.get("orderId");
  }

  private void notifyImpact(
    Map<String, Object> b,
    String title,
    String message
  ) {
    data.notify(n(b, "userId"), "FLIGHT", title, message, link(b));
    if (b.get("orderId") != null) db.update(
      "INSERT INTO booking_events(order_id,event_type,message) VALUES(?,'FLIGHT_CHANGE',?)",
      b.get("orderId"),
      title
    );
  }

  private void refund(Map<String, Object> b, String reason) {
    if (b.get("orderId") != null) {
      booking.disruptionRefund(
        n(b, "userId"),
        n(b, "orderId"),
        reason.substring(0, Math.min(500, reason.length()))
      );
      return;
    }
    var current = one("SELECT * FROM flight_bookings WHERE id=?", b.get("id"));
    String status = current.get("status").toString();
    if (!Set.of("CONFIRMED", "PENDING_PAYMENT").contains(status)) return;
    if (status.equals("CONFIRMED")) {
      if (!demo) throw new ResponseStatusException(
        SERVICE_UNAVAILABLE,
        "Hoàn tiền demo đang tắt."
      );
      long payment = db.queryForObject(
        "SELECT id FROM payments WHERE booking_id=?",
        Long.class,
        b.get("id")
      );
      db.update(
        "INSERT INTO payment_refunds(payment_id,amount,fee,reference) VALUES(?,?,0,?)",
        payment,
        current.get("total"),
        "DEMO-OPS-" + UUID.randomUUID()
      );
      releaseLegacy(n(current, "flightId"), (int) n(current, "passengers"));
      status = "REFUNDED";
    } else status = "CANCELLED";
    db.update(
      "UPDATE flight_bookings SET status=? WHERE id=?",
      status,
      b.get("id")
    );
    db.update(
      "UPDATE flight_impacts SET status=?,responded_at=CURRENT_TIMESTAMP WHERE booking_id=? AND status IN ('PENDING','REBOOK_REQUESTED')",
      status,
      b.get("id")
    );
    notifyImpact(
      current,
      "Cập nhật vé #" + b.get("id"),
      status.equals("REFUNDED")
        ? "Đã hoàn đủ tiền demo do thay đổi chuyến bay."
        : "Đơn chưa thanh toán đã hủy do thay đổi chuyến bay."
    );
  }

  private void releaseLegacy(long flight, int count) {
    SeatInventory.ensure(db, flight);
    var occupied = db.queryForList(
      "SELECT seat_code FROM flight_seats WHERE flight_id=? AND blocked=TRUE ORDER BY seat_code",
      String.class,
      flight
    );
    require(
      occupied.size() >= count,
      "Tồn ghế vé cũ không khớp; cần đối soát trước khi xử lý."
    );
    for (String seat : occupied.subList(0, count))
      db.update(
        "UPDATE flight_seats SET blocked=FALSE WHERE flight_id=? AND seat_code=?",
        flight,
        seat
      );
    db.update("UPDATE flights SET seats=seats+? WHERE id=?", count, flight);
  }

  // Thực hiện thao tác impacts trong phạm vi xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán.
  public Object impacts(long user, boolean all) {
    if (all) admin(user);
    return data.rows(
      "SELECT i.*,c.flight_id,c.old_departure,c.old_arrival,c.new_departure,c.new_arrival,c.new_status,c.reason,c.created_at,f.code,f.origin,f.destination,b.user_id,b.order_id,b.total,b.passengers,b.cabin,b.status AS booking_status,u.display_name,o.pnr,COALESCE(o.total,b.total) AS refund_total FROM flight_impacts i JOIN flight_changes c ON c.id=i.change_id JOIN flights f ON f.id=c.flight_id JOIN flight_bookings b ON b.id=i.booking_id JOIN app_users u ON u.id=b.user_id LEFT JOIN booking_orders o ON o.id=b.order_id WHERE (?=TRUE OR b.user_id=?) ORDER BY i.id DESC",
      all,
      user
    );
  }

  private Map<String, Object> impact(long id) {
    return one(
      "SELECT i.*,b.user_id,b.order_id,b.flight_id,b.passengers,b.cabin,b.status AS booking_status FROM flight_impacts i JOIN flight_bookings b ON b.id=i.booking_id WHERE i.id=?",
      id
    );
  }

  private void itinerary(
    long order,
    long replaced,
    Map<String, Object> target
  ) {
    var legs = data.rows(
      "SELECT b.id,f.departure,f.arrival FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.order_id=? ORDER BY b.id",
      order
    );
    for (var leg : legs)
      if (n(leg, "id") == replaced) {
        leg.put("departure", target.get("departure"));
        leg.put("arrival", target.get("arrival"));
      }
    if (legs.size() == 2) require(
      time(legs.get(1).get("departure")).isAfter(
        time(legs.get(0).get("arrival")).plusHours(2)
      ),
      "Lịch hai chặng không còn phù hợp; cần chọn chuyến khác hoặc hoàn tiền."
    );
  }

  private void unflown(Map<String, Object> impact) {
    long departed =
      impact.get("orderId") == null
        ? count(
            "SELECT COUNT(*) FROM flights WHERE id=? AND departure<=CURRENT_TIMESTAMP",
            impact.get("flightId")
          )
        : count(
            "SELECT COUNT(*) FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.order_id=? AND f.departure<=CURRENT_TIMESTAMP",
            impact.get("orderId")
          );
    require(
      departed == 0,
      "Đổi/hoàn cả hành trình chỉ áp dụng trước giờ khởi hành của tất cả các chặng; bản demo chưa xử lý hành trình đã bay một phần."
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác respond trong phạm vi xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán.
  public Object respond(long user, long id, Response r) {
    mutex.lock();
    var i = impact(id);
    if (n(i, "userId") != user) throw new ResponseStatusException(
      NOT_FOUND,
      "Không tìm thấy vé của bạn."
    );
    String desired = switch (r.action()) {
      case "ACCEPT" -> "ACCEPTED";
      case "REBOOK" -> "REBOOK_REQUESTED";
      default -> "REFUNDED";
    };
    if (i.get("status").equals(desired)) return impacts(user, false);
    require(
      Set.of("PENDING", "REBOOK_REQUESTED").contains(i.get("status")) &&
        i.get("bookingStatus").equals("CONFIRMED"),
      "Thay đổi này đã xử lý hoặc được thay thế bởi thông báo mới."
    );
    if (!r.action().equals("ACCEPT")) unflown(i);
    if (r.action().equals("ACCEPT")) {
      var f = flight(n(i, "flightId"));
      require(
        Set.of("SCHEDULED", "DELAYED").contains(f.get("status")),
        "Chuyến không còn khả dụng."
      );
      if (i.get("orderId") != null) itinerary(
        n(i, "orderId"),
        n(i, "bookingId"),
        f
      );
    }
    db.update(
      "UPDATE flight_impacts SET customer_note=?,responded_at=CURRENT_TIMESTAMP WHERE id=?",
      r.note() == null ? "" : r.note().strip(),
      id
    );
    if (r.action().equals("REFUND")) refund(
      one("SELECT * FROM flight_bookings WHERE id=?", i.get("bookingId")),
      "Khách chọn hoàn tiền do thay đổi lịch bay"
    );
    else {
      db.update("UPDATE flight_impacts SET status=? WHERE id=?", desired, id);
      notifyImpact(
        i,
        r.action().equals("ACCEPT")
          ? "Đã chấp nhận lịch bay mới"
          : "Đã gửi yêu cầu đổi chuyến",
        r.action().equals("ACCEPT")
          ? "Vé giữ nguyên giá và ghế. Vui lòng kiểm tra lịch trong vé."
          : "Admin sẽ chọn chuyến thay thế cùng tuyến và hạng vé, không thu thêm phí demo."
      );
    }
    return impacts(user, false);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác rebook trong phạm vi xử lý quản trị chuyến bay, giá hạng ghế, sơ đồ ghế, đổi lịch và tác động đến vé đã bán.
  public Object rebook(long user, long id, Rebook r) {
    admin(user);
    mutex.lock();
    var i = impact(id);
    if (
      i.get("status").equals("REBOOKED") &&
      i.get("replacementFlightId") instanceof Number f &&
      f.longValue() == r.flightId()
    ) return impacts(user, true);
    require(
      i.get("status").equals("REBOOK_REQUESTED") &&
        i.get("bookingStatus").equals("CONFIRMED"),
      "Khách chưa yêu cầu đổi chuyến hoặc yêu cầu đã được xử lý."
    );
    unflown(i);
    var old = flight(n(i, "flightId"));
    var target = flight(r.flightId());
    int passengers = (int) n(i, "passengers");
    require(
      n(old, "id") != r.flightId() &&
        old.get("origin").equals(target.get("origin")) &&
        old.get("destination").equals(target.get("destination")),
      "Chọn chuyến khác cùng tuyến."
    );
    require(
      Set.of("SCHEDULED", "DELAYED").contains(target.get("status")) &&
        time(target.get("departure")).isAfter(
          OffsetDateTime.now().plusHours(1)
        ),
      "Chuyến thay thế phải mở bán và còn ít nhất 1 giờ."
    );
    require(n(target, "seats") >= passengers, "Chuyến thay thế không đủ ghế.");
    SeatInventory.ensure(db, r.flightId());
    var free = db.queryForList(
      "SELECT seat_code FROM flight_seats WHERE flight_id=? AND cabin=? AND blocked=FALSE AND order_id IS NULL ORDER BY LENGTH(seat_code),seat_code",
      String.class,
      r.flightId(),
      i.get("cabin")
    );
    require(free.size() >= passengers, "Không đủ ghế cùng hạng vé.");
    if (i.get("orderId") != null) {
      itinerary(n(i, "orderId"), n(i, "bookingId"), target);
      db.update(
        "UPDATE flight_seats SET order_id=NULL WHERE flight_id=? AND order_id=?",
        i.get("flightId"),
        i.get("orderId")
      );
      db.update(
        "DELETE FROM passenger_seats WHERE booking_id=?",
        i.get("bookingId")
      );
      for (int j = 0; j < passengers; j++) {
        db.update(
          "UPDATE flight_seats SET order_id=? WHERE flight_id=? AND seat_code=?",
          i.get("orderId"),
          r.flightId(),
          free.get(j)
        );
        db.update(
          "INSERT INTO passenger_seats(booking_id,passenger_index,seat_code) VALUES(?,?,?)",
          i.get("bookingId"),
          j,
          free.get(j)
        );
      }
      db.update(
        "UPDATE flights SET seats=seats+? WHERE id=?",
        passengers,
        i.get("flightId")
      );
    } else {
      releaseLegacy(n(i, "flightId"), passengers);
      for (String seat : free.subList(0, passengers))
        db.update(
          "UPDATE flight_seats SET blocked=TRUE WHERE flight_id=? AND seat_code=?",
          r.flightId(),
          seat
        );
    }
    db.update(
      "UPDATE flights SET seats=seats-? WHERE id=?",
      passengers,
      r.flightId()
    );
    db.update(
      "UPDATE flight_bookings SET flight_id=? WHERE id=?",
      r.flightId(),
      i.get("bookingId")
    );
    db.update(
      "UPDATE flight_impacts SET status='REBOOKED',replacement_flight_id=?,responded_at=CURRENT_TIMESTAMP WHERE id=?",
      r.flightId(),
      id
    );
    notifyImpact(
      i,
      "Đã đổi sang chuyến " + target.get("code"),
      "Giá vé giữ nguyên. Ghế được cấp lại cùng hạng. Kiểm tra giờ bay mới và lịch xe đưa đón trong vé."
    );
    return impacts(user, true);
  }
}
