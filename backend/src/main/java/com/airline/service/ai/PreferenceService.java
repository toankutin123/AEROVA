package com.airline.service.ai;

import com.airline.dto.ai.AiDtos.*;
import com.airline.repository.ai.PersonalizationRepository;
import com.airline.service.holidays.HolidayService;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: PreferenceService.
 *
 * <p>Xử lý lưu/xóa sở thích có kiểm tra phiên bản, phản hồi combo và xác nhận đề xuất AI.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class PreferenceService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final PersonalizationRepository repo;
  private final HolidayService holidays;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public PreferenceService(PersonalizationRepository r, HolidayService h) {
    repo = r;
    holidays = h;
  }

  // Lấy một bản ghi và báo lỗi nếu không tồn tại hoặc không được phép xem.
  public Preferences get(long user) {
    return repo.get(user);
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Kiểm tra và lưu dữ liệu; tùy lớp có thể dùng version để ngăn ghi đè từ tab cũ.
  public Preferences save(long user, Preferences p) {
    repo.lock(user);
    return saveLocked(user, p);
  }

  private Preferences saveLocked(long user, Preferences p) {
    if (
      !p.version().equals(repo.get(user).version())
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Sở thích đã đổi ở nơi khác. Tải lại trước khi lưu."
    );
    var saved = new Preferences(
      p.enabled(),
      p.behaviorLearning(),
      p.origin(),
      p.budgetPerPerson(),
      p.styles().stream().distinct().toList(),
      p.companions(),
      p.flightTime(),
      p.directOnly(),
      p.version() + 1
    );
    repo.save(user, saved);
    repo.clearDrafts(user);
    if (!p.enabled()) repo.clearSignals(user);
    else if (!p.behaviorLearning()) repo.clearLikes(user);
    return saved;
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Xác minh token rồi đặt mật khẩu mới và vô hiệu hóa phiên cũ.
  public Preferences reset(long user) {
    repo.lock(user);
    var old = repo.get(user);
    return saveLocked(
      user,
      new Preferences(
        false,
        false,
        "",
        0,
        List.of(),
        "ANY",
        "ANY",
        false,
        old.version()
      )
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Thực hiện thao tác clearFeedback trong phạm vi xử lý lưu/xóa sở thích có kiểm tra phiên bản, phản hồi combo và xác nhận đề xuất AI.
  public void clearFeedback(long user) {
    repo.lock(user);
    repo.clearSignals(user);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Ghi nhận lựa chọn Quan tâm hoặc Không phù hợp để cải thiện gợi ý.
  public void feedback(long user, Feedback f) {
    repo.lock(user);
    var p = repo.get(user);
    holidays.get(f.packageId(), false);
    if (!p.enabled()) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Bật cá nhân hóa trong Sở thích của tôi trước khi gửi phản hồi."
    );
    if (
      f.action().equals("LIKE") && !p.behaviorLearning()
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Bật học từ phản hồi nếu bạn muốn lưu mục quan tâm."
    );
    repo.signal(
      user,
      f.packageId(),
      f.action().equals("LIKE"),
      f.action().equals("DISMISS")
    );
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Tạo bản nháp thay đổi để người dùng xem trước; chưa ghi vào sở thích chính.
  public Map<String, Object> propose(long user, Preferences p) {
    repo.lock(user);
    if (
      !p.version().equals(repo.get(user).version())
    ) throw new ResponseStatusException(
      HttpStatus.CONFLICT,
      "Sở thích vừa thay đổi. Gửi lại câu hỏi để tạo đề xuất mới."
    );
    return Map.of("id", repo.propose(user, p), "preferences", p);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Xác nhận thao tác đang chờ sau khi kiểm tra quyền sở hữu và phiên bản dữ liệu.
  public Preferences confirm(long user, String id) {
    repo.lock(user);
    var p = repo.draft(user, id);
    return saveLocked(user, p);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Từ chối và xóa thao tác đang chờ mà không cập nhật dữ liệu chính.
  public void reject(long user, String id) {
    repo.lock(user);
    repo.draft(user, id);
    repo.consume(user, id);
  }

  // Transaction bảo đảm các bước cập nhật cùng commit; lỗi giữa chừng sẽ rollback toàn bộ.
  @Transactional
  // Ghi nhận một lượt sử dụng và chặn khi vượt quota ngày.
  public void use(long user, int max) {
    repo.lock(user);
    if (!repo.countUsage(user, max)) throw new ResponseStatusException(
      HttpStatus.TOO_MANY_REQUESTS,
      "Bạn đã dùng hết số lượt AI trong ngày. Có thể tiếp tục lọc combo hoặc thử lại ngày mai."
    );
  }
}
