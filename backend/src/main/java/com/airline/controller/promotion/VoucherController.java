package com.airline.controller.promotion;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.promotion.VoucherService;
import com.airline.service.promotion.VoucherService.Apply;
import com.airline.service.promotion.VoucherService.Issue;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** API phát mã của admin và áp mã vào đơn thuộc đúng tài khoản. */
@RestController
@RequestMapping("/api")
public class VoucherController {
  private final VoucherService vouchers;
  public VoucherController(VoucherService vouchers) { this.vouchers = vouchers; }

  @GetMapping("/admin/vouchers")
  public Object adminList() { return vouchers.adminList(); }

  @PostMapping("/admin/vouchers")
  public Object issue(@RequestBody Issue input) { return vouchers.issue(input); }

  @PatchMapping("/admin/vouchers/{code}")
  public Object enable(@PathVariable String code, @RequestBody Toggle input) {
    return vouchers.enable(code, input.enabled());
  }
  public record Toggle(boolean enabled) {}

  @GetMapping("/vouchers")
  public Object mine(@AuthenticationPrincipal SessionUser user) { return vouchers.mine(user.id()); }

  @PostMapping("/v2/bookings/{id}/voucher")
  public Object flight(@AuthenticationPrincipal SessionUser user, @PathVariable long id,
                       @RequestBody Apply input) {
    return vouchers.apply(user.id(), "FLIGHT", id, input);
  }

  @PostMapping("/holiday-orders/{id}/voucher")
  public Object holiday(@AuthenticationPrincipal SessionUser user, @PathVariable long id,
                        @RequestBody Apply input) {
    return vouchers.apply(user.id(), "HOLIDAY", id, input);
  }
}
