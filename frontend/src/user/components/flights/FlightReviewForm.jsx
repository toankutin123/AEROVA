import { useState } from "react";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { api } from "../../../shared/services/auth.js";
import "../../styles/flight-discovery.css";

// Chỉ hiển thị sau khi backend xác nhận vé thuộc khách, đã thanh toán và đã hạ cánh.
export default function FlightReviewForm({ leg, onSaved }) {
  const state = useCommerce(`/flight-bookings/${leg.id}/review`);
  const [rating, setRating] = useState(5);
  const [comfort, setComfort] = useState(5);
  const [comment, setComment] = useState("");
  const [publicComment, setPublicComment] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");

  async function send(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/flight-bookings/${leg.id}/review`, "POST", {
        rating,
        comfortRating: comfort,
        comment,
        publicComment,
      });
      state.reload();
      onSaved?.();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  if (!state.data) return null;
  if (Object.keys(state.data.review).length) {
    return (
      <div className="flight-review-saved">
        <b>★ Đánh giá của bạn: {state.data.review.rating}/5</b>
        <p>{state.data.review.comment || "Cảm ơn bạn đã chia sẻ trải nghiệm."}</p>
        <small>{state.data.review.publicComment ? "Nhận xét này được chia sẻ với người tìm chuyến trên cùng tuyến." : "Nhận xét này chỉ hiển thị cho bạn và quản trị viên."}</small>
      </div>
    );
  }
  if (!state.data.eligible) return null;

  return (
    <form onSubmit={send} className="flight-review-form">
      <p className="flight-eyebrow">SAU CHUYẾN BAY</p>
      <h4>Chuyến này thế nào với bạn?</h4>
      <div>
        <label>
          Trải nghiệm bay
          <select value={rating} onChange={(e) => setRating(Number(e.target.value))}>
            {[5, 4, 3, 2, 1].map((n) => <option value={n} key={n}>{n} / 5 sao</option>)}
          </select>
        </label>
        <label>
          Thoải mái trên chuyến
          <select value={comfort} onChange={(e) => setComfort(Number(e.target.value))}>
            {[5, 4, 3, 2, 1].map((n) => <option value={n} key={n}>{n} / 5 sao</option>)}
          </select>
        </label>
      </div>
      <label>
        Nhận xét
        <textarea maxLength={1000} rows={3} value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Điều bạn hài lòng hoặc muốn hãng cải thiện…" />
      </label>
      <label className="flight-review-consent"><input type="checkbox" checked={publicComment} disabled={!comment.trim()} onChange={(e) => setPublicComment(e.target.checked)} /> Chia sẻ nhận xét này với người tìm vé (không hiện tên và mã đặt chỗ). Vui lòng không nhập số điện thoại hay thông tin cá nhân.</label>
      {error && <p role="alert">{error}</p>}
      <button type="submit" disabled={busy}>{busy ? "Đang gửi…" : "Gửi đánh giá chuyến bay ↗"}</button>
    </form>
  );
}
