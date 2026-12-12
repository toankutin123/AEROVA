package com.airline.controller.auth;

import com.airline.dto.auth.AuthDtos.ForgotRequest;
import com.airline.dto.auth.AuthDtos.LoginRequest;
import com.airline.dto.auth.AuthDtos.Message;
import com.airline.dto.auth.AuthDtos.RegisterRequest;
import com.airline.dto.auth.AuthDtos.ResetRequest;
import com.airline.dto.auth.AuthDtos.SessionUser;
import com.airline.dto.auth.AuthDtos.UserView;
import com.airline.repository.account.AccountRepository;
import com.airline.service.auth.AuthRateLimiter;
import com.airline.service.auth.AuthService;
import com.airline.service.auth.ResetPasswordService;
import jakarta.servlet.http.*;
import jakarta.validation.Valid;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

/**
 * LỚP CONTROLLER / API: AuthController.
 *
 * <p>Cung cấp API đăng ký, đăng nhập, đăng xuất, phiên hiện tại, CSRF và khôi phục mật khẩu.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final AuthService auth;
  private final ResetPasswordService reset;
  private final AccountRepository accounts;
  private final SecurityContextRepository contexts;
  private final AuthRateLimiter limiter;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AuthController(
    AuthService a,
    ResetPasswordService r,
    AccountRepository u,
    SecurityContextRepository c,
    AuthRateLimiter l
  ) {
    auth = a;
    reset = r;
    accounts = u;
    contexts = c;
    limiter = l;
  }

  @GetMapping("/csrf")
  // Cấp CSRF token để frontend gửi kèm các request thay đổi dữ liệu.
  public Map<String, String> csrf(CsrfToken token) {
    return Map.of(
      "token",
      token.getToken(),
      "headerName",
      token.getHeaderName()
    );
  }

  @PostMapping("/register")
  @ResponseStatus(HttpStatus.CREATED)
  // Kiểm tra dữ liệu và tạo tài khoản mới.
  public UserView register(
    @Valid @RequestBody RegisterRequest body,
    HttpServletRequest req
  ) {
    limiter.check("register:" + req.getRemoteAddr());
    return UserView.from(auth.register(body));
  }

  @PostMapping("/login")
  // Xác thực thông tin đăng nhập và tạo phiên cho tài khoản hợp lệ.
  public UserView login(
    @Valid @RequestBody LoginRequest body,
    HttpServletRequest req,
    HttpServletResponse res
  ) {
    limiter.check("login:" + req.getRemoteAddr());
    var user = auth.login(body);
    req.getSession(true);
    req.changeSessionId();
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
      UsernamePasswordAuthenticationToken.authenticated(
        new SessionUser(user.id(), user.sessionVersion()),
        null,
        List.of(new SimpleGrantedAuthority("ROLE_" + user.role()))
      )
    );
    SecurityContextHolder.setContext(context);
    contexts.saveContext(context, req, res);
    return UserView.from(user);
  }

  @GetMapping("/me")
  // Trả thông tin tài khoản đang gắn với phiên đăng nhập.
  public UserView me(@AuthenticationPrincipal SessionUser user) {
    return UserView.from(accounts.byId(user.id()).orElseThrow());
  }

  @PostMapping("/forgot-password")
  // Tạo yêu cầu khôi phục mật khẩu mà không làm lộ tài khoản có tồn tại hay không.
  public Message forgot(
    @Valid @RequestBody ForgotRequest body,
    HttpServletRequest req
  ) {
    limiter.check("forgot:" + req.getRemoteAddr());
    return new Message(reset.request(body.email()));
  }

  @PostMapping("/reset-password")
  // Xác minh token rồi đặt mật khẩu mới và vô hiệu hóa phiên cũ.
  public Message reset(
    @Valid @RequestBody ResetRequest body,
    HttpServletRequest req
  ) {
    limiter.check("reset:" + req.getRemoteAddr());
    reset.reset(body.token(), body.password());
    return new Message("Mật khẩu đã được cập nhật. Bạn có thể đăng nhập lại.");
  }
}
