import { useEffect, useRef, useState } from "react";
import { money } from "../../data/personalization.js";

const labels = { grossRevenue: "Tổng thu", refunds: "Hoàn tiền", revenue: "Thực thu", orders: "Đơn tạo mới", newUsers: "Tài khoản mới", paidTransactions: "Lượt thanh toán", payingAccounts: "Tài khoản có thanh toán", returningAccounts: "Tài khoản mua lại", averageDailyRevenue: "Thực thu bình quân/ngày" };
const financial = new Set(["grossRevenue", "refunds", "revenue", "averageDailyRevenue"]);
const short = d => `${d.slice(8, 10)}/${d.slice(5, 7)}`;

/** Biểu đồ nguồn do backend tính; hover hoặc phím mũi tên để kiểm tra từng ngày/nhóm ngày. */
function RevenueSeries({ series }) {
  const [selected, setSelected] = useState(null);
  const [width,setWidth]=useState(640),svgRef=useRef(null);
  // Dùng kích thước SVG thực để chữ trục không bị thu nhỏ theo viewBox cố định trên điện thoại.
  useEffect(()=>{const svg=svgRef.current;if(!svg)return;const resize=new ResizeObserver(entries=>setWidth(Math.max(220,entries[0].contentRect.width)));resize.observe(svg);return()=>resize.disconnect();},[]);
  if (!series.length) return <p>Chưa có chuỗi ngày để hiển thị.</p>;
  const values = series.map(s => Number(s.revenue));
  const extent = Math.max(...values.map(Math.abs), 1);
  const low = Math.min(0, ...values) - extent * .12, high = Math.max(0, ...values) + extent * .12;
  const x = i => series.length === 1 ? (width+30)/2 : 50 + i * (width-70) / (series.length - 1);
  const y = value => 175 - (value - low) * 150 / (high - low);
  const path = series.map((s, i) => `${i ? "L" : "M"}${x(i)},${y(s.revenue)}`).join(" ");
  const row = selected === null ? null : series[selected];
  const ticks = [...new Set([0, Math.floor((series.length - 1) / 2), series.length - 1])];
  const choose = e => { const b = e.currentTarget.getBoundingClientRect(); setSelected(Math.min(series.length - 1, Math.max(0, Math.round(((e.clientX - b.left) * width / b.width - 50) * (series.length - 1) / (width-70))))); };
  return <div className="ai-trend-chart" tabIndex={0} role="group" aria-label="Biểu đồ thực thu; dùng mũi tên trái hoặc phải để xem số liệu" onKeyDown={e => {
    if (!["ArrowLeft", "ArrowRight", "Home", "End"].includes(e.key)) return;
    e.preventDefault(); setSelected(i => e.key === "Home" ? 0 : e.key === "End" ? series.length - 1 : Math.min(series.length - 1, Math.max(0, (i ?? 0) + (e.key === "ArrowRight" ? 1 : -1))));
  }}>
    <svg ref={svgRef} viewBox={`0 0 ${width} 205`} role="img" aria-label="Thực thu theo thời gian, bao gồm tiền hoàn phát sinh" onPointerMove={choose} onPointerLeave={() => setSelected(null)}>
      {[0, Math.max(...values), Math.min(...values)].filter((v, i, a) => a.indexOf(v) === i).map(v => <g key={v}><line x1="50" x2={width-20} y1={y(v)} y2={y(v)} stroke="#ccdfe0" strokeDasharray={v === 0 ? "4 4" : "none"} /><text x="3" y={y(v) - 5} fill="#496f7a" fontSize="10">{new Intl.NumberFormat("vi-VN", { notation: "compact", maximumFractionDigits: 1 }).format(v)}</text></g>)}
      <path d={`${path} L${x(series.length - 1)},${y(0)} L${x(0)},${y(0)} Z`} fill="#33a28d18" />
      <path d={path} fill="none" stroke="#187e73" strokeWidth="2.5" strokeLinejoin="round" />
      {series.map((s, i) => <circle key={s.from} cx={x(i)} cy={y(s.revenue)} r={i === selected ? 5 : 2.5} fill="#187e73" />)}
      {selected !== null && <line x1={x(selected)} x2={x(selected)} y1="20" y2="178" stroke="#26786e" strokeDasharray="3 4" />}
      {ticks.map(i => <text key={i} x={x(i)} y="198" textAnchor={i === 0 ? "start" : i === series.length - 1 ? "end" : "middle"} fill="#496f7a" fontSize="11">{short(series[i].from)}</text>)}
    </svg>
    <div className="ai-trend-tooltip" aria-live="polite">{row ? <><b>{row.from}{row.to !== row.from ? ` → ${row.to}` : ""}</b><span>Thu {money(row.grossRevenue)} · Hoàn {money(row.refunds)}</span><strong>Thực thu {money(row.revenue)}</strong><span>{row.orders} đơn mới · {row.newUsers} tài khoản mới</span></> : <span>Di chuột trên biểu đồ hoặc dùng phím mũi tên để xem số liệu · đơn vị VNĐ</span>}</div>
  </div>;
}

export default function AdminAiTrends({ trends }) {
  if (!trends) return <p>Báo cáo lịch sử chưa có so sánh kỳ. Gửi câu hỏi mới để lấy dữ liệu cập nhật.</p>;
  const { current, previous, changes, series } = trends;
  return <>
    <p><b>Kỳ đang xem:</b> {current.from} → {current.to} ({current.days} ngày). <b>Kỳ so sánh:</b> {previous.from} → {previous.to} ({previous.days} ngày).</p>
    <div className="ai-table-scroll"><table><thead><tr><th>Chỉ số</th><th>Kỳ đang xem</th><th>Kỳ so sánh</th><th>Chênh lệch</th><th>Thay đổi</th></tr></thead><tbody>{changes.map(c => <tr key={c.metric}><td>{labels[c.metric] || c.metric}</td><td>{financial.has(c.metric) ? money(c.current) : c.current}</td><td>{financial.has(c.metric) ? money(c.previous) : c.previous}</td><td>{c.difference > 0 ? "+" : ""}{financial.has(c.metric) ? money(c.difference) : c.difference}</td><td>{c.percent === null ? "Chưa có cơ sở %" : `${c.percent > 0 ? "+" : ""}${c.percent}%`}</td></tr>)}</tbody></table></div>
    <p className="ai-data-note">{trends.durationNotice} {trends.sampleNotice}</p>
    <h4>Thực thu theo {trends.granularity === "MONTH" ? "tháng" : trends.granularity === "WEEK" ? "tuần" : "ngày"}</h4>
    <RevenueSeries series={series} />
    <details className="ai-series-table"><summary>Xem số liệu từng kỳ trên biểu đồ</summary><div className="ai-table-scroll"><table><thead><tr><th>Ngày/kỳ</th><th>Thu</th><th>Hoàn</th><th>Thực thu</th></tr></thead><tbody>{series.map(s => <tr key={s.from}><td>{s.from}{s.to !== s.from ? ` → ${s.to}` : ""}</td><td>{money(s.grossRevenue)}</td><td>{money(s.refunds)}</td><td>{money(s.revenue)}</td></tr>)}</tbody></table></div></details>
    <div className="ai-measured-scope"><div><b>Đang đo được</b><ul>{trends.available.map(t => <li key={t}>{t}</li>)}</ul></div><div><b>Chưa có dữ liệu</b><ul>{trends.unavailable.map(t => <li key={t}>{t}</li>)}</ul></div></div>
  </>;
}
