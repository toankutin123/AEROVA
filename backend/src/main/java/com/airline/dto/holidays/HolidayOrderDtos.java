package com.airline.dto.holidays;

import com.airline.dto.holidays.HolidayDtos.PlanConfig;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: HolidayOrderDtos.
 *
 * <p>Nhóm DTO tạo đơn, thanh toán, hủy và cập nhật trạng thái đơn Holidays.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class HolidayOrderDtos {

  // Thực hiện thao tác Create trong phạm vi nhóm DTO tạo đơn, thanh toán, hủy và cập nhật trạng thái đơn Holidays.
  public record Create(
    @NotBlank @Size(max = 60) String packageId,
    @Valid @NotNull PlanConfig config,
    @NotBlank @Size(max = 80) String requestKey,
    @NotBlank @Size(max = 80) String contactName,
    @NotBlank @Email @Size(max = 254) String contactEmail,
    @NotBlank @Pattern(regexp = "[+0-9][0-9 ()-]{7,19}") String contactPhone
  ) {}

  // Thực hiện thao tác Pay trong phạm vi nhóm DTO tạo đơn, thanh toán, hủy và cập nhật trạng thái đơn Holidays.
  public record Pay(
    @NotNull @Pattern(regexp = "DEMO_CARD|DEMO_BANK|DEMO_WALLET") String method,
    @NotNull @Pattern(regexp = "SUCCESS|FAILED|CANCELLED") String outcome
  ) {}

  // Chỉ khách đã dùng combo của mình mới có thể gửi một đánh giá.
  public record HolidayReview(
    @Min(1) @Max(5) int rating,
    @Min(1) @Max(5) int stayRating,
    @NotNull @Size(max = 1000) String comment
  ) {}
}
