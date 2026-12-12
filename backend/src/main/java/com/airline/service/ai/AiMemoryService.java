package com.airline.service.ai;

import com.airline.dto.ai.AiDtos.MemorySettings;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import static org.springframework.http.HttpStatus.*;
import static com.airline.service.common.CommerceSupport.error;

/** Bộ nhớ dài hạn và lịch sử hội thoại. Mọi truy vấn đều kiểm tra chủ sở hữu và phạm vi. */
@Service
public class AiMemoryService {
  private final JdbcTemplate db;
  private final ObjectMapper json;
  public AiMemoryService(JdbcTemplate db,ObjectMapper json) { this.db=db; this.json=json; }
  // Khóa tài khoản để xác nhận/xóa/tắt ghi nhớ không xảy ra đồng thời trái ngược nhau.
  private void lock(long user) { db.queryForObject("SELECT id FROM app_users WHERE id=? FOR UPDATE",Long.class,user); }
  private String encode(Object value) { try { return json.writeValueAsString(value); } catch(Exception e) { throw new IllegalStateException(e); } }
  private Map<String,Object> decode(String value) {
    try { return json.readValue(value,new com.fasterxml.jackson.core.type.TypeReference<Map<String,Object>>(){}); }
    catch(Exception e) { throw new IllegalStateException("Dữ liệu hội thoại không hợp lệ",e); }
  }
  public MemorySettings settings(long user) {
    var rows=db.query("SELECT enabled,version,history_enabled FROM ai_memory_settings WHERE user_id=?",(rs,n)->new MemorySettings(rs.getBoolean(1),rs.getInt(2),rs.getBoolean(3)),user);
    return rows.isEmpty()?new MemorySettings(true,0,false):rows.get(0);
  }
  public List<Map<String,Object>> notes(long user) {
    return db.query("SELECT id,text,created_at FROM ai_travel_memories WHERE user_id=? ORDER BY created_at,id",
      (rs,n)->Map.<String,Object>of("id",rs.getString(1),"text",rs.getString(2),"createdAt",rs.getObject(3).toString()),user);
  }
  public Map<String,Object> memory(long user) { var s=settings(user); return Map.of("enabled",s.enabled(),"version",s.version(),"historyEnabled",s.historyEnabled(),"notes",notes(user)); }
  @Transactional public MemorySettings configure(long user,MemorySettings next) {
    lock(user); var old=settings(user);
    if(!old.version().equals(next.version()))throw error(CONFLICT,"Bộ nhớ đã thay đổi. Hãy tải lại.");
    boolean historyEnabled=next.historyEnabled()==null?old.historyEnabled():next.historyEnabled();
    if(db.update("UPDATE ai_memory_settings SET enabled=?,version=?,history_enabled=? WHERE user_id=?",next.enabled(),old.version()+1,historyEnabled,user)==0)
      db.update("INSERT INTO ai_memory_settings(user_id,enabled,version,history_enabled) VALUES(?,?,?,?)",user,next.enabled(),old.version()+1,historyEnabled);
    db.update("DELETE FROM ai_note_proposals WHERE user_id=?",user);
    return settings(user);
  }
  // Chỉ sở thích du lịch ngắn gọn được ghi nhớ; không lưu email, số giấy tờ, mã hoặc thông tin truy cập.
  private String safe(String text) {
    if(text==null||text.strip().isEmpty()||text.length()>500||text.matches("(?s).*([0-9]{6,}|@|sk-or-|https?://).*"))
      throw error(BAD_REQUEST,"Chỉ ghi nhớ sở thích du lịch, không dùng số liên hệ, giấy tờ hoặc thông tin truy cập.");
    String lower=text.toLowerCase(Locale.ROOT);
    if(List.of("mật khẩu","password","api key","apikey","căn cước","cccd","số thẻ","địa chỉ nhà").stream().anyMatch(lower::contains))
      throw error(BAD_REQUEST,"Thông tin này không phù hợp để lưu vào bộ nhớ du lịch.");
    return text.strip();
  }
  @Transactional public Object add(long user,String text) { lock(user); addLocked(user,text); return memory(user); }
  private void addLocked(long user,String text) {
    if(!settings(user).enabled())throw error(CONFLICT,"Bật bộ nhớ trước khi lưu sở thích.");
    text=safe(text);
    if(db.queryForObject("SELECT COUNT(*) FROM ai_travel_memories WHERE user_id=? AND text=?",Integer.class,user,text)>0)return;
    if(db.queryForObject("SELECT COUNT(*) FROM ai_travel_memories WHERE user_id=?",Integer.class,user)>=20)throw error(CONFLICT,"Bộ nhớ đã có 20 ghi chú. Xóa ghi chú cũ trước khi thêm.");
    db.update("INSERT INTO ai_travel_memories(id,user_id,text) VALUES(?,?,?)",UUID.randomUUID().toString(),user,text);
  }
  @Transactional public Object edit(long user,String id,String text) {
    lock(user); if(!settings(user).enabled())throw error(CONFLICT,"Bộ nhớ đang tắt.");
    if(db.update("UPDATE ai_travel_memories SET text=? WHERE id=? AND user_id=?",safe(text),id,user)==0)throw error(NOT_FOUND,"Không tìm thấy ghi chú.");
    db.update("DELETE FROM ai_note_proposals WHERE user_id=?",user); return memory(user);
  }
  @Transactional public void remove(long user,String id) {
    lock(user); if(db.update("DELETE FROM ai_travel_memories WHERE id=? AND user_id=?",id,user)==0)throw error(NOT_FOUND,"Không tìm thấy ghi chú.");
    db.update("DELETE FROM ai_note_proposals WHERE user_id=?",user);
  }
  @Transactional public void clear(long user) { lock(user); db.update("DELETE FROM ai_travel_memories WHERE user_id=?",user); db.update("DELETE FROM ai_note_proposals WHERE user_id=?",user); }
  // AI chỉ tạo đề xuất; người dùng xem và xác nhận trước khi lưu dài hạn.
  @Transactional public Object propose(long user,List<String> values) {
    lock(user); if(!settings(user).enabled()||values.isEmpty())return null;
    var cleaned=values.stream().limit(3).map(this::safe).distinct().toList();
    db.update("DELETE FROM ai_note_proposals WHERE user_id=? OR expires_at<?",user,OffsetDateTime.now());
    var id=UUID.randomUUID().toString();
    db.update("INSERT INTO ai_note_proposals(id,user_id,payload,expires_at) VALUES(?,?,?,?)",id,user,encode(Map.of("notes",cleaned)),OffsetDateTime.now().plusMinutes(30));
    return Map.of("id",id,"notes",cleaned);
  }
  @Transactional public Object confirm(long user,String id) {
    lock(user); var rows=db.queryForList("SELECT payload FROM ai_note_proposals WHERE id=? AND user_id=? AND expires_at>?",String.class,id,user,OffsetDateTime.now());
    if(rows.isEmpty())throw error(NOT_FOUND,"Đề xuất đã hết hạn hoặc không thuộc tài khoản này.");
    for(Object note:(List<?>)decode(rows.get(0)).get("notes"))addLocked(user,note.toString());
    db.update("DELETE FROM ai_note_proposals WHERE id=? AND user_id=?",id,user); return memory(user);
  }
  @Transactional public void reject(long user,String id) { lock(user); db.update("DELETE FROM ai_note_proposals WHERE id=? AND user_id=?",id,user); }
  public List<Map<String,Object>> conversations(long user,String scope) {
    return db.query("SELECT id,title,updated_at FROM ai_conversations WHERE user_id=? AND scope=? ORDER BY updated_at DESC LIMIT 50",
      (rs,n)->Map.<String,Object>of("id",rs.getString(1),"title",rs.getString(2),"updatedAt",rs.getObject(3).toString()),user,scope);
  }
  public void owned(long user,String id,String scope) {
    if(db.queryForObject("SELECT COUNT(*) FROM ai_conversations WHERE id=? AND user_id=? AND scope=?",Integer.class,id,user,scope)!=1)
      throw error(NOT_FOUND,"Không tìm thấy cuộc trò chuyện.");
  }
  @Transactional public String open(long user,String id,String scope,String title) {
    lock(user); if(id!=null) { owned(user,id,scope); return id; }
    if(db.queryForObject("SELECT COUNT(*) FROM ai_conversations WHERE user_id=? AND scope=?",Integer.class,user,scope)>=50)
      throw error(CONFLICT,"Đã có 50 hội thoại. Xóa hội thoại cũ để bắt đầu cuộc trò chuyện mới.");
    id=UUID.randomUUID().toString(); title=title.strip();
    db.update("INSERT INTO ai_conversations(id,user_id,scope,title) VALUES(?,?,?,?)",id,user,scope,title.substring(0,Math.min(90,title.length()))); return id;
  }
  public Map<String,Object> conversation(long user,String id,String scope) {
    owned(user,id,scope);
    var rows=db.query("SELECT role,payload FROM ai_messages WHERE conversation_id=? ORDER BY id",(rs,n)->{var m=decode(rs.getString(2));m.put("role",rs.getString(1));return m;},id);
    return Map.of("id",id,"messages",rows);
  }
  // Không tin history do client gửi: lấy vai trò/nội dung từ database của chính tài khoản.
  public Object history(long user,String id,String scope) {
    owned(user,id,scope);
    var rows=db.query("SELECT role,payload FROM ai_messages WHERE conversation_id=? ORDER BY id DESC LIMIT 12",
      (rs,n)->{String text=Objects.toString(decode(rs.getString(2)).get("message"),"");return Map.of("role",rs.getString(1),"message",text.substring(0,Math.min(6000,text.length())));},id);
    Collections.reverse(rows); return rows;
  }
  @Transactional public void finish(long user,String id,String scope,String message,Map<String,Object> reply) {
    lock(user); owned(user,id,scope);
    if(db.queryForObject("SELECT COUNT(*) FROM ai_messages WHERE conversation_id=?",Integer.class,id)>=200)throw error(CONFLICT,"Hội thoại đã đủ 100 lượt. Hãy bắt đầu hội thoại mới.");
    db.update("INSERT INTO ai_messages(conversation_id,role,payload) VALUES(?,'user',?)",id,encode(Map.of("message",message)));
    db.update("INSERT INTO ai_messages(conversation_id,role,payload) VALUES(?,'assistant',?)",id,encode(reply));
    db.update("UPDATE ai_conversations SET updated_at=CURRENT_TIMESTAMP WHERE id=?",id);
  }
  @Transactional public void deleteConversation(long user,String id,String scope) { lock(user); owned(user,id,scope); db.update("DELETE FROM ai_conversations WHERE id=? AND user_id=? AND scope=?",id,user,scope); }
  @Transactional public void deleteHistory(long user,String scope) { lock(user); db.update("DELETE FROM ai_conversations WHERE user_id=? AND scope=?",user,scope); }
}
