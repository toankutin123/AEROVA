package com.airline.service.promotion;

import com.airline.service.common.CommerceSupport;
import com.airline.service.transfer.TransferService;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Nghiệp vụ phát voucher và chốt giảm giá trực tiếp trên đơn trước thanh toán. */
@Service
public class VoucherService {
  private final JdbcTemplate db;
  private final CommerceSupport data;
  private final TransferService mutex;

  public VoucherService(JdbcTemplate db, CommerceSupport data, TransferService mutex) {
    this.db = db;
    this.data = data;
    this.mutex = mutex;
  }

  public record Issue(String code, String scope, String kind, long value,
                      long maxDiscount, long minSpend, int maxUses,
                      String recipientEmail, OffsetDateTime startsAt, OffsetDateTime endsAt) {}
  public record Apply(String code) {}

  private ResponseStatusException invalid(String message) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }

  /** Admin phát mã cho tất cả khách hoặc riêng một email đã đăng ký. */
  @Transactional
  public Object issue(Issue r) {
    if (r == null || r.code() == null || !r.code().trim().matches("(?i)[A-Z0-9_-]{4,32}"))
      throw invalid("Mã voucher cần 4–32 ký tự chữ, số, _ hoặc -.");
    String code = r.code().trim().toUpperCase(Locale.ROOT);
    if (!("FLIGHT".equals(r.scope()) || "HOLIDAY".equals(r.scope())) ||
        !("PERCENT".equals(r.kind()) || "FIXED".equals(r.kind())) ||
        r.value() <= 0 || ("PERCENT".equals(r.kind()) && r.value() > 100) ||
        r.maxDiscount() <= 0 || r.minSpend() < 0 || r.maxUses() <= 0 ||
        r.startsAt() == null || r.endsAt() == null || !r.endsAt().isAfter(r.startsAt()) ||
        !r.endsAt().isAfter(OffsetDateTime.now()))
      throw invalid("Giá trị, số lượt hoặc thời hạn voucher không hợp lệ.");
    Long recipient = null;
    if (r.recipientEmail() != null && !r.recipientEmail().isBlank()) {
      var users = data.rows("SELECT id FROM app_users WHERE LOWER(email)=LOWER(?) AND enabled=TRUE", r.recipientEmail().trim());
      if (users.isEmpty()) throw invalid("Không tìm thấy tài khoản nhận voucher.");
      recipient = ((Number) users.get(0).get("id")).longValue();
    }
    if (!data.rows("SELECT code FROM vouchers WHERE code=?", code).isEmpty())
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Mã voucher đã tồn tại.");
    db.update("INSERT INTO vouchers(code,scope,kind,discount_value,max_discount,min_spend,max_uses,recipient_id,starts_at,ends_at) VALUES(?,?,?,?,?,?,?,?,?,?)",
      code, r.scope(), r.kind(), r.value(), r.maxDiscount(), r.minSpend(), r.maxUses(), recipient, r.startsAt(), r.endsAt());
    if (recipient != null) data.notify(recipient, "PROMOTION", "Voucher " + code,
      "Bạn nhận được mã giảm giá cho " + ("FLIGHT".equals(r.scope()) ? "vé máy bay" : "combo") + ". Áp dụng khi thanh toán đơn mới.",
      "FLIGHT".equals(r.scope()) ? "/flights" : "/holidays");
    return data.one("SELECT * FROM vouchers WHERE code=?", code);
  }

  public Object adminList() {
    return data.rows("SELECT v.*,u.email AS recipient_email,(SELECT COUNT(*) FROM voucher_applications a LEFT JOIN booking_orders b ON b.id=a.booking_order_id LEFT JOIN holiday_orders h ON h.id=a.holiday_order_id WHERE a.code=v.code AND ((b.status='CONFIRMED' OR (b.status='PENDING_PAYMENT' AND b.expires_at>CURRENT_TIMESTAMP)) OR (h.status='CONFIRMED' OR (h.status='PENDING_PAYMENT' AND h.expires_at>CURRENT_TIMESTAMP)))) AS uses FROM vouchers v LEFT JOIN app_users u ON u.id=v.recipient_id ORDER BY v.created_at DESC,v.code");
  }

  /** Chỉ liệt kê mã còn hiệu lực cho tài khoản, kể cả mã phát chung. */
  public Object mine(long user) {
    return data.rows("""
      SELECT v.code,v.scope,v.kind,v.discount_value,v.max_discount,v.min_spend,v.ends_at
      FROM vouchers v WHERE v.enabled=TRUE AND v.starts_at<=CURRENT_TIMESTAMP
        AND v.ends_at>CURRENT_TIMESTAMP AND (v.recipient_id IS NULL OR v.recipient_id=?)
        AND (SELECT COUNT(*) FROM voucher_applications a
          LEFT JOIN booking_orders b ON b.id=a.booking_order_id
          LEFT JOIN holiday_orders h ON h.id=a.holiday_order_id
          WHERE a.code=v.code AND ((b.status='CONFIRMED' OR (b.status='PENDING_PAYMENT' AND b.expires_at>CURRENT_TIMESTAMP))
            OR (h.status='CONFIRMED' OR (h.status='PENDING_PAYMENT' AND h.expires_at>CURRENT_TIMESTAMP))))<v.max_uses
        AND NOT EXISTS(SELECT 1 FROM voucher_applications a
          LEFT JOIN booking_orders b ON b.id=a.booking_order_id
          LEFT JOIN holiday_orders h ON h.id=a.holiday_order_id
          WHERE a.code=v.code AND a.user_id=? AND ((b.status='CONFIRMED' OR (b.status='PENDING_PAYMENT' AND b.expires_at>CURRENT_TIMESTAMP))
            OR (h.status='CONFIRMED' OR (h.status='PENDING_PAYMENT' AND h.expires_at>CURRENT_TIMESTAMP))))
      ORDER BY v.ends_at,v.code
      """, user, user);
  }

  @Transactional
  public Object enable(String code, boolean enabled) {
    if (db.update("UPDATE vouchers SET enabled=? WHERE code=?", enabled, code.toUpperCase(Locale.ROOT)) == 0)
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy voucher.");
    return data.one("SELECT * FROM vouchers WHERE code=?", code.toUpperCase(Locale.ROOT));
  }

  /** Khóa chung của các giao dịch để giữ lượt dùng nhất quán khi nhiều người nhập cùng lúc. */
  @Transactional
  public Map<String, Object> apply(long user, String scope, long orderId, Apply input) {
    mutex.lock();
    if (input == null || input.code() == null || input.code().isBlank()) throw invalid("Nhập mã voucher.");
    String code = input.code().trim().toUpperCase(Locale.ROOT);
    if (!code.matches("[A-Z0-9_-]{4,32}")) throw invalid("Mã voucher không hợp lệ.");
    String table = "FLIGHT".equals(scope) ? "booking_orders" : "holiday_orders";
    String column = "FLIGHT".equals(scope) ? "booking_order_id" : "holiday_order_id";
    if (!Set.of("FLIGHT", "HOLIDAY").contains(scope)) throw invalid("Dịch vụ không hợp lệ.");
    var orders = data.rows("SELECT id,total,status,expires_at FROM " + table + " WHERE id=? AND user_id=?", orderId, user);
    if (orders.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn của bạn.");
    var order = orders.get(0);
    if (!"PENDING_PAYMENT".equals(order.get("status")) ||
        !OffsetDateTime.parse(order.get("expiresAt").toString()).isAfter(OffsetDateTime.now()))
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn đã thanh toán hoặc hết thời hạn giữ giá.");
    var existing = data.rows("SELECT code,discount,original_total FROM voucher_applications WHERE " + column + "=?", orderId);
    if (!existing.isEmpty()) {
      if (code.equals(existing.get(0).get("code"))) return existing.get(0);
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Đơn đã áp dụng voucher khác.");
    }
    var vouchers = data.rows("SELECT * FROM vouchers WHERE code=?", code);
    if (vouchers.isEmpty()) throw invalid("Không tìm thấy mã voucher.");
    var v = vouchers.get(0);
    OffsetDateTime now = OffsetDateTime.now();
    if (!Boolean.TRUE.equals(v.get("enabled")) || !scope.equals(v.get("scope")) ||
        (v.get("recipientId") != null && ((Number) v.get("recipientId")).longValue() != user) ||
        now.isBefore(OffsetDateTime.parse(v.get("startsAt").toString())) ||
        !now.isBefore(OffsetDateTime.parse(v.get("endsAt").toString())))
      throw invalid("Voucher chưa hiệu lực hoặc không dành cho đơn này.");
    long original = ((Number) order.get("total")).longValue();
    if (original < ((Number) v.get("minSpend")).longValue()) throw invalid("Đơn chưa đạt giá trị tối thiểu.");
    // Đơn đã hủy/hết hạn/hoàn tiền không chiếm lượt; mỗi tài khoản chỉ dùng một lần.
    long uses = db.queryForObject("SELECT COUNT(*) FROM voucher_applications a LEFT JOIN booking_orders b ON b.id=a.booking_order_id LEFT JOIN holiday_orders h ON h.id=a.holiday_order_id WHERE a.code=? AND ((b.status='CONFIRMED' OR (b.status='PENDING_PAYMENT' AND b.expires_at>CURRENT_TIMESTAMP)) OR (h.status='CONFIRMED' OR (h.status='PENDING_PAYMENT' AND h.expires_at>CURRENT_TIMESTAMP)))", Long.class, code);
    long own = db.queryForObject("SELECT COUNT(*) FROM voucher_applications a LEFT JOIN booking_orders b ON b.id=a.booking_order_id LEFT JOIN holiday_orders h ON h.id=a.holiday_order_id WHERE a.code=? AND a.user_id=? AND ((b.status='CONFIRMED' OR (b.status='PENDING_PAYMENT' AND b.expires_at>CURRENT_TIMESTAMP)) OR (h.status='CONFIRMED' OR (h.status='PENDING_PAYMENT' AND h.expires_at>CURRENT_TIMESTAMP)))", Long.class, code, user);
    if (uses >= ((Number) v.get("maxUses")).longValue() || own > 0)
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Voucher đã hết lượt hoặc bạn đã dùng mã này.");
    long amount = "PERCENT".equals(v.get("kind"))
      ? original * ((Number) v.get("discountValue")).longValue() / 100
      : ((Number) v.get("discountValue")).longValue();
    long discount = Math.min(Math.min(amount, ((Number) v.get("maxDiscount")).longValue()), original - 1);
    // Mỗi chặng vé ghi một khoản thanh toán riêng, mỗi khoản phải còn ít nhất 1đ.
    if ("FLIGHT".equals(scope)) {
      long legCount = db.queryForObject("SELECT COUNT(*) FROM flight_bookings WHERE order_id=?", Long.class, orderId);
      discount = Math.min(discount, original - legCount);
    }
    if (discount <= 0) throw invalid("Voucher không thể áp dụng cho giá trị đơn này.");
    if ("FLIGHT".equals(scope)) {
      var legs = data.rows("SELECT id,total FROM flight_bookings WHERE order_id=? ORDER BY id", orderId);
      long left = discount;
      for (int i = 0; i < legs.size(); i++) {
        long price = ((Number) legs.get(i).get("total")).longValue();
        long part = i == legs.size() - 1 ? left : discount * price / original;
        // Mỗi khoản thanh toán chặng phải dương; dồn số lẻ sang chặng còn sức chứa.
        part = Math.min(part, price - 1);
        db.update("UPDATE flight_bookings SET total=total-? WHERE id=?", part, legs.get(i).get("id"));
        left -= part;
      }
      if (left > 0) {
        for (var leg : legs) {
          long room = db.queryForObject("SELECT total-1 FROM flight_bookings WHERE id=?", Long.class, leg.get("id"));
          long part = Math.min(left, room);
          if (part > 0) db.update("UPDATE flight_bookings SET total=total-? WHERE id=?", part, leg.get("id"));
          left -= part;
          if (left == 0) break;
        }
      }
      if (left > 0) throw invalid("Mức giảm vượt số tiền tối thiểu cho từng chặng.");
    }
    db.update("UPDATE " + table + " SET total=total-?,updated_at=CURRENT_TIMESTAMP WHERE id=?", discount, orderId);
    db.update("INSERT INTO voucher_applications(code,user_id," + column + ",original_total,discount) VALUES(?,?,?,?,?)", code, user, orderId, original, discount);
    db.update("INSERT INTO " + ("FLIGHT".equals(scope) ? "booking_events(order_id,event_type,message)" : "holiday_order_events(order_id,event_type,message)") + " VALUES(?,'VOUCHER',?)",
      orderId, "Áp dụng voucher " + code + ", giảm " + discount + " VNĐ. Giá sau giảm " + (original - discount) + " VNĐ.");
    return data.one("SELECT code,discount,original_total FROM voucher_applications WHERE " + column + "=?", orderId);
  }

  /** Dùng cho chi tiết đơn và chứng từ: nguyên giá, mức giảm, mã áp dụng. */
  public Object forOrder(String scope, long id) {
    String column = "FLIGHT".equals(scope) ? "booking_order_id" : "holiday_order_id";
    var rows = data.rows("SELECT code,original_total,discount FROM voucher_applications WHERE " + column + "=?", id);
    return rows.isEmpty() ? null : rows.get(0);
  }
}
