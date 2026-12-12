package com.airline.ai;

import com.airline.dto.ai.AiDtos.AdminChat;
import com.airline.service.ai.*;
import com.fasterxml.jackson.databind.*;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import static com.airline.service.common.CommerceSupport.ZONE;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/** Kiểm chứng báo cáo từ sổ thanh toán thật trong H2; chỉ provider được mock, không gọi API trả phí. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:admin-ai-reporting;DB_CLOSE_DELAY=-1","app.flight-watch.enabled=false","app.booking-expiry.enabled=false"})
@AutoConfigureMockMvc @Transactional
class AdminAiReportingTest {
  @Autowired JdbcTemplate db;@Autowired ObjectMapper json;@Autowired PasswordEncoder passwords;@Autowired MockMvc mvc;
  @Autowired AdminAiContextService context;@Autowired AdminAiService ai;@Autowired AiMemoryService memory;
  @MockitoBean OpenRouterClient provider;
  final long admin=950001,user=950002,a=950003,b=950004;
  final LocalDate from=LocalDate.of(2032,10,1),to=LocalDate.of(2032,10,7);
  OffsetDateTime at(LocalDate day){return day.atTime(12,0).atZone(ZONE).toOffsetDateTime();}
  @BeforeEach void fixtures() {
    db.update("INSERT INTO app_users(id,display_name,email,password_hash,role,created_at) VALUES(950001,'Admin báo cáo','report-admin@test.local',?,'ADMIN',?)",passwords.encode("AdminDemo123!"),at(from.minusDays(50)));
    for(long id:List.of(user,a,b))db.update("INSERT INTO app_users(id,display_name,email,password_hash,created_at) VALUES(?,?,?,'unused',?)",id,id==a?"Tài xế An độc lập":id==b?"Tài xế Bình độc lập":"Khách báo cáo",id+"@private.test",at(from.minusDays(50)));
    for(long driver:List.of(a,b))db.update("INSERT INTO driver_profiles(user_id,status,phone,vehicle_type,passenger_capacity,service_area,encrypted_payload) VALUES(?,'APPROVED','0998765432','MPV',6,'HANOI','private-cipher')",driver);
    when(provider.configured()).thenReturn(false);
  }
  long trip(long driver,String status,LocalDate created,long amount) {
    String note="report-"+UUID.randomUUID();
    db.update("INSERT INTO transfer_requests(customer_id,driver_id,direction,airport,pickup_date,pickup_time,pickup_address,dropoff_address,passengers,vehicle_type,contact_name,contact_phone,price,status,pickup_code_hash,note,created_at,updated_at) VALUES(?,?,'TO_AIRPORT','HAN',?,'10:00','Private pickup address','Sân bay',1,'MPV','Private contact name','0998765432',?,?,'unused',?,?,?)",user,driver,created,amount,status,note,at(created),at(created));
    return db.queryForObject("SELECT id FROM transfer_requests WHERE note=?",Long.class,note);
  }
  long pay(long trip,long amount,String status,OffsetDateTime date) {
    db.update("INSERT INTO payments(user_id,transfer_id,amount,method,status,reference,paid_at) VALUES(?, ?,?,'DEMO',?,?,?)",user,trip,amount,status,"report-payment-"+trip,date);
    return db.queryForObject("SELECT id FROM payments WHERE transfer_id=?",Long.class,trip);
  }
  Map<String,Object> facts(){return context.snapshot(admin,from,to);}
  long n(Map<?,?> m,String field){return ((Number)m.get(field)).longValue();}
  @SuppressWarnings("unchecked") Map<String,Object> m(Object o){return (Map<String,Object>)o;}
  @SuppressWarnings("unchecked") List<Map<String,Object>> list(Object o){return (List<Map<String,Object>>)o;}

  @Test void incomeRankingDoesNotDependOnReviewsAndOnlyIncludesCompletedSucceededTrips() throws Exception {
    pay(trip(a,"COMPLETED",from,1000),1000,"SUCCEEDED",at(from));
    pay(trip(a,"COMPLETED",from,500),500,"SUCCEEDED",at(from));
    pay(trip(b,"COMPLETED",from,1200),1200,"SUCCEEDED",at(from));
    trip(b,"COMPLETED",from,100000); // chưa thanh toán không phải thu nhập
    pay(trip(b,"COMPLETED",from,20000),20000,"FAILED",at(from));
    pay(trip(b,"CANCELLED",from,30000),30000,"SUCCEEDED",at(from));
    var f=facts();var report=m(f.get("driverEarnings"));var ranking=list(report.get("ranking"));
    assertEquals(a,n(ranking.get(0),"driverId"));assertEquals(1500,n(ranking.get(0),"revenue"));assertEquals(2,n(ranking.get(0),"paidTrips"));
    assertEquals(2700,n(m(report.get("totals")),"revenue"));assertEquals(0,n(m(f.get("driverPopulation")),"withReviewsInPeriod"));
    assertTrue(n(m(f.get("driverPopulation")),"registered")>=2);assertTrue(list(f.get("drivers")).isEmpty());
    String serialized=json.writeValueAsString(f);assertFalse(serialized.contains("0998765432"));assertFalse(serialized.contains("@private.test"));assertFalse(serialized.contains("Private pickup address"));
    var reply=m(ai.chat(admin,new AdminChat("tài xế có thu nhập cao nhất trong kỳ",null,from,to)));
    assertEquals("DATABASE",reply.get("source"));assertTrue(reply.get("message").toString().contains("Tài xế An độc lập"));verify(provider,never()).structured(anyString(),anyString(),anyString(),anyMap(),anyInt());
  }
  @Test void incomeRefundsUseRefundDateAndCanChangeRanking() {
    long payment=pay(trip(a,"COMPLETED",from,1500),1500,"SUCCEEDED",at(from));
    pay(trip(b,"COMPLETED",from,1200),1200,"SUCCEEDED",at(from));
    db.update("INSERT INTO payment_refunds(payment_id,amount,fee,reference,refunded_at) VALUES(?,400,0,'report-refund',?)",payment,at(from.plusDays(1)));
    var rank=list(m(facts().get("driverEarnings")).get("ranking"));assertEquals(b,n(rank.get(0),"driverId"));assertEquals(1100,n(rank.get(1),"revenue"));
    var first=m(context.snapshot(admin,from,from).get("driverEarnings"));assertEquals(2700,n(m(first.get("totals")),"revenue"));
    var next=m(context.snapshot(admin,from.plusDays(1),from.plusDays(1)).get("driverEarnings"));assertEquals(-400,n(m(next.get("totals")),"revenue"));assertEquals(0,n(m(next.get("totals")),"paidTrips"));
  }
  @Test void businessTrendComparesSameMonthElapsedDaysAndFindsReturningBuyers() {
    pay(trip(a,"COMPLETED",from.minusMonths(1),1000),1000,"SUCCEEDED",at(from.minusMonths(1)));
    pay(trip(a,"COMPLETED",from,3000),3000,"SUCCEEDED",at(from));
    var f=facts();var trend=m(f.get("trends"));var current=m(trend.get("current"));var previous=m(trend.get("previous"));
    assertEquals("2032-09-01",previous.get("from"));assertEquals("2032-09-07",previous.get("to"));
    assertEquals(3000,n(current,"revenue"));assertEquals(1000,n(previous,"revenue"));assertEquals(1,n(current,"paidTransactions"));
    assertEquals(1,n(current,"payingAccounts"));assertEquals(1,n(current,"returningAccounts"));assertEquals(0,n(previous,"returningAccounts"));
    var revenue=list(trend.get("changes")).stream().filter(c->"revenue".equals(c.get("metric"))).findFirst().orElseThrow();assertEquals(200.0,((Number)revenue.get("percent")).doubleValue());
    assertEquals(3000,list(trend.get("series")).stream().mapToLong(r->n(r,"revenue")).sum());
    var reply=m(ai.chat(admin,new AdminChat("phân tích xu hướng phát triển của web",null,from,to)));assertTrue(reply.get("message").toString().contains("Xu hướng kinh doanh"));assertTrue(reply.get("message").toString().contains("chưa kết luận về traffic"));
  }
  @Test void emptyComparisonDoesNotInventGrowthPercentAndYearSeriesCoversAllDays() {
    pay(trip(a,"COMPLETED",from,3000),3000,"SUCCEEDED",at(from));
    var trend=m(facts().get("trends"));var changes=list(trend.get("changes"));
    assertNull(changes.stream().filter(c->"revenue".equals(c.get("metric"))).findFirst().orElseThrow().get("percent"));
    var year=m(context.snapshot(admin,LocalDate.of(2032,1,1),LocalDate.of(2032,12,31)).get("trends"));assertEquals("MONTH",year.get("granularity"));
    assertEquals(12,list(year.get("series")).size());assertEquals(3000,list(year.get("series")).stream().mapToLong(r->n(r,"revenue")).sum());
  }
  @Test void modelReceivesFreshSeptemberFactsAndInheritedRouteTopicInsteadOfOctoberSnapshot() throws Exception {
    when(provider.configured()).thenReturn(true);
    when(provider.structured(anyString(),anyString(),eq("aerova_admin"),anyMap(),anyInt())).thenReturn(json.valueToTree(Map.of("answer","Báo cáo tuyến theo nguồn mới.")));
    var first=m(ai.chat(admin,new AdminChat("Tuyến bay nào bán chạy nhất?",null,from,to)));String conversation=first.get("conversationId").toString();
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertEquals("2032-09-01",input.path("snapshot").path("from").asText());assertEquals("2032-09-30",input.path("snapshot").path("to").asText());assertEquals("ROUTES",input.path("resolvedQuery").path("focus").asText());assertTrue(input.path("resolvedQuery").path("followUp").asBoolean());return json.valueToTree(Map.of("answer","Tuyến bán chạy trong tháng 9."));}).when(provider).structured(anyString(),anyString(),eq("aerova_admin"),anyMap(),anyInt());
    var next=m(ai.chat(admin,new AdminChat("tháng 9 đi",conversation,from,to)));assertEquals("2032-09-30",m(next.get("facts")).get("to"));assertEquals(4,list(memory.conversation(admin,conversation,"ADMIN").get("messages")).size());
  }
  @Test void invalidPeriodCannotCreateConversationOrConsumeProviderCallAndNonAdminIsRejected() {
    when(provider.configured()).thenReturn(true);
    assertThrows(ResponseStatusException.class,()->ai.chat(admin,new AdminChat("Thu nhập tài xế tháng 13",null,from,to)));
    assertTrue(memory.conversations(admin,"ADMIN").isEmpty());verify(provider,never()).structured(anyString(),anyString(),anyString(),anyMap(),anyInt());
    assertThrows(ResponseStatusException.class,()->context.snapshot(user,from,to));
  }
  @Test void adminHttpFollowUpUpdatesPeriodAndPersistsResultWhileCsrfStillApplies() throws Exception {
    var session=new MockHttpSession();mvc.perform(post("/api/auth/login").session(session).with(csrf()).with(r->{r.setRemoteAddr("192.0.2.210");return r;}).contentType(MediaType.APPLICATION_JSON).content("{\"email\":\"report-admin@test.local\",\"password\":\"AdminDemo123!\"}")).andExpect(status().isOk());
    String request=json.writeValueAsString(Map.of("message","Tuyến bay nào bán chạy tháng 9 năm 2032?","from",from.toString(),"to",to.toString()));
    mvc.perform(post("/api/admin/ai/chat").session(session).contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isForbidden());
    var result=mvc.perform(post("/api/admin/ai/chat").session(session).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(request)).andExpect(status().isOk()).andExpect(jsonPath("$.facts.from").value("2032-09-01")).andExpect(jsonPath("$.query.focus").value("ROUTES")).andReturn();
    String id=json.readTree(result.getResponse().getContentAsString()).path("conversationId").asText();
    mvc.perform(get("/api/admin/ai/conversations/"+id).session(session)).andExpect(status().isOk()).andExpect(jsonPath("$.messages[1].facts.to").value("2032-09-30"));
  }
}
