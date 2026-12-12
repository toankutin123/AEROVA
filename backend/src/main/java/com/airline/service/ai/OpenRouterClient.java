package com.airline.service.ai;

import static org.springframework.http.HttpStatus.*;

import com.fasterxml.jackson.databind.*;
import java.net.*;
import java.net.http.*;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

/**
 * LỚP SERVICE / NGHIỆP VỤ: OpenRouterClient.
 *
 * <p>Client server-to-server gọi OpenRouter bằng JSON Schema, timeout và xử lý lỗi an toàn.</p>
 *
 * <p><b>Vai trò annotation/lớp:</b> @Service đăng ký lớp nghiệp vụ để controller gọi; transaction được mở tại các thao tác cần tính toàn vẹn.</p>
 *
 * <p><b>Luồng tổng quát:</b> Controller nhận request → Service kiểm tra nghiệp vụ →
 * Repository/JDBC đọc ghi database → DTO được trả về frontend.</p>
 */
@Service
public class OpenRouterClient {

  // Các dependency được Spring truyền qua constructor; lớp không tự tạo service/repository.
  private final String key, model;
  private final URI endpoint;
  private final ObjectMapper json;
  private final HttpClient http = HttpClient.newBuilder()
    .connectTimeout(Duration.ofSeconds(5))
    .followRedirects(HttpClient.Redirect.NEVER)
    .build();

  @Autowired
  // Constructor injection giúp dependency rõ ràng và thuận tiện thay bằng mock khi kiểm thử.
  // @Value đọc cấu hình từ application.properties hoặc biến môi trường rồi truyền vào constructor.
  public OpenRouterClient(
    @Value("${app.ai.key:}") String key,
    @Value("${app.ai.model:google/gemini-3.1-flash-lite}") String model,
    ObjectMapper json
  ) {
    this(
      key,
      model,
      json,
      URI.create("https://openrouter.ai/api/v1/chat/completions")
    );
  }

  OpenRouterClient(String key, String model, ObjectMapper json, URI endpoint) {
    this.key = key.strip();
    this.model = model;
    this.json = json;
    this.endpoint = endpoint;
  }

  // Thực hiện thao tác configured trong phạm vi client server-to-server gọi OpenRouter bằng JSON Schema, timeout và xử lý lỗi an toàn.
  public boolean configured() {
    return !key.isBlank();
  }

  // Thực hiện thao tác model trong phạm vi client server-to-server gọi OpenRouter bằng JSON Schema, timeout và xử lý lỗi an toàn.
  public String model() {
    return model;
  }

  private Map<String, Object> nullable(String type) {
    return Map.of("type", List.of(type, "null"));
  }

  private Map<String, Object> choice(String... values) {
    var all = new ArrayList<Object>(Arrays.asList(values));
    all.add(null);
    return Map.of("type", List.of("string", "null"), "enum", all);
  }

  private Map<String, Object> object(Map<String, Object> properties) {
    return Map.of(
      "type",
      "object",
      "additionalProperties",
      false,
      "properties",
      properties,
      "required",
      new ArrayList<>(properties.keySet())
    );
  }

  private Map<String, Object> schema() {
    var styles = Map.of(
      "type",
      List.of("array", "null"),
      "items",
      Map.of(
        "type",
        "string",
        "enum",
        List.of("BEACH", "MOUNTAIN", "CULTURE", "FOOD", "RELAX")
      ),
      "maxItems",
      5
    );
    var criteria = new LinkedHashMap<String, Object>();
    criteria.put("origin", choice("HAN", "SGN"));
    criteria.put("destination", nullable("string"));
    criteria.put("date", nullable("string"));
    criteria.put("adults", nullable("integer"));
    criteria.put("budgetPerPerson", nullable("integer"));
    criteria.put("styles", styles);
    var memory = new LinkedHashMap<String, Object>();
    memory.put("origin", choice("HAN", "SGN", ""));
    memory.put("budgetPerPerson", nullable("integer"));
    memory.put("styles", styles);
    memory.put(
      "companions",
      choice("ANY", "SOLO", "COUPLE", "FAMILY", "FRIENDS")
    );
    memory.put("flightTime", choice("ANY", "MORNING", "AFTERNOON", "EVENING"));
    memory.put("directOnly", nullable("boolean"));
    return object(
      Map.of(
        "intent",
        Map.of(
          "type",
          "string",
          "enum",
          List.of("HOLIDAYS", "FLIGHTS", "TRANSFER", "PREFERENCES", "HELP", "TRAVEL_PLAN")
        ),
        "remember",
        Map.of("type", "boolean"),
        "answer",
        Map.of("type", "string",
          "description", "Vietnamese answer, up to 10000 characters for HELP or TRAVEL_PLAN; empty for other intents"),
        "question",
        Map.of(
          "type",
          "string",
          "enum",
          List.of("NONE", "DATE", "PEOPLE", "ORIGIN", "BUDGET")
        ),
        "travelMemory", Map.of("type","array","items",Map.of("type","string","maxLength",500),"maxItems",3),
        "criteria",
        object(criteria),
        "memory",
        object(memory)
      )
    );
  }

  // Gửi yêu cầu có cấu trúc tới OpenRouter và chỉ nhận JSON đúng schema.
  public JsonNode analyze(String system, String input) {
    return structured(system,input,"aerova_intent",schema(),4200);
  }

  // Dùng chung một client cho du lịch, admin và tài xế: cùng timeout, xử lý lỗi, khóa server-side.
  public JsonNode structured(String system,String input,String name,Map<String,Object> schema,int tokens) {
    if (!configured()) throw new ResponseStatusException(
      SERVICE_UNAVAILABLE,
      "Chưa cấu hình OpenRouter. Bạn vẫn có thể lưu sở thích và xem gợi ý combo."
    );
    try {
      var body = Map.of(
        "model",
        model,
        "messages",
        List.of(
          Map.of("role", "system", "content", system),
          Map.of("role", "user", "content", input)
        ),
        "temperature",
        0.1,
        "max_tokens",
        tokens,
        "provider",
        Map.of("require_parameters", true),
        "response_format",
        Map.of(
          "type",
          "json_schema",
          "json_schema",
          Map.of("name", name, "strict", true, "schema", schema)
        )
      );
      var request = HttpRequest.newBuilder(endpoint)
        .timeout(Duration.ofSeconds(45))
        .header("Authorization", "Bearer " + key)
        .header("Content-Type", "application/json")
        .header("X-OpenRouter-Title", "AEROVA Travel Assistant")
        .POST(
          HttpRequest.BodyPublishers.ofString(json.writeValueAsString(body))
        )
        .build();
      var pending = http.sendAsync(
        request,
        HttpResponse.BodyHandlers.ofByteArray()
      );
      try {
        var response = pending.get(45, java.util.concurrent.TimeUnit.SECONDS);
        int code = response.statusCode();
        if (code == 401 || code == 403) throw new ResponseStatusException(
          SERVICE_UNAVAILABLE,
          "OpenRouter từ chối xác thực. Kiểm tra API key và quyền truy cập model ở backend."
        );
        if (code == 402) throw new ResponseStatusException(
          SERVICE_UNAVAILABLE,
          "Tài khoản OpenRouter không đủ hạn mức để gọi model. Kiểm tra số dư hoặc giới hạn của API key."
        );
        if (code == 429) throw new ResponseStatusException(
          TOO_MANY_REQUESTS,
          "OpenRouter đang giới hạn lượt gọi. Vui lòng thử lại sau."
        );
        if (code >= 400) throw new ResponseStatusException(
          BAD_GATEWAY,
          "OpenRouter chưa xử lý được yêu cầu. Kiểm tra model hỗ trợ structured outputs hoặc thử lại sau."
        );
        byte[] bytes = response.body();
        if (bytes.length > 131072) throw new IllegalArgumentException();
        var root = json.readTree(bytes);
        var message = root.path("choices").path(0).path("message");
        if (
          !"stop".equals(
            root.path("choices").path(0).path("finish_reason").asText()
          )
        ) throw new IllegalArgumentException();
        String content = message.path("content").asText();
        if (
          content.isBlank() || content.length() > 24000
        ) throw new IllegalArgumentException();
        var result = json.readTree(content);
        if (!result.isObject()) throw new IllegalArgumentException();
        return result;
      } finally {
        pending.cancel(true);
      }
    } catch (ResponseStatusException e) {
      throw e;
    } catch (java.util.concurrent.TimeoutException e) {
      throw new ResponseStatusException(
        GATEWAY_TIMEOUT,
        "AI phản hồi quá lâu. Vui lòng thử lại; chưa có sở thích nào được lưu."
      );
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new ResponseStatusException(
        SERVICE_UNAVAILABLE,
        "Yêu cầu AI bị gián đoạn."
      );
    } catch (Exception e) {
      throw new ResponseStatusException(
        BAD_GATEWAY,
        "Chưa nhận được phản hồi AI hợp lệ. Hãy thử diễn đạt lại; sở thích của bạn không thay đổi."
      );
    }
  }
}
