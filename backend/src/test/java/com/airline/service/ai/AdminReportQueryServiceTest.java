package com.airline.service.ai;

import com.airline.dto.ai.AiDtos.AdminChat;
import com.airline.service.ai.AdminReportQueryService;
import java.time.*;
import java.util.*;
import org.junit.jupiter.api.*;
import org.springframework.web.server.ResponseStatusException;
import static org.junit.jupiter.api.Assertions.*;

/** Thời gian/chủ đề được xác định trên backend ngay cả khi model không khả dụng. */
class AdminReportQueryServiceTest {
  final AdminReportQueryService service=new AdminReportQueryService();
  final LocalDate from=LocalDate.of(2026,10,1),to=LocalDate.of(2026,10,7);
  private AdminReportQueryService.Query resolve(String message,Object history) {
    return service.resolve(new AdminChat(message,null,from,to),history,to);
  }
  @Test void septemberFollowUpKeepsBestSellingRouteTopicAndFreshPeriod() {
    var q=resolve("tháng 9 đi",List.of(Map.of("role","user","message","Tuyến bay nào bán chạy nhất?"),Map.of("role","assistant","message","Kỳ tháng 10")));
    assertEquals(LocalDate.of(2026,9,1),q.from());assertEquals(LocalDate.of(2026,9,30),q.to());assertEquals("ROUTES",q.focus());assertTrue(q.followUp());assertEquals("QUESTION",q.periodSource());
    assertEquals(LocalDate.of(2026,8,1),q.comparisonFrom());assertEquals(LocalDate.of(2026,8,31),q.comparisonTo());
  }
  @Test void dateOnlyChainFindsTheLastActualTopicAndSupportsNoWhitespaceMonth() {
    var q=resolve("tháng9 đi",List.of(Map.of("role","user","message","Phân tích xu hướng phát triển web"),Map.of("role","user","message","tháng 8 đi")));
    assertEquals("TREND",q.focus());assertTrue(q.followUp());assertEquals(9,q.from().getMonthValue());
  }
  @Test void monthWithoutNumberMeansCurrentMonthForDriverIncome() {
    var q=resolve("tài xế có thu nhập cao nhất tháng",List.of());assertEquals(from,q.from());assertEquals(to,q.to());assertEquals("DRIVER_EARNINGS",q.focus());
    assertEquals(LocalDate.of(2026,9,1),q.comparisonFrom());assertEquals(LocalDate.of(2026,9,7),q.comparisonTo());
  }
  @Test void explicitYearAndQuarterOverrideSelection() {
    var q=resolve("Doanh thu quý 3 năm 2025",List.of());assertEquals(LocalDate.of(2025,7,1),q.from());assertEquals(LocalDate.of(2025,9,30),q.to());
    var month=resolve("Thu nhập tài xế tháng 9/2025",List.of());assertEquals(LocalDate.of(2025,9,1),month.from());assertEquals(LocalDate.of(2025,9,30),month.to());
  }
  @Test void vietnameseAndIsoDateRangesAreExact() {
    var q=resolve("Doanh thu từ 02/09/2026 đến 15/09/2026",List.of());assertEquals(LocalDate.of(2026,9,2),q.from());assertEquals(LocalDate.of(2026,9,15),q.to());
    var iso=resolve("Doanh thu từ 2026-09-02 đến 2026-09-15",List.of());assertEquals(q.from(),iso.from());assertEquals(q.to(),iso.to());
  }
  @Test void explicitTwoMonthsProduceTwoKnownRanges() {
    var q=resolve("So sánh tháng 9 với tháng 10 năm 2026",List.of(Map.of("role","user","message","Phân tích xu hướng phát triển web")));
    assertEquals(from,q.from());assertEquals(to,q.to());assertEquals(LocalDate.of(2026,9,30),q.comparisonTo());assertEquals("TREND",q.focus());
  }
  @Test void relativeDaysAndWeeksUseVietnamToday() {
    assertEquals(LocalDate.of(2026,9,1),resolve("doanh thu tháng trước",List.of()).from());
    assertEquals(LocalDate.of(2026,10,1),resolve("doanh thu 7 ngày qua",List.of()).from());
    assertEquals(LocalDate.of(2026,10,5),resolve("doanh thu tuần này",List.of()).from());
    assertEquals(LocalDate.of(2026,10,6),resolve("doanh thu hôm qua",List.of()).from());
    var annual=resolve("xu hướng năm nay",List.of());assertEquals(LocalDate.of(2025,1,1),annual.comparisonFrom());assertEquals(LocalDate.of(2025,10,7),annual.comparisonTo());
  }
  @Test void noDateUsesManualSelectionAndInvalidPeriodsDoNotRunSql() {
    var q=resolve("Tuyến nào bán chạy?",List.of());assertEquals("SELECTION",q.periodSource());assertEquals(from,q.from());
    for(String invalid:List.of("tháng 13","tháng2026","quý 13","quý 5 năm 2026","từ 30/09/2026 đến 01/09/2026","từ 01/01/2024 đến 01/01/2026","tháng 9 năm 2300","31/02/2026"))assertThrows(ResponseStatusException.class,()->resolve(invalid,List.of()),invalid);
  }
}
