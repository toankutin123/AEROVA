package com.airline.service.booking;

import com.airline.service.common.CommerceSupport;
import com.airline.service.transfer.TransferService;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * LỚP SERVICE / NGHIỆP VỤ: FlightTicketService.
 *
 * <p>Phát hành mã vé điện tử duy nhất cho từng hành khách và từng chặng bay.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class FlightTicketService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate db;
  private final CommerceSupport data;
  private final TransferService mutex;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public FlightTicketService(
    JdbcTemplate db,
    CommerceSupport data,
    TransferService mutex
  ) {
    this.db = db;
    this.data = data;
    this.mutex = mutex;
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Phát hành mã vé duy nhất sau khi booking đủ điều kiện.
  public void issue(long order) {
    mutex.lock();
    // A ticket exists only for a confirmed, successfully paid passenger/leg.
    for (var row : data.rows(
      "SELECT b.id,s.passenger_index FROM flight_bookings b JOIN booking_orders o ON o.id=b.order_id JOIN passenger_seats s ON s.booking_id=b.id JOIN payments p ON p.booking_id=b.id WHERE o.id=? AND o.status='CONFIRMED' AND b.status='CONFIRMED' AND p.status='SUCCEEDED' AND NOT EXISTS(SELECT 1 FROM flight_tickets t WHERE t.booking_id=b.id AND t.passenger_index=s.passenger_index)",
      order
    )) {
      String number =
        "AVT-" +
        UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
      db.update(
        "INSERT INTO flight_tickets(ticket_number,booking_id,passenger_index) VALUES(?,?,?)",
        number,
        row.get("id"),
        row.get("passengerIndex")
      );
    }
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác backfill trong phạm vi phát hành mã vé điện tử duy nhất cho từng hành khách và từng chặng bay.
  public void backfill() {
    mutex.lock();
    for (Long id : db.queryForList(
      "SELECT DISTINCT o.id FROM booking_orders o JOIN flight_bookings b ON b.order_id=o.id JOIN passenger_seats s ON s.booking_id=b.id WHERE o.status='CONFIRMED' AND NOT EXISTS(SELECT 1 FROM flight_tickets t WHERE t.booking_id=b.id AND t.passenger_index=s.passenger_index)",
      Long.class
    ))
      issue(id);
  }

  // Thực hiện thao tác forBooking trong phạm vi phát hành mã vé điện tử duy nhất cho từng hành khách và từng chặng bay.
  public List<Map<String, Object>> forBooking(long id) {
    return data.rows(
      "SELECT ticket_number,passenger_index,issued_at FROM flight_tickets WHERE booking_id=? ORDER BY passenger_index",
      id
    );
  }

  // Thực hiện thao tác numbers trong phạm vi phát hành mã vé điện tử duy nhất cho từng hành khách và từng chặng bay.
  public List<String> numbers(long order) {
    return db.queryForList(
      "SELECT t.ticket_number FROM flight_tickets t JOIN flight_bookings b ON b.id=t.booking_id WHERE b.order_id=? ORDER BY b.id,t.passenger_index",
      String.class,
      order
    );
  }
}
