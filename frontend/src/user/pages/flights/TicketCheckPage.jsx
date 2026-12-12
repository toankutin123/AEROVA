import { useEffect, useState } from "react";
import { Link, useLocation } from "react-router-dom";
import { api } from "../../../shared/services/auth.js";
import PortalLayout, { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import "../../../shared/styles/booking-v2.css";
import { bookingStatus } from "../../../shared/features/booking/bookingHelpers.jsx";
export function TicketCheck() {
  const params = new URLSearchParams(useLocation().search),
    token = params.get("token") || "";
  const [number, setNumber] = useState(params.get("number") || ""),
    [result, setResult] = useState(null),
    [error, setError] = useState(""),
    [busy, setBusy] = useState(false);
  async function lookup(e) {
    e?.preventDefault();
    setBusy(true);
    setError("");
    setResult(null);
    try {
      setResult(
        await api(
          token
            ? `/v2/tickets/verify?token=${encodeURIComponent(token)}`
            : `/v2/tickets/lookup?number=${encodeURIComponent(number.trim())}`,
        ),
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  useEffect(() => {
    if (token) lookup();
  }, [token]);
  return (
    <PortalLayout title="Kiểm tra vé điện tử.">
      <section className="portal-panel">
        <form className="portal-form" onSubmit={lookup}>
          {!token && (
            <label>
              Mã vé điện tử
              <input
                required
                maxLength={40}
                value={number}
                onChange={(e) => setNumber(e.target.value)}
                placeholder="AVT-…"
              />
            </label>
          )}
          <button className="portal-button" disabled={busy}>
            {busy ? "Đang kiểm tra…" : "Kiểm tra vé"}
          </button>
        </form>
        <Notice error={error} />
        {result && (
          <>
            <h2>
              {result.valid
                ? "Vé mô phỏng còn hiệu lực"
                : result.needsResponse
                  ? "Vé đang chờ xử lý thay đổi lịch"
                  : "Vé không còn hiệu lực"}
            </h2>
            {result.ticketNumber && (
              <p className="v2-ticket-number">Mã vé: {result.ticketNumber}</p>
            )}
            <p>
              PNR: {result.pnr} · {bookingStatus[result.status]}
            </p>
          </>
        )}
        <p>
          Chỉ chủ vé hoặc quản trị viên được tra cứu. Vé mô phỏng không có giá trị lên
          máy bay.
        </p>
        <Link to="/my-trips">Về chuyến đi của tôi</Link>
      </section>
    </PortalLayout>
  );
}
