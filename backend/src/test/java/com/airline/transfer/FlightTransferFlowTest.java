package com.airline.transfer;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import com.fasterxml.jackson.databind.*;
import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest(properties={"spring.datasource.url=jdbc:h2:mem:flight-transfer-test;DB_CLOSE_DELAY=-1","app.booking-expiry.enabled=false"})
@ActiveProfiles("demo") @AutoConfigureMockMvc @Transactional
class FlightTransferFlowTest {
  @Autowired MockMvc mvc; @Autowired JdbcTemplate db; @Autowired ObjectMapper json;
  MockHttpSession customer; long booking, flight;
  @BeforeEach void setup() throws Exception {
    customer=login("user@aerova.demo","UserDemo123!");
    booking=db.queryForObject("SELECT MIN(b.id) FROM flight_bookings b JOIN app_users u ON u.id=b.user_id WHERE u.email='user@aerova.demo' AND b.order_id IS NOT NULL AND b.status='CONFIRMED'",Long.class);
    flight=db.queryForObject("SELECT flight_id FROM flight_bookings WHERE id=?",Long.class,booking);
  }
  MockHttpSession login(String email,String password) throws Exception {
    var s=new MockHttpSession(); call(s,"POST","/api/auth/login",Map.of("email",email,"password",password),200); return s;
  }
  JsonNode call(MockHttpSession s,String method,String url,Object body,int expected) throws Exception {
    var builder=method.equals("GET")?get(url):method.equals("PUT")?put(url):post(url);
    var result=mvc.perform(builder.session(s).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(body==null?"":json.writeValueAsString(body))).andExpect(status().is(expected)).andReturn();
    return json.readTree(result.getResponse().getContentAsString());
  }
  Map<String,Object> form(String direction) {
    var r=new LinkedHashMap<String,Object>();r.put("bookingId",booking);r.put("direction",direction);
    r.put("routeId",direction.equals("TO_AIRPORT")?"HAN_CAU_GIAY":"DAD_HAI_CHAU");r.put("address","25 Phố khách đặt");
    r.put("largeLuggage",1);r.put("smallLuggage",1);return r;
  }
  JsonNode preview(Map<String,Object> r) throws Exception {return call(customer,"POST","/api/transfers/from-flight/preview",r,200);}
  Map<String,Object> ready(Map<String,Object> r) throws Exception {
    var p=preview(r);r.put("rateVersion",p.get("rateVersion").asInt());r.put("flightVersion",p.get("flightVersion").asLong());r.put("flightId",p.get("ticket").get("flightId").asLong());return r;
  }
  JsonNode create(Map<String,Object> r) throws Exception {return call(customer,"POST","/api/transfers/from-flight",ready(r),201);}

  @Test void ticketsAreOwnedAndRoundtripLegsAreSeparate() throws Exception {
    var list=call(customer,"GET","/api/transfers/flight-tickets",null,200);
    assertTrue(list.size()>=2);
    var other=login("anh@aerova.demo","UserDemo123!");
    call(other,"POST","/api/transfers/from-flight/preview",form("TO_AIRPORT"),404);
    mvc.perform(get("/api/transfers/flight-tickets")).andExpect(status().isUnauthorized());
  }

  @Test void outgoingUsesDatabaseFactsAndRoadTimeNotForgedFields() throws Exception {
    var r=form("TO_AIRPORT");r.put("airport","PQC");r.put("passengers",14);r.put("pickupDate","2099-01-01");r.put("price",1);
    var p=preview(r);var t=create(r);
    assertEquals("HAN",t.get("airport").asText());assertEquals(1,t.get("passengers").asInt());
    assertEquals(booking,t.get("bookingId").asLong());assertTrue(t.get("dropoffAddress").asText().contains("Nội Bài"));
    assertEquals("25 Phố khách đặt",t.get("pickupAddress").asText());
    var departure=OffsetDateTime.parse(p.get("ticket").get("departure").asText());
    var at=OffsetDateTime.parse(t.get("flightSnapshot").get("pickupAt").asText());
    assertEquals(120+p.get("flightSnapshot").get("travelMinutes").asInt(),Duration.between(at,departure).toMinutes());
    assertEquals(p.get("fare").get("total").asLong(),t.get("price").asLong());
    assertEquals("RULE_BASED_V1",t.get("vehicleRecommendation").get("method").asText());
    assertEquals(0,db.queryForObject("SELECT COUNT(*) FROM payments WHERE transfer_id=?",Integer.class,t.get("id").asLong()));
  }

  @Test void arrivingUsesDestinationAndCrossesMidnight() throws Exception {
    var arrival=CommerceSupport.today().plusDays(8).atTime(23,45).atZone(CommerceSupport.ZONE).toOffsetDateTime();
    db.update("UPDATE flights SET arrival=?,version=version+1 WHERE id=?",arrival,flight);
    var t=create(form("FROM_AIRPORT"));
    assertEquals("DAD",t.get("airport").asText());assertTrue(t.get("pickupAddress").asText().contains("Đà Nẵng"));
    assertEquals(arrival.toLocalDate().plusDays(1).toString(),t.get("pickupDate").asText());
    assertEquals("00:30",t.get("pickupTime").asText().substring(0,5));
  }

  @Test void rejectsUnpaidAndRefunded() throws Exception {
    db.update("UPDATE flight_bookings SET status='PENDING_PAYMENT' WHERE id=?",booking);
    call(customer,"POST","/api/transfers/from-flight/preview",form("TO_AIRPORT"),409);
    db.update("UPDATE flight_bookings SET status='REFUNDED' WHERE id=?",booking);
    call(customer,"POST","/api/transfers/from-flight/preview",form("TO_AIRPORT"),409);
    db.update("UPDATE flight_bookings SET status='CONFIRMED' WHERE id=?",booking);
    db.update("UPDATE payments SET status='FAILED' WHERE booking_id=?",booking);
    call(customer,"POST","/api/transfers/from-flight/preview",form("TO_AIRPORT"),409);
  }

  @Test void stalePriceOrScheduleRequiresNewPreview() throws Exception {
    var r=ready(form("TO_AIRPORT"));db.update("UPDATE flights SET departure=DATEADD('HOUR',1,departure),version=version+1 WHERE id=?",flight);
    call(customer,"POST","/api/transfers/from-flight",r,409);
    ready(r);db.update("UPDATE transfer_rates SET version=version+1 WHERE id=1");
    call(customer,"POST","/api/transfers/from-flight",r,409);
    ready(r);r.put("flightId",-1);call(customer,"POST","/api/transfers/from-flight",r,400);
  }

  @Test void recommendationsRespectBothLuggageSizesAndPrice() throws Exception {
    var r=form("TO_AIRPORT");r.put("largeLuggage",3);r.put("smallLuggage",1);
    var p=preview(r);assertEquals("MPV",p.get("recommendation").get("recommendedVehicle").asText());
    r.put("vehicleType","SEDAN");call(customer,"POST","/api/transfers/from-flight/preview",r,400);
    r.remove("vehicleType");r.put("largeLuggage",20);r.put("smallLuggage",20);call(customer,"POST","/api/transfers/from-flight/preview",r,400);
    r.put("largeLuggage",0);r.put("smallLuggage",0);db.update("UPDATE transfer_rates SET suv_per_km=1 WHERE id=1");
    assertEquals("SUV",preview(r).get("recommendation").get("recommendedVehicle").asText());
  }

  @Test void preventsDuplicateDirectionButAllowsBothAndReplacementAfterCancel() throws Exception {
    var r=ready(form("TO_AIRPORT"));var first=call(customer,"POST","/api/transfers/from-flight",r,201);
    call(customer,"POST","/api/transfers/from-flight",r,409);
    create(form("FROM_AIRPORT"));
    call(customer,"PUT","/api/transfers/"+first.get("id").asLong()+"/cancel",Map.of("reason","Thay đổi điểm đón"),200);
    call(customer,"POST","/api/transfers/from-flight",r,201);
  }

  @Test void editRequiresOwnershipWaitingStateAndCurrentVersion() throws Exception {
    var t=create(form("TO_AIRPORT"));long id=t.get("id").asLong();var r=ready(form("TO_AIRPORT"));r.put("address","Địa chỉ mới");
    var edited=call(customer,"PUT","/api/transfers/"+id+"/from-flight?version=0",r,200);
    assertEquals("Địa chỉ mới",edited.get("pickupAddress").asText());
    call(customer,"PUT","/api/transfers/"+id+"/from-flight?version=0",r,409);
    call(login("anh@aerova.demo","UserDemo123!"),"PUT","/api/transfers/"+id+"/from-flight?version=1",r,404);
    db.update("UPDATE transfer_requests SET status='ACCEPTED' WHERE id=?",id);
    call(customer,"PUT","/api/transfers/"+id+"/from-flight?version=1",r,409);
  }

  @Test void changedFlightFlagsTripAndPreventsDriverAcceptUntilCustomerUpdates() throws Exception {
    var r=form("TO_AIRPORT");r.put("vehicleType","MPV");var t=create(r);long id=t.get("id").asLong();
    db.update("UPDATE flights SET departure=DATEADD('HOUR',1,departure),version=version+1 WHERE id=?",flight);
    var flagged=call(customer,"GET","/api/transfers/"+id,null,200);assertTrue(flagged.get("needsAttention").asBoolean());
    var driver=login("driver@aerova.demo","DriverDemo123!");
    var rejected=call(driver,"POST","/api/driver/jobs/"+id+"/accept",Map.of(),409);
    assertTrue(rejected.get("message").asText().contains("Lịch bay"));
    call(customer,"PUT","/api/transfers/"+id+"/from-flight?version=0",ready(r),200);
    assertFalse(call(customer,"GET","/api/transfers/"+id,null,200).get("needsAttention").asBoolean());
    call(driver,"POST","/api/driver/jobs/"+id+"/accept",Map.of(),200);
    db.update("UPDATE flights SET arrival=DATEADD('HOUR',1,arrival),version=version+1 WHERE id=?",flight);
    call(driver,"PUT","/api/driver/jobs/"+id+"/status",Map.of("status","EN_ROUTE"),409);
  }

  @Test void unresolvedImpactAndRebookingRequireConfirmation() throws Exception {
    var r=ready(form("TO_AIRPORT"));
    db.update("INSERT INTO flight_changes(flight_id,old_departure,old_arrival,new_departure,new_arrival,old_status,new_status,reason) SELECT id,departure,arrival,departure,arrival,status,status,'Test change' FROM flights WHERE id=?",flight);
    long change=db.queryForObject("SELECT MAX(id) FROM flight_changes",Long.class);
    db.update("INSERT INTO flight_impacts(change_id,booking_id,status) VALUES(?,?,'PENDING')",change,booking);
    call(customer,"POST","/api/transfers/from-flight/preview",r,409);
    db.update("UPDATE flight_impacts SET status='ACCEPTED' WHERE change_id=?",change);
    long replacement=db.queryForObject("SELECT MIN(id) FROM flights WHERE origin='HAN' AND id<>? AND departure>?",Long.class,flight,OffsetDateTime.now().plusDays(2));
    db.update("UPDATE flight_bookings SET flight_id=? WHERE id=?",replacement,booking);
    call(customer,"POST","/api/transfers/from-flight",r,409);
  }

  @Test void largerPartyExcludesSmallerVehicles() throws Exception {
    db.update("UPDATE flight_bookings SET passengers=6 WHERE id=?",booking);
    var p=preview(form("TO_AIRPORT"));
    assertEquals(6,p.get("form").get("passengers").asInt());
    assertEquals("MPV",p.get("recommendation").get("recommendedVehicle").asText());
    for(var o:p.get("recommendation").get("options")) assertTrue(o.get("passengerCapacity").asInt()>=6);
  }

  @Test void rejectsUnsupportedAirportTooLateAndMissingQuoteVersions() throws Exception {
    call(customer,"POST","/api/transfers/from-flight",form("TO_AIRPORT"),409);
    db.update("UPDATE flights SET destination='ZZZ' WHERE id=?",flight);
    call(customer,"POST","/api/transfers/from-flight/preview",form("FROM_AIRPORT"),400);
    db.update("UPDATE flights SET departure=? WHERE id=?",OffsetDateTime.now().plusHours(3),flight);
    call(customer,"POST","/api/transfers/from-flight/preview",form("TO_AIRPORT"),400);
  }
}
