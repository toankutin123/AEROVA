package com.airline.dto.holidays;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;
import java.util.Map;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: HolidayDtos.
 *
 * <p>Nhóm DTO cấu hình combo Holidays, số khách, phòng, xe đưa đón và lưu kế hoạch.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class HolidayDtos {

  // Thực hiện thao tác HolidayInput trong phạm vi nhóm DTO cấu hình combo Holidays, số khách, phòng, xe đưa đón và lưu kế hoạch.
  public record HolidayInput(
    @NotBlank
    @Pattern(regexp = "[a-z0-9]+(?:-[a-z0-9]+)*")
    @Size(max = 60)
    String id,
    @NotBlank @Size(max = 80) String city,
    @NotBlank @Pattern(regexp = "[A-Z]{3}") String airport,
    @NotBlank @Size(max = 180) String title,
    @NotBlank @Size(max = 180) String shortText,
    @Min(1) @Max(14) int nights,
    @NotBlank String image,
    @NotNull @Size(min = 1, max = 4) List<@NotBlank String> gallery,
    @NotNull
    @Size(min = 1, max = 5)
    List<@NotBlank @Size(max = 30) String> tags,
    @NotBlank @Size(max = 100) String stay,
    @NotBlank @Size(max = 180) String stayNote,
    @Min(10000) @Max(50000000) long roomRate,
    @NotNull
    @Size(min = 2, max = 2)
    Map<String, @NotNull @Min(10000) @Max(50000000) Long> flights,
    @Min(0) @Max(50000000) long discount,
    @Min(0) @Max(50000000) long roomUpgrade,
    @Min(0) @Max(50000000) long transfer,
    @NotBlank @Size(max = 80) String accent,
    @NotBlank @Size(max = 2000) String description,
    @NotBlank
    @Pattern(regexp = "-?[0-9]{1,3}(\\.[0-9]+)?,-?[0-9]{1,3}(\\.[0-9]+)?")
    String coords,
    @NotNull
    @Size(min = 2, max = 15)
    List<@NotBlank @Size(max = 500) String> itinerary,
    @NotNull Boolean enabled,
    @Min(0) int version
  ) {}

  // Thực hiện thao tác PlanConfig trong phạm vi nhóm DTO cấu hình combo Holidays, số khách, phòng, xe đưa đón và lưu kế hoạch.
  public record PlanConfig(
    @NotNull @Pattern(regexp = "HAN|SGN") String origin,
    @NotBlank String date,
    @Min(1) @Max(6) int adults,
    @Min(1) @Max(3) int rooms,
    @NotNull @Pattern(regexp = "standard|premium") String room,
    boolean transfer
  ) {}

  // Thực hiện thao tác SavePlanRequest trong phạm vi nhóm DTO cấu hình combo Holidays, số khách, phòng, xe đưa đón và lưu kế hoạch.
  public record SavePlanRequest(
    @NotBlank String packageId,
    @Valid @NotNull PlanConfig config
  ) {}
}
