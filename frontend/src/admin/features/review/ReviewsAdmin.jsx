import { useSearchParams } from "react-router-dom";
import { useState } from "react";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import "../../../shared/styles/commerce.css";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { State } from "../../../shared/components/commerce/CommerceUI.jsx";
import { Table } from "../../../shared/components/commerce/CommerceUI.jsx";
import { dateTime } from "../../../shared/data/commerce.js";
import { Pager } from "../../../shared/components/commerce/CommerceUI.jsx";
import { api } from "../../../shared/services/auth.js";
import "../../../user/styles/flight-discovery.css";
export function ReviewsAdmin() {
  const [params, setParams] = useSearchParams();
  const from = params.get("from") || "", to = params.get("to") || "";
  const state = useCommerce("/admin/reviews"),
    driverState = useCommerce("/admin/driver-review-analysis"),
    flightState = useCommerce("/admin/flight-reviews"),
    [analysis, setAnalysis] = useState({}),
    [analyzing, setAnalyzing] = useState(null),
    [sending, setSending] = useState(null),
    [decisionNote, setDecisionNote] = useState({}),
    [decisionMessage, setDecisionMessage] = useState({}),
    [analysisError, setAnalysisError] = useState(""),
    [q, setQ] = useState(""),
    [score, setScore] = useState(""),
    [page, setPage] = useState(0),
    [flightQ, setFlightQ] = useState(""),
    [flightPage, setFlightPage] = useState(0);
  if (!state.data) return <State state={state} />;
  async function analyze(id) {
    setAnalyzing(id); setAnalysisError("");
    try { const result = await api(`/admin/driver-review-analysis/${id}`, "POST", undefined, 65000); setAnalysis((current) => ({ ...current, [id]: result })); }
    catch (e) { setAnalysisError(e.message); }
    finally { setAnalyzing(null); }
  }
  async function sendDecision(id, type) {
    setSending(id); setAnalysisError("");
    try {
      await api(`/admin/driver-review-analysis/${id}/action`, "POST", { type, note: decisionNote[id]?.trim() || (type === "PRAISE" ? "Cảm ơn bạn vì những đánh giá tích cực từ khách hàng. Hãy tiếp tục phát huy!" : "Một số khách hàng góp ý về trải nghiệm đưa đón. Vui lòng xem lại và cải thiện dịch vụ.") });
      setDecisionMessage((current) => ({ ...current, [id]: "Đã lưu quyết định và thông báo tới tài xế." }));
    } catch (e) { setAnalysisError(e.message); }
    finally { setSending(null); }
  }
  const rows = state.data.filter(
    (r) => {
      const day = new Date(r.createdAt).toLocaleDateString("en-CA", { timeZone: "Asia/Ho_Chi_Minh" });
      return (!from || day >= from) && (!to || day <= to) && (!score || r.driverRating === Number(score)) &&
      `${r.driverName} ${r.customerName} ${r.comment}`
        .toLowerCase()
        .includes(q.toLowerCase());
    },
  );
  const flightRows = (flightState.data || []).filter((r) =>
    `${r.flightCode} ${r.origin} ${r.destination} ${r.customerName} ${r.comment}`
      .toLowerCase().includes(flightQ.toLowerCase())
  );
  return (
    <div className="flight-admin-reviews"><section className="portal-panel portal-form">
      <h2>Đánh giá chuyến đi & tài xế</h2>
      <Notice error={state.error} />
      <div className="portal-filterbar">
        <label>Từ ngày đánh giá<input type="date" value={from} max={to || undefined} onChange={(e) => { setParams({ from: e.target.value, to }); setPage(0); }} /></label>
        <label>Đến ngày đánh giá<input type="date" value={to} min={from || undefined} onChange={(e) => { setParams({ from, to: e.target.value }); setPage(0); }} /></label>
        <button type="button" className="portal-button portal-button-light" onClick={() => { setParams({}); setPage(0); }}>Tất cả ngày</button>
        <label>
          Tìm tài xế / khách / nhận xét
          <input
            value={q}
            onChange={(e) => {
              setQ(e.target.value);
              setPage(0);
            }}
          />
        </label>
        <label>
          Điểm tài xế
          <select
            value={score}
            onChange={(e) => {
              setScore(e.target.value);
              setPage(0);
            }}
          >
            <option value="">Tất cả</option>
            {[1, 2, 3, 4, 5].map((n) => (
              <option key={n} value={n}>
                {n} sao
              </option>
            ))}
          </select>
        </label>
      </div>
      <p>{rows.length} đánh giá phù hợp</p>
      <Table
        headers={[
          "Chuyến / ngày",
          "Khách / tài xế",
          "Tài xế",
          "Chất lượng",
          "Nhận xét",
        ]}
      >
        {rows.slice(page * 12, page * 12 + 12).map((r) => (
          <tr key={r.id}>
            <td>
              #{r.transferId} · {r.airport}
              <small>{r.pickupDate}</small>
            </td>
            <td>
              {r.customerName}
              <small>{r.driverName}</small>
            </td>
            <td>{r.driverRating}/5 ★</td>
            <td>{r.qualityRating}/5 ★</td>
            <td>
              {r.comment}
              <small>{dateTime(r.createdAt)}</small>
            </td>
          </tr>
        ))}
      </Table>
      {!rows.length && <p>Không có đánh giá phù hợp.</p>}
      <Pager count={rows.length} page={page} setPage={setPage} />
    </section>
    <section className="portal-panel flight-admin-insights">
      <p className="portal-eyebrow">ĐÁNH GIÁ TÀI XẾ</p>
      <h2>Phản hồi giúp mỗi chuyến xe tốt hơn</h2>
      <p>Điểm và số lượt chấm 1–2 sao được tính từ đánh giá sau chuyến. AI chỉ tóm tắt nhận xét khi đã cấu hình OpenRouter và đủ dữ liệu; quyết định thuộc về quản trị viên.</p>
      {analysisError && <p role="alert">{analysisError}</p>}
      <div className="flight-admin-driver-grid">
        {driverState.data?.drivers?.map((d) => <article key={d.id}>
          <div className="flight-admin-driver-head"><b>{d.displayName}</b><strong>★ {d.rating}/5</strong></div>
          <small>{d.reviews} đánh giá · {d.lowReviews} đánh giá thấp</small>
          <button type="button" disabled={analyzing === d.id} onClick={() => analyze(d.id)}>{analyzing === d.id ? "Đang phân tích…" : "Xem phân tích ↗"}</button>
          {analysis[d.id] && <div className="flight-admin-analysis"><b>{analysis[d.id].recommendation}</b><p>{analysis[d.id].summary}</p><small>{analysis[d.id].source === "OPENROUTER" ? "Tóm tắt bằng AI · điểm theo quy tắc" : "Tổng hợp theo quy tắc"}{analysis[d.id].aiUnavailable ? " · AI tạm không khả dụng" : ""}</small>
            {analysis[d.id].reviewCount >= 3 && <div className="flight-admin-decision"><label>Thông điệp của quản trị viên<textarea maxLength={300} rows={2} placeholder="Tùy chọn: ghi lời nhắn cho tài xế" value={decisionNote[d.id] || ""} onChange={(e) => setDecisionNote((current) => ({ ...current, [d.id]: e.target.value }))} /></label><div><button type="button" disabled={sending === d.id} onClick={() => sendDecision(d.id, "PRAISE")}>Ghi nhận & khen ngợi</button><button type="button" disabled={sending === d.id} onClick={() => sendDecision(d.id, "COACH")}>Nhắc nhở & hỗ trợ</button></div></div>}
            {decisionMessage[d.id] && <p role="status">{decisionMessage[d.id]}</p>}
          </div>}
        </article>)}
      </div>
      {driverState.error && <Notice error={driverState.error} />}
      {driverState.data && !driverState.data.drivers.length && <p>Chưa có đánh giá tài xế.</p>}
    </section>
    <section className="portal-panel flight-admin-insights">
      <p className="portal-eyebrow">CHUYẾN BAY</p><h2>Đánh giá các chặng đã bay</h2>
      <Notice error={flightState.error} />
      <div className="portal-filterbar"><label>Tìm chuyến / khách / nhận xét<input value={flightQ} onChange={(e) => { setFlightQ(e.target.value); setFlightPage(0); }} /></label></div>
      <p>{flightRows.length} đánh giá phù hợp</p>
      {flightRows.length ? <Table headers={["Chặng bay", "Khách", "Trải nghiệm", "Thoải mái", "Nhận xét"]}>{flightRows.slice(flightPage * 12, flightPage * 12 + 12).map((r) => <tr key={r.id}><td>{r.flightCode} · {r.origin} → {r.destination}<small>{dateTime(r.departure)}</small></td><td>{r.customerName}</td><td>{r.rating}/5 ★</td><td>{r.comfortRating}/5 ★</td><td>{r.comment}<small>{dateTime(r.createdAt)}</small></td></tr>)}</Table> : <p>Chưa có đánh giá chuyến bay phù hợp.</p>}
      <Pager count={flightRows.length} page={flightPage} setPage={setFlightPage} />
    </section></div>
  );
}
