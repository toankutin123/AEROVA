package com.airline.service.security;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * LỚP SERVICE / NGHIỆP VỤ: DocumentCrypto.
 *
 * <p>Mã hóa và giải mã giấy tờ nhạy cảm của tài xế bằng khóa lưu riêng ngoài database.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Component
public class DocumentCrypto {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final SecretKeySpec key;
  private final SecureRandom random = new SecureRandom();

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public DocumentCrypto(
    @Value("${app.document-secret:}") String secret,
    @Value("${app.document-key-file:./data/document.key}") String keyFile
  ) throws Exception {
    if (secret.isBlank()) {
      var path = java.nio.file.Path.of(keyFile).toAbsolutePath();
      java.nio.file.Files.createDirectories(path.getParent());
      if (!java.nio.file.Files.exists(path)) {
        byte[] generated = new byte[32];
        random.nextBytes(generated);
        try {
          java.nio.file.Files.writeString(
            path,
            Base64.getEncoder().encodeToString(generated),
            java.nio.file.StandardOpenOption.CREATE_NEW
          );
          try {
            java.nio.file.Files.setPosixFilePermissions(
              path,
              java.nio.file.attribute.PosixFilePermissions.fromString(
                "rw-------"
              )
            );
          } catch (UnsupportedOperationException ignored) {
            /* Windows uses filesystem ACLs. */
          }
        } catch (java.nio.file.FileAlreadyExistsException ignored) {
          /* Another startup generated it. */
        }
      }
      secret = java.nio.file.Files.readString(path).strip();
    }
    if (secret.length() < 32) throw new IllegalStateException(
      "DOCUMENT_SECRET cần ít nhất 32 ký tự."
    );
    key = new SecretKeySpec(
      MessageDigest.getInstance("SHA-256").digest(
        secret.getBytes(StandardCharsets.UTF_8)
      ),
      "AES"
    );
  }

  // Thực hiện thao tác encrypt trong phạm vi mã hóa và giải mã giấy tờ nhạy cảm của tài xế bằng khóa lưu riêng ngoài database.
  public String encrypt(String text) {
    try {
      byte[] iv = new byte[12];
      random.nextBytes(iv);
      var cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(128, iv));
      byte[] encrypted = cipher.doFinal(text.getBytes(StandardCharsets.UTF_8));
      byte[] result = new byte[iv.length + encrypted.length];
      System.arraycopy(iv, 0, result, 0, iv.length);
      System.arraycopy(encrypted, 0, result, iv.length, encrypted.length);
      return Base64.getEncoder().encodeToString(result);
    } catch (Exception e) {
      throw new IllegalStateException("Không thể bảo vệ giấy tờ.", e);
    }
  }

  // Thực hiện thao tác decrypt trong phạm vi mã hóa và giải mã giấy tờ nhạy cảm của tài xế bằng khóa lưu riêng ngoài database.
  public String decrypt(String encoded) {
    try {
      byte[] all = Base64.getDecoder().decode(encoded),
        iv = java.util.Arrays.copyOfRange(all, 0, 12),
        data = java.util.Arrays.copyOfRange(all, 12, all.length);
      var cipher = Cipher.getInstance("AES/GCM/NoPadding");
      cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(128, iv));
      return new String(cipher.doFinal(data), StandardCharsets.UTF_8);
    } catch (Exception e) {
      throw new IllegalStateException("Không thể đọc giấy tờ.", e);
    }
  }
}
