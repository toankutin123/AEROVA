import DriverAiInsight from "../../../shared/features/driver/DriverAiInsight.jsx";
import { TRANSFER_REGIONS } from "../../../shared/data/transfers.js";
import { useRef, useState } from "react";
import { api } from "../../../shared/services/auth.js";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { Link } from "react-router-dom";
import { DriverStats } from "../../../shared/features/driver/DriverDashboardContent.jsx";
import { useData } from "../../components/TransferAdminUI.jsx";
import { Load } from "../../components/TransferAdminUI.jsx";
import { STATUS } from "../../components/TransferAdminUI.jsx";
import "../../../user/styles/flight-discovery.css";
import "../../../user/styles/flight-community.css";
export function DriversAdmin() {
  const state = useData("/admin/drivers");
  const [selected, setSelected] = useState(null),
    [status, setStatus] = useState("APPROVED"),
    [reason, setReason] = useState(""),
    [error, setError] = useState(""),
    [success, setSuccess] = useState(""),
    [busy, setBusy] = useState(false),
    [phoneConfirmed, setPhoneConfirmed] = useState(false),
    [analysis, setAnalysis] = useState({}),
    [analysisError, setAnalysisError] = useState({}),
    [analyzing, setAnalyzing] = useState(null);
  const dialog = useRef(null);
  async function analyze(p) {
    setAnalyzing(p.userId);
    setAnalysisError((current) => ({ ...current, [p.userId]: "" }));
    try {
      const result = await api(`/admin/driver-review-analysis/${p.userId}`, "POST", undefined, 65000);
      setAnalysis((current) => ({ ...current, [p.userId]: result }));
    } catch (e) {
      setAnalysisError((current) => ({ ...current, [p.userId]: e.message }));
    } finally {
      setAnalyzing(null);
    }
  }
  function open(p) {
    setSelected(p);
    setPhoneConfirmed(false);
    setStatus(p.status === "PENDING" ? "APPROVED" : p.status);
    setReason(p.reason || "");
    setError("");
    dialog.current?.showModal();
  }
  async function save(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      await api(`/admin/drivers/${selected.userId}/review`, "PUT", {
        status,
        reason,
        phoneConfirmed,
        version: selected.version,
      });
      dialog.current.close();
      setSelected(null);
      state.reload();
      setSuccess("Đã cập nhật hồ sơ và gửi thông báo cho tài xế.");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <Load state={state} />;
  return (
    <>
      <Notice error={state.error || error} success={success} />
      <div className="portal-section-title">
        <p>
          {state.data.length} hồ sơ ·{" "}
          {state.data.filter((x) => x.status === "PENDING").length} chờ duyệt
        </p>
        <button className="portal-text-button" onClick={state.reload}>
          Làm mới ↻
        </button>
      </div>
      <div className="admin-driver-grid">
        {state.data.map((p) => (
          <article className="portal-panel" key={p.userId}>
            <div className="driver-admin-head">
              <img src={p.profilePhoto} alt={`Ảnh ${p.name}`} />
              <div>
                <span
                  className={`portal-chip driver-${p.status.toLowerCase()}`}
                >
                  {STATUS[p.status]}
                </span>
                <h2>{p.name}</h2>
                <p>
                  {p.phone} · {p.email}
                </p>
              </div>
            </div>
            <dl>
              <div>
                <dt>Xe</dt>
                <dd>
                  {p.vehicleBrand} {p.vehicleModel} · {p.vehicleColor}
                </dd>
              </div>
              <div>
                <dt>Biển số</dt>
                <dd>{p.plateNumber}</dd>
              </div>
              <div>
                <dt>Phục vụ</dt>
                <dd>
                  {TRANSFER_REGIONS[p.serviceArea] || p.serviceArea} ·{" "}
                  {p.passengerCapacity} khách
                </dd>
              </div>
              <div>
                <dt>Gửi lúc</dt>
                <dd>{new Date(p.submittedAt).toLocaleString("vi-VN")}</dd>
              </div>
            </dl>
            <DriverStats stats={p.stats} />
            <div className="driver-card-insight">
              <button type="button" className="portal-button portal-button-light" disabled={analyzing === p.userId || !Number(p.stats?.reviewCount)} onClick={() => analyze(p)}>{analyzing === p.userId ? "Đang phân tích…" : "✦ Phân tích đánh giá tài xế"}</button>
              {!Number(p.stats?.reviewCount) && <small>Chưa có đánh giá sau chuyến để phân tích.</small>}
              {analysisError[p.userId] && <p role="alert">{analysisError[p.userId]}</p>}
              {analysis[p.userId] && <DriverAiInsight key={p.userId} analysis={analysis[p.userId]} />}
            </div>
            <p>
              <Link to={`/admin/drivers/${p.userId}`}>
                Doanh thu, nhật ký & đánh giá →
              </Link>
            </p>
            <button
              className="portal-button portal-button-light"
              onClick={() => open(p)}
            >
              Kiểm tra hồ sơ ↗
            </button>
          </article>
        ))}
      </div>
      <dialog ref={dialog} className="portal-dialog driver-review-dialog">
        {selected && (
          <form className="portal-form" onSubmit={save}>
            <p className="portal-eyebrow">XÁC MINH HỒ SƠ TÀI XẾ</p>
            <h2>{selected.name}</h2>
            <p>
              Liên hệ xác nhận: <b>{selected.phone}</b>
            </p>
            <Notice error={error} />
            <div className="driver-private-data">
              <p>
                <b>Ngày sinh:</b> {selected.dateOfBirth} · <b>CCCD:</b>{" "}
                {selected.citizenId}
              </p>
              <p>
                <b>Bằng lái:</b> {selected.licenseNumber} · Hạng{" "}
                {selected.licenseClass} · hết hạn {selected.licenseExpiry}
              </p>
              <p>
                <b>Địa chỉ:</b> {selected.address}
              </p>
              <p>
                <b>Xe:</b> {selected.plateNumber} · {selected.vehicleBrand}{" "}
                {selected.vehicleModel} · {selected.vehicleColor}
              </p>
            </div>
            <div className="driver-docs">
              {[
                ["profilePhoto", "Chân dung"],
                ["citizenFront", "CCCD trước"],
                ["citizenBack", "CCCD sau"],
                ["licensePhoto", "Bằng lái"],
                ["registrationPhoto", "Đăng ký xe"],
                ["vehiclePhoto", "Ảnh xe"],
              ].map(([key, label]) => (
                <figure key={key}>
                  <img src={selected[key]} alt={label} />
                  <figcaption>{label}</figcaption>
                </figure>
              ))}
            </div>
            <p className="portal-caption">
              {selected.passengerCapacity} khách · {selected.luggageCapacity}{" "}
              vali lớn ·{" "}
              {selected.hasChildSeat ? "Có ghế trẻ em" : "Không có ghế trẻ em"}{" "}
              · vùng đón{" "}
              {TRANSFER_REGIONS[selected.serviceArea] || selected.serviceArea}
            </p>
            <label>
              Kết quả
              <select
                aria-label="Kết quả"
                value={status}
                onChange={(e) => setStatus(e.target.value)}
              >
                <option value="APPROVED">Duyệt hồ sơ</option>
                <option value="NEEDS_INFO">Yêu cầu bổ sung</option>
                <option value="REJECTED">Từ chối</option>
                <option value="SUSPENDED">Tạm khóa quyền nhận chuyến</option>
              </select>
            </label>
            <label>
              Lý do / ghi chú
              <textarea
                rows="3"
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                required={status !== "APPROVED"}
                maxLength="500"
              />
            </label>
            {status === "APPROVED" && (
              <label className="driver-consent">
                <input
                  type="checkbox"
                  checked={phoneConfirmed}
                  onChange={(e) => setPhoneConfirmed(e.target.checked)}
                  required
                />{" "}
                Đã gọi số điện thoại đăng ký, đối chiếu giấy tờ và xe.
              </label>
            )}
            <div className="portal-actions">
              <button className="portal-button" disabled={busy}>
                {busy ? "Đang lưu…" : "Xác nhận kết quả"}
              </button>
              <button
                type="button"
                className="portal-text-button"
                onClick={() => dialog.current.close()}
              >
                Đóng
              </button>
            </div>
          </form>
        )}
      </dialog>
    </>
  );
}
