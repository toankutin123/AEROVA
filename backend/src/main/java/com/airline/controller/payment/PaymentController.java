package com.airline.controller.payment;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.payment.PaymentDtos.Payment;
import com.airline.service.payment.PaymentService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: PaymentController.
 *
 * <p>Cung cấp API thanh toán demo, hoàn tiền và truy vấn giao dịch của booking.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class PaymentController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final PaymentService service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public PaymentController(PaymentService service) {
    this.service = service;
  }

  @GetMapping("/commerce/config")
  // Thực hiện thao tác config trong phạm vi cung cấp API thanh toán demo, hoàn tiền và truy vấn giao dịch của booking.
  public Object config() {
    return service.config();
  }

  @PostMapping("/payments/demo")
  // Kiểm tra đơn/số tiền rồi ghi nhận giao dịch thanh toán idempotent.
  public Object pay(
    @AuthenticationPrincipal SessionUser user,
    @Valid @RequestBody Payment p
  ) {
    return service.pay(
      user.id(),
      p.type(),
      p.targetId(),
      p.method(),
      p.outcome()
    );
  }

  @GetMapping("/admin/payments")
  // Thực hiện thao tác payments trong phạm vi cung cấp API thanh toán demo, hoàn tiền và truy vấn giao dịch của booking.
  public Object payments() {
    return service.payments();
  }
}
