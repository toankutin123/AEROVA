package com.airline.auth;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.service.auth.ResetPasswordService;
import java.time.OffsetDateTime;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(
  properties = {
    "spring.datasource.url=jdbc:h2:mem:auth-test;DB_CLOSE_DELAY=-1",
    "app.mail-mode=disabled",
  }
)
@AutoConfigureMockMvc
class AuthFlowTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate jdbc;

  static final String REGISTER =
    "{\"name\":\"Nguyễn Minh Anh\",\"email\":\"Anh@example.com\",\"password\":\"StrongPassword123\"}";
  static final String LOGIN =
    "{\"email\":\"anh@example.com\",\"password\":\"StrongPassword123\"}";

  @BeforeEach
  void clear() {
    jdbc.update("DELETE FROM password_reset_tokens");
    jdbc.update("DELETE FROM app_users");
  }

  void register() throws Exception {
    mvc
      .perform(
        post("/api/auth/register")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(REGISTER)
      )
      .andExpect(status().isCreated())
      .andExpect(jsonPath("$.email").value("anh@example.com"))
      .andExpect(jsonPath("$.passwordHash").doesNotExist());
  }

  MockHttpSession login() throws Exception {
    var session = new MockHttpSession();
    String old = session.getId();
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .session(session)
          .contentType(MediaType.APPLICATION_JSON)
          .content(LOGIN)
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.name").value("Nguyễn Minh Anh"));
    assertNotEquals(old, session.getId());
    return session;
  }

  @Test
  void registrationLoginRefreshAndLogout() throws Exception {
    register();
    assertNotEquals(
      "StrongPassword123",
      jdbc.queryForObject("SELECT password_hash FROM app_users", String.class)
    );
    var session = login();
    mvc
      .perform(get("/api/auth/me").session(session))
      .andExpect(status().isOk());
    mvc
      .perform(post("/api/auth/logout").session(session).with(csrf()))
      .andExpect(status().isNoContent());
    assertTrue(session.isInvalid());
    mvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
  }

  @Test
  void rejectsMissingCsrfWeakPasswordDuplicateAndWrongCredentials()
    throws Exception {
    mvc
      .perform(
        post("/api/auth/register")
          .contentType(MediaType.APPLICATION_JSON)
          .content(REGISTER)
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        post("/api/auth/register")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(REGISTER.replace("StrongPassword123", "123"))
      )
      .andExpect(status().isBadRequest());
    register();
    mvc
      .perform(
        post("/api/auth/register")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(REGISTER.replace("Anh@example.com", "ANH@EXAMPLE.COM"))
      )
      .andExpect(status().isConflict());
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(LOGIN.replace("StrongPassword123", "wrong-password"))
      )
      .andExpect(status().isUnauthorized());
  }

  @Test
  void resetIsSingleUseAndInvalidatesSessions() throws Exception {
    register();
    var session = login();
    long id = jdbc.queryForObject("SELECT id FROM app_users", Long.class);
    String token = "test-token-for-reset";
    jdbc.update(
      "INSERT INTO password_reset_tokens(token_hash,user_id,expires_at) VALUES(?,?,?)",
      ResetPasswordService.hash(token),
      id,
      OffsetDateTime.now().plusMinutes(15)
    );
    String body =
      "{\"token\":\"" + token + "\",\"password\":\"NewPassword456\"}";
    mvc
      .perform(
        post("/api/auth/reset-password")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body)
      )
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/auth/me").session(session))
      .andExpect(status().isUnauthorized());
    mvc
      .perform(
        post("/api/auth/reset-password")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body)
      )
      .andExpect(status().isBadRequest());
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(LOGIN)
      )
      .andExpect(status().isUnauthorized());
    mvc
      .perform(
        post("/api/auth/login")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(LOGIN.replace("StrongPassword123", "NewPassword456"))
      )
      .andExpect(status().isOk());
  }

  @Test
  void rejectsExpiredResetToken() throws Exception {
    register();
    long id = jdbc.queryForObject("SELECT id FROM app_users", Long.class);
    jdbc.update(
      "INSERT INTO password_reset_tokens(token_hash,user_id,expires_at) VALUES(?,?,?)",
      ResetPasswordService.hash("expired"),
      id,
      OffsetDateTime.now().minusMinutes(1)
    );
    mvc
      .perform(
        post("/api/auth/reset-password")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"token\":\"expired\",\"password\":\"NewPassword456\"}")
      )
      .andExpect(status().isBadRequest());
  }

  @Test
  void forgotDoesNotPretendEmailWasSentWithoutConfiguration() throws Exception {
    mvc
      .perform(
        post("/api/auth/forgot-password")
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"email\":\"unknown@example.com\"}")
      )
      .andExpect(status().isServiceUnavailable());
  }
}
