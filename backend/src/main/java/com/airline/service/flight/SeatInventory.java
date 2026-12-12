package com.airline.service.flight;

import static org.springframework.http.HttpStatus.CONFLICT;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.server.ResponseStatusException;

/** Called only while the shared booking/transport mutex is held. */
/**
 * LỚP SERVICE / NGHIỆP VỤ: SeatInventory.
 *
 * <p>Quản lý sơ đồ ghế, trạng thái giữ/đã bán và kiểm tra ghế theo hạng vé.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class SeatInventory {

  private SeatInventory() {}

  // Thực hiện thao tác ensure trong phạm vi quản lý sơ đồ ghế, trạng thái giữ/đã bán và kiểm tra ghế theo hạng vé.
  public static void ensure(JdbcTemplate db, long flight) {
    if (
      db.queryForObject(
        "SELECT COUNT(*) FROM flight_seats WHERE flight_id=?",
        Integer.class,
        flight
      ) > 0
    ) return;
    int remaining = db.queryForObject(
      "SELECT seats FROM flights WHERE id=?",
      Integer.class,
      flight
    );
    int unavailable = 120 - remaining;
    for (int row = 1; row <= 20; row++) for (
      char col = 'A';
      col <= 'F';
      col++
    ) {
      // Preserve pre-V2 inventory; its occupied seats have no passenger-seat assignments.
      boolean blocked = unavailable-- > 0;
      db.update(
        "INSERT INTO flight_seats(flight_id,seat_code,cabin,blocked) VALUES(?,?,?,?)",
        flight,
        "" + row + col,
        row <= 3 ? "BUSINESS" : "ECONOMY",
        blocked
      );
    }
  }

  // Thực hiện thao tác reserveLegacy trong phạm vi quản lý sơ đồ ghế, trạng thái giữ/đã bán và kiểm tra ghế theo hạng vé.
  public static void reserveLegacy(JdbcTemplate db, long flight, int count) {
    ensure(db, flight);
    var free = db.queryForList(
      "SELECT seat_code FROM flight_seats WHERE flight_id=? AND order_id IS NULL AND blocked=FALSE ORDER BY seat_code",
      String.class,
      flight
    );
    if (free.size() < count) throw new ResponseStatusException(
      CONFLICT,
      "Không đủ ghế trống."
    );
    for (String code : free.subList(0, count))
      db.update(
        "UPDATE flight_seats SET blocked=TRUE WHERE flight_id=? AND seat_code=?",
        flight,
        code
      );
  }
}
