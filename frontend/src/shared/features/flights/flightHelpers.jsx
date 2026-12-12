import { Notice, Loading } from "../../layouts/PortalLayout.jsx";
import "../../styles/flight-operations.css";
export const statuses = {
  SCHEDULED: "Mở bán",
  DELAYED: "Hoãn / đổi lịch",
  CANCELLED: "Đã hủy",
  COMPLETED: "Hoàn thành",
};
export const responses = {
  PENDING: "Chờ khách phản hồi",
  ACCEPTED: "Khách đã chấp nhận",
  REBOOK_REQUESTED: "Yêu cầu đổi chuyến",
  REBOOKED: "Đã đổi chuyến",
  REFUNDED: "Đã hoàn tiền",
  CANCELLED: "Đã hủy giữ chỗ",
  SUPERSEDED: "Đã có cập nhật mới",
};
export const time = (v) =>
  new Date(v).toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
    dateStyle: "short",
    timeStyle: "short",
  });
export const localTime = (v) =>
  new Date(new Date(v).getTime() + 7 * 3600000).toISOString().slice(0, 16);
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
export function Pager({ count, page, setPage }) {
  return (
    count > 12 && (
      <div className="portal-actions">
        <button
          className="portal-button portal-button-light"
          disabled={!page}
          onClick={() => setPage(page - 1)}
        >
          ← Trước
        </button>
        <span>
          Trang {page + 1}/{Math.ceil(count / 12)}
        </span>
        <button
          className="portal-button portal-button-light"
          disabled={(page + 1) * 12 >= count}
          onClick={() => setPage(page + 1)}
        >
          Tiếp →
        </button>
      </div>
    )
  );
}
