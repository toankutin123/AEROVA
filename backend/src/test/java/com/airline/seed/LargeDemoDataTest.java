package com.airline.seed;

import com.airline.config.seed.LargeDemoData;
import com.airline.dto.booking.BookingV2Dtos.*;
import com.airline.dto.holidays.HolidayDtos.*;
import com.airline.dto.holidays.HolidayOrderDtos.HolidayReview;
import com.airline.dto.ai.AiDtos.AdminChat;
import com.airline.service.booking.BookingV2Service;
import com.airline.service.holidays.*;
import com.airline.service.analytics.AnalyticsService;
import com.airline.service.security.DocumentCrypto;
import com.airline.service.transfer.TransferService;
import com.airline.service.review.DriverReviewAnalysis;
import com.airline.service.ai.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Transactional;

/** Nạp trọn file qua importer thật; kiểm tra nguồn cho AI và thao tác mới trên dữ liệu lớn. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:large-demo;DB_CLOSE_DELAY=-1","app.demo-payments=true","app.large-demo.enabled=false","app.booking-expiry.enabled=false","app.flight-watch.enabled=false"})
@Transactional
class LargeDemoDataTest {
  @Autowired LargeDemoData seed; @Autowired JdbcTemplate db; @Autowired ObjectMapper json;
  @Autowired PasswordEncoder passwords; @Autowired DocumentCrypto crypto; @Autowired BookingV2Service bookings;
  @Autowired HolidayService holidays; @Autowired HolidayReviewService holidayReviews;
  @Autowired HolidayOrderService holidayOrders; @Autowired AnalyticsService analytics;
  @Autowired TransferService transfers; @Autowired DriverReviewAnalysis driverAi; @Autowired AdminAiService adminAi;
  @MockitoBean OpenRouterClient provider;
  long count(String sql,Object... args){return db.queryForObject(sql,Long.class,args);}
  long user(String email){return db.queryForObject("SELECT id FROM app_users WHERE email=?",Long.class,email);}
  @SuppressWarnings("unchecked") Map<String,Object> map(Object o){return (Map<String,Object>)o;}
  @SuppressWarnings("unchecked") List<Map<String,Object>> list(Object o){return (List<Map<String,Object>>)o;}
  Map<String,Object> dataset() throws Exception {
    try(var in=new ClassPathResource("demo/aerova-vietnam-large.json").getInputStream()){return json.readValue(in,new TypeReference<>(){});}
  }
  @Test void disabledSeedLeavesExistingDatabaseAlone() throws Exception {
    long before=count("SELECT COUNT(*) FROM flights");seed.seed();assertEquals(before,count("SELECT COUNT(*) FROM flights"));
    assertEquals(0,count("SELECT COUNT(*) FROM app_settings WHERE setting_key=?",LargeDemoData.MARKER));
  }
  @Test void invalidTableIsRejectedBeforeAnyInsert() {
    assertThrows(IllegalArgumentException.class,()->seed.importDataset(Map.of("manifest",Map.of("dataset",LargeDemoData.MARKER,"synthetic",true,"anchorDate","2026-10-07"),"tables",Map.of("unsafe_table",List.of()))));
    assertEquals(0,count("SELECT COUNT(*) FROM app_users WHERE id>10000000"));
  }
  @Test void fullFileImportsOnceAndSupportsBookingReviewsMatchingAndAdminAi() throws Exception {
    when(provider.configured()).thenReturn(false);
    long existing=count("SELECT COUNT(*) FROM holiday_packages");seed.importDataset(dataset());
    assertEquals(88480,count("SELECT COUNT(*) FROM flights WHERE id>10000000"));
    assertEquals(42,count("SELECT COUNT(*) FROM holiday_packages WHERE id LIKE 'vn-%'"));
    assertEquals(418,count("SELECT COUNT(*) FROM app_users WHERE id>10000000"));
    assertEquals(18,count("SELECT COUNT(*) FROM driver_profiles WHERE user_id>10000000"));
    assertEquals(existing+42,count("SELECT COUNT(*) FROM holiday_packages"));
    seed.importDataset(dataset());assertEquals(88480,count("SELECT COUNT(*) FROM flights WHERE id>10000000"));
    long customer=user("bulk001@aerova.demo");
    assertTrue(passwords.matches("UserDemo123!",db.queryForObject("SELECT password_hash FROM app_users WHERE id=?",String.class,customer)));
    long low=user("driver.han.low@aerova.demo"),medium=user("driver.han.medium@aerova.demo"),high=user("driver.han.high@aerova.demo"),novice=user("driver.han.new@aerova.demo");
    String encrypted=db.queryForObject("SELECT encrypted_payload FROM driver_profiles WHERE user_id=?",String.class,low);
    assertFalse(encrypted.contains("citizenId"));assertTrue(crypto.decrypt(encrypted).contains("DEMO-LARGE"));
    assertTrue(driverAi.analyze(low).get("recommendation").toString().contains("xem xét"));
    assertTrue(driverAi.analyze(medium).get("recommendation").toString().contains("cải thiện"));
    assertTrue(driverAi.analyze(high).get("recommendation").toString().contains("khen ngợi"));
    assertEquals(2L,((Number)driverAi.analyze(novice).get("reviewCount")).longValue());
    assertEquals("Cần thêm đánh giá",driverAi.analyze(novice).get("recommendation"));
    var pkg=holidays.get("vn-hanoi-weekend",false);assertTrue(pkg.get("image").toString().endsWith(".jpg"));
    var social=map(pkg.get("social"));assertTrue(((Number)social.get("reviewCount")).intValue()>0);assertTrue(((Number)social.get("travelers")).intValue()>0);
    assertFalse(holidays.publicReviews("vn-hanoi-weekend").isEmpty());
    long order=db.queryForObject("SELECT id FROM booking_orders WHERE pnr='LG00003375'",Long.class);
    var detail=bookings.detail(customer,order);assertFalse(list(detail.get("legs")).isEmpty());assertFalse(list(list(detail.get("legs")).get(0).get("tickets")).isEmpty());
    // Đơn lịch sử của tài khoản kiểm thử chưa đánh giá, để người dùng có thể thử viết nhận xét.
    long holiday=db.queryForObject("SELECT MIN(id) FROM holiday_orders WHERE user_id=? AND status='CONFIRMED' AND departure_date<'2026-09-01'",Long.class,customer);
    assertEquals(true,holidayReviews.reviewFor(customer,holiday).get("eligible"));holidayReviews.review(customer,holiday,new HolidayReview(5,4,"Đánh giá mới trên bộ dữ liệu lớn"));
    long admin=1_950_000;db.update("INSERT INTO app_users(id,display_name,email,password_hash,role) VALUES(?,'Admin kiểm thử','large-admin@test.local','unused','ADMIN')",admin);
    var report=map(adminAi.chat(admin,new AdminChat("tài xế bị đánh giá kém tháng 9",null,LocalDate.of(2026,9,1),LocalDate.of(2026,9,30))));
    var facts=map(report.get("facts"));assertEquals(5,list(facts.get("poorDrivers")).size());assertFalse(facts.containsKey("revenue"));
    var earnings=map(adminAi.chat(admin,new AdminChat("tài xế có thu nhập cao nhất tháng 9",null,LocalDate.of(2026,9,1),LocalDate.of(2026,9,30))));
    assertFalse(list(map(map(earnings.get("facts")).get("driverEarnings")).get("ranking")).isEmpty());
    var combo=map(adminAi.chat(admin,new AdminChat("combo bán chạy tháng 9",null,LocalDate.of(2026,9,1),LocalDate.of(2026,9,30))));assertFalse(list(map(combo.get("facts")).get("holidays")).isEmpty());
    var hello=map(adminAi.chat(admin,new AdminChat("chào",null,null,null)));assertFalse(hello.containsKey("facts"));
    // Đặt một vé mới trên sân bay mới, thanh toán và kiểm tra số vé/giữ ghế thực tế.
    LocalDate day=com.airline.service.common.CommerceSupport.today().plusDays(10);
    long flight=db.queryForObject("SELECT MIN(id) FROM flights WHERE id>10000000 AND origin='HAN' AND destination='CXR' AND status='SCHEDULED' AND departure>=? AND departure<?",Long.class,day.atStartOfDay().atOffset(ZoneOffset.ofHours(7)),day.plusDays(1).atStartOfDay().atOffset(ZoneOffset.ofHours(7)));
    var held=map(bookings.hold(customer,new Hold("large-dataset-new-hold","Khách mới","bulk001@aerova.demo","0901234567",List.of(new Passenger("Khách Mẫu",LocalDate.of(1990,1,1),"OTHER","DEMO123456")),List.of(new Leg(flight,"ECONOMY",List.of("10A"))))));
    long newOrder=((Number)held.get("id")).longValue();bookings.pay(customer,newOrder,new Pay("DEMO_CARD","SUCCESS"));assertEquals("CONFIRMED",bookings.detail(customer,newOrder).get("status"));
    assertEquals(newOrder,db.queryForObject("SELECT order_id FROM flight_seats WHERE flight_id=? AND seat_code='10A'",Long.class,flight));
    // Thanh toán thất bại không tạo doanh thu; retry thành công chỉ ghi một biên nhận.
    LocalDate reportingDay=com.airline.service.common.CommerceSupport.today();
    var before=map(analytics.analytics(reportingDay,reportingDay));
    var newCombo=map(holidayOrders.create(customer,new com.airline.dto.holidays.HolidayOrderDtos.Create(
      "vn-hoian-discovery",new PlanConfig("HAN",day.toString(),4,2,"premium",true),
      "large-holiday-payment-retry","Khách Mẫu","bulk001@aerova.demo","0901234567")));
    long comboId=((Number)newCombo.get("id")).longValue(),amount=((Number)newCombo.get("total")).longValue();
    holidayOrders.pay(customer,comboId,new com.airline.dto.holidays.HolidayOrderDtos.Pay("DEMO_CARD","FAILED"));
    assertEquals(0,count("SELECT COUNT(*) FROM holiday_payments WHERE holiday_order_id=?",comboId));
    assertEquals(before.get("revenue"),map(analytics.analytics(reportingDay,reportingDay)).get("revenue"));
    var receipt=map(holidayOrders.pay(customer,comboId,new com.airline.dto.holidays.HolidayOrderDtos.Pay("DEMO_CARD","SUCCESS")));
    var repeated=map(holidayOrders.pay(customer,comboId,new com.airline.dto.holidays.HolidayOrderDtos.Pay("DEMO_CARD","SUCCESS")));
    assertEquals(receipt.get("reference"),repeated.get("reference"));
    assertEquals(1,count("SELECT COUNT(*) FROM holiday_payments WHERE holiday_order_id=?",comboId));
    var after=map(analytics.analytics(reportingDay,reportingDay));
    assertEquals(((Number)before.get("revenue")).longValue()+amount,((Number)after.get("revenue")).longValue());
    assertEquals("CONFIRMED",holidayOrders.detail(customer,comboId,false).get("status"));
    assertEquals(false,holidayReviews.reviewFor(customer,comboId).get("eligible"));
    // Hủy trước ngày khởi hành hoàn đúng số tiền; lần hủy lặp lại không nhân đôi hoàn tiền.
    holidayOrders.cancel(customer,comboId);holidayOrders.cancel(customer,comboId);
    var refunded=map(analytics.analytics(reportingDay,reportingDay));
    assertEquals(before.get("revenue"),refunded.get("revenue"));
    assertEquals(((Number)before.get("refunds")).longValue()+amount,((Number)refunded.get("refunds")).longValue());
    assertEquals("REFUNDED",holidayOrders.detail(customer,comboId,false).get("status"));
    assertEquals(false,holidayReviews.reviewFor(customer,comboId).get("eligible"));
    // Đơn mở Hà Nội chỉ được tài xế Hà Nội nhận, CCCD chỉ còn dạng che trong thông tin khách xem.
    var available=transfers.available(high);var ownRegion=available.stream().filter(t->((Number)t.get("id")).longValue()>10000000).findFirst().orElseThrow();
    assertEquals("HAN",ownRegion.get("pickupRegion"));long trip=((Number)ownRegion.get("id")).longValue();transfers.accept(high,trip);String publicTrip=json.writeValueAsString(transfers.customerTrip(customer,trip));assertTrue(publicTrip.contains("***"));assertFalse(publicTrip.contains("000000000003"));
  }
}
