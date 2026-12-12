package com.airline.dto.review;

import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: ReviewDtos.
 *
 * <p>Nhóm DTO định nghĩa nội dung, điểm số và trạng thái duyệt đánh giá.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class ReviewDtos {

  // Thực hiện thao tác Review trong phạm vi nhóm DTO định nghĩa nội dung, điểm số và trạng thái duyệt đánh giá.
  public record Review(
    @Min(1) @Max(5) int driverRating,
    @Min(1) @Max(5) int qualityRating,
    @NotNull @Size(max = 1000) String comment
  ) {}
}
