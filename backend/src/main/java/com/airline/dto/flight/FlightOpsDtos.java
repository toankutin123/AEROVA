package com.airline.dto.flight;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: FlightOpsDtos.
 *
 * <p>Nhóm DTO cho quản trị chuyến bay, đổi lịch, hủy chuyến và xử lý vé bị ảnh hưởng.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class FlightOpsDtos {

  // Thực hiện thao tác FlightInput trong phạm vi nhóm DTO cho quản trị chuyến bay, đổi lịch, hủy chuyến và xử lý vé bị ảnh hưởng.
  public record FlightInput(
    @NotBlank @Pattern(regexp = "[A-Z0-9-]{2,16}") String code,
    @NotNull @Pattern(regexp = "HAN|SGN|DAD|PQC|DLI|HUI|CXR|UIH|VCA|HPH|VDO|VDH|BMV|VCL") String origin,
    @NotNull @Pattern(regexp = "HAN|SGN|DAD|PQC|DLI|HUI|CXR|UIH|VCA|HPH|VDO|VDH|BMV|VCL") String destination,
    @NotNull OffsetDateTime departure,
    @NotNull OffsetDateTime arrival,
    @Min(1) @Max(1000000000) long price,
    @Min(1) @Max(1000000000) long businessPrice,
    @NotNull
    @Pattern(regexp = "SCHEDULED|DELAYED|CANCELLED|COMPLETED")
    String status,
    @Min(0) long version,
    @NotBlank @Size(max = 500) String reason,
    @Size(max = 64) String impactToken
  ) {
    public FlightInput {
      if (departure != null) departure = departure.truncatedTo(
        java.time.temporal.ChronoUnit.MICROS
      );
      if (arrival != null) arrival = arrival.truncatedTo(
        java.time.temporal.ChronoUnit.MICROS
      );
    }
  }

  // Thực hiện thao tác Response trong phạm vi nhóm DTO cho quản trị chuyến bay, đổi lịch, hủy chuyến và xử lý vé bị ảnh hưởng.
  public record Response(
    @NotNull @Pattern(regexp = "ACCEPT|REFUND|REBOOK") String action,
    @Size(max = 500) String note
  ) {}

  // Thực hiện thao tác Rebook trong phạm vi nhóm DTO cho quản trị chuyến bay, đổi lịch, hủy chuyến và xử lý vé bị ảnh hưởng.
  public record Rebook(@Positive long flightId) {}
}
