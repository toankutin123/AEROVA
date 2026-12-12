package com.airline.controller.ai;

import com.airline.dto.ai.AiDtos.*;
import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.service.ai.AiMemoryService;
import com.airline.service.ai.AiTravelContextService;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

/** API riêng cho bộ nhớ và hội thoại của người đang đăng nhập, không nhận userId từ client. */
@RestController @RequestMapping("/api/personalization/ai")
public class AiMemoryController {
  private final AiMemoryService memory;
  private final AiTravelContextService travel;
  public AiMemoryController(AiMemoryService memory,AiTravelContextService travel) { this.memory=memory;this.travel=travel; }
  @GetMapping("/travel-context") public Object travelContext(@AuthenticationPrincipal SessionUser u) { return travel.snapshot(u.id()); }
  @GetMapping("/memory") public Object memory(@AuthenticationPrincipal SessionUser u) { return memory.memory(u.id()); }
  @PutMapping("/memory/settings") public Object settings(@AuthenticationPrincipal SessionUser u,@Valid @RequestBody MemorySettings s) { return memory.configure(u.id(),s); }
  @PostMapping("/memory/notes") public Object add(@AuthenticationPrincipal SessionUser u,@Valid @RequestBody MemoryNote n) { return memory.add(u.id(),n.text()); }
  @PutMapping("/memory/notes/{id}") public Object edit(@AuthenticationPrincipal SessionUser u,@PathVariable String id,@Valid @RequestBody MemoryNote n) { return memory.edit(u.id(),id,n.text()); }
  @DeleteMapping("/memory/notes/{id}") public Object remove(@AuthenticationPrincipal SessionUser u,@PathVariable String id) { memory.remove(u.id(),id); return Map.of("message","Đã xóa ghi chú."); }
  @DeleteMapping("/memory") public Object clear(@AuthenticationPrincipal SessionUser u) { memory.clear(u.id()); return Map.of("message","Đã xóa bộ nhớ du lịch mở rộng."); }
  @PostMapping("/memory/proposals/{id}/confirm") public Object confirm(@AuthenticationPrincipal SessionUser u,@PathVariable String id) { return memory.confirm(u.id(),id); }
  @DeleteMapping("/memory/proposals/{id}") public Object reject(@AuthenticationPrincipal SessionUser u,@PathVariable String id) { memory.reject(u.id(),id); return Map.of("message","Không lưu đề xuất."); }
  @GetMapping("/conversations") public Object list(@AuthenticationPrincipal SessionUser u) { return memory.conversations(u.id(),"TRAVEL"); }
  @GetMapping("/conversations/{id}") public Object get(@AuthenticationPrincipal SessionUser u,@PathVariable String id) { return memory.conversation(u.id(),id,"TRAVEL"); }
  @DeleteMapping("/conversations/{id}") public Object removeConversation(@AuthenticationPrincipal SessionUser u,@PathVariable String id) { memory.deleteConversation(u.id(),id,"TRAVEL"); return Map.of("message","Đã xóa hội thoại."); }
  @DeleteMapping("/conversations") public Object clearHistory(@AuthenticationPrincipal SessionUser u) { memory.deleteHistory(u.id(),"TRAVEL"); return Map.of("message","Đã xóa lịch sử hội thoại."); }
}
