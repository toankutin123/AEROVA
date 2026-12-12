package com.airline.account;

import static org.junit.jupiter.api.Assertions.*;

import com.airline.dto.holidays.HolidayOrderDtos.HolidayReview;
import com.airline.service.account.TravelHistoryService;
import com.airline.service.ai.*;
import com.airline.dto.ai.AiDtos.*;
import com.airline.service.holidays.HolidayReviewService;
import com.airline.service.holidays.HolidayService;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:travel-history-test;DB_CLOSE_DELAY=-1", "app.demo-payments=false", "app.booking-expiry.enabled=false"})
@Transactional
class TravelHistoryTest {
  @Autowired JdbcTemplate db;
  @Autowired TravelHistoryService history;
  @Autowired HolidayReviewService reviews;
  @Autowired HolidayService holidays;
  @Autowired AiTravelContextService aiContext;
  @Autowired AiMemoryService memory;
  @Autowired PreferenceService preferences;
  private final long user = 910001L, other = 910002L;
  private final long pastHoliday = 910001L, futureHoliday = 910002L, refundedHoliday = 910003L;

  @BeforeEach void fixtures() {
    db.update("INSERT INTO app_users(id,display_name,email,password_hash) VALUES(910001,'Khách A','travel-a@test.local','x')");
    db.update("INSERT INTO app_users(id,display_name,email,password_hash) VALUES(910002,'Khách B','travel-b@test.local','x')");
    db.update("INSERT INTO holiday_packages(id,payload,enabled) VALUES('travel-test','{}',TRUE)");
    var departed = OffsetDateTime.now().minusDays(12);
    db.update("INSERT INTO flights(id,code,origin,destination,departure,arrival,price,seats) VALUES(910001,'TRV1','HAN','DAD',?,?,1000,10)", departed, departed.plusHours(2));
    db.update("INSERT INTO flight_bookings(id,user_id,flight_id,passengers,total,status,request_key) VALUES(910001,910001,910001,1,1000,'CONFIRMED','travel-test')");
    db.update("INSERT INTO payments(id,user_id,booking_id,amount,method,status,reference) VALUES(910001,910001,910001,1000,'DEMO_BANK','SUCCEEDED','TRV-PAY')");
    db.update("INSERT INTO payment_refunds(payment_id,amount,fee,reference) VALUES(910001,200,0,'TRV-REFUND')");
    holiday(pastHoliday, "CONFIRMED", LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusDays(8), 2000, false);
    holiday(futureHoliday, "CONFIRMED", LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).plusDays(8), 3000, false);
    holiday(refundedHoliday, "REFUNDED", LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")).minusDays(20), 4000, true);
  }

  void holiday(long id, String status, LocalDate departure, int amount, boolean refunded) {
    String snapshot = "{\"title\":\"Kỳ nghỉ Đà Nẵng\",\"airport\":\"DAD\",\"image\":\"/holidays/danang.jpg\",\"config\":{\"origin\":\"HAN\",\"adults\":2},\"returnDate\":\"" + departure.plusDays(3) + "\"}";
    db.update("INSERT INTO holiday_orders(id,user_id,request_key,request_payload,package_id,snapshot,total,status,contact_name,contact_email,contact_phone,departure_date,expires_at) VALUES(?,910001,?,'{}','travel-test',?,?,?,'Khách A','travel-a@test.local','0901234567',?,?)",
      id, "trip-"+id, snapshot, amount, status, departure, OffsetDateTime.now().plusDays(30));
    db.update("INSERT INTO holiday_payments(holiday_order_id,user_id,amount,method,reference,refunded_at) VALUES(?,910001,?,'DEMO_BANK',?,?)",
      id, amount, "HOL-"+id, refunded ? OffsetDateTime.now() : null);
  }

  @Test void aiHistoryRequiresSeparateOptInAndOnlyExposesOwnAggregateData() {
    assertEquals(false,aiContext.snapshot(user).get("enabled"));
    memory.configure(user,new MemorySettings(true,0,true));
    var safe=aiContext.snapshot(user);
    assertEquals(true,safe.get("enabled"));
    var summary=(Map<?,?>)safe.get("summary");
    assertEquals(5800L,summary.get("totalSpend"));
    assertEquals(1,summary.get("completedFlights"));assertEquals(1,summary.get("completedHolidays"));
    assertEquals(List.of(Map.of("destination","DAD","trips",1)),safe.get("holidayDestinations"));
    String serialized=safe.toString();
    for(String privateValue:List.of("travel-a@test.local","0901234567","Khách A","TRV-PAY","contact","snapshot","pnr","bookingId"))
      assertFalse(serialized.contains(privateValue),privateValue);
    memory.configure(other,new MemorySettings(true,0,true));
    var otherSummary=(Map<?,?>)aiContext.snapshot(other).get("summary");assertEquals(0L,otherSummary.get("totalSpend"));
    assertTrue(((List<?>)aiContext.snapshot(other).get("routes")).isEmpty());
  }

  @Test void historyConsentIsIndependentOfNotesAndMasterPersonalizationStillGatesIt() {
    memory.configure(user,new MemorySettings(true,0,true));
    memory.configure(user,new MemorySettings(false,1)); // client cũ không gửi historyEnabled phải giữ lựa chọn.
    assertEquals(true,memory.settings(user).historyEnabled());assertEquals(true,aiContext.snapshot(user).get("enabled"));
    preferences.reset(user);assertEquals(false,aiContext.snapshot(user).get("enabled"));
    assertFalse(aiContext.snapshot(user).containsKey("summary"));
    memory.configure(user,new MemorySettings(false,2,false));assertEquals(false,memory.settings(user).historyEnabled());
    assertThrows(ResponseStatusException.class,()->memory.configure(user,new MemorySettings(true,2,true)));
  }

  @Test void unpaidOrFullyRefundedTripsDoNotCreatePersonalFlightTrends() {
    memory.configure(user,new MemorySettings(true,0,true));
    db.update("INSERT INTO flight_bookings(user_id,flight_id,passengers,total,status,request_key) VALUES(910001,910001,1,1000,'CONFIRMED','unpaid-context')");
    assertEquals(1,((Map<?,?>)aiContext.snapshot(user).get("summary")).get("completedFlights"));
    db.update("UPDATE payment_refunds SET amount=1000 WHERE payment_id=910001");
    var safe=aiContext.snapshot(user);assertEquals(0,((Map<?,?>)safe.get("summary")).get("completedFlights"));
    assertTrue(((List<?>)safe.get("routes")).isEmpty());assertEquals(0L,((Map<?,?>)safe.get("summary")).get("flightSpend"));
  }

  @SuppressWarnings("unchecked")
  @Test void ownerSeesNetSpendCompletedJourneysAndPersonalRoutes() {
    var mine = history.journeys(user);
    var summary = (Map<String,Object>)mine.get("summary");
    assertEquals(800L, ((Number)summary.get("flightSpend")).longValue());
    assertEquals(5000L, ((Number)summary.get("holidaySpend")).longValue());
    assertEquals(5800L, ((Number)summary.get("totalSpend")).longValue());
    assertEquals(1, summary.get("completedFlights"));
    assertEquals(1, summary.get("completedHolidays"));
    assertEquals(1, summary.get("reviewableHolidays"));
    var routes = (List<Map<String,Object>>)mine.get("routes");
    assertEquals("HAN", routes.get(0).get("origin"));
    assertEquals("DAD", routes.get(0).get("destination"));
    assertTrue(((List<?>)history.journeys(other).get("flights")).isEmpty());
    assertEquals(0L, ((Number)((Map<String,Object>)history.journeys(other).get("summary")).get("totalSpend")).longValue());
  }

  @SuppressWarnings("unchecked")
  @Test void holidayReviewRequiresOwnershipCompletedStayAndSingleSubmission() {
    assertTrue((Boolean)reviews.reviewFor(user,pastHoliday).get("eligible"));
    assertFalse((Boolean)reviews.reviewFor(user,futureHoliday).get("eligible"));
    assertFalse((Boolean)reviews.reviewFor(user,refundedHoliday).get("eligible"));
    assertThrows(ResponseStatusException.class, () -> reviews.review(other,pastHoliday,new HolidayReview(5,5,"Tốt")));
    assertThrows(ResponseStatusException.class, () -> reviews.review(user,futureHoliday,new HolidayReview(5,5,"Tốt")));
    assertThrows(ResponseStatusException.class, () -> reviews.review(user,refundedHoliday,new HolidayReview(5,5,"Tốt")));
    reviews.review(user,pastHoliday,new HolidayReview(4,5,"Phòng sạch và hành trình đẹp."));
    assertEquals(4, reviews.reviewFor(user,pastHoliday).get("review") instanceof Map<?,?> r ? r.get("rating") : null);
    assertThrows(ResponseStatusException.class, () -> reviews.review(user,pastHoliday,new HolidayReview(5,5,"Lần hai")));
    var summary=(Map<String,Object>)history.journeys(user).get("summary");
    assertEquals(0, summary.get("reviewableHolidays"));
  }

  @SuppressWarnings("unchecked")
  @Test void catalogShowsOnlyCompletedPaidGuestsAndPublicAnonymousReviews() {
    var before = holidays.get("travel-test", false);
    var social = (Map<String,Object>) before.get("social");
    assertEquals(2, social.get("travelers"));
    assertEquals(0, social.get("reviewCount"));
    assertEquals(0, ((List<?>) holidays.publicReviews("travel-test")).size());
    reviews.review(user, pastHoliday, new HolidayReview(4, 5, "Biển đẹp, ở thoải mái."));
    var after = (Map<String,Object>) holidays.get("travel-test", false).get("social");
    assertEquals(2, after.get("travelers"));
    assertEquals(1, after.get("reviewCount"));
    assertEquals(4.0, after.get("rating"));
    var publicReview = holidays.publicReviews("travel-test").get(0);
    assertEquals("Biển đẹp, ở thoải mái.", publicReview.get("comment"));
    assertFalse(publicReview.containsKey("userId"));
    assertFalse(publicReview.containsKey("contactEmail"));
  }
}
