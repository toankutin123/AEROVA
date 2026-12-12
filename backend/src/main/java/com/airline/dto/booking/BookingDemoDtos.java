package com.airline.dto.booking;

import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: BookingDemoDtos.
 *
 * <p>Nhóm DTO phục vụ thao tác thanh toán và dữ liệu demo của booking.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class BookingDemoDtos {

  // Thực hiện thao tác DemoRequest trong phạm vi nhóm DTO phục vụ thao tác thanh toán và dữ liệu demo của booking.
  public record DemoRequest(
    @NotBlank
    @Size(max = 60)
    @Pattern(regexp = "[A-Za-z0-9-]+")
    String requestKey
  ) {}
}
