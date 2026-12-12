import { Loading, Notice } from "../../layouts/PortalLayout.jsx";
import "../../styles/booking-v2.css";
export const bookingStatus = {
  PENDING_PAYMENT: "Đang giữ ghế",
  CONFIRMED: "Đã xác nhận",
  EXPIRED: "Hết hạn",
  CANCELLED: "Đã hủy",
  REFUNDED: "Đã hoàn tiền mô phỏng",
};
export const time = (value) =>
  new Date(value).toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    dateStyle: "short",
    timeStyle: "short",
  });
export const cabinName = (value) =>
  value === "BUSINESS" ? "Thương gia" : "Phổ thông";
export const fare = (f, cabin) =>
  cabin === "BUSINESS"
    ? (f.businessPrice ?? Math.floor((f.price * 180) / 100))
    : f.price;
export const emptyPassenger = () => ({
  fullName: "",
  dateOfBirth: "",
  gender: "OTHER",
  documentNumber: "",
});
export function transferLink(leg, direction = "TO_AIRPORT") {
  return `/transfers/new?${new URLSearchParams({ bookingId: leg.id, direction })}`;
}
export function Load({ state }) {
  return state.error ? (
    <section className="portal-panel">
      <Notice error={state.error} />
      <button className="portal-button" onClick={state.reload}>
        Thử lại
      </button>
    </section>
  ) : (
    <Loading />
  );
}
