import { useState } from "react";
import { api } from "../../services/auth.js";
import { useCommerce } from "../../hooks/useCommerce.js";

// Chỉ hiện biểu mẫu khi backend xác nhận combo đã thanh toán và qua ngày kết thúc.
export default function HolidayReviewForm({ orderId, onSaved }) {
  const state = useCommerce(`/holiday-orders/${orderId}/review`, 0);
  const [rating, setRating] = useState(5);
  const [stayRating, setStayRating] = useState(5);
  const [comment, setComment] = useState("");
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  async function submit(event) {
    event.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/holiday-orders/${orderId}/review`, "POST", { rating, stayRating, comment });
      state.reload();
      onSaved?.();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <p role="status">{state.error || "Đang kiểm tra quyền đánh giá…"}</p>;
  if (Object.keys(state.data.review).length) return <div className="travel-review-saved"><b>★ {state.data.review.rating}/5 · Đánh giá gói kỳ nghỉ của bạn</b><p>{state.data.review.comment || "Cảm ơn bạn đã chia sẻ trải nghiệm."}</p></div>;
  if (!state.data.eligible) return <p className="portal-caption">Chỉ đánh giá sau khi đã dùng gói kỳ nghỉ và kết thúc kỳ nghỉ.</p>;
  return <form className="travel-review-form" onSubmit={submit}>
    <h4>Trải nghiệm gói kỳ nghỉ của bạn</h4>
    <div className="travel-review-fields">
      <label>Toàn bộ kỳ nghỉ<select value={rating} onChange={(e) => setRating(Number(e.target.value))}>{[5,4,3,2,1].map((n) => <option value={n} key={n}>{n} / 5 sao</option>)}</select></label>
      <label>Lưu trú<select value={stayRating} onChange={(e) => setStayRating(Number(e.target.value))}>{[5,4,3,2,1].map((n) => <option value={n} key={n}>{n} / 5 sao</option>)}</select></label>
    </div>
    <label>Nhận xét<textarea rows={3} maxLength={1000} value={comment} onChange={(e) => setComment(e.target.value)} placeholder="Điều bạn thích hoặc muốn cải thiện…" /></label>
    {error && <p role="alert">{error}</p>}
    <button className="portal-button" disabled={busy}>{busy ? "Đang gửi…" : "Gửi đánh giá gói kỳ nghỉ →"}</button>
  </form>;
}
