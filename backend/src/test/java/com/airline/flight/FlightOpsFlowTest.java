package com.airline.flight;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.config.seed.DemoData;
import com.fasterxml.jackson.databind.*;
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
    "spring.datasource.url=jdbc:h2:mem:flight-ops-test;DB_CLOSE_DELAY=-1",
    "app.booking-expiry.enabled=false",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class FlightOpsFlowTest {

  static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder post(
    String url
  ) {
    return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post(
      url
    );
  }

  static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder get(
    String url
  ) {
    return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get(
      url
    );
  }

  static org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder put(
    String url
  ) {
    return org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
      url
    );
  }

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate db;

  @Autowired
  ObjectMapper json;

  @Autowired
  DemoData demo;

  // Independent test scenarios use different clients; production rate limiting stays enabled.
  static final java.util.concurrent.atomic.AtomicInteger clientNumber =
    new java.util.concurrent.atomic.AtomicInteger();
  final String testAddress = "10.0.0." + clientNumber.incrementAndGet();
  MockHttpSession admin, user, other;

  @BeforeEach
  void reset() throws Exception {
    for (String t : List.of(
      "app_notifications",
      "transfer_requests",
      "driver_profiles",
      "saved_plans",
      "password_reset_tokens",
      "app_users",
      "flights",
      "holiday_packages"
    ))
      db.update("DELETE FROM " + t);
    db.update("DELETE FROM app_settings WHERE setting_key<>'admin-lock'");
    demo.run(new DefaultApplicationArguments());
    admin = login("admin@aerova.demo", "AdminDemo123!");
    user = login("user@aerova.demo", "UserDemo123!");
    other = login("anh@aerova.demo", "UserDemo123!");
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

  JsonNode post(MockHttpSession s, String url, Object body, int code)
    throws Exception {
    return json.readTree(
      mvc
        .perform(
          post(url)
            .session(s)
            .with(csrf())
            .with(request -> {
              request.setRemoteAddr(testAddress);
              return request;
            })
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body))
        )
        .andExpect(status().is(code))
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  JsonNode get(MockHttpSession s, String url) throws Exception {
    return json.readTree(
      mvc
        .perform(get(url).session(s))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  JsonNode put(long id, Map<String, Object> body, int code) throws Exception {
    return json.readTree(
      mvc
        .perform(
          put("/api/admin/flights/" + id)
            .session(admin)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(json.writeValueAsString(body))
        )
        .andExpect(status().is(code))
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  Map<String, Object> input(String code, int day) {
    var r = new LinkedHashMap<String, Object>();
    r.put("code", code);
    r.put("origin", "HAN");
    r.put("destination", "DAD");
    r.put("departure", OffsetDateTime.now().plusDays(day));
    r.put("arrival", OffsetDateTime.now().plusDays(day).plusHours(2));
    r.put("price", 1000000);
    r.put("businessPrice", 2100000);
    r.put("status", "SCHEDULED");
    r.put("version", 0);
    r.put("reason", "Kiểm thử lịch bay");
    return r;
  }

  long create(String code, int day) throws Exception {
    return post(admin, "/api/admin/flights", input(code, day), 200)
      .get("id")
      .asLong();
  }

  Map<String, Object> edit(long id) throws Exception {
    var f = get(admin, "/api/admin/flights/" + id);
    var r = new LinkedHashMap<String, Object>();
    for (String k : List.of(
      "code",
      "origin",
      "destination",
      "departure",
      "arrival",
      "price",
      "businessPrice",
      "status",
      "version"
    ))
      r.put(k, json.convertValue(f.get(k), Object.class));
    r.put("reason", "Điều chỉnh khai thác");
    return r;
  }

  JsonNode update(long id, Map<String, Object> r) throws Exception {
    var p = post(admin, "/api/admin/flights/" + id + "/preview", r, 200);
    r.put("impactToken", p.get("impactToken").asText());
    return put(id, r, 200);
  }

  Map<String, Object> delayed(long id) throws Exception {
    var r = edit(id);
    r.put(
      "departure",
      OffsetDateTime.parse(r.get("departure").toString()).plusHours(2)
    );
    r.put(
      "arrival",
      OffsetDateTime.parse(r.get("arrival").toString()).plusHours(2)
    );
    r.put("status", "DELAYED");
    return r;
  }

  JsonNode book(MockHttpSession s, long f, String cabin, String seat)
    throws Exception {
    return post(
      s,
      "/api/v2/bookings",
      Map.of(
        "requestKey",
        UUID.randomUUID().toString(),
        "contactName",
        "Khách thử",
        "contactEmail",
        "user@aerova.demo",
        "contactPhone",
        "0901234567",
        "passengers",
        List.of(
          Map.of(
            "fullName",
            "Nguyễn Minh An",
            "dateOfBirth",
            "2000-05-10",
            "gender",
            "OTHER",
            "documentNumber",
            "DEMO123456"
          )
        ),
        "legs",
        List.of(Map.of("flightId", f, "cabin", cabin, "seats", List.of(seat)))
      ),
      200
    );
  }

  JsonNode paid(long f) throws Exception {
    var b = book(user, f, "ECONOMY", "20F");
    return post(
      user,
      "/api/v2/bookings/" + b.get("id").asLong() + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      200
    );
  }

  long impact(long booking) {
    return db.queryForObject(
      "SELECT MAX(i.id) FROM flight_impacts i JOIN flight_bookings b ON b.id=i.booking_id WHERE b.order_id=?",
      Long.class,
      booking
    );
  }

  int seats(long flight) {
    return db.queryForObject(
      "SELECT seats FROM flights WHERE id=?",
      Integer.class,
      flight
    );
  }

  @Test
  void adminOnlyCreateValidationAndSeatMap() throws Exception {
    post(user, "/api/admin/flights", input("OPS1", 3), 403);
    mvc.perform(get("/api/admin/flights")).andExpect(status().isUnauthorized());
    var invalid = input("OPS1", 3);
    invalid.put("destination", "HAN");
    post(admin, "/api/admin/flights", invalid, 409);
    long f = create("OPS1", 3);
    var detail = get(admin, "/api/admin/flights/" + f);
    assertEquals(120, detail.get("seatMap").size());
    assertEquals(2100000, detail.get("businessPrice").asLong());
    var same = edit(f);
    post(admin, "/api/admin/flights", same, 409);
    mvc
      .perform(
        put("/api/admin/flights/" + f)
          .session(admin)
          .contentType(MediaType.APPLICATION_JSON)
          .content(json.writeValueAsString(same))
      )
      .andExpect(status().isForbidden());
    mvc
      .perform(
        get("/api/admin/flights?from=2027-02-02&to=2027-01-01").session(admin)
      )
      .andExpect(status().isBadRequest());
  }

  @Test
  void priceChangePreservesHeldAndPurchasedPrices() throws Exception {
    long f = create("OPS2", 3);
    var b = book(user, f, "BUSINESS", "3F");
    var r = edit(f);
    r.put("price", 1500000);
    r.put("businessPrice", 2700000);
    update(f, r);
    var confirmed = post(
      user,
      "/api/v2/bookings/" + b.get("id").asLong() + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      200
    );
    assertEquals(2100000, confirmed.get("total").asLong());
    assertEquals(
      0,
      db.queryForObject("SELECT COUNT(*) FROM flight_impacts", Integer.class)
    );
    assertEquals(
      2700000,
      book(other, f, "BUSINESS", "3E").get("total").asLong()
    );
    assertEquals(
      1,
      get(admin, "/api/admin/flights/" + f)
        .get("history")
        .size()
    );
  }

  @Test
  void rescheduleCancelsHoldsAndOwnerCanAccept() throws Exception {
    long f = create("OPS3", 3);
    var b = paid(f);
    var held = book(other, f, "ECONOMY", "20E");
    update(f, delayed(f));
    assertEquals(119, seats(f));
    assertEquals(
      "CANCELLED",
      get(other, "/api/v2/bookings/" + held.get("id").asLong())
        .get("status")
        .asText()
    );
    long i = impact(b.get("id").asLong());
    post(
      other,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "ACCEPT"),
      404
    );
    assertTrue(
      get(user, "/api/v2/tickets/verify?token=" + b.get("ticketToken").asText())
        .get("needsResponse")
        .asBoolean()
    );
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "ACCEPT"),
      200
    );
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "ACCEPT"),
      200
    );
    assertTrue(
      get(user, "/api/v2/tickets/verify?token=" + b.get("ticketToken").asText())
        .get("valid")
        .asBoolean()
    );
    assertEquals(
      1000000,
      get(user, "/api/v2/bookings/" + b.get("id").asLong())
        .get("total")
        .asLong()
    );
    assertTrue(
      get(user, "/api/flight-impacts")
        .toString()
        .contains("Điều chỉnh khai thác")
    );
  }

  @Test
  void refundAfterRescheduleIsFullAndIdempotent() throws Exception {
    long f = create("OPS4", 3);
    var b = paid(f);
    update(f, delayed(f));
    long i = impact(b.get("id").asLong());
    for (int j = 0; j < 2; j++) post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "REFUND", "note", "Không phù hợp"),
      200
    );
    assertEquals(120, seats(f));
    var detail = get(user, "/api/v2/bookings/" + b.get("id").asLong());
    assertEquals("REFUNDED", detail.get("status").asText());
    assertEquals(1000000, detail.get("refunds").get(0).get("amount").asLong());
    assertEquals(0, detail.get("refunds").get(0).get("fee").asLong());
    assertEquals(1, detail.get("refunds").size());
    var analytics = get(admin, "/api/admin/analytics");
    long expected =
      db.queryForObject("SELECT SUM(amount) FROM payments", Long.class) -
      db.queryForObject("SELECT SUM(amount) FROM payment_refunds", Long.class) +
      db.queryForObject("SELECT COALESCE(SUM(amount),0) FROM holiday_payments WHERE status='SUCCEEDED' AND refunded_at IS NULL", Long.class);
    assertEquals(expected, analytics.get("allRevenue").asLong());
  }

  @Test
  void cancellationRefundsLegacyAndV2Atomically() throws Exception {
    long f = create("OPS5", 3);
    var b = paid(f);
    var legacy = post(
      other,
      "/api/bookings",
      Map.of("flightId", f, "passengers", 2, "requestKey", "ops-legacy"),
      200
    );
    post(
      other,
      "/api/payments/demo",
      Map.of(
        "type",
        "FLIGHT",
        "targetId",
        legacy.get("id").asLong(),
        "method",
        "DEMO_BANK",
        "outcome",
        "SUCCESS"
      ),
      200
    );
    assertEquals(117, seats(f));
    var r = edit(f);
    r.put("status", "CANCELLED");
    update(f, r);
    assertEquals(120, seats(f));
    assertEquals(
      "REFUNDED",
      get(user, "/api/v2/bookings/" + b.get("id").asLong())
        .get("status")
        .asText()
    );
    assertEquals(
      "REFUNDED",
      db.queryForObject(
        "SELECT status FROM flight_bookings WHERE id=?",
        String.class,
        legacy.get("id").asLong()
      )
    );
    assertEquals(
      3000000,
      db.queryForObject("SELECT SUM(amount) FROM payment_refunds", Long.class)
    );
    put(f, r, 409);
    assertEquals(
      2,
      db.queryForObject("SELECT COUNT(*) FROM payment_refunds", Integer.class)
    );
    bookRejected(f);
  }

  void bookRejected(long f) throws Exception {
    post(
      user,
      "/api/bookings",
      Map.of("flightId", f, "passengers", 1, "requestKey", "cancelledflight"),
      409
    );
  }

  @Test
  void rebookingPreservesFareAndMovesSeats() throws Exception {
    long f = create("OPS6", 3),
      replacement = create("OPS7", 4);
    var b = paid(f);
    update(f, delayed(f));
    long i = impact(b.get("id").asLong());
    post(
      admin,
      "/api/admin/flight-impacts/" + i + "/rebook",
      Map.of("flightId", replacement),
      409
    );
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "REBOOK", "note", "Xin bay ngày sau"),
      200
    );
    post(
      user,
      "/api/admin/flight-impacts/" + i + "/rebook",
      Map.of("flightId", replacement),
      403
    );
    post(
      admin,
      "/api/admin/flight-impacts/" + i + "/rebook",
      Map.of("flightId", f),
      409
    );
    for (int j = 0; j < 2; j++) post(
      admin,
      "/api/admin/flight-impacts/" + i + "/rebook",
      Map.of("flightId", replacement),
      200
    );
    assertEquals(120, seats(f));
    assertEquals(119, seats(replacement));
    var detail = get(user, "/api/v2/bookings/" + b.get("id").asLong());
    assertEquals(
      replacement,
      detail.get("legs").get(0).get("flightId").asLong()
    );
    assertEquals(b.get("total"), detail.get("total"));
    assertEquals(
      b.get("legs").get(0).get("tickets"),
      detail.get("legs").get(0).get("tickets")
    );
    assertEquals(
      1,
      db.queryForObject(
        "SELECT COUNT(*) FROM passenger_seats WHERE booking_id=?",
        Integer.class,
        detail.get("legs").get(0).get("id").asLong()
      )
    );
    assertTrue(
      get(user, "/api/v2/tickets/verify?token=" + b.get("ticketToken").asText())
        .get("valid")
        .asBoolean()
    );
  }

  @Test
  void stalePreviewAndConcurrentVersionCannotOverwrite() throws Exception {
    long f = create("OPS8", 3);
    var r = delayed(f);
    var p = post(admin, "/api/admin/flights/" + f + "/preview", r, 200);
    r.put("impactToken", p.get("impactToken").asText());
    paid(f);
    put(f, r, 409);
    assertEquals(
      "SCHEDULED",
      get(admin, "/api/admin/flights/" + f)
        .get("status")
        .asText()
    );
    var price = edit(f);
    price.put("price", 1100000);
    update(f, price);
    post(admin, "/api/admin/flights/" + f + "/preview", r, 409);
    assertEquals(
      1100000,
      get(admin, "/api/admin/flights/" + f)
        .get("price")
        .asLong()
    );
  }

  @Test
  void repeatedChangesSupersedeOldResponsesAndCompletionHasGates()
    throws Exception {
    long f = create("OPS9", 3);
    var b = paid(f);
    update(f, delayed(f));
    long old = impact(b.get("id").asLong());
    update(f, delayed(f));
    assertEquals(
      "SUPERSEDED",
      db.queryForObject(
        "SELECT status FROM flight_impacts WHERE id=?",
        String.class,
        old
      )
    );
    post(
      user,
      "/api/flight-impacts/" + old + "/respond",
      Map.of("action", "ACCEPT"),
      409
    );
    var r = edit(f);
    r.put("status", "COMPLETED");
    post(admin, "/api/admin/flights/" + f + "/preview", r, 409);
    post(
      user,
      "/api/flight-impacts/" + impact(b.get("id").asLong()) + "/respond",
      Map.of("action", "ACCEPT"),
      200
    );
    db.update(
      "UPDATE flights SET departure=?,arrival=? WHERE id=?",
      OffsetDateTime.now().minusHours(4),
      OffsetDateTime.now().minusHours(2),
      f
    );
    r = edit(f);
    r.put("status", "COMPLETED");
    update(f, r);
    assertEquals(
      "COMPLETED",
      get(admin, "/api/admin/flights/" + f)
        .get("status")
        .asText()
    );
  }

  @Test
  void brokenRoundTripCannotBeAcceptedAndFullRefundReleasesBothLegs()
    throws Exception {
    long f = create("OPS10", 3);
    var reverse = input("OPS11", 6);
    reverse.put("origin", "DAD");
    reverse.put("destination", "HAN");
    long back = post(admin, "/api/admin/flights", reverse, 200)
      .get("id")
      .asLong();
    var b = post(
      user,
      "/api/v2/bookings",
      Map.of(
        "requestKey",
        "round-ops",
        "contactName",
        "Khách thử",
        "contactEmail",
        "user@aerova.demo",
        "contactPhone",
        "0901234567",
        "passengers",
        List.of(
          Map.of(
            "fullName",
            "Nguyễn Minh An",
            "dateOfBirth",
            "2000-05-10",
            "gender",
            "OTHER",
            "documentNumber",
            "DEMO123456"
          )
        ),
        "legs",
        List.of(
          Map.of("flightId", f, "cabin", "ECONOMY", "seats", List.of("20F")),
          Map.of("flightId", back, "cabin", "BUSINESS", "seats", List.of("3F"))
        )
      ),
      200
    );
    long order = b.get("id").asLong();
    post(
      user,
      "/api/v2/bookings/" + order + "/pay",
      Map.of("method", "DEMO_BANK", "outcome", "SUCCESS"),
      200
    );
    var r = edit(f);
    r.put("departure", OffsetDateTime.now().plusDays(7));
    r.put("arrival", OffsetDateTime.now().plusDays(7).plusHours(2));
    update(f, r);
    long i = impact(order);
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "ACCEPT"),
      409
    );
    post(
      user,
      "/api/v2/bookings/" + order + "/cancel",
      Map.of("reason", "Hủy thường"),
      409
    );
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "REFUND"),
      200
    );
    assertEquals(120, seats(f));
    assertEquals(120, seats(back));
    assertEquals(
      3100000,
      db.queryForObject("SELECT SUM(amount) FROM payment_refunds", Long.class)
    );
  }

  @Test
  void rebookWithoutCabinCapacityLeavesOriginalReservationUntouched()
    throws Exception {
    long f = create("OPS12", 3),
      next = create("OPS13", 4);
    var b = paid(f);
    update(f, delayed(f));
    long i = impact(b.get("id").asLong());
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "REBOOK"),
      200
    );
    get(admin, "/api/admin/flights/" + next);
    db.update(
      "UPDATE flight_seats SET blocked=TRUE WHERE flight_id=? AND cabin='ECONOMY'",
      next
    );
    db.update("UPDATE flights SET seats=18 WHERE id=?", next);
    post(
      admin,
      "/api/admin/flight-impacts/" + i + "/rebook",
      Map.of("flightId", next),
      409
    );
    assertEquals(119, seats(f));
    assertEquals(18, seats(next));
    assertEquals(
      f,
      get(user, "/api/v2/bookings/" + b.get("id").asLong())
        .get("legs")
        .get(0)
        .get("flightId")
        .asLong()
    );
  }

  @Test
  void disruptionRefundCannotRefundAnAlreadyDepartedJourney() throws Exception {
    long f = create("OPS14", 3);
    var b = paid(f);
    update(f, delayed(f));
    long i = impact(b.get("id").asLong());
    db.update(
      "UPDATE flights SET departure=? WHERE id=?",
      OffsetDateTime.now().minusMinutes(1),
      f
    );
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "REFUND"),
      409
    );
    post(
      user,
      "/api/flight-impacts/" + i + "/respond",
      Map.of("action", "REBOOK"),
      409
    );
    assertEquals(
      0,
      db.queryForObject("SELECT COUNT(*) FROM payment_refunds", Integer.class)
    );
    assertEquals(119, seats(f));
  }
}
