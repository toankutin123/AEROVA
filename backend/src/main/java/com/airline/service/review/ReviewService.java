package com.airline.service.review;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.service.common.CommerceSupport;
import com.airline.service.driver.DriverInsightsService;
import com.airline.service.transfer.TransferService;
import java.time.*;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * LỚP SERVICE / NGHIỆP VỤ: ReviewService.
 *
 * <p>Kiểm tra điều kiện đánh giá, lưu điểm/nội dung và hỗ trợ admin duyệt đánh giá.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class ReviewService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;
  private final JdbcTemplate db;
  private final TransferService transfers;
  private final boolean demoPayments;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public ReviewService(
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

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác review trong phạm vi kiểm tra điều kiện đánh giá, lưu điểm/nội dung và hỗ trợ admin duyệt đánh giá.
  public Object review(
    long user,
    long id,
    int driverRating,
    int qualityRating,
    String comment
  ) {
    transfers.lock();
    var trip = data.one(
      "SELECT * FROM transfer_requests WHERE id=? AND customer_id=? FOR UPDATE",
      id,
      user
    );
    if (
      !"COMPLETED".equals(trip.get("status")) || trip.get("driverId") == null
    ) throw error(
      CONFLICT,
      "Chỉ đánh giá chuyến của bạn sau khi tài xế hoàn thành."
    );
    if (
      !data
        .rows("SELECT id FROM trip_reviews WHERE transfer_id=?", id)
        .isEmpty()
    ) throw error(CONFLICT, "Bạn đã đánh giá chuyến này.");
    db.update(
      "INSERT INTO trip_reviews(transfer_id,customer_id,driver_id,driver_rating,quality_rating,comment) VALUES(?,?,?,?,?,?)",
      id,
      user,
      trip.get("driverId"),
      driverRating,
      qualityRating,
      comment.strip()
    );
    DriverInsightsService.log(
      db,
      number(trip, "driverId"),
      id,
      "REVIEW",
      "Khách đánh giá tài xế " +
        driverRating +
        "/5, chất lượng " +
        qualityRating +
        "/5"
    );
    data.notify(
      number(trip, "driverId"),
      "REVIEW",
      "Có đánh giá mới cho chuyến #" + id,
      "Khách đánh giá tài xế " +
        driverRating +
        "/5, chất lượng " +
        qualityRating +
        "/5.",
      "/driver/jobs"
    );
    data.notify(
      user,
      "REVIEW",
      "Cảm ơn đánh giá của bạn",
      "Đã lưu đánh giá chuyến #" + id + ".",
      "/transfers/" + id
    );
    return data.one("SELECT * FROM trip_reviews WHERE transfer_id=?", id);
  }

  // Thực hiện thao tác transferExtras trong phạm vi kiểm tra điều kiện đánh giá, lưu điểm/nội dung và hỗ trợ admin duyệt đánh giá.
  public Object transferExtras(long user, long id) {
    data.one(
      "SELECT id FROM transfer_requests WHERE id=? AND (customer_id=? OR driver_id=?)",
      id,
      user,
      user
    );
    var result = new LinkedHashMap<String, Object>();
    result.put(
      "review",
      data
        .rows("SELECT * FROM trip_reviews WHERE transfer_id=?", id)
        .stream()
        .findFirst()
        .orElse(null)
    );
    result.put(
      "payment",
      data
        .rows(
          "SELECT id,amount,status,reference,method,paid_at FROM payments WHERE transfer_id=?",
          id
        )
        .stream()
        .findFirst()
        .orElse(null)
    );
    result.put("demoPayments", demoPayments);
    return result;
  }

  // Thực hiện thao tác reviews trong phạm vi kiểm tra điều kiện đánh giá, lưu điểm/nội dung và hỗ trợ admin duyệt đánh giá.
  public Object reviews() {
    return data.rows(
      "SELECT r.*,u.display_name AS customer_name,d.display_name AS driver_name,t.airport,t.pickup_date FROM trip_reviews r JOIN app_users u ON u.id=r.customer_id JOIN app_users d ON d.id=r.driver_id JOIN transfer_requests t ON t.id=r.transfer_id ORDER BY r.created_at DESC"
    );
  }
}
