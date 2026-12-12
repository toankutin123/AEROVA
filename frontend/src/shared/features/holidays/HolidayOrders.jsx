import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { api } from "../../services/auth.js";
import PortalLayout, { Notice, Loading } from "../../layouts/PortalLayout.jsx";
import { useCommerce } from "../../hooks/useCommerce.js";
import { PaymentBox } from "../payment/PaymentBox.jsx";
import { vnDay } from "../../data/commerce.js";
import { currency, displayDate } from "../../data/holidays.js";
import { labels } from "./OrderSummary.jsx";
import { Summary } from "./OrderSummary.jsx";
import HolidayReviewForm from "./HolidayReviewForm.jsx";
import { VoucherApply } from "../promotion/VoucherApply.jsx";
import TravelSticker, { holidaySticker } from "../../components/illustrations/TravelSticker.jsx";
import BoardingReveal from "../../components/cinema/BoardingReveal.jsx";
import "../../../user/styles/travel-hub.css";
import "../../../user/styles/holiday-orders.css";
export function OrderCard({ o, admin, reload }) {
  const [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  async function cancel() {
    if (
      !window.confirm(
        o.status === "CONFIRMED"
          ? "Hủy gói kỳ nghỉ và hoàn đủ tiền mô phỏng?"
          : "Hủy đơn gói kỳ nghỉ chưa thanh toán?",
      )
    )
      return;
    setBusy(true);
    try {
      await api(`/holiday-orders/${o.id}/cancel`, "POST");
      reload();
      window.dispatchEvent(new Event("notifications-change"));
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <BoardingReveal key={`${o.id}:${o.status}`} id={`holiday-${o.id}`} confirmed={o.status === "CONFIRMED" && o.payment?.status === "SUCCEEDED" && !o.payment?.refundedAt} title="PHIẾU XÁC NHẬN KỲ NGHỈ">
    <section className={`portal-panel ${!admin ? "holiday-order-detail" : ""}`}>
      {!admin && <div className="holiday-order-hero"><img src={o.snapshot?.image || "/holidays/danang.jpg"} alt={`Khung cảnh ${o.snapshot?.city || "điểm đến"}`} onError={(e) => { e.currentTarget.onerror = null; e.currentTarget.src = "/holidays/danang.jpg"; }} /><div><span>HÀNH TRÌNH CỦA BẠN · GÓI KỲ NGHỈ #{o.id}</span><h2>{o.snapshot?.city}</h2><p>{o.snapshot?.title}</p></div></div>}
      <div className="portal-section-title">
        <h2>Gói kỳ nghỉ #{o.id}</h2>
        <span className="portal-chip">{labels[o.status]}</span>
      </div>
      <Notice error={error} />
      {!admin ? <div className="holiday-order-overview">
        <div><Summary p={o.snapshot} /></div>
        <aside className="holiday-order-itinerary"><span className="portal-eyebrow">LỊCH TRÌNH ĐÃ ĐẶT</span><h3>{o.snapshot?.nights + 1} ngày tại {o.snapshot?.city}</h3>
          {Array.isArray(o.snapshot?.itinerary) && o.snapshot.itinerary.length ? <ol>{o.snapshot.itinerary.map((item, i) => <li key={i}><b>Ngày {i + 1}</b><span>{item}</span></li>)}</ol> : <p>Lịch trình được xác nhận theo gói kỳ nghỉ tại thời điểm đặt.</p>}
          <small>Nơi lưu trú: {o.snapshot?.stay || "Theo gói kỳ nghỉ đã chọn"}</small>
        </aside>
      </div> : <Summary p={o.snapshot} />}
      <p>
        Liên hệ: {o.contactName} · {o.contactEmail} · {o.contactPhone}
      </p>
      {admin && <p>Tài khoản: {o.displayName}</p>}
      <p><b>Thành tiền: {currency(o.total)}</b>{o.voucher && <> · Mã giảm giá {o.voucher.code} giảm {currency(o.voucher.discount)} từ {currency(o.voucher.originalTotal)}</>}</p>
      {o.payment && (
        <p>
          Mã giao dịch:{" "}
          <strong
            style={{
              overflowWrap: "anywhere",
            }}
          >
            {o.payment.reference}
          </strong>{" "}
          · {currency(o.payment.amount)}
          {o.payment.refundedAt && (
            <>
              {" "}
              · Đã hoàn đủ tiền ngày{" "}
              {new Date(o.payment.refundedAt).toLocaleString("vi-VN")}
            </>
          )}
        </p>
      )}
      {o.status === "PENDING_PAYMENT" && (
        <>
          <p>
            Giữ giá đến{" "}
            {new Date(o.expiresAt).toLocaleString("vi-VN", {
              timeZone: "Asia/Ho_Chi_Minh",
            })}{" "}
            (giờ Việt Nam). Giá đã chốt, không đổi theo lần sửa gói kỳ nghỉ tiếp theo.
          </p>
          {!admin && (
            <VoucherApply scope="HOLIDAY" orderId={o.id} applied={o.voucher} reload={reload} />
          )}
          {!admin && (
            <PaymentBox
              type="HOLIDAY"
              targetId={o.id}
              amount={o.total}
              onPaid={reload}
            />
          )}
        </>
      )}
      {!admin &&
        (o.status === "PENDING_PAYMENT" ||
          (o.status === "CONFIRMED" && o.departureDate > vnDay())) && (
          <button
            className="portal-button portal-button-light"
            disabled={busy}
            onClick={cancel}
          >
            {o.status === "CONFIRMED" ? "Hủy & hoàn đủ tiền mô phỏng" : "Hủy đơn"}
          </button>
        )}
      {["EXPIRED", "CANCELLED", "REFUNDED"].includes(o.status) && !admin && (
        <Link to={`/holidays/${o.packageId}`}>
          Chọn lại gói kỳ nghỉ và tạo đơn mới →
        </Link>
      )}
      {!admin && o.status === "CONFIRMED" && o.payment?.status === "SUCCEEDED" &&
        !o.payment?.refundedAt && o.snapshot?.returnDate < vnDay() &&
        <HolidayReviewForm orderId={o.id} />}
      <details>
        <summary>Lịch sử đơn</summary>
        {o.events.map((event, i) => (
          <p key={i}>
            {new Date(event.createdAt).toLocaleString("vi-VN")} ·{" "}
            {event.message}
          </p>
        ))}
      </details>
      <p className="portal-caption">
        Đơn mô phỏng · Không phát hành vé máy bay/phòng khách sạn thật.
      </p>
    </section>
    </BoardingReveal>
  );
}
function HolidayOrderTile({ order }) {
  const p = order.snapshot;
  return <article className="holiday-order-tile postcard-order-tile">
    <Link className="holiday-order-tile-image" to={`/holiday-orders/${order.id}`} aria-label={`Xem gói kỳ nghỉ ${p.city}, đơn số ${order.id}`}>
      <img src={p.image || "/holidays/danang.jpg"} alt={`Khung cảnh ${p.city}`} loading="lazy" onError={(e) => { e.currentTarget.onerror = null; e.currentTarget.src = "/holidays/danang.jpg"; }} />
      <span>{p.city}</span><TravelSticker kind={holidaySticker(p)} size={90} className="postcard-order-sticker" />
    </Link>
    <div className="holiday-order-tile-body">
      <div className="holiday-order-tile-meta"><span>BƯU THIẾP / GÓI KỲ NGHỈ #{order.id}</span><span className="portal-chip">{labels[order.status]}</span></div>
      <h2>{p.title || p.city}</h2>
      <p>{p.config?.origin === "HAN" ? "Hà Nội" : p.config?.origin === "SGN" ? "TP. Hồ Chí Minh" : p.config?.origin} → {p.city}</p>
      <p>{displayDate(p.config?.date, { day: "2-digit", month: "2-digit", year: "numeric" })} → {displayDate(p.returnDate, { day: "2-digit", month: "2-digit", year: "numeric" })} · {p.config?.adults} khách · {p.nights} đêm</p>
      <div className="holiday-order-tile-bottom"><strong>{currency(order.total)}</strong><Link to={`/holiday-orders/${order.id}`}>Xem chi tiết →</Link></div>
    </div>
  </article>;
}
export function HolidayOrders({ admin = false, embedded = false }) {
  const { id } = useParams();
  const state = useCommerce(
    admin
      ? "/admin/holiday-orders"
      : id
        ? `/holiday-orders/${id}`
        : "/holiday-orders",
    10000,
  );
  const content = (
    <>
      <Notice error={state.error} />
      <p>
        <Link to="/holidays">Khám phá gói kỳ nghỉ</Link>
        {!admin && (
          <>
            {" "}
            · <Link to="/holiday-orders">Tất cả đơn gói kỳ nghỉ</Link>
          </>
        )}
      </p>
      {!state.data ? (
        <Loading />
      ) : Array.isArray(state.data) && !admin ? <div className="holiday-order-grid">{state.data.map((o) => <HolidayOrderTile key={o.id} order={o} />)}</div>
        : (Array.isArray(state.data) ? state.data : [state.data]).map((o) => (
          <OrderCard key={o.id} o={o} admin={admin} reload={state.reload} />
        ))}
      {Array.isArray(state.data) && !state.data.length && (
        <p>Chưa có đơn gói kỳ nghỉ. Chọn kỳ nghỉ để bắt đầu.</p>
      )}
    </>
  );
  return embedded ? (
    content
  ) : (
    <PortalLayout title="Đơn gói kỳ nghỉ">{content}</PortalLayout>
  );
}
