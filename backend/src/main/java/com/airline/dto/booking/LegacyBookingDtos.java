package com.airline.dto.booking;

import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: LegacyBookingDtos.
 *
 * <p>Nhóm DTO cho API booking cũ, giữ khả năng tương thích với client trước đây.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class LegacyBookingDtos {

  // Thực hiện thao tác Booking trong phạm vi nhóm DTO cho API booking cũ, giữ khả năng tương thích với client trước đây.
  public record Booking(
    @Positive long flightId,
    @Min(1) @Max(9) int passengers,
    @NotBlank @Size(max = 80) String requestKey
  ) {}
}
