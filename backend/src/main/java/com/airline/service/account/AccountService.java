package com.airline.service.account;

import static org.springframework.http.HttpStatus.*;

import com.airline.dto.account.AccountDtos.AccessRequest;
import com.airline.dto.account.AccountDtos.PasswordRequest;
import com.airline.dto.account.AccountDtos.ProfileRequest;
import com.airline.dto.auth.AuthDtos.UserView;
import com.airline.repository.account.AccountRepository;
import com.airline.service.transfer.TransferService;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: AccountService.
 *
 * <p>Xử lý nghiệp vụ hồ sơ, đổi mật khẩu, khóa/mở tài khoản và phân quyền người dùng.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class AccountService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate jdbc;
  private final AccountRepository accounts;
  private final PasswordEncoder passwords;
  private final TransferService transfers;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public AccountService(
    JdbcTemplate j,
    AccountRepository a,
    PasswordEncoder p,
    TransferService t
  ) {
    jdbc = j;
    accounts = a;
    passwords = p;
    transfers = t;
  }

  // Thực hiện thao tác users trong phạm vi xử lý nghiệp vụ hồ sơ, đổi mật khẩu, khóa/mở tài khoản và phân quyền người dùng.
  public List<UserView> users() {
    return jdbc
      .queryForList("SELECT id FROM app_users ORDER BY id", Long.class)
      .stream()
      .map(id -> UserView.from(accounts.byId(id).orElseThrow()))
      .toList();
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác access trong phạm vi xử lý nghiệp vụ hồ sơ, đổi mật khẩu, khóa/mở tài khoản và phân quyền người dùng.
  public UserView access(long actor, long target, AccessRequest r) {
    transfers.lock();
    jdbc.queryForList(
      "SELECT * FROM app_settings WHERE setting_key='admin-lock' FOR UPDATE"
    );
    var a = accounts
      .byId(target)
      .orElseThrow(() ->
        new ResponseStatusException(NOT_FOUND, "Tài khoản không tồn tại.")
      );
    if (
      actor == target && (!r.enabled() || !r.role().equals("ADMIN"))
    ) throw new ResponseStatusException(
      CONFLICT,
      "Bạn không thể tự khóa hoặc hạ quyền tài khoản đang sử dụng."
    );
    if (
      a.enabled() &&
      a.role().equals("ADMIN") &&
      (!r.enabled() || !r.role().equals("ADMIN")) &&
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM app_users WHERE role='ADMIN' AND enabled=TRUE",
        Integer.class
      ) <= 1
    ) throw new ResponseStatusException(
      CONFLICT,
      "Cần giữ ít nhất một quản trị viên đang hoạt động."
    );
    if (!r.role().equals(a.role()) || r.enabled() != a.enabled()) jdbc.update(
      "UPDATE app_users SET role=?,enabled=?,session_version=session_version+1 WHERE id=?",
      r.role(),
      r.enabled(),
      target
    );
    if (a.enabled() && !r.enabled()) transfers.accountDisabled(target);
    return UserView.from(accounts.byId(target).orElseThrow());
  }

  // Thực hiện thao tác profile trong phạm vi xử lý nghiệp vụ hồ sơ, đổi mật khẩu, khóa/mở tài khoản và phân quyền người dùng.
  public UserView profile(long id, ProfileRequest r) {
    if (r.name().strip().length() < 2) throw new ResponseStatusException(
      BAD_REQUEST,
      "Họ tên cần ít nhất 2 ký tự."
    );
    jdbc.update(
      "UPDATE app_users SET display_name=?,phone=? WHERE id=?",
      r.name().strip(),
      r.phone().strip(),
      id
    );
    return UserView.from(accounts.byId(id).orElseThrow());
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác password trong phạm vi xử lý nghiệp vụ hồ sơ, đổi mật khẩu, khóa/mở tài khoản và phân quyền người dùng.
  public void password(long id, PasswordRequest r) {
    jdbc.queryForList("SELECT id FROM app_users WHERE id=? FOR UPDATE", id);
    var a = accounts.byId(id).orElseThrow();
    if (
      !passwords.matches(r.currentPassword(), a.passwordHash())
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Mật khẩu hiện tại chưa đúng."
    );
    if (
      passwords.matches(r.password(), a.passwordHash())
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Hãy chọn mật khẩu mới khác mật khẩu hiện tại."
    );
    jdbc.update(
      "UPDATE app_users SET password_hash=?,session_version=session_version+1 WHERE id=?",
      passwords.encode(r.password()),
      id
    );
    jdbc.update("DELETE FROM password_reset_tokens WHERE user_id=?", id);
  }
}
