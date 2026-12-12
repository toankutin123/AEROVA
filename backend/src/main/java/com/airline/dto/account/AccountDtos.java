package com.airline.dto.account;

import jakarta.validation.constraints.*;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: AccountDtos.
 *
 * <p>Nhóm DTO định nghĩa dữ liệu vào/ra và ràng buộc validation của tài khoản.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class AccountDtos {

  // Thực hiện thao tác AccessRequest trong phạm vi nhóm DTO định nghĩa dữ liệu vào/ra và ràng buộc validation của tài khoản.
  public record AccessRequest(
    @NotNull @Pattern(regexp = "USER|ADMIN") String role,
    @NotNull Boolean enabled
  ) {}

  // Thực hiện thao tác ProfileRequest trong phạm vi nhóm DTO định nghĩa dữ liệu vào/ra và ràng buộc validation của tài khoản.
  public record ProfileRequest(
    @NotBlank @Size(min = 2, max = 80) String name,
    @NotNull @Pattern(regexp = "[+0-9 ()-]{0,20}") String phone
  ) {}

  // Thực hiện thao tác PasswordRequest trong phạm vi nhóm DTO định nghĩa dữ liệu vào/ra và ràng buộc validation của tài khoản.
  public record PasswordRequest(
    @NotBlank @Size(max = 128) String currentPassword,
    @NotBlank @Size(min = 8, max = 128) String password
  ) {}
}
