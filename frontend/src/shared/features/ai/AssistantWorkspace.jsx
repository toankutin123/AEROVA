import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import PortalLayout from "../../layouts/PortalLayout.jsx";
import { api } from "../../services/auth.js";
import { preferenceSummary, preferencesChanged } from "../../data/personalization.js";
import { RecommendationCards } from "../../features/ai/PersonalizedHolidays.jsx";
import AiMemoryPanel from "../../components/ai/AiMemoryPanel.jsx";
import AdminAiFacts from "../../components/ai/AdminAiFacts.jsx";
import AdminAiTools from "../../components/ai/AdminAiTools.jsx";
import "../../../user/styles/personalization.css";
import "../../../user/styles/ai-workspace.css";

const vnToday = () => new Intl.DateTimeFormat("en-CA", { timeZone: "Asia/Ho_Chi_Minh", year: "numeric", month: "2-digit", day: "2-digit" }).format(new Date());
const isoDay = d => d.toISOString().slice(0,10);
function quickPeriod(previous = false) { const today=vnToday(),[y,m]=today.split("-").map(Number);return previous?{from:isoDay(new Date(Date.UTC(y,m-2,1))),to:isoDay(new Date(Date.UTC(y,m-1,0)))}:{from:today.slice(0,7)+"-01",to:today}; }

/** Trang đầy đủ và bong bóng dùng chung hội thoại server, không giữ dữ liệu khác tài khoản. */
export default function AssistantSession({ compact = false, admin = false }) {
  const base = admin ? "/admin/ai" : "/personalization/ai";
  const [status, setStatus] = useState(null), [messages, setMessages] = useState([]), [text, setText] = useState("");
  const [busy, setBusy] = useState(false), [error, setError] = useState(""), [saving, setSaving] = useState(false);
  const [proposalId, setProposalId] = useState(null), [memoryProposalId, setMemoryProposalId] = useState(null);
  const [conversations, setConversations] = useState([]), [conversationId, setConversationId] = useState(null), [loading, setLoading] = useState(true);
  const [dates, setDates] = useState({ from: vnToday().slice(0, 7) + "-01", to: vnToday() });
  const [facts, setFacts] = useState(null), [factsBusy, setFactsBusy] = useState(false);
  const end = useRef(null), mounted = useRef(true);
  function restore(history) {
    setMessages(history.messages);setConversationId(history.id);
    if(admin) { const latest=history.messages.findLast(m=>m.facts)?.facts;if(latest){setDates({from:latest.from,to:latest.to});setFacts(latest);}else setFacts(null); }
  }
  async function refreshList() { try { const list = await api(`${base}/conversations`); if (mounted.current) setConversations(list); } catch (e) { if (mounted.current) setError("Đã xử lý hội thoại, nhưng chưa tải lại được danh sách. " + e.message); } }
  useEffect(() => {
    mounted.current = true;
    Promise.all([api(`${base}/status`), api(`${base}/conversations`)]).then(async ([s, list]) => {
      if (!mounted.current) return;
      setStatus(s); setConversations(list);
      if (list[0]) {
        const history = await api(`${base}/conversations/${list[0].id}`);
        if (mounted.current) restore(history);
      }
    }).catch(e => { if (mounted.current) setError(e.message); }).finally(() => { if (mounted.current) setLoading(false); });
    return () => { mounted.current = false; };
  }, [base]);
  useEffect(() => { if (messages.length) end.current?.scrollIntoView({ behavior: "auto", block: "nearest" }); }, [messages.length]);
  useEffect(() => {
    const reset = () => setProposalId(null);
    const resetMemory = () => setMemoryProposalId(null);
    window.addEventListener("aerova:preferences-changed", reset);
    window.addEventListener("aerova:ai-memory-changed", resetMemory);
    return () => { window.removeEventListener("aerova:preferences-changed", reset); window.removeEventListener("aerova:ai-memory-changed", resetMemory); };
  }, []);
  async function selectConversation(id) {
    if (busy || saving || loading || factsBusy) return;
    setError(""); setProposalId(null); setMemoryProposalId(null);
    if (!id) { setMessages([]); setConversationId(null);if(admin)setFacts(null);return; }
    setLoading(true);
    try { const history = await api(`${base}/conversations/${id}`); if (mounted.current) restore(history); }
    catch (e) { if (mounted.current) setError(e.message); }
    finally { if (mounted.current) setLoading(false); }
  }
  async function removeConversation(all = false) {
    setSaving(true); setError("");
    try {
      await api(`${base}/conversations${all ? "" : `/${conversationId}`}`, "DELETE");
      if (!mounted.current) return;
      setMessages([]); setConversationId(null); setProposalId(null); setMemoryProposalId(null); await refreshList();
      if(admin)setFacts(null);
    } catch (e) { if (mounted.current) setError(e.message); }
    finally { if (mounted.current) setSaving(false); }
  }
  async function loadFacts() {
    setFactsBusy(true); setError("");
    try { const snapshot = await api(`${base}/snapshot?from=${dates.from}&to=${dates.to}`); if (mounted.current) setFacts(snapshot); }
    catch (e) { if (mounted.current) setError(e.message); }
    finally { if (mounted.current) setFactsBusy(false); }
  }
  async function send(e) {
    e.preventDefault();
    if (busy || saving || loading || factsBusy || !text.trim()) return;
    const question = text.trim();
    setBusy(true); setError(""); setText("");
    try {
      const reply = await api(`${base}/chat`, "POST", admin ? { message: question, conversationId, ...dates } : { message: question, history: [], conversationId }, 65000);
      if (!mounted.current) return;
      setConversationId(reply.conversationId); setProposalId(reply.proposal?.id || null); setMemoryProposalId(reply.memoryProposal?.id || null);
      // Chỉ thêm lượt gửi sau khi backend lưu thành công, tránh câu hỏi trùng khi retry.
      setMessages(m => [...m, { role: "user", message: question }, { ...reply, role: "assistant" }]);
      if (reply.facts) setFacts(reply.facts);
      if(admin && reply.facts) setDates({from:reply.facts.from,to:reply.facts.to});
      await refreshList();
    } catch (e) { if (mounted.current) { setError(e.message); setText(question); } }
    finally { if (mounted.current) setBusy(false); }
  }
  async function decide(id, confirm, extended = false) {
    setSaving(true); setError("");
    try {
      await api(`${base}/${extended ? "memory/" : ""}proposals/${id}${confirm ? "/confirm" : ""}`, confirm ? "POST" : "DELETE");
      if (!mounted.current) return;
      if (extended) setMemoryProposalId(null); else setProposalId(null);
      setMessages(m => m.map(v => (extended ? v.memoryProposal?.id : v.proposal?.id) === id ? { ...v, [extended ? "memoryDecision" : "decision"]: confirm ? "Đã lưu vào bộ nhớ tài khoản." : "Không lưu đề xuất này." } : v));
      if (confirm) { if (extended) window.dispatchEvent(new Event("aerova:ai-memory-changed")); else preferencesChanged(); }
    } catch (e) { if (mounted.current) setError(e.message); }
    finally { if (mounted.current) setSaving(false); }
  }
  const locked = busy || saving || loading || factsBusy;
  const starters = admin ? ["Tuyến bay nào bán chạy nhất trong khoảng ngày đang chọn? Ghi rõ từ đâu đến đâu.", "Tài xế nào đang bị đánh giá kém? Nêu số mẫu và hướng hỗ trợ.", "Phân tích doanh thu, hoàn tiền, combo bán chạy và những điểm cần chú ý.", "Khách hàng nào chi tiêu cao nhất trong kỳ? Phân biệt tiền thu, hoàn tiền và thực chi."] : ["Lập kế hoạch du lịch châu Âu 10 ngày cho 2 người, từ Hà Nội, ngân sách 100 triệu. Ưu tiên Pháp và Ý.", "Tôi thích bảo tàng, di chuyển chậm và muốn khám phá châu Âu. Hãy ghi nhớ sở thích này.", "Tìm combo biển từ Hà Nội sau 2 tuần, 2 người, tối đa 5 triệu mỗi người.", "Dựa vào lịch sử đã đi của tôi nếu đang bật, gợi ý một điểm đến mới. Hãy hỏi tôi ngân sách trước."];
  const content = <>
    {!compact && <div className="ai-intro ai-world-intro"><span className="ai-spark">✧</span><div><h2>{admin ? "Dữ liệu rõ ràng. Quyết định có căn cứ." : "Cả thế giới, theo cách của bạn."}</h2><p>{admin ? "Hỏi về doanh thu, tuyến bay, combo, khách hàng và chất lượng tài xế. Chọn khoảng ngày để phân tích dữ liệu mới nhất." : "Từ một kỳ nghỉ trong nước đến chuyến khám phá châu Âu: lên lịch trình, dự trù chi phí và tiếp nối ý tưởng từ lần trò chuyện trước."}</p></div>{!admin && <Link to="/preferences">Sở thích của tôi ↗</Link>}</div>}
    {admin && <form className="ai-admin-dates" onSubmit={e => { e.preventDefault(); loadFacts(); }}><label>Từ ngày<input type="date" value={dates.from} max={dates.to} required disabled={locked} onChange={e => setDates(d => ({ ...d, from: e.target.value }))} /></label><label>Đến ngày<input type="date" value={dates.to} min={dates.from} required disabled={locked} onChange={e => setDates(d => ({ ...d, to: e.target.value }))} /></label><button className="ai-primary" disabled={locked}>{factsBusy ? "Đang lấy số liệu…" : "Lấy báo cáo từ database ↻"}</button><div className="ai-period-shortcuts"><button type="button" disabled={locked} onClick={()=>setDates(quickPeriod())}>Tháng này</button><button type="button" disabled={locked} onClick={()=>setDates(quickPeriod(true))}>Tháng trước</button><button type="button" disabled={locked} onClick={()=>{const to=vnToday(),d=new Date(to+"T00:00:00Z");d.setUTCDate(d.getUTCDate()-29);setDates({from:isoDay(d),to});}}>30 ngày gần nhất</button></div><small>Kỳ trong câu hỏi được ưu tiên · câu “tháng 9 đi” tiếp nối chủ đề · tối đa 366 ngày · chỉ đọc dữ liệu</small></form>}
    <div className="ai-chat">
      <div className="ai-chat-status"><span className={status?.configured ? "ai-dot active" : "ai-dot"} />{status ? status.configured ? `Đã cấu hình AI · Tối đa ${status.dailyLimit} lượt/ngày` : admin ? "Chưa có khóa AI · vẫn xem được báo cáo database" : "Chưa kết nối OpenRouter — thêm khóa API ở backend" : "Đang kiểm tra cấu hình…"}</div>
      <div className="ai-conversation-toolbar"><label>Hội thoại<select aria-label="Chọn hội thoại" value={conversationId || ""} disabled={locked} onChange={e => selectConversation(e.target.value)}><option value="">Cuộc trò chuyện mới</option>{conversations.map(c => <option key={c.id} value={c.id}>{c.title}</option>)}</select></label><button type="button" disabled={locked} onClick={() => selectConversation("")}>+ Mới</button>{conversationId && <button type="button" disabled={locked} onClick={() => removeConversation()}>Xóa hội thoại</button>}{!!conversations.length && !compact && <button type="button" disabled={locked} onClick={() => removeConversation(true)}>Xóa toàn bộ lịch sử</button>}</div>
      <p className="ai-disclosure">{admin ? "AI dùng số liệu tổng hợp và lịch sử quản trị của bạn. Không gửi giấy tờ, số liên hệ hoặc dữ liệu riêng của khách; lời khen, nhắc nhở và thay đổi hệ thống cần admin thực hiện." : "Hội thoại được lưu theo tài khoản. Khi gửi, nội dung gần đây và sở thích đang bật được gửi tới OpenRouter; số liệu lịch sử chuyến đi chỉ gửi khi bạn bật lựa chọn riêng. Đề xuất ghi nhớ cần bạn xác nhận. Không gửi giấy tờ, mật khẩu hoặc khóa API."}</p>
      {admin && <AdminAiTools disabled={locked} onQuestion={q=>{setText(q);document.getElementById("ai-question")?.focus();}} />}
      {!admin && !compact && <AiMemoryPanel />}{!admin && compact && <Link className="ai-compact-memory" to="/assistant">Xem lịch sử và quản lý bộ nhớ ↗</Link>}
      {!messages.length && !loading && <div className="ai-starters"><p>{admin ? "Thử hỏi trợ lý quản trị" : "Bắt đầu một hành trình mới"}</p>{starters.map(s => <button key={s} disabled={locked} onClick={() => setText(s)}>{s} ↗</button>)}</div>}
      <div className="ai-messages" aria-live="polite" aria-busy={busy || loading}>
        {loading && <p role="status">Đang khôi phục hội thoại…</p>}
        {messages.map((m, i) => <article className={`ai-message ${m.role}`} key={i}><span className="ai-message-label">{m.role === "user" ? "BẠN" : admin ? "AEROVA AI · QUẢN TRỊ" : "AEROVA AI"}</span><p className="ai-answer-text">{m.message}</p>{m.notice && <aside className="ai-plan-notice">{m.notice}</aside>}
          {m.historyUsed && <small className="ai-history-source">Đã dùng ngữ cảnh tổng hợp từ lịch sử chuyến đi bạn cho phép chia sẻ ở lượt này.</small>}
          {m.recommendations && <RecommendationCards data={m.recommendations} />}
          {m.query && <p className="ai-query-context">{m.query.notice}</p>}
          {admin && m.source && <small className="ai-source-label">{m.source==="DATABASE"?"Báo cáo tính trực tiếp từ dữ liệu":"Diễn giải AI · kiểm chứng bằng bảng nguồn"}</small>}
          {m.facts && <AdminAiFacts facts={m.facts} focus={m.query?.focus} />}
          {m.proposal && <div className="ai-proposal"><h3>Sở thích combo · Đề xuất ghi nhớ</h3><dl>{preferenceSummary(m.proposal.preferences).map(([label, value]) => <div key={label}><dt>{label}</dt><dd>{value}</dd></div>)}</dl>{m.decision ? <p role="status">{m.decision}</p> : m.proposal.id === proposalId ? <div className="ai-actions"><button className="ai-primary" disabled={locked} onClick={() => decide(m.proposal.id, true)}>Lưu sở thích này</button><button className="ai-link" disabled={locked} onClick={() => decide(m.proposal.id, false)}>Không lưu</button></div> : <small>Đề xuất trong lịch sử. Gửi lại yêu cầu nếu muốn ghi nhớ.</small>}</div>}
          {m.memoryProposal && <div className="ai-proposal"><h3>Bộ nhớ du lịch · Chờ bạn xác nhận</h3><ul>{m.memoryProposal.notes.map(n => <li key={n}>{n}</li>)}</ul>{m.memoryDecision ? <p role="status">{m.memoryDecision}</p> : m.memoryProposal.id === memoryProposalId ? <div className="ai-actions"><button className="ai-primary" disabled={locked} onClick={() => decide(m.memoryProposal.id, true, true)}>Ghi nhớ cho lần sau</button><button className="ai-link" disabled={locked} onClick={() => decide(m.memoryProposal.id, false, true)}>Không lưu</button></div> : <small>Đề xuất trong lịch sử. Các ghi chú đã lưu được hiển thị trong bộ nhớ.</small>}</div>}
          {m.intent === "FLIGHTS" && <Link className="ai-primary" to="/flights">Tìm vé máy bay ↗</Link>}{m.intent === "TRANSFER" && <Link className="ai-primary" to="/transfers/new">Đặt xe sân bay ↗</Link>}
        </article>)}
        {busy && <p role="status" className="ai-thinking"><span>✧</span>{admin ? "Đang tổng hợp và phân tích dữ liệu…" : "Đang lên ý tưởng cho bạn…"}</p>}<div ref={end} />
      </div>
      {error && <p className="portal-alert" role="alert">{error}</p>}
      <form className="ai-composer" onSubmit={send}><label htmlFor={compact ? "ai-floating-question" : "ai-question"}>{admin ? "Bạn muốn phân tích điều gì?" : "Bạn muốn đi đâu, hoặc muốn hỏi điều gì?"}</label><textarea id={compact ? "ai-floating-question" : "ai-question"} value={text} onChange={e => setText(e.target.value)} maxLength={2000} rows={3} placeholder={admin ? "Doanh thu, tuyến bán chạy, tài xế bị đánh giá thấp…" : "Ví dụ: Lập kế hoạch đi châu Âu 10 ngày, thích bảo tàng và ẩm thực…"} disabled={locked} required /><div><small>{text.length}/2000 · {admin ? "AI phân tích, admin quyết định." : "AI không tự đặt vé hoặc thanh toán."}</small><button className="ai-primary" disabled={locked || (!status?.configured && !admin) || !text.trim()}>{busy ? "Đang trả lời…" : "Gửi yêu cầu ↗"}</button></div></form>
    </div>
    {admin && facts && !messages.some(m => m.facts === facts) && <AdminAiFacts facts={facts} />}
  </>;
  return compact || admin ? content : <PortalLayout title="Đi đâu tiếp, theo cách của bạn?" eyebrow="AEROVA AI · TRỢ LÝ DU LỊCH & BỘ NHỚ CÁ NHÂN">{content}</PortalLayout>;
}
