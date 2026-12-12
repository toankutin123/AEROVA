import { Link } from "react-router-dom";
import { money } from "../../data/personalization.js";
import AdminAiTrends from "./AdminAiTrends.jsx";
import { cities } from "../../data/commerce.js";
export const airportName = code => `${cities[code] || code} (${code})`;

function Section({ title, name, focus, children }) {
  return <details className="ai-fact-section" open={focus === "GENERAL" || focus === name}><summary><h3>{title}</h3></summary>{children}</details>;
}
/** Nguồn do backend tính, mở phần đúng câu hỏi và cho admin xem thêm các nguồn khác. */
export default function AdminAiFacts({ facts, focus = "GENERAL" }) {
  if (!facts) return null;
  const earnings = facts.driverEarnings, population = facts.driverPopulation;
  return <details className="ai-facts" open>
    <summary>▥ Số liệu kiểm chứng · {facts.from} → {facts.to}</summary>
    <small>Cập nhật {new Date(facts.generatedAt).toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" })} · giờ Việt Nam · {focus === "GENERAL" ? "báo cáo tổng hợp" : "mở nguồn theo câu hỏi"}</small>
    {facts.revenue != null && <div className="ai-fact-metrics">{[["Tổng thu", facts.grossRevenue], ["Hoàn tiền", facts.refunds], ["Thực thu", facts.revenue]].map(([label, value]) => <div key={label}><small>{label}</small><strong>{money(value || 0)}</strong></div>)}</div>}
    {facts.trends && <Section title="Xu hướng kinh doanh · so sánh giữa các kỳ" name="TREND" focus={focus === "REVENUE" ? "TREND" : focus}><AdminAiTrends trends={facts.trends} /></Section>}
    {earnings && <Section title="Doanh thu chuyến của tài xế · thu nhập demo" name="DRIVER_EARNINGS" focus={focus}>
      {earnings ? <><p className="ai-data-note">{earnings.notice}</p><div className="ai-fact-metrics">{[["Thu từ chuyến",earnings.totals.gross],["Hoàn trong kỳ",earnings.totals.refunds],["Thực thu chuyến",earnings.totals.revenue]].map(([label,value])=><div key={label}><small>{label}</small><strong>{money(value)}</strong></div>)}</div>
        <p>{earnings.totals.paidTrips} lượt thanh toán · {earnings.driversWithFinancialEvents} tài xế có giao dịch thu/hoàn trong kỳ.</p>
        <div className="ai-table-scroll"><table><thead><tr><th>Tài xế</th><th>Chuyến trả tiền</th><th>Tiền thu</th><th>Hoàn</th><th>Thực thu</th></tr></thead><tbody>{earnings.ranking.map(d=><tr key={d.driverId}><td><Link to={`/admin/drivers/${d.driverId}`}>{d.name} ↗</Link></td><td>{d.paidTrips}</td><td>{money(d.gross)}</td><td>{money(d.refunds)}</td><td><strong>{money(d.revenue)}</strong></td></tr>)}</tbody></table></div>
        {!earnings.ranking.length && <p>Chưa có khoản thanh toán/hoàn từ chuyến đã hoàn thành gắn với tài xế trong kỳ. Tài xế vẫn có thể tồn tại và có chuyến chưa trả tiền.</p>}</> : <p>Báo cáo lịch sử này chưa có nguồn thu nhập tài xế. Gửi câu hỏi mới để lấy số liệu cập nhật.</p>}
    </Section>}
    {facts.destinations && <Section title="Tuyến vé bán chạy · từ đâu đến đâu" name="ROUTES" focus={focus}>
      <div className="ai-table-scroll"><table><thead><tr><th>Tuyến bay</th><th>Hành khách</th><th>Booking chặng</th></tr></thead><tbody>{(facts.destinations || []).slice(0, 10).map(r => <tr key={`${r.origin}-${r.destination}`}><td>{airportName(r.origin)} → {airportName(r.destination)}</td><td>{r.passengers}</td><td>{r.bookings}</td></tr>)}</tbody></table></div>
      {!facts.destinations?.length && <p>Chưa có vé đã thanh toán phù hợp trong kỳ.</p>}
    </Section>}
    {(facts.poorDrivers || facts.drivers) && <Section title="Chất lượng tài xế · nhóm cần xem xét" name="DRIVER_QUALITY" focus={focus}>
      {population && <p>{population.registered} hồ sơ tài xế · {population.approved} đã duyệt · {population.withReviewsInPeriod} người có đánh giá trong kỳ. Không có đánh giá mới không có nghĩa không có tài xế.</p>}
      <div className="ai-table-scroll"><table><thead><tr><th>Tài xế</th><th>Điểm</th><th>Đánh giá</th><th>Lượt 1–2 sao</th></tr></thead><tbody>{(facts.poorDrivers || []).map(d => <tr key={d.driverId}><td><Link to={`/admin/drivers/${d.driverId}`}>{d.name} ↗</Link></td><td>{Number(d.average).toFixed(1)}/5</td><td>{d.reviews}</td><td>{d.lowCount}</td></tr>)}</tbody></table></div>
      {!facts.poorDrivers?.length && <p>Chưa có tài xế thuộc nhóm ít nhất 3 đánh giá và trung bình dưới 3/5 trong kỳ.</p>}
    </Section>}
    {facts.holidays && <Section title="Combo bán chạy" name="HOLIDAYS" focus={focus}>
      <div className="ai-table-scroll"><table><thead><tr><th>Combo</th><th>Đơn</th><th>Tiền thanh toán</th></tr></thead><tbody>{(facts.holidays || []).map(h => <tr key={h.packageId}><td><Link to={`/holidays/${h.packageId}`}>{h.packageId} ↗</Link></td><td>{h.orders}</td><td>{money(h.revenue)}</td></tr>)}</tbody></table></div>
      {!facts.holidays?.length && <p>Chưa có đơn combo phù hợp trong kỳ.</p>}
    </Section>}
    {facts.customers && <Section title="Khách hàng chi tiêu cao trong kỳ" name="CUSTOMERS" focus={focus}>
      <div className="ai-table-scroll"><table><thead><tr><th>Khách hàng</th><th>Thanh toán</th><th>Hoàn tiền</th><th>Thực chi</th><th>Lượt thanh toán</th></tr></thead><tbody>{(facts.customers || []).map((c, i) => <tr key={c.userId}><td>{i + 1}. {c.displayName}</td><td>{money(c.gross)}</td><td>{money(c.refunds)}</td><td><strong>{money(c.netSpend)}</strong></td><td>{c.transactions}</td></tr>)}</tbody></table></div>
      {!facts.customers?.length && <p>Chưa có khách hàng với thực chi dương trong kỳ đã chọn.</p>}
    </Section>}
    {facts.operations && <Section title="Công việc đang chờ xử lý · hiện tại toàn hệ thống" name="OPERATIONS" focus={focus}><div className="ai-operation-links">{[["Hồ sơ tài xế chờ duyệt","driversPending","/admin/drivers"],["Chuyến xe chờ tài xế","transfersWaiting","/admin/transfers"],["Chuyến hoàn thành chưa trả tiền","unpaidTransfers","/admin/transfers"],["Phản hồi đổi lịch cần xử lý","flightImpacts","/admin/flight-impacts"]].map(([label,key,url])=><Link key={key} to={url}><span>{label}</span><strong>{facts.operations[key] ?? "Chưa đo"} ↗</strong></Link>)}</div></Section>}
    <details className="ai-fact-section"><summary>Cách tính và giới hạn dữ liệu</summary>{Object.entries(facts.definitions || {}).map(([key, text]) => <p key={key}>{text}</p>)}<p>{facts.dailyNotice}</p></details>
  </details>;
}
