package com.airline.service.ai;

import com.airline.service.common.CommerceSupport;
import java.time.OffsetDateTime;
import java.util.*;
import org.springframework.stereotype.Service;

/** Nguồn doanh thu chuyến của tài xế độc lập với đánh giá; không xem doanh thu là lương thực nhận. */
@Service
public class AdminDriverReportService {
  private final CommerceSupport data;
  public AdminDriverReportService(CommerceSupport data){this.data=data;}
  private static final String LEDGER="""
    SELECT t.driver_id,p.amount AS gross,CAST(0 AS BIGINT) AS refunds,1 AS receipts,p.paid_at AS occurred_at
    FROM payments p JOIN transfer_requests t ON t.id=p.transfer_id
    WHERE p.status='SUCCEEDED' AND t.driver_id IS NOT NULL AND t.status='COMPLETED'
    UNION ALL
    SELECT t.driver_id,CAST(0 AS BIGINT),r.amount,0,r.refunded_at
    FROM payment_refunds r JOIN payments p ON p.id=r.payment_id JOIN transfer_requests t ON t.id=p.transfer_id
    WHERE p.status='SUCCEEDED' AND t.driver_id IS NOT NULL AND t.status='COMPLETED'
    """;
  public Map<String,Object> report(OffsetDateTime start,OffsetDateTime end) {
    var rows=data.rows("SELECT u.id AS driver_id,u.display_name AS name,SUM(e.gross) AS gross,SUM(e.refunds) AS refunds,SUM(e.gross-e.refunds) AS revenue,SUM(e.receipts) AS paid_trips FROM ("+LEDGER+") e JOIN app_users u ON u.id=e.driver_id WHERE e.occurred_at>=? AND e.occurred_at<? GROUP BY u.id,u.display_name ORDER BY revenue DESC,paid_trips DESC,u.id",start,end);
    var totals=data.rows("SELECT COALESCE(SUM(gross),0) AS gross,COALESCE(SUM(refunds),0) AS refunds,COALESCE(SUM(gross-refunds),0) AS revenue,COALESCE(SUM(receipts),0) AS paid_trips FROM ("+LEDGER+") e WHERE e.occurred_at>=? AND e.occurred_at<?",start,end).get(0);
    return Map.of("ranking",rows.stream().limit(10).toList(),"driversWithFinancialEvents",rows.size(),"totals",totals,
      "notice","Thu nhập demo = doanh thu chuyến đã hoàn thành và thanh toán trừ hoàn tiền phát sinh trong kỳ. Đây là doanh thu gắn với tài xế, chưa trừ hoa hồng/chi phí và chưa có sổ chi trả lương. Không phụ thuộc việc khách đã đánh giá hay chưa; xếp hạng tối đa 10 người.");
  }
}
