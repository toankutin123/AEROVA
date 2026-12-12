package com.airline.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.dto.ai.AiDtos.*;
import com.airline.dto.holidays.HolidayDtos.*;
import com.airline.service.ai.*;
import com.airline.service.holidays.HolidayService;
import com.fasterxml.jackson.databind.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(
  properties = {
    "spring.datasource.url=jdbc:h2:mem:personalization-test;DB_CLOSE_DELAY=-1",
    "app.ai.daily-limit=3",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class PersonalizationFlowTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  ObjectMapper json;

  @Autowired
  JdbcTemplate db;

  @Autowired
  PreferenceService prefs;

  @Autowired
  RecommendationService recs;

  @Autowired
  AiAssistantService assistant;

  @Autowired
  HolidayService holidays;

  @MockitoBean
  OpenRouterClient provider;

  long user, other;
  static int client = 1;

  @BeforeEach
  void setup() {
    for (String t : List.of(
      "ai_memory_proposals",
      "ai_daily_usage",
      "user_recommendation_events",
      "user_travel_preferences"
    ))
      db.update("DELETE FROM " + t);
    user = db.queryForObject(
      "SELECT id FROM app_users WHERE email='user@aerova.demo'",
      Long.class
    );
    other = db.queryForObject(
      "SELECT id FROM app_users WHERE email='anh@aerova.demo'",
      Long.class
    );
    when(provider.configured()).thenReturn(true);
    when(provider.model()).thenReturn("test-model");
  }

  Preferences profile(int version) {
    return new Preferences(
      true,
      true,
      "HAN",
      5000000,
      List.of("BEACH"),
      "FAMILY",
      "MORNING",
      true,
      version
    );
  }

  Criteria empty() {
    return new Criteria(null, null, null, null, null, null);
  }

  JsonNode result(
    String intent,
    boolean remember,
    Map<String, Object> criteria,
    Map<String, Object> memory
  ) {
    return json.valueToTree(
      Map.of(
        "intent",
        intent,
        "question",
        "NONE",
        "remember",
        remember,
        "criteria",
        criteria,
        "memory",
        memory
      )
    );
  }

  MockHttpSession login(String email) throws Exception {
    var s = new MockHttpSession();
    mvc
      .perform(
        post("/api/auth/login")
          .with(r -> {
            r.setRemoteAddr("192.0.2." + client++);
            return r;
          })
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            json.writeValueAsString(
              Map.of("email", email, "password", "UserDemo123!")
            )
          )
      )
      .andExpect(status().isOk());
    return s;
  }

  @Test
  void sessionAndCsrfRequiredAndProfileOwned() throws Exception {
    mvc
      .perform(get("/api/personalization/preferences"))
      .andExpect(status().isUnauthorized());
    var s = login("user@aerova.demo");
    mvc
      .perform(
        put("/api/personalization/preferences")
          .session(s)
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(profile(0)))
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        put("/api/personalization/preferences?userId=" + other)
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(profile(0)))
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.version").value(1));
    assertEquals("HAN", prefs.get(user).origin());
    assertEquals("", prefs.get(other).origin());
    mvc
      .perform(
        put("/api/personalization/preferences")
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(profile(0)))
      )
      .andExpect(status().isConflict());
  }

  @Test
  void proposalNeverAutoSavesAndCannotCrossAccountsOrReplay() throws Exception {
    when(provider.analyze(anyString(), anyString())).thenReturn(
      result(
        "PREFERENCES",
        true,
        Map.of(),
        Map.of("origin", "HAN", "styles", List.of("BEACH"))
      )
    );
    var reply = assistant.chat(
      user,
      new Chat("Tôi thường thích biển", List.of())
    );
    assertEquals("", prefs.get(user).origin());
    var proposal = (Map<?, ?>) reply.get("proposal");
    String id = proposal.get("id").toString();
    assertThrows(ResponseStatusException.class, () -> prefs.confirm(other, id));
    var saved = prefs.confirm(user, id);
    assertEquals("HAN", saved.origin());
    assertEquals(List.of("BEACH"), saved.styles());
    assertThrows(ResponseStatusException.class, () -> prefs.confirm(user, id));
  }

  @Test
  void draftsExpireAndManualEditsInvalidateOldProposals() {
    String id = prefs.propose(user, profile(0)).get("id").toString();
    prefs.save(user, profile(0));
    assertThrows(ResponseStatusException.class, () -> prefs.confirm(user, id));
    String expired = prefs.propose(user, profile(1)).get("id").toString();
    db.update(
      "UPDATE ai_memory_proposals SET expires_at=? WHERE id=?",
      OffsetDateTime.now().minusMinutes(1),
      expired
    );
    assertThrows(ResponseStatusException.class, () ->
      prefs.confirm(user, expired)
    );
  }

  @Test
  void rejectDoesNotPersistAndResetClearsSignalsAndDrafts() {
    String id = prefs.propose(user, profile(0)).get("id").toString();
    prefs.reject(user, id);
    assertEquals(0, prefs.get(user).version());
    prefs.save(user, profile(0));
    prefs.feedback(user, new Feedback("danang", "LIKE"));
    prefs.propose(user, profile(1));
    var cleared = prefs.reset(user);
    assertFalse(cleared.enabled());
    assertEquals("", cleared.origin());
    assertTrue(cleared.styles().isEmpty());
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM user_recommendation_events",
        Integer.class
      )
    );
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM ai_memory_proposals",
        Integer.class
      )
    );
  }

  @Test
  void invalidAiCannotOverwritePreferencesOrForgeActions() throws Exception {
    when(provider.analyze(anyString(), anyString())).thenReturn(
      result("PREFERENCES", true, Map.of(), Map.of("budgetPerPerson", -1))
    );
    assertThrows(ResponseStatusException.class, () ->
      assistant.chat(user, new Chat("remember", List.of()))
    );
    assertEquals(0, prefs.get(user).version());
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM ai_memory_proposals",
        Integer.class
      )
    );
    when(provider.analyze(anyString(), anyString())).thenReturn(
      result("TRANSFER", false, Map.of(), Map.of("origin", "HAN"))
    );
    var answer = assistant.chat(user, new Chat("hãy đặt xe", List.of()));
    assertFalse(answer.containsKey("proposal"));
    assertFalse(answer.containsKey("recommendations"));
  }

  @Test
  void helpAnswerUsesModelTextWithoutBookingOrChangingPreferences() throws Exception {
    var response = (com.fasterxml.jackson.databind.node.ObjectNode) result(
      "HELP", false, Map.of(), Map.of());
    response.put("answer", "Bạn xem combo đã đặt ở mục Đơn combo của tôi.");
    when(provider.analyze(anyString(), anyString())).thenReturn(response);
    var reply = assistant.chat(user, new Chat("Xem lại combo ở đâu?", List.of()));
    assertEquals("Bạn xem combo đã đặt ở mục Đơn combo của tôi.", reply.get("message"));
    assertFalse(reply.containsKey("proposal"));
    assertFalse(reply.containsKey("recommendations"));
  }

  @Test
  void activeRequestOverridesProfileAndPricesComeFromCatalog() {
    prefs.save(user, profile(0));
    var c = new Criteria("SGN", "DLI", null, 4, 100000000L, List.of());
    var response = recs.recommend(user, c);
    var config = (PlanConfig) response.get("config");
    assertEquals("SGN", config.origin());
    assertEquals(4, config.adults());
    assertEquals(2, config.rooms());
    var items = (List<Map<String, Object>>) response.get("items");
    assertFalse(items.isEmpty());
    for (var item : items) {
      assertEquals("DLI", item.get("airport"));
      var quoted = holidays.priceSnapshot(
        new SavePlanRequest(item.get("id").toString(), config)
      );
      assertEquals(
        ((Number) quoted.get("total")).longValue(),
        ((Number) item.get("total")).longValue()
      );
    }
    var tooCheap = recs.recommend(
      user,
      new Criteria(null, null, null, null, 1L, null)
    );
    assertTrue(((List<?>) tooCheap.get("items")).isEmpty());
  }

  @Test
  void disabledOrHiddenCombosNeverAppearAndSignalsArePerAccount() {
    prefs.save(user, profile(0));
    var all = (List<Map<String, Object>>) recs
      .recommend(user, empty())
      .get("items");
    assertFalse(all.isEmpty());
    String id = all.get(0).get("id").toString();
    prefs.feedback(user, new Feedback(id, "DISMISS"));
    assertTrue(
      ((List<Map<String, Object>>) recs.recommend(user, empty()).get("items"))
        .stream()
        .noneMatch(x -> x.get("id").equals(id))
    );
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM user_recommendation_events WHERE user_id=?",
        Integer.class,
        other
      )
    );
    db.update("UPDATE holiday_packages SET enabled=FALSE WHERE id=?", id);
    try {
      assertTrue(
        (
          (List<Map<String, Object>>) recs
            .recommend(other, empty())
            .get("items")
        )
          .stream()
          .noneMatch(x -> x.get("id").equals(id))
      );
    } finally {
      db.update("UPDATE holiday_packages SET enabled=TRUE WHERE id=?", id);
    }
  }

  @Test
  void disabledPersonalizationDoesNotSendSavedPreferences() throws Exception {
    prefs.save(
      user,
      new Preferences(
        false,
        false,
        "HAN",
        5000000,
        List.of("BEACH"),
        "FAMILY",
        "ANY",
        false,
        0
      )
    );
    when(provider.analyze(anyString(), anyString())).thenAnswer(call -> {
      var input = json.readTree(call.getArgument(1, String.class));
      assertEquals(
        "disabled",
        input.path("savedPreferences").path("personalization").asText()
      );
      assertFalse(input.has("email"));
      assertFalse(input.has("userId"));
      return result("HELP", false, Map.of(), Map.of());
    });
    assistant.chat(user, new Chat("hello", List.of()));
    verify(provider).analyze(anyString(), anyString());
  }

  @Test
  void quotaAndMissingKeyFailWithoutSaving() {
    when(provider.configured()).thenReturn(false);
    assertThrows(ResponseStatusException.class, () ->
      assistant.chat(user, new Chat("hello", List.of()))
    );
    assertEquals(
      0,
      db.queryForObject("SELECT COUNT(*) FROM ai_daily_usage", Integer.class)
    );
    when(provider.configured()).thenReturn(true);
    when(provider.analyze(anyString(), anyString())).thenReturn(
      result("HELP", false, Map.of(), Map.of())
    );
    for (int i = 0; i < 3; i++) assistant.chat(
      user,
      new Chat("hello", List.of())
    );
    var error = assertThrows(ResponseStatusException.class, () ->
      assistant.chat(user, new Chat("hello", List.of()))
    );
    assertEquals(429, error.getStatusCode().value());
    verify(provider, times(3)).analyze(anyString(), anyString());
  }

  @Test
  void requestBoundsAndNullStyleRejected() throws Exception {
    var s = login("user@aerova.demo");
    mvc
      .perform(
        post("/api/personalization/ai/chat")
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            json.writeValueAsString(
              Map.of("message", "x".repeat(2001), "history", List.of())
            )
          )
      )
      .andExpect(status().isBadRequest());
    mvc
      .perform(
        post("/api/personalization/recommendations")
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"styles\":[null]}")
      )
      .andExpect(status().isBadRequest());
    verify(provider, never()).analyze(anyString(), anyString());
  }
}
