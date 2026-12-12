import { useEffect, useState } from "react";
import { api } from "../../../shared/services/auth.js";
import { cities, dateTime } from "../../../shared/data/commerce.js";
import "../../styles/flight-discovery.css";

// Khách lưu tuyến, ngày và điều kiện muốn theo dõi khi chưa có chuyến phù hợp.
export default function FlightWatchPanel({ search, from, to, maxPrice, available }) {
  const [items, setItems] = useState([]);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState("");
  const [success, setSuccess] = useState("");

  const reload = () => api("/flight-watches").then(setItems).catch((e) => setError(e.message));
  useEffect(() => { reload(); }, []);

  async function subscribe() {
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      await api("/flight-watches", "POST", {
        origin: search.origin,
        destination: search.destination,
        date: search.date,
        fromTime: from,
        toTime: to,
        maxPrice: maxPrice === "" ? null : Number(maxPrice),
      });
      setSuccess("Đã lưu yêu cầu. Khi có chuyến phù hợp, AEROVA sẽ thông báo trong tài khoản của bạn.");
      await reload();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  async function cancel(id) {
    setBusy(true);
    setError("");
    try {
      await api(`/flight-watches/${id}`, "DELETE");
      await reload();
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }

  // Vẫn hiện lịch chờ của tuyến này khi đã có chuyến để khách hủy hoặc xem trạng thái.
  const related = items.filter((item) =>
    item.origin === search.origin &&
    item.destination === search.destination &&
    item.travelDate === search.date
  );
  if (available && !related.length) return null;

  return (
    <section className="flight-watch" aria-label="Thông báo lịch bay">
      {!available && (
        <div className="flight-watch-main">
          <span className="flight-watch-icon" aria-hidden="true">✧</span>
          <div>
            <p className="flight-eyebrow">ĐỂ AEROVA THEO DÕI GIÚP BẠN</p>
            <h3>Hành trình chưa có? Để lại ngày giờ.</h3>
            <p>
              Khi có chuyến {cities[search.origin]} → {cities[search.destination]} ngày {search.date}
              {` trong khung ${from}–${to}`}
              {maxPrice ? `, giá không quá ${Number(maxPrice).toLocaleString("vi-VN")}đ` : ""},
              bạn sẽ nhận thông báo trong tài khoản. Giá và ghế được kiểm tra khi mở vé.
            </p>
          </div>
          <button type="button" disabled={busy} onClick={subscribe}>
            {busy ? "Đang lưu…" : "Báo tôi khi có chuyến ↗"}
          </button>
        </div>
      )}
      {error && <p role="alert" className="flight-watch-error">{error}</p>}
      {success && <p role="status" className="flight-watch-success">{success}</p>}
      {!!related.length && (
        <details className="flight-watch-list">
          <summary>Yêu cầu theo dõi tuyến này ({related.filter((item) => item.status === "ACTIVE").length} đang chờ)</summary>
          <ul>
            {related.map((item) => (
              <li key={item.id}>
                <span>
                  <b>{item.origin} → {item.destination}</b> · {item.travelDate} · {String(item.fromTime).slice(0, 5)}–{String(item.toTime).slice(0, 5)}
                  {item.maxPrice != null ? ` · ≤${Number(item.maxPrice).toLocaleString("vi-VN")}đ` : ""}
                  <small>
                    {item.status === "ACTIVE" ? "Đang chờ" :
                      item.status === "MATCHED" ? `Đã thông báo ${item.matchedAt ? dateTime(item.matchedAt) : ""}` :
                        item.status === "EXPIRED" ? "Đã qua giờ" : "Đã hủy"}
                  </small>
                </span>
                {item.status === "ACTIVE" && (
                  <button type="button" disabled={busy} onClick={() => cancel(item.id)}>Hủy theo dõi</button>
                )}
              </li>
            ))}
          </ul>
        </details>
      )}
    </section>
  );
}
