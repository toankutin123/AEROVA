package com.airline.service.payment;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.dto.booking.LegacyBookingDtos.Booking;
import com.airline.service.common.CommerceSupport;
import com.airline.service.driver.DriverInsightsService;
import com.airline.service.flight.SeatInventory;
import com.airline.service.transfer.TransferService;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * LỚP SERVICE / NGHIỆP VỤ: PaymentService.
 *
 * <p>Xử lý thanh toán booking, chống thanh toán lặp, đối soát số tiền và hoàn tiền.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class PaymentService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;
  private final JdbcTemplate db;
  private final TransferService transfers;
  private final boolean demoPayments;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public PaymentService(
    CommerceSupport data,
    JdbcTemplate db,
    TransferService transfers,
    @Value("${app.demo-payments:false}") boolean enabled
  ) {
    this.data = data;
    this.db = db;
    this.transfers = transfers;
    this.demoPayments = enabled;
  }

  // Thực hiện thao tác config trong phạm vi xử lý thanh toán booking, chống thanh toán lặp, đối soát số tiền và hoàn tiền.
  public Map<String, Object> config() {
    return Map.of("demoPayments", demoPayments, "timezone", ZONE.toString());
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Kiểm tra đơn/số tiền rồi ghi nhận giao dịch thanh toán idempotent.
  public Object pay(
    long user,
    String type,
    long id,
    String method,
    String outcome
  ) {
    if (!demoPayments) throw error(
      SERVICE_UNAVAILABLE,
      "Thanh toán demo đang tắt. Chưa cấu hình cổng thanh toán thật."
    );
    transfers.lock();
    boolean flight = type.equals("FLIGHT");
    var target = data.one(
      flight
        ? "SELECT * FROM flight_bookings WHERE id=? AND user_id=? FOR UPDATE"
        : "SELECT * FROM transfer_requests WHERE id=? AND customer_id=? FOR UPDATE",
      id,
      user
    );
    if (flight && target.get("orderId") != null) throw error(
      CONFLICT,
      "Đơn Booking V2 phải được thanh toán cùng toàn bộ hành trình tại trang chi tiết vé."
    );
    String column = flight ? "booking_id" : "transfer_id";
    var paid = data.rows("SELECT * FROM payments WHERE " + column + "=?", id);
    if (!paid.isEmpty()) return paid.get(0); // Idempotent: one successful payment per order.
    if (flight) {
      if (!"PENDING_PAYMENT".equals(target.get("status"))) throw error(
        CONFLICT,
        "Đơn không thể thanh toán."
      );
      var f = data.one(
        "SELECT * FROM flights WHERE id=? FOR UPDATE",
        target.get("flightId")
      );
      if (
        !Set.of("SCHEDULED", "DELAYED").contains(f.get("status")) ||
        !OffsetDateTime.parse(f.get("departure").toString()).isAfter(
          OffsetDateTime.now()
        )
      ) throw error(CONFLICT, "Chuyến bay không còn mở bán.");
      if (number(f, "seats") < number(target, "passengers")) throw error(
        CONFLICT,
        "Chuyến bay đã hết ghế. Hãy chọn chuyến khác."
      );
    } else if (!"COMPLETED".equals(target.get("status"))) throw error(
      CONFLICT,
      "Thanh toán chuyến xe sau khi tài xế hoàn thành chuyến."
    );
    if (!"SUCCESS".equals(outcome)) {
      data.notify(
        user,
        "PAYMENT",
        "Thanh toán chưa thành công",
        "Đơn #" +
          id +
          ": " +
          ("CANCELLED".equals(outcome)
            ? "bạn đã hủy thao tác."
            : "giao dịch mô phỏng thất bại. Có thể thử lại."),
        flight ? "/my-trips" : "/transfers/" + id
      );
      return Map.of(
        "status",
        outcome,
        "message",
        "Chưa ghi nhận doanh thu; bạn có thể thử lại."
      );
    }
    long amount = number(target, flight ? "total" : "price");
    String ref = "DEMO-" + UUID.randomUUID();
    db.update(
      "INSERT INTO payments(user_id," +
        column +
        ",amount,method,status,reference) VALUES(?,?,?,?,'SUCCEEDED',?)",
      user,
      id,
      amount,
      method,
      ref
    );
    if (flight) {
      SeatInventory.reserveLegacy(
        db,
        number(target, "flightId"),
        ((Number) target.get("passengers")).intValue()
      );
      db.update(
        "UPDATE flights SET seats=seats-? WHERE id=?",
        target.get("passengers"),
        target.get("flightId")
      );
      db.update("UPDATE flight_bookings SET status='CONFIRMED' WHERE id=?", id);
    } else if (target.get("driverId") instanceof Number driver) {
      DriverInsightsService.log(
        db,
        driver.longValue(),
        id,
        "PAYMENT",
        "Khách đã thanh toán demo " + amount + " VNĐ"
      );
    }
    data.notify(
      user,
      "PAYMENT",
      "Thanh toán demo thành công",
      "Đã ghi nhận " +
        amount +
        " VNĐ cho đơn #" +
        id +
        ". Không trừ tiền thật.",
      flight ? "/my-trips" : "/transfers/" + id
    );
    return data.one("SELECT * FROM payments WHERE reference=?", ref);
  }

  // Thực hiện thao tác payments trong phạm vi xử lý thanh toán booking, chống thanh toán lặp, đối soát số tiền và hoàn tiền.
  public Object payments() {
    var all = data.rows(
      "SELECT p.*,b.order_id,u.display_name,COALESCE(r.amount,0) AS refunded_amount,r.refunded_at FROM payments p JOIN app_users u ON u.id=p.user_id LEFT JOIN flight_bookings b ON b.id=p.booking_id LEFT JOIN payment_refunds r ON r.payment_id=p.id WHERE p.status='SUCCEEDED' ORDER BY p.paid_at DESC"
    );
    all.addAll(
      data.rows(
        "SELECT -p.id AS id,p.user_id,p.holiday_order_id,p.amount,p.method,p.status,p.reference,p.paid_at,p.refunded_at,u.display_name,CASE WHEN p.refunded_at IS NULL THEN 0 ELSE p.amount END AS refunded_amount FROM holiday_payments p JOIN app_users u ON u.id=p.user_id WHERE p.status='SUCCEEDED'"
      )
    );
    all.sort((a, b) ->
      OffsetDateTime.parse(b.get("paidAt").toString()).compareTo(
        OffsetDateTime.parse(a.get("paidAt").toString())
      )
    );
    return all;
  }
}
