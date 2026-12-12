package com.airline.dto.auth;

import com.airline.entity.account.Account;
import jakarta.validation.constraints.*;
import java.io.Serializable;
import java.time.OffsetDateTime;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: AuthDtos.
 *
 * <p>Nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class AuthDtos {

  private AuthDtos() {}

  // Thực hiện thao tác RegisterRequest trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record RegisterRequest(
    @NotBlank @Size(min = 2, max = 80) String name,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(min = 8, max = 128) String password
  ) {}

  // Thực hiện thao tác LoginRequest trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record LoginRequest(
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(max = 128) String password
  ) {}

  // Thực hiện thao tác ForgotRequest trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record ForgotRequest(@NotBlank @Email @Size(max = 254) String email) {}

  // Thực hiện thao tác ResetRequest trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record ResetRequest(
    @NotBlank @Size(max = 100) String token,
    @NotBlank @Size(min = 8, max = 128) String password
  ) {}

  // Thực hiện thao tác SessionUser trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record SessionUser(long id, int version) implements Serializable {}

  // Thực hiện thao tác UserView trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record UserView(
    long id,
    String name,
    String email,
    String role,
    boolean enabled,
    String phone,
    OffsetDateTime joinedAt
  ) {
    public static UserView from(Account a) {
      return new UserView(
        a.id(),
        a.displayName(),
        a.email(),
        a.role(),
        a.enabled(),
        a.phone(),
        a.createdAt()
      );
    }
  }

  // Thực hiện thao tác Message trong phạm vi nhóm DTO định nghĩa dữ liệu đăng ký, đăng nhập, phiên người dùng và đặt lại mật khẩu.
  public record Message(String message) {}
}
