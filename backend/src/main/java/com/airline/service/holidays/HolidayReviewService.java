package com.airline.service.holidays;

import com.airline.dto.holidays.HolidayOrderDtos.HolidayReview;
import com.airline.service.common.CommerceSupport;
import java.time.LocalDate;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Kiểm tra quyền, thời điểm và lưu đúng một đánh giá cho đơn combo. */
@Service
public class HolidayReviewService {
  private final CommerceSupport data;
  private final HolidayService holidays;
  private final JdbcTemplate db;

  public HolidayReviewService(CommerceSupport data, HolidayService holidays, JdbcTemplate db) {
    this.data = data;
    this.holidays = holidays;
    this.db = db;
  }

  private Map<String, Object> owned(long user, long orderId, boolean lock) {
    var orders = data.rows("SELECT id,status,CAST(snapshot AS VARCHAR(100000)) AS snapshot FROM holiday_orders WHERE id=? AND user_id=?" + (lock ? " FOR UPDATE" : ""), orderId, user);
    if (orders.isEmpty()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Không tìm thấy combo của tài khoản này.");
    return orders.get(0);
  }

  private boolean eligible(Map<String, Object> order) {
    if (!"CONFIRMED".equals(order.get("status"))) return false;
    var payment = data.rows("SELECT id FROM holiday_payments WHERE holiday_order_id=? AND status='SUCCEEDED' AND refunded_at IS NULL", order.get("id"));
    if (payment.isEmpty()) return false;
    var snapshot = holidays.decode(order.get("snapshot").toString());
    return LocalDate.parse(snapshot.get("returnDate").toString()).isBefore(CommerceSupport.today());
  }

  public Map<String, Object> reviewFor(long user, long orderId) {
    var order = owned(user, orderId, false);
    var review = data.rows("SELECT id,rating,stay_rating,comment,created_at FROM holiday_reviews WHERE order_id=?", orderId);
    return Map.of("eligible", eligible(order), "review", review.isEmpty() ? Map.of() : review.get(0));
  }

  @Transactional
  public Map<String, Object> review(long user, long orderId, HolidayReview input) {
    var order = owned(user, orderId, true);
    if (!eligible(order)) throw new ResponseStatusException(HttpStatus.CONFLICT,
      "Chỉ đánh giá combo đã thanh toán, chưa hoàn tiền và đã kết thúc kỳ nghỉ.");
    if (!data.rows("SELECT id FROM holiday_reviews WHERE order_id=?", orderId).isEmpty())
      throw new ResponseStatusException(HttpStatus.CONFLICT, "Combo này đã được đánh giá.");
    db.update("INSERT INTO holiday_reviews(order_id,user_id,rating,stay_rating,comment) VALUES(?,?,?,?,?)",
      orderId, user, input.rating(), input.stayRating(), input.comment().strip());
    return data.rows("SELECT id,rating,stay_rating,comment,created_at FROM holiday_reviews WHERE order_id=?", orderId).get(0);
  }
}
