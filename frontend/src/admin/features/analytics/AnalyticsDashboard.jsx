import { lazy, Suspense, useState } from "react";
import { motion } from "framer-motion";
import { Link } from "react-router-dom";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { currency } from "../../../shared/data/holidays.js";
import "../../../shared/styles/commerce.css";
import { vnDay } from "../../../shared/data/commerce.js";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { State } from "../../../shared/components/commerce/CommerceUI.jsx";
import { statusName } from "../../../shared/data/commerce.js";
import { cities } from "../../../shared/data/commerce.js";
import { Table } from "../../../shared/components/commerce/CommerceUI.jsx";
import "../../../shared/styles/flight-route-analytics.css";
import AnimatedNumber from "../../../shared/components/cinema/AnimatedNumber.jsx";
import { useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";
const RouteGlobe = lazy(() => import("../../../shared/components/cinema/RouteGlobe.jsx"));
export const colors = ["#166c66", "#d99134", "#6978b9", "#b65e73", "#718343"];
export function LineChart({ rows, series, valueLabel, money = false }) {
  const enabled = useCinematicMotion();
  const [active, setActive] = useState(null);
  const index = active === null ? null : Math.min(active, rows.length - 1);
  const selected = index === null ? null : rows[index];
  const max = Math.max(
    1,
    ...rows.flatMap((r) => series.map((s) => Number(r[s.key] || 0))),
  );
  const min = Math.min(
    0,
    ...rows.flatMap((r) => series.map((s) => Number(r[s.key] || 0))),
  );
  const x = (i) =>
      rows.length === 1 ? 397.5 : 65 + (i * 665) / Math.max(1, rows.length - 1),
    y = (v) => 220 - ((Number(v || 0) - min) / (max - min)) * 180;
  return (
    <div className="commerce-chart interactive-chart">
      <svg
        viewBox="0 0 760 265"
        role="img"
        aria-label={valueLabel + ". Dùng phím trái phải để xem từng ngày."}
        tabIndex={0}
        onPointerLeave={() => setActive(null)}
        onBlur={() => setActive(null)}
        onFocus={() => setActive(0)}
        onKeyDown={(e) => {
          if (["ArrowLeft", "ArrowRight", "Home", "End"].includes(e.key)) {
            e.preventDefault();
            setActive(
              e.key === "Home"
                ? 0
                : e.key === "End"
                  ? rows.length - 1
                  : Math.max(
                      0,
                      Math.min(
                        rows.length - 1,
                        (index ?? 0) + (e.key === "ArrowRight" ? 1 : -1),
                      ),
                    ),
            );
          }
        }}
        onPointerMove={(e) => {
          const svg = e.currentTarget;
          const pt = svg.createSVGPoint();
          pt.x = e.clientX;
          pt.y = e.clientY;
          const local = pt.matrixTransform(svg.getScreenCTM().inverse());
          setActive(
            Math.max(
              0,
              Math.min(
                rows.length - 1,
                Math.round(((local.x - 65) / 665) * (rows.length - 1)),
              ),
            ),
          );
        }}
      >
        <rect width="760" height="265" fill="transparent" />
        {[min, (max + min) / 2, max].map((v) => (
          <g key={v}>
            <line x1="65" x2="730" y1={y(v)} y2={y(v)} stroke="#dce5e0" />
            <text x="56" y={y(v) + 4} textAnchor="end" fontSize="11">
              {Intl.NumberFormat("vi-VN", {
                notation: "compact",
              }).format(v)}
            </text>
          </g>
        ))}
        {series.map((s, index) => (
          <g key={s.key}>
            <motion.polyline
              className="cinema-chart-line"
              pathLength="1"
              fill="none"
              stroke={colors[index % 5]}
              strokeWidth="2.5"
              points={rows.map((r, i) => `${x(i)},${y(r[s.key])}`).join(" ")}
              initial={false}
              animate={{ points: rows.map((r, i) => `${x(i)},${y(r[s.key])}`).join(" ") }}
              transition={{ duration: enabled ? .7 : 0, ease: [.22,1,.36,1] }}
            />
            {rows.map((r, i) => (
              <circle
                key={i}
                cx={x(i)}
                cy={y(r[s.key])}
                r={rows.length > 60 ? 1.4 : 3}
                fill={colors[index % 5]}
              >
                <title>
                  {r.date} · {s.label}: {r[s.key] || 0}
                </title>
              </circle>
            ))}
          </g>
        ))}
        {rows.map(
          (r, i) =>
            (i === 0 ||
              i === rows.length - 1 ||
              i % Math.max(1, Math.floor(rows.length / 5)) === 0) && (
              <text
                key={r.date}
                x={x(i)}
                y="246"
                textAnchor="middle"
                fontSize="11"
              >
                {r.date.slice(5)}
              </text>
            ),
        )}
        {selected && (
          <line
            x1={x(index)}
            x2={x(index)}
            y1="32"
            y2="220"
            stroke="#166c66"
            strokeDasharray="4 4"
          />
        )}
      </svg>
      {selected && (
        <div
          className="commerce-tooltip"
          role="status"
          style={{
            left: index < rows.length / 2 ? "2%" : "auto",
            right: index < rows.length / 2 ? "auto" : "2%",
          }}
        >
          <strong>{selected.date.split("-").reverse().join("/")}</strong>
          {series.map((s) => (
            <div key={s.key}>
              {s.label}:{" "}
              <b>
                {money
                  ? currency(selected[s.key] || 0)
                  : Number(selected[s.key] || 0).toLocaleString("vi-VN")}
              </b>
            </div>
          ))}
        </div>
      )}
      <div className="commerce-legend">
        {series.map((s, i) => (
          <span key={s.key}>
            <i
              style={{
                background: colors[i % 5],
              }}
            />
            {s.label}
          </span>
        ))}
      </div>
    </div>
  );
}
export function AnalyticsDashboard() {
  const enabled = useCinematicMotion();
  const [focusedRoute, setFocusedRoute] = useState("");
  const [from, setFrom] = useState(vnDay(-29)),
    [to, setTo] = useState(vnDay()),
    [range, setRange] = useState({
      from: vnDay(-29),
      to: vnDay(),
    }),
    [error, setError] = useState("");
  const [topMonth, setTopMonth] = useState(vnDay().slice(0, 7));
  const top = useCommerce(`/admin/analytics/top-customers?month=${topMonth}`, 10000);
  const state = useCommerce(
    `/admin/analytics?from=${range.from}&to=${range.to}`,
    10000,
  );
  function apply(e) {
    e.preventDefault();
    if (
      !from ||
      !to ||
      from > to ||
      (new Date(to) - new Date(from)) / 86400000 > 365
    ) {
      setError("Chọn khoảng thời gian hợp lệ, tối đa 366 ngày.");
      return;
    }
    setError("");
    setRange({
      from,
      to,
    });
  }
  const d = state.data;
  const routeKey = (p) => `${p.origin}-${p.destination}`;
  const routeLabel = (p) => `${cities[p.origin] || p.origin} → ${cities[p.destination] || p.destination}`;
  const dailyRouteTotals = new Map();
  for (const row of d?.destinationDaily || []) {
    const key = routeKey(row);
    dailyRouteTotals.set(key, (dailyRouteTotals.get(key) || 0) + Number(row.passengers));
  }
  const leadingRoutes = [...dailyRouteTotals.keys()].sort((a, b) => dailyRouteTotals.get(b) - dailyRouteTotals.get(a) || a.localeCompare(b)).slice(0, 5);
  const serviceNames = { FLIGHT: "Vé máy bay", TRANSFER: "Đưa đón", HOLIDAY: "Gói kỳ nghỉ" };
  const stateNames = { ...statusName, WAITING_DRIVER: "Chờ tài xế", ACCEPTED: "Đã nhận chuyến", EN_ROUTE: "Đang đến đón", ARRIVED: "Đã đến", IN_PROGRESS: "Đang thực hiện", COMPLETED: "Hoàn thành", NEEDS_SUPPORT: "Cần hỗ trợ" };
  const trends =
    d?.daily.map((row) => {
      const entry = {
        date: row.date,
      };
      for (const p of d.destinationDaily.filter(
        (p) => p.travelDate === row.date,
      ))
        entry[routeKey(p)] = p.passengers;
      return entry;
    }) || [];
  return (
    <>
      <section className="commerce-dashboard-hero cinema-admin-hero">
        <div>
          <p className="portal-eyebrow">THỐNG KÊ VẬN HÀNH</p>
          <h2>Mỗi con số, một hành trình.</h2>
          <p>Doanh thu, khách hàng và những điểm đến được lựa chọn.</p>
        </div>
        <span className="portal-chip">Cập nhật mỗi 10 giây</span>
        {d && <><Suspense fallback={<div className="cinema-globe-placeholder" aria-hidden="true" />}><RouteGlobe compact routes={d.destinations.filter(route => !focusedRoute || routeKey(route) === focusedRoute)} /></Suspense>
          <div className="cinema-admin-route-buttons" aria-label="Tuyến bay được lựa chọn trong kỳ">{d.destinations.slice(0,5).map(route => <button type="button" key={routeKey(route)} onClick={() => { setFocusedRoute(routeKey(route)); document.getElementById("cinema-admin-routes")?.scrollIntoView({ behavior: enabled ? "smooth" : "instant", block: "center" }); }} aria-pressed={focusedRoute === routeKey(route)}>{route.origin} → {route.destination}<span>{route.passengers} khách ↗</span></button>)}{!d.destinations.length && <span>Chưa có tuyến đã thanh toán trong kỳ</span>}</div>
        </>}
      </section>
      <form className="portal-panel portal-form" onSubmit={apply}>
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
              value={to}
              onChange={(e) => setTo(e.target.value)}
            />
          </label>
          <button className="portal-button">Áp dụng</button>
          <label>
            Xem theo tháng
            <input type="month" value={range.from.endsWith("-01") && range.from.slice(0, 7) === range.to.slice(0, 7) && new Date(`${range.to}T00:00:00Z`).getUTCDate() === new Date(Date.UTC(Number(range.from.slice(0, 4)), Number(range.from.slice(5, 7)), 0)).getUTCDate() ? range.from.slice(0, 7) : ""} onChange={(e) => {
              if (!e.target.value) return;
              const month = e.target.value;
              const [year, m] = month.split("-").map(Number);
              const last = new Date(Date.UTC(year, m, 0)).getUTCDate();
              const next = { from: `${month}-01`, to: `${month}-${last}` };
              setFrom(next.from); setTo(next.to); setRange(next); setError("");
            }} />
          </label>
          <label>
            Xem một ngày
            <input
              type="date"
              value={range.from === range.to ? range.from : ""}
              onChange={(e) => {
                if (e.target.value) {
                  const day = e.target.value;
                  setFrom(day);
                  setTo(day);
                  setRange({
                    from: day,
                    to: day,
                  });
                  setError("");
                }
              }}
            />
          </label>
          <button
            type="button"
            className="portal-button portal-button-light"
            onClick={() => {
              const day = vnDay();
              setFrom(day);
              setTo(day);
              setRange({
                from: day,
                to: day,
              });
              setError("");
            }}
          >
            Hôm nay
          </button>
          <button
            type="button"
            className="portal-button portal-button-light"
            onClick={state.reload}
          >
            Làm mới
          </button>
          <button
            type="button"
            className="portal-button portal-button-light"
            onClick={() => {
              const r = {
                from: vnDay(-6),
                to: vnDay(),
              };
              setFrom(r.from);
              setTo(r.to);
              setRange(r);
              setError("");
            }}
          >
            7 ngày gần nhất
          </button>
        </div>
        <p className="portal-caption">
          Múi giờ Việt Nam · Doanh thu = tiền thu thành công − tiền hoàn theo
          ngày phát sinh. Đơn chưa thanh toán không tạo doanh thu. Vé khứ hồi tính là 1 đơn; số khách theo điểm đến tính trên từng chặng.
        </p>
      </form>
      <Notice error={error || state.error} />
      {!d ? (
        <State state={state} />
      ) : (
        <>
          <p className="portal-caption" role="status">
            Dữ liệu DB cập nhật lúc {new Date(d.generatedAt).toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" })}
            {state.error ? " · Chưa cập nhật được, đang hiển thị lần tải thành công gần nhất." : ""}
          </p>
          <div className="commerce-kpis">
            {[
              [
                "Doanh thu ròng lũy kế",
                d.allRevenue,
                "Toàn bộ thời gian · thu trừ hoàn",
              ],
              [
                "Doanh thu ròng trong kỳ",
                d.revenue,
                `${d.from} — ${d.to}`,
              ],
              [
                "Người dùng",
                d.users,
                `${d.newUsers} tài khoản NGƯỜI DÙNG mới trong kỳ`,
              ],
              [
                "Đơn phát sinh",
                d.orders,
                `${d.completedTransfers} chuyến xe hoàn thành trong kỳ`,
              ],
            ].map(([l, v, n], index) => (
              <article className="portal-panel" key={l}>
                <span>{l}</span>
                <strong><AnimatedNumber value={v} money={index < 2} /></strong>
                <small>{n}</small>
              </article>
            ))}
          </div>
          <section className="portal-panel">
            <h2>Cần xử lý hiện tại</h2>
            <p className="portal-caption">Tất cả thời gian, không phụ thuộc bộ lọc kỳ báo cáo.</p>
            <div className="portal-filterbar">
              {[
                ["Tài xế chờ duyệt", d.operations.driversPending, "/admin/drivers"],
                ["Chuyến chờ tài xế", d.operations.transfersWaiting, "/admin/transfers"],
                ["Chặng bay cần xử lý", d.operations.flightImpacts, "/admin/flight-impacts"],
                ["Xe hoàn thành chưa thu tiền", d.operations.unpaidTransfers, "/admin/transfers"],
              ].map(([label, value, path]) => <Link className="portal-button portal-button-light" key={path + label} to={path}>{label}: <b>{value}</b> →</Link>)}
            </div>
          </section>
          <section className="portal-panel">
            <h2>Đối soát doanh thu trong kỳ</h2>
            <p className="portal-caption">Khoản hoàn được ghi nhận vào ngày hoàn tiền, kể cả giao dịch đã thu ở kỳ trước.</p>
            <Table headers={["Dịch vụ", "Thu thành công", "Đã hoàn", "Doanh thu ròng"]}>
              {["FLIGHT", "TRANSFER", "HOLIDAY"].map((service) => {
                const row = d.services.find((r) => r.service === service);
                return <tr key={service}><td>{serviceNames[service]}</td><td>{currency(row?.gross || 0)}</td><td>{currency(row?.refunds || 0)}</td><td>{currency(row?.revenue || 0)}</td></tr>;
              })}
              <tr><td><b>Tổng cộng</b></td><td><b>{currency(d.grossRevenue)}</b></td><td><b>{currency(d.refunds)}</b></td><td><b>{currency(d.revenue)}</b></td></tr>
            </Table>
            <Link to="/admin/payments">Xem giao dịch để đối soát →</Link>
          </section>
          <section className="portal-panel">
            <div className="portal-section-title"><div><h2>Xếp hạng khách hàng theo tháng</h2><p className="portal-caption">Xếp theo chi tiêu thực thu từ vé bay, xe và gói kỳ nghỉ; hoàn tiền được trừ theo ngày hoàn. Chỉ tính tài khoản khách hàng.</p></div>
              <label>Chọn tháng <input aria-label="Tháng xếp hạng khách hàng" type="month" value={topMonth} onChange={(e) => e.target.value && setTopMonth(e.target.value)} /></label>
            </div>
            {top.error && <Notice error={top.error} />}
            {top.data && <Table headers={["Hạng", "Khách hàng", "Giao dịch", "Tổng đã thu", "Đã hoàn", "Chi tiêu ròng"]}>
              {top.data.customers.map((customer, index) => <tr key={customer.userId}><td><span className={`studio-rank ${index < 3 ? "is-podium" : ""}`}>#{index + 1}</span></td><td><b>{customer.displayName}</b><br /><small>{customer.email}</small></td><td>{customer.transactions}</td><td>{currency(customer.gross)}</td><td>{currency(customer.refunds)}</td><td><b>{currency(customer.netSpend)}</b></td></tr>)}
            </Table>}
            {top.data?.customers.length === 0 && <p>Chưa có khách phát sinh chi tiêu ròng dương trong tháng này.</p>}
          </section>
          <div className="commerce-chart-grid">
            <section className="portal-panel">
              <h2>Doanh thu theo ngày</h2>
              <p className="portal-caption">
                VNĐ · theo ngày thu tiền và hoàn tiền
              </p>
              <LineChart
                money
                rows={d.daily}
                series={[
                  {
                    key: "revenue",
                    label: "Doanh thu",
                  },
                ]}
                valueLabel="Đường biểu diễn doanh thu từng ngày"
              />
              <p>
                Vé bay: <b>{currency(d.flightRevenue)}</b> · Xe:{" "}
                <b>{currency(d.transferRevenue)}</b> · Gói kỳ nghỉ:{" "}
                <b>{currency(d.holidayRevenue || 0)}</b>
              </p>
            </section>
            <section className="portal-panel">
              <h2>Người dùng & đơn mới</h2>
              <LineChart
                rows={d.daily}
                series={[
                  {
                    key: "newUsers",
                    label: "Người dùng mới",
                  },
                  {
                    key: "orders",
                    label: "Đơn mới",
                  },
                ]}
                valueLabel="Số người dùng và đơn mới theo ngày"
              />
            </section>
          </div>
          <div className="commerce-chart-grid">
            <section className="portal-panel">
              <h2>Xu hướng tuyến bay</h2>
              <p className="portal-caption">
                Tối đa 5 tuyến nhiều khách nhất theo ngày khởi hành; mỗi đường ghi rõ điểm đi và điểm đến.
              </p>
              {!leadingRoutes.length && <p>Chưa có hành khách đã thanh toán khởi hành trong kỳ.</p>}
              <LineChart
                rows={trends}
                series={leadingRoutes.map((key) => { const [origin, destination] = key.split("-"); return { key, label: routeLabel({ origin, destination }) }; })}
                valueLabel="Xu hướng số khách theo từng tuyến bay từ điểm đi đến điểm đến"
              />
            </section>
            <section className="portal-panel">
              <h2 id="cinema-admin-routes">Tuyến bay được lựa chọn</h2>
              <p className="portal-caption">
                Số khách và chặng vé đã thanh toán trong kỳ, gộp theo điểm đi → điểm đến.
              </p>
              {d.destinations.length ? (
                <div className="commerce-route-list">{d.destinations.map((p, i) => (
                  <div className={`commerce-destination ${focusedRoute === routeKey(p) ? "cinema-route-focused" : ""}`} key={routeKey(p)}>
                    <div>
                      <span className="commerce-route-name"><strong>{routeLabel(p)}</strong><small>{p.origin} → {p.destination}</small></span>
                      <b>
                        {p.passengers} khách · {p.bookings} chặng đặt vé
                      </b>
                    </div>
                    <div className="commerce-bar">
                      <i
                        style={{
                          width: `${(p.passengers / Math.max(...d.destinations.map((x) => x.passengers))) * 100}%`,
                          background: colors[i % 5],
                        }}
                      />
                    </div>
                  </div>
                ))}</div>
              ) : (
                <p>Chưa có vé đã thanh toán trong kỳ.</p>
              )}
              <p className="commerce-rating">
                ★ {d.ratings.driverRating?.toFixed(1) || "—"}/5 tài xế ·{" "}
                {d.ratings.qualityRating?.toFixed(1) || "—"}/5 chất lượng
              </p>
              <Link to={`/admin/reviews?from=${d.from}&to=${d.to}`}>
                Xem {d.ratings.reviews} đánh giá trong kỳ →
              </Link>
            </section>
          </div>
          <section className="portal-panel">
            <h2>Tăng trưởng từng ngày</h2>
            <p className="portal-caption">
              % doanh thu so với ngày liền trước. “—” khi doanh thu ngày trước
              không dương. Bảng số liệu cũng là dữ liệu của hai biểu đồ đầu.
            </p>
            <Table
              headers={[
                "Ngày",
                "Người dùng mới",
                "Đơn mới",
                "Doanh thu",
                "Tăng trưởng ngày",
              ]}
            >
              {d.daily.map((r) => (
                <tr key={r.date}>
                  <td>{r.date}</td>
                  <td>{r.newUsers}</td>
                  <td>{r.orders}</td>
                  <td>{currency(r.revenue)}</td>
                  <td
                    className={r.growth < 0 ? "commerce-down" : "commerce-up"}
                  >
                    {r.growth == null
                      ? "—"
                      : `${r.growth > 0 ? "+" : ""}${r.growth}%`}
                  </td>
                </tr>
              ))}
            </Table>
          </section>
          <section className="portal-panel">
            <h2>Trạng thái các đơn phát sinh trong kỳ</h2>
            <p className="portal-caption">Trạng thái hiện tại của đơn tạo trong khoảng ngày đã chọn. Mỗi đơn V2 chỉ đếm một lần.</p>
            <Table headers={["Dịch vụ", "Trạng thái hiện tại", "Số đơn"]}>
              {d.orderStatuses.map((r) => <tr key={r.service + r.status}><td>{serviceNames[r.service]}</td><td>{stateNames[r.status] || r.status}</td><td>{r.orders}</td></tr>)}
            </Table>
            {!d.orderStatuses.length && <p>Không có đơn phát sinh trong kỳ.</p>}
          </section>
          <details className="portal-panel">
            <summary>Dữ liệu xu hướng theo ngày khởi hành</summary>
            <Table headers={["Ngày", "Tuyến bay", "Hành khách"]}>
              {d.destinationDaily.map((r) => (
                <tr key={r.travelDate + routeKey(r)}>
                  <td>{r.travelDate}</td>
                  <td>{routeLabel(r)} ({r.origin} → {r.destination})</td>
                  <td>{r.passengers}</td>
                </tr>
              ))}
            </Table>
          </details>
        </>
      )}
    </>
  );
}
