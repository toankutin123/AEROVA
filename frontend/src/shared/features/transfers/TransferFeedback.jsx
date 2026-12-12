import { useState } from "react";
import { api } from "../../services/auth.js";
import { Notice } from "../../layouts/PortalLayout.jsx";
import { currency } from "../../data/holidays.js";
import "../../styles/commerce.css";
import { useCommerce } from "../../hooks/useCommerce.js";
import { State } from "../../components/commerce/CommerceUI.jsx";
import { methods } from "../../data/commerce.js";
import { PaymentBox } from "../payment/PaymentBox.jsx";
import { dateTime } from "../../data/commerce.js";
export function TransferFeedback({ trip, customer }) {
  const state = useCommerce(`/transfers/${trip.id}/extras`),
    [driverRating, setDriverRating] = useState(5),
    [qualityRating, setQualityRating] = useState(5),
    [comment, setComment] = useState(""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/transfers/${trip.id}/review`, "POST", {
        driverRating,
        qualityRating,
        comment,
      });
      state.reload();
      window.dispatchEvent(new Event("notifications-change"));
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <State state={state} />;
  const { review, payment } = state.data;
  return (
    <div className="commerce-feedback">
      <Notice error={error || state.error} />
      {payment ? (
        <p className="portal-success">
          Đã thanh toán mô phỏng {currency(payment.amount)} ·{" "}
          {methods[payment.method]}
        </p>
      ) : (
        customer && (
          <PaymentBox
            type="TRANSFER"
            targetId={trip.id}
            amount={trip.price}
            onPaid={state.reload}
          />
        )
      )}
      {review ? (
        <div className="commerce-review">
          <strong>
            Tài xế: {review.driverRating}/5 ★ · Chất lượng:{" "}
            {review.qualityRating}/5 ★
          </strong>
          <p>{review.comment || "Khách không để lại nhận xét."}</p>
          <small>{dateTime(review.createdAt)}</small>
        </div>
      ) : customer ? (
        <form className="portal-form" onSubmit={submit}>
          <h3>Đánh giá chuyến đã hoàn thành</h3>
          <div className="portal-form-grid">
            {[
              ["Tài xế", driverRating, setDriverRating],
              ["Chất lượng chuyến đi", qualityRating, setQualityRating],
            ].map(([label, value, set]) => (
              <label key={label}>
                {label}
                <select
                  value={value}
                  onChange={(e) => set(Number(e.target.value))}
                >
                  {[5, 4, 3, 2, 1].map((n) => (
                    <option key={n} value={n}>
                      {n} / 5 sao
                    </option>
                  ))}
                </select>
              </label>
            ))}
          </div>
          <label>
            Nhận xét
            <textarea
              rows="3"
              maxLength="1000"
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              placeholder="Tài xế, độ sạch của xe, sự thoải mái…"
            />
          </label>
          <button className="portal-button" disabled={busy}>
            {busy ? "Đang gửi…" : "Gửi đánh giá"}
          </button>
          <small>Mỗi chuyến được đánh giá một lần.</small>
        </form>
      ) : (
        <p>Khách chưa đánh giá chuyến này.</p>
      )}
    </div>
  );
}
