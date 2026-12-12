package com.airline.controller.common;

import com.airline.dto.auth.AuthDtos.Message;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mail.MailException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP CONTROLLER / API: ApiErrors.
 *
 * <p>Chuẩn hóa lỗi validation, lỗi nghiệp vụ và lỗi hệ thống thành JSON an toàn cho frontend.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @RestController biến giá trị trả về thành JSON; @RequestMapping đặt đường dẫn gốc cho nhóm API.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@RestControllerAdvice
public class ApiErrors {

  @ExceptionHandler(ResponseStatusException.class)
  ResponseEntity<Message> status(ResponseStatusException e) {
    return ResponseEntity.status(e.getStatusCode()).body(
      new Message(e.getReason())
    );
  }

  @ExceptionHandler(DuplicateKeyException.class)
  ResponseEntity<Message> duplicate() {
    return ResponseEntity.status(409).body(
      new Message(
        "Email này đã được sử dụng. Hãy đăng nhập hoặc khôi phục mật khẩu."
      )
    );
  }

  @ExceptionHandler({
    MethodArgumentNotValidException.class,
    HttpMessageNotReadableException.class,
    org.springframework.web.method.annotation.MethodArgumentTypeMismatchException.class,
  })
  ResponseEntity<Message> invalid() {
    return ResponseEntity.badRequest().body(
      new Message(
        "Thông tin chưa hợp lệ. Kiểm tra các trường bắt buộc, độ dài và giới hạn số trên biểu mẫu."
      )
    );
  }

  @ExceptionHandler(MailException.class)
  ResponseEntity<Message> mail() {
    return ResponseEntity.status(503).body(
      new Message("Chưa thể gửi email lúc này. Vui lòng thử lại sau.")
    );
  }

  @ExceptionHandler(Exception.class)
  ResponseEntity<Message> unexpected(Exception e) {
    LoggerFactory.getLogger(getClass()).error("Unexpected API error", e);
    return ResponseEntity.internalServerError().body(
      new Message("Có lỗi xảy ra. Vui lòng thử lại sau.")
    );
  }
}
