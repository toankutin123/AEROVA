package com.airline.service.holidays;

import static org.springframework.http.HttpStatus.*;

import com.airline.dto.holidays.HolidayDtos.SavePlanRequest;
import com.airline.dto.holidays.HolidayOrderDtos.Create;
import com.airline.dto.holidays.HolidayOrderDtos.Pay;
import com.airline.service.common.CommerceSupport;
import com.airline.service.promotion.VoucherService;
import com.airline.service.transfer.TransferService;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: HolidayOrderService.
 *
 * <p>Xử lý tạo đơn combo, snapshot giá, thanh toán, hết hạn, hủy và hoàn tiền.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class HolidayOrderService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final HolidayService holidays;
  private final CommerceSupport commerce;
  private final TransferService transfers;
  private final boolean enabled;
  private final VoucherService vouchers;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public HolidayOrderService(
    JdbcTemplate d,
    HolidayService h,
    CommerceSupport c,
    TransferService t,
    VoucherService vouchers,
    @Value("${app.demo-payments:false}") boolean e
  ) {
    db = d;
    holidays = h;
    commerce = c;
    transfers = t;
    this.vouchers = vouchers;
    enabled = e;
  }

  private void expire() {
    db.update(
      "UPDATE holiday_orders SET status='EXPIRED',updated_at=CURRENT_TIMESTAMP WHERE status='PENDING_PAYMENT' AND (expires_at<=CURRENT_TIMESTAMP OR departure_date<?)",
      CommerceSupport.today()
    );
  }

  private Map<String, Object> order(long user, long id, boolean admin) {
    var found = commerce.rows(
      "SELECT o.id,o.user_id,o.package_id,o.total,o.status,o.contact_name,o.contact_email,o.contact_phone,o.departure_date,o.expires_at,o.created_at,u.display_name FROM holiday_orders o JOIN app_users u ON u.id=o.user_id WHERE o.id=? AND (?=TRUE OR o.user_id=?)",
      id,
      admin,
      user
    );
    if (found.isEmpty()) throw new ResponseStatusException(
      NOT_FOUND,
      "Không tìm thấy đơn combo của bạn."
    );
    return found.get(0);
  }

  // Lấy danh sách trong phạm vi quyền của người gọi.
  public Object list(long user, boolean admin) {
    expire();
    return commerce
      .rows(
        "SELECT id FROM holiday_orders WHERE (?=TRUE OR user_id=?) ORDER BY created_at DESC,id DESC",
        admin,
        user
      )
      .stream()
      .map(x -> detail(user, ((Number) x.get("id")).longValue(), admin))
      .toList();
  }

  // Thực hiện thao tác detail trong phạm vi xử lý tạo đơn combo, snapshot giá, thanh toán, hết hạn, hủy và hoàn tiền.
  public Map<String, Object> detail(long user, long id, boolean admin) {
    expire();
    var o = order(user, id, admin);
    o.put(
      "snapshot",
      holidays.decode(
        db.queryForObject(
          "SELECT snapshot FROM holiday_orders WHERE id=?",
          String.class,
          id
        )
      )
    );
    o.put(
      "payment",
      commerce
        .rows("SELECT * FROM holiday_payments WHERE holiday_order_id=?", id)
        .stream()
        .findFirst()
        .orElse(null)
    );
    o.put("voucher", vouchers.forOrder("HOLIDAY", id));
    o.put(
      "events",
      commerce.rows(
        "SELECT event_type,message,created_at FROM holiday_order_events WHERE order_id=? ORDER BY id",
        id
      )
    );
    return o;
  }

  private void event(long user, long id, String kind, String message) {
    db.update(
      "INSERT INTO holiday_order_events(order_id,event_type,message) VALUES(?,?,?)",
      id,
      kind,
      message
    );
    commerce.notify(
      user,
      "HOLIDAY",
      "Combo #" + id,
      message,
      "/holiday-orders/" + id
    );
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Kiểm tra đầu vào và tạo bản ghi nghiệp vụ mới.
  public Object create(long user, Create r) {
    transfers.lock();
    expire();
    String payload = holidays.encode(r);
    var prior = commerce.rows(
      "SELECT id FROM holiday_orders WHERE user_id=? AND request_key=?",
      user,
      r.requestKey()
    );
    if (!prior.isEmpty()) {
      long id = ((Number) prior.get(0).get("id")).longValue();
      if (
        !payload.equals(
          db.queryForObject(
            "SELECT request_payload FROM holiday_orders WHERE id=?",
            String.class,
            id
          )
        )
      ) throw new ResponseStatusException(
        CONFLICT,
        "Mã yêu cầu đã dùng cho lựa chọn khác."
      );
      return detail(user, id, false);
    }
    var snapshot = holidays.priceSnapshot(
      new SavePlanRequest(r.packageId(), r.config())
    );
    db.update(
      "INSERT INTO holiday_orders(user_id,request_key,request_payload,package_id,snapshot,total,contact_name,contact_email,contact_phone,departure_date,expires_at) VALUES(?,?,?,?,?,?,?,?,?,?,?)",
      user,
      r.requestKey(),
      payload,
      r.packageId(),
      holidays.encode(snapshot),
      snapshot.get("total"),
      r.contactName().strip(),
      r.contactEmail().strip(),
      r.contactPhone().strip(),
      LocalDate.parse(r.config().date()),
      OffsetDateTime.now().plusMinutes(30)
    );
    long id = db.queryForObject(
      "SELECT id FROM holiday_orders WHERE user_id=? AND request_key=?",
      Long.class,
      user,
      r.requestKey()
    );
    event(
      user,
      id,
      "CREATED",
      "Đã tạo đơn combo, giữ giá 30 phút. Chưa thanh toán."
    );
    return detail(user, id, false);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Kiểm tra đơn/số tiền rồi ghi nhận giao dịch thanh toán idempotent.
  public Object pay(long user, long id, Pay r) {
    if (!enabled) throw new ResponseStatusException(
      SERVICE_UNAVAILABLE,
      "Thanh toán demo đang tắt."
    );
    transfers.lock();
    expire();
    var o = order(user, id, false);
    var existing = commerce.rows(
      "SELECT * FROM holiday_payments WHERE holiday_order_id=?",
      id
    );
    if ("REFUNDED".equals(o.get("status"))) throw new ResponseStatusException(
      CONFLICT,
      "Đơn đã hoàn tiền; hãy tạo đơn mới."
    );
    if (!existing.isEmpty()) return existing.get(0);
    if (
      !"PENDING_PAYMENT".equals(o.get("status")) ||
      !OffsetDateTime.parse(o.get("expiresAt").toString()).isAfter(
        OffsetDateTime.now()
      )
    ) throw new ResponseStatusException(
      CONFLICT,
      "Đơn đã hết hạn hoặc đã hủy. Hãy tạo đơn mới."
    );
    if (!"SUCCESS".equals(r.outcome())) {
      event(
        user,
        id,
        r.outcome(),
        "Thanh toán demo chưa thành công. Chưa ghi nhận doanh thu."
      );
      return Map.of(
        "status",
        r.outcome(),
        "message",
        "Chưa thanh toán; bạn có thể thử lại trong thời hạn giữ giá."
      );
    }
    String reference = "HOLIDAY-" + UUID.randomUUID();
    db.update(
      "INSERT INTO holiday_payments(holiday_order_id,user_id,amount,method,reference) VALUES(?,?,?,?,?)",
      id,
      user,
      o.get("total"),
      r.method(),
      reference
    );
    db.update(
      "UPDATE holiday_orders SET status='CONFIRMED',updated_at=CURRENT_TIMESTAMP WHERE id=?",
      id
    );
    event(
      user,
      id,
      "PAID",
      "Đã thanh toán combo demo " +
        o.get("total") +
        " VNĐ. Dịch vụ minh họa, không phát hành vé/phòng thật."
    );
    return commerce
      .rows("SELECT * FROM holiday_payments WHERE holiday_order_id=?", id)
      .get(0);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Hủy đối tượng nếu trạng thái hiện tại cho phép và xử lý tiền/ghế liên quan.
  public Object cancel(long user, long id) {
    transfers.lock();
    expire();
    var o = order(user, id, false);
    String status = o.get("status").toString();
    if (
      Set.of("CANCELLED", "REFUNDED", "EXPIRED").contains(status)
    ) return detail(user, id, false);
    boolean paid = status.equals("CONFIRMED");
    if (
      paid &&
      !LocalDate.parse(o.get("departureDate").toString()).isAfter(
        CommerceSupport.today()
      )
    ) throw new ResponseStatusException(
      CONFLICT,
      "Chỉ hoàn tiền demo trước ngày khởi hành."
    );
    if (paid) db.update(
      "UPDATE holiday_payments SET refunded_at=CURRENT_TIMESTAMP,refund_reference=? WHERE holiday_order_id=? AND refunded_at IS NULL",
      "HOLIDAY-REFUND-" + UUID.randomUUID(),
      id
    );
    db.update(
      "UPDATE holiday_orders SET status=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",
      paid ? "REFUNDED" : "CANCELLED",
      id
    );
    event(
      user,
      id,
      paid ? "REFUNDED" : "CANCELLED",
      paid
        ? "Đã hủy và hoàn đủ tiền combo demo."
        : "Đã hủy đơn chưa thanh toán."
    );
    return detail(user, id, false);
  }
}
