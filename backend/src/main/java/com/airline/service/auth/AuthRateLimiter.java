package com.airline.service.auth;

import java.util.concurrent.ConcurrentHashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

/** Per-instance, fixed-window limiter for this local application. */
/**
 * LỚP SERVICE / NGHIỆP VỤ: AuthRateLimiter.
 *
 * <p>Giới hạn số lần đăng nhập/khôi phục mật khẩu để giảm dò mật khẩu và lạm dụng API.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Component
public class AuthRateLimiter {

  private record Window(long until, int count) {}

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final ConcurrentHashMap<String, Window> windows =
    new ConcurrentHashMap<>();

  // Thực hiện thao tác check trong phạm vi giới hạn số lần đăng nhập/khôi phục mật khẩu để giảm dò mật khẩu và lạm dụng API.
  public void check(String key) {
    long now = System.currentTimeMillis();
    windows.entrySet().removeIf(e -> e.getValue().until() < now);
    var w = windows.compute(key, (k, old) ->
      old == null || old.until() < now
        ? new Window(now + 900000, 1)
        : new Window(old.until(), old.count() + 1)
    );
    if (w.count() > 20) throw new ResponseStatusException(
      HttpStatus.TOO_MANY_REQUESTS,
      "Bạn đã thử quá nhiều lần. Vui lòng thử lại sau 15 phút."
    );
  }
}
