import { useState } from "react";
import { api } from "../../services/auth.js";
import { useCommerce } from "../../hooks/useCommerce.js";
import { currency } from "../../data/holidays.js";

/** Nhập mã trên đơn chờ thanh toán; giá giảm được backend chốt và tải lại chi tiết. */
export function VoucherApply({ scope, orderId, applied, reload }) {
  const [code, setCode] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const available = useCommerce("/vouchers");
  const options = (available.data || []).filter((v) => v.scope === scope);
  if (applied) return <p className="voucher-applied">✓ Mã <b>{applied.code}</b> đã giảm <b>{currency(applied.discount)}</b> · Giá gốc {currency(applied.originalTotal)}</p>;
  async function submit(e) {
    e.preventDefault();
    if (!code.trim()) return;
    setBusy(true); setError("");
    try {
      await api(scope === "FLIGHT" ? `/v2/bookings/${orderId}/voucher` : `/holiday-orders/${orderId}/voucher`, "POST", { code: code.trim() });
      reload();
    } catch (err) { setError(err.message); }
    finally { setBusy(false); }
  }
  return <div className="voucher-apply">
    <form onSubmit={submit} className="portal-filterbar">
      <label>Mã giảm giá<input value={code} onChange={(e) => setCode(e.target.value.toUpperCase())} placeholder="Nhập mã giảm giá" maxLength={32} /></label>
      <button className="portal-button portal-button-light" disabled={busy || !code.trim()}>{busy ? "Đang áp dụng…" : "Áp dụng"}</button>
    </form>
    {!!options.length && <p className="portal-caption">Mã khả dụng: {options.map((v) => <button type="button" className="voucher-pick" onClick={() => setCode(v.code)} key={v.code}>{v.code} · {v.kind === "PERCENT" ? `${v.discountValue}%` : currency(v.discountValue)}</button>)}</p>}
    {error && <p role="alert" className="portal-error">{error}</p>}
  </div>;
}
