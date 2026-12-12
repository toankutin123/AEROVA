package com.airline.controller.ai;

import com.airline.dto.ai.AiDtos.AdminChat;
import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.ai.*;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/** SecurityConfig bảo vệ /api/admin/** bằng ROLE_ADMIN; service kiểm tra quyền thêm một lớp. */
@RestController @RequestMapping("/api/admin/ai")
public class AdminAiController {
  private final AdminAiService ai;private final AdminAiContextService context;private final AiMemoryService memory;
  public AdminAiController(AdminAiService ai,AdminAiContextService context,AiMemoryService memory){this.ai=ai;this.context=context;this.memory=memory;}
  @GetMapping("/status") public Object status(@AuthenticationPrincipal SessionUser u){return ai.status(u.id());}
  @GetMapping("/snapshot") public Object snapshot(@AuthenticationPrincipal SessionUser u,@RequestParam(required=false) LocalDate from,@RequestParam(required=false) LocalDate to){return context.snapshot(u.id(),from,to);}
  @PostMapping("/chat") public Object chat(@AuthenticationPrincipal SessionUser u,@Valid @RequestBody AdminChat c){return ai.chat(u.id(),c);}
  @GetMapping("/conversations") public Object list(@AuthenticationPrincipal SessionUser u){context.requireAdmin(u.id());return memory.conversations(u.id(),"ADMIN");}
  @GetMapping("/conversations/{id}") public Object get(@AuthenticationPrincipal SessionUser u,@PathVariable String id){context.requireAdmin(u.id());return memory.conversation(u.id(),id,"ADMIN");}
  @DeleteMapping("/conversations/{id}") public Object delete(@AuthenticationPrincipal SessionUser u,@PathVariable String id){context.requireAdmin(u.id());memory.deleteConversation(u.id(),id,"ADMIN");return Map.of("message","Đã xóa hội thoại.");}
  @DeleteMapping("/conversations") public Object clear(@AuthenticationPrincipal SessionUser u){context.requireAdmin(u.id());memory.deleteHistory(u.id(),"ADMIN");return Map.of("message","Đã xóa lịch sử quản trị.");}
}
