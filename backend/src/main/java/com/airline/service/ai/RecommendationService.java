package com.airline.service.ai;

import static org.springframework.http.HttpStatus.*;

import com.airline.dto.ai.AiDtos.*;
import com.airline.dto.holidays.HolidayDtos.*;
import com.airline.repository.ai.PersonalizationRepository;
import com.airline.service.holidays.HolidayService;
import java.text.Normalizer;
import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: RecommendationService.
 *
 * <p>Lọc và xếp hạng combo theo nhu cầu hiện tại, sở thích, ngân sách và phản hồi của người dùng.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class RecommendationService {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final PersonalizationRepository repo;
  private final HolidayService holidays;

  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  public RecommendationService(PersonalizationRepository r, HolidayService h) {
    repo = r;
    holidays = h;
  }

  private static final Map<String, String> LABELS = Map.of(
    "BEACH",
    "biển",
    "MOUNTAIN",
    "núi",
    "CULTURE",
    "văn hóa",
    "FOOD",
    "ẩm thực",
    "RELAX",
    "nghỉ dưỡng"
  );

  private String fold(Object s) {
    return Normalizer.normalize(s.toString(), Normalizer.Form.NFD)
      .replaceAll("\\p{M}", "")
      .toLowerCase(Locale.ROOT)
      .replace('đ', 'd');
  }

  private boolean match(Map<String, Object> p, String style) {
    String value = fold(p.get("tags") + " " + p.get("description"));
    return switch (style) {
      case "BEACH" -> value.contains("bien");
      case "MOUNTAIN" -> value.contains("nui") || value.contains("cao nguyen");
      case "CULTURE" -> value.contains("van hoa") ||
        value.contains("di san") ||
        value.contains("pho co");
      case "FOOD" -> value.contains("am thuc");
      case "RELAX" -> value.contains("nghi duong") ||
        value.contains("thu gian");
      default -> false;
    };
  }

  // Transaction bảo đảm toàn bộ các bước database cùng thành công hoặc cùng rollback.
  @Transactional
  // Lọc, chấm điểm và trả các combo phù hợp cùng lý do gợi ý.
  public Map<String, Object> recommend(long user, Criteria c) {
    var pref = repo.get(user);
    boolean personalized = pref.enabled();
    String origin =
      c.origin() != null && !c.origin().isBlank()
        ? c.origin()
        : personalized && !pref.origin().isBlank()
          ? pref.origin()
          : "HAN";
    var today = LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    LocalDate date;
    try {
      date =
        c.date() == null || c.date().isBlank()
          ? today.plusDays(14)
          : LocalDate.parse(c.date());
    } catch (Exception e) {
      throw new ResponseStatusException(BAD_REQUEST, "Ngày đi chưa hợp lệ.");
    }
    if (
      date.isBefore(today) || date.isAfter(today.plusDays(180))
    ) throw new ResponseStatusException(
      BAD_REQUEST,
      "Chọn ngày đi trong 180 ngày tới."
    );
    int adults = c.adults() == null ? 2 : c.adults();
    long budget =
      c.budgetPerPerson() != null
        ? c.budgetPerPerson()
        : personalized
          ? pref.budgetPerPerson()
          : 0;
    var styles =
      c.styles() != null
        ? c.styles()
        : personalized
          ? pref.styles()
          : List.<String>of();
    var signals = personalized
      ? repo.signals(user)
      : List.<Map<String, Object>>of();
    Set<String> hidden = new HashSet<>(),
      likes = new HashSet<>();
    for (var v : signals) {
      if (Boolean.TRUE.equals(v.get("HIDDEN"))) hidden.add(
        v.get("PACKAGE_ID").toString()
      );
      if (
        pref.behaviorLearning() && Boolean.TRUE.equals(v.get("LIKED"))
      ) likes.add(v.get("PACKAGE_ID").toString());
    }
    var packages = holidays.list(false);
    var likedTags = new HashSet<String>();
    for (var p : packages)
      if (likes.contains(p.get("id"))) for (var tag : (List<?>) p.get("tags"))
        likedTags.add(tag.toString());
    var cards = new ArrayList<Map<String, Object>>();
    var config = new PlanConfig(
      origin,
      date.toString(),
      adults,
      (adults + 1) / 2,
      "standard",
      false
    );
    for (var p : packages) {
      String id = p.get("id").toString();
      if (hidden.contains(id) || origin.equals(p.get("airport"))) continue;
      if (
        c.destination() != null &&
        !c.destination().isBlank() &&
        !c.destination().equals(p.get("airport"))
      ) continue;
      if (
        c.styles() != null &&
        !c.styles().isEmpty() &&
        c
          .styles()
          .stream()
          .noneMatch(style -> match(p, style))
      ) continue;
      var price = holidays.priceSnapshot(new SavePlanRequest(id, config));
      long total = ((Number) price.get("total")).longValue();
      long perPerson = (total + adults - 1) / adults;
      if (budget > 0 && perPerson > budget) continue;
      int score = 0;
      var reasons = new ArrayList<String>();
      for (String style : styles)
        if (match(p, style)) {
          score += 30;
          reasons.add("Hợp sở thích " + LABELS.get(style));
        }
      if (
        personalized &&
        pref.companions().equals("FAMILY") &&
        fold(p.get("tags")).contains("gia dinh")
      ) {
        score += 15;
        reasons.add("Có chủ đề gia đình");
      }
      if (budget > 0) {
        score += 10;
        reasons.add("Trong ngân sách mỗi người");
      }
      if (likes.contains(id)) {
        score += 12;
        reasons.add("Bạn đã đánh dấu quan tâm");
      } else if (
        personalized &&
        pref.behaviorLearning() &&
        ((List<?>) p.get("tags"))
          .stream()
          .anyMatch(t -> likedTags.contains(t.toString()))
      ) {
        score += 5;
        reasons.add("Cùng chủ đề với combo bạn quan tâm");
      }
      if (reasons.isEmpty()) reasons.add("Một lựa chọn để khám phá thêm");
      var card = new LinkedHashMap<String, Object>();
      card.put("id", id);
      card.put("title", p.get("title"));
      card.put("city", p.get("city"));
      card.put("image", p.get("image"));
      card.put("social", p.get("social"));
      card.put("nights", p.get("nights"));
      card.put("airport", p.get("airport"));
      card.put("score", score);
      card.put("reasons", reasons);
      card.put("total", total);
      card.put("perPerson", perPerson);
      card.put("config", config);
      cards.add(card);
    }
    cards.sort(
      Comparator.<Map<String, Object>>comparingInt(p ->
        ((Number) p.get("score")).intValue()
      )
        .reversed()
        .thenComparingLong(p -> ((Number) p.get("total")).longValue())
        .thenComparing(p -> p.get("id").toString())
    );
    var selected = new ArrayList<Map<String, Object>>(
      cards.stream().limit(3).toList()
    );
    if (cards.size() > 3) {
      var discovery = new LinkedHashMap<>(cards.get(cards.size() - 1));
      discovery.put(
        "reasons",
        List.of("Khám phá thêm một lựa chọn khác trong phạm vi tìm kiếm")
      );
      selected.add(discovery);
    }
    selected.forEach(p -> p.remove("score"));
    return Map.of(
      "items",
      selected,
      "config",
      config,
      "personalized",
      personalized,
      "behaviorLearning",
      pref.behaviorLearning(),
      "budgetPerPerson",
      budget,
      "message",
      selected.isEmpty()
        ? "Chưa có combo phù hợp. Thử thay ngân sách, điểm đến hoặc phong cách."
        : "Giá minh họa lấy từ danh mục hiện tại; kiểm tra lại trước khi đặt."
    );
  }
}
