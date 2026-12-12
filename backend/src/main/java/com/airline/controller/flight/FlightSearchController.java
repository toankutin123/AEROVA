package com.airline.controller.flight;

import com.airline.service.flight.FlightSearchService;
import java.time.LocalDate;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: FlightSearchController.
 *
 * <p>Cung cấp API tìm chuyến bay công khai theo điểm đi, điểm đến và ngày bay.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class FlightSearchController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final FlightSearchService service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public FlightSearchController(FlightSearchService service) {
    this.service = service;
  }

  @GetMapping("/flights")
  // Thực hiện thao tác flights trong phạm vi cung cấp API tìm chuyến bay công khai theo điểm đi, điểm đến và ngày bay.
  public Object flights(
    @RequestParam(required = false) LocalDate date,
    @RequestParam(defaultValue = "") String origin,
    @RequestParam(defaultValue = "") String destination
  ) {
    return service.flights(date, origin, destination);
  }
}
