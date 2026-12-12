package com.airline.service.ai;

import com.airline.service.account.TravelHistoryService;
import com.airline.service.common.CommerceSupport;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

/** Ngữ cảnh cá nhân hóa chỉ đọc: tổng hợp lịch sử của chính khách, sau khi khách tự bật. */
@Service
public class AiTravelContextService {
  private final AiMemoryService memory;
  private final PreferenceService preferences;
  private final TravelHistoryService history;
  public AiTravelContextService(AiMemoryService memory,PreferenceService preferences,TravelHistoryService history) {
    this.memory=memory;this.preferences=preferences;this.history=history;
  }

  // Dùng cùng một snapshot cho UI xem trước và input AI; không chuyển nguyên đơn/vé sang provider.
  @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
  @SuppressWarnings("unchecked")
  public Map<String,Object> snapshot(long user) {
    if(!preferences.get(user).enabled() || !Boolean.TRUE.equals(memory.settings(user).historyEnabled()))
      return Map.of("enabled",false,"notice","Chưa dùng lịch sử chuyến đi: cần bật cá nhân hóa và lựa chọn dùng lịch sử riêng.");
    var journeys=history.journeys(user);
    var summary=(Map<String,Object>)journeys.get("summary");
    var out=new LinkedHashMap<String,Object>();
    out.put("enabled",true);
    out.put("generatedAt",OffsetDateTime.now(CommerceSupport.ZONE).toString());
    out.put("summary",Map.of("flightSpend",summary.get("flightSpend"),"holidaySpend",summary.get("holidaySpend"),
      "totalSpend",summary.get("totalSpend"),"completedFlights",summary.get("completedFlights"),"completedHolidays",summary.get("completedHolidays")));
    out.put("routes",journeys.get("routes")); // Tối đa 5 tuyến đã hoàn thành, có origin → destination.
    out.put("monthly",journeys.get("monthly")); // Sáu tháng gần nhất, theo giờ Việt Nam.
    var counts=new TreeMap<String,Integer>();
    for(var order:(List<Map<String,Object>>)journeys.get("holidays")) {
      if(Boolean.TRUE.equals(order.get("completed")) && order.get("destination")!=null)
        counts.merge(order.get("destination").toString(),1,Integer::sum);
    }
    out.put("holidayDestinations",counts.entrySet().stream()
      .sorted(Map.Entry.<String,Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
      .limit(5).map(e->Map.of("destination",e.getKey(),"trips",e.getValue())).toList());
    out.put("notice","Lịch sử toàn bộ tài khoản: chi tiêu vé/combo đã thanh toán trừ hoàn tiền; xu hướng chỉ tính chuyến đã hoàn thành. Chi tiêu tổng không phải ngân sách của chuyến tiếp theo. Không gửi tên khách, liên hệ, mã vé, PNR hay thông tin giấy tờ. Đây là ngữ cảnh gợi ý, không tự lưu thành sở thích.");
    return out;
  }
}
