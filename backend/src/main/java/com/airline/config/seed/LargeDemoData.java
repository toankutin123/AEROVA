package com.airline.config.seed;

import com.airline.service.security.DocumentCrypto;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.*;
import java.util.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Bộ nạp dữ liệu lớn tùy chọn. Không có endpoint upload/SQL; chỉ đọc file demo đóng cùng ứng dụng. */
@Component
public class LargeDemoData {
  public static final String MARKER="aerova-vietnam-large-v1";
  private static final long BASE=10_000_000L;
  private static final Logger log=LoggerFactory.getLogger(LargeDemoData.class);
  private final JdbcTemplate db;
  private final ObjectMapper json;
  private final PasswordEncoder passwords;
  private final DocumentCrypto crypto;
  private final boolean enabled;
  // Danh sách bảng/cột cố định: dữ liệu không thể đưa một tên SQL tùy ý vào câu INSERT.
  private static final Map<String,String> COLUMNS=Map.ofEntries(
    Map.entry("app_users","id,display_name,email,password_hash,role,enabled,phone,created_at"),
    Map.entry("holiday_packages","id,payload,enabled"),
    Map.entry("driver_profiles","user_id,status,phone,vehicle_type,passenger_capacity,service_area,ready,encrypted_payload,submitted_at,reviewed_at,reviewed_by"),
    Map.entry("flights","id,code,origin,destination,departure,arrival,price,business_price,seats,status"),
    Map.entry("booking_orders","id,user_id,pnr,request_key,request_hash,status,total,expires_at,contact_name,contact_email,contact_phone,ticket_token,created_at,updated_at"),
    Map.entry("flight_bookings","id,user_id,flight_id,passengers,total,status,request_key,order_id,cabin,created_at"),
    Map.entry("booking_passengers","id,order_id,passenger_index,full_name,date_of_birth,gender,document_encrypted"),
    Map.entry("flight_seats","flight_id,seat_code,cabin,blocked,order_id"),
    Map.entry("passenger_seats","booking_id,passenger_index,seat_code"),
    Map.entry("flight_tickets","ticket_number,booking_id,passenger_index,issued_at"),
    Map.entry("transfer_requests","id,customer_id,driver_id,direction,airport,pickup_region,route_id,distance_km,fare_snapshot,pickup_date,pickup_time,pickup_address,dropoff_address,passengers,large_luggage,small_luggage,vehicle_type,contact_name,contact_phone,child_seat,note,price,status,pickup_code_hash,created_at,accepted_at,updated_at,driver_snapshot"),
    Map.entry("payments","id,user_id,booking_id,transfer_id,amount,method,status,reference,paid_at"),
    Map.entry("payment_refunds","id,payment_id,amount,fee,reference,refunded_at"),
    Map.entry("booking_events","id,order_id,event_type,message,created_at"),
    Map.entry("flight_reviews","id,booking_id,flight_id,user_id,rating,comfort_rating,comment,public_comment,created_at"),
    Map.entry("holiday_orders","id,user_id,request_key,request_payload,package_id,snapshot,total,status,contact_name,contact_email,contact_phone,departure_date,expires_at,created_at,updated_at"),
    Map.entry("holiday_payments","id,holiday_order_id,user_id,amount,method,status,reference,paid_at,refunded_at,refund_reference"),
    Map.entry("holiday_order_events","id,order_id,event_type,message,created_at"),
    Map.entry("holiday_reviews","id,order_id,user_id,rating,stay_rating,comment,created_at"),
    Map.entry("trip_reviews","id,transfer_id,customer_id,driver_id,driver_rating,quality_rating,comment,created_at"),
    Map.entry("driver_activity","id,driver_id,transfer_id,event_type,message,created_at")
  );
  public LargeDemoData(JdbcTemplate db,ObjectMapper json,PasswordEncoder passwords,DocumentCrypto crypto,
    @Value("${app.large-demo.enabled:false}") boolean enabled) {
    this.db=db;this.json=json;this.passwords=passwords;this.crypto=crypto;this.enabled=enabled;
  }
  // DemoData gọi sau các seed nhỏ. Giữ transaction để lỗi FK/khóa trùng không để lại nửa bộ mẫu.
  @Transactional
  public void seed() throws Exception {
    if(!enabled)return;
    db.queryForObject("SELECT id FROM transport_mutex WHERE id=1 FOR UPDATE",Integer.class);
    if(db.queryForObject("SELECT COUNT(*) FROM app_settings WHERE setting_key=?",Integer.class,MARKER)>0) {
      log.info("Bộ dữ liệu lớn đã nạp; bỏ qua để không nhân đôi hoặc ghi đè.");return;
    }
    Map<String,Object> data;
    try(var in=new ClassPathResource("demo/aerova-vietnam-large.json").getInputStream()) {
      data=json.readValue(in,new TypeReference<Map<String,Object>>(){});
    }
    importDataset(data);
  }
  /** Dùng cùng transaction trong kiểm thử. File/metadata sai bị từ chối trước mọi thay đổi. */
  @Transactional
  @SuppressWarnings("unchecked")
  public void importDataset(Map<String,Object> data) throws Exception {
    db.queryForObject("SELECT id FROM transport_mutex WHERE id=1 FOR UPDATE",Integer.class);
    if(db.queryForObject("SELECT COUNT(*) FROM app_settings WHERE setting_key=?",Integer.class,MARKER)>0)return;
    var manifest=(Map<String,Object>)data.get("manifest");
    if(!MARKER.equals(manifest.get("dataset"))||!Boolean.TRUE.equals(manifest.get("synthetic")))throw new IllegalArgumentException("Sai bộ dữ liệu mẫu.");
    var tables=(Map<String,List<Map<String,Object>>>)data.get("tables");
    if(!tables.keySet().equals(COLUMNS.keySet()))throw new IllegalArgumentException("Thiếu hoặc thừa bảng dữ liệu.");
    for(var entry:tables.entrySet()) {
      var allowed=new HashSet<>(List.of(COLUMNS.get(entry.getKey()).split(",")));
      for(var row:entry.getValue())if(!row.keySet().equals(allowed))throw new IllegalArgumentException("Sai cột mẫu tại "+entry.getKey());
    }
    var hashes=new HashMap<String,String>();
    boolean postgres=db.execute((java.sql.Connection c)->c.getMetaData().getDatabaseProductName().equals("PostgreSQL"));
    for(var entry:tables.entrySet()) {
      String table=entry.getKey();var rows=entry.getValue();
      if(table.equals("flight_seats")) { reserveSeats(rows,postgres);continue; }
      var columns=List.of(COLUMNS.get(table).split(","));
      String sql="INSERT INTO "+table+"("+String.join(",",columns)+") VALUES("+String.join(",",Collections.nCopies(columns.size(),"?"))+")";
      db.batchUpdate(sql,rows,500,(ps,row)->{
        for(int i=0;i<columns.size();i++) {
          String column=columns.get(i);Object value=row.get(column);
          if(value!=null) {
            if(column.equals("password_hash"))value=hashes.computeIfAbsent(value.toString(),passwords::encode);
            else if(column.equals("encrypted_payload")||column.equals("document_encrypted"))value=crypto.encrypt(value instanceof String?value.toString():encode(value));
            else if(column.endsWith("_at")||column.equals("departure")||column.equals("arrival"))value=OffsetDateTime.parse(value.toString());
            else if(Set.of("pickup_date","date_of_birth","departure_date").contains(column))value=LocalDate.parse(value.toString());
            else if(column.equals("pickup_time"))value=LocalTime.parse(value.toString());
            else if(value instanceof Map<?,?>||value instanceof List<?>)value=encode(value);
          }
          ps.setObject(i+1,value);
        }
      });
      log.info("Nạp mẫu {}: {} dòng",table,rows.size());
    }
    replaceLegacyPhotos();
    // PostgreSQL không tự tăng sequence khi INSERT có id rõ ràng. Không hạ sequence đang cao hơn max(id).
    if(postgres)for(var entry:COLUMNS.entrySet())if(entry.getValue().startsWith("id,")&&!entry.getKey().equals("holiday_packages")) {
      String table=entry.getKey();db.queryForObject("SELECT setval(pg_get_serial_sequence(?, 'id'), GREATEST((SELECT COALESCE(MAX(id),1) FROM "+table+"), COALESCE(pg_sequence_last_value(pg_get_serial_sequence(?, 'id')::regclass),1)), TRUE)",Long.class,table,table);
    }
    db.update("INSERT INTO app_settings(setting_key,setting_value) VALUES(?,?)",MARKER,manifest.get("anchorDate").toString());
    log.info("Hoàn tất bộ dữ liệu lớn; chỉ chèn thêm dữ liệu giả, không xóa dữ liệu hiện có.");
  }
  private String encode(Object value) {try{return json.writeValueAsString(value);}catch(Exception e){throw new IllegalArgumentException("Không mã hóa được JSON mẫu",e);}}
  // Khôi phục đủ 120 ghế theo sơ đồ V2, sau đó gán đúng ghế đã mua cho từng order.
  private void reserveSeats(List<Map<String,Object>> rows,boolean postgres) {
    String ranges=postgres?"generate_series(1,20) r(n)":"SYSTEM_RANGE(1,20) r(n)";
    db.update("INSERT INTO flight_seats(flight_id,seat_code,cabin,blocked,order_id) SELECT f.id,CONCAT(r.n,c.letter),CASE WHEN r.n<=3 THEN 'BUSINESS' ELSE 'ECONOMY' END,FALSE,NULL FROM flights f CROSS JOIN "+ranges+" CROSS JOIN (VALUES ('A'),('B'),('C'),('D'),('E'),('F')) c(letter) WHERE f.id IN (SELECT DISTINCT flight_id FROM flight_bookings WHERE id>? AND status='CONFIRMED')",BASE);
    db.batchUpdate("UPDATE flight_seats SET order_id=? WHERE flight_id=? AND seat_code=?",rows,500,(ps,row)->{ps.setObject(1,row.get("order_id"));ps.setObject(2,row.get("flight_id"));ps.setObject(3,row.get("seat_code"));});
  }
  // Nâng ảnh seed SVG cũ lên ảnh chụp thật; giữ mọi giá/nội dung chỉnh sửa và kiểm tra version.
  @SuppressWarnings("unchecked")
  private void replaceLegacyPhotos() {
    var photos=Map.of("hanoi","hanoi","saigon","saigon","hue","hue","nhatrang","nhatrang","quynhon","quynhon","cantho","cantho");
    for(var row:db.queryForList("SELECT id,payload,version FROM holiday_packages")) {
      var payload=new LinkedHashMap<>((Map<String,Object>)decode(row.get("payload").toString()));
      String image=Objects.toString(payload.get("image"),"");boolean changed=false;
      for(String slug:photos.keySet())if(image.equals("/holidays/"+slug+".svg")) {
        String path="/holidays/vietnam/"+photos.get(slug)+".jpg";payload.put("image",path);
        var gallery=(List<String>)payload.getOrDefault("gallery",List.of(image));payload.put("gallery",gallery.stream().map(p->p.equals(image)?path:p).toList());changed=true;
      }
      if(changed)db.update("UPDATE holiday_packages SET payload=?,version=version+1,updated_at=CURRENT_TIMESTAMP WHERE id=? AND version=?",encode(payload),row.get("id"),row.get("version"));
    }
  }
  private Object decode(String value){try{return json.readValue(value,Object.class);}catch(Exception e){throw new IllegalArgumentException("JSON combo không hợp lệ",e);}}
}
