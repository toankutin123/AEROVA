package com.airline.entity.account;

import java.time.OffsetDateTime;

/**
 * LỚP ENTITY / MIỀN DỮ LIỆU: Account.
 *
 * <p>Entity miền tài khoản dùng để biểu diễn thông tin người dùng lấy từ cơ sở dữ liệu.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Lớp miền biểu diễn dữ liệu có kiểu rõ ràng khi chuyển giữa repository và service.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public record Account(
  long id,
  String displayName,
  String email,
  String passwordHash,
  int sessionVersion,
  String role,
  boolean enabled,
  String phone,
  OffsetDateTime createdAt
) {}
