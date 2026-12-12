package com.airline.transfer;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.airline.config.seed.DemoData;
import com.airline.dto.transfer.TransferDtos;
import com.airline.service.security.DocumentCrypto;
import com.airline.service.transfer.TransferService;
import com.fasterxml.jackson.core.type.TypeReference;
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
    "spring.datasource.url=jdbc:h2:mem:transfer-test;DB_CLOSE_DELAY=-1",
  }
)
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class TransferFlowTest {

  @Autowired
  MockMvc mvc;

  @Autowired
  JdbcTemplate jdbc;

  @Autowired
  ObjectMapper json;

  @Autowired
  DemoData demo;

  @Autowired
  com.airline.service.transfer.TransferService transfers;

  @Autowired
  com.airline.service.security.DocumentCrypto crypto;

  private static final java.util.concurrent.atomic.AtomicInteger TEST_CLIENT =
    new java.util.concurrent.atomic.AtomicInteger(1);
  private String testAddress;

  @BeforeEach
  void reset() throws Exception {
    // Each independent scenario gets its own client; production login limits stay enabled.
    testAddress = "192.0.2." + TEST_CLIENT.getAndIncrement();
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
      jdbc.update("DELETE FROM " + table);
    jdbc.update("DELETE FROM app_settings WHERE setting_key <> 'admin-lock'");
    jdbc.update(
      "UPDATE transfer_rates SET mpv_per_km=18000,version=0 WHERE id=1"
    );
    demo.run(new DefaultApplicationArguments());
  }

  String body(Object o) throws Exception {
    return json.writeValueAsString(o);
  }

  Map<String, Object> map(String s) throws Exception {
    return json.readValue(s, new TypeReference<Map<String, Object>>() {});
  }

  List<Map<String, Object>> list(String s) throws Exception {
    return json.readValue(s, new TypeReference<List<Map<String, Object>>>() {});
  }

  MockHttpSession login(String email, String password) throws Exception {
    var s = new MockHttpSession();
    mvc
      .perform(
        post("/api/auth/login")
          .with(req -> {
            req.setRemoteAddr(testAddress);
            return req;
          })
          .session(s)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(Map.of("email", email, "password", password)))
      )
      .andExpect(status().isOk());
    return s;
  }

  MockHttpSession user() throws Exception {
    return login("user@aerova.demo", "UserDemo123!");
  }

  MockHttpSession other() throws Exception {
    return login("anh@aerova.demo", "UserDemo123!");
  }

  MockHttpSession driver() throws Exception {
    return login("driver@aerova.demo", "DriverDemo123!");
  }

  MockHttpSession admin() throws Exception {
    return login("admin@aerova.demo", "AdminDemo123!");
  }

  @Test
  void driverNavigationStatusIsPrivateAndDoesNotExposeDocuments() throws Exception {
    var customer = map(mvc.perform(get("/api/driver/access").session(user()))
      .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    assertEquals(false, customer.get("registered"));
    assertEquals(false, customer.get("approved"));
    var partner = map(mvc.perform(get("/api/driver/access").session(driver()))
      .andExpect(status().isOk()).andReturn().getResponse().getContentAsString());
    assertEquals(true, partner.get("registered"));
    assertEquals(true, partner.get("approved"));
    assertFalse(partner.containsKey("citizenId"));
    assertFalse(partner.containsKey("licensePhoto"));
  }

  Map<String, Object> request() {
    return new LinkedHashMap<>(
      Map.ofEntries(
        Map.entry("rateVersion", 0),
        Map.entry("direction", "TO_AIRPORT"),
        Map.entry("airport", "HAN"),
        Map.entry("pickupRegion", "HAN"),
        Map.entry("routeId", "HAN_CAU_GIAY"),
        Map.entry(
          "pickupDate",
          LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
            .plusDays(10)
            .toString()
        ),
        Map.entry("pickupTime", "09:15"),
        Map.entry("pickupAddress", "12 Trần Duy Hưng, Cầu Giấy, Hà Nội"),
        Map.entry("dropoffAddress", "Nhà ga T2, Sân bay Nội Bài"),
        Map.entry("flightCode", "VN123"),
        Map.entry("passengers", 3),
        Map.entry("largeLuggage", 2),
        Map.entry("smallLuggage", 1),
        Map.entry("vehicleType", "MPV"),
        Map.entry("contactName", "Lưu Thế Toàn"),
        Map.entry("contactPhone", "0901234567"),
        Map.entry("childSeat", false),
        Map.entry("note", "Gọi trước 10 phút")
      )
    );
  }

  Map<String, Object> create(MockHttpSession session) throws Exception {
    return map(
      mvc
        .perform(
          post("/api/transfers")
            .session(session)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body(request()))
        )
        .andExpect(status().isCreated())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
  }

  @Test
  void assignmentMasksIdentityAndLifecycleNeedsNoPickupCode() throws Exception {
    var customer = user();
    var drive = driver();
    var created = create(customer);
    long id = ((Number) created.get("id")).longValue();
    assertFalse(created.containsKey("pickupCode"));
    var open = list(
      mvc
        .perform(get("/api/driver/available").session(drive))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString()
    )
      .stream()
      .filter(x -> ((Number) x.get("id")).longValue() == id)
      .findFirst()
      .orElseThrow();
    assertFalse(open.containsKey("pickupAddress"));
    assertFalse(open.containsKey("contactPhone"));
    mvc
      .perform(
        post("/api/driver/jobs/" + id + "/accept")
          .session(drive)
          .with(csrf())
      )
      .andExpect(status().isOk());
    var trip = list(
      mvc
        .perform(get("/api/transfers").session(customer))
        .andReturn()
        .getResponse()
        .getContentAsString()
    )
      .stream()
      .filter(x -> ((Number) x.get("id")).longValue() == id)
      .findFirst()
      .orElseThrow();
    var info = (Map<?, ?>) trip.get("driver");
    assertEquals("123***89", info.get("citizenIdMasked"));
    assertFalse(info.containsKey("citizenId"));
    assertFalse(info.containsKey("licensePhoto"));
    mvc
      .perform(
        put("/api/driver/jobs/" + id + "/status")
          .session(drive)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"status\":\"COMPLETED\"}")
      )
      .andExpect(status().isConflict());
    for (String next : List.of("EN_ROUTE", "ARRIVED"))
      mvc
        .perform(
          put("/api/driver/jobs/" + id + "/status")
            .session(drive)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body(Map.of("status", next)))
        )
        .andExpect(status().isOk());
    mvc
      .perform(
        put("/api/driver/jobs/" + id + "/status")
          .session(drive)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(Map.of("status", "IN_PROGRESS")))
      )
      .andExpect(status().isOk());
    mvc
      .perform(
        put("/api/driver/jobs/" + id + "/status")
          .session(drive)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"status\":\"COMPLETED\"}")
      )
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/notifications").session(customer))
      .andExpect(status().isOk())
      .andExpect(
        jsonPath("$[?(@.title == 'Đăng ký xe đưa đón thành công')]").exists()
      );
  }

  @Test
  void adminSeesDocumentsAndReviewFeedbackReturnsToApplicant()
    throws Exception {
    MockHttpSession a = admin();
    MockHttpSession pending = login(
      "pending.driver@aerova.demo",
      "DriverDemo123!"
    );
    long id = jdbc.queryForObject(
      "SELECT id FROM app_users WHERE email='pending.driver@aerova.demo'",
      Long.class
    );
    mvc
      .perform(get("/api/admin/drivers").session(user()))
      .andExpect(status().isForbidden());
    String all = mvc
      .perform(get("/api/admin/drivers").session(a))
      .andExpect(status().isOk())
      .andReturn()
      .getResponse()
      .getContentAsString();
    var profile = list(all)
      .stream()
      .filter(p -> ((Number) p.get("userId")).longValue() == id)
      .findFirst()
      .orElseThrow();
    assertEquals("098765432189", profile.get("citizenId"));
    assertTrue(
      ((String) profile.get("citizenFront")).startsWith("data:image/png")
    );
    mvc
      .perform(
        put("/api/admin/drivers/" + id + "/review")
          .session(a)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(
            "{\"version\":0,\"status\":\"NEEDS_INFO\",\"reason\":\"Ảnh bằng lái cần chụp rõ hơn.\"}"
          )
      )
      .andExpect(status().isOk());
    mvc
      .perform(get("/api/driver/profile").session(pending))
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("NEEDS_INFO"))
      .andExpect(jsonPath("$.reason").value("Ảnh bằng lái cần chụp rõ hơn."));
  }

  @Test
  void serverValidatesBookingOwnershipCancellationAndPrice() throws Exception {
    MockHttpSession customer = user();
    MockHttpSession outsider = other();
    var invalid = request();
    invalid.put(
      "pickupDate",
      LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"))
        .minusDays(1)
        .toString()
    );
    mvc
      .perform(
        post("/api/transfers")
          .session(customer)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(invalid))
      )
      .andExpect(status().isBadRequest());
    var created = create(customer);
    long id = ((Number) created.get("id")).longValue();
    assertEquals(613000, ((Number) created.get("price")).longValue());
    mvc
      .perform(
        put("/api/transfers/" + id + "/cancel")
          .session(outsider)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"reason\":\"Không còn nhu cầu.\"}")
      )
      .andExpect(status().isNotFound());
    mvc
      .perform(
        put("/api/transfers/" + id + "/cancel")
          .session(customer)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content("{\"reason\":\"Thay đổi lịch bay.\"}")
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.status").value("CANCELLED"));
  }

  long uid(String email) {
    return jdbc.queryForObject(
      "SELECT id FROM app_users WHERE email=?",
      Long.class,
      email
    );
  }

  long tripId(Map<String, Object> trip) {
    return ((Number) trip.get("id")).longValue();
  }

  @Test
  void privateFieldsAndPickupCodeNeverReachUnassignedDriversOrOtherCustomers()
    throws Exception {
    var u = user();
    var d = driver();
    var trip = create(u);
    long id = tripId(trip);
    var open = list(
      mvc
        .perform(get("/api/driver/available").session(d))
        .andReturn()
        .getResponse()
        .getContentAsString()
    )
      .stream()
      .filter(t -> tripId(t) == id)
      .findFirst()
      .orElseThrow();
    for (String key : List.of(
      "customerId",
      "contactPhone",
      "contactName",
      "note",
      "pickupAddress",
      "pickupCode",
      "cancelReason"
    ))
      assertFalse(open.containsKey(key), key);
    mvc
      .perform(get("/api/transfers/" + id).session(other()))
      .andExpect(status().isNotFound());
    var accepted = map(
      mvc
        .perform(
          post("/api/driver/jobs/" + id + "/accept")
            .session(d)
            .with(csrf())
        )
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
    assertFalse(accepted.containsKey("pickupCode"));
    var driver = (Map<?, ?>) accepted.get("driver");
    for (String key : List.of(
      "citizenId",
      "citizenFront",
      "citizenBack",
      "licenseNumber",
      "licensePhoto",
      "registrationPhoto",
      "email",
      "address",
      "reason",
      "dateOfBirth"
    ))
      assertFalse(driver.containsKey(key), key);
    var adminTrip = transfers
      .adminTrips()
      .stream()
      .filter(t -> tripId(t) == id)
      .findFirst()
      .orElseThrow();
    assertFalse(adminTrip.containsKey("pickupCode"));
    String encrypted = jdbc.queryForObject(
      "SELECT encrypted_payload FROM driver_profiles WHERE user_id=?",
      String.class,
      uid("driver@aerova.demo")
    );
    assertFalse(encrypted.contains("123456789089"));
    assertFalse(encrypted.contains("image/png"));
  }

  private int concurrentAccept(
    long driver,
    long trip,
    java.util.concurrent.CountDownLatch start
  ) {
    try {
      start.await();
      transfers.accept(driver, trip);
      return 200;
    } catch (org.springframework.web.server.ResponseStatusException e) {
      return e.getStatusCode().value();
    } catch (Exception e) {
      throw new RuntimeException(e);
    }
  }

  @Test
  void concurrentAcceptOnlyAssignsOneDriverAndReservesDriverSchedule()
    throws Exception {
    long first = tripId(create(user())),
      an = uid("driver@aerova.demo"),
      binh = uid("driver2@aerova.demo");
    var pool = java.util.concurrent.Executors.newFixedThreadPool(2);
    try {
      var start = new java.util.concurrent.CountDownLatch(1);
      var a = pool.submit(() -> concurrentAccept(an, first, start));
      var b = pool.submit(() -> concurrentAccept(binh, first, start));
      start.countDown();
      var results = new ArrayList<>(
        List.of(
          a.get(10, java.util.concurrent.TimeUnit.SECONDS),
          b.get(10, java.util.concurrent.TimeUnit.SECONDS)
        )
      );
      Collections.sort(results);
      assertEquals(List.of(200, 409), results);
      jdbc.update(
        "UPDATE transfer_requests SET status='CANCELLED' WHERE id=?",
        first
      );
      long second = tripId(create(user())),
        third = tripId(create(other()));
      var go = new java.util.concurrent.CountDownLatch(1);
      var x = pool.submit(() -> concurrentAccept(an, second, go));
      var y = pool.submit(() -> concurrentAccept(an, third, go));
      go.countDown();
      var schedule = new ArrayList<>(
        List.of(
          x.get(10, java.util.concurrent.TimeUnit.SECONDS),
          y.get(10, java.util.concurrent.TimeUnit.SECONDS)
        )
      );
      Collections.sort(schedule);
      assertEquals(List.of(200, 409), schedule);
    } finally {
      pool.shutdownNow();
    }
  }

  @Test
  void blockedDriverCannotServeAndAdminCanReopenWithoutCode() throws Exception {
    long an = uid("driver@aerova.demo"),
      admin = uid("admin@aerova.demo");
    var customer = user();
    var trip = create(customer);
    long id = tripId(trip);
    transfers.accept(an, id);
    transfers.review(
      admin,
      an,
      new com.airline.dto.transfer.TransferDtos.ReviewRequest(
        "SUSPENDED",
        "Cần xác minh xe trước khi hoạt động",
        1,
        false
      )
    );
    var blocked = assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        transfers.updateStatus(
          an,
          id,
          new com.airline.dto.transfer.TransferDtos.StatusRequest(
            "EN_ROUTE",
            ""
          )
        )
    );
    assertEquals(403, blocked.getStatusCode().value());
    assertEquals(
      true,
      transfers.customerTrip(uid("user@aerova.demo"), id).get("needsAttention")
    );
    var resolved = transfers.resolve(
      id,
      new com.airline.dto.transfer.TransferDtos.ResolveRequest(
        "REOPEN",
        "Đã gọi khách và yêu cầu xe thay thế",
        1
      )
    );
    assertEquals("WAITING_DRIVER", resolved.get("status"));
    assertNull(resolved.get("driverId"));
    assertFalse(resolved.containsKey("pickupCode"));
    assertFalse(
      transfers
        .customerTrip(uid("user@aerova.demo"), id)
        .containsKey("pickupCode")
    );
    assertEquals(0, transfers.available(an).size());
    long pending = uid("pending.driver@aerova.demo");
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        transfers.ready(
          pending,
          new com.airline.dto.transfer.TransferDtos.ReadyRequest(true)
        )
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        transfers.review(
          admin,
          pending,
          new com.airline.dto.transfer.TransferDtos.ReviewRequest(
            "APPROVED",
            "",
            0,
            false
          )
        )
    );
    transfers.review(
      admin,
      pending,
      new com.airline.dto.transfer.TransferDtos.ReviewRequest(
        "APPROVED",
        "Đã xác nhận qua điện thoại",
        0,
        true
      )
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        transfers.review(
          admin,
          pending,
          new com.airline.dto.transfer.TransferDtos.ReviewRequest(
            "REJECTED",
            "Phiên duyệt đã cũ",
            0,
            false
          )
        )
    );
  }

  @Test
  void boardingIgnoresLegacyCodeLockAndDriverCannotEditAssignedVehicle()
    throws Exception {
    long an = uid("driver@aerova.demo");
    var trip = create(user());
    long id = tripId(trip);
    transfers.accept(an, id);
    var app = json.convertValue(
      transfers.profile(an, true),
      com.airline.dto.transfer.TransferDtos.DriverApplication.class
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> transfers.apply(an, app)
    );
    transfers.updateStatus(
      an,
      id,
      new com.airline.dto.transfer.TransferDtos.StatusRequest("EN_ROUTE", "")
    );
    transfers.updateStatus(
      an,
      id,
      new com.airline.dto.transfer.TransferDtos.StatusRequest("ARRIVED", "")
    );
    jdbc.update(
      "UPDATE transfer_requests SET code_attempts=5,code_locked_until=? WHERE id=?",
      java.time.OffsetDateTime.now().plusMinutes(15),
      id
    );
    assertEquals(
      "IN_PROGRESS",
      transfers
        .updateStatus(an, id, new TransferDtos.StatusRequest("IN_PROGRESS", ""))
        .get("status")
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        transfers.updateStatus(
          an,
          id,
          new TransferDtos.StatusRequest("IN_PROGRESS", "")
        )
    );
  }

  @Test
  void priceVersionsAndBookingEditsProtectExistingOrders() throws Exception {
    var u = user();
    var trip = create(u);
    long id = tripId(trip),
      userId = uid("user@aerova.demo");
    var edit = request();
    edit.put("pickupTime", "10:30");
    var dto = json.convertValue(
      edit,
      com.airline.dto.transfer.TransferDtos.TransferCreate.class
    );
    assertEquals(
      "10:30:00",
      transfers.edit(userId, id, 0, dto).get("pickupTime")
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> transfers.edit(userId, id, 0, dto)
    );
    var rates = transfers.rates();
    rates.put("mpvPerKm", 21000);
    transfers.updateRates(
      json.convertValue(
        rates,
        com.airline.dto.transfer.TransferDtos.RatesRequest.class
      )
    );
    try {
      assertEquals(613000L, transfers.customerTrip(userId, id).get("price"));
      var stale = assertThrows(
        org.springframework.web.server.ResponseStatusException.class,
        () -> transfers.create(userId, dto)
      );
      assertEquals(409, stale.getStatusCode().value());
    } finally {
      jdbc.update(
        "UPDATE transfer_rates SET mpv_per_km=18000,version=0 WHERE id=1"
      );
    }
  }

  @Test
  void queueAndAcceptEnforceBaggageExpiryAndPickupTime() throws Exception {
    long an = uid("driver@aerova.demo"),
      u = uid("user@aerova.demo");
    var r = request();
    r.put("largeLuggage", 7);
    long bag = tripId(
      transfers.create(
        u,
        json.convertValue(
          r,
          com.airline.dto.transfer.TransferDtos.TransferCreate.class
        )
      )
    );
    assertFalse(
      transfers
        .available(an)
        .stream()
        .anyMatch(t -> tripId(t) == bag)
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> transfers.accept(an, bag)
    );
    long past = tripId(create(user()));
    jdbc.update(
      "UPDATE transfer_requests SET pickup_date=? WHERE id=?",
      LocalDate.now().minusDays(1),
      past
    );
    assertFalse(
      transfers
        .available(an)
        .stream()
        .anyMatch(t -> tripId(t) == past)
    );
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> transfers.accept(an, past)
    );
    var profile = transfers.profile(an, true);
    profile.put("licenseExpiry", LocalDate.now().minusDays(1).toString());
    jdbc.update(
      "UPDATE driver_profiles SET encrypted_payload=? WHERE user_id=?",
      crypto.encrypt(body(profile)),
      an
    );
    assertTrue(transfers.available(an).isEmpty());
    assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () ->
        transfers.ready(
          an,
          new com.airline.dto.transfer.TransferDtos.ReadyRequest(true)
        )
    );
  }

  @Test
  void routesRejectOtherRegionsAndIgnoreClientSuppliedDistanceOrPrice()
    throws Exception {
    var u = user();
    for (var entry : Map.of(
      "pickupRegion",
      "SGN",
      "routeId",
      "SGN_QUAN_1"
    ).entrySet()) {
      var bad = request();
      bad.put(entry.getKey(), entry.getValue());
      mvc
        .perform(
          post("/api/transfers")
            .session(u)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body(bad))
        )
        .andExpect(status().isBadRequest());
    }
    var missing = request();
    missing.remove("routeId");
    mvc
      .perform(
        post("/api/transfers")
          .session(u)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(missing))
      )
      .andExpect(status().isBadRequest());
    var forged = request();
    forged.put("distanceKm", 1);
    forged.put("price", 1);
    forged.put("childSeat", true);
    forged.put("largeLuggage", 5);
    var saved = map(
      mvc
        .perform(
          post("/api/transfers")
            .session(u)
            .with(csrf())
            .contentType(MediaType.APPLICATION_JSON)
            .content(body(forged))
        )
        .andExpect(status().isCreated())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
    assertEquals(763000L, ((Number) saved.get("price")).longValue());
    assertEquals(28.5, ((Number) saved.get("distanceKm")).doubleValue());
    var fare = (Map<?, ?>) saved.get("fare");
    assertEquals(513000, ((Number) fare.get("distanceFare")).intValue());
    assertEquals(18000, ((Number) fare.get("perKm")).intValue());
  }

  @Test
  void hanoiDriverCannotSeeOrAcceptOtherRegionsInEitherDirection()
    throws Exception {
    long driver = uid("driver@aerova.demo"),
      customer = uid("user@aerova.demo");
    for (String direction : List.of("TO_AIRPORT", "FROM_AIRPORT")) {
      var r = request();
      r.put("airport", "DAD");
      r.put("pickupRegion", "DAD");
      r.put("routeId", "DAD_HAI_CHAU");
      r.put("direction", direction);
      r.put(
        "pickupAddress",
        direction.equals("TO_AIRPORT")
          ? "25 Bạch Đằng, Hải Châu, Đà Nẵng"
          : "Nhà ga Đà Nẵng"
      );
      r.put(
        "dropoffAddress",
        direction.equals("TO_AIRPORT")
          ? "Nhà ga Đà Nẵng"
          : "25 Bạch Đằng, Hải Châu, Đà Nẵng"
      );
      var t = transfers.create(
        customer,
        json.convertValue(r, TransferDtos.TransferCreate.class)
      );
      long id = tripId(t);
      assertFalse(
        transfers
          .available(driver)
          .stream()
          .anyMatch(x -> tripId(x) == id)
      );
      var e = assertThrows(
        org.springframework.web.server.ResponseStatusException.class,
        () -> transfers.accept(driver, id)
      );
      assertEquals(409, e.getStatusCode().value());
      assertNull(transfers.customerTrip(customer, id).get("driverId"));
    }
  }

  @Test
  void changingDriverRegionRequiresReapprovalAndChangesQueue()
    throws Exception {
    long driver = uid("driver2@aerova.demo"),
      admin = uid("admin@aerova.demo");
    // Isolate region re-registration from the active-trip restriction covered above.
    jdbc.update(
      "UPDATE transfer_requests SET status='COMPLETED' WHERE driver_id=?",
      driver
    );
    var profile = transfers.profile(driver, true);
    profile.put("serviceArea", "DAD");
    var updated = transfers.apply(
      driver,
      json.convertValue(profile, TransferDtos.DriverApplication.class)
    );
    assertEquals("PENDING", updated.get("status"));
    assertEquals(false, updated.get("ready"));
    assertTrue(transfers.available(driver).isEmpty());
    transfers.review(
      admin,
      driver,
      new TransferDtos.ReviewRequest(
        "APPROVED",
        "Đã xác nhận vùng mới qua điện thoại",
        ((Number) updated.get("version")).intValue(),
        true
      )
    );
    transfers.ready(driver, new TransferDtos.ReadyRequest(true));
    var r = request();
    r.put("airport", "DAD");
    r.put("pickupRegion", "DAD");
    r.put("routeId", "DAD_HAI_CHAU");
    r.put("pickupAddress", "25 Bạch Đằng, Hải Châu, Đà Nẵng");
    r.put("dropoffAddress", "Nhà ga Đà Nẵng");
    long id = tripId(
      transfers.create(
        uid("user@aerova.demo"),
        json.convertValue(r, TransferDtos.TransferCreate.class)
      )
    );
    assertTrue(
      transfers
        .available(driver)
        .stream()
        .anyMatch(x -> tripId(x) == id)
    );
    assertEquals("ACCEPTED", transfers.accept(driver, id).get("status"));
    assertTrue(
      transfers
        .available(driver)
        .stream()
        .allMatch(x -> "DAD".equals(x.get("pickupRegion")))
    );
  }

  @Test
  void paymentUsesFrozenKmFareAfterRateChangeAndOnlyChargesOnce()
    throws Exception {
    var session = user();
    var created = create(session);
    long id = tripId(created),
      driver = uid("driver@aerova.demo");
    transfers.accept(driver, id);
    var pay = Map.of(
      "type",
      "TRANSFER",
      "targetId",
      id,
      "method",
      "DEMO_BANK",
      "outcome",
      "SUCCESS"
    );
    mvc
      .perform(
        post("/api/payments/demo")
          .session(session)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(pay))
      )
      .andExpect(status().isConflict());
    for (String next : List.of(
      "EN_ROUTE",
      "ARRIVED",
      "IN_PROGRESS",
      "COMPLETED"
    ))
      transfers.updateStatus(
        driver,
        id,
        new TransferDtos.StatusRequest(next, "")
      );
    var rates = transfers.rates();
    rates.put("mpvPerKm", 25000);
    transfers.updateRates(
      json.convertValue(rates, TransferDtos.RatesRequest.class)
    );
    for (int i = 0; i < 2; i++) mvc
      .perform(
        post("/api/payments/demo")
          .session(session)
          .with(csrf())
          .contentType(MediaType.APPLICATION_JSON)
          .content(body(pay))
      )
      .andExpect(status().isOk())
      .andExpect(jsonPath("$.amount").value(613000));
    assertEquals(
      1,
      jdbc.queryForObject(
        "SELECT COUNT(*) FROM payments WHERE transfer_id=?",
        Integer.class,
        id
      )
    );
    assertEquals(
      18000,
      (
        (Number) (
          (Map<?, ?>) transfers
            .customerTrip(uid("user@aerova.demo"), id)
            .get("fare")
        ).get("perKm")
      ).intValue()
    );
  }

  @Test
  void oldOrdersRemainReadableAndPriceIsNotRecomputed() throws Exception {
    var t = create(user());
    long id = tripId(t);
    jdbc.update(
      "UPDATE transfer_requests SET pickup_region=NULL,route_id=NULL,distance_km=NULL,fare_snapshot=NULL,price=700000 WHERE id=?",
      id
    );
    var old = transfers.customerTrip(uid("user@aerova.demo"), id);
    assertEquals(700000L, old.get("price"));
    assertNull(old.get("distanceKm"));
    assertNull(old.get("fare"));
    assertEquals("HAN", old.get("pickupRegion"));
    assertEquals(
      "ACCEPTED",
      transfers.accept(uid("driver@aerova.demo"), id).get("status")
    );
  }

  @Test
  void sameRegionWrongVehicleIsVisibleWithReasonButCannotBeAccepted()
    throws Exception {
    long driver = uid("driver@aerova.demo"),
      customer = uid("user@aerova.demo");
    var req = request();
    req.put("vehicleType", "SEDAN");
    var trip = transfers.create(
      customer,
      json.convertValue(req, TransferDtos.TransferCreate.class)
    );
    long id = tripId(trip);
    var data = map(
      mvc
        .perform(get("/api/driver/opportunities").session(driver()))
        .andExpect(status().isOk())
        .andReturn()
        .getResponse()
        .getContentAsString()
    );
    var blocked = (List<Map<String, Object>>) data.get("unavailable");
    var item = blocked
      .stream()
      .filter(t -> tripId(t) == id)
      .findFirst()
      .orElseThrow();
    assertEquals(false, item.get("canAccept"));
    assertTrue(item.get("unavailableReasons").toString().contains("SEDAN"));
    assertTrue(item.get("unavailableReasons").toString().contains("MPV"));
    for (String key : List.of(
      "contactPhone",
      "contactName",
      "pickupAddress",
      "dropoffAddress",
      "customerId",
      "note",
      "driver"
    ))
      assertFalse(item.containsKey(key), key);
    assertFalse(
      transfers
        .available(driver)
        .stream()
        .anyMatch(t -> tripId(t) == id)
    );
    var ex = assertThrows(
      org.springframework.web.server.ResponseStatusException.class,
      () -> transfers.accept(driver, id)
    );
    assertEquals(409, ex.getStatusCode().value());
    assertTrue(ex.getReason().contains("SEDAN"));
    req.put("vehicleType", "MPV");
    transfers.edit(
      customer,
      id,
      0,
      json.convertValue(req, TransferDtos.TransferCreate.class)
    );
    assertTrue(
      transfers
        .available(driver)
        .stream()
        .anyMatch(t -> tripId(t) == id)
    );
    assertEquals("ACCEPTED", transfers.accept(driver, id).get("status"));
  }

  @Test
  void queueExplainsPauseAndScheduleConflictWithoutExposingOtherRegions()
    throws Exception {
    long driver = uid("driver@aerova.demo"),
      customer = uid("user@aerova.demo");
    var req = request();
    var target = transfers
      .driverTrips(driver)
      .stream()
      .filter(t -> "ACCEPTED".equals(t.get("status")))
      .findFirst()
      .orElseThrow();
    req.put("pickupDate", target.get("pickupDate"));
    req.put("pickupTime", target.get("pickupTime"));
    long id = tripId(
      transfers.create(
        customer,
        json.convertValue(req, TransferDtos.TransferCreate.class)
      )
    );
    var blocked = (List<Map<String, Object>>) transfers
      .opportunities(driver)
      .get("unavailable");
    assertTrue(
      blocked
        .stream()
        .filter(t -> tripId(t) == id)
        .findFirst()
        .orElseThrow()
        .get("unavailableReasons")
        .toString()
        .contains("Trùng lịch")
    );
    transfers.ready(driver, new TransferDtos.ReadyRequest(false));
    var paused = transfers.opportunities(driver);
    assertTrue(paused.get("message").toString().contains("tạm nghỉ"));
    assertTrue(((List<?>) paused.get("available")).isEmpty());
    for (var t : (List<Map<String, Object>>) paused.get("unavailable")) {
      assertEquals("HAN", t.get("pickupRegion"));
      assertTrue(t.get("unavailableReasons").toString().contains("tạm nghỉ"));
    }
    var hidden = transfers.opportunities(uid("pending.driver@aerova.demo"));
    assertTrue(((List<?>) hidden.get("available")).isEmpty());
    assertTrue(((List<?>) hidden.get("unavailable")).isEmpty());
    assertFalse(hidden.get("message").toString().isBlank());
  }
}
