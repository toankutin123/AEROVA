package com.airline.booking;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.config.seed.DemoData;
import com.airline.dto.booking.BookingV2Dtos.*;
import com.airline.service.booking.BookingV2Service;
import com.airline.service.common.CommerceSupport;
import com.airline.service.security.DocumentCrypto;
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
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(
  properties = {
    "spring.datasource.url=jdbc:h2:mem:booking-v2-test;DB_CLOSE_DELAY=-1",
    "app.booking-expiry.enabled=false",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class BookingV2FlowTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate db;

  @Autowired
  ObjectMapper json;

  @Autowired
  DemoData demo;

  @Autowired
  BookingV2Service service;

  @Autowired
  DocumentCrypto crypto;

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

  long flight(String code, int days) {
    return db.queryForObject(
      "SELECT MIN(id) FROM flights WHERE code=? AND departure>=?",
      Long.class,
      code,
      CommerceSupport.today()
        .plusDays(days)
        .atStartOfDay(CommerceSupport.ZONE)
        .toOffsetDateTime()
    );
  }

  Hold hold(String key, long out, boolean round) {
    var legs = new ArrayList<Leg>();
    legs.add(new Leg(out, "ECONOMY", List.of("20F")));
    if (round) legs.add(
      new Leg(flight("RTAV201", 6), "BUSINESS", List.of("3F"))
    );
    return new Hold(
      key,
      "Khách kiểm thử",
      "user@aerova.demo",
      "0901234567",
      List.of(
        new Passenger(
          "Nguyễn Minh An",
          LocalDate.of(2000, 5, 10),
          "OTHER",
          "DEMO778899"
        )
      ),
      legs
    );
  }

  JsonNode postJson(
    MockHttpSession s,
    String path,
    Object payload,
    int expected
  ) throws Exception {
    var r = mvc
      .perform(
        post(path)
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(payload))
      )
      .andExpect(status().is(expected))
      .andReturn();
    return json.readTree(r.getResponse().getContentAsString());
  }

  JsonNode getJson(MockHttpSession s, String path) throws Exception {
    return json.readTree(
      mvc
        .perform(get(path).session(s))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  int remaining(long f) {
    return db.queryForObject(
      "SELECT seats FROM flights WHERE id=?",
      Integer.class,
      f
    );
  }

  @Test
  void flightVoucherIsChargedOnceAndRefundsDiscountedAmount() throws Exception {
    var customer = user();
    var manager = admin();
    var now = OffsetDateTime.now(CommerceSupport.ZONE);
    postJson(customer, "/api/admin/vouchers", Map.of(), 403);
    postJson(manager, "/api/admin/vouchers", Map.of(
      "code", "BAYTEST10", "scope", "FLIGHT", "kind", "PERCENT",
      "value", 10, "maxDiscount", 100000, "minSpend", 0, "maxUses", 1,
      "recipientEmail", "user@aerova.demo",
      "startsAt", now.minusDays(1).toString(), "endsAt", now.plusDays(2).toString()
    ), 200);
    long id = postJson(customer, "/api/v2/bookings", hold("voucher-flight", flight("AV201", 3), false), 200).get("id").asLong();
    long before = getJson(customer, "/api/v2/bookings/" + id).get("total").asLong();
    var discount = postJson(customer, "/api/v2/bookings/" + id + "/voucher", Map.of("code", "baytest10"), 200);
    assertEquals(Math.min(before / 10, 100000), discount.get("discount").asLong());
    assertEquals(discount.get("discount").asLong(), postJson(customer, "/api/v2/bookings/" + id + "/voucher", Map.of("code", "BAYTEST10"), 200).get("discount").asLong());
    var order = getJson(customer, "/api/v2/bookings/" + id);
    assertEquals(before - discount.get("discount").asLong(), order.get("total").asLong());
    postJson(customer, "/api/v2/bookings/" + id + "/pay", Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"), 200);
    assertEquals(order.get("total").asLong(), db.queryForObject(
      "SELECT SUM(p.amount) FROM payments p JOIN flight_bookings b ON b.id=p.booking_id WHERE b.order_id=?", Long.class, id).longValue());
    postJson(customer, "/api/v2/bookings/" + id + "/cancel", Map.of("reason", "Kiểm tra hoàn tiền voucher"), 200);
    assertEquals("REFUNDED", getJson(customer, "/api/v2/bookings/" + id).get("status").asText());
  }

  @Test
  void roundTripHoldPricingIdempotencyAndEncryptedDocuments() throws Exception {
    var s = user();
    long out = flight("AV201", 3);
    int seats = remaining(out);
    var req = hold("roundtrip", out, true);
    var order = postJson(s, "/api/v2/bookings", req, 200);
    long id = order.get("id").asLong();
    assertEquals(seats - 1, remaining(out));
    assertEquals(2, order.get("legs").size());
    assertEquals(10, order.get("pnr").asText().length());
    long base = db.queryForObject(
      "SELECT price FROM flights WHERE id=?",
      Long.class,
      out
    );
    long back = db.queryForObject(
      "SELECT price FROM flights WHERE id=?",
      Long.class,
      req.legs().get(1).flightId()
    );
    assertEquals(base + (back * 180) / 100, order.get("total").asLong());
    assertEquals(
      id,
      postJson(s, "/api/v2/bookings", req, 200).get("id").asLong()
    );
    assertEquals(seats - 1, remaining(out));
    postJson(
      s,
      "/api/v2/bookings",
      new Hold(
        req.requestKey(),
        "Tên khác",
        req.contactEmail(),
        req.contactPhone(),
        req.passengers(),
        req.legs()
      ),
      409
    );
    String encrypted = db.queryForObject(
      "SELECT document_encrypted FROM booking_passengers WHERE order_id=?",
      String.class,
      id
    );
    assertFalse(encrypted.contains("DEMO778899"));
    assertEquals("DEMO778899", crypto.decrypt(encrypted));
    assertFalse(order.toString().contains("DEMO778899"));
    assertFalse(order.has("ticketToken"));
    mvc
      .perform(get("/api/bookings").session(s))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$[?(@.orderId != null)]").isEmpty());
  }

  @Test
  void validationAndInvalidReturnAreAtomic() throws Exception {
    var s = user();
    long out = flight("AV201", 3);
    int seats = remaining(out);
    var req = hold("badreturn", out, true);
    var bad = new Hold(
      req.requestKey(),
      req.contactName(),
      req.contactEmail(),
      req.contactPhone(),
      req.passengers(),
      List.of(
        req.legs().get(0),
        new Leg(req.legs().get(1).flightId(), "BUSINESS", List.of("20F"))
      )
    );
    postJson(s, "/api/v2/bookings", bad, 409);
    assertEquals(seats, remaining(out));
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM booking_orders WHERE request_key='badreturn'",
        Integer.class
      )
    );
    postJson(
      s,
      "/api/v2/bookings",
      Map.of(
        "requestKey",
        "bad",
        "passengers",
        Arrays.asList((Object) null),
        "legs",
        List.of()
      ),
      400
    );
    var duplicate = new Hold(
      "duplicate",
      req.contactName(),
      req.contactEmail(),
      req.contactPhone(),
      List.of(req.passengers().get(0), req.passengers().get(0)),
      List.of(new Leg(out, "ECONOMY", List.of("20E", "20F")))
    );
    postJson(s, "/api/v2/bookings", duplicate, 409);
    mvc
      .perform(
        post("/api/v2/bookings")
          .session(s)
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(req))
      )
      .andExpect(status().isForbidden());
  }

  @Test
  void paymentFailureSuccessIdempotencyAndOwnerIsolation() throws Exception {
    var s = user();
    long out = flight("AV201", 3);
    var order = postJson(s, "/api/v2/bookings", hold("pay", out, true), 200);
    long id = order.get("id").asLong();
    int seats = remaining(out);
    var other = login("anh@aerova.demo", "UserDemo123!");
    mvc
      .perform(get("/api/v2/bookings/" + id).session(other))
      .andExpect(status().isNotFound());
    postJson(
      other,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      404
    );
    postJson(
      admin(),
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      404
    );
    getJson(admin(), "/api/v2/bookings/" + id);
    postJson(
      s,
      "/api/payments/demo",
      Map.of(
        "type",
        "FLIGHT",
        "targetId",
        order.get("legs").get(0).get("id").asLong(),
        "method",
        "DEMO_BANK",
        "outcome",
        "SUCCESS"
      ),
      409
    );
    for (String outcome : List.of("FAILED", "CANCELLED"))
      assertEquals(
        "PENDING_PAYMENT",
        postJson(
          s,
          "/api/v2/bookings/" + id + "/pay",
          new Pay("DEMO_BANK", outcome),
          200
        )
          .get("status")
          .asText()
      );
    var paid = postJson(
      s,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      200
    );
    assertEquals("CONFIRMED", paid.get("status").asText());
    postJson(
      s,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      200
    );
    assertEquals(
      2,
      db.queryForObject(
        "SELECT COUNT(*) FROM payments p JOIN flight_bookings b ON b.id=p.booking_id WHERE b.order_id=?",
        Integer.class,
        id
      )
    );
    assertEquals(seats, remaining(out));
    String token = paid.get("ticketToken").asText();
    assertTrue(
      getJson(s, "/api/v2/tickets/verify?token=" + token)
        .get("valid")
        .asBoolean()
    );
    mvc
      .perform(
        get("/api/v2/tickets/verify").param("token", token).session(other)
      )
      .andExpect(status().isNotFound());
  }

  @Test
  void expiryRestoresInventoryOnlyOnceAndBlocksLatePayment() throws Exception {
    var s = user();
    long out = flight("AV201", 3);
    int seats = remaining(out);
    long id = postJson(s, "/api/v2/bookings", hold("expired", out, false), 200)
      .get("id")
      .asLong();
    db.update(
      "UPDATE booking_orders SET expires_at=? WHERE id=?",
      OffsetDateTime.now().minusSeconds(1),
      id
    );
    postJson(
      s,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      409
    );
    assertEquals(
      "EXPIRED",
      getJson(s, "/api/v2/bookings/" + id)
        .get("status")
        .asText()
    );
    service.expireDue();
    assertEquals(seats, remaining(out));
    assertEquals(
      0,
      db.queryForObject(
        "SELECT COUNT(*) FROM flight_seats WHERE order_id=?",
        Integer.class,
        id
      )
    );
    postJson(s, "/api/v2/bookings", hold("replacement", out, false), 200);
  }

  @Test
  void cancellationRefundsReconcileAndInvalidateQr() throws Exception {
    var s = user();
    long out = flight("AV201", 3);
    int seats = remaining(out);
    long id = postJson(s, "/api/v2/bookings", hold("refund", out, true), 200)
      .get("id")
      .asLong();
    var paid = postJson(
      s,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_CARD", "SUCCESS"),
      200
    );
    long quote = paid.get("cancellation").get("refund").asLong();
    String token = paid.get("ticketToken").asText();
    var cancelled = postJson(
      s,
      "/api/v2/bookings/" + id + "/cancel",
      new Cancel("Đổi lịch du lịch"),
      200
    );
    assertEquals("REFUNDED", cancelled.get("status").asText());
    long refund = 0;
    for (var r : cancelled.get("refunds")) refund += r.get("amount").asLong();
    assertEquals(quote, refund);
    assertEquals(seats, remaining(out));
    postJson(
      s,
      "/api/v2/bookings/" + id + "/cancel",
      new Cancel("Thử lại"),
      200
    );
    assertEquals(seats, remaining(out));
    assertEquals(
      2,
      db.queryForObject("SELECT COUNT(*) FROM payment_refunds", Integer.class)
    );
    assertFalse(
      getJson(s, "/api/v2/tickets/verify?token=" + token)
        .get("valid")
        .asBoolean()
    );
    long net =
      db.queryForObject(
        "SELECT COALESCE(SUM(amount),0) FROM payments",
        Long.class
      ) - refund + db.queryForObject(
        "SELECT COALESCE(SUM(amount),0) FROM holiday_payments WHERE status='SUCCEEDED' AND refunded_at IS NULL", Long.class);
    var analytics = getJson(admin(), "/api/admin/analytics");
    assertEquals(net, analytics.get("allRevenue").asLong());
    long daily = 0;
    for (var d : analytics.get("daily")) daily += d.get("revenue").asLong();
    assertEquals(daily, analytics.get("revenue").asLong());
  }

  @Test
  void nearDepartureCancellationPoliciesAndPendingFreeCancellation()
    throws Exception {
    var s = user();
    long out = flight("AV201", 3);
    int seats = remaining(out);
    long id = postJson(s, "/api/v2/bookings", hold("close", out, false), 200)
      .get("id")
      .asLong();
    postJson(
      s,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      200
    );
    db.update(
      "UPDATE flights SET departure=? WHERE id=?",
      OffsetDateTime.now().plusHours(3),
      out
    );
    assertFalse(
      getJson(s, "/api/v2/bookings/" + id)
        .get("cancellation")
        .get("allowed")
        .asBoolean()
    );
    postJson(
      s,
      "/api/v2/bookings/" + id + "/cancel",
      new Cancel("Too late"),
      409
    );
    db.update(
      "UPDATE flights SET departure=? WHERE id=?",
      OffsetDateTime.now().plusHours(12),
      out
    );
    var quote = getJson(s, "/api/v2/bookings/" + id);
    assertEquals(
      quote.get("total").asLong() / 2,
      quote.get("cancellation").get("fee").asLong()
    );
    postJson(
      s,
      "/api/v2/bookings/" + id + "/cancel",
      new Cancel("Cancel"),
      200
    );
    assertEquals(seats, remaining(out));
    long pending = postJson(
      s,
      "/api/v2/bookings",
      hold("unpaidcancel", out, false),
      200
    )
      .get("id")
      .asLong();
    assertEquals(
      "CANCELLED",
      postJson(
        s,
        "/api/v2/bookings/" + pending + "/cancel",
        new Cancel("Hủy giữ chỗ"),
        200
      )
        .get("status")
        .asText()
    );
    assertEquals(seats, remaining(out));
  }

  @Test
  void simultaneousSeatClaimsHaveOneWinner() throws Exception {
    long out = flight("AV201", 3),
      u = uid("user@aerova.demo"),
      v = uid("anh@aerova.demo");
    int seats = remaining(out);
    var gate = new CountDownLatch(1);
    var pool = Executors.newFixedThreadPool(2);
    try {
      var results = new ArrayList<Future<Integer>>();
      for (long user : List.of(u, v))
        results.add(
          pool.submit(() -> {
            gate.await();
            try {
              service.hold(user, hold("race-" + user, out, false));
              return 200;
            } catch (ResponseStatusException e) {
              return e.getStatusCode().value();
            }
          })
        );
      gate.countDown();
      var codes = new ArrayList<Integer>();
      for (var result : results) codes.add(result.get(15, TimeUnit.SECONDS));
      Collections.sort(codes);
      assertEquals(List.of(200, 409), codes);
      assertEquals(seats - 1, remaining(out));
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void monthlyDriverRevenueBoundariesPrivacyAndLifetimeStats()
    throws Exception {
    long driver = uid("driver@aerova.demo");
    var s = login("driver@aerova.demo", "DriverDemo123!");
    YearMonth ym = YearMonth.from(CommerceSupport.today()).minusMonths(1);
    var start = ym
      .atDay(1)
      .atStartOfDay(CommerceSupport.ZONE)
      .toOffsetDateTime();
    var end = start.plusMonths(1);
    long total = db.queryForObject(
      "SELECT COALESCE(SUM(p.amount),0) FROM payments p JOIN transfer_requests t ON t.id=p.transfer_id WHERE t.driver_id=? AND paid_at>=? AND paid_at<?",
      Long.class,
      driver,
      start,
      end
    );
    var report = getJson(s, "/api/driver/dashboard?month=" + ym);
    assertEquals(total, report.get("revenue").asLong());
    assertEquals(ym.lengthOfMonth(), report.get("daily").size());
    long sum = 0;
    for (var d : report.get("daily")) sum += d.get("revenue").asLong();
    assertEquals(total, sum);
    assertTrue(report.get("reviews").size() >= 4);
    assertTrue(report.get("unpaidAmount").asLong() > 0);
    assertEquals(
      db.queryForObject(
        "SELECT COUNT(*) FROM trip_reviews WHERE driver_id=?",
        Long.class,
        driver
      ),
      report.get("lifetime").get("reviewCount").asLong()
    );
    assertFalse(report.toString().contains("contactPhone"));
    assertFalse(report.toString().contains("encrypted"));
    mvc
      .perform(get("/api/driver/dashboard").session(user()))
      .andExpect(status().isForbidden());
    mvc
      .perform(get("/api/driver/dashboard?month=bad").session(s))
      .andExpect(status().isBadRequest());
    mvc
      .perform(get("/api/admin/drivers/" + driver + "/dashboard").session(s))
      .andExpect(status().isForbidden());
    assertEquals(
      total,
      getJson(
        admin(),
        "/api/admin/drivers/" + driver + "/dashboard?month=" + ym
      )
        .get("revenue")
        .asLong()
    );
    var empty = getJson(s, "/api/driver/dashboard?month=2040-02");
    assertEquals(29, empty.get("daily").size());
    assertEquals(0, empty.get("revenue").asLong());
    assertTrue(empty.get("growth").isNull());
    // A URL cannot select another driver's account; only the session identity is used.
    assertEquals(
      report.get("lifetime"),
      getJson(
        s,
        "/api/driver/dashboard?month=" +
          ym +
          "&driverId=" +
          uid("driver2@aerova.demo")
      ).get("lifetime")
    );
  }

  @Test
  void issuedTicketNumbersAreUniqueStableAndOwned() throws Exception {
    var u = user();
    var request = hold("ticket-numbers", flight("AV201", 3), true);
    long id = postJson(u, "/api/v2/bookings", request, 200).get("id").asLong();
    assertEquals(
      0,
      getJson(u, "/api/v2/bookings/" + id)
        .get("legs")
        .get(0)
        .get("tickets")
        .size()
    );
    postJson(
      u,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "FAILED"),
      200
    );
    assertEquals(
      0,
      getJson(u, "/api/v2/bookings/" + id)
        .get("legs")
        .get(0)
        .get("tickets")
        .size()
    );
    var paid = postJson(
      u,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      200
    );
    String first = paid
      .get("legs")
      .get(0)
      .get("tickets")
      .get(0)
      .get("ticketNumber")
      .asText();
    String second = paid
      .get("legs")
      .get(1)
      .get("tickets")
      .get(0)
      .get("ticketNumber")
      .asText();
    assertNotEquals(first, second);
    assertTrue(first.startsWith("AVT-"));
    var again = postJson(
      u,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      200
    );
    assertEquals(
      first,
      again
        .get("legs")
        .get(0)
        .get("tickets")
        .get(0)
        .get("ticketNumber")
        .asText()
    );
    assertTrue(
      getJson(u, "/api/v2/tickets/lookup?number=" + first)
        .get("valid")
        .asBoolean()
    );
    mvc
      .perform(
        get("/api/v2/tickets/lookup")
          .param("number", first)
          .session(login("anh@aerova.demo", "UserDemo123!"))
      )
      .andExpect(status().isNotFound());
    postJson(
      u,
      "/api/v2/bookings/" + id + "/cancel",
      new Cancel("Kiểm tra vô hiệu mã vé"),
      200
    );
    assertFalse(
      getJson(u, "/api/v2/tickets/lookup?number=" + first)
        .get("valid")
        .asBoolean()
    );
  }

  @Test
  void adminRandomDemoUsesNormalPaymentAndRequestIsIdempotent()
    throws Exception {
    var u = user();
    var a = admin();
    var req = Map.of("requestKey", "demo-once");
    postJson(u, "/api/admin/v2/bookings/demo", req, 403);
    var order = postJson(a, "/api/admin/v2/bookings/demo", req, 200);
    long id = order.get("id").asLong();
    assertEquals("CONFIRMED", order.get("status").asText());
    assertEquals(1, order.get("passengers").size());
    assertEquals(1, order.get("legs").size());
    assertEquals(1, order.get("legs").get(0).get("tickets").size());
    assertEquals(
      id,
      postJson(a, "/api/admin/v2/bookings/demo", req, 200).get("id").asLong()
    );
    assertEquals(
      1,
      db.queryForObject(
        "SELECT COUNT(*) FROM payments WHERE booking_id IN (SELECT id FROM flight_bookings WHERE order_id=?)",
        Integer.class,
        id
      )
    );
    db.update("UPDATE flights SET status='CANCELLED'");
    postJson(
      a,
      "/api/admin/v2/bookings/demo",
      Map.of("requestKey", "no-flights"),
      409
    );
  }

  @Test
  void historicConfirmedOrdersGetCodesOnceWithoutNewPayment() throws Exception {
    var u = user();
    long id = postJson(
      u,
      "/api/v2/bookings",
      hold("backfill-ticket", flight("AV201", 3), false),
      200
    )
      .get("id")
      .asLong();
    postJson(
      u,
      "/api/v2/bookings/" + id + "/pay",
      new Pay("DEMO_BANK", "SUCCESS"),
      200
    );
    db.update(
      "DELETE FROM flight_tickets WHERE booking_id IN (SELECT id FROM flight_bookings WHERE order_id=?)",
      id
    );
    int count = db.queryForObject(
      "SELECT COUNT(*) FROM payments",
      Integer.class
    );
    var first = getJson(u, "/api/v2/bookings/" + id)
      .get("legs")
      .get(0)
      .get("tickets");
    assertEquals(1, first.size());
    assertEquals(
      first,
      getJson(u, "/api/v2/bookings/" + id)
        .get("legs")
        .get(0)
        .get("tickets")
    );
    assertEquals(
      count,
      db.queryForObject("SELECT COUNT(*) FROM payments", Integer.class)
    );
  }
}
