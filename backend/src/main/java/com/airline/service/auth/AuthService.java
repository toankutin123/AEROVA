package com.airline.service.auth;

import com.airline.dto.auth.AuthDtos.LoginRequest;
import com.airline.dto.auth.AuthDtos.RegisterRequest;
import com.airline.entity.account.Account;
import com.airline.repository.account.AccountRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: AuthService.
 *
 * <p>Xử lý đăng ký, đăng nhập, phiên, xác thực mật khẩu và trạng thái tài khoản.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class AuthService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final AccountRepository accounts;
  private final PasswordEncoder passwords;
  private final String dummyHash;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AuthService(AccountRepository a, PasswordEncoder p) {
    accounts = a;
    passwords = p;
    dummyHash = p.encode("unused-timing-placeholder");
  }

  // Thực hiện thao tác normalize trong phạm vi xử lý đăng ký, đăng nhập, phiên, xác thực mật khẩu và trạng thái tài khoản.
  public static String normalize(String email) {
    return email.strip().toLowerCase(Locale.ROOT);
  }

  // Kiểm tra dữ liệu và tạo tài khoản mới.
  public Account register(RegisterRequest r) {
    String name = r.name().strip();
    if (name.length() < 2) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Họ tên cần ít nhất 2 ký tự."
    );
    return accounts.create(
      name,
      normalize(r.email()),
      passwords.encode(r.password())
    );
  }

  // Xác thực thông tin đăng nhập và tạo phiên cho tài khoản hợp lệ.
  public Account login(LoginRequest r) {
    var user = accounts.byEmail(normalize(r.email()));
    boolean matched = passwords.matches(
      r.password(),
      user.map(Account::passwordHash).orElse(dummyHash)
    );
    if (!matched || user.isEmpty()) throw new ResponseStatusException(
      HttpStatus.UNAUTHORIZED,
      "Email hoặc mật khẩu chưa chính xác."
    );
    if (!user.get().enabled()) throw new ResponseStatusException(
      HttpStatus.FORBIDDEN,
      "Tài khoản đã bị khóa. Vui lòng liên hệ quản trị viên."
    );
    return user.get();
  }
}
