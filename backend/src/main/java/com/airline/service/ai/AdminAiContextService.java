package com.airline.service.ai;

import com.airline.service.analytics.AnalyticsService;
import com.airline.service.common.CommerceSupport;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;
import java.time.*;
import java.util.*;
import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.*;

/** Tập công cụ chỉ đọc: câu SQL cố định, có tham số ngày. Model không được thực thi SQL. */
@Service
public class AdminAiContextService {
  private final AnalyticsService analytics;
  private final CommerceSupport data;
  private final JdbcTemplate db;
  private final AdminDriverReportService finances;
  private final AdminBusinessTrendService trends;
  public AdminAiContextService(AnalyticsService analytics,CommerceSupport data,JdbcTemplate db,AdminDriverReportService finances,AdminBusinessTrendService trends) { this.analytics=analytics;this.data=data;this.db=db;this.finances=finances;this.trends=trends; }
  // Kiểm tra thêm ở service để tránh gọi trực tiếp nội bộ làm lộ dữ liệu quản trị.
  public void requireAdmin(long user) {
    if(db.queryForObject("SELECT COUNT(*) FROM app_users WHERE id=? AND role='ADMIN' AND enabled=TRUE",Integer.class,user)!=1)
      throw error(FORBIDDEN,"Chỉ quản trị viên được dùng trợ lý quản trị.");
  }
  @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
  public Map<String,Object> snapshot(long admin,LocalDate from,LocalDate to) {
    return snapshot(admin,from,to,null,null);
  }
  @Transactional(readOnly=true,isolation=Isolation.REPEATABLE_READ)
  public Map<String,Object> snapshot(long admin,LocalDate from,LocalDate to,LocalDate compareFrom,LocalDate compareTo) {
    requireAdmin(admin);
    if(from==null)from=today().minusDays(29); if(to==null)to=today();
    @SuppressWarnings("unchecked") var all=(Map<String,Object>)analytics.analytics(from,to);
    var out=new LinkedHashMap<String,Object>();
    for(String key:List.of("from","to","generatedAt","timezone","users","newUsers","orders","grossRevenue","refunds","revenue","services","orderStatuses","operations","ratings","destinations"))out.put(key,all.get(key));
    // Lưu lượng input có giới hạn: tổng kỳ luôn đầy đủ, chi tiết ngày lấy 31 ngày cuối kỳ.
    var daily=(List<?>)all.get("daily"); out.put("daily",daily.subList(Math.max(0,daily.size()-31),daily.size()));
    out.put("dailyNotice","Chi tiết tối đa 31 ngày cuối kỳ; tổng doanh thu là toàn bộ khoảng ngày đã chọn.");
    var start=from.atStartOfDay(ZONE).toOffsetDateTime();var end=to.plusDays(1).atStartOfDay(ZONE).toOffsetDateTime();
    out.put("customers",analytics.customersInPeriod(from,to));
    var previous=AdminReportQueryService.previous(new AdminReportQueryService.Range(from,to));
    out.put("trends",trends.compare(all,compareFrom==null?previous.from():compareFrom,compareTo==null?previous.to():compareTo));
    out.put("driverEarnings",finances.report(start,end));
    // Xếp hạng combo theo số đơn đã thanh toán còn hiệu lực, không cộng đơn đã hoàn tiền.
    out.put("holidays",data.rows("""
      SELECT o.package_id,COUNT(*) AS orders,SUM(p.amount) AS revenue
      FROM holiday_orders o JOIN holiday_payments p ON p.holiday_order_id=o.id
      WHERE p.status='SUCCEEDED' AND p.refunded_at IS NULL AND o.status IN ('CONFIRMED','COMPLETED')
        AND p.paid_at>=? AND p.paid_at<?
      GROUP BY o.package_id ORDER BY orders DESC,revenue DESC,o.package_id LIMIT 10
      """,start,end));
    var drivers=data.rows("""
      SELECT u.id AS driver_id,u.display_name AS name,COUNT(r.id) AS reviews,
        ROUND(AVG(CAST(r.driver_rating AS DECIMAL(4,2))),2) AS average,
        SUM(CASE WHEN r.driver_rating<=2 THEN 1 ELSE 0 END) AS low_count
      FROM trip_reviews r JOIN app_users u ON u.id=r.driver_id
      WHERE r.created_at>=? AND r.created_at<?
      GROUP BY u.id,u.display_name ORDER BY average ASC,reviews DESC,u.id
      """,start,end);
    out.put("drivers",drivers.stream().limit(30).toList());
    long registered=db.queryForObject("SELECT COUNT(*) FROM driver_profiles",Long.class);
    long approved=db.queryForObject("SELECT COUNT(*) FROM driver_profiles WHERE status='APPROVED'",Long.class);
    out.put("driverCount",registered);
    out.put("driverPopulation",Map.of("registered",registered,"approved",approved,"withReviewsInPeriod",drivers.size()));
    out.put("poorDrivers",drivers.stream().filter(d->((Number)d.get("reviews")).intValue()>=3 && ((Number)d.get("average")).doubleValue()<3).limit(20).toList());
    out.put("definitions",Map.of("revenue","VND thực thu trừ tiền hoàn theo ngày phát sinh, Asia/Ho_Chi_Minh; môi trường demo nếu app đang bật demo",
      "destinations","Tuyến từ origin đến destination; xếp theo tổng hành khách của chặng vé CONFIRMED, thanh toán trong kỳ; mỗi chặng tính riêng, không phải số đơn khứ hồi",
      "drivers","drivers là tài xế có đánh giá phát sinh trong kỳ; drivers rỗng không có nghĩa không tồn tại tài xế hoặc không có doanh thu. driverPopulation phân biệt hồ sơ đăng ký, đã duyệt và người có đánh giá; nhóm cần xem xét có ít nhất 3 lượt và trung bình dưới 3/5",
      "driverEarnings","Doanh thu gắn với tài xế từ chuyến xe COMPLETED, payment SUCCEEDED; thu theo paid_at, hoàn theo refunded_at. revenue=gross-refunds; paidTrips là lượt thu tiền trong kỳ. Không cần có đánh giá. Chưa có dữ liệu hoa hồng, chi phí hay chi trả nên không khẳng định là lương/lợi nhuận thực nhận",
      "trends","So sánh hai kỳ ghi rõ from/to; % thay đổi chỉ có khi kỳ gốc dương, nếu 0/âm dùng chênh lệch tuyệt đối. Khi khác số ngày xem bình quân/ngày; hôm nay chưa kết thúc. Tài khoản mua lại có thanh toán trong kỳ và ít nhất một thanh toán trước kỳ. Đơn hủy là trạng thái hiện tại của đơn tạo trong kỳ. Tỷ lệ tiền hoàn/tiền thu là dòng tiền phát sinh trong kỳ, không phải tỷ lệ đơn cùng lứa hoàn. Phân tích kinh doanh vẫn thực hiện được dù thiếu traffic; không bịa conversion hoặc lợi nhuận",
      "holidays","Top 10 theo số đơn còn hiệu lực, đã thanh toán trong kỳ và chưa hoàn tiền; revenue là số tiền thanh toán của các đơn này",
      "customers","Top 10 tài khoản USER theo thực chi dương trong kỳ; gộp vé, xe và combo. gross là tiền thu, refunds là hoàn tiền phát sinh trong kỳ kể cả thanh toán ở kỳ trước; netSpend=gross-refunds. transactions là lượt thanh toán thành công, không phải số hành khách/đơn khứ hồi. Không gửi email, liên hệ hay giấy tờ."));
    return out;
  }
}
