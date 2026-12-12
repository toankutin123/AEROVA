package com.airline.payment;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.config.seed.DemoData;
import com.airline.service.common.CommerceSupport;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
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
    "spring.datasource.url=jdbc:h2:mem:commerce-test;DB_CLOSE_DELAY=-1",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class CommerceFlowTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate db;

  @Autowired
  ObjectMapper json;

  @Autowired
  DemoData demo;

  @Autowired
  CommerceSupport commerce;

  @BeforeEach
  void reset() throws Exception {
    for (String table : List.of(
      "app_notifications",
      "transfer_requests",
      "driver_profiles",
      "saved_plans",
      "password_reset_tokens",
      "app_users",
      "flights",
      "holiday_packages"
    ))
      db.update("DELETE FROM " + table);
    db.update("DELETE FROM app_settings WHERE setting_key<>'admin-lock'");
    demo.run(new DefaultApplicationArguments());
  }

  long uid(String email) {
    return db.queryForObject(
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
          .content(
            json.writeValueAsString(
              Map.of("email", email, "password", password)
            )
          )
      )
      .andExpect(status().isOk());
    return s;
  }

  MockHttpSession user() throws Exception {
    return login("user@aerova.demo", "UserDemo123!");
  }

  MockHttpSession admin() throws Exception {
    return login("admin@aerova.demo", "AdminDemo123!");
  }

  long flight() {
    return db.queryForObject(
      "SELECT MIN(id) FROM flights WHERE departure>?",
      Long.class,
      CommerceSupport.today()
        .plusDays(1)
        .atStartOfDay(CommerceSupport.ZONE)
        .toOffsetDateTime()
    );
  }

  Map<String, Object> request(
    MockHttpSession s,
    String path,
    Object payload,
    int status
  ) throws Exception {
    var r = mvc
      .perform(
        post(path)
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(payload))
      )
      .andExpect(status().is(status))
      .andReturn();
    return json.readValue(r.getResponse().getContentAsString(), Map.class);
  }

  Map<String, Object> book(MockHttpSession s, long f, String key)
    throws Exception {
    return request(
      s,
      "/api/bookings",
      Map.of("flightId", f, "passengers", 2, "requestKey", key),
      200
    );
  }

  Map<String, Object> payment(long id, String type, String outcome) {
    return Map.of(
      "type",
      type,
      "targetId",
      id,
      "method",
      "DEMO_BANK",
      "outcome",
      outcome
    );
  }

  @Test
  void successfulPaymentIsIdempotentAndPriceIsServerOwned() throws Exception {
    var s = user();
    long f = flight();
    long price = db.queryForObject(
      "SELECT price FROM flights WHERE id=?",
      Long.class,
      f
    );
    int seats = db.queryForObject(
      "SELECT seats FROM flights WHERE id=?",
      Integer.class,
      f
    );
    var b = book(s, f, "same-request");
    long id = ((Number) b.get("id")).longValue();
    assertEquals(price * 2, ((Number) b.get("total")).longValue());
    assertEquals(b.get("id"), book(s, f, "same-request").get("id"));
    var first = request(
      s,
      "/api/payments/demo",
      payment(id, "FLIGHT", "SUCCESS"),
      200
    );
    var second = request(
      s,
      "/api/payments/demo",
      payment(id, "FLIGHT", "SUCCESS"),
      200
    );
    assertEquals(first.get("reference"), second.get("reference"));
    assertEquals(
      seats - 2,
      db.queryForObject(
        "SELECT seats FROM flights WHERE id=?",
        Integer.class,
        f
      )
    );
    assertEquals(
      1,
      db.queryForObject(
        "SELECT COUNT(*) FROM payments WHERE booking_id=?",
        Integer.class,
        id
      )
    );
    assertEquals(
      "CONFIRMED",
      db.queryForObject(
        "SELECT status FROM flight_bookings WHERE id=?",
        String.class,
        id
      )
    );
  }

  @Test
  void failureCancellationOwnershipAndSeatRecheck() throws Exception {
    var s = user();
    long f = flight();
    var b = book(s, f, "payment-cases");
    long id = ((Number) b.get("id")).longValue();
    request(s, "/api/payments/demo", payment(id, "FLIGHT", "FAILED"), 200);
    request(s, "/api/payments/demo", payment(id, "FLIGHT", "CANCELLED"), 200);
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM payments WHERE booking_id=?",
        Integer.class,
        id
      )
    );
    request(
      login("anh@aerova.demo", "UserDemo123!"),
      "/api/payments/demo",
      payment(id, "FLIGHT", "SUCCESS"),
      404
    );
    db.update("UPDATE flights SET seats=1 WHERE id=?", f);
    request(s, "/api/payments/demo", payment(id, "FLIGHT", "SUCCESS"), 409);
    assertEquals(
      "PENDING_PAYMENT",
      db.queryForObject(
        "SELECT status FROM flight_bookings WHERE id=?",
        String.class,
        id
      )
    );
  }

  @Test
  void reviewsRequireCompletionOwnershipAndOneReview() throws Exception {
    var s = user();
    long user = uid("user@aerova.demo");
    long completed = db.queryForObject(
      "SELECT MIN(t.id) FROM transfer_requests t LEFT JOIN trip_reviews r ON r.transfer_id=t.id WHERE t.customer_id=? AND t.status='COMPLETED' AND r.id IS NULL",
      Long.class,
      user
    );
    var payload = Map.of(
      "driverRating",
      5,
      "qualityRating",
      4,
      "comment",
      "Xe sạch, tài xế lịch sự."
    );
    request(
      login("anh@aerova.demo", "UserDemo123!"),
      "/api/transfers/" + completed + "/review",
      payload,
      404
    );
    request(
      s,
      "/api/transfers/" + completed + "/review",
      Map.of("driverRating", 6, "qualityRating", 4, "comment", ""),
      400
    );
    request(s, "/api/transfers/" + completed + "/review", payload, 200);
    request(s, "/api/transfers/" + completed + "/review", payload, 409);
    long waiting = db.queryForObject(
      "SELECT MIN(id) FROM transfer_requests WHERE customer_id=? AND status='WAITING_DRIVER'",
      Long.class,
      user
    );
    request(s, "/api/transfers/" + waiting + "/review", payload, 409);
    request(
      s,
      "/api/payments/demo",
      payment(waiting, "TRANSFER", "SUCCESS"),
      409
    );
    mvc
      .perform(get("/api/transfers/" + completed + "/extras").session(s))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.review.driverRating").value(5));
  }

  @Test
  void notificationDateCategoryUnreadAndMidnightIsolation() throws Exception {
    var s = user();
    long user = uid("user@aerova.demo");
    LocalDate day = CommerceSupport.today().minusDays(2);
    db.update("DELETE FROM app_notifications WHERE user_id=?", user);
    for (int minutes : List.of(-1, 0, 1439, 1440))
      db.update(
        "INSERT INTO app_notifications(user_id,title,message,category,created_at) VALUES(?,'Boundary','Test','PAYMENT',?)",
        user,
        day
          .atStartOfDay(CommerceSupport.ZONE)
          .plusMinutes(minutes)
          .toOffsetDateTime()
      );
    var r = mvc
      .perform(
        get("/api/notifications")
          .session(s)
          .param("date", day.toString())
          .param("category", "PAYMENT")
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(2))
      .andReturn();
    var items = json.readTree(r.getResponse().getContentAsString());
    long id = items.get(0).get("id").asLong();
    mvc
      .perform(
        put("/api/notifications/" + id + "/read")
          .session(s)
          .with(csrf())
      )
      .andExpect(status().isNoContent());
    mvc
      .perform(
        get("/api/notifications")
          .session(s)
          .param("date", day.toString())
          .param("unread", "true")
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(1));
    mvc
      .perform(
        put("/api/notifications/" + id + "/read")
          .session(login("anh@aerova.demo", "UserDemo123!"))
          .with(csrf())
      )
      .andExpect(status().isNotFound());
  }

  @Test
  void analyticsReconcilesPaymentsAndSeedDoesNotDuplicate() throws Exception {
    int payments = db.queryForObject(
      "SELECT COUNT(*) FROM payments",
      Integer.class
    );
    int holidayOrders = db.queryForObject("SELECT COUNT(*) FROM holiday_orders", Integer.class);
    int holidayPayments = db.queryForObject("SELECT COUNT(*) FROM holiday_payments", Integer.class);
    demo.run(new DefaultApplicationArguments());
    // Commerce seed có 12 đơn; V2 bổ sung lịch sử combo. Kiểm tra seed đủ dữ liệu và chạy lại không tăng bản ghi.
    assertTrue(holidayOrders >= 12);
    assertEquals(holidayOrders, db.queryForObject("SELECT COUNT(*) FROM holiday_orders", Integer.class));
    assertEquals(holidayPayments, db.queryForObject("SELECT COUNT(*) FROM holiday_payments", Integer.class));
    assertEquals(
      payments,
      db.queryForObject("SELECT COUNT(*) FROM payments", Integer.class)
    );
    var s = admin();
    var response = mvc
      .perform(get("/api/admin/analytics").session(s))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.daily.length()").value(30))
      .andReturn();
    var root = json.readTree(response.getResponse().getContentAsString());
    long sum = 0;
    for (var day : root.get("daily")) sum += day.get("revenue").asLong();
    assertEquals(root.get("revenue").asLong(), sum);
    assertEquals(
      db.queryForObject("SELECT SUM(amount) FROM payments", Long.class) +
        db.queryForObject("SELECT COALESCE(SUM(amount),0) FROM holiday_payments WHERE refunded_at IS NULL", Long.class),
      root.get("allRevenue").asLong()
    );
    assertEquals(
      root.get("revenue").asLong(),
      root.get("flightRevenue").asLong() + root.get("transferRevenue").asLong() + root.get("holidayRevenue").asLong()
    );
    for (String endpoint : List.of(
      "/api/admin/bookings",
      "/api/admin/payments",
      "/api/admin/reviews"
    ))
      mvc
        .perform(get(endpoint).session(s))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$[0].id").isNumber());
    mvc
      .perform(
        get("/api/flights")
          .session(s)
          .param("date", CommerceSupport.today().plusDays(1).toString())
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.length()").value(12));
    mvc
      .perform(get("/api/admin/analytics").session(user()))
      .andExpect(status().isForbidden());
    mvc
      .perform(
        get("/api/admin/analytics")
          .session(s)
          .param("from", "2026-10-01")
          .param("to", "2026-09-01")
      )
      .andExpect(status().isBadRequest());
    mvc
      .perform(
        get("/api/admin/analytics")
          .session(s)
          .param("from", "2040-01-01")
          .param("to", "2040-01-02")
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.revenue").value(0))
      .andExpect(jsonPath("$.daily[0].growth").isEmpty());
  }

  @Test
  void csrfAuthenticationAndInputValidation() throws Exception {
    mvc.perform(get("/api/bookings")).andExpect(status().isUnauthorized());
    var s = user();
    mvc
      .perform(
        post("/api/bookings")
          .session(s)
          .contentType(MediaType.APPLICATION_JSON)
          .content("{}")
      )
      .andExpect(status().isForbidden());
    request(
      s,
      "/api/bookings",
      Map.of("flightId", flight(), "passengers", 0, "requestKey", "invalid"),
      400
    );
    request(
      s,
      "/api/payments/demo",
      Map.of(
        "type",
        "FLIGHT",
        "targetId",
        1,
        "method",
        "REAL_CARD",
        "outcome",
        "SUCCESS"
      ),
      400
    );
  }

  @Test
  void completedTransferPaymentAndDemoOffSwitch() throws Exception {
    long user = uid("user@aerova.demo");
    long t = db.queryForObject(
      "SELECT MIN(t.id) FROM transfer_requests t LEFT JOIN payments p ON p.transfer_id=t.id WHERE customer_id=? AND t.status='COMPLETED' AND p.id IS NULL",
      Long.class,
      user
    );
    var s = user();
    var payment = request(
      s,
      "/api/payments/demo",
      payment(t, "TRANSFER", "SUCCESS"),
      200
    );
    assertEquals("SUCCEEDED", payment.get("status"));
    var disabled = new com.airline.service.payment.PaymentService(
      commerce,
      db,
      null,
      false
    );
    var e = assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> disabled.pay(user, "TRANSFER", t, "DEMO_BANK", "SUCCESS")
    );
    assertEquals(503, e.getStatusCode().value());
  }

  @Test
  void todayRevenueChangesOnlyAfterSuccessfulPayment() throws Exception {
    var customer = user();
    var administrator = admin();
    var day = CommerceSupport.today().toString();
    var before = mvc
      .perform(
        get("/api/admin/analytics")
          .session(administrator)
          .param("from", day)
          .param("to", day)
      )
      .andExpect(status().isOk())
      .andReturn();
    long baseline = json
      .readTree(before.getResponse().getContentAsString())
      .get("revenue")
      .asLong();
    var booking = book(customer, flight(), "analytics-live");
    long id = ((Number) booking.get("id")).longValue();
    long total = ((Number) booking.get("total")).longValue();
    request(
      customer,
      "/api/payments/demo",
      payment(id, "FLIGHT", "FAILED"),
      200
    );
    mvc
      .perform(
        get("/api/admin/analytics")
          .session(administrator)
          .param("from", day)
          .param("to", day)
      )
      .andExpect(jsonPath("$.revenue").value(baseline));
    request(
      customer,
      "/api/payments/demo",
      payment(id, "FLIGHT", "SUCCESS"),
      200
    );
    request(
      customer,
      "/api/payments/demo",
      payment(id, "FLIGHT", "SUCCESS"),
      200
    );
    mvc
      .perform(
        get("/api/admin/analytics")
          .session(administrator)
          .param("from", day)
          .param("to", day)
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.daily.length()").value(1))
      .andExpect(jsonPath("$.daily[0].revenue").value(baseline + total))
      .andExpect(jsonPath("$.revenue").value(baseline + total));
  }
}
