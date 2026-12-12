package com.airline.dto.booking;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: BookingV2Dtos.
 *
 * <p>Nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class BookingV2Dtos {

  // Thực hiện thao tác Passenger trong phạm vi nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến.
  public record Passenger(
    @NotBlank @Size(min = 2, max = 80) String fullName,
    @NotNull @Past LocalDate dateOfBirth,
    @NotNull @Pattern(regexp = "MALE|FEMALE|OTHER") String gender,
    @NotBlank @Pattern(regexp = "[A-Za-z0-9]{6,20}") String documentNumber
  ) {}

  // Thực hiện thao tác Leg trong phạm vi nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến.
  public record Leg(
    @Positive long flightId,
    @NotNull @Pattern(regexp = "ECONOMY|BUSINESS") String cabin,
    @NotNull
    @Size(min = 1, max = 9)
    List<@NotBlank @Pattern(regexp = "([1-9]|1[0-9]|20)[A-F]") String> seats
  ) {}

  // Thực hiện thao tác Hold trong phạm vi nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến.
  public record Hold(
    @NotBlank @Size(max = 80) String requestKey,
    @NotBlank @Size(min = 2, max = 80) String contactName,
    @NotBlank @Email @Size(max = 254) String contactEmail,
    @NotBlank @Pattern(regexp = "[+0-9 ()-]{8,20}") String contactPhone,
    @NotNull @Size(min = 1, max = 9) List<@NotNull @Valid Passenger> passengers,
    @NotNull @Size(min = 1, max = 2) List<@NotNull @Valid Leg> legs
  ) {}

  // Thực hiện thao tác Pay trong phạm vi nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến.
  public record Pay(
    @NotNull @Pattern(regexp = "DEMO_CARD|DEMO_BANK|DEMO_WALLET") String method,
    @NotNull @Pattern(regexp = "SUCCESS|FAILED|CANCELLED") String outcome
  ) {}

  // Thực hiện thao tác Cancel trong phạm vi nhóm DTO của luồng đặt vé V2: tìm chuyến, hành khách, ghế, xác nhận và phản hồi đổi chuyến.
  public record Cancel(@NotBlank @Size(max = 500) String reason) {}
}
