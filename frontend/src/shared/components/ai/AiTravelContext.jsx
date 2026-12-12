import { Link } from "react-router-dom";
import { money } from "../../data/personalization.js";
import { airportName } from "./AdminAiFacts.jsx";

/** Cho khách xem đúng các số liệu tổng hợp được gửi làm ngữ cảnh, không hiển thị mã vé/liên hệ. */
export default function AiTravelContext({ context }) {
  if (!context) return <p>Đang tải ngữ cảnh lịch sử…</p>;
  if (!context.enabled) return <p>{context.notice}</p>;
  const s = context.summary;
  return <details className="ai-travel-context" open>
    <summary>Ngữ cảnh từ hành trình của bạn</summary>
    <div className="ai-fact-metrics">
      <div><small>Chi tiêu vé và combo sau hoàn</small><strong>{money(s.totalSpend)}</strong></div>
      <div><small>Chặng bay đã đi</small><strong>{s.completedFlights}</strong></div>
      <div><small>Combo đã đi</small><strong>{s.completedHolidays}</strong></div>
    </div>
    <p>Chi tiêu vé: {money(s.flightSpend)} · Combo: {money(s.holidaySpend)}. Đây là tổng chi tiêu đã thanh toán, gồm cả chuyến sắp đi.</p>
    <ul>{context.routes.map(r => <li key={`${r.origin}-${r.destination}`}>{airportName(r.origin)} → {airportName(r.destination)} · {r.flights} chặng đã đi</li>)}</ul>
    {!!context.holidayDestinations.length && <p>Combo đã trải nghiệm: {context.holidayDestinations.map(d => `${airportName(d.destination)} · ${d.trips} chuyến`).join("; ")}.</p>}
    <div className="ai-travel-months" aria-label="Chặng bay đã hoàn thành trong sáu tháng gần nhất">{context.monthly.map(m=><div key={m.month}><small>Tháng {m.month.slice(5)}/{m.month.slice(0,4)}</small><strong>{m.flights} chặng</strong></div>)}</div>
    {!s.completedFlights && !s.completedHolidays && <p>Chưa có chuyến hoàn thành để rút ra xu hướng. Bạn vẫn có thể nói rõ nhu cầu mới với AI.</p>}
    <small>{context.notice}</small>
    <p><Link to="/my-trips">Xem lịch sử và đánh giá chuyến đi ↗</Link></p>
  </details>;
}
