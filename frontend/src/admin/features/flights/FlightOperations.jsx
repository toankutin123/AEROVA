import { useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { api } from "../../../shared/services/auth.js";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { cities, vnDay } from "../../../shared/data/commerce.js";
import { currency } from "../../../shared/data/holidays.js";
import "../../../shared/styles/flight-operations.css";
import { statuses } from "../../../shared/features/flights/flightHelpers.jsx";
import { Load } from "../../../shared/features/flights/flightHelpers.jsx";
import { time } from "../../../shared/features/flights/flightHelpers.jsx";
import { Pager } from "../../../shared/features/flights/flightHelpers.jsx";
import { localTime } from "../../../shared/features/flights/flightHelpers.jsx";
export function FlightOperations({ id }) {
  return id ? <FlightEditor key={id} id={id} /> : <FlightList />;
}
export function FlightList() {
  const [from, setFrom] = useState(vnDay(-7)),
    [to, setTo] = useState(vnDay(30)),
    [range, setRange] = useState({
      from: vnDay(-7),
      to: vnDay(30),
    }),
    [query, setQuery] = useState(""),
    [status, setStatus] = useState(""),
    [page, setPage] = useState(0);
  const state = useCommerce(`/admin/flights?from=${range.from}&to=${range.to}`);
  const rows =
    state.data?.filter(
      (f) =>
        (!status || f.status === status) &&
        `${f.code} ${f.origin} ${f.destination} ${cities[f.origin]} ${cities[f.destination]}`
          .toLowerCase()
          .includes(query.toLowerCase()),
    ) || [];
  return (
    <>
      <section className="portal-panel ops-intro">
        <div>
          <p className="portal-eyebrow">ĐIỀU HÀNH CHUYẾN BAY</p>
          <h2>Điều hành từng chuyến bay.</h2>
          <p>Lịch bay, giá theo hạng và tình trạng vé trong cùng một nơi.</p>
        </div>
        <Link className="portal-button" to="/admin/flights/new">
          + Thêm chuyến bay
        </Link>
      </section>
      <form
        className="portal-panel portal-form"
        onSubmit={(e) => {
          e.preventDefault();
          setRange({
            from,
            to,
          });
          setPage(0);
        }}
      >
        <div className="portal-filterbar">
          <label>
            Từ ngày
            <input
              type="date"
              required
              value={from}
              onChange={(e) => setFrom(e.target.value)}
            />
          </label>
          <label>
            Đến ngày
            <input
              type="date"
              required
              min={from}
              value={to}
              onChange={(e) => setTo(e.target.value)}
            />
          </label>
          <button className="portal-button">Lọc ngày</button>
        </div>
      </form>
      <section className="portal-panel">
        <div className="portal-filterbar">
          <label>
            Tìm chuyến / tuyến
            <input
              aria-label="Tìm chuyến / tuyến"
              value={query}
              onChange={(e) => {
                setQuery(e.target.value);
                setPage(0);
              }}
            />
          </label>
          <label>
            Trạng thái
            <select
              aria-label="Trạng thái chuyến bay"
              value={status}
              onChange={(e) => {
                setStatus(e.target.value);
                setPage(0);
              }}
            >
              <option value="">Tất cả</option>
              {Object.entries(statuses).map(([k, v]) => (
                <option key={k} value={k}>
                  {v}
                </option>
              ))}
            </select>
          </label>
          <Link to="/admin/flight-impacts">Xử lý vé bị ảnh hưởng →</Link>
        </div>
        <Notice error={state.error} />
        {!state.data ? (
          <Load state={state} />
        ) : (
          <>
            <p>{rows.length} chuyến · Giờ Việt Nam</p>
            <div className="portal-table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Chuyến / tuyến</th>
                    <th>Khởi hành / đến</th>
                    <th>Giá phổ thông / thương gia</th>
                    <th>Ghế trống</th>
                    <th>Trạng thái</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {rows.slice(page * 12, page * 12 + 12).map((f) => (
                    <tr key={f.id}>
                      <td>
                        <b>{f.code}</b>
                        <small>
                          {f.origin} → {f.destination}
                        </small>
                      </td>
                      <td>
                        {time(f.departure)}
                        <small>{time(f.arrival)}</small>
                      </td>
                      <td>
                        {currency(f.price)}
                        <small>{currency(f.businessPrice)}</small>
                      </td>
                      <td>
                        {f.seats}/120
                        <small>
                          {f.confirmedBookings} đơn chặng đã xác nhận
                        </small>
                      </td>
                      <td>{statuses[f.status]}</td>
                      <td>
                        <Link to={`/admin/flights/${f.id}`}>Quản lý →</Link>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            {!rows.length && <p>Không có chuyến phù hợp.</p>}
            <Pager count={rows.length} page={page} setPage={setPage} />
          </>
        )}
      </section>
    </>
  );
}
export function FlightEditor({ id }) {
  const state = useCommerce(
      id === "new" ? "/commerce/config" : `/admin/flights/${id}`,
      0,
    ),
    [saved, setSaved] = useState("");
  if (!state.data) return <Load state={state} />;
  return (
    <>
      <Notice success={saved} />
      <FlightForm
        key={`${id}-${state.data.version ?? 0}`}
        flight={id === "new" ? null : state.data}
        onSaved={() => {
          setSaved("Đã lưu chuyến bay và xử lý các vé bị ảnh hưởng.");
          state.reload();
        }}
      />
    </>
  );
}
export function FlightForm({ flight, onSaved }) {
  const navigate = useNavigate();
  const [form, setForm] = useState(
    flight
      ? {
          ...flight,
          departure: localTime(flight.departure),
          arrival: localTime(flight.arrival),
          reason: "",
        }
      : {
          code: "",
          origin: "HAN",
          destination: "DAD",
          departure: vnDay(7) + "T10:00",
          arrival: vnDay(7) + "T12:00",
          price: 1000000,
          businessPrice: 1800000,
          status: "SCHEDULED",
          version: 0,
          reason: "Tạo lịch bay mới",
        },
  );
  const [preview, setPreview] = useState(null),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const terminal = flight && ["CANCELLED", "COMPLETED"].includes(flight.status);
  function change(k, v) {
    setForm((f) => ({
      ...f,
      [k]: v,
    }));
    setPreview(null);
    setError("");
  }
  function payload() {
    return {
      code: form.code,
      origin: form.origin,
      destination: form.destination,
      departure:
        flight && form.departure === localTime(flight.departure)
          ? flight.departure
          : form.departure + ":00+07:00",
      arrival:
        flight && form.arrival === localTime(flight.arrival)
          ? flight.arrival
          : form.arrival + ":00+07:00",
      price: Number(form.price),
      businessPrice: Number(form.businessPrice),
      status: form.status,
      version: form.version,
      reason: form.reason,
    };
  }
  async function submit(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    try {
      const body = payload();
      if (!flight) {
        const result = await api("/admin/flights", "POST", body);
        navigate(`/admin/flights/${result.id}`);
      } else {
        const result = await api(
          `/admin/flights/${flight.id}/preview`,
          "POST",
          body,
        );
        setPreview({
          ...result,
          body,
        });
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function confirm() {
    setBusy(true);
    setError("");
    try {
      await api(`/admin/flights/${flight.id}`, "PUT", {
        ...preview.body,
        impactToken: preview.impactToken,
      });
      setPreview(null);
      onSaved();
    } catch (e) {
      setError(e.message);
      setPreview(null);
    } finally {
      setBusy(false);
    }
  }
  return (
    <>
      <Link to="/admin/flights">← Danh sách chuyến bay</Link>
      <form className="portal-panel portal-form" onSubmit={submit}>
        <h2>{flight ? `Quản lý ${flight.code}` : "Thêm chuyến bay"}</h2>
        <p>
          Giờ Việt Nam · Sơ đồ cố định 120 ghế, gồm 18 thương gia và 102 phổ
          thông.
        </p>
        <Notice error={error} />
        <fieldset disabled={busy || terminal} className="ops-fieldset">
          <div className="portal-form-grid">
            <label>
              Mã chuyến
              <input
                aria-label="Mã chuyến"
                required
                pattern="[A-Z0-9-]{2,16}"
                maxLength={16}
                readOnly={!!flight}
                value={form.code}
                onChange={(e) => change("code", e.target.value.toUpperCase())}
              />
            </label>
            {[
              ["origin", "Điểm đi"],
              ["destination", "Điểm đến"],
            ].map(([k, l]) => (
              <label key={k}>
                {l}
                <select
                  aria-label={l}
                  disabled={!!flight}
                  value={form[k]}
                  onChange={(e) => change(k, e.target.value)}
                >
                  {Object.entries(cities).map(([code, name]) => (
                    <option key={code} value={code}>
                      {name}
                    </option>
                  ))}
                </select>
              </label>
            ))}
            {[
              ["departure", "Giờ khởi hành"],
              ["arrival", "Giờ đến"],
            ].map(([k, l]) => (
              <label key={k}>
                {l}
                <input
                  aria-label={l}
                  type="datetime-local"
                  required
                  value={form[k]}
                  onChange={(e) => change(k, e.target.value)}
                />
              </label>
            ))}
            {[
              ["price", "Giá phổ thông"],
              ["businessPrice", "Giá thương gia"],
            ].map(([k, l]) => (
              <label key={k}>
                {l}
                <input
                  aria-label={l}
                  type="number"
                  min="1"
                  max="1000000000"
                  step="1"
                  required
                  value={form[k]}
                  onChange={(e) => change(k, e.target.value)}
                />
              </label>
            ))}
            <label>
              Trạng thái
              <select
                aria-label="Trạng thái chuyến bay"
                value={form.status}
                onChange={(e) => change("status", e.target.value)}
              >
                {Object.entries(statuses)
                  .filter(([k]) => flight || k === "SCHEDULED")
                  .map(([k, v]) => (
                    <option key={k} value={k}>
                      {v}
                    </option>
                  ))}
              </select>
            </label>
          </div>
          <label>
            Lý do cập nhật
            <textarea
              aria-label="Lý do cập nhật"
              required
              maxLength={500}
              value={form.reason}
              onChange={(e) => change("reason", e.target.value)}
            />
          </label>
          <p className="portal-caption">
            Giá mới chỉ áp dụng cho đơn mới. Đơn đã tạo giữ nguyên giá. Không
            đổi mã chuyến hoặc tuyến sau khi tạo.
          </p>
          <button className="portal-button">
            {busy
              ? "Đang xử lý…"
              : flight
                ? "Xem trước ảnh hưởng"
                : "Tạo chuyến bay"}
          </button>
        </fieldset>
        {terminal && (
          <p>
            Chuyến đã kết thúc xử lý; lịch sử và sơ đồ ghế vẫn được giữ để tra
            cứu.
          </p>
        )}
      </form>
      {preview && (
        <section className="portal-panel ops-preview">
          <h2>Xác nhận cập nhật</h2>
          <p>
            <b>{preview.affected.length} đơn chặng bị ảnh hưởng.</b>{" "}
            {preview.scheduleChanged
              ? form.status === "CANCELLED"
                ? "Hủy giữ chỗ; hoàn đủ tiền mô phỏng cho toàn bộ hành trình chưa bay có vé đã trả tiền."
                : "Hủy đơn chưa trả tiền để khách đặt lại; gửi lựa chọn xử lý cho khách đã mua vé."
              : "Không thay đổi lịch bay. Giá và trạng thái vé hiện có được giữ nguyên."}
          </p>
          <p>Lý do: {preview.body.reason}</p>
          <p>Thông báo được gửi trong ứng dụng. Chưa gửi email/SMS.</p>
          <div className="portal-table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Vé</th>
                  <th>Khách</th>
                  <th>Số khách</th>
                  <th>Trạng thái hiện tại</th>
                </tr>
              </thead>
              <tbody>
                {preview.affected.map((b) => (
                  <tr key={b.id}>
                    <td>{b.pnr || `Vé cũ #${b.id}`}</td>
                    <td>{b.displayName}</td>
                    <td>{b.passengers}</td>
                    <td>
                      {b.status === "CONFIRMED"
                        ? "Đã thanh toán"
                        : "Chưa thanh toán"}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <div className="portal-actions">
            <button className="portal-button" disabled={busy} onClick={confirm}>
              Xác nhận cập nhật chuyến bay
            </button>
            <button
              className="portal-button portal-button-light"
              disabled={busy}
              onClick={() => setPreview(null)}
            >
              Quay lại sửa
            </button>
          </div>
        </section>
      )}
      {flight && (
        <>
          <section className="portal-panel">
            <h2>Sơ đồ ghế · {flight.seats} ghế còn trống</h2>
            <p>
              ● Đang giữ / đã bán · ○ Trống. Hàng 1–3 thương gia, hàng 4–20 phổ
              thông.
            </p>
            <div className="ops-seat-map">
              {flight.seatMap.map((s) => (
                <span
                  key={s.seatCode}
                  className={s.occupied ? "occupied" : ""}
                  title={`${s.seatCode}: ${s.occupied ? "Không khả dụng" : "Trống"}`}
                >
                  {s.seatCode}
                </span>
              ))}
            </div>
          </section>
          <section className="portal-panel">
            <h2>Lịch sử điều hành</h2>
            {!flight.history.length ? (
              <p>Chưa có cập nhật.</p>
            ) : (
              <ol className="v2-timeline">
                {flight.history.map((h) => (
                  <li key={h.id}>
                    <b>{h.reason}</b>
                    <span>
                      {statuses[h.oldStatus]} → {statuses[h.newStatus]}
                    </span>
                    <span>
                      Đi: {time(h.oldDeparture)} → {time(h.newDeparture)}
                    </span>
                    <span>
                      Đến: {time(h.oldArrival)} → {time(h.newArrival)}
                    </span>
                    <small>
                      {time(h.createdAt)} · {h.actorName || "Quản trị viên"}
                    </small>
                  </li>
                ))}
              </ol>
            )}
          </section>
        </>
      )}
    </>
  );
}
