package com.airline.service.flight;

import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;

/**
 * LỚP SERVICE / NGHIỆP VỤ: FlightSearchService.
 *
 * <p>Tìm chuyến bay theo hành trình/ngày và trả về giá cùng số ghế còn trống.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class FlightSearchService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final CommerceSupport data;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public FlightSearchService(CommerceSupport data) {
    this.data = data;
  }

  // Thực hiện thao tác flights trong phạm vi tìm chuyến bay theo hành trình/ngày và trả về giá cùng số ghế còn trống.
  public Object flights(LocalDate date, String origin, String destination) {
    LocalDate day = date == null ? today().plusDays(1) : date;
    return data.rows(
      "SELECT * FROM flights WHERE departure>=? AND departure<? AND (?='' OR origin=?) AND (?='' OR destination=?) ORDER BY departure",
      day.atStartOfDay(ZONE).toOffsetDateTime(),
      day.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime(),
      origin,
      origin,
      destination,
      destination
    );
  }
}
