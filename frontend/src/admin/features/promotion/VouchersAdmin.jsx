import { useState } from "react";
import { api } from "../../../shared/services/auth.js";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { currency } from "../../../shared/data/holidays.js";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { Table, State } from "../../../shared/components/commerce/CommerceUI.jsx";

const today = () => new Date().toISOString().slice(0, 10);
const initial = { code: "", scope: "FLIGHT", kind: "PERCENT", value: 10,
  maxDiscount: 500000, minSpend: 0, maxUses: 50, recipientEmail: "",
  startsAt: today(), endsAt: "" };

export function VouchersAdmin() {
  const state = useCommerce("/admin/vouchers", 10000);
  const [form, setForm] = useState(initial);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");
  async function issue(e) {
    e.preventDefault(); setBusy(true); setError(""); setSuccess("");
    try {
      await api("/admin/vouchers", "POST", {
        ...form, code: form.code.trim().toUpperCase(),
        value: Number(form.value), maxDiscount: Number(form.maxDiscount),
        minSpend: Number(form.minSpend), maxUses: Number(form.maxUses),
        recipientEmail: form.recipientEmail.trim() || null,
        startsAt: `${form.startsAt}T00:00:00+07:00`,
        endsAt: `${form.endsAt}T23:59:59+07:00`,
      });
      setSuccess(`Đã phát mã ${form.code.toUpperCase()}.`);
      setForm({ ...form, code: "" }); state.reload();
      window.dispatchEvent(new Event("notifications-change"));
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }
  async function toggle(v) {
    setError("");
    try { await api(`/admin/vouchers/${encodeURIComponent(v.code)}`, "PATCH", { enabled: !v.enabled }); state.reload(); }
    catch (err) { setError(err.message); }
  }
  return <>
    <section className="portal-section-title"><div><p className="portal-eyebrow">ƯU ĐÃI AEROVA</p><h2>Phát mã giảm giá cho chuyến bay và kỳ nghỉ</h2><p>Phát cho mọi khách hoặc nhập email để gửi riêng. Mã được chốt trên đơn trước khi thanh toán mô phỏng.</p></div></section>
    <section className="portal-panel portal-form"><h2>Tạo mã giảm giá</h2>
      <Notice error={error} />{success && <p role="status">{success}</p>}
      <form onSubmit={issue}>
        <div className="portal-form-grid">
          <label>Mã giảm giá<input required minLength={4} maxLength={32} pattern="[A-Za-z0-9_-]{4,32}" placeholder="BAYTHANG10" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value.toUpperCase() })} /></label>
          <label>Áp dụng cho<select value={form.scope} onChange={(e) => setForm({ ...form, scope: e.target.value })}><option value="FLIGHT">Vé máy bay</option><option value="HOLIDAY">Gói kỳ nghỉ</option></select></label>
          <label>Loại giảm<select value={form.kind} onChange={(e) => setForm({ ...form, kind: e.target.value })}><option value="PERCENT">Theo phần trăm</option><option value="FIXED">Số tiền cố định</option></select></label>
          <label>{form.kind === "PERCENT" ? "Giảm (%)" : "Giảm (đ)"}<input type="number" min="1" max={form.kind === "PERCENT" ? "100" : undefined} required value={form.value} onChange={(e) => setForm({ ...form, value: e.target.value })} /></label>
          <label>Giảm tối đa (đ)<input type="number" min="1" required value={form.maxDiscount} onChange={(e) => setForm({ ...form, maxDiscount: e.target.value })} /></label>
          <label>Đơn tối thiểu (đ)<input type="number" min="0" required value={form.minSpend} onChange={(e) => setForm({ ...form, minSpend: e.target.value })} /></label>
          <label>Tổng lượt dùng<input type="number" min="1" required value={form.maxUses} onChange={(e) => setForm({ ...form, maxUses: e.target.value })} /></label>
          <label>Thư điện tử người nhận (để trống: mọi khách)<input type="email" value={form.recipientEmail} onChange={(e) => setForm({ ...form, recipientEmail: e.target.value })} placeholder="khach@example.com" /></label>
          <label>Bắt đầu<input type="date" required value={form.startsAt} onChange={(e) => setForm({ ...form, startsAt: e.target.value })} /></label>
          <label>Hết hạn<input type="date" required min={form.startsAt} value={form.endsAt} onChange={(e) => setForm({ ...form, endsAt: e.target.value })} /></label>
        </div>
        <p className="portal-caption">Mỗi tài khoản dùng mỗi mã tối đa một lần. Đơn chưa thanh toán hết hạn hoặc đã hoàn tiền được trả lượt.</p>
        <button className="portal-button" disabled={busy}>{busy ? "Đang phát…" : "Phát mã giảm giá"}</button>
      </form>
    </section>
    <section className="portal-panel"><h2>Mã giảm giá đã phát</h2>
      {!state.data ? <State state={state} /> : <Table headers={["Mã / người nhận", "Dịch vụ", "Ưu đãi", "Hiệu lực", "Lượt dùng", "Trạng thái"]}>
        {state.data.map((v) => <tr key={v.code}>
          <td><b>{v.code}</b><br /><small>{v.recipientEmail || "Mọi khách hàng"}</small></td>
          <td>{v.scope === "FLIGHT" ? "Vé máy bay" : "Gói kỳ nghỉ"}</td>
          <td>{v.kind === "PERCENT" ? `${v.discountValue}%` : currency(v.discountValue)}<br /><small>Tối đa {currency(v.maxDiscount)} · Từ {currency(v.minSpend)}</small></td>
          <td>{new Date(v.startsAt).toLocaleDateString("vi-VN")} – {new Date(v.endsAt).toLocaleDateString("vi-VN")}</td>
          <td>{v.uses}/{v.maxUses}</td>
          <td><button className="portal-button portal-button-light" onClick={() => toggle(v)}>{v.enabled ? "Tạm dừng" : "Bật lại"}</button></td>
        </tr>)}
      </Table>}
      {state.data?.length === 0 && <p>Chưa phát mã giảm giá nào.</p>}
    </section>
  </>;
}
