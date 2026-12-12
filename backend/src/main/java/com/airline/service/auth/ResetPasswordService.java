package com.airline.service.auth;

import com.airline.repository.account.AccountRepository;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.time.OffsetDateTime;
import java.util.*;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: ResetPasswordService.
 *
 * <p>Tạo token đặt lại mật khẩu, gửi email và đổi mật khẩu khi token còn hiệu lực.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class ResetPasswordService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final JdbcTemplate jdbc;
  private final AccountRepository accounts;
  private final PasswordEncoder passwords;
  private final JavaMailSender mail;
  private final String mode, frontendUrl, from;
  private final SecureRandom random = new SecureRandom();

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public ResetPasswordService(
    JdbcTemplate jdbc,
    AccountRepository accounts,
    PasswordEncoder passwords,
    JavaMailSender mail,
    @Value("${app.mail-mode}") String mode,
    @Value("${app.frontend-url}") String frontendUrl,
    @Value("${app.mail-from}") String from
  ) {
    this.jdbc = jdbc;
    this.accounts = accounts;
    this.passwords = passwords;
    this.mail = mail;
    this.mode = mode;
    this.frontendUrl = frontendUrl;
    this.from = from;
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Thực hiện thao tác request trong phạm vi tạo token đặt lại mật khẩu, gửi email và đổi mật khẩu khi token còn hiệu lực.
  public String request(String email) {
    if (
      !Set.of("console", "smtp").contains(mode)
    ) throw new ResponseStatusException(
      HttpStatus.SERVICE_UNAVAILABLE,
      "Dịch vụ khôi phục mật khẩu chưa sẵn sàng. Vui lòng liên hệ hỗ trợ hoặc thử lại sau."
    );
    jdbc.update(
      "DELETE FROM password_reset_tokens WHERE expires_at<CURRENT_TIMESTAMP"
    );
    accounts.byEmail(AuthService.normalize(email)).ifPresent(a -> {
      byte[] bytes = new byte[32];
      random.nextBytes(bytes);
      String token = Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString(bytes);
      jdbc.update("DELETE FROM password_reset_tokens WHERE user_id=?", a.id());
      jdbc.update(
        "INSERT INTO password_reset_tokens(token_hash,user_id,expires_at) VALUES(?,?,?)",
        hash(token),
        a.id(),
        OffsetDateTime.now().plusMinutes(15)
      );
      String url =
        frontendUrl.replaceAll("/$", "") + "/reset-password#token=" + token;
      if (mode.equals("console")) LoggerFactory.getLogger(getClass()).info(
        "LOCAL RESET LINK (development only): {}",
        url
      );
      else {
        var m = new SimpleMailMessage();
        m.setFrom(from);
        m.setTo(a.email());
        m.setSubject("AEROVA — Đặt lại mật khẩu");
        m.setText(
          "Mở liên kết sau để đặt lại mật khẩu (hiệu lực 15 phút):\n" +
            url +
            "\n\nNếu bạn không yêu cầu, hãy bỏ qua email này."
        );
        mail.send(m);
      }
    });
    return mode.equals("console")
      ? "Chế độ thử nghiệm: nếu email đã đăng ký, liên kết đặt lại nằm trong cửa sổ chạy backend."
      : "Nếu email đã đăng ký, liên kết đặt lại mật khẩu sẽ được gửi đến hộp thư của bạn.";
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Xác minh token rồi đặt mật khẩu mới và vô hiệu hóa phiên cũ.
  public void reset(String token, String password) {
    var ids = jdbc.queryForList(
      "SELECT user_id FROM password_reset_tokens WHERE token_hash=? AND expires_at>CURRENT_TIMESTAMP FOR UPDATE",
      Long.class,
      hash(token)
    );
    if (ids.isEmpty()) throw new ResponseStatusException(
      HttpStatus.BAD_REQUEST,
      "Liên kết đã hết hạn hoặc đã được sử dụng. Vui lòng yêu cầu liên kết mới."
    );
    jdbc.update(
      "UPDATE app_users SET password_hash=?,session_version=session_version+1 WHERE id=?",
      passwords.encode(password),
      ids.get(0)
    );
    jdbc.update(
      "DELETE FROM password_reset_tokens WHERE user_id=?",
      ids.get(0)
    );
  }

  // Thực hiện thao tác hash trong phạm vi tạo token đặt lại mật khẩu, gửi email và đổi mật khẩu khi token còn hiệu lực.
  public static String hash(String value) {
    try {
      return HexFormat.of().formatHex(
        MessageDigest.getInstance("SHA-256").digest(
          value.getBytes(StandardCharsets.UTF_8)
        )
      );
    } catch (NoSuchAlgorithmException e) {
      throw new IllegalStateException(e);
    }
  }
}
