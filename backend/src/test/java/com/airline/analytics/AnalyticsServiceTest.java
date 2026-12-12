package com.airline.analytics;

import static org.junit.jupiter.api.Assertions.*;
import com.airline.service.analytics.AnalyticsService;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:analytics-test;DB_CLOSE_DELAY=-1", "app.booking-expiry.enabled=false"})
@Transactional
class AnalyticsServiceTest {
  @Autowired JdbcTemplate db;
  @Autowired AnalyticsService service;
  final LocalDate day = LocalDate.of(2026, 8, 1);
  final OffsetDateTime start = day.atStartOfDay(ZoneId.of("Asia/Ho_Chi_Minh")).toOffsetDateTime();

  @BeforeEach void fixtures() {
    db.update("INSERT INTO app_users(id,display_name,email,password_hash,created_at) VALUES(900001,'Test','analytics@test.local','unused',?)", start);
    db.update("INSERT INTO booking_orders(id,user_id,pnr,request_key,request_hash,status,total,expires_at,contact_name,contact_email,contact_phone,ticket_token,created_at) VALUES(900001,900001,'TESTPNR','roundtrip','hash','CONFIRMED',3000,?,'Test','analytics@test.local','0901234567','token',?)", start.plusDays(20), start);
    db.update("INSERT INTO flights(id,code,origin,destination,departure,arrival,price,seats) VALUES(900001,'TEST','HAN','ZZZ',?,?,1000,100)", start.plusHours(10), start.plusHours(12));
    leg(900001, 900001L, 1000, "CONFIRMED", start);
    leg(900002, 900001L, 2000, "CONFIRMED", start);
  }
  void leg(long id, Long order, long amount, String status, OffsetDateTime at) {
    db.update("INSERT INTO flight_bookings(id,user_id,flight_id,passengers,total,status,request_key,order_id,created_at) VALUES(?,900001,900001,1,?,?,?,?,?)", id, amount, status, "leg-"+id, order, at);
  }
  void pay(long id, long amount, String status, OffsetDateTime at) {
    db.update("INSERT INTO payments(id,user_id,booking_id,amount,method,status,reference,paid_at) VALUES(?,900001,?,?,'DEMO_BANK',?,?,?)", id, id, amount, status, "pay-"+id, at);
  }
  Map<String,Object> report(LocalDate from, LocalDate to) { return (Map<String,Object>)service.analytics(from,to); }
  long n(Map<String,Object> r,String key) { return ((Number)r.get(key)).longValue(); }

  @Test void roundtripCountsOnceAndOnlySucceededPaymentsCount() {
    pay(900001,1000,"SUCCEEDED",start);
    pay(900002,2000,"FAILED",start.plusHours(1));
    var r=report(day,day);
    assertEquals(1,n(r,"orders"));
    assertEquals(1000,n(r,"revenue"));
    assertEquals(1000,n(r,"flightRevenue"));
    var destinations=(List<Map<String,Object>>)r.get("destinations");
    assertEquals(1,n(destinations.get(0),"passengers"));
    assertEquals("HAN",destinations.get(0).get("origin"));
    assertEquals("ZZZ",destinations.get(0).get("destination"));
    var daily=(List<Map<String,Object>>)r.get("destinationDaily");
    assertEquals(1,n(daily.get(0),"passengers"));
    assertEquals("HAN",daily.get(0).get("origin"));
    assertEquals(1,n(((List<Map<String,Object>>)r.get("orderStatuses")).get(0),"orders"));
  }

  @Test void sameDestinationFromDifferentOriginsIsReportedAsTwoRoutes() {
    db.update("INSERT INTO flights(id,code,origin,destination,departure,arrival,price,seats) VALUES(900004,'TEST2','SGN','ZZZ',?,?,1000,100)",start.plusHours(13),start.plusHours(15));
    db.update("INSERT INTO flight_bookings(id,user_id,flight_id,passengers,total,status,request_key,order_id,created_at) VALUES(900004,900001,900004,2,2000,'CONFIRMED','leg-900004',900001,?)",start);
    pay(900001,1000,"SUCCEEDED",start);
    pay(900004,2000,"SUCCEEDED",start);
    var report=report(day,day);
    var routes=(List<Map<String,Object>>)report.get("destinations");
    assertEquals(2,routes.size());
    assertEquals("SGN",routes.get(0).get("origin"));
    assertEquals("ZZZ",routes.get(0).get("destination"));
    assertEquals(2,n(routes.get(0),"passengers"));
    assertEquals("HAN",routes.get(1).get("origin"));
    assertEquals(1,n(routes.get(1),"passengers"));
    assertEquals(2,((List<?>)report.get("destinationDaily")).size());
  }

  @Test void refundsBelongToRefundDayAndDailyServiceTotalsReconcile() {
    pay(900001,1000,"SUCCEEDED",start.minusSeconds(1));
    db.update("INSERT INTO payment_refunds(payment_id,amount,fee,reference,refunded_at) VALUES(900001,800,200,'refund-test',?)",start);
    var r=report(day,day);
    assertEquals(-800,n(r,"revenue"));
    assertEquals(0,n(r,"grossRevenue"));
    assertEquals(800,n(r,"refunds"));
    assertEquals(-800,n(r,"flightRevenue"));
    assertEquals(200,n(r,"allRevenue"));
    assertEquals(-800,n(((List<Map<String,Object>>)r.get("daily")).get(0),"revenue"));
    assertEquals(200,n(report(day.minusDays(1),day),"revenue"));
  }

  @Test void vietnamMidnightBoundariesAndEmptyPeriods() {
    pay(900001,1000,"SUCCEEDED",start.withOffsetSameInstant(ZoneOffset.UTC));
    pay(900002,2000,"SUCCEEDED",start.plusDays(1));
    assertEquals(1000,n(report(day,day),"revenue"));
    assertEquals(2000,n(report(day.plusDays(1),day.plusDays(1)),"revenue"));
    var empty=report(day.plusDays(2),day.plusDays(4));
    assertEquals(0,n(empty,"revenue"));
    assertEquals(0,n(empty,"orders"));
    assertEquals(3,((List<?>)empty.get("daily")).size());
    assertTrue(((List<?>)empty.get("destinations")).isEmpty());
  }

  @Test void legacyOrdersStillCountAndChangesAreReadFromDatabase() {
    assertEquals(1,n(report(day,day),"orders"));
    leg(900003,null,500,"PENDING_PAYMENT",start);
    assertEquals(2,n(report(day,day),"orders"));
    pay(900003,500,"SUCCEEDED",start);
    assertEquals(500,n(report(day,day),"revenue"));
    db.update("UPDATE payments SET amount=600 WHERE id=900003");
    assertEquals(600,n(report(day,day),"revenue"));
  }

  @Test void holidayRefundAndReceiptUseTheSameSuccessfulLedgerRule() {
    db.update("INSERT INTO holiday_orders(id,user_id,request_key,request_payload,package_id,snapshot,total,status,contact_name,contact_email,contact_phone,departure_date,expires_at,created_at) VALUES(900001,900001,'holiday','{}','danang','{}',5000,'REFUNDED','Test','analytics@test.local','0901234567',?,?,?)", day.plusDays(10),start.plusDays(10),start.minusDays(1));
    db.update("INSERT INTO holiday_payments(holiday_order_id,user_id,amount,method,reference,paid_at,refunded_at) VALUES(900001,900001,5000,'DEMO_BANK','holiday-pay',?,?)",start.minusDays(1),start);
    var r=report(day,day);
    assertEquals(-5000,n(r,"holidayRevenue"));
    assertEquals(5000,n(r,"holidayRefunds"));
    assertEquals(-5000,n(r,"revenue"));
    assertEquals(0,n(r,"allRevenue"));
    db.update("UPDATE holiday_payments SET status='FAILED' WHERE holiday_order_id=900001");
    assertEquals(0,n(report(day,day),"revenue"));
  }

  @Test void transferRefundIsNotSubtractedFromFlightRevenue() {
    db.update("INSERT INTO transfer_requests(id,customer_id,direction,airport,pickup_date,pickup_time,pickup_address,dropoff_address,passengers,vehicle_type,contact_name,contact_phone,price,status,pickup_code_hash,created_at,updated_at) VALUES(900001,900001,'TO_AIRPORT','HAN',?,'10:00','Home','Airport',1,'MPV','Test','0901234567',700,'COMPLETED','unused',?,?)",day,start,start);
    db.update("INSERT INTO payments(id,user_id,transfer_id,amount,method,status,reference,paid_at) VALUES(900003,900001,900001,700,'DEMO_BANK','SUCCEEDED','transfer-pay',?)",start);
    db.update("INSERT INTO payment_refunds(payment_id,amount,fee,reference,refunded_at) VALUES(900003,200,0,'transfer-refund',?)",start.plusHours(1));
    var r=report(day,day);
    assertEquals(500,n(r,"transferRevenue"));
    assertEquals(0,n(r,"flightRevenue"));
    assertEquals(500,n(r,"revenue"));
    assertEquals(1,n(r,"completedTransfers"));
    assertEquals(2,n(r,"orders"));
  }

  @Test void validatesRangeAndKeepsLeapDay() {
    assertThrows(ResponseStatusException.class,()->report(day,day.minusDays(1)));
    assertThrows(ResponseStatusException.class,()->report(day,day.plusDays(366)));
    assertEquals(366,((List<?>)report(LocalDate.of(2024,1,1),LocalDate.of(2024,12,31)).get("daily")).size());
  }

  @Test void monthlyTopUsesActualPaymentAndRefundDates() {
    pay(900001,1000,"SUCCEEDED",start.plusHours(2));
    pay(900002,2000,"FAILED",start.plusHours(3));
    var august=(Map<String,Object>)service.topCustomers(YearMonth.from(day));
    var customers=(List<Map<String,Object>>)august.get("customers");
    assertEquals(1,customers.size());
    assertEquals("analytics@test.local",customers.get(0).get("email"));
    assertEquals(1000,n(customers.get(0),"netSpend"));
    db.update("INSERT INTO payment_refunds(payment_id,amount,fee,reference,refunded_at) VALUES(900001,400,0,'monthly-refund',?)",start.plusMonths(1));
    assertEquals(1000,n(((List<Map<String,Object>>)((Map<String,Object>)service.topCustomers(YearMonth.from(day))).get("customers")).get(0),"netSpend"));
    assertTrue(((List<?>)((Map<String,Object>)service.topCustomers(YearMonth.from(day).plusMonths(1))).get("customers")).isEmpty());
    // AI chọn kỳ bất kỳ phải dùng chính ngày thanh toán/hoàn, không ép thành tháng hiện tại.
    var period=service.customersInPeriod(day,day.plusMonths(1));
    assertEquals(1,period.size());assertEquals(1000,n(period.get(0),"gross"));assertEquals(400,n(period.get(0),"refunds"));
    assertEquals(600,n(period.get(0),"netSpend"));assertEquals(1,n(period.get(0),"transactions"));assertFalse(period.get(0).containsKey("email"));
    assertTrue(service.customersInPeriod(day.plusMonths(1),day.plusMonths(1)).isEmpty());
    assertEquals(1000,n(service.customersInPeriod(day,day).get(0),"netSpend"));
    assertThrows(ResponseStatusException.class,()->service.customersInPeriod(day,day.minusDays(1)));
  }
}
