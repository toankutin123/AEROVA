package com.airline.holidays;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.config.seed.DemoData;
import com.airline.dto.holidays.HolidayOrderDtos.Pay;
import com.airline.service.common.CommerceSupport;
import com.airline.service.holidays.HolidayOrderService;
import com.fasterxml.jackson.databind.*;
import java.time.*;
import java.util.*;
import java.util.concurrent.*;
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
    "spring.datasource.url=jdbc:h2:mem:holiday-payment-test;DB_CLOSE_DELAY=-1",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class HolidayPaymentTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate db;

  @Autowired
  ObjectMapper json;

  @Autowired
  DemoData demo;

  @Autowired
  HolidayOrderService service;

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

  MockHttpSession login(String email, String password) throws Exception {
    var s = new MockHttpSession();
    post(
      s,
      "/api/auth/login",
      Map.of("email", email, "password", password),
      200
    );
    return s;
  }

  JsonNode post(MockHttpSession s, String url, Object body, int status)
    throws Exception {
    return json.readTree(
      mvc
        .perform(
          org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
            url
          )
            .session(s)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body))
        )
        .andExpect(status().is(status))
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  Map<String, Object> request(String key) {
    return new LinkedHashMap<>(
      Map.of(
        "packageId",
        "danang-family",
        "requestKey",
        key,
        "contactName",
        "Test Combo",
        "contactEmail",
        "test@example.com",
        "contactPhone",
        "0912345678",
        "config",
        Map.of(
          "origin",
          "HAN",
          "date",
          CommerceSupport.today().plusDays(7).toString(),
          "adults",
          2,
          "rooms",
          1,
          "room",
          "standard",
          "transfer",
          true
        )
      )
    );
  }

  JsonNode analytics(MockHttpSession admin) throws Exception {
    String day = CommerceSupport.today().toString();
    return json.readTree(
      mvc
        .perform(
          get("/api/admin/analytics")
            .session(admin)
            .param("from", day)
            .param("to", day)
        )
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  @Test
  void holidayVoucherChangesPaymentAndReleasesUseAfterRefund() throws Exception {
    var customer = login("user@aerova.demo", "UserDemo123!");
    var manager = login("admin@aerova.demo", "AdminDemo123!");
    var now = OffsetDateTime.now(CommerceSupport.ZONE);
    post(manager, "/api/admin/vouchers", Map.of(
      "code", "COMBOTEST", "scope", "HOLIDAY", "kind", "FIXED",
      "value", 150000, "maxDiscount", 150000, "minSpend", 0, "maxUses", 1,
      "recipientEmail", "user@aerova.demo", "startsAt", now.minusDays(1).toString(),
      "endsAt", now.plusDays(2).toString()
    ), 200);
    long id = post(customer, "/api/holiday-orders", request("voucher-combo"), 200).get("id").asLong();
    long base = db.queryForObject("SELECT total FROM holiday_orders WHERE id=?", Long.class, id);
    post(customer, "/api/holiday-orders/" + id + "/voucher", Map.of("code", "COMBOTEST"), 200);
    assertEquals(base - 150000, db.queryForObject("SELECT total FROM holiday_orders WHERE id=?", Long.class, id).longValue());
    var paid = post(customer, "/api/holiday-orders/" + id + "/pay", Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"), 200);
    assertEquals(base - 150000, paid.get("amount").asLong());
    long second = post(customer, "/api/holiday-orders", request("voucher-next"), 200).get("id").asLong();
    post(customer, "/api/holiday-orders/" + second + "/voucher", Map.of("code", "COMBOTEST"), 409);
    post(customer, "/api/holiday-orders/" + id + "/cancel", Map.of(), 200);
    post(customer, "/api/holiday-orders/" + second + "/voucher", Map.of("code", "COMBOTEST"), 200);
    assertEquals(base - 150000, db.queryForObject("SELECT total FROM holiday_orders WHERE id=?", Long.class, second).longValue());
  }

  @Test
  void paymentSnapshotFailureRetryRefundAndRevenue() throws Exception {
    var u = login("user@aerova.demo", "UserDemo123!");
    var a = login("admin@aerova.demo", "AdminDemo123!");
    long before = analytics(a).get("revenue").asLong();
    var req = request("price-snapshot");
    req.put("total", 1);
    var order = post(u, "/api/holiday-orders", req, 200);
    long id = order.get("id").asLong(),
      total = order.get("total").asLong();
    assertTrue(total > 1000000);
    assertEquals(total, order.get("snapshot").get("total").asLong());
    assertEquals(
      id,
      post(u, "/api/holiday-orders", req, 200).get("id").asLong()
    );
    assertEquals(before, analytics(a).get("revenue").asLong());
    db.update(
      "UPDATE holiday_packages SET enabled=FALSE WHERE id='danang-family'"
    );
    for (String outcome : List.of("FAILED", "CANCELLED"))
      post(
        u,
        "/api/holiday-orders/" + id + "/pay",
        Map.of("method", "DEMO_BANK", "outcome", outcome),
        200
      );
    assertEquals(before, analytics(a).get("revenue").asLong());
    var payment = post(
      u,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS", "amount", 1),
      200
    );
    assertEquals(total, payment.get("amount").asLong());
    var again = post(
      u,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_CARD", "outcome", "SUCCESS"),
      200
    );
    assertEquals(payment.get("reference"), again.get("reference"));
    assertEquals(before + total, analytics(a).get("revenue").asLong());
    assertEquals(total, analytics(a).get("holidayRevenue").asLong());
    assertEquals(
      "REFUNDED",
      post(u, "/api/holiday-orders/" + id + "/cancel", Map.of(), 200)
        .get("status")
        .asText()
    );
    post(u, "/api/holiday-orders/" + id + "/cancel", Map.of(), 200);
    assertEquals(before, analytics(a).get("revenue").asLong());
    assertEquals(0, analytics(a).get("holidayRevenue").asLong());
    post(
      u,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      409
    );
  }

  @Test
  void ownershipValidationHiddenAndExpired() throws Exception {
    var u = login("user@aerova.demo", "UserDemo123!");
    var other = login("anh@aerova.demo", "UserDemo123!");
    var req = request("owned");
    long id = post(u, "/api/holiday-orders", req, 200).get("id").asLong();
    mvc
      .perform(get("/api/holiday-orders/" + id).session(other))
      .andExpect(status().isNotFound());
    mvc
      .perform(get("/api/admin/holiday-orders").session(u))
      .andExpect(status().isForbidden());
    mvc
      .perform(get("/api/holiday-orders"))
      .andExpect(status().isUnauthorized());
    post(
      other,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      404
    );
    post(other, "/api/holiday-orders/" + id + "/cancel", Map.of(), 404);
    req.put("contactName", "Changed");
    post(u, "/api/holiday-orders", req, 409);
    var hidden = request("hidden");
    hidden.put("packageId", "danang-draft");
    post(u, "/api/holiday-orders", hidden, 404);
    var invalid = request("invalid");
    invalid.put("contactPhone", "abc");
    post(u, "/api/holiday-orders", invalid, 400);
    db.update(
      "UPDATE holiday_orders SET expires_at=? WHERE id=?",
      OffsetDateTime.now().minusMinutes(1),
      id
    );
    post(
      u,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      409
    );
    mvc
      .perform(get("/api/holiday-orders/" + id).session(u))
      .andExpect(jsonPath("$.status").value("EXPIRED"));
    assertEquals(
      0,
      db.queryForObject("SELECT COUNT(*) FROM holiday_payments WHERE holiday_order_id=?", Integer.class, id)
    );
  }

  @Test
  void concurrentPaymentOnlyOneLedgerRow() throws Exception {
    var u = login("user@aerova.demo", "UserDemo123!");
    long id = post(u, "/api/holiday-orders", request("parallel"), 200)
      .get("id")
      .asLong();
    long user = db.queryForObject(
      "SELECT id FROM app_users WHERE email='user@aerova.demo'",
      Long.class
    );
    var pool = Executors.newFixedThreadPool(2);
    var ready = new CountDownLatch(1);
    try {
      var a = pool.submit(() -> {
        ready.await();
        return service.pay(user, id, new Pay("DEMO_BANK", "SUCCESS"));
      });
      var b = pool.submit(() -> {
        ready.await();
        return service.pay(user, id, new Pay("DEMO_BANK", "SUCCESS"));
      });
      ready.countDown();
      a.get(15, TimeUnit.SECONDS);
      b.get(15, TimeUnit.SECONDS);
      assertEquals(
        1,
        db.queryForObject(
          "SELECT COUNT(*) FROM holiday_payments WHERE holiday_order_id=?",
          Integer.class,
          id
        )
      );
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void unpaidCancellationAndDepartureRefundBoundary() throws Exception {
    var u = login("user@aerova.demo", "UserDemo123!");
    long id = post(u, "/api/holiday-orders", request("cancel"), 200)
      .get("id")
      .asLong();
    post(u, "/api/holiday-orders/" + id + "/cancel", Map.of(), 200);
    post(
      u,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      409
    );
    long paid = post(u, "/api/holiday-orders", request("today"), 200)
      .get("id")
      .asLong();
    post(
      u,
      "/api/holiday-orders/" + paid + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      200
    );
    db.update(
      "UPDATE holiday_orders SET departure_date=? WHERE id=?",
      CommerceSupport.today(),
      paid
    );
    post(u, "/api/holiday-orders/" + paid + "/cancel", Map.of(), 409);
  }

  @Test
  void refundsBelongToRefundDayNotPaymentDay() throws Exception {
    var u = login("user@aerova.demo", "UserDemo123!");
    var a = login("admin@aerova.demo", "AdminDemo123!");
    long baseline = analytics(a).get("revenue").asLong();
    var o = post(u, "/api/holiday-orders", request("refund-day"), 200);
    long id = o.get("id").asLong(),
      total = o.get("total").asLong();
    post(
      u,
      "/api/holiday-orders/" + id + "/pay",
      Map.of("method", "DEMO_WALLET", "outcome", "SUCCESS"),
      200
    );
    db.update(
      "UPDATE holiday_payments SET paid_at=? WHERE holiday_order_id=?",
      CommerceSupport.today()
        .minusDays(1)
        .atTime(12, 0)
        .atZone(CommerceSupport.ZONE)
        .toOffsetDateTime(),
      id
    );
    post(u, "/api/holiday-orders/" + id + "/cancel", Map.of(), 200);
    assertEquals(baseline - total, analytics(a).get("revenue").asLong());
    assertEquals(-total, analytics(a).get("holidayRevenue").asLong());
  }
}
