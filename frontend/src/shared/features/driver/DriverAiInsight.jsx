import { useState } from "react";
import { api } from "../../services/auth.js";
import "../../../user/styles/ai-workspace.css";

/** AI gợi ý; admin tự nhập nội dung và nhấn nút mới gửi thông báo cho tài xế. */
export default function DriverAiInsight({ analysis }) {
  const [note, setNote] = useState(""), [busy, setBusy] = useState(false), [result, setResult] = useState("");
  async function act(type) {
    setBusy(true); setResult("");
    try { await api(`/admin/driver-review-analysis/${analysis.driverId}/action`, "POST", { type, note: note.trim() }); setResult("Đã gửi thông báo cho tài xế và lưu lịch sử xử lý."); setNote(""); }
    catch (e) { setResult(e.message); }
    finally { setBusy(false); }
  }
  return <div className="flight-admin-analysis"><b>{analysis.recommendation}</b>
    <div className="driver-ai-evidence"><span>{analysis.reviewCount} đánh giá</span><span>{analysis.average}/5</span><span>{analysis.lowCount} lượt 1–2 sao</span></div>
    <p>{analysis.summary}</p><small>{analysis.period} · {analysis.source === "OPENROUTER" ? "AI diễn giải dữ liệu thật" : "Tổng hợp theo quy tắc"}{analysis.aiUnavailable ? " · AI tạm không khả dụng" : ""}</small>
    <div className="driver-ai-sections">{[["strengths", "Điểm tích cực"], ["concerns", "Điểm cần kiểm tra"], ["coaching", "Hướng hỗ trợ"]].map(([key, title]) => analysis[key]?.length ? <section key={key}><h4>{title}</h4><ul>{analysis[key].map(s => <li key={s}>{s}</li>)}</ul></section> : null)}</div>
    <div className="driver-ai-action"><label>Ghi chú gửi tài xế<textarea value={note} onChange={e => setNote(e.target.value)} maxLength={300} disabled={busy || analysis.reviewCount < 3} placeholder="Admin kiểm tra phản hồi và nhập nội dung muốn gửi…" /></label><div className="portal-actions"><button className="portal-button" type="button" disabled={busy || !note.trim() || analysis.reviewCount < 3} onClick={() => act("PRAISE")}>Gửi lời khen</button><button className="portal-button portal-button-light" type="button" disabled={busy || !note.trim() || analysis.reviewCount < 3} onClick={() => act("COACH")}>Gửi góp ý cải thiện</button></div>{analysis.reviewCount < 3 && <small>Cần ít nhất 3 đánh giá để gửi phản hồi chính thức.</small>}{result && <p role="status">{result}</p>}</div>
  </div>;
}
