import { useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../../../shared/services/auth.js";
import PortalLayout, { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { currency } from "../../../shared/data/holidays.js";
import "../../../shared/styles/commerce.css";
import { vnDay } from "../../../shared/data/commerce.js";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { cities } from "../../../shared/data/commerce.js";
import { PaymentBox } from "../../../shared/features/payment/PaymentBox.jsx";
import { State } from "../../../shared/components/commerce/CommerceUI.jsx";
import { statusName } from "../../../shared/data/commerce.js";
import { dateTime } from "../../../shared/data/commerce.js";
export function FlightsPage() {
  const [day, setDay] = useState(vnDay(1)),
    [origin, setOrigin] = useState(""),
    [destination, setDestination] = useState(""),
    [passengers, setPassengers] = useState(1),
    [selected, setSelected] = useState(null),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const flights = useCommerce(
    `/flights?date=${day}&origin=${origin}&destination=${destination}`,
  );
  const [request, setRequest] = useState(null),
    [success, setSuccess] = useState("");
  async function book(f) {
    setBusy(true);
    setError("");
    setSuccess("");
    const req =
      request?.flightId === f.id && request?.passengers === passengers
        ? request
        : {
            flightId: f.id,
            passengers,
            requestKey: crypto.randomUUID(),
          };
    setRequest(req);
    try {
      const b = await api("/bookings", "POST", req);
      setSelected(b);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <PortalLayout
      title="Chọn chuyến bay. Mở hành trình."
      eyebrow="CHUYẾN BAY AEROVA · DỮ LIỆU MẪU"
    >
      <Notice error={error || flights.error} success={success} />
      <section className="portal-panel portal-form">
        <div className="portal-filterbar">
          <label>
            Ngày bay
            <input
              type="date"
              required
              value={day}
              onChange={(e) => {
                if (e.target.value) setDay(e.target.value);
              }}
            />
          </label>
          <label>
            Điểm đi
            <select value={origin} onChange={(e) => setOrigin(e.target.value)}>
              <option value="">Tất cả</option>
              {Object.entries(cities).map(([v, l]) => (
                <option key={v} value={v}>
                  {l}
                </option>
              ))}
            </select>
          </label>
          <label>
            Điểm đến
            <select
              value={destination}
              onChange={(e) => setDestination(e.target.value)}
            >
              <option value="">Tất cả</option>
              {Object.entries(cities).map(([v, l]) => (
                <option key={v} value={v}>
                  {l}
                </option>
              ))}
            </select>
          </label>
          <label>
            Hành khách
            <input
              type="number"
              min="1"
              max="9"
              value={passengers}
              onChange={(e) => setPassengers(Number(e.target.value))}
            />
          </label>
        </div>
        <p className="portal-caption">
          Vé một chiều mẫu · Giá trọn gói/khách, VNĐ · Giờ Việt Nam · Ghế được
          xác nhận sau khi thanh toán thành công.
        </p>
      </section>
      {selected && (
        <section className="portal-panel">
          <h2>Đơn vé #{selected.id}</h2>
          <PaymentBox
            type="FLIGHT"
            targetId={selected.id}
            amount={selected.total}
            onPaid={() => {
              setSelected(null);
              setRequest(null);
              flights.reload();
              setError("");
              setSuccess(
                "Thanh toán mô phỏng thành công. Vé đã được xác nhận trong Chuyến đi của tôi.",
              );
            }}
          />
          <Link to="/my-trips">Xem đơn vé và trạng thái thanh toán →</Link>
          <button
            className="portal-text-button"
            onClick={() => setSelected(null)}
          >
            Đóng (đơn vẫn ở Chuyến đi của tôi)
          </button>
        </section>
      )}
      {!flights.data ? (
        <State state={flights} />
      ) : !flights.data.length ? (
        <div className="portal-panel">
          Không có chuyến bay phù hợp ngày và tuyến đã chọn.
        </div>
      ) : (
        <div className="commerce-flight-list">
          {flights.data.map((f) => (
            <article className="portal-panel commerce-flight" key={f.id}>
              <div>
                <span className="portal-chip">
                  {f.code} · {statusName[f.status] || f.status}
                </span>
                <h2>
                  {cities[f.origin]} → {cities[f.destination]}
                </h2>
                <p>
                  {dateTime(f.departure)} → {dateTime(f.arrival)}
                </p>
                <small>
                  Còn {f.seats} ghế · {currency(f.price)}/khách
                </small>
              </div>
              <div>
                <strong className="commerce-fare">
                  {currency(f.price * (passengers || 1))}
                </strong>
                <button
                  className="portal-button"
                  disabled={
                    busy ||
                    selected !== null ||
                    passengers < 1 ||
                    passengers > 9 ||
                    !Number.isInteger(passengers) ||
                    f.seats < passengers ||
                    new Date(f.departure) <= new Date() ||
                    f.status !== "SCHEDULED"
                  }
                  onClick={() => book(f)}
                >
                  {busy ? "Đang tạo đơn…" : "Đặt vé & thanh toán"}
                </button>
              </div>
            </article>
          ))}
        </div>
      )}
    </PortalLayout>
  );
}
