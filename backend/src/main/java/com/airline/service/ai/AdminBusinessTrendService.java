package com.airline.service.ai;

import com.airline.service.analytics.AnalyticsService;
import com.airline.service.common.CommerceSupport;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import org.springframework.stereotype.Service;
import static com.airline.service.common.CommerceSupport.ZONE;

/** So sánh hoạt động kinh doanh theo kỳ bằng số liệu thật, không suy diễn traffic hay lợi nhuận. */
@Service
public class AdminBusinessTrendService {
  private final AnalyticsService analytics;
  private final CommerceSupport data;
  public AdminBusinessTrendService(AnalyticsService analytics,CommerceSupport data){this.analytics=analytics;this.data=data;}
  private static final String RECEIPTS="""
    SELECT user_id,paid_at FROM payments WHERE status='SUCCEEDED'
    UNION ALL SELECT user_id,paid_at FROM holiday_payments WHERE status='SUCCEEDED'
    """;
  private Map<String,Object> activity(LocalDate from,LocalDate to) {
    var start=from.atStartOfDay(ZONE).toOffsetDateTime();var end=to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
    return data.rows("SELECT COUNT(*) AS paid_transactions,COUNT(DISTINCT e.user_id) AS paying_accounts,COUNT(DISTINCT CASE WHEN EXISTS(SELECT 1 FROM ("+RECEIPTS+") old WHERE old.user_id=e.user_id AND old.paid_at<?) THEN e.user_id ELSE NULL END) AS returning_accounts FROM ("+RECEIPTS+") e WHERE e.paid_at>=? AND e.paid_at<?",start,start,end).get(0);
  }
  private long n(Map<String,Object> m,String key){return ((Number)m.getOrDefault(key,0)).longValue();}
  @SuppressWarnings("unchecked")
  private Map<String,Object> period(Map<String,Object> report) {
    LocalDate from=LocalDate.parse(report.get("from").toString()),to=LocalDate.parse(report.get("to").toString());
    var result=new LinkedHashMap<String,Object>(activity(from,to));
    for(String key:List.of("grossRevenue","refunds","revenue","orders","newUsers"))result.put(key,report.get(key));
    long cancelled=((List<Map<String,Object>>)report.get("orderStatuses")).stream().filter(r->"CANCELLED".equals(r.get("status"))).mapToLong(r->n(r,"orders")).sum();
    long days=ChronoUnit.DAYS.between(from,to)+1;
    result.put("from",from.toString());result.put("to",to.toString());result.put("days",days);
    result.put("cancelledOrders",cancelled);
    result.put("averageDailyRevenue",Math.round(n(result,"revenue")/(double)days));
    result.put("refundToReceiptsPercent",n(result,"grossRevenue")<=0?null:Math.round(n(result,"refunds")*10000.0/n(result,"grossRevenue"))/100.0);
    result.put("services",report.get("services"));
    return result;
  }
  // So cả khoảng đã chọn, không chỉ 31 ngày chi tiết được đưa vào prompt cũ.
  @SuppressWarnings("unchecked")
  public Map<String,Object> compare(Map<String,Object> currentReport,LocalDate previousFrom,LocalDate previousTo) {
    var previousReport=(Map<String,Object>)analytics.analytics(previousFrom,previousTo);
    var current=period(currentReport);
    var previous=period(previousReport);
    var changes=new ArrayList<Map<String,Object>>();
    for(String key:List.of("grossRevenue","refunds","revenue","orders","newUsers","paidTransactions","payingAccounts","returningAccounts","averageDailyRevenue")) {
      long now=n(current,key),old=n(previous,key);var change=new LinkedHashMap<String,Object>();
      change.put("metric",key);change.put("current",now);change.put("previous",old);change.put("difference",now-old);
      change.put("percent",old<=0?null:Math.round((now-old)*10000.0/old)/100.0);changes.add(change);
    }
    var series=new TreeMap<LocalDate,Map<String,Object>>();
    long days=((Number)current.get("days")).longValue();String granularity=days<=31?"DAY":days<=93?"WEEK":"MONTH";
    for(var row:(List<Map<String,Object>>)currentReport.get("daily")) {
      var date=LocalDate.parse(row.get("date").toString());
      var bucket=granularity.equals("DAY")?date:granularity.equals("WEEK")?date.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)):date.withDayOfMonth(1);
      var aggregated=series.computeIfAbsent(bucket,k->{var m=new LinkedHashMap<String,Object>();m.put("from",date.toString());m.put("grossRevenue",0L);m.put("refunds",0L);m.put("revenue",0L);m.put("orders",0L);m.put("newUsers",0L);return m;});
      aggregated.put("to",date.toString());for(String key:List.of("grossRevenue","refunds","revenue","orders","newUsers"))aggregated.put(key,n(aggregated,key)+n(row,key));
    }
    var result=new LinkedHashMap<String,Object>();
    result.put("current",current);result.put("previous",previous);result.put("changes",changes);
    result.put("granularity",granularity);result.put("series",new ArrayList<>(series.values()));
    result.put("sampleNotice",n(current,"paidTransactions")<10?"Kỳ này có dưới 10 lượt thanh toán: mẫu nhỏ, chỉ mô tả tín hiệu quan sát được; chưa đủ để dự báo xu hướng dài hạn.":"Phân tích là quan sát trong các kỳ được chọn, không phải dự báo doanh thu tương lai.");
    result.put("durationNotice",n(current,"days")==n(previous,"days")?"Hai kỳ có cùng số ngày.":"Hai kỳ có số ngày khác nhau; xem thực thu bình quân/ngày khi so sánh tốc độ kinh doanh.");
    result.put("available",List.of("Doanh thu thu/hoàn/thực thu và bình quân ngày","Đơn tạo mới, tài khoản mới","Lượt thanh toán, tài khoản có thanh toán, tài khoản mua lại","Cơ cấu doanh thu vé/combo/xe và tuyến bán chạy"));
    result.put("unavailable",List.of("Lượt truy cập, phiên truy cập, tỷ lệ chuyển đổi truy cập → mua","Lợi nhuận, chi phí quảng cáo và hoa hồng","Dự báo tăng trưởng dài hạn được kiểm chứng"));
    return result;
  }
}
