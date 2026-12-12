package com.airline.service.ai;

import java.text.NumberFormat;
import java.util.*;
import org.springframework.stereotype.Service;

/** Báo cáo dự phòng đúng trọng tâm khi không có khóa/lượt AI hoặc nhà cung cấp tạm lỗi. */
@Service
public class AdminAiAnswerService {
  private static final Map<String,String> CITIES=Map.ofEntries(Map.entry("HAN","Hà Nội"),Map.entry("SGN","TP. Hồ Chí Minh"),Map.entry("DAD","Đà Nẵng"),Map.entry("PQC","Phú Quốc"),Map.entry("DLI","Đà Lạt"),Map.entry("HUI","Huế"),Map.entry("CXR","Nha Trang"),Map.entry("UIH","Quy Nhơn"),Map.entry("VCA","Cần Thơ"),Map.entry("HPH","Hải Phòng"),Map.entry("VDO","Vân Đồn"),Map.entry("VDH","Đồng Hới"),Map.entry("BMV","Buôn Ma Thuột"),Map.entry("VCL","Chu Lai"));
  private String money(Object n){return NumberFormat.getIntegerInstance(Locale.forLanguageTag("vi-VN")).format(n instanceof Number?n:0)+" ₫";}
  private String airport(Object code){String c=Objects.toString(code,"");return CITIES.getOrDefault(c,c)+" ("+c+")";}
  @SuppressWarnings("unchecked") private Map<String,Object> map(Object o){return (Map<String,Object>)o;}
  @SuppressWarnings("unchecked") private List<Map<String,Object>> rows(Object o){return (List<Map<String,Object>>)o;}
  public String answer(AdminReportQueryService.Query query,Map<String,Object> facts) {
    String header="Báo cáo "+facts.get("from")+" → "+facts.get("to")+" (giờ Việt Nam).\n\n";
    return header+switch(query.focus()) {
      case "DRIVER_EARNINGS" -> earnings(facts);
      case "TREND" -> trend(facts);
      case "ROUTES" -> routes(facts);
      case "DRIVER_QUALITY" -> quality(facts);
      case "CUSTOMERS" -> customers(facts);
      case "HOLIDAYS" -> holidays(facts);
      case "OPERATIONS" -> operations(facts);
      default -> "Tổng thu "+money(facts.get("grossRevenue"))+", hoàn tiền "+money(facts.get("refunds"))+", thực thu "+money(facts.get("revenue"))+".\n"+trend(facts);
    };
  }
  private String earnings(Map<String,Object> f) {
    var report=map(f.get("driverEarnings"));var ranking=rows(report.get("ranking"));
    if(ranking.isEmpty())return "Chưa có khoản thanh toán/hoàn tiền từ chuyến đã hoàn thành gắn với tài xế trong kỳ này. Hệ thống hiện có "+map(f.get("driverPopulation")).get("registered")+" hồ sơ tài xế; thiếu giao dịch trong kỳ không có nghĩa không tồn tại tài xế.\n"+report.get("notice");
    long best=((Number)ranking.get(0).get("revenue")).longValue();
    var leaders=ranking.stream().filter(r->((Number)r.get("revenue")).longValue()==best).map(r->r.get("name").toString()).toList();
    return "Doanh thu chuyến cao nhất trong bảng xếp hạng: "+String.join(", ",leaders)+" — "+money(best)+".\n"+report.get("notice")+"\nCăn cứ là sổ thanh toán chuyến xe, không phải số lượt đánh giá.";
  }
  private String trend(Map<String,Object> f) {
    var t=map(f.get("trends"));var c=map(t.get("current"));var p=map(t.get("previous"));
    long delta=((Number)c.get("revenue")).longValue()-((Number)p.get("revenue")).longValue();
    return "Xu hướng kinh doanh so với "+p.get("from")+" → "+p.get("to")+":\n"+
      "• Thực thu "+money(c.get("revenue"))+" so với "+money(p.get("revenue"))+"; chênh lệch "+money(delta)+".\n"+
      "• Đơn tạo mới "+c.get("orders")+" so với "+p.get("orders")+"; tài khoản mới "+c.get("newUsers")+" so với "+p.get("newUsers")+".\n"+
      "• Có "+c.get("paidTransactions")+" lượt thanh toán từ "+c.get("payingAccounts")+" tài khoản; "+c.get("returningAccounts")+" tài khoản đã từng thanh toán trước kỳ.\n"+
      "• Thực thu bình quân/ngày "+money(c.get("averageDailyRevenue"))+" so với "+money(p.get("averageDailyRevenue"))+".\n"+
      t.get("durationNotice")+" "+t.get("sampleNotice")+"\nCó thể phân tích hoạt động kinh doanh từ các số liệu này. Chưa đo lượt truy cập và chuyển đổi truy cập → mua nên chưa kết luận về traffic, UX hoặc tăng trưởng dài hạn. Ưu tiên đối chiếu nguyên nhân hoàn tiền và tuyến/combo bán chạy trước khi quyết định ưu đãi.";
  }
  private String routes(Map<String,Object> f) {
    var rows=rows(f.get("destinations"));
    if(rows.isEmpty())return "Chưa có chặng vé CONFIRMED đã thanh toán trong kỳ để xếp hạng tuyến.";
    long top=((Number)rows.get(0).get("passengers")).longValue();
    var leaders=rows.stream().filter(r->((Number)r.get("passengers")).longValue()==top).limit(10).map(r->airport(r.get("origin"))+" → "+airport(r.get("destination"))+": "+r.get("passengers")+" hành khách, "+r.get("bookings")+" booking chặng").toList();
    return "Tuyến có nhiều hành khách nhất trong kỳ:\n"+String.join("\n",leaders)+".\nMỗi chặng tính riêng; đây là số hành khách, không phải doanh thu. Mẫu nhỏ chỉ thể hiện thứ hạng quan sát trong kỳ, chưa đủ để khẳng định nhu cầu dài hạn.";
  }
  private String quality(Map<String,Object> f) {
    var poor=rows(f.get("poorDrivers"));
    if(poor.isEmpty())return "Chưa có tài xế đáp ứng đồng thời ít nhất 3 đánh giá và trung bình dưới 3/5 trong kỳ. Số tài xế có đánh giá mới: "+map(f.get("driverPopulation")).get("withReviewsInPeriod")+". Không có đánh giá mới không đồng nghĩa không có tài xế/chuyến hoặc chất lượng tốt/xấu. Xem hồ sơ và nhận xét trước khi góp ý.";
    return "Nhóm cần xem xét trong kỳ:\n"+String.join("\n",poor.stream().map(d->d.get("name")+": "+d.get("average")+"/5 trên "+d.get("reviews")+" lượt, "+d.get("lowCount")+" lượt 1–2 sao.").toList())+"\nĐối chiếu phản hồi cụ thể và trao đổi với tài xế; admin quyết định lời khen/góp ý, AI không tự xử lý.";
  }
  private String customers(Map<String,Object> f) {
    var rows=rows(f.get("customers"));if(rows.isEmpty())return "Chưa có tài khoản khách với thực chi dương trong kỳ để xếp hạng.";
    var top=rows.get(0);return "Khách có thực chi cao nhất: "+top.get("displayName")+" — "+money(top.get("netSpend"))+"; đã thu "+money(top.get("gross"))+", hoàn tiền phát sinh trong kỳ "+money(top.get("refunds"))+", "+top.get("transactions")+" lượt thanh toán.\nTop 10 gồm vé, xe và combo; đây là số liệu trong kỳ, không phải tổng chi tiêu trọn đời. Admin có thể xem bảng phát voucher để quyết định ưu đãi, AI không tự phát mã.";
  }
  private String holidays(Map<String,Object> f) {
    var rows=rows(f.get("holidays"));if(rows.isEmpty())return "Chưa có combo còn hiệu lực, đã thanh toán trong kỳ và chưa hoàn tiền để xếp hạng.";
    var top=rows.get(0);return "Combo dẫn đầu theo số đơn còn hiệu lực: "+top.get("packageId")+" — "+top.get("orders")+" đơn, tiền thanh toán "+money(top.get("revenue"))+".\nĐơn đã hoàn tiền bị loại khỏi bảng bán chạy; dòng tiền hoàn vẫn có trong tổng doanh thu. Xem nguồn trước khi quyết định ưu đãi hoặc mở thêm gói.";
  }
  private String operations(Map<String,Object> f) {
    var o=map(f.get("operations"));return "Công việc tồn đọng tại thời điểm lấy báo cáo (toàn hệ thống, không lọc theo ngày tạo đơn): "+o.get("driversPending")+" hồ sơ tài xế chờ duyệt, "+o.get("transfersWaiting")+" chuyến chờ tài xế, "+o.get("unpaidTransfers")+" chuyến hoàn thành chưa thanh toán, "+o.get("flightImpacts")+" phản hồi đổi lịch/chuyến cần xử lý.\nAdmin cần kiểm tra từng hồ sơ/đơn trước khi thay đổi; AI chỉ đọc và gợi ý.";
  }
}
