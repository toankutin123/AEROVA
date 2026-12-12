package com.airline.service.booking;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.service.common.CommerceSupport;
import com.airline.service.transfer.TransferService;
import java.time.*;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * LỚP SERVICE / NGHIỆP VỤ: LegacyBookingService.
 *
 * <p>Xử lý nghiệp vụ booking cũ và chuyển dữ liệu phù hợp cho API tương thích.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class LegacyBookingService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;
  private final JdbcTemplate db;
  private final TransferService transfers;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public LegacyBookingService(
    CommerceSupport data,
    JdbcTemplate db,
    TransferService transfers
  ) {
    this.data = data;
    this.db = db;
    this.transfers = transfers;
  }

  // Thực hiện thao tác bookings trong phạm vi xử lý nghiệp vụ booking cũ và chuyển dữ liệu phù hợp cho API tương thích.
  public Object bookings(long user, boolean admin) {
    return data.rows(
      "SELECT b.*,f.code,f.origin,f.destination,f.departure,f.arrival,u.display_name,p.reference,p.method,p.paid_at FROM flight_bookings b JOIN flights f ON f.id=b.flight_id JOIN app_users u ON u.id=b.user_id LEFT JOIN payments p ON p.booking_id=b.id WHERE b.order_id IS NULL AND (?=TRUE OR b.user_id=?) ORDER BY b.created_at DESC,b.id DESC",
      admin,
      user
    );
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác book trong phạm vi xử lý nghiệp vụ booking cũ và chuyển dữ liệu phù hợp cho API tương thích.
  public Object book(long user, long flight, int passengers, String key) {
    transfers.lock();
    var prior = data.rows(
      "SELECT * FROM flight_bookings WHERE user_id=? AND request_key=?",
      user,
      key
    );
    if (!prior.isEmpty()) {
      var b = prior.get(0);
      if (
        number(b, "flightId") != flight || number(b, "passengers") != passengers
      ) throw error(CONFLICT, "Mã yêu cầu đã dùng cho lựa chọn khác.");
      return b;
    }
    var f = data.one("SELECT * FROM flights WHERE id=? FOR UPDATE", flight);
    if (
      !Set.of("SCHEDULED", "DELAYED").contains(f.get("status")) ||
      !OffsetDateTime.parse(f.get("departure").toString()).isAfter(
        OffsetDateTime.now()
      )
    ) throw error(CONFLICT, "Chuyến bay đã khởi hành hoặc không mở bán.");
    if (number(f, "seats") < passengers) throw error(
      CONFLICT,
      "Không đủ ghế cho số hành khách đã chọn."
    );
    db.update(
      "INSERT INTO flight_bookings(user_id,flight_id,passengers,total,request_key) VALUES(?,?,?,?,?)",
      user,
      flight,
      passengers,
      number(f, "price") * passengers,
      key
    );
    var b = data.one(
      "SELECT * FROM flight_bookings WHERE user_id=? AND request_key=?",
      user,
      key
    );
    data.notify(
      user,
      "FLIGHT",
      "Đã tạo đơn vé #" + b.get("id"),
      "Vui lòng thanh toán để xác nhận ghế. Ghế chưa được giữ khi chưa thanh toán.",
      "/my-trips"
    );
    return b;
  }
}
