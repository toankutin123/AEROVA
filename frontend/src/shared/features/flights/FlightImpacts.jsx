import { useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../../services/auth.js";
import { Notice } from "../../layouts/PortalLayout.jsx";
import { useCommerce } from "../../hooks/useCommerce.js";
import { vnDay } from "../../data/commerce.js";
import { currency } from "../../data/holidays.js";
import "../../styles/flight-operations.css";
import { localTime } from "./flightHelpers.jsx";
import { Load } from "./flightHelpers.jsx";
import { responses } from "./flightHelpers.jsx";
import { Pager } from "./flightHelpers.jsx";
import { time } from "./flightHelpers.jsx";
export function FlightImpacts({ admin = false, orderId, onChange }) {
  const state = useCommerce(
      admin ? "/admin/flight-impacts" : "/flight-impacts",
      15000,
    ),
    [filter, setFilter] = useState(""),
    [query, setQuery] = useState(""),
    [day, setDay] = useState(""),
    [page, setPage] = useState(0);
  const rows = (state.data || []).filter(
    (i) =>
      (!orderId || String(i.orderId) === String(orderId)) &&
      (!filter || i.status === filter) &&
      (!day || localTime(i.createdAt).slice(0, 10) === day) &&
      `${i.code} ${i.pnr || i.bookingId} ${i.displayName}`
        .toLowerCase()
        .includes(query.toLowerCase()),
  );
  function refresh() {
    state.reload();
    onChange?.();
    window.dispatchEvent(new Event("notifications-change"));
  }
  if (!state.data) return <Load state={state} />;
  if (
    !admin &&
    !state.data.some((i) => !orderId || String(i.orderId) === String(orderId))
  )
    return null;
  return (
    <section className="portal-panel ops-impacts">
      <h2>{admin ? "Vé bị ảnh hưởng" : "Cập nhật lịch bay của bạn"}</h2>
      <p>
        Khách đã mua vé có thể chấp nhận lịch mới, yêu cầu đổi chuyến cùng
        tuyến/hạng hoặc hoàn đủ tiền mô phỏng. Hoàn tiền áp dụng cho toàn bộ hành
        trình chưa bay, không thu phí.
      </p>
      <p className="portal-caption">
        Nếu có đặt xe đưa đón, hãy kiểm tra lại giờ đón sau khi lịch bay thay
        đổi.
      </p>
      <Notice error={state.error} />
      <div className="portal-filterbar">
        <label>
          Tìm vé / chuyến / khách
          <input
            aria-label="Tìm vé bị ảnh hưởng"
            value={query}
            onChange={(e) => {
              setQuery(e.target.value);
              setPage(0);
            }}
          />
        </label>
        <label>
          Trạng thái xử lý
          <select
            aria-label="Trạng thái xử lý"
            value={filter}
            onChange={(e) => {
              setFilter(e.target.value);
              setPage(0);
            }}
          >
            <option value="">Tất cả</option>
            {Object.entries(responses).map(([k, v]) => (
              <option key={k} value={k}>
                {v}
              </option>
            ))}
          </select>
        </label>
        <label>
          Ngày cập nhật
          <input
            aria-label="Ngày cập nhật"
            type="date"
            value={day}
            onChange={(e) => {
              setDay(e.target.value);
              setPage(0);
            }}
          />
        </label>
      </div>
      <p>{rows.length} kết quả</p>
      {rows.slice(page * 12, page * 12 + 12).map((i) => (
        <ImpactCard
          key={`${i.id}-${i.status}`}
          impact={i}
          admin={admin}
          refresh={refresh}
        />
      ))}
      {!rows.length && <p>Không có vé phù hợp.</p>}
      <Pager count={rows.length} page={page} setPage={setPage} />
    </section>
  );
}
export function ImpactCard({ impact: i, admin, refresh }) {
  const [action, setAction] = useState(""),
    [note, setNote] = useState(""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  async function respond(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/flight-impacts/${i.id}/respond`, "POST", {
        action,
        note,
      });
      refresh();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <article className="ops-impact-card">
      <div className="portal-section-title">
        <h3>
          {i.pnr || `Vé cũ #${i.bookingId}`} · {i.code}
        </h3>
        <span className="portal-chip">{responses[i.status]}</span>
      </div>
      <p>
        {i.origin} → {i.destination}
        {admin ? ` · ${i.displayName}` : ""}
      </p>
      <div className="ops-time-comparison">
        <div>
          <small>LỊCH CŨ</small>
          <b>{time(i.oldDeparture)}</b>
          <span>Đến {time(i.oldArrival)}</span>
        </div>
        <div>
          <small>
            {i.newStatus === "CANCELLED" ? "CHUYẾN ĐÃ HỦY" : "LỊCH MỚI"}
          </small>
          <b>{time(i.newDeparture)}</b>
          <span>Đến {time(i.newArrival)}</span>
        </div>
      </div>
      <p>
        <b>Lý do:</b> {i.reason}
      </p>
      <small>
        Thông báo trong ứng dụng: {time(i.notifiedAt)}
        {i.respondedAt ? ` · Xử lý/phản hồi: ${time(i.respondedAt)}` : ""}
      </small>
      {i.customerNote && <p>Khách ghi chú: {i.customerNote}</p>}
      {i.status === "REBOOKED" && (
        <p>
          Đã chuyển sang chuyến khác cùng hạng, không thu thêm tiền. Xem vé để
          biết giờ và ghế mới.
        </p>
      )}
      {i.orderId && (
        <p>
          <Link to={`${admin ? "/admin/bookings" : "/my-trips"}/${i.orderId}`}>
            Xem hành trình hiện tại →
          </Link>
        </p>
      )}
      <Notice error={error} />
      {!admin &&
        ["PENDING", "REBOOK_REQUESTED"].includes(i.status) &&
        i.bookingStatus === "CONFIRMED" && (
          <>
            <div className="portal-actions">
              {[
                ["ACCEPT", "Chấp nhận lịch mới"],
                ["REBOOK", "Yêu cầu đổi chuyến"],
                ["REFUND", "Hoàn đủ tiền mô phỏng"],
              ].map(([key, label]) => (
                <button
                  key={key}
                  className="portal-button portal-button-light"
                  disabled={busy}
                  onClick={() => setAction(key)}
                >
                  {label}
                </button>
              ))}
            </div>
            {action && (
              <form className="portal-form ops-response" onSubmit={respond}>
                <h4>
                  {action === "REFUND"
                    ? `Hoàn ${currency(i.refundTotal)} và hủy toàn bộ hành trình?`
                    : action === "ACCEPT"
                      ? "Xác nhận giữ vé theo lịch mới?"
                      : "Gửi yêu cầu đổi chuyến cho quản trị viên?"}
                </h4>
                <p>
                  {action === "REBOOK"
                    ? "Ghi ngày/giờ mong muốn. Admin sẽ cấp chuyến khác cùng tuyến, cùng hạng và thông báo lại; giờ/ghế có thể thay đổi."
                    : action === "REFUND"
                      ? "Ghế sẽ được trả lại, QR không còn hiệu lực. Không thể hoàn tác thao tác này."
                      : "Giá và ghế được giữ nguyên. Hãy kiểm tra giờ bay của cả hai chặng."}
                </p>
                <label>
                  Ghi chú
                  <textarea
                    aria-label="Ghi chú phản hồi"
                    maxLength={500}
                    value={note}
                    onChange={(e) => setNote(e.target.value)}
                  />
                </label>
                <div className="portal-actions">
                  <button className="portal-button" disabled={busy}>
                    Xác nhận lựa chọn
                  </button>
                  <button
                    type="button"
                    className="portal-text-button"
                    onClick={() => setAction("")}
                    disabled={busy}
                  >
                    Đóng
                  </button>
                </div>
              </form>
            )}
          </>
        )}
      {admin && i.status === "REBOOK_REQUESTED" && (
        <RebookForm impact={i} refresh={refresh} />
      )}
    </article>
  );
}
export function RebookForm({ impact: i, refresh }) {
  const [date, setDate] = useState(localTime(i.newDeparture).slice(0, 10)),
    [flightId, setFlightId] = useState(""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const state = useCommerce(
    `/flights?date=${date}&origin=${i.origin}&destination=${i.destination}`,
    15000,
  );
  const options = (state.data || []).filter(
    (f) =>
      f.id !== i.flightId &&
      ["SCHEDULED", "DELAYED"].includes(f.status) &&
      f.seats >= i.passengers &&
      new Date(f.departure) > new Date(Date.now() + 3600000),
  );
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/admin/flight-impacts/${i.id}/rebook`, "POST", {
        flightId: Number(flightId),
      });
      refresh();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <form className="portal-form ops-response" onSubmit={submit}>
      <h4>Cấp chuyến thay thế</h4>
      <Notice error={error || state.error} />
      <label>
        Ngày bay thay thế
        <input
          aria-label="Ngày bay thay thế"
          type="date"
          required
          min={vnDay()}
          value={date}
          onChange={(e) => {
            if (e.target.value) {
              setDate(e.target.value);
              setFlightId("");
            }
          }}
        />
      </label>
      <label>
        Chuyến thay thế
        <select
          aria-label="Chuyến thay thế"
          required
          value={flightId}
          onChange={(e) => setFlightId(e.target.value)}
        >
          <option value="">Chọn chuyến cùng tuyến</option>
          {options.map((f) => (
            <option key={f.id} value={f.id}>
              {f.code} · {time(f.departure)} · {f.seats} ghế trống
            </option>
          ))}
        </select>
      </label>
      {state.data && !options.length && (
        <p>
          Không có chuyến phù hợp ngày này. Chọn ngày khác hoặc tạo thêm chuyến
          bay.
        </p>
      )}
      <p>
        Cấp tự động {i.passengers} ghế trống cùng hạng{" "}
        {i.cabin === "BUSINESS" ? "thương gia" : "phổ thông"}. Giữ nguyên giá đã
        mua, không phát sinh giao dịch thanh toán mới.
      </p>
      <button className="portal-button" disabled={busy || !flightId}>
        Xác nhận đổi chuyến và thông báo khách
      </button>
    </form>
  );
}
