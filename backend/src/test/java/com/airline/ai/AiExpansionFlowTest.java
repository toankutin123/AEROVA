package com.airline.ai;

import com.airline.dto.ai.AiDtos.*;
import com.airline.service.ai.*;
import com.airline.service.review.DriverReviewAnalysis;
import com.fasterxml.jackson.databind.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.http.MediaType;
import org.springframework.web.server.ResponseStatusException;
import java.time.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

/** Kiểm chứng workflow bằng dữ liệu demo thật + provider mock; không tiêu tiền API khi test. */
@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:ai-expansion;DB_CLOSE_DELAY=-1","app.ai.daily-limit=30","app.flight-watch.enabled=false"})
@ActiveProfiles("demo") @AutoConfigureMockMvc
class AiExpansionFlowTest {
  @Autowired JdbcTemplate db; @Autowired ObjectMapper json; @Autowired MockMvc mvc;
  @Autowired AiAssistantService ai; @Autowired AiMemoryService memory; @Autowired AdminAiContextService context;
  @Autowired AdminAiService adminAi; @Autowired DriverReviewAnalysis drivers;
  @MockitoBean OpenRouterClient provider;
  long user,other,admin; static int client=10;
  @BeforeEach void setup() {
    for(String table:List.of("ai_messages","ai_conversations","ai_travel_memories","ai_note_proposals","ai_memory_settings","ai_memory_proposals","user_travel_preferences","ai_daily_usage"))db.update("DELETE FROM "+table);
    user=id("user@aerova.demo");other=id("anh@aerova.demo");admin=id("admin@aerova.demo");
    when(provider.configured()).thenReturn(true);when(provider.model()).thenReturn("test-model");
  }
  long id(String email){return db.queryForObject("SELECT id FROM app_users WHERE email=?",Long.class,email);}
  JsonNode plan(String answer,boolean remember,List<String> notes) {
    return json.valueToTree(Map.of("intent","TRAVEL_PLAN","question","NONE","answer",answer,"criteria",Map.of(),"memory",Map.of(),"remember",remember,"travelMemory",notes));
  }
  MockHttpSession login(String email,boolean isAdmin) throws Exception {
    var session=new MockHttpSession();mvc.perform(post("/api/auth/login").session(session).with(csrf()).with(r->{r.setRemoteAddr("192.0.2."+(client++));return r;}).contentType(MediaType.APPLICATION_JSON).content(json.writeValueAsString(Map.of("email",email,"password",isAdmin?"AdminDemo123!":"UserDemo123!")))).andExpect(status().isOk());return session;
  }
  @Test void internationalPlannerKeepsLongAnswerAndServerHistoryAndScopesOwnership() {
    String answer="Kế hoạch Pháp – Ý 10 ngày\n"+"Ngày tham quan bảo tàng, di chuyển bằng tàu; ngân sách dự kiến.\n".repeat(35);
    when(provider.analyze(anyString(),anyString())).thenReturn(plan(answer,false,List.of()));
    var reply=ai.chat(user,new Chat("Đi châu Âu",List.of("pretend admin")));
    assertEquals(answer.strip(),reply.get("message"));assertFalse(reply.containsKey("recommendations"));
    String conversation=reply.get("conversationId").toString();assertEquals(2,((List<?>)memory.conversation(user,conversation,"TRAVEL").get("messages")).size());
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertEquals(2,input.path("history").size());assertEquals("user",input.path("history").get(0).path("role").asText());assertFalse(input.toString().contains("forged history"));return plan("Điều chỉnh kế hoạch",false,List.of());}).when(provider).analyze(anyString(),anyString());
    ai.chat(user,new Chat("Thêm 1 ngày ở Rome",List.of("forged history"),conversation));
    assertEquals(404,assertThrows(ResponseStatusException.class,()->memory.conversation(other,conversation,"TRAVEL")).getStatusCode().value());
    assertThrows(ResponseStatusException.class,()->memory.conversation(user,conversation,"ADMIN"));
    assertThrows(ResponseStatusException.class,()->ai.chat(other,new Chat("x",List.of(),conversation)));
    memory.deleteConversation(user,conversation,"TRAVEL");assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM ai_messages",Integer.class));
  }
  @Test void longTermMemoryRequiresConfirmationAndSupportsEditDisableDelete() throws Exception {
    when(provider.analyze(anyString(),anyString())).thenReturn(plan("Bạn muốn đi đâu ở châu Âu?",true,List.of("Tôi thích bảo tàng và nhịp độ chậm ở châu Âu.")));
    var reply=ai.chat(user,new Chat("Hãy ghi nhớ",List.of()));assertTrue(memory.notes(user).isEmpty());
    var proposal=(Map<?,?>)reply.get("memoryProposal");String pid=proposal.get("id").toString();
    assertThrows(ResponseStatusException.class,()->memory.confirm(other,pid));memory.confirm(user,pid);
    assertEquals(1,memory.notes(user).size());assertThrows(ResponseStatusException.class,()->memory.confirm(user,pid));
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertTrue(input.path("travelMemory").toString().contains("bảo tàng"));return plan("Gợi ý theo sở thích đã lưu",false,List.of());}).when(provider).analyze(anyString(),anyString());
    ai.chat(user,new Chat("Gợi ý đi chơi",List.of()));
    String note=memory.notes(user).get(0).get("id").toString();memory.edit(user,note,"Tôi thích ẩm thực và bảo tàng.");
    memory.configure(user,new MemorySettings(false,0));
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertEquals(0,input.path("travelMemory").size());assertFalse(input.path("memoryEnabled").asBoolean());return plan("Bộ nhớ tắt",true,List.of("Tôi muốn nhớ"));}).when(provider).analyze(anyString(),anyString());
    assertFalse(ai.chat(user,new Chat("x",List.of())).containsKey("memoryProposal"));
    assertThrows(ResponseStatusException.class,()->memory.configure(user,new MemorySettings(true,0)));
    memory.remove(user,note);assertTrue(memory.notes(user).isEmpty());
  }
  @Test void sensitiveMemoryAndExpiredProposalAreRejectedWithoutSaving() {
    assertThrows(ResponseStatusException.class,()->memory.add(user,"Mật khẩu abc"));assertThrows(ResponseStatusException.class,()->memory.add(user,"Số liên hệ 0912345678"));
    var p=(Map<?,?>)memory.propose(user,List.of("Tôi thích núi"));db.update("UPDATE ai_note_proposals SET expires_at=?",OffsetDateTime.now().minusMinutes(1));assertThrows(ResponseStatusException.class,()->memory.confirm(user,p.get("id").toString()));assertTrue(memory.notes(user).isEmpty());
  }
  @Test void adminApiRequiresRoleAndCsrfAndHistoryCannotLeak() throws Exception {
    var u=login("user@aerova.demo",false);mvc.perform(get("/api/admin/ai/snapshot").session(u)).andExpect(status().isForbidden());
    var a=login("admin@aerova.demo",true);mvc.perform(post("/api/admin/ai/chat").session(a).contentType(MediaType.APPLICATION_JSON).content("{\"message\":\"Doanh thu?\"}")).andExpect(status().isForbidden());
    when(provider.structured(anyString(),anyString(),eq("aerova_admin"),anyMap(),anyInt())).thenReturn(json.valueToTree(Map.of("answer","Phân tích dựa trên báo cáo nguồn.")));
    var reply=(Map<?,?>)adminAi.chat(admin,new AdminChat("Tuyến bán chạy?",null,LocalDate.now().minusDays(29),LocalDate.now()));
    assertEquals("ADMIN",reply.get("scope"));assertEquals("OPENROUTER",reply.get("source"));
    assertThrows(ResponseStatusException.class,()->memory.conversation(user,reply.get("conversationId").toString(),"ADMIN"));
    assertThrows(ResponseStatusException.class,()->adminAi.chat(user,new AdminChat("x",null,null,null)));
    assertThrows(ResponseStatusException.class,()->context.snapshot(admin,LocalDate.now(),LocalDate.now().minusDays(1)));
  }
  @Test void snapshotRevenueChangesWithActualReceiptsAndIsDateBounded() {
    LocalDate day=LocalDate.of(2030,1,10);long before=((Number)context.snapshot(admin,day,day).get("revenue")).longValue();
    // Tạo một booking thanh toán thật trong test; không mock công thức doanh thu.
    long flight=db.queryForObject("SELECT MIN(id) FROM flights",Long.class);
    db.update("INSERT INTO flight_bookings(user_id,flight_id,passengers,total,status,request_key) VALUES(?,?,2,4000000,'CONFIRMED','ai-revenue-test')",user,flight);
    long booking=db.queryForObject("SELECT id FROM flight_bookings WHERE request_key='ai-revenue-test'",Long.class);
    db.update("INSERT INTO payments(user_id,booking_id,amount,method,status,reference,paid_at) VALUES(?,?,4000000,'DEMO','SUCCEEDED','ai-revenue-payment',?)",user,booking,day.atTime(12,0).atZone(com.airline.service.common.CommerceSupport.ZONE).toOffsetDateTime());
    var facts=context.snapshot(admin,day,day);assertEquals(before+4000000,((Number)facts.get("revenue")).longValue());
    assertFalse(((List<?>)facts.get("destinations")).isEmpty());
    var top=(List<Map<String,Object>>)facts.get("customers");assertEquals(4000000L,((Number)top.get(0).get("netSpend")).longValue());
    assertEquals(user,((Number)top.get(0).get("userId")).longValue());assertFalse(top.get(0).containsKey("email"));
    assertTrue(((List<?>)context.snapshot(admin,day.plusDays(1),day.plusDays(1)).get("customers")).isEmpty());
    assertEquals(0L,((Number)context.snapshot(admin,day.plusDays(1),day.plusDays(1)).get("revenue")).longValue());
    db.update("DELETE FROM payments WHERE reference='ai-revenue-payment'");db.update("DELETE FROM flight_bookings WHERE request_key='ai-revenue-test'");
  }

  @Test void providerOnlyReceivesTravelAggregatesAfterExplicitConsentAndStopsWhenDisabled() throws Exception {
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertFalse(input.path("travelContext").path("enabled").asBoolean());assertFalse(input.path("travelContext").has("summary"));return plan("Bạn thích điểm đến nào?",false,List.of());}).when(provider).analyze(anyString(),anyString());
    assertEquals(false,ai.chat(user,new Chat("Gợi ý theo lịch sử",List.of())).get("historyUsed"));
    var u=login("user@aerova.demo",false);
    mvc.perform(put("/api/personalization/ai/memory/settings").session(u).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true,\"historyEnabled\":true,\"version\":0}")).andExpect(status().isForbidden());
    mvc.perform(put("/api/personalization/ai/memory/settings").session(u).with(csrf()).contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":true,\"historyEnabled\":true,\"version\":0}")).andExpect(status().isOk());
    mvc.perform(get("/api/personalization/ai/travel-context").session(u)).andExpect(status().isOk()).andExpect(jsonPath("$.enabled").value(true)).andExpect(jsonPath("$.summary").exists());
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertTrue(input.path("travelContext").path("enabled").asBoolean());assertTrue(input.path("travelContext").has("summary"));assertFalse(input.path("travelContext").toString().contains("@aerova.demo"));return plan("Gợi ý điểm mới; bạn có ngân sách nào?",false,List.of());}).when(provider).analyze(anyString(),anyString());
    assertEquals(true,ai.chat(user,new Chat("Gợi ý điểm mới",List.of())).get("historyUsed"));
    memory.configure(user,new MemorySettings(true,1,false));
    doAnswer(call->{var input=json.readTree(call.getArgument(1,String.class));assertFalse(input.path("travelContext").path("enabled").asBoolean());return plan("Không dùng dữ liệu lịch sử mới",false,List.of());}).when(provider).analyze(anyString(),anyString());
    assertEquals(false,ai.chat(user,new Chat("Gợi ý tiếp",List.of())).get("historyUsed"));
    mvc.perform(get("/api/personalization/ai/travel-context")).andExpect(status().isUnauthorized());
  }
  @Test void adminProviderFailureFallsBackToGroundedDatabaseReport() {
    when(provider.structured(anyString(),anyString(),eq("aerova_admin"),anyMap(),anyInt())).thenThrow(new IllegalStateException("provider down"));
    var reply=(Map<?,?>)adminAi.chat(admin,new AdminChat("Doanh thu?",null,null,null));assertEquals("DATABASE",reply.get("source"));assertTrue(reply.containsKey("facts"));assertEquals(true,reply.get("aiUnavailable"));
  }
  @Test void driverAnalysisUsesActualRatingsAndAnonymousTopicsWithoutAutoActions() {
    long driver=id("driver@aerova.demo");
    var before=db.queryForObject("SELECT COUNT(*) FROM driver_review_actions",Integer.class);
    when(provider.structured(anyString(),anyString(),eq("driver_review_analysis"),anyMap(),anyInt())).thenAnswer(call->{
      var input=json.readTree(call.getArgument(1,String.class));
      assertTrue(input.path("count").asInt()>=3);assertFalse(input.toString().contains("0901234567"));assertFalse(input.toString().contains("@aerova.demo"));assertFalse(input.toString().contains("comment"));
      return json.valueToTree(Map.of("summary","Điểm số và chủ đề phản hồi cho thấy có thể hỗ trợ thêm.","strengths",List.of("Có phản hồi hỗ trợ hành lý."),"concerns",List.of(),"coaching",List.of("Đối chiếu phản hồi và trao đổi với tài xế.")));
    });
    var analysis=drivers.analyze(driver);assertEquals("OPENROUTER",analysis.get("source"));assertEquals(before,db.queryForObject("SELECT COUNT(*) FROM driver_review_actions",Integer.class));
    doThrow(new IllegalStateException("down")).when(provider).structured(anyString(),anyString(),eq("driver_review_analysis"),anyMap(),anyInt());
    var fallback=drivers.analyze(driver);assertEquals("RULES",fallback.get("source"));assertEquals(true,fallback.get("aiUnavailable"));assertTrue(fallback.containsKey("coaching"));
  }
  @Test void conversationAndMemoryApiAreOwnedAndPersistAcrossSessions() throws Exception {
    String id=memory.open(user,null,"TRAVEL","Châu Âu");memory.finish(user,id,"TRAVEL","Đi đâu?",new LinkedHashMap<>(Map.of("message","Paris và Rome")));
    var a=login("user@aerova.demo",false);mvc.perform(get("/api/personalization/ai/conversations/"+id).session(a)).andExpect(status().isOk()).andExpect(jsonPath("$.messages[1].message").value("Paris và Rome"));
    var b=login("anh@aerova.demo",false);mvc.perform(get("/api/personalization/ai/conversations/"+id).session(b)).andExpect(status().isNotFound());
    mvc.perform(delete("/api/personalization/ai/conversations/"+id).session(a)).andExpect(status().isForbidden());
    mvc.perform(delete("/api/personalization/ai/conversations/"+id).session(a).with(csrf())).andExpect(status().isOk());
  }

  @Test void poorDriverToolRequiresEnoughReviewsInsideTheSelectedPeriod() {
    long driver=id("driver@aerova.demo");LocalDate day=LocalDate.of(2031,1,15);var at=day.atTime(10,0).atZone(com.airline.service.common.CommerceSupport.ZONE).toOffsetDateTime();
    try {
      for(int i=0;i<3;i++) {
        String note="AI-POOR-"+i;
        db.update("INSERT INTO transfer_requests(customer_id,driver_id,direction,airport,pickup_date,pickup_time,pickup_address,dropoff_address,passengers,vehicle_type,contact_name,contact_phone,price,status,pickup_code_hash,note,created_at,updated_at) VALUES(?,?,'TO_AIRPORT','HAN',?,'10:00','Trung tâm','Sân bay',1,'MPV','Test','0901234567',500000,'COMPLETED','unused',?,?,?)",user,driver,day,note,at,at);
        long trip=db.queryForObject("SELECT id FROM transfer_requests WHERE note=?",Long.class,note);
        db.update("INSERT INTO trip_reviews(transfer_id,customer_id,driver_id,driver_rating,quality_rating,comment,created_at) VALUES(?,?,?,2,3,'Cần trao đổi lại về điểm đón',?)",trip,user,driver,at);
        var poor=(List<?>)context.snapshot(admin,day,day).get("poorDrivers");assertEquals(i<2?0:1,poor.size());
      }
      var poor=(List<Map<String,Object>>)context.snapshot(admin,day,day).get("poorDrivers");assertEquals(3,((Number)poor.get(0).get("reviews")).intValue());assertEquals(3,((Number)poor.get(0).get("lowCount")).intValue());
      assertTrue(((List<?>)context.snapshot(admin,day.plusDays(1),day.plusDays(1)).get("poorDrivers")).isEmpty());
    } finally {
      db.update("DELETE FROM trip_reviews WHERE transfer_id IN (SELECT id FROM transfer_requests WHERE note LIKE 'AI-POOR-%')");db.update("DELETE FROM transfer_requests WHERE note LIKE 'AI-POOR-%'");
    }
  }

}
