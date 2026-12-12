package com.airline.service.ai;

import com.airline.dto.ai.AiDtos.AdminChat;
import java.text.Normalizer;
import java.time.*;
import java.time.temporal.*;
import java.util.*;
import java.util.regex.*;
import org.springframework.stereotype.Service;
import static com.airline.service.common.CommerceSupport.*;
import static org.springframework.http.HttpStatus.BAD_REQUEST;

/** Hiểu các kỳ báo cáo thông dụng trước khi đọc SQL; không dùng model để tạo SQL hoặc quyền truy cập. */
@Service
public class AdminReportQueryService {
  public record Range(LocalDate from,LocalDate to) {}
  public record Query(String question,String effectiveQuestion,String focus,LocalDate from,LocalDate to,
    LocalDate comparisonFrom,LocalDate comparisonTo,String periodSource,boolean followUp,String notice) {}
  private static final Pattern MONTH=Pattern.compile("\\bthang\\s*(\\d{1,2})(?:\\s*[/.-]\\s*(\\d{4})|\\s+(?:nam\\s+)?(\\d{4}))?(?![0-9])");
  private static final Pattern DATES=Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2}|\\d{1,2}/\\d{1,2}/\\d{4})\\b");
  private static final Pattern QUARTER=Pattern.compile("\\bquy\\s+(\\d)(?:\\s+(?:nam\\s+)?(\\d{4}))?\\b");
  private static final Pattern YEAR=Pattern.compile("\\bnam\\s+(\\d{4})\\b");
  private static final Pattern RECENT=Pattern.compile("\\b(\\d{1,3})\\s+ngay\\s+(?:qua|gan nhat)\\b");
  static String plain(String s) { return Normalizer.normalize(s.toLowerCase(Locale.ROOT),Normalizer.Form.NFD).replaceAll("\\p{M}","").replace('đ','d').replaceAll("\\s+"," ").strip(); }

  public Query resolve(AdminChat request,Object history) { return resolve(request,history,today()); }
  // today truyền riêng cho kiểm thử ngày tương đối; nghiệp vụ thực luôn dùng múi giờ Việt Nam.
  @SuppressWarnings("unchecked")
  Query resolve(AdminChat request,Object history,LocalDate today) {
    String text=plain(request.message());
    int referenceYear=request.from()==null?today.getYear():request.from().getYear();
    Range selected=new Range(request.from()==null?today.minusDays(29):request.from(),request.to()==null?today:request.to());
    Range range=null,compare=null;String remainder=text;
    try {
      var dates=DATES.matcher(text);var values=new ArrayList<LocalDate>();
      while(dates.find())values.add(date(dates.group()));
      if(values.size()>2)throw new IllegalArgumentException();
      if(!values.isEmpty()) { range=new Range(values.get(0),values.get(values.size()-1));remainder=DATES.matcher(text).replaceAll(""); }
      if(range==null) {
        var months=MONTH.matcher(text);var periods=new ArrayList<Range>();
        while(months.find()) {
          String year=months.group(2)==null?months.group(3):months.group(2);
          periods.add(month(YearMonth.of(year==null?referenceYear:Integer.parseInt(year),Integer.parseInt(months.group(1))),today));
        }
        if(periods.size()>2)throw new IllegalArgumentException();
        if(!periods.isEmpty()) { range=periods.get(periods.size()-1);if(periods.size()==2)compare=periods.get(0);remainder=MONTH.matcher(text).replaceAll(""); }
      }
      if(range==null) {
        String phrase=null;
        if(text.contains("thang truoc")){range=month(YearMonth.from(today).minusMonths(1),today);phrase="thang truoc";}
        else if(text.contains("thang nay")){range=month(YearMonth.from(today),today);phrase="thang nay";}
        else if(text.contains("tuan truoc")){var monday=today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).minusWeeks(1);range=new Range(monday,monday.plusDays(6));phrase="tuan truoc";}
        else if(text.contains("tuan nay")){range=new Range(today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)),today);phrase="tuan nay";}
        else if(text.contains("hom qua")){range=new Range(today.minusDays(1),today.minusDays(1));phrase="hom qua";}
        else if(text.contains("hom nay")){range=new Range(today,today);phrase="hom nay";}
        else if(text.contains("nam truoc")){range=year(today.getYear()-1,today);phrase="nam truoc";}
        else if(text.contains("nam nay")){range=year(today.getYear(),today);phrase="nam nay";}
        if(phrase!=null) {remainder=text.replace(phrase,"");if(phrase.startsWith("nam "))compare=previousYear(range);}
      }
      if(range==null) {
        var quarter=QUARTER.matcher(text);var recent=RECENT.matcher(text);var year=YEAR.matcher(text);
        if(quarter.find()) {
          int q=Integer.parseInt(quarter.group(1));if(q<1||q>4)throw new IllegalArgumentException();
          int y=quarter.group(2)==null?referenceYear:Integer.parseInt(quarter.group(2));
          var first=LocalDate.of(y,(q-1)*3+1,1);var last=first.plusMonths(3).minusDays(1);
          range=new Range(first,clip(first,last,today));remainder=quarter.replaceAll("");
        } else if(recent.find()) { int n=Integer.parseInt(recent.group(1));if(n<1||n>366)throw new IllegalArgumentException();range=new Range(today.minusDays(n-1),today);remainder=recent.replaceAll(""); }
        else if(year.find()){range=year(Integer.parseInt(year.group(1)),today);compare=previousYear(range);remainder=year.replaceAll("");}
      }
      // "thu nhập cao nhất tháng" là tháng hiện tại; tháng/năm cụ thể ở trên luôn được ưu tiên.
      if(range==null && text.matches(".*\\b(?:thang|quy|nam)\\s*\\d.*"))throw new IllegalArgumentException();
      if(range==null && text.matches(".*(?:cao nhat|hang dau) thang\\s*(?:nay)?[.!?]*")) {range=month(YearMonth.from(today),today);remainder=text.replaceAll("thang\\s*(?:nay)?[.!?]*$","");}
      boolean fromQuestion=range!=null;
      if(range==null)range=selected;
      validate(range);if(compare!=null)validate(compare);
      boolean followUp=fromQuestion && filler(remainder).isBlank();
      String effective=request.message();
      if(followUp && history instanceof List<?> list) {
        for(int i=list.size()-1;i>=0;i--) {
          var turn=(Map<String,Object>)list.get(i);
          if(!"user".equals(turn.get("role")))continue;
          String previous=Objects.toString(turn.get("message"),"");
          // Chỉ kế thừa chủ đề có nội dung; không tự kế thừa một chuỗi câu chỉ đổi tháng.
          if(!"GENERAL".equals(focus(previous))) {effective=previous;break;}
        }
      }
      if(compare==null)compare=previous(range);
      String notice=fromQuestion?"Đã lấy kỳ báo cáo từ câu hỏi: "+range.from()+" → "+range.to()+".":"Dùng khoảng ngày trên bộ chọn: "+range.from()+" → "+range.to()+".";
      if(followUp)notice+=" Tiếp nối chủ đề trong hội thoại hiện tại.";
      if(range.to().equals(today))notice+=" Ngày hôm nay chưa kết thúc; số liệu cập nhật tới lúc lấy báo cáo.";
      return new Query(request.message(),effective,focus(effective),range.from(),range.to(),compare.from(),compare.to(),fromQuestion?"QUESTION":"SELECTION",followUp,notice);
    } catch(DateTimeException|IllegalArgumentException e) {throw error(BAD_REQUEST,"Kỳ báo cáo chưa hợp lệ. Dùng tháng 1–12, quý 1–4, năm 2000–2200 hoặc từ DD/MM/YYYY đến DD/MM/YYYY; tối đa 366 ngày.");}
  }
  private static String filler(String text) {return text.replaceAll("\\b(?:xem|cho|toi|doi|sang|con|lay|bao cao|tu|den|di|nhe|nha|va|voi|so sanh|thi|sao)\\b","").replaceAll("[^a-z0-9]","");}
  private static LocalDate date(String s) {
    if(s.contains("/")){var a=s.split("/");return LocalDate.of(Integer.parseInt(a[2]),Integer.parseInt(a[1]),Integer.parseInt(a[0]));}return LocalDate.parse(s);
  }
  private static LocalDate clip(LocalDate first,LocalDate last,LocalDate today) {return !first.isAfter(today)&&last.isAfter(today)?today:last;}
  private static Range month(YearMonth ym,LocalDate today) {return new Range(ym.atDay(1),clip(ym.atDay(1),ym.atEndOfMonth(),today));}
  private static Range year(int y,LocalDate today) {var first=LocalDate.of(y,1,1);return new Range(first,clip(first,LocalDate.of(y,12,31),today));}
  private static Range previousYear(Range r) {var endMonth=YearMonth.of(r.to().getYear()-1,r.to().getMonthValue());return new Range(r.from().minusYears(1),endMonth.atDay(Math.min(r.to().getDayOfMonth(),endMonth.lengthOfMonth())));}
  private static void validate(Range r) {if(r.to().isBefore(r.from())||ChronoUnit.DAYS.between(r.from(),r.to())>365||r.from().getYear()<2000||r.to().getYear()>2200)throw new IllegalArgumentException();}
  // Kỳ bắt đầu ngày 1 cùng tháng: so tháng trước tới cùng ngày; tháng đủ thì so cả tháng trước.
  public static Range previous(Range r) {
    // So quý đủ với quý liền trước, năm đủ với năm trước; số ngày khác nhau được ghi rõ ở nguồn.
    if(r.from().getDayOfMonth()==1 && (r.from().getMonthValue()-1)%3==0 && r.to().equals(r.from().plusMonths(3).minusDays(1)))
      return new Range(r.from().minusMonths(3),r.from().minusDays(1));
    if(r.from().getDayOfYear()==1 && r.to().equals(LocalDate.of(r.from().getYear(),12,31)))
      return new Range(r.from().minusYears(1),LocalDate.of(r.from().getYear()-1,12,31));
    if(r.from().getDayOfMonth()==1 && YearMonth.from(r.from()).equals(YearMonth.from(r.to()))) {
      var ym=YearMonth.from(r.from()).minusMonths(1);
      return new Range(ym.atDay(1),r.to().equals(YearMonth.from(r.to()).atEndOfMonth())?ym.atEndOfMonth():ym.atDay(Math.min(r.to().getDayOfMonth(),ym.lengthOfMonth())));
    }
    long days=ChronoUnit.DAYS.between(r.from(),r.to())+1;return new Range(r.from().minusDays(days),r.from().minusDays(1));
  }
  public static String focus(String message) {
    String s=plain(message);
    if(s.contains("tai xe") && (s.contains("thu nhap")||s.contains("doanh thu")||s.contains("kiem tien")))return "DRIVER_EARNINGS";
    if(s.contains("tai xe"))return "DRIVER_QUALITY";
    if(s.contains("xu huong")||s.contains("phat trien")||s.contains("tang truong"))return "TREND";
    if(s.contains("tuyen")||(s.contains("bay")&&(s.contains("ban chay")||s.contains("ban nhieu"))))return "ROUTES";
    if(s.contains("combo")||s.contains("holiday"))return "HOLIDAYS";
    if(s.contains("khach hang")||s.contains("nguoi dung"))return "CUSTOMERS";
    if(s.contains("doanh thu")||s.contains("hoan tien")||s.contains("thuc thu"))return "REVENUE";
    if(s.contains("ton dong")||s.contains("can xu ly")||s.contains("van hanh"))return "OPERATIONS";
    return "GENERAL";
  }
}
