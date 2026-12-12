package com.airline.controller.review;

import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.review.ReviewDtos.Review;
import com.airline.service.review.ReviewService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: ReviewController.
 *
 * <p>Cung cấp API gửi đánh giá chuyến đi và quản trị nội dung đánh giá.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api")
public class ReviewController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final ReviewService service;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public ReviewController(ReviewService service) {
    this.service = service;
  }

  @GetMapping("/transfers/{id}/extras")
  // Thực hiện thao tác extras trong phạm vi cung cấp API gửi đánh giá chuyến đi và quản trị nội dung đánh giá.
  public Object extras(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id
  ) {
    return service.transferExtras(user.id(), id);
  }

  @PostMapping("/transfers/{id}/review")
  // Thực hiện thao tác review trong phạm vi cung cấp API gửi đánh giá chuyến đi và quản trị nội dung đánh giá.
  public Object review(
    @AuthenticationPrincipal SessionUser user,
    @PathVariable long id,
    @Valid @RequestBody Review r
  ) {
    return service.review(
      user.id(),
      id,
      r.driverRating(),
      r.qualityRating(),
      r.comment()
    );
  }

  @GetMapping("/admin/reviews")
  // Thực hiện thao tác reviews trong phạm vi cung cấp API gửi đánh giá chuyến đi và quản trị nội dung đánh giá.
  public Object reviews() {
    return service.reviews();
  }
}
