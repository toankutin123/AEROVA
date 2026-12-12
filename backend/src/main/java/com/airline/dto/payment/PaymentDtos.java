package com.airline.dto.payment;

import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: PaymentDtos.
 *
 * <p>Nhóm DTO định nghĩa yêu cầu thanh toán, kết quả giao dịch và hoàn tiền.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class PaymentDtos {

  // Thực hiện thao tác Payment trong phạm vi nhóm DTO định nghĩa yêu cầu thanh toán, kết quả giao dịch và hoàn tiền.
  public record Payment(
    @NotNull @Pattern(regexp = "FLIGHT|TRANSFER") String type,
    @Positive long targetId,
    @NotNull @Pattern(regexp = "DEMO_CARD|DEMO_BANK|DEMO_WALLET") String method,
    @NotNull @Pattern(regexp = "SUCCESS|FAILED|CANCELLED") String outcome
  ) {}
}
