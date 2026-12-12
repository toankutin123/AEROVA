package com.airline.service.flight;
import com.airline.dto.flight.FlightDiscoveryDtos.*;
import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.util.*;
import java.util.Comparator;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
@Service
public class FlightDiscoveryService {
 private final JdbcTemplate db; private final CommerceSupport commerce;
 public FlightDiscoveryService(JdbcTemplate db,CommerceSupport commerce){this.db=db;this.commerce=commerce;}
 // Xếp hạng theo số hành khách của các chặng đã thanh toán và còn hiệu lực trong 90 ngày.
 // Mỗi chặng chỉ có một payment thành công; vé hủy/hoàn không được tính vào xu hướng.
 public List<Map<String,Object>> popularRoutes(){
   return commerce.rows("SELECT f.origin,f.destination,COUNT(b.id) AS bookings,COALESCE(SUM(b.passengers),0) AS passengers FROM flight_bookings b JOIN flights f ON f.id=b.flight_id JOIN payments p ON p.booking_id=b.id AND p.status='SUCCEEDED' WHERE b.status='CONFIRMED' AND p.paid_at>=? GROUP BY f.origin,f.destination ORDER BY passengers DESC,bookings DESC,f.origin,f.destination LIMIT 6",OffsetDateTime.now().minusDays(90));
 }
 // Chỉ nhận xét được khách chủ động đồng ý chia sẻ mới xuất hiện công khai.
 // Không trả tên, tài khoản hay mã đặt chỗ của người đánh giá.
 public Map<String,Object> routeReviews(String origin,String destination){
   if(origin==null||destination==null||!origin.matches("[A-Z]{3}")||!destination.matches("[A-Z]{3}")||origin.equals(destination))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Tuyến bay chưa hợp lệ.");
   var summary=commerce.rows("SELECT COUNT(*) AS review_count,ROUND(AVG(CAST(r.rating AS DECIMAL(4,2))),1) AS rating FROM flight_reviews r JOIN flights f ON f.id=r.flight_id WHERE f.origin=? AND f.destination=?",origin,destination).get(0);
   var comments=commerce.rows("SELECT r.rating,r.comfort_rating,r.comment,r.created_at,f.code AS flight_code FROM flight_reviews r JOIN flights f ON f.id=r.flight_id WHERE f.origin=? AND f.destination=? AND r.public_comment=TRUE AND TRIM(r.comment)<>'' ORDER BY r.created_at DESC LIMIT 12",origin,destination);
   // Che thông tin liên lạc nếu khách vô tình viết vào nhận xét đã đồng ý chia sẻ.
   for(var item:comments){String value=(String)item.get("comment");item.put("comment",value.replaceAll("(?i)[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,}","[email đã ẩn]").replaceAll("(?<!\\d)(?:\\+?84|0)[\\s.\\-]*(?:\\d[\\s.\\-]*){9,10}(?!\\d)","[số điện thoại đã ẩn]"));}
   return Map.of("origin",origin,"destination",destination,"reviewCount",summary.get("reviewCount"),"rating",summary.get("rating")==null?0:summary.get("rating"),"comments",comments);
 }
 // Thứ hạng tuyến lấy từ các đánh giá chặng đã bay; chuyến mới chưa được chấm riêng.
 public List<Map<String,Object>> ranked(LocalDate date,String origin,String destination,String sort,LocalTime from,LocalTime to,Long maxPrice){
   if(date==null)date=CommerceSupport.today().plusDays(1);
   if(date.isBefore(CommerceSupport.today())||date.isAfter(CommerceSupport.today().plusDays(365)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Ngày bay phải trong 365 ngày tới.");
   if(!Set.of("departure","price","duration","rating").contains(sort))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Kiểu sắp xếp không hợp lệ.");
   if(from!=null&&to!=null&&from.isAfter(to))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Khoảng giờ chưa hợp lệ.");
   if(maxPrice!=null&&maxPrice<0)throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Ngân sách chưa hợp lệ.");
   var order=switch(sort){case "price"->"f.price ASC,f.departure ASC";case "duration"->"f.arrival ASC,f.departure DESC";case "rating"->"route_rating DESC,review_count DESC,f.departure ASC";default->"f.departure ASC";};
   // PostgreSQL không suy ra kiểu của placeholder rỗng trong "? IS NULL".
   // Chỉ nối điều kiện được chọn, còn mọi giá trị vẫn dùng tham số JDBC.
   var sql=new StringBuilder("SELECT f.*, COALESCE(rt.route_rating,0) AS route_rating,COALESCE(rt.review_count,0) AS review_count FROM flights f LEFT JOIN (SELECT f2.origin,f2.destination,ROUND(AVG(CAST(r.rating AS DECIMAL(4,2))),1) AS route_rating,COUNT(*) AS review_count FROM flight_reviews r JOIN flights f2 ON f2.id=r.flight_id GROUP BY f2.origin,f2.destination) rt ON rt.origin=f.origin AND rt.destination=f.destination WHERE f.departure>=? AND f.departure<? AND f.departure>? AND f.status IN ('SCHEDULED','DELAYED') AND f.seats>0");
   var args=new ArrayList<Object>();
   args.add(date.atStartOfDay(CommerceSupport.ZONE).toOffsetDateTime());
   args.add(date.plusDays(1).atStartOfDay(CommerceSupport.ZONE).toOffsetDateTime());
   args.add(OffsetDateTime.now().plusHours(1));
   if(origin!=null&&!origin.isBlank()){sql.append(" AND f.origin=?");args.add(origin);}
   if(destination!=null&&!destination.isBlank()){sql.append(" AND f.destination=?");args.add(destination);}
   if(maxPrice!=null){sql.append(" AND f.price<=?");args.add(maxPrice);}
   sql.append(" ORDER BY ").append(order);
   var rows=commerce.rows(sql.toString(),args.toArray());
   rows.removeIf(row->{var time=OffsetDateTime.parse(row.get("departure").toString()).atZoneSameInstant(CommerceSupport.ZONE).toLocalTime();return (from!=null&&time.isBefore(from))||(to!=null&&time.isAfter(to));});
   if(sort.equals("duration"))rows.sort(Comparator.comparingLong(row->Duration.between(OffsetDateTime.parse(row.get("departure").toString()),OffsetDateTime.parse(row.get("arrival").toString())).toMinutes()));
   return rows;
 }
 @Transactional public Map<String,Object> watch(long user,Watch w){
   if(w.origin().equals(w.destination())||w.fromTime().isAfter(w.toTime())||w.date().isAfter(CommerceSupport.today().plusDays(365)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Kiểm tra lại tuyến, ngày và khoảng giờ.");
   if(w.date().atTime(w.toTime()).atZone(CommerceSupport.ZONE).toOffsetDateTime().isBefore(OffsetDateTime.now().plusHours(1)))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Khung giờ chờ cần cách hiện tại ít nhất một giờ.");
   // Khóa tài khoản để hai yêu cầu cùng lúc không tạo hai lịch chờ giống nhau.
   commerce.one("SELECT id FROM app_users WHERE id=? FOR UPDATE",user);
   var codes=commerce.rows("SELECT DISTINCT origin AS code FROM flights UNION SELECT DISTINCT destination AS code FROM flights");
   for(String code:List.of(w.origin(),w.destination()))if(codes.stream().noneMatch(r->code.equals(r.get("code"))))throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Sân bay chưa có trong hệ thống.");
   var matches=ranked(w.date(),w.origin(),w.destination(),"departure",w.fromTime(),w.toTime(),w.maxPrice());
   if(!matches.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Đã có chuyến phù hợp. Hãy chọn ngay trong danh sách kết quả.");
   var existing=w.maxPrice()==null
     ? commerce.rows("SELECT * FROM flight_watches WHERE user_id=? AND origin=? AND destination=? AND travel_date=? AND from_time=? AND to_time=? AND max_price IS NULL AND status='ACTIVE'",user,w.origin(),w.destination(),w.date(),w.fromTime(),w.toTime())
     : commerce.rows("SELECT * FROM flight_watches WHERE user_id=? AND origin=? AND destination=? AND travel_date=? AND from_time=? AND to_time=? AND max_price=? AND status='ACTIVE'",user,w.origin(),w.destination(),w.date(),w.fromTime(),w.toTime(),w.maxPrice());
   if(!existing.isEmpty())return existing.get(0);
   db.update("INSERT INTO flight_watches(user_id,origin,destination,travel_date,from_time,to_time,max_price) VALUES(?,?,?,?,?,?,?)",user,w.origin(),w.destination(),w.date(),w.fromTime(),w.toTime(),w.maxPrice());
   return commerce.rows("SELECT * FROM flight_watches WHERE user_id=? AND status='ACTIVE' ORDER BY id DESC",user).get(0);
 }
 public List<Map<String,Object>> watches(long user){return commerce.rows("SELECT * FROM flight_watches WHERE user_id=? ORDER BY id DESC",user);}
 @Transactional public void cancel(long user,long id){if(db.update("UPDATE flight_watches SET status='CANCELLED' WHERE id=? AND user_id=? AND status='ACTIVE'",id,user)!=1)throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy lịch chờ đang mở.");}
 // Gọi định kỳ hoặc ngay sau khi admin tạo/cập nhật lịch. UPDATE có điều kiện ngăn gửi trùng.
 @Transactional public int matchPending(){
   var cutoff=OffsetDateTime.now().plusHours(1).atZoneSameInstant(CommerceSupport.ZONE);
   db.update("UPDATE flight_watches SET status='EXPIRED' WHERE status='ACTIVE' AND (travel_date<? OR (travel_date=? AND to_time<?))",cutoff.toLocalDate(),cutoff.toLocalDate(),cutoff.toLocalTime());
   var rows=commerce.rows("SELECT w.id,w.user_id,f.id AS flight_id,f.code,f.origin,f.destination,f.departure FROM flight_watches w JOIN flights f ON f.origin=w.origin AND f.destination=w.destination WHERE w.status='ACTIVE' AND f.status IN ('SCHEDULED','DELAYED') AND f.seats>0 AND (w.max_price IS NULL OR f.price<=w.max_price) AND f.departure>=? ORDER BY w.id,f.departure",OffsetDateTime.now().plusHours(1));
   int count=0;Set<Long> sent=new HashSet<>();
   for(var r:rows){long id=((Number)r.get("id")).longValue();if(sent.contains(id))continue;
     var local=OffsetDateTime.parse(r.get("departure").toString()).atZoneSameInstant(CommerceSupport.ZONE);
     // Query lại giờ từ bản đăng ký để tránh lệch timezone khi database khác nhau.
     var window=commerce.rows("SELECT from_time,to_time,travel_date,max_price FROM flight_watches WHERE id=? AND status='ACTIVE'",id);if(window.isEmpty())continue;
     LocalTime start=LocalTime.parse(window.get(0).get("fromTime").toString()),end=LocalTime.parse(window.get(0).get("toTime").toString());
     if(!local.toLocalDate().toString().equals(window.get(0).get("travelDate").toString())||local.toLocalTime().isBefore(start)||local.toLocalTime().isAfter(end))continue;
     if(db.update("UPDATE flight_watches SET status='MATCHED',matched_flight_id=?,matched_at=CURRENT_TIMESTAMP WHERE id=? AND status='ACTIVE'",r.get("flightId"),id)==1){
       sent.add(id);
       var link="/flights?origin="+r.get("origin")+"&destination="+r.get("destination")+"&date="+local.toLocalDate()+"&from="+start+"&to="+end;
       if(window.get(0).get("maxPrice")!=null)link+="&maxPrice="+window.get(0).get("maxPrice");
       commerce.notify(((Number)r.get("userId")).longValue(),"FLIGHT","Đã có chuyến bay phù hợp",r.get("code")+" · "+r.get("origin")+" → "+r.get("destination")+" khởi hành "+local.toLocalDate()+" lúc "+local.toLocalTime()+". Mở trang đặt vé để xem giá và ghế hiện tại.",link);
       count++;
     }
   }
   return count;
 }
 @Transactional public Map<String,Object> review(long user,long bookingId,FlightReview r){
   var booked=commerce.rows("SELECT b.id,b.flight_id,f.departure,f.arrival,f.origin,f.destination FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.id=? AND b.user_id=? AND b.status='CONFIRMED' AND f.arrival<CURRENT_TIMESTAMP AND EXISTS(SELECT 1 FROM payments p WHERE p.booking_id=b.id AND p.status='SUCCEEDED') FOR UPDATE",bookingId,user);
   if(booked.isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Chỉ đánh giá chặng bay của bạn sau khi bay và thanh toán thành công.");
   if(!commerce.rows("SELECT id FROM flight_reviews WHERE booking_id=?",bookingId).isEmpty())throw new ResponseStatusException(HttpStatus.CONFLICT,"Chặng bay này đã được đánh giá.");
   db.update("INSERT INTO flight_reviews(booking_id,flight_id,user_id,rating,comfort_rating,comment,public_comment) VALUES(?,?,?,?,?,?,?)",bookingId,booked.get(0).get("flightId"),user,r.rating(),r.comfortRating(),r.comment().strip(),r.publicComment()&&!r.comment().isBlank());
   return commerce.rows("SELECT * FROM flight_reviews WHERE booking_id=?",bookingId).get(0);
 }
 public Map<String,Object> reviewFor(long user,long bookingId){
   var booked=commerce.rows("SELECT b.id,f.arrival,b.status FROM flight_bookings b JOIN flights f ON f.id=b.flight_id WHERE b.id=? AND b.user_id=?",bookingId,user);
   if(booked.isEmpty())throw new ResponseStatusException(HttpStatus.NOT_FOUND,"Không tìm thấy vé thuộc tài khoản.");
   var review=commerce.rows("SELECT * FROM flight_reviews WHERE booking_id=?",bookingId);
   return Map.of("eligible",booked.get(0).get("status").equals("CONFIRMED")&&OffsetDateTime.parse(booked.get(0).get("arrival").toString()).isBefore(OffsetDateTime.now())&&db.queryForObject("SELECT COUNT(*) FROM payments WHERE booking_id=? AND status='SUCCEEDED'",Integer.class,bookingId)>0,"review",review.isEmpty()?Map.of():review.get(0));
 }
 public List<Map<String,Object>> adminReviews(){return commerce.rows("SELECT r.*,u.display_name AS customer_name,f.code AS flight_code,f.origin,f.destination,f.departure FROM flight_reviews r JOIN app_users u ON u.id=r.user_id JOIN flights f ON f.id=r.flight_id ORDER BY r.created_at DESC LIMIT 300");}
}
