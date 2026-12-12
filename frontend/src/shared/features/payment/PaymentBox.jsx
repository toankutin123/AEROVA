import { useState } from "react";
import { api } from "../../services/auth.js";
import { Notice } from "../../layouts/PortalLayout.jsx";
import { currency } from "../../data/holidays.js";
import "../../styles/commerce.css";
import { useCommerce } from "../../hooks/useCommerce.js";
import { State } from "../../components/commerce/CommerceUI.jsx";
import { methods } from "../../data/commerce.js";
export function PaymentBox({ type, targetId, amount, onPaid }) {
  const config = useCommerce("/commerce/config", 0);
  const [method, setMethod] = useState("DEMO_BANK"),
    [outcome, setOutcome] = useState("SUCCESS"),
    [busy, setBusy] = useState(false),
    [message, setMessage] = useState(""),
    [error, setError] = useState("");
  async function pay(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    setMessage("");
    try {
      const p = await api(
        type === "HOLIDAY"
          ? `/holiday-orders/${targetId}/pay`
          : "/payments/demo",
        "POST",
        {
          type,
          targetId,
          method,
          outcome,
        },
      );
      window.dispatchEvent(new Event("notifications-change"));
      if (p.status === "SUCCEEDED") {
        setMessage("Đã thanh toán mô phỏng thành công.");
        onPaid();
      } else setMessage(p.message);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!config.data) return <State state={config} />;
  if (!config.data.demoPayments)
    return <p>Chưa cấu hình thanh toán. Chế độ mô phỏng đang tắt.</p>;
  return (
    <form className="portal-form commerce-payment" onSubmit={pay}>
      <h3>Thanh toán {currency(amount)}</h3>
      <p className="portal-caption">
        MÔ PHỎNG · Không thu tiền thật. Không nhập số thẻ hay thông tin ngân
        hàng.
      </p>
      <Notice error={error} success={message} />
      <div className="portal-form-grid">
        <label>
          Phương thức
          <select value={method} onChange={(e) => setMethod(e.target.value)}>
            {Object.entries(methods).map(([v, l]) => (
              <option key={v} value={v}>
                {l}
              </option>
            ))}
          </select>
        </label>
        <label>
          Kịch bản kiểm thử
          <select value={outcome} onChange={(e) => setOutcome(e.target.value)}>
            <option value="SUCCESS">Thành công</option>
            <option value="FAILED">Thất bại</option>
            <option value="CANCELLED">Hủy thao tác</option>
          </select>
        </label>
      </div>
      <button className="portal-button" disabled={busy}>
        {busy ? "Đang xử lý…" : "Xác nhận thanh toán mô phỏng"}
      </button>
    </form>
  );
}
