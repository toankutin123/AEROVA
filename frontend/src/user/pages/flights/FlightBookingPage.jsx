import { useEffect, useRef, useState } from "react";
import { useLocation, useNavigate } from "react-router-dom";
import { api } from "../../../shared/services/auth.js";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { cities, vnDay } from "../../../shared/data/commerce.js";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { currency } from "../../../shared/data/holidays.js";
import FlightExperience, {
  FlightIcon,
} from "../../components/flights/FlightExperience.jsx";
import FlightWatchPanel from "../../components/flights/FlightWatchPanel.jsx";
import "../../styles/flight-discovery.css";
import "../../styles/flight-community.css";
import "../../../shared/styles/booking-v2.css";
import { Load } from "../../../shared/features/booking/bookingHelpers.jsx";
import { time } from "../../../shared/features/booking/bookingHelpers.jsx";
import { cabinName } from "../../../shared/features/booking/bookingHelpers.jsx";
import { emptyPassenger } from "../../../shared/features/booking/bookingHelpers.jsx";
import { fare } from "../../../shared/features/booking/bookingHelpers.jsx";
function RouteReviews({ origin, destination }) {
  const state = useCommerce(`/flights/route-reviews?${new URLSearchParams({ origin, destination })}`, 60000);
  if (!state.data) return <div className="flight-route-reviews" role="status">{state.error || "Đang tải đánh giá tuyến…"}</div>;
  return <div className="flight-route-reviews">
    <div className="flight-route-reviews-title"><b>Khách đã bay nói gì?</b><span>{Number(state.data.reviewCount) ? `★ ${state.data.rating}/5 · ${state.data.reviewCount} lượt đánh giá đã xác thực` : "Tuyến này chưa có đánh giá"}</span></div>
    {state.data.comments.length ? <div className="flight-review-list">{state.data.comments.map((r, i) => <blockquote key={`${r.flightCode}-${r.createdAt}-${i}`}><span>★ {r.rating}/5 · {r.flightCode} · {new Date(r.createdAt).toLocaleDateString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" })}</span><p>{r.comment}</p></blockquote>)}</div> : <p>{Number(state.data.reviewCount) ? "Khách chưa chia sẻ nhận xét công khai. Bạn vẫn có thể tham khảo điểm đánh giá tổng hợp." : "Hãy là người đầu tiên chia sẻ sau chuyến bay."}</p>}
  </div>;
}
function PopularRoutes({ onChoose }) {
  const state = useCommerce("/flights/popular-routes", 60000);
  if (state.error) return <p className="flight-trend-error" role="status">Chưa tải được xu hướng: {state.error} <button type="button" onClick={state.reload}>Thử lại</button></p>;
  return <section className="flight-trends" aria-label="Tuyến bay được đặt nhiều">
    <div className="flight-trends-head"><div><p className="flight-eyebrow">XU HƯỚNG BAY / 90 NGÀY QUA</p><h3>Mọi người đang bay đến đâu?</h3></div><span>Dựa trên vé đã thanh toán · cập nhật từ dữ liệu đặt vé</span></div>
    {state.data?.length ? <div className="flight-trend-list">{state.data.map((r, i) => <button key={`${r.origin}-${r.destination}`} type="button" onClick={() => onChoose(r)}><span className="flight-trend-rank">{String(i + 1).padStart(2, "0")}</span><span><b>{cities[r.origin] || r.origin} <i>→</i> {cities[r.destination] || r.destination}</b><small>{r.origin} → {r.destination}</small></span><strong>{r.passengers} khách bay</strong><span aria-hidden="true">↗</span></button>)}</div> : <p className="flight-trend-empty">{state.data ? "Chưa có vé đã thanh toán trong 90 ngày qua. Chọn tuyến và ngày bay ở bên dưới." : "Đang tải các tuyến được đặt nhiều…"}</p>}
  </section>;
}
export function FlightChoices({
  date,
  origin,
  destination,
  selected,
  onSelect,
  label,
  options,
}) {
  const query = new URLSearchParams({ date, origin, destination, sort: options.sort, from: options.from, to: options.to });
  if (options.maxPrice) query.set("maxPrice", options.maxPrice);
  const state = useCommerce(`/flights/ranked?${query}`);
  const [showReviews, setShowReviews] = useState(false);
  if (!state.data) return <Load state={state} />;
  const clock = (value) =>
    new Date(value).toLocaleTimeString("vi-VN", {
      timeZone: "Asia/Ho_Chi_Minh",
      hour: "2-digit",
      minute: "2-digit",
    });
  const duration = (f) => {
    const minutes = Math.round(
      (new Date(f.arrival) - new Date(f.departure)) / 60000,
    );
    return `${Math.floor(minutes / 60)} giờ ${minutes % 60 ? `${minutes % 60} phút` : ""}`.trim();
  };
  const canBook = (f) => new Date(f.departure).getTime() >= Date.now() + 3600000 && f.seats > 0 && ["SCHEDULED", "DELAYED"].includes(f.status);
  const hasBookableFlight = state.data.some(canBook);
  return (
    <section className="flight-results" aria-label={label}>
      <div className="flight-results-heading">
        <h2>{label}</h2>
        <span>
          {state.data.length} chuyến bay ·{" "}
          {new Date(`${date}T12:00:00+07:00`).toLocaleDateString("vi-VN", {
            day: "2-digit",
            month: "2-digit",
            timeZone: "Asia/Ho_Chi_Minh",
          })}
        </span>
      </div>
      <div className="flight-route-link"><span>Thông tin từ khách đã bay tuyến {origin} → {destination}</span><button type="button" aria-expanded={showReviews} onClick={() => setShowReviews((value) => !value)}>{showReviews ? "Thu gọn đánh giá ↑" : "Đọc đánh giá chuyến bay ↓"}</button></div>
      {showReviews && <RouteReviews origin={origin} destination={destination} />}
      <Notice error={state.error} />
      {!hasBookableFlight && (
        <div className="flight-empty">
          <FlightIcon />
          <h3>Hẹn bạn ở một hành trình khác</h3>
          <p>
            Chưa có lịch bay phù hợp trong khung giờ bạn chọn. Bạn có thể đổi bộ lọc hoặc lưu yêu cầu để nhận thông báo.
          </p>
        </div>
      )}
      <FlightWatchPanel search={{origin, destination, date}} from={options.from} to={options.to} maxPrice={options.maxPrice} available={hasBookableFlight} />
      <div className="v2-flight-choices">
        {state.data.map((f, position) => (
          <button
            type="button"
            key={f.id}
            aria-pressed={selected?.id === f.id}
            className={`v2-choice ${selected?.id === f.id ? "selected" : ""}`}
            disabled={!canBook(f)}
            onClick={() => onSelect(f)}
          >
            <span className="flight-choice-top">
              <span>
                <span className="flight-airline-icon">
                  <FlightIcon />
                </span>
                <b>AEROVA</b>
                <small>{f.code}</small>
                <span className="flight-rank">#{position + 1} · {options.sort === "rating" ? "Đánh giá tuyến" : options.sort === "price" ? "Giá ưu tiên" : options.sort === "duration" ? "Bay nhanh" : "Khởi hành"}</span>
              </span>
              <span className="flight-availability">
                {f.status === "DELAYED"
                  ? "Đã đổi lịch"
                  : f.status === "CANCELLED"
                    ? "Đã hủy"
                    : f.seats === 0
                      ? "Hết ghế"
                      : new Date(f.departure).getTime() < Date.now() + 3600000
                        ? "Đã đóng đặt chỗ"
                        : !["SCHEDULED", "DELAYED"].includes(f.status)
                          ? "Không mở bán"
                          : `${f.seats} ghế còn trống`}
              </span>
            </span>
            <span className="flight-choice-main">
              <span className="flight-choice-time">
                <strong>{clock(f.departure)}</strong>
                <b>{f.origin}</b>
                <small>{cities[f.origin]}</small>
              </span>
              <span className="flight-choice-path">
                <small>{duration(f)}</small>
                <span>
                  <i />
                  <FlightIcon />
                  <i />
                </span>
                <small>Bay thẳng</small>
              </span>
              <span className="flight-choice-time">
                <strong>{clock(f.arrival)}</strong>
                <b>{f.destination}</b>
                <small>{cities[f.destination]}</small>
              </span>
              <span className="flight-choice-price">
                <small>Phổ thông · từ / khách</small>
                <strong>{currency(f.price)}</strong>
                <span>
                  {selected?.id === f.id ? "Đã chọn ✓" : "Chọn chuyến ↗"}
                </span>
              </span>
            </span>
            <span className="flight-choice-bottom">
              <span>
                Khởi hành {time(f.departure)} · Đến {time(f.arrival)}
              </span>
              <span>
                {selected?.id === f.id
                  ? "Sẵn sàng cho bước tiếp theo"
                  : "Chọn ghế ở bước 3"}
              </span>
            </span>
            <span className="flight-choice-rating">
              {Number(f.reviewCount) > 0
                ? `★ ${f.routeRating}/5 · ${f.reviewCount} đánh giá tuyến ${f.origin} → ${f.destination}`
                : `☆ Tuyến ${f.origin} → ${f.destination} chưa có đánh giá`}
            </span>
          </button>
        ))}
      </div>
    </section>
  );
}
export function SeatPicker({ flight, cabin, value, onChange, count, index }) {
  const state = useCommerce(`/v2/flights/${flight.id}/seats`, 15000);
  if (!state.data) return <Load state={state} />;
  return (
    <section className="portal-panel cinema-seat-cabin">
      <h2>
        {index === 0 ? "Chuyến đi" : "Chuyến về"} · {flight.code}
      </h2>
      <p>
        {cabinName(cabin)} · Chọn {count} ghế theo thứ tự hành khách.
      </p>
      <Notice error={state.error} />
      <div className="v2-seat-legend">
        <span>□ Trống</span>
        <span>■ Đã chọn</span>
        <span>× Không khả dụng</span>
        <button
          type="button"
          className="portal-text-button"
          onClick={state.reload}
        >
          Làm mới sơ đồ
        </button>
      </div>
      <div
        className="v2-seat-map cinema-seat-map"
        role="group"
        aria-label={`Sơ đồ ghế ${flight.code}`}
      >
        {Array.from(
          {
            length: 20,
          },
          (_, i) => i + 1,
        )
          .filter((row) => (cabin === "BUSINESS" ? row <= 3 : row > 3))
          .map((row) => (
            <div className="v2-seat-row" key={row} style={{ "--row-delay": `${(row - (cabin === "BUSINESS" ? 1 : 4)) * 28}ms` }}>
              <small>{row}</small>
              {["A", "B", "C", "D", "E", "F"].map((col) => {
                const code = `${row}${col}`,
                  seat = state.data.find((s) => s.seatCode === code),
                  chosen = value.includes(code);
                return (
                  <button
                    type="button"
                    key={code}
                    className={`${chosen ? "chosen" : ""} ${col === "D" ? "aisle" : ""}`}
                    aria-label={`Ghế ${code}`}
                    aria-pressed={chosen}
                    disabled={
                      !seat ||
                      seat.occupied ||
                      (!chosen && value.length >= count)
                    }
                    onClick={() =>
                      onChange(
                        chosen
                          ? value.filter((s) => s !== code)
                          : [...value, code],
                      )
                    }
                  >
                    {code}
                  </button>
                );
              })}
            </div>
          ))}
      </div>
      <p>Đã chọn: {value.join(", ") || "Chưa chọn"}</p>
      <small>
        Ghế chỉ được giữ sau khi bạn xác nhận tạo đơn. Sơ đồ cập nhật mỗi 15
        giây.
      </small>
    </section>
  );
}
// Đọc lại query của thông báo cả khi React giữ nguyên trang /flights đang mở.
function bookingSearchFromQuery(query) {
  const params = new URLSearchParams(query);
  const destination = Object.hasOwn(cities, params.get("destination")) ? params.get("destination") : "DAD";
  let origin = Object.hasOwn(cities, params.get("origin")) ? params.get("origin") : "HAN";
  if (origin === destination) origin = destination === "HAN" ? "SGN" : "HAN";
  const requested = params.get("date");
  const departDate = /^\d{4}-\d{2}-\d{2}$/.test(requested || "") && Number.isFinite(Date.parse(`${requested}T12:00:00+07:00`)) && requested >= vnDay() && requested <= vnDay(365) ? requested : vnDay(2);
  return { origin, destination, date: departDate, returnDate: departDate > vnDay(5) ? departDate : vnDay(5), round: false };
}

function bookingOptionsFromQuery(query) {
  const params = new URLSearchParams(query);
  const validTime = (value) => /^([01]\d|2[0-3]):[0-5]\d$/.test(value || "");
  const from = validTime(params.get("from")) ? params.get("from") : "00:00";
  const to = validTime(params.get("to")) && params.get("to") >= from ? params.get("to") : "23:59";
  const maxPrice = params.get("maxPrice") || "";
  return { from, to, maxPrice: /^\d{1,12}$/.test(maxPrice) ? maxPrice : "", sort: "departure" };
}

export function FlightBookingV2() {
  const { user } = useAuth(), navigate = useNavigate();
  const location = useLocation();
  const [search, setSearch] = useState(() => bookingSearchFromQuery(location.search));
  const [out, setOut] = useState(null),
    [back, setBack] = useState(null),
    [step, setStep] = useState(0);
  const [passengers, setPassengers] = useState([emptyPassenger()]),
    [contact, setContact] = useState({
      contactName: user.name,
      contactEmail: user.email,
      contactPhone: user.phone || "",
    });
  const [cabins, setCabins] = useState(["ECONOMY", "ECONOMY"]),
    [seats, setSeats] = useState([[], []]);
  const [options, setOptions] = useState(() => bookingOptionsFromQuery(location.search));
  const [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [request, setRequest] = useState(null);
  const previousLocation = useRef(location.key);
  useEffect(() => {
    if (previousLocation.current === location.key) return;
    previousLocation.current = location.key;
    setSearch(bookingSearchFromQuery(location.search));
    setOptions(bookingOptionsFromQuery(location.search));
    setOut(null);
    setBack(null);
    setSeats([[], []]);
    setStep(0);
    setError("");
  }, [location.key, location.search]);
  const flights = search.round ? [out, back] : [out];
  const total = flights.reduce(
    (s, f, i) => s + (f ? fare(f, cabins[i]) * passengers.length : 0),
    0,
  );
  function changeSearch(key, value) {
    setSearch((s) => {
      const next = {
        ...s,
        [key]: value,
      };
      if (key === "origin" && value === s.destination)
        next.destination = s.origin;
      if (key === "destination" && value === s.origin)
        next.origin = s.destination;
      if (next.returnDate < next.date) next.returnDate = next.date;
      return next;
    });
    setOut(null);
    setBack(null);
    setSeats([[], []]);
    setError("");
  }
  function passenger(i, key, value) {
    setPassengers((ps) =>
      ps.map((p, j) =>
        j === i
          ? {
              ...p,
              [key]: value,
            }
          : p,
      ),
    );
  }
  async function hold() {
    setBusy(true);
    setError("");
    const payload = {
      ...contact,
      passengers,
      legs: flights.map((f, i) => ({
        flightId: f.id,
        cabin: cabins[i],
        seats: seats[i],
      })),
    };
    const snapshot = JSON.stringify(payload),
      requestKey =
        request?.snapshot === snapshot ? request.key : crypto.randomUUID();
    setRequest({
      snapshot,
      key: requestKey,
    });
    try {
      const order = await api("/v2/bookings", "POST", {
        ...payload,
        requestKey,
      });
      navigate(`/my-trips/${order.id}`);
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <FlightExperience
      step={step}
      onStep={setStep}
      search={search}
      flights={flights}
      cabins={cabins}
      seats={seats}
      passengers={passengers}
      total={total}
      busy={busy}
      onDestination={(code) => changeSearch("destination", code)}
    >
      <Notice error={error} />
      {step === 0 && (
        <>
          <PopularRoutes onChoose={(route) => { setSearch((current) => ({ ...current, origin: route.origin, destination: route.destination })); setOut(null); setBack(null); setSeats([[], []]); setError(""); }} />
          <section className="portal-panel portal-form flight-search">
            <div className="flight-search-title">
              <span>
                <FlightIcon /> Tìm hành trình của bạn
              </span>
              <span>CÙNG KHÁM PHÁ MỘT ĐIỂM ĐẾN MỚI</span>
            </div>
            <div className="portal-form-grid">
              <label>
                Hành trình
                <select
                  aria-label="Hành trình"
                  value={String(search.round)}
                  onChange={(e) =>
                    changeSearch("round", e.target.value === "true")
                  }
                >
                  <option value="false">Một chiều</option>
                  <option value="true">Khứ hồi</option>
                </select>
              </label>
              <label>
                Điểm đi
                <select
                  aria-label="Điểm đi"
                  value={search.origin}
                  onChange={(e) => changeSearch("origin", e.target.value)}
                >
                  {Object.entries(cities).map(([c, n]) => (
                    <option key={c} value={c}>
                      {c} — {n}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Điểm đến
                <select
                  aria-label="Điểm đến"
                  value={search.destination}
                  onChange={(e) => changeSearch("destination", e.target.value)}
                >
                  {Object.entries(cities).map(([c, n]) => (
                    <option key={c} value={c}>
                      {c} — {n}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Ngày đi
                <input
                  aria-label="Ngày đi"
                  type="date"
                  min={vnDay()}
                  value={search.date}
                  onChange={(e) =>
                    e.target.value && changeSearch("date", e.target.value)
                  }
                />
              </label>
              {search.round && (
                <label>
                  Ngày về
                  <input
                    aria-label="Ngày về"
                    type="date"
                    min={search.date}
                    value={search.returnDate}
                    onChange={(e) =>
                      e.target.value &&
                      changeSearch("returnDate", e.target.value)
                    }
                  />
                </label>
              )}
            </div>
            <p className="portal-caption">
              Hỗ trợ 1–9 hành khách từ 2 tuổi. Lịch bay và giá vé được cập nhật
              theo chuyến. Thanh toán mô phỏng.
            </p>
          </section>
          <section className="flight-discovery-tools" aria-label="Tùy chọn chuyến bay">
            <p className="flight-eyebrow">LỌC LỊCH BAY THEO NHỊP CỦA BẠN</p>
            <h3>Chọn cách bạn muốn bay</h3>
            <div className="flight-quick-times" role="group" aria-label="Khung giờ gợi ý">
              {[
                ["Cả ngày", "00:00", "23:59"],
                ["Buổi sáng", "05:00", "11:59"],
                ["Buổi chiều", "12:00", "17:59"],
                ["Buổi tối", "18:00", "23:59"],
              ].map(([label, from, to]) => (
                <button key={label} type="button" aria-pressed={options.from === from && options.to === to}
                  onClick={() => { setOptions((current) => ({ ...current, from, to })); setOut(null); setBack(null); }}>
                  {label}
                </button>
              ))}
            </div>
            <div className="flight-tool-grid">
              <label>Bay sau giờ<input type="time" value={options.from} max={options.to} onChange={(e) => { setOptions({ ...options, from: e.target.value }); setOut(null); setBack(null); }} /></label>
              <label>Bay trước giờ<input type="time" value={options.to} min={options.from} onChange={(e) => { setOptions({ ...options, to: e.target.value }); setOut(null); setBack(null); }} /></label>
              <label>Giá phổ thông tối đa / khách (đ)<input type="number" min="0" step="100000" placeholder="Không giới hạn" value={options.maxPrice} onChange={(e) => { setOptions({ ...options, maxPrice: e.target.value }); setOut(null); setBack(null); }} /></label>
              <label>Sắp xếp<select value={options.sort} onChange={(e) => setOptions({ ...options, sort: e.target.value })}><option value="departure">Cất cánh sớm nhất</option><option value="price">Giá thấp nhất</option><option value="duration">Bay nhanh nhất</option><option value="rating">Tuyến được đánh giá cao</option></select></label>
            </div>
            <small>Giờ theo Việt Nam. Điểm xếp hạng tổng hợp từ các chuyến đã được khách đánh giá trên cùng tuyến.</small>
          </section>
          <FlightChoices
            key={`out-${search.origin}-${search.destination}-${search.date}`}
            date={search.date}
            origin={search.origin}
            destination={search.destination}
            options={options}
            selected={out}
            onSelect={(flight) => {
              setOut(flight);
              setSeats((current) => [[], current[1]]);
            }}
            label="Chọn chuyến đi"
          />
          {search.round && (
            <FlightChoices
              key={`back-${search.destination}-${search.origin}-${search.returnDate}`}
              date={search.returnDate}
              origin={search.destination}
              destination={search.origin}
              options={options}
              selected={back}
              onSelect={(flight) => {
                setBack(flight);
                setSeats((current) => [current[0], []]);
              }}
              label="Chọn chuyến về"
            />
          )}
          <div className="flight-next">
            <p>
              {!out || (search.round && !back)
                ? "Chọn đủ chuyến bay để tiếp tục hành trình."
                : "Chuyến bay đã chọn. Tiếp theo, thêm người đồng hành."}
            </p>
            <button
              className="portal-button"
              disabled={!out || (search.round && !back)}
              onClick={() => {
                setStep(1);
                setError("");
              }}
            >
              Tiếp tục: thông tin hành khách →
            </button>
          </div>
        </>
      )}
      {step === 1 && (
        <form
          className="portal-form"
          onSubmit={(e) => {
            e.preventDefault();
            setSeats([[], []]);
            setStep(2);
          }}
        >
          <section className="portal-panel">
            <h2>Người liên hệ</h2>
            <div className="portal-form-grid">
              {[
                ["contactName", "Họ tên liên hệ", "text"],
                ["contactEmail", "Thư điện tử liên hệ", "email"],
                ["contactPhone", "Số điện thoại", "tel"],
              ].map(([key, label, type]) => (
                <label key={key}>
                  {label}
                  <input
                    required
                    aria-label={label}
                    type={type}
                    maxLength={
                      key === "contactEmail"
                        ? 254
                        : key === "contactPhone"
                          ? 20
                          : 80
                    }
                    value={contact[key]}
                    onChange={(e) =>
                      setContact((c) => ({
                        ...c,
                        [key]: e.target.value,
                      }))
                    }
                  />
                </label>
              ))}
            </div>
          </section>
          {passengers.map((p, i) => (
            <section className="portal-panel" key={i}>
              <div className="portal-section-title">
                <h2>Hành khách {i + 1}</h2>
                {passengers.length > 1 && (
                  <button
                    type="button"
                    className="portal-text-button"
                    onClick={() =>
                      setPassengers((ps) => ps.filter((_, j) => j !== i))
                    }
                  >
                    Bỏ hành khách {i + 1}
                  </button>
                )}
              </div>
              <div className="portal-form-grid">
                <label>
                  Họ tên hành khách
                  <input
                    aria-label={`Họ tên hành khách ${i + 1}`}
                    minLength={2}
                    maxLength={80}
                    required
                    value={p.fullName}
                    onChange={(e) => passenger(i, "fullName", e.target.value)}
                  />
                </label>
                <label>
                  Ngày sinh
                  <input
                    aria-label={`Ngày sinh hành khách ${i + 1}`}
                    type="date"
                    required
                    max={vnDay()}
                    value={p.dateOfBirth}
                    onChange={(e) =>
                      passenger(i, "dateOfBirth", e.target.value)
                    }
                  />
                </label>
                <label>
                  Giới tính
                  <select
                    aria-label={`Giới tính hành khách ${i + 1}`}
                    value={p.gender}
                    onChange={(e) => passenger(i, "gender", e.target.value)}
                  >
                    <option value="OTHER">Khác / Không muốn nêu</option>
                    <option value="MALE">Nam</option>
                    <option value="FEMALE">Nữ</option>
                  </select>
                </label>
                <label>
                  Số giấy tờ mô phỏng
                  <input
                    aria-label={`Số giấy tờ hành khách ${i + 1}`}
                    required
                    pattern="[A-Za-z0-9]{6,20}"
                    maxLength={20}
                    value={p.documentNumber}
                    placeholder="VD: DEMO123456"
                    onChange={(e) =>
                      passenger(i, "documentNumber", e.target.value)
                    }
                  />
                  <small>
                    6–20 chữ/số. Dùng thông tin giả cho bản trải nghiệm mô phỏng.
                  </small>
                </label>
              </div>
            </section>
          ))}
          <div className="portal-actions">
            <button
              type="button"
              className="portal-button portal-button-light"
              disabled={passengers.length >= 9}
              onClick={() => setPassengers((ps) => [...ps, emptyPassenger()])}
            >
              + Thêm hành khách
            </button>
            <button
              type="button"
              className="portal-text-button"
              onClick={() => setStep(0)}
            >
              ← Chọn chuyến
            </button>
            <button className="portal-button">Tiếp tục: chọn ghế →</button>
          </div>
        </form>
      )}
      {step === 2 && (
        <>
          <div className="v2-seat-columns">
            {flights.map((f, i) => (
              <div key={f.id}>
                <label className="v2-cabin-label">
                  Hạng vé · {f.code}
                  <select
                    aria-label={`Hạng vé ${i + 1}`}
                    value={cabins[i]}
                    onChange={(e) => {
                      setCabins((c) =>
                        c.map((v, j) => (j === i ? e.target.value : v)),
                      );
                      setSeats((s) => s.map((v, j) => (j === i ? [] : v)));
                    }}
                  >
                    <option value="ECONOMY">
                      Phổ thông · {currency(f.price)}/khách
                    </option>
                    <option value="BUSINESS">
                      Thương gia · {currency(fare(f, "BUSINESS"))}/khách
                    </option>
                  </select>
                </label>
                <SeatPicker
                  flight={f}
                  index={i}
                  cabin={cabins[i]}
                  value={seats[i]}
                  count={passengers.length}
                  onChange={(value) =>
                    setSeats((s) => s.map((v, j) => (j === i ? value : v)))
                  }
                />
              </div>
            ))}
          </div>
          <div className="portal-actions">
            <button className="portal-text-button" onClick={() => setStep(1)}>
              ← Hành khách
            </button>
            <button
              className="portal-button"
              disabled={flights.some(
                (_, i) => seats[i].length !== passengers.length,
              )}
              onClick={() => setStep(3)}
            >
              Xem lại đơn · {currency(total)} →
            </button>
          </div>
        </>
      )}
      {step === 3 && (
        <section className="portal-panel">
          <h2>Kiểm tra trước khi giữ chỗ</h2>
          <p>
            {contact.contactName} · {contact.contactEmail} ·{" "}
            {contact.contactPhone}
          </p>
          {flights.map((f, i) => (
            <div className="v2-summary-leg" key={f.id}>
              <h3>
                {f.code} · {cities[f.origin]} → {cities[f.destination]}
              </h3>
              <p>
                {time(f.departure)} · {cabinName(cabins[i])}
              </p>
              {passengers.map((p, j) => (
                <p key={j}>
                  {j + 1}. {p.fullName} · sinh {p.dateOfBirth} · Ghế{" "}
                  <b>{seats[i][j]}</b>
                </p>
              ))}
            </div>
          ))}
          <p className="v2-total">Tổng thanh toán: {currency(total)}</p>
          <p>
            Giữ ghế miễn phí trong 15 phút. Hết hạn, ghế tự động được mở lại.
            Chỉ xác nhận vé sau khi thanh toán thành công.
          </p>
          <p className="portal-caption">
            Hủy cả hành trình. Trước 24 giờ: phí phổ thông 20%, thương gia 10%; từ
            4–24 giờ: phí 50%. Không hủy khi còn dưới 4 giờ. Chính sách mô phỏng.
          </p>
          <div className="portal-actions">
            <button
              className="portal-text-button"
              disabled={busy}
              onClick={() => setStep(2)}
            >
              ← Chọn lại ghế
            </button>
            <button className="portal-button" disabled={busy} onClick={hold}>
              {busy ? "Đang giữ chỗ…" : "Xác nhận giữ ghế 15 phút"}
            </button>
          </div>
        </section>
      )}
    </FlightExperience>
  );
}
