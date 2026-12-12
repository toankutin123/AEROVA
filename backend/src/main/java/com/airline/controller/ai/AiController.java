package com.airline.controller.ai;

import com.airline.dto.ai.AiDtos.*;
import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.ai.*;
import jakarta.validation.Valid;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: AiController.
 *
 * <p>Cung cấp API sở thích, phản hồi gợi ý, đề xuất combo và hội thoại AEROVA AI theo tài khoản.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api/personalization")
public class AiController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final PreferenceService prefs;
  private final RecommendationService recommendations;
  private final AiAssistantService ai;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AiController(
    PreferenceService p,
    RecommendationService r,
    AiAssistantService a
  ) {
    prefs = p;
    recommendations = r;
    ai = a;
  }

  @GetMapping("/preferences")
  // Đọc sở thích của chính tài khoản đang đăng nhập.
  public Object preferences(@AuthenticationPrincipal SessionUser u) {
    return prefs.get(u.id());
  }

  @PutMapping("/preferences")
  // Kiểm tra và lưu dữ liệu; tùy lớp có thể dùng version để ngăn ghi đè từ tab cũ.
  public Object save(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody Preferences p
  ) {
    return prefs.save(u.id(), p);
  }

  @DeleteMapping("/preferences")
  // Đặt lại dữ liệu về trạng thái mặc định theo đúng phạm vi của nghiệp vụ hiện tại.
  public Object reset(@AuthenticationPrincipal SessionUser u) {
    return prefs.reset(u.id());
  }

  @DeleteMapping("/feedback")
  // Xóa dữ liệu thuộc phạm vi hiện tại của tài khoản.
  public Object clear(@AuthenticationPrincipal SessionUser u) {
    prefs.clearFeedback(u.id());
    return Map.of("message", "Đã xóa phản hồi gợi ý.");
  }

  @PostMapping("/feedback")
  // Ghi nhận lựa chọn Quan tâm hoặc Không phù hợp để cải thiện gợi ý.
  public Object feedback(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody Feedback f
  ) {
    prefs.feedback(u.id(), f);
    return Map.of("message", "Đã ghi nhận phản hồi.");
  }

  @PostMapping("/recommendations")
  // Tạo danh sách combo phù hợp từ dữ liệu và giá do backend quản lý.
  public Object recommendations(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody Criteria c
  ) {
    return recommendations.recommend(u.id(), c);
  }

  @GetMapping("/ai/status")
  // Trả trạng thái hiện tại; không thực hiện hành động nghiệp vụ mới.
  public Object status() {
    return ai.status();
  }

  @PostMapping("/ai/chat")
  // Phân tích nhu cầu qua OpenRouter rồi chuyển kết quả có cấu trúc vào nghiệp vụ nội bộ.
  public Object chat(
    @AuthenticationPrincipal SessionUser u,
    @Valid @RequestBody Chat c
  ) {
    return ai.chat(u.id(), c);
  }

  @PostMapping("/ai/proposals/{id}/confirm")
  // Xác nhận thao tác đang chờ sau khi kiểm tra quyền sở hữu và phiên bản dữ liệu.
  public Object confirm(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable String id
  ) {
    return prefs.confirm(u.id(), id);
  }

  @DeleteMapping("/ai/proposals/{id}")
  // Từ chối và xóa thao tác đang chờ mà không cập nhật dữ liệu chính.
  public Object reject(
    @AuthenticationPrincipal SessionUser u,
    @PathVariable String id
  ) {
    prefs.reject(u.id(), id);
    return Map.of("message", "Không lưu đề xuất này.");
  }
}
