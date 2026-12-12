package com.airline.account;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.config.seed.DemoData;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
  properties = {
    "spring.datasource.url=jdbc:h2:mem:role-test;DB_CLOSE_DELAY=-1",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class RoleFlowTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate jdbc;

  @Autowired
  ObjectMapper json;

  @Autowired
  DemoData demo;

  @BeforeEach
  void reset() throws Exception {
    jdbc.update("DELETE FROM app_notifications");
    jdbc.update("DELETE FROM transfer_requests");
    jdbc.update("DELETE FROM driver_profiles");
    jdbc.update("DELETE FROM saved_plans");
    jdbc.update("DELETE FROM password_reset_tokens");
    jdbc.update("DELETE FROM app_users");
    jdbc.update("DELETE FROM flights");
    jdbc.update("DELETE FROM holiday_packages");
    jdbc.update("DELETE FROM app_settings WHERE setting_key <> 'admin-lock'");
    demo.run(new DefaultApplicationArguments());
  }

  String body(Object v) throws Exception {
    return json.writeValueAsString(v);
  }

  long id(String email) {
    return jdbc.queryForObject(
      "SELECT id FROM app_users WHERE email=?",
      Long.class,
      email
    );
  }

  MockHttpSession login(String email, String password) throws Exception {
    var s = new MockHttpSession();
    mvc
      .perform(
        post("/api/auth/login")
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(Map.of("email", email, "password", password)))
      )
      .andExpect(status().isOk());
    return s;
  }

  MockHttpSession admin() throws Exception {
    return login("admin@aerova.demo", "AdminDemo123!");
  }

  MockHttpSession user() throws Exception {
    return login("user@aerova.demo", "UserDemo123!");
  }

  Map<String, Object> sample() throws Exception {
    var r = mvc.perform(get("/api/holidays/danang")).andReturn();
    var p = json.readValue(r.getResponse().getContentAsString(), Map.class);
    p.put("shortText", p.remove("short"));
    return p;
  }

  String config() throws Exception {
    var d = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(14);
    while (d.getDayOfWeek() != java.time.DayOfWeek.MONDAY) d = d.plusDays(1);
    return body(
      Map.of(
        "origin",
        "HAN",
        "date",
        d.toString(),
        "adults",
        2,
        "rooms",
        1,
        "room",
        "standard",
        "transfer",
        false
      )
    );
  }

  @Test
  void accessControlRegistrationAndSeedIdempotence() throws Exception {
    mvc.perform(get("/api/admin/users")).andExpect(status().isUnauthorized());
    mvc
      .perform(get("/api/admin/users").session(user()))
      .andExpect(status().isForbidden());
    var a = admin();
    int originalUsers = jdbc.queryForObject(
      "SELECT COUNT(*) FROM app_users",
      Integer.class
    );
    mvc
      .perform(get("/api/admin/summary").session(a))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.users").value(originalUsers))
      .andExpect(jsonPath("$.plans").value(2));
    mvc
      .perform(get("/api/admin/users").session(a))
      .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
      .andExpect(jsonPath("$[0].password").doesNotExist());
    mvc
      .perform(
        post("/api/auth/register")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            "{\"name\":\"New User\",\"email\":\"new@example.com\",\"password\":\"Password123!\",\"role\":\"ADMIN\",\"enabled\":false}"
          )
      )
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.role").value("USER"))
      .andExpect(jsonPath("$.enabled").value(true));
    mvc
      .perform(get("/api/holidays"))
      .andExpect(jsonPath("$.length()").value(30));
    mvc
      .perform(get("/api/holidays/danang-draft"))
      .andExpect(status().isNotFound());
    jdbc.update("UPDATE holiday_packages SET enabled=FALSE WHERE id='danang'");
    demo.run(new DefaultApplicationArguments());
    assertEquals(
      originalUsers + 1,
      jdbc.queryForObject("SELECT COUNT(*) FROM app_users", Integer.class)
    );
    assertFalse(
      jdbc.queryForObject(
        "SELECT enabled FROM holiday_packages WHERE id='danang'",
        Boolean.class
      )
    );
  }

  @Test
  void lockingRoleChangesAndSelfProtection() throws Exception {
    var a = admin();
    var u = user();
    long uid = id("user@aerova.demo"),
      aid = id("admin@aerova.demo");
    mvc
      .perform(
        put("/api/admin/users/" + uid + "/access")
          .session(a)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"USER\",\"enabled\":false}")
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        put("/api/admin/users/" + uid + "/access")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"USER\",\"enabled\":false}")
      )
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/auth/me").session(u))
      .andExpect(status().isUnauthorized());
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            "{\"email\":\"user@aerova.demo\",\"password\":\"UserDemo123!\"}"
          )
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        put("/api/admin/users/" + uid + "/access")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"ADMIN\",\"enabled\":true}")
      )
      .andExpect(status().isOk());
    var promoted = user();
    mvc
      .perform(get("/api/admin/summary").session(promoted))
      .andExpect(status().isOk());
    mvc
      .perform(
        put("/api/admin/users/" + uid + "/access")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"USER\",\"enabled\":true}")
      )
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/admin/summary").session(promoted))
      .andExpect(status().isUnauthorized());
    mvc
      .perform(get("/api/admin/summary").session(user()))
      .andExpect(status().isForbidden());
    mvc
      .perform(
        put("/api/admin/users/" + aid + "/access")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"USER\",\"enabled\":true}")
      )
      .andExpect(status().isConflict());
    mvc
      .perform(
        put("/api/admin/users/" + aid + "/access")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"role\":\"ADMIN\",\"enabled\":false}")
      )
      .andExpect(status().isConflict());
  }

  @Test
  void catalogEditingPublicationValidationAndLostUpdate() throws Exception {
    var a = admin();
    var p = sample();
    p.put("id", "new-holiday");
    p.put("enabled", false);
    p.put("roomRate", 1800000);
    mvc
      .perform(
        post("/api/admin/holidays")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(p))
      )
      .andExpect(status().isCreated());
    mvc
      .perform(get("/api/holidays/new-holiday"))
      .andExpect(status().isNotFound());
    p.put("enabled", true);
    mvc
      .perform(
        put("/api/admin/holidays/new-holiday")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(p))
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.version").value(1));
    mvc
      .perform(get("/api/holidays/new-holiday"))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.roomRate").value(1800000));
    mvc
      .perform(
        put("/api/admin/holidays/new-holiday")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(p))
      )
      .andExpect(status().isConflict());
    p.put("version", 1);
    p.put("discount", 50000000);
    mvc
      .perform(
        put("/api/admin/holidays/new-holiday")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(p))
      )
      .andExpect(status().isBadRequest());
    p.put("discount", 200000);
    p.put("image", "https://bad.invalid/a.jpg");
    mvc
      .perform(
        put("/api/admin/holidays/new-holiday")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(p))
      )
      .andExpect(status().isBadRequest());
  }

  @Test
  void plansAreOwnedAndPricesAreComputedOnServer() throws Exception {
    var u = user();
    long other = id("anh@aerova.demo");
    long otherPlan = jdbc.queryForObject(
      "SELECT id FROM saved_plans WHERE user_id=?",
      Long.class,
      other
    );
    mvc
      .perform(get("/api/account/plans").session(u))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(1))
      .andExpect(jsonPath("$[0].packageId").value("danang"));
    mvc
      .perform(
        delete("/api/account/plans/" + otherPlan)
          .session(u)
          .with(csrf())
      )
      .andExpect(status().isNotFound());
    var content =
      "{\"packageId\":\"danang\",\"config\":" +
      config() +
      ",\"total\":1,\"userId\":" +
      other +
      "}";
    mvc
      .perform(
        post("/api/account/plans")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(content)
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.total").value(6980000));
    assertEquals(
      1,
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM saved_plans WHERE user_id=?",
        Integer.class,
        other
      )
    );
    mvc
      .perform(
        post("/api/account/plans")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(content.replace("danang", "danang-draft"))
      )
      .andExpect(status().isNotFound());
    mvc
      .perform(
        post("/api/account/plans")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(content.replace("\"adults\":2", "\"adults\":6"))
      )
      .andExpect(status().isBadRequest());
    long own = jdbc.queryForObject(
      "SELECT id FROM saved_plans WHERE user_id=?",
      Long.class,
      id("user@aerova.demo")
    );
    mvc
      .perform(
        delete("/api/account/plans/" + own)
          .session(u)
          .with(csrf())
      )
      .andExpect(status().isNoContent());
  }

  @Test
  void profileCannotEscalateAndPasswordInvalidatesEverySession()
    throws Exception {
    var u = user();
    var u2 = user();
    mvc
      .perform(
        put("/api/account/profile")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            "{\"name\":\"Toàn Updated\",\"phone\":\"0901234567\",\"role\":\"ADMIN\",\"id\":1}"
          )
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.role").value("USER"))
      .andExpect(jsonPath("$.phone").value("0901234567"));
    mvc
      .perform(
        post("/api/account/password")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            "{\"currentPassword\":\"wrong\",\"password\":\"NewPassword123!\"}"
          )
      )
      .andExpect(status().isBadRequest());
    mvc
      .perform(
        post("/api/account/password")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            "{\"currentPassword\":\"UserDemo123!\",\"password\":\"NewPassword123!\"}"
          )
      )
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/auth/me").session(u2))
      .andExpect(status().isUnauthorized());
    login("user@aerova.demo", "NewPassword123!");
  }

  @Test
  void extraComboMigrationPreservesAdminEdits() throws Exception {
    jdbc.update(
      "UPDATE holiday_packages SET enabled=FALSE, payload=? WHERE id='danang-budget'",
      "{\"id\":\"danang-budget\",\"roomRate\":777777}"
    );
    jdbc.update("DELETE FROM holiday_packages WHERE id='dalat-workation'");
    jdbc.update(
      "DELETE FROM app_settings WHERE setting_key='holidays-extra-15-v1'"
    );
    demo.run(new DefaultApplicationArguments());
    assertEquals(
      31,
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM holiday_packages",
        Integer.class
      )
    );
    assertFalse(
      jdbc.queryForObject(
        "SELECT enabled FROM holiday_packages WHERE id='danang-budget'",
        Boolean.class
      )
    );
    assertTrue(
      jdbc
        .queryForObject(
          "SELECT payload FROM holiday_packages WHERE id='danang-budget'",
          String.class
        )
        .contains("777777")
    );
    demo.run(new DefaultApplicationArguments());
    assertEquals(
      31,
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM holiday_packages",
        Integer.class
      )
    );
  }

  @Test
  void allExtraCombosSaveWithServerCalculatedGroupPrices() throws Exception {
    var u = user();
    var day = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh")).with(
      java.time.temporal.TemporalAdjusters.next(java.time.DayOfWeek.MONDAY)
    );
    try (
      var stream = new org.springframework.core.io.ClassPathResource(
        "demo/holidays-extra-15.json"
      ).getInputStream()
    ) {
      for (var p : json.readTree(stream)) {
        long expected =
          p.path("flights").path("HAN").asLong() * 4 +
          (p.path("roomRate").asLong() + p.path("roomUpgrade").asLong()) *
            p.path("nights").asLong() *
            2 +
          p.path("transfer").asLong() * 2 -
          p.path("discount").asLong();
        var config = Map.of(
          "origin",
          "HAN",
          "date",
          day.toString(),
          "adults",
          4,
          "rooms",
          2,
          "room",
          "premium",
          "transfer",
          true
        );
        mvc
          .perform(
            post("/api/account/plans")
              .session(u)
              .with(csrf())
              .contentType(MediaType.APPLICATION_JSON)
              .content(
                body(
                  Map.of(
                    "packageId",
                    p.path("id").asText(),
                    "config",
                    config,
                    "total",
                    1
                  )
                )
              )
          )
          .andExpect(status().isOk())
          .andExpect(jsonPath("$.total").value(expected));
      }
    }
  }

  @Test
  void newDestinationsRejectSameAirportAndSaveValidRoute() throws Exception {
    var u = user();
    var day = LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
      .plusDays(2)
      .toString();
    for (var origin : List.of("HAN", "SGN")) {
      var config = Map.of(
        "origin",
        origin,
        "date",
        day,
        "adults",
        2,
        "rooms",
        1,
        "room",
        "standard",
        "transfer",
        false
      );
      mvc
        .perform(
          post("/api/account/plans")
            .session(u)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(
              body(Map.of("packageId", "hanoi-escape", "config", config))
            )
        )
        .andExpect(status().is(origin.equals("HAN") ? 400 : 200));
    }
  }
}
