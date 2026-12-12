import { useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import QRCode from "qrcode";
import { FlightImpacts } from "../flights/FlightImpacts.jsx";
import { api } from "../../services/auth.js";
import { Notice } from "../../layouts/PortalLayout.jsx";
import { cities } from "../../data/commerce.js";
import { useCommerce } from "../../hooks/useCommerce.js";
import { currency } from "../../data/holidays.js";
import "../../styles/booking-v2.css";
import { Load } from "./bookingHelpers.jsx";
import { bookingStatus } from "./bookingHelpers.jsx";
import { time } from "./bookingHelpers.jsx";
import { cabinName } from "./bookingHelpers.jsx";
import { transferLink } from "./bookingHelpers.jsx";
import FlightReviewForm from "../../../user/components/flights/FlightReviewForm.jsx";
import { VoucherApply } from "../promotion/VoucherApply.jsx";
import BoardingReveal from "../../components/cinema/BoardingReveal.jsx";
import RouteRibbon from "../../components/cinema/RouteRibbon.jsx";
export function TicketQr({ token }) {
  const [src, setSrc] = useState("");
  useEffect(() => {
    let live = true;
    QRCode.toDataURL(
      `${window.location.origin}/ticket-check?token=${encodeURIComponent(token)}`,
      {
        width: 180,
        margin: 2,
        errorCorrectionLevel: "M",
      },
    )
      .then((url) => live && setSrc(url))
      .catch(() => {});
    return () => {
      live = false;
    };
  }, [token]);
  return src ? (
    <img className="v2-qr" src={src} alt="QR kiểm tra vé mô phỏng" />
  ) : (
    <span>Đang tạo mã QR…</span>
  );
}
export function BookingV2Detail({ orderId, admin = false }) {
  const params = useParams(),
    id = orderId || params.id,
    state = useCommerce(`/v2/bookings/${id}`, 15000);
  const [now, setNow] = useState(Date.now()),
    [method, setMethod] = useState("DEMO_BANK"),
    [outcome, setOutcome] = useState("SUCCESS"),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [success, setSuccess] = useState(""),
    [cancelOpen, setCancelOpen] = useState(false),
    [reason, setReason] = useState("");
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);
  async function mutate(action, body) {
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      const result = await api(`/v2/bookings/${id}/${action}`, "POST", body);
      setSuccess(
        action === "pay"
          ? result.status === "CONFIRMED"
            ? "Thanh toán mô phỏng thành công. Vé đã được xác nhận."
            : "Giao dịch chưa thành công. Bạn có thể thử lại trước khi hết hạn."
          : "Đã cập nhật hủy/hoàn tiền theo chính sách.",
      );
      setCancelOpen(false);
      state.reload();
      window.dispatchEvent(new Event("notifications-change"));
    } catch (e) {
      setError(e.message);
      state.reload();
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <Load state={state} />;
  const o = state.data,
    seconds = Math.max(0, Math.floor((new Date(o.expiresAt) - now) / 1000));
  return (
    <>
      <FlightImpacts admin={admin} orderId={id} onChange={state.reload} />
      <Notice error={error || state.error} success={success} />
      <Link to={admin ? "/admin/bookings" : "/my-trips"}>
        ← Danh sách đơn vé
      </Link>
      <BoardingReveal key={`${id}:${o.status}`} id={id} confirmed={o.status === "CONFIRMED" && !o.needsResponse}>
      <section className="portal-panel v2-ticket">
        <div className="v2-ticket-head">
          <div>
            <p className="portal-eyebrow">AEROVA · VÉ ĐIỆN TỬ MÔ PHỎNG</p>
            <small>Mã đặt chỗ (PNR)</small>
            <h2>{o.pnr}</h2>
            <span className="portal-chip">{bookingStatus[o.status]}</span>
          </div>
          {o.status === "CONFIRMED" && !o.needsResponse && (
            <TicketQr token={o.ticketToken} />
          )}
        </div>
        {o.legs[0] && <RouteRibbon origin={o.legs[0].origin} destination={o.legs[0].destination} />}
        <p>
          {o.contactName} · {o.contactEmail} · {o.contactPhone}
        </p>
        {o.legs.map((leg) => (
          <div className="v2-summary-leg" key={leg.id}>
            <h3>
              {leg.code} · {cities[leg.origin]} → {cities[leg.destination]}
            </h3>
            <p>
              Khởi hành {time(leg.departure)} · Đến {time(leg.arrival)}
            </p>
            <p>
              {cabinName(leg.cabin)} · {currency(leg.total)}
            </p>
            {o.passengers.map((p) => (
              <p key={p.passengerIndex}>
                <b>{p.fullName}</b> · {p.dateOfBirth} · Ghế{" "}
                <b>
                  {
                    leg.seats.find((s) => s.passengerIndex === p.passengerIndex)
                      ?.seatCode
                  }
                </b>
                <span className="v2-issued-ticket">
                  Mã vé:{" "}
                  <strong className="v2-ticket-number">
                    {leg.tickets?.find(
                      (t) => t.passengerIndex === p.passengerIndex,
                    )?.ticketNumber ||
                      "Chưa phát hành — cần thanh toán thành công"}
                  </strong>
                </span>
              </p>
            ))}
            {!admin && o.status === "CONFIRMED" && !o.needsResponse && leg.status === "CONFIRMED" && (
              <div className="portal-actions v2-no-print"><Link to={transferLink(leg)}>Đặt xe ra sân bay {leg.origin} →</Link><Link to={transferLink(leg,"FROM_AIRPORT")}>Đặt xe đón tại {leg.destination} →</Link></div>
            )}
            {leg.paymentReference && (
              <small className="commerce-reference">
                Giao dịch {leg.paymentReference}
              </small>
            )}
            {!admin && <FlightReviewForm leg={leg} />}
          </div>
        ))}
        <p className="v2-total">Tổng giá trị: {currency(o.total)}</p>
        {o.voucher && <p>Mã giảm giá {o.voucher.code}: giảm {currency(o.voucher.discount)} từ {currency(o.voucher.originalTotal)}</p>}
        <p className="portal-caption">
          Vé phục vụ trình diễn, không có giá trị lên máy bay. QR yêu cầu đăng
          nhập đúng chủ vé hoặc quản trị viên để kiểm tra.
        </p>
        {o.status === "CONFIRMED" && !o.needsResponse && (
          <div className="portal-actions v2-no-print">
            <button className="portal-button" onClick={() => window.print()}>
              In vé / Lưu PDF
            </button>

          </div>
        )}
      </section>
      </BoardingReveal>
      {!admin && o.status === "PENDING_PAYMENT" && (
        <section className="portal-panel portal-form">
          <h2>Thanh toán để xác nhận vé</h2>
          <VoucherApply scope="FLIGHT" orderId={id} applied={o.voucher} reload={state.reload} />
          <p className="v2-countdown" role="status">
            {seconds > 0
              ? `Còn ${Math.floor(seconds / 60)} phút ${seconds % 60} giây giữ ghế`
              : "Đã hết thời hạn. Đang cập nhật trạng thái…"}
          </p>
          <p>
            Không thu tiền thật. Không nhập thông tin thẻ hay tài khoản ngân
            hàng.
          </p>
          {o.demoPayments ? (
            <>
              <div className="portal-form-grid">
                <label>
                  Phương thức
                  <select
                    aria-label="Phương thức thanh toán"
                    value={method}
                    onChange={(e) => setMethod(e.target.value)}
                  >
                    <option value="DEMO_BANK">Chuyển khoản mô phỏng</option>
                    <option value="DEMO_CARD">Thẻ mô phỏng</option>
                    <option value="DEMO_WALLET">Ví mô phỏng</option>
                  </select>
                </label>
                <label>
                  Kịch bản
                  <select
                    aria-label="Kịch bản thanh toán"
                    value={outcome}
                    onChange={(e) => setOutcome(e.target.value)}
                  >
                    <option value="SUCCESS">Thành công</option>
                    <option value="FAILED">Thất bại</option>
                    <option value="CANCELLED">Hủy thao tác</option>
                  </select>
                </label>
              </div>
              <button
                className="portal-button"
                disabled={busy || seconds === 0}
                onClick={() =>
                  mutate("pay", {
                    method,
                    outcome,
                  })
                }
              >
                Thanh toán mô phỏng {currency(o.total)}
              </button>
            </>
          ) : (
            <p>Thanh toán mô phỏng đang tắt.</p>
          )}
        </section>
      )}
      {o.refunds.length > 0 && (
        <section className="portal-panel">
          <h2>Hoàn tiền mô phỏng</h2>
          <p>
            Đã hoàn:{" "}
            <b>{currency(o.refunds.reduce((s, r) => s + r.amount, 0))}</b> · Phí
            hủy: {currency(o.refunds.reduce((s, r) => s + r.fee, 0))}
          </p>
          {o.refunds.map((r) => (
            <p key={r.reference} className="commerce-reference">
              {r.reference} · {time(r.refundedAt)}
            </p>
          ))}
        </section>
      )}
      <section className="portal-panel">
        <h2>Chính sách hủy</h2>
        <p>{o.cancellation.policy}</p>
        {!admin && o.cancellation.allowed && (
          <>
            <button
              className="portal-button portal-button-light"
              disabled={busy}
              onClick={() => setCancelOpen((v) => !v)}
            >
              Yêu cầu hủy / xem tiền hoàn
            </button>
            {cancelOpen && (
              <form
                className="portal-form v2-cancel"
                onSubmit={(e) => {
                  e.preventDefault();
                  mutate("cancel", {
                    reason,
                  });
                }}
              >
                <p>
                  Phí hủy: <b>{currency(o.cancellation.fee)}</b> · Hoàn lại:{" "}
                  <b>{currency(o.cancellation.refund)}</b>. Hủy toàn bộ{" "}
                  {o.legs.length} chặng.
                </p>
                <label>
                  Lý do hủy
                  <textarea
                    aria-label="Lý do hủy"
                    required
                    maxLength={500}
                    value={reason}
                    onChange={(e) => setReason(e.target.value)}
                  />
                </label>
                <div className="portal-actions">
                  <button className="portal-button" disabled={busy}>
                    Xác nhận hủy hành trình
                  </button>
                  <button
                    type="button"
                    className="portal-text-button"
                    disabled={busy}
                    onClick={() => setCancelOpen(false)}
                  >
                    Giữ lại vé
                  </button>
                </div>
              </form>
            )}
          </>
        )}
      </section>
      <section className="portal-panel">
        <h2>Lịch sử đơn vé</h2>
        <ol className="v2-timeline">
          {o.events.map((event, i) => (
            <li key={i}>
              <b>{event.message}</b>
              <small>{time(event.createdAt)}</small>
            </li>
          ))}
        </ol>
      </section>
    </>
  );
}
