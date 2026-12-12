package com.airline.controller.review;
import com.airline.service.review.DriverReviewAnalysis;
import com.airline.service.ai.*;
import org.springframework.beans.factory.annotation.Value;
import com.airline.dto.auth.AuthDtos.SessionUser;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/admin/driver-review-analysis")
public class DriverReviewAnalysisController {
 private final DriverReviewAnalysis service;private final PreferenceService usage;private final OpenRouterClient provider;private final int limit;
 public DriverReviewAnalysisController(DriverReviewAnalysis service,PreferenceService usage,OpenRouterClient provider,@Value("${app.ai.daily-limit:30}") int limit){this.service=service;this.usage=usage;this.provider=provider;this.limit=Math.max(1,Math.min(500,limit));}
 @GetMapping public Object drivers(){return service.drivers();}
 @PostMapping("/{id}") public Object analyze(@AuthenticationPrincipal SessionUser admin,@PathVariable long id){if(provider.configured())usage.use(admin.id(),limit);return service.analyze(id);}
 // Admin chốt hành động sau khi xem dữ liệu; AI không tự gửi thông báo tới tài xế.
 public record Decision(@NotNull @Pattern(regexp="PRAISE|COACH") String type,@NotBlank @Size(max=300) String note) {}
 @PostMapping("/{id}/action") public Object act(@AuthenticationPrincipal SessionUser admin,@PathVariable long id,@Valid @RequestBody Decision decision){return service.act(admin.id(),id,decision.type(),decision.note());}
}
