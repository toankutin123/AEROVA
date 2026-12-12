package com.airline.dto.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.util.List;

/**
 * LỚP DTO / DỮ LIỆU TRUYỀN: AiDtos.
 *
 * <p>Nhóm DTO định nghĩa sở thích, tiêu chí tìm kiếm, hội thoại và phản hồi cá nhân hóa.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> Các annotation Jakarta Validation như @NotBlank, @Size và @Pattern chặn dữ liệu sai ngay tại biên API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
public final class AiDtos {

  // Thực hiện thao tác Preferences trong phạm vi nhóm DTO định nghĩa sở thích, tiêu chí tìm kiếm, hội thoại và phản hồi cá nhân hóa.
  public record Preferences(
    boolean enabled,
    boolean behaviorLearning,
    @NotNull @Pattern(regexp = "|HAN|SGN") String origin,
    @Min(0) @Max(100000000) long budgetPerPerson,
    @NotNull
    @Size(max = 5)
    List<@NotNull @Pattern(
      regexp = "BEACH|MOUNTAIN|CULTURE|FOOD|RELAX"
    ) String> styles,
    @NotNull
    @Pattern(regexp = "ANY|SOLO|COUPLE|FAMILY|FRIENDS")
    String companions,
    @NotNull
    @Pattern(regexp = "ANY|MORNING|AFTERNOON|EVENING")
    String flightTime,
    boolean directOnly,
    @NotNull @Min(0) Integer version
  ) {}

  // Thực hiện thao tác Criteria trong phạm vi nhóm DTO định nghĩa sở thích, tiêu chí tìm kiếm, hội thoại và phản hồi cá nhân hóa.
  public record Criteria(
    @Pattern(regexp = "|HAN|SGN") String origin,
    @Pattern(regexp = "|[A-Z]{3}") String destination,
    @Size(max = 10) String date,
    @Min(1) @Max(6) Integer adults,
    @Min(0) @Max(100000000) Long budgetPerPerson,
    @Size(max = 5)
    List<@NotNull @Pattern(
      regexp = "BEACH|MOUNTAIN|CULTURE|FOOD|RELAX"
    ) String> styles
  ) {}

  // Thực hiện thao tác Chat trong phạm vi nhóm DTO định nghĩa sở thích, tiêu chí tìm kiếm, hội thoại và phản hồi cá nhân hóa.
  public record Chat(
    @NotBlank @Size(max = 2000) String message,
    @NotNull @Size(max = 6) List<@NotBlank @Size(max = 2000) String> history,
    @Pattern(regexp = "[a-f0-9-]{36}") String conversationId
  ) {
    // Tương thích các client cũ; lịch sử đáng tin cậy được lấy từ database.
    public Chat(String message, List<String> history) { this(message, history, null); }
  }

  // historyEnabled là lựa chọn riêng, mặc định tắt; client cũ không gửi thì giữ lựa chọn hiện tại.
  public record MemorySettings(boolean enabled, @NotNull @Min(0) Integer version, Boolean historyEnabled) {
    public MemorySettings(boolean enabled, Integer version) { this(enabled, version, null); }
  }
  public record MemoryNote(@NotBlank @Size(max=500) String text) {}
  public record AdminChat(@NotBlank @Size(max=2000) String message,
    @Pattern(regexp="[a-f0-9-]{36}") String conversationId,
    java.time.LocalDate from, java.time.LocalDate to) {}

  // Thực hiện thao tác Feedback trong phạm vi nhóm DTO định nghĩa sở thích, tiêu chí tìm kiếm, hội thoại và phản hồi cá nhân hóa.
  public record Feedback(
    @NotBlank @Size(max = 60) String packageId,
    @NotNull @Pattern(regexp = "LIKE|DISMISS") String action
  ) {}
}
