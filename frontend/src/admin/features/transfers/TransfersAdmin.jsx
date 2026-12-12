import { TransferFare } from "../../../shared/features/transfers/TransferFare.jsx";
import { TRANSFER_REGIONS } from "../../../shared/data/transfers.js";
import { useEffect, useRef, useState } from "react";
import { api } from "../../../shared/services/auth.js";
import { currency } from "../../../shared/data/holidays.js";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { useData } from "../../components/TransferAdminUI.jsx";
import { Load } from "../../components/TransferAdminUI.jsx";
import { TRIPS } from "../../components/TransferAdminUI.jsx";
export function TransfersAdmin() {
  const state = useData("/admin/transfers");
  const [filter, setFilter] = useState("all"),
    [selected, setSelected] = useState(null),
    [action, setAction] = useState("REOPEN"),
    [reason, setReason] = useState(""),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [success, setSuccess] = useState("");
  const dialog = useRef(null);
  function open(t) {
    setSelected(t);
    setAction(t.status === "IN_PROGRESS" ? "CANCEL" : "REOPEN");
    setReason("");
    setError("");
    dialog.current?.showModal();
  }
  async function resolve(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/admin/transfers/${selected.id}/resolve`, "PUT", {
        action,
        reason,
        version: selected.version,
      });
      dialog.current.close();
      setSelected(null);
      state.reload();
      setSuccess("Đã xử lý chuyến và gửi thông báo cho các bên.");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <Load state={state} />;
  const rows = state.data.filter(
    (t) =>
      filter === "all" ||
      (filter === "attention" ? t.needsAttention : t.status === filter),
  );
  return (
    <>
      <Notice error={state.error} success={success} />
      <RatesEditor />
      <div className="portal-section-title">
        <p>
          {state.data.length} yêu cầu ·{" "}
          {state.data.filter((t) => t.needsAttention).length} cần xử lý
        </p>
        <div className="portal-actions">
          <button className="portal-text-button" onClick={state.reload}>
            Làm mới ↻
          </button>
          <label>
            Trạng thái
            <select
              aria-label="Trạng thái"
              value={filter}
              onChange={(e) => setFilter(e.target.value)}
            >
              <option value="all">Tất cả</option>
              <option value="attention">Cần xử lý</option>
              {Object.entries(TRIPS).map(([v, l]) => (
                <option value={v} key={v}>
                  {l}
                </option>
              ))}
            </select>
          </label>
        </div>
      </div>
      <div className="portal-table-wrap portal-panel">
        <table>
          <thead>
            <tr>
              <th>Mã</th>
              <th>Thời gian (VN)</th>
              <th>Lộ trình</th>
              <th>Khách</th>
              <th>Tài xế</th>
              <th>Giá</th>
              <th>Trạng thái</th>
              <th>Xử lý</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((t) => (
              <tr key={t.id}>
                <td>#{t.id}</td>
                <td>
                  {t.pickupDate}
                  <small>{t.pickupTime.slice(0, 5)}</small>
                </td>
                <td>
                  <strong>
                    {t.airport} ·{" "}
                    {t.direction === "TO_AIRPORT"
                      ? "Đến sân bay"
                      : "Từ sân bay"}
                  </strong>
                  <small>
                    {t.pickupAddress} → {t.dropoffAddress}
                  </small>
                </td>
                <td>
                  {t.contactName}
                  <small>
                    {t.contactPhone} · {t.passengers} khách
                  </small>
                </td>
                <td>
                  {t.driver?.name || "Chưa có"}
                  <small>{t.driver?.plateNumber}</small>
                </td>
                <td>{currency(t.price)}</td>
                <td>
                  <span
                    className={`portal-chip trip-${t.status.toLowerCase()}`}
                  >
                    {TRIPS[t.status]}
                  </span>
                  {t.needsAttention && (
                    <small className="transfer-attention">
                      {t.flightWarning ? "Cần kiểm tra lịch bay" : "Cần xử lý tài xế"}
                    </small>
                  )}
                </td>
                <td>
                  <button
                    className="portal-text-button"
                    onClick={() => open(t)}
                  >
                    Chi tiết ↗
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
        {!rows.length && (
          <p className="portal-caption">Không có chuyến phù hợp bộ lọc.</p>
        )}
      </div>
      <dialog ref={dialog} className="portal-dialog transfer-action-dialog">
        {selected && (
          <form className="portal-form" onSubmit={resolve}>
            {selected.flightSnapshot && <p className="portal-caption">Vé {selected.flightSnapshot.pnr || `#${selected.bookingId}`} · {selected.flightSnapshot.code} · {selected.flightSnapshot.origin} → {selected.flightSnapshot.destination}</p>}
            {selected.flightWarning && <p className="portal-alert">{selected.flightWarning}</p>}
            <p className="portal-eyebrow">ĐIỀU PHỐI ĐƯA ĐÓN</p>
            <h2>Chuyến #{selected.id}</h2>
            <Notice error={error} />
            <p>
              {selected.pickupAddress} → {selected.dropoffAddress}
            </p>
            <p>
              {selected.pickupDate} · {selected.pickupTime.slice(0, 5)} (giờ
              Việt Nam)
            </p>
            <p>
              Khách: {selected.contactName} · {selected.contactPhone}
            </p>
            <p>
              Tài xế: {selected.driver?.name || "Chưa có"} ·{" "}
              {selected.driver?.phone || ""}
            </p>
            <p>
              {selected.passengers} khách · {selected.largeLuggage} vali lớn ·{" "}
              {selected.smallLuggage} hành lý nhỏ ·{" "}
              {selected.childSeat ? "Có ghế trẻ em" : "Không cần ghế trẻ em"}
            </p>
            <p>
              Chuyến bay: {selected.flightCode || "—"} ·{" "}
              {selected.note || "Không ghi chú"}
            </p>
            <p>
              Khu vực đón:{" "}
              {TRANSFER_REGIONS[selected.pickupRegion] || selected.airport}
            </p>
            <TransferFare fare={selected.fare} />
            <p>
              <strong>Giá đã chốt: {currency(selected.price)}</strong>
            </p>
            {selected.cancelReason && (
              <p>Lý do gần nhất: {selected.cancelReason}</p>
            )}
            {!["COMPLETED", "CANCELLED"].includes(selected.status) && (
              <>
                <label>
                  Hướng xử lý
                  <select
                    value={action}
                    onChange={(e) => setAction(e.target.value)}
                  >
                    {selected.status !== "IN_PROGRESS" && (
                      <option value="REOPEN">Mở lại để tìm tài xế khác</option>
                    )}
                    <option value="CANCEL">
                      Hủy chuyến sau khi liên hệ các bên
                    </option>
                  </select>
                </label>
                <label>
                  Lý do / kết quả liên hệ
                  <textarea
                    minLength={5}
                    maxLength={500}
                    required
                    rows={3}
                    value={reason}
                    onChange={(e) => setReason(e.target.value)}
                  />
                </label>
                <p className="portal-caption">
                  Mở lại chuyến sẽ gỡ tài xế hiện tại và tìm tài xế khác trong
                  cùng vùng đón. Chuyến đang chở khách chỉ được hủy sau khi liên
                  hệ hai bên.
                </p>
                <button className="portal-button" disabled={busy}>
                  {busy ? "Đang lưu…" : "Xác nhận xử lý"}
                </button>
              </>
            )}
            <button
              type="button"
              className="portal-text-button"
              disabled={busy}
              onClick={() => dialog.current.close()}
            >
              Đóng
            </button>
          </form>
        )}
      </dialog>
    </>
  );
}
export function RatesEditor() {
  const state = useData("/transfers/rates");
  const [form, setForm] = useState(null),
    [error, setError] = useState(""),
    [success, setSuccess] = useState(""),
    [busy, setBusy] = useState(false);
  useEffect(() => {
    if (state.data) setForm(state.data);
  }, [state.data]);
  async function save(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      setForm(await api("/admin/transfers/rates", "PUT", form));
      setSuccess("Đã cập nhật. Các chuyến đã đặt giữ nguyên giá.");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <details className="portal-panel transfer-rates">
      <summary>
        Bảng giá đưa đón <span>Đơn giá/km & phụ phí</span>
      </summary>
      <Notice error={error || state.error} success={success} />
      {form && (
        <form className="portal-form" onSubmit={save}>
          <p className="portal-caption">
            Tổng giá = số km × đơn giá loại xe + phụ phí sân bay + ghế trẻ em
            (nếu có) + phụ phí trên 4 vali lớn. Đơn giá xe: VNĐ/km; phụ phí:
            VNĐ. Áp dụng cho yêu cầu mới hoặc yêu cầu được sửa.
          </p>
          <div className="portal-form-grid">
            {Object.entries({
              sedanPerKm: "Xe con (VNĐ/km)",
              suvPerKm: "Xe gầm cao (VNĐ/km)",
              mpvPerKm: "Xe đa dụng (VNĐ/km)",
              vanPerKm: "Van (VNĐ/km)",
              han: "Nội Bài",
              sgn: "Tân Sơn Nhất",
              dad: "Đà Nẵng",
              pqc: "Phú Quốc",
              dli: "Liên Khương",
              childSeat: "Ghế trẻ em",
              extraLuggage: "Trên 4 vali lớn",
            }).map(([k, l]) => (
              <label key={k}>
                {l}
                <input
                  type="number"
                  min={k.endsWith("PerKm") ? 1 : 0}
                  max={k.endsWith("PerKm") ? 1000000 : 100000000}
                  step={1}
                  value={form[k]}
                  onChange={(e) =>
                    setForm({
                      ...form,
                      [k]: Number(e.target.value),
                    })
                  }
                  required
                />
              </label>
            ))}
          </div>
          <div className="portal-actions">
            <button className="portal-button" disabled={busy}>
              {busy ? "Đang lưu…" : "Lưu bảng giá"}
            </button>
            <button
              type="button"
              className="portal-text-button"
              onClick={state.reload}
            >
              Tải lại giá
            </button>
          </div>
        </form>
      )}
    </details>
  );
}
