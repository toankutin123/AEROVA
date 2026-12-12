import { currency, ORIGINS } from "../../data/holidays.js";
export const labels = {
  PENDING_PAYMENT: "Chờ thanh toán",
  CONFIRMED: "Đã thanh toán mô phỏng",
  EXPIRED: "Hết hạn giữ giá",
  CANCELLED: "Đã hủy",
  REFUNDED: "Đã hoàn tiền mô phỏng",
};
export function Summary({ p }) {
  const c = p.config;
  return (
    <>
      <h2>{p.title || p.city}</h2>
      <p>
        {ORIGINS[c.origin]} → {p.city} · {c.date} → {p.returnDate}
      </p>
      <p>
        {c.adults} người lớn · {c.rooms} phòng{" "}
        {c.room === "premium" ? "nâng hạng" : "tiêu chuẩn"} · {p.nights} đêm
      </p>
      <dl className="holiday-order-prices">
        {[
          ["Vé khứ hồi", p.flights],
          ["Lưu trú", p.stayTotal],
          ["Đưa đón", p.transferTotal],
          ["Giảm giá", -p.discount],
          ["Tổng thanh toán", p.total],
        ].map(([l, v]) => (
          <div key={l}>
            <dt>{l}</dt>
            <dd>{currency(v)}</dd>
          </div>
        ))}
      </dl>
    </>
  );
}
