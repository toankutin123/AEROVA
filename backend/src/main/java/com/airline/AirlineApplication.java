package com.airline;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

/**
 * THÀNH PHẦN BACKEND: AirlineApplication.
 *
 * <p>Điểm khởi động Spring Boot, bật lập lịch nền và nạp toàn bộ bean của hệ thống AEROVA.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @SpringBootApplication nạp cấu hình, component và khởi động máy chủ ứng dụng.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class AirlineApplication {

  // Thực hiện thao tác main trong phạm vi điểm khởi động Spring Boot, bật lập lịch nền và nạp toàn bộ bean của hệ thống AEROVA.
  public static void main(String[] args) {
    var context = SpringApplication.run(AirlineApplication.class, args);
    // ApplicationRunner has completed (and committed) before run() returns.
    if (
      context
        .getEnvironment()
        .getProperty("app.seed-only", Boolean.class, false)
    ) {
      context.close();
    }
  }
}
