import { Link } from "react-router-dom";
import { useEffect, useState } from "react";
import { api } from "../../services/auth.js";
import AiTravelContext from "./AiTravelContext.jsx";

/** Bộ nhớ dài hạn do khách kiểm soát, tách khỏi lịch sử trò chuyện và sở thích combo. */
export default function AiMemoryPanel() {
  const [data, setData] = useState(null), [error, setError] = useState(""), [busy, setBusy] = useState(false);
  const [context, setContext] = useState(null);
  const [text, setText] = useState(""), [editing, setEditing] = useState(null);
  async function load() { try {
    const [d, c] = await Promise.all([api("/personalization/ai/memory"), api("/personalization/ai/travel-context")]);
    setData(d); setContext(c); setError("");
  } catch (e) { setContext(null); setError(e.message); } }
  useEffect(() => {
    let alive = true;
    Promise.all([api("/personalization/ai/memory"), api("/personalization/ai/travel-context")]).then(([d,c]) => { if (alive) { setData(d);setContext(c); } }).catch(e => { if (alive) setError(e.message); });
    const refresh = () => load();
    window.addEventListener("aerova:ai-memory-changed", refresh);
    window.addEventListener("aerova:preferences-changed", refresh);
    return () => { alive = false; window.removeEventListener("aerova:ai-memory-changed", refresh); window.removeEventListener("aerova:preferences-changed", refresh); };
  }, []);
  async function act(path, method, body) {
    setBusy(true); setError("");
    if(path==="/settings") { setData(d=>({...d,...body})); if(body.historyEnabled!==undefined)setContext(null); }
    try { await api(`/personalization/ai/memory${path}`, method, body); await load(); setText(""); setEditing(null); window.dispatchEvent(new Event("aerova:ai-memory-changed")); }
    catch (e) { if(path==="/settings")setData(data);await load();setError(e.message); }
    finally { setBusy(false); }
  }
  return <details className="ai-memory-panel">
    <summary>✧ AI ghi nhớ gì về bạn? <span>{data?.notes?.length || 0}/20 ghi chú</span></summary>
    <p>Sở thích bạn xác nhận được lưu vào tài khoản để dùng cho lần trò chuyện sau. Đây là bộ nhớ cá nhân hóa, không phải huấn luyện lại mô hình.</p>
    <p>Bật cá nhân hóa trong <Link to="/preferences">Sở thích của tôi</Link> để AI sử dụng cả bộ nhớ và sở thích combo.</p>
    {error && <p role="alert" className="portal-alert">{error}</p>}
    {data && <>
      <label className="ai-memory-toggle"><input type="checkbox" checked={data.enabled} disabled={busy} onChange={e => { const enabled = e.target.checked; act("/settings", "PUT", { enabled, version: data.version }); }} /> Dùng bộ nhớ du lịch mở rộng</label>
      {!data.enabled && <p>Bộ nhớ đang tắt: AI không dùng ghi chú và không tạo đề xuất ghi nhớ mới.</p>}
      <label className="ai-memory-toggle"><input type="checkbox" checked={Boolean(data.historyEnabled)} disabled={busy} onChange={e => { const historyEnabled=e.target.checked;act("/settings","PUT",{enabled:data.enabled,historyEnabled,version:data.version}); }} /> Cho AI dùng lịch sử chuyến đi của tôi</label>
      <p>Lựa chọn riêng, mặc định tắt. Khi bật cùng cá nhân hóa, AI dùng tổng chi tiêu, tuyến đã bay và combo đã đi để gợi ý. Không tự đổi sở thích đã lưu. Tắt sẽ ngừng gửi số liệu lịch sử mới; nội dung hội thoại cũ có nút xóa riêng.</p>
      <AiTravelContext context={context} />
      <ul className="ai-memory-list">{data.notes.map(n => <li key={n.id}><p>{n.text}</p><div><button type="button" disabled={busy || !data.enabled} onClick={() => { setEditing(n.id); setText(n.text); }}>Sửa</button><button type="button" disabled={busy} onClick={() => act(`/notes/${n.id}`, "DELETE")}>Xóa</button></div></li>)}</ul>
      <form onSubmit={e => { e.preventDefault(); act(editing ? `/notes/${editing}` : "/notes", editing ? "PUT" : "POST", { text: text.trim() }); }}>
        <label>{editing ? "Sửa ghi chú" : "Thêm sở thích du lịch"}<textarea value={text} onChange={e => setText(e.target.value)} maxLength={500} placeholder="Tôi thích bảo tàng và muốn khám phá châu Âu với nhịp độ chậm." required disabled={busy || !data.enabled} /></label>
        <div className="ai-actions"><button className="ai-primary" disabled={busy || !data.enabled || !text.trim()}>{busy ? "Đang lưu…" : editing ? "Lưu thay đổi" : "Lưu ghi chú"}</button>{editing && <button type="button" onClick={() => { setEditing(null); setText(""); }}>Hủy sửa</button>}</div>
      </form>
      {!!data.notes.length && <button type="button" className="ai-link" disabled={busy} onClick={() => act("", "DELETE")}>Xóa toàn bộ ghi chú</button>}
    </>}
    <small>Chỉ lưu sở thích du lịch. Không lưu giấy tờ, số liên hệ, mật khẩu hoặc khóa API. Xóa ghi chú không xóa lịch sử hội thoại; lịch sử có nút xóa riêng.</small>
  </details>;
}
