package com.airline.service.booking;

import static org.springframework.http.HttpStatus.*;

import com.airline.dto.booking.BookingV2Dtos.Cancel;
import com.airline.dto.booking.BookingV2Dtos.Hold;
import com.airline.dto.booking.BookingV2Dtos.Leg;
import com.airline.dto.booking.BookingV2Dtos.Passenger;
import com.airline.dto.booking.BookingV2Dtos.Pay;
import com.airline.service.common.CommerceSupport;
import com.airline.service.flight.SeatInventory;
import com.airline.service.promotion.VoucherService;
import com.airline.service.security.DocumentCrypto;
import com.airline.service.transfer.TransferService;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.security.MessageDigest;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: BookingV2Service.
 *
 * <p>Xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class BookingV2Service {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final CommerceSupport data;
  private final TransferService mutex;
  private final DocumentCrypto crypto;
  private final ObjectMapper json;
  private final boolean demo;
  private final FlightTicketService tickets;
  private final VoucherService vouchers;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public BookingV2Service(
    JdbcTemplate db,
    CommerceSupport data,
    TransferService mutex,
    DocumentCrypto crypto,
    ObjectMapper json,
    FlightTicketService tickets,
    VoucherService vouchers,
    @Value("${app.demo-payments:false}") boolean demo
  ) {
    this.db = db;
    this.data = data;
    this.mutex = mutex;
    this.crypto = crypto;
    this.json = json;
    this.demo = demo;
    this.tickets = tickets;
    this.vouchers = vouchers;
  }

  private long n(Map<String, Object> r, String k) {
    return ((Number) r.get(k)).longValue();
  }

  private Map<String, Object> one(String sql, Object... args) {
    var rows = data.rows(sql, args);
    if (rows.isEmpty()) throw new ResponseStatusException(
      NOT_FOUND,
      "Không tìm thấy đơn vé hoặc chuyến bay."
    );
    return rows.get(0);
  }

  private OffsetDateTime time(Object value) {
    return OffsetDateTime.parse(value.toString());
  }

  private void require(boolean condition, String message) {
    if (!condition) throw new ResponseStatusException(CONFLICT, message);
  }

  private boolean admin(long user) {
    return (
      db.queryForObject(
        "SELECT COUNT(*) FROM app_users WHERE id=? AND role='ADMIN' AND enabled=TRUE",
        Integer.class,
        user
      ) > 0
    );
  }

  private Map<String, Object> owned(long user, long id, boolean allowAdmin) {
    return one(
      "SELECT * FROM booking_orders WHERE id=? AND (user_id=? OR ?=TRUE)",
      id,
      user,
      allowAdmin && admin(user)
    );
  }

  private void event(long id, String type, String message) {
    db.update(
      "INSERT INTO booking_events(order_id,event_type,message) VALUES(?,?,?)",
      id,
      type,
      message
    );
  }

  // Lấy danh sách trong phạm vi quyền của người gọi.
  public Object list(long user, boolean all) {
    if (all && !admin(user)) throw new ResponseStatusException(
      FORBIDDEN,
      "Chỉ quản trị viên được xem toàn bộ đơn vé."
    );
    tickets.backfill();
    var orders = data.rows(
      "SELECT o.id,o.pnr,o.status,o.total,o.expires_at,o.created_at,o.contact_name,(SELECT COUNT(*) FROM flight_bookings b WHERE b.order_id=o.id) AS leg_count FROM booking_orders o WHERE (?=TRUE OR o.user_id=?) ORDER BY o.created_at DESC",
      all,
      user
    );
    for (var o : orders)
      o.put(
        "ticketNumbers",
        tickets.numbers(((Number) o.get("id")).longValue())
      );
    return orders;
  }

  // Thực hiện thao tác detail trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Map<String, Object> detail(long user, long id) {
    var o = owned(user, id, true);
    tickets.issue(id);
    o.remove("requestHash");
    o.remove("requestKey");
    var legs = data.rows(
      "SELECT b.id,b.flight_id,b.passengers,b.total,b.status,b.cabin,f.code,f.origin,f.destination,f.departure,f.arrival,p.reference AS payment_reference,p.paid_at FROM flight_bookings b JOIN flights f ON f.id=b.flight_id LEFT JOIN payments p ON p.booking_id=b.id WHERE b.order_id=? ORDER BY f.departure",
      id
    );
    for (var leg : legs)
      leg.put(
        "seats",
        data.rows(
          "SELECT passenger_index,seat_code FROM passenger_seats WHERE booking_id=? ORDER BY passenger_index",
          leg.get("id")
        )
      );
    for (var leg : legs)
      leg.put(
        "tickets",
        tickets.forBooking(((Number) leg.get("id")).longValue())
      );
    o.put("legs", legs);
    var passengers = data.rows(
      "SELECT passenger_index,full_name,date_of_birth,gender FROM booking_passengers WHERE order_id=? ORDER BY passenger_index",
      id
    );
    o.put("passengers", passengers);
    o.put("voucher", vouchers.forOrder("FLIGHT", id));
    o.put(
      "events",
      data.rows(
        "SELECT event_type,message,created_at FROM booking_events WHERE order_id=? ORDER BY created_at,id",
        id
      )
    );
    o.put(
      "refunds",
      data.rows(
        "SELECT r.amount,r.fee,r.reference,r.refunded_at FROM payment_refunds r JOIN payments p ON p.id=r.payment_id JOIN flight_bookings b ON b.id=p.booking_id WHERE b.order_id=?",
        id
      )
    );
    o.put("cancellation", cancellationQuote(o, legs));
    boolean needsResponse =
      db.queryForObject(
        "SELECT COUNT(*) FROM flight_impacts i JOIN flight_bookings b ON b.id=i.booking_id WHERE b.order_id=? AND i.status IN ('PENDING','REBOOK_REQUESTED')",
        Long.class,
        id
      ) > 0;
    o.put("needsResponse", needsResponse);
    if (needsResponse) o.put(
      "cancellation",
      Map.of(
        "allowed",
        false,
        "fee",
        0,
        "refund",
        n(o, "total"),
        "policy",
        "Vé đang có thay đổi lịch bay. Dùng lựa chọn Hoàn đủ tiền demo ở phần cập nhật lịch bay phía trên để hủy miễn phí toàn bộ hành trình chưa bay."
      )
    );
    o.put("demoPayments", demo);
    if (!"CONFIRMED".equals(o.get("status"))) o.remove("ticketToken");
    return o;
  }

  private Map<String, Object> cancellationQuote(
    Map<String, Object> order,
    List<Map<String, Object>> legs
  ) {
    String status = order.get("status").toString();
    boolean pending = status.equals("PENDING_PAYMENT");
    long hours = legs.isEmpty()
      ? 0
      : Duration.between(
          OffsetDateTime.now(),
          time(legs.get(0).get("departure"))
        ).toHours();
    boolean allowed = pending || (status.equals("CONFIRMED") && hours >= 4);
    long fee = 0;
    if (!pending) for (var leg : legs) {
      long percent =
        hours < 24 ? 50 : "BUSINESS".equals(leg.get("cabin")) ? 10 : 20;
      fee += (n(leg, "total") * percent) / 100;
    }
    return Map.of(
      "allowed",
      allowed,
      "fee",
      pending ? 0 : fee,
      "refund",
      pending ? 0 : n(order, "total") - fee,
      "policy",
      "Hủy cả hành trình. Trước 24 giờ: phí Economy 20%, Business 10%; từ 4–24 giờ: 50%. Không hủy khi còn dưới 4 giờ. Đơn chưa thanh toán hủy miễn phí. Áp dụng cho demo."
    );
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác seats trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Object seats(long flight) {
    mutex.lock();
    one("SELECT id FROM flights WHERE id=?", flight);
    SeatInventory.ensure(db, flight);
    return data.rows(
      "SELECT seat_code,cabin,(blocked=TRUE OR order_id IS NOT NULL) AS occupied FROM flight_seats WHERE flight_id=? ORDER BY LENGTH(seat_code),seat_code",
      flight
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác hold trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Object hold(long user, Hold request) {
    mutex.lock();
    String hash;
    try {
      hash = HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          json.writeValueAsBytes(request)
        )
      );
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
    var existing = data.rows(
      "SELECT * FROM booking_orders WHERE user_id=? AND request_key=?",
      user,
      request.requestKey()
    );
    if (!existing.isEmpty()) {
      require(
        hash.equals(existing.get(0).get("requestHash")),
        "Mã yêu cầu đã được dùng cho nội dung khác."
      );
      return detail(user, n(existing.get(0), "id"));
    }
    require(
      new HashSet<>(
        request
          .passengers()
          .stream()
          .map(p -> p.documentNumber().toUpperCase(Locale.ROOT))
          .toList()
      ).size() == request.passengers().size(),
      "Giấy tờ hành khách bị trùng."
    );
    require(
      new HashSet<>(
        request.legs().stream().map(Leg::flightId).toList()
      ).size() == request.legs().size(),
      "Không thể chọn cùng chuyến bay cho cả hai chặng."
    );
    var flights = new ArrayList<Map<String, Object>>();
    long total = 0;
    int count = request.passengers().size();
    for (var leg : request.legs()) {
      var f = one(
        "SELECT * FROM flights WHERE id=? FOR UPDATE",
        leg.flightId()
      );
      require(
        Set.of("SCHEDULED", "DELAYED").contains(f.get("status")) &&
          time(f.get("departure")).isAfter(OffsetDateTime.now().plusHours(1)),
        "Chỉ đặt chuyến mở bán, khởi hành sau ít nhất 1 giờ."
      );
      require(
        !f.get("origin").equals(f.get("destination")),
        "Điểm đi và điểm đến phải khác nhau."
      );
      require(n(f, "seats") >= count, "Không còn đủ ghế trên chuyến bay.");
      for (var p : request.passengers())
        require(
          !p
            .dateOfBirth()
            .isAfter(time(f.get("departure")).toLocalDate().minusYears(2)),
          "Bản demo hỗ trợ hành khách từ 2 tuổi, mỗi người một ghế."
        );
      require(
        leg.seats().size() == count &&
          new HashSet<>(leg.seats()).size() == count,
        "Chọn đúng một ghế khác nhau cho mỗi hành khách."
      );
      SeatInventory.ensure(db, leg.flightId());
      for (String seat : leg.seats())
        require(
          db.queryForObject(
            "SELECT COUNT(*) FROM flight_seats WHERE flight_id=? AND seat_code=? AND cabin=? AND blocked=FALSE AND order_id IS NULL",
            Integer.class,
            leg.flightId(),
            seat,
            leg.cabin()
          ) == 1,
          "Ghế " +
            seat +
            " đã có người giữ hoặc không đúng hạng vé. Hãy chọn lại."
        );
      flights.add(f);
      total += price(f, leg.cabin()) * count;
    }
    if (flights.size() == 2) {
      var a = flights.get(0);
      var b = flights.get(1);
      require(
        a.get("origin").equals(b.get("destination")) &&
          a.get("destination").equals(b.get("origin")) &&
          time(b.get("departure")).isAfter(time(a.get("arrival")).plusHours(2)),
        "Chuyến về phải ngược tuyến và khởi hành sau khi chuyến đi đến ít nhất 2 giờ."
      );
    }
    String pnr = UUID.randomUUID()
      .toString()
      .replace("-", "")
      .substring(0, 10)
      .toUpperCase(Locale.ROOT);
    db.update(
      "INSERT INTO booking_orders(user_id,pnr,request_key,request_hash,status,total,expires_at,contact_name,contact_email,contact_phone,ticket_token) VALUES(?,?,?,?,'PENDING_PAYMENT',?,?,?,?,?,?)",
      user,
      pnr,
      request.requestKey(),
      hash,
      total,
      OffsetDateTime.now().plusMinutes(15),
      request.contactName().strip(),
      request.contactEmail().strip(),
      request.contactPhone().strip(),
      UUID.randomUUID().toString().replace("-", "")
    );
    long id = db.queryForObject(
      "SELECT id FROM booking_orders WHERE pnr=?",
      Long.class,
      pnr
    );
    for (int i = 0; i < count; i++) {
      var p = request.passengers().get(i);
      db.update(
        "INSERT INTO booking_passengers(order_id,passenger_index,full_name,date_of_birth,gender,document_encrypted) VALUES(?,?,?,?,?,?)",
        id,
        i,
        p.fullName().strip(),
        p.dateOfBirth(),
        p.gender(),
        crypto.encrypt(p.documentNumber().toUpperCase(Locale.ROOT))
      );
    }
    for (int i = 0; i < flights.size(); i++) {
      var leg = request.legs().get(i);
      long amount = price(flights.get(i), leg.cabin()) * count;
      db.update(
        "INSERT INTO flight_bookings(user_id,flight_id,passengers,total,request_key,order_id,cabin) VALUES(?,?,?,?,?,?,?)",
        user,
        leg.flightId(),
        count,
        amount,
        "v2-" + pnr + "-" + i,
        id,
        leg.cabin()
      );
      long booking = db.queryForObject(
        "SELECT id FROM flight_bookings WHERE order_id=? AND flight_id=?",
        Long.class,
        id,
        leg.flightId()
      );
      for (int j = 0; j < count; j++) {
        db.update(
          "UPDATE flight_seats SET order_id=? WHERE flight_id=? AND seat_code=?",
          id,
          leg.flightId(),
          leg.seats().get(j)
        );
        db.update(
          "INSERT INTO passenger_seats(booking_id,passenger_index,seat_code) VALUES(?,?,?)",
          booking,
          j,
          leg.seats().get(j)
        );
      }
      db.update(
        "UPDATE flights SET seats=seats-? WHERE id=?",
        count,
        leg.flightId()
      );
    }
    event(id, "HELD", "Đã giữ ghế trong 15 phút.");
    data.notify(
      user,
      "FLIGHT",
      "Giữ chỗ " + pnr,
      "Vui lòng thanh toán trong 15 phút để xác nhận vé.",
      "/my-trips/" + id
    );
    return detail(user, id);
  }

  // Thực hiện thao tác price trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public static long price(long base, String cabin) {
    return cabin.equals("BUSINESS") ? (base * 180) / 100 : base;
  }

  // Thực hiện thao tác price trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public static long price(Map<String, Object> flight, String cabin) {
    if (
      cabin.equals("BUSINESS") &&
      flight.get("businessPrice") instanceof Number p
    ) return p.longValue();
    return price(((Number) flight.get("price")).longValue(), cabin);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Kiểm tra đơn/số tiền rồi ghi nhận giao dịch thanh toán idempotent.
  public Object pay(long user, long id, Pay request) {
    requireDemo();
    mutex.lock();
    var o = owned(user, id, false);
    if ("CONFIRMED".equals(o.get("status"))) return detail(user, id);
    require(
      "PENDING_PAYMENT".equals(o.get("status")) &&
        time(o.get("expiresAt")).isAfter(OffsetDateTime.now()),
      "Đơn đã hết hạn, bị hủy hoặc không thể thanh toán. Hãy đặt lại."
    );
    var legs = data.rows(
      "SELECT b.*,f.status AS flight_status,f.departure FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.order_id=?",
      id
    );
    for (var leg : legs)
      require(
        Set.of("SCHEDULED", "DELAYED").contains(leg.get("flightStatus")) &&
          time(leg.get("departure")).isAfter(OffsetDateTime.now()),
        "Chuyến bay không còn mở bán."
      );
    if (!request.outcome().equals("SUCCESS")) {
      event(
        id,
        "PAYMENT_" + request.outcome(),
        "Thanh toán demo chưa thành công; thời hạn giữ ghế không thay đổi."
      );
      data.notify(
        user,
        "PAYMENT",
        "Thanh toán chưa thành công · " + o.get("pnr"),
        "Bạn có thể thử lại trước khi hết hạn giữ ghế.",
        "/my-trips/" + id
      );
      return detail(user, id);
    }
    for (var leg : legs)
      db.update(
        "INSERT INTO payments(user_id,booking_id,amount,method,status,reference) VALUES(?,?,?,?,'SUCCEEDED',?)",
        user,
        leg.get("id"),
        leg.get("total"),
        request.method(),
        "DEMO-V2-" + UUID.randomUUID()
      );
    db.update(
      "UPDATE flight_bookings SET status='CONFIRMED' WHERE order_id=?",
      id
    );
    db.update(
      "UPDATE booking_orders SET status='CONFIRMED',updated_at=CURRENT_TIMESTAMP WHERE id=?",
      id
    );
    tickets.issue(id);
    event(
      id,
      "CONFIRMED",
      "Thanh toán demo thành công, vé điện tử đã sẵn sàng."
    );
    data.notify(
      user,
      "PAYMENT",
      "Vé đã xác nhận · " + o.get("pnr"),
      "Vé QR của bạn đã sẵn sàng. Đây là vé mô phỏng.",
      "/my-trips/" + id
    );
    return detail(user, id);
  }

  private void requireDemo() {
    if (!demo) throw new ResponseStatusException(
      SERVICE_UNAVAILABLE,
      "Thanh toán và hoàn tiền demo đang tắt."
    );
  }

  private void release(long id) {
    for (var leg : data.rows(
      "SELECT flight_id,passengers FROM flight_bookings WHERE order_id=?",
      id
    )) {
      db.update(
        "UPDATE flights SET seats=seats+? WHERE id=?",
        leg.get("passengers"),
        leg.get("flightId")
      );
      db.update(
        "UPDATE flight_seats SET order_id=NULL WHERE flight_id=? AND order_id=?",
        leg.get("flightId"),
        id
      );
    }
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Hủy đối tượng nếu trạng thái hiện tại cho phép và xử lý tiền/ghế liên quan.
  public Object cancel(long user, long id, Cancel request) {
    mutex.lock();
    owned(user, id, false);
    require(
      db.queryForObject(
        "SELECT COUNT(*) FROM flight_impacts i JOIN flight_bookings b ON b.id=i.booking_id WHERE b.order_id=? AND i.status IN ('PENDING','REBOOK_REQUESTED')",
        Long.class,
        id
      ) == 0,
      "Vé đang đổi lịch: dùng lựa chọn hoàn đủ tiền trong phần cập nhật lịch bay."
    );
    return cancelInternal(user, id, request, false);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác disruptionRefund trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Object disruptionRefund(long user, long id, String reason) {
    return cancelInternal(user, id, new Cancel(reason), true);
  }

  private Object cancelInternal(
    long user,
    long id,
    Cancel request,
    boolean disruption
  ) {
    mutex.lock();
    var o = owned(user, id, false);
    String status = o.get("status").toString();
    if (
      Set.of("CANCELLED", "REFUNDED", "EXPIRED").contains(status)
    ) return detail(user, id);
    var legs = data.rows(
      "SELECT b.*,f.departure FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.order_id=? ORDER BY f.departure",
      id
    );
    var quote = cancellationQuote(o, legs);
    require(
      disruption || Boolean.TRUE.equals(quote.get("allowed")),
      "Không thể hủy khi còn dưới 4 giờ trước giờ khởi hành hoặc trạng thái không hợp lệ."
    );
    String next = "CANCELLED";
    if (status.equals("CONFIRMED")) {
      requireDemo();
      next = "REFUNDED";
      long hours = Duration.between(
        OffsetDateTime.now(),
        time(legs.get(0).get("departure"))
      ).toHours();
      for (var leg : legs) {
        long percent = disruption
            ? 0
            : hours < 24
              ? 50
              : "BUSINESS".equals(leg.get("cabin"))
                ? 10
                : 20,
          amount = n(leg, "total"),
          fee = (amount * percent) / 100;
        long payment = db.queryForObject(
          "SELECT id FROM payments WHERE booking_id=?",
          Long.class,
          leg.get("id")
        );
        db.update(
          "INSERT INTO payment_refunds(payment_id,amount,fee,reference) VALUES(?,?,?,?)",
          payment,
          amount - fee,
          fee,
          "DEMO-REFUND-" + UUID.randomUUID()
        );
      }
    }
    release(id);
    db.update("UPDATE flight_bookings SET status=? WHERE order_id=?", next, id);
    db.update(
      "UPDATE booking_orders SET status=?,cancellation_reason=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
      next,
      request.reason().strip(),
      id
    );
    db.update(
      "UPDATE flight_impacts SET status=?,responded_at=CURRENT_TIMESTAMP WHERE booking_id IN (SELECT id FROM flight_bookings WHERE order_id=?) AND status IN ('PENDING','REBOOK_REQUESTED')",
      next,
      id
    );
    event(
      id,
      next,
      next.equals("REFUNDED")
        ? disruption
          ? "Hoàn đủ tiền demo do thay đổi chuyến bay, không thu phí."
          : "Đã hoàn tiền demo sau khi trừ phí theo chính sách."
        : "Đã hủy miễn phí và trả ghế."
    );
    data.notify(
      user,
      "FLIGHT",
      "Cập nhật đơn " + o.get("pnr"),
      next.equals("REFUNDED")
        ? "Vé đã hủy và hoàn tiền demo. QR không còn hiệu lực."
        : "Đã hủy giữ chỗ.",
      "/my-trips/" + id
    );
    return detail(user, id);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Tìm và xử lý các đơn đã hết thời gian giữ chỗ.
  public void expireDue() {
    mutex.lock();
    for (var o : data.rows(
      "SELECT id,user_id,pnr FROM booking_orders WHERE status='PENDING_PAYMENT' AND expires_at<=CURRENT_TIMESTAMP"
    )) {
      long id = n(o, "id");
      release(id);
      db.update(
        "UPDATE booking_orders SET status='EXPIRED',updated_at=CURRENT_TIMESTAMP WHERE id=?",
        id
      );
      db.update(
        "UPDATE flight_bookings SET status='EXPIRED' WHERE order_id=?",
        id
      );
      event(id, "EXPIRED", "Hết thời hạn thanh toán, ghế đã được mở lại.");
      data.notify(
        n(o, "userId"),
        "FLIGHT",
        "Hết hạn giữ chỗ · " + o.get("pnr"),
        "Bạn có thể chọn chuyến và đặt lại.",
        "/my-trips/" + id
      );
    }
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác randomDemo trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Object randomDemo(long user, String requestKey) {
    if (!admin(user)) throw new ResponseStatusException(
      FORBIDDEN,
      "Chỉ admin được tạo vé demo."
    );
    requireDemo();
    mutex.lock();
    expireDue();
    String key = "admin-demo-" + requestKey;
    var prior = data.rows(
      "SELECT id FROM booking_orders WHERE user_id=? AND request_key=?",
      user,
      key
    );
    if (!prior.isEmpty()) return detail(user, n(prior.get(0), "id"));
    var flights = data.rows(
      "SELECT * FROM flights WHERE status IN ('SCHEDULED','DELAYED') AND seats>0 AND departure>? AND origin<>destination",
      OffsetDateTime.now().plusHours(2)
    );
    Collections.shuffle(flights);
    for (var flight : flights) {
      long fid = n(flight, "id");
      SeatInventory.ensure(db, fid);
      var free = data.rows(
        "SELECT seat_code,cabin FROM flight_seats WHERE flight_id=? AND blocked=FALSE AND order_id IS NULL",
        fid
      );
      if (free.isEmpty()) continue;
      var seat = free.get(
        new java.security.SecureRandom().nextInt(free.size())
      );
      var account = one(
        "SELECT display_name,email,phone FROM app_users WHERE id=?",
        user
      );
      var passenger = new Passenger(
        "Hành Khách Demo",
        LocalDate.of(1998, 6, 15),
        "OTHER",
        "DEMO" + UUID.randomUUID().toString().replace("-", "").substring(0, 12)
      );
      var request = new Hold(
        key,
        account.get("displayName").toString(),
        account.get("email").toString(),
        "0900000000",
        List.of(passenger),
        List.of(
          new Leg(
            fid,
            seat.get("cabin").toString(),
            List.of(seat.get("seatCode").toString())
          )
        )
      );
      var order = (Map<?, ?>) hold(user, request);
      long id = ((Number) order.get("id")).longValue();
      event(
        id,
        "DEMO_CREATED",
        "Admin tạo 1 vé demo ngẫu nhiên; sử dụng dữ liệu hành khách giả."
      );
      return pay(user, id, new Pay("DEMO_BANK", "SUCCESS"));
    }
    throw new ResponseStatusException(
      CONFLICT,
      "Không có chuyến mở bán còn ghế, khởi hành sau 2 giờ. Hãy tạo chuyến bay rồi thử lại."
    );
  }

  // Thực hiện thao tác verifyNumber trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Object verifyNumber(long user, String number) {
    tickets.backfill();
    var t = one(
      "SELECT t.ticket_number,t.booking_id,t.passenger_index,o.id,o.ticket_token FROM flight_tickets t JOIN flight_bookings b ON b.id=t.booking_id JOIN booking_orders o ON o.id=b.order_id WHERE t.ticket_number=? AND (o.user_id=? OR ?=TRUE)",
      number.strip().toUpperCase(Locale.ROOT),
      user,
      admin(user)
    );
    var result = new LinkedHashMap<String, Object>(
      (Map<String, Object>) verify(user, t.get("ticketToken").toString())
    );
    result.put("ticketNumber", t.get("ticketNumber"));
    result.put("orderId", t.get("id"));
    return result;
  }

  // Thực hiện thao tác verify trong phạm vi xử lý toàn bộ vòng đời đặt vé V2: giữ ghế, hành khách, giá, thanh toán, đổi chuyến và hết hạn.
  public Object verify(long user, String token) {
    var o = one(
      "SELECT id,user_id,pnr,status FROM booking_orders WHERE ticket_token=? AND (user_id=? OR ?=TRUE)",
      token,
      user,
      admin(user)
    );
    boolean needsResponse =
      db.queryForObject(
        "SELECT COUNT(*) FROM flight_impacts i JOIN flight_bookings b ON b.id=i.booking_id WHERE b.order_id=? AND i.status IN ('PENDING','REBOOK_REQUESTED')",
        Long.class,
        o.get("id")
      ) > 0;
    return Map.of(
      "pnr",
      o.get("pnr"),
      "status",
      o.get("status"),
      "valid",
      "CONFIRMED".equals(o.get("status")) && !needsResponse,
      "needsResponse",
      needsResponse,
      "demo",
      true
    );
  }
}
