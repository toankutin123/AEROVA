import { useState } from "react";
import { Link } from "react-router-dom";
import { Notice, Loading } from "../../layouts/PortalLayout.jsx";
import { useCommerce } from "../../hooks/useCommerce.js";
import { vnDay } from "../../data/commerce.js";
import { currency } from "../../data/holidays.js";
import "../../styles/booking-v2.css";
export const labels = {
  ACCEPTED: "Nhận cuốc",
  EN_ROUTE: "Đến đón khách",
  ARRIVED: "Đã đến điểm đón",
  IN_PROGRESS: "Bắt đầu chuyến",
  COMPLETED: "Hoàn thành",
  RELEASED: "Bàn giao",
  CANCELLED: "Hủy chuyến",
  PAYMENT: "Thanh toán",
  REVIEW: "Đánh giá",
  PROFILE: "Hồ sơ",
  AVAILABILITY: "Trạng thái sẵn sàng",
};
export const time = (value) =>
  new Date(value).toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh",
  });
export const score = (value) =>
  typeof value === "number" ? value.toFixed(1) : "—";
export function DriverStats({ stats }) {
  if (!stats) return null;
  return (
    <div className="v2-driver-stats">
      <span>
        <b>{stats.acceptedTrips}</b> cuốc đã nhận
      </span>
      <span>
        <b>{stats.completedTrips}</b> hoàn thành
      </span>
      <span>
        <b>{stats.reviewCount}</b> đánh giá
      </span>
      <span>
        <b>★ {score(stats.driverRating)}/5</b> tài xế
      </span>
      <span>
        <b>{score(stats.qualityRating)}/5</b> chất lượng
      </span>
    </div>
  );
}
export function Pagination({ count, page, setPage, size = 10 }) {
  return (
    count > size && (
      <div className="portal-actions">
        <button
          className="portal-button portal-button-light"
          disabled={!page}
          onClick={() => setPage(page - 1)}
        >
          ← Trước
        </button>
        <span>
          {page + 1}/{Math.ceil(count / size)}
        </span>
        <button
          className="portal-button portal-button-light"
          disabled={(page + 1) * size >= count}
          onClick={() => setPage(page + 1)}
        >
          Tiếp →
        </button>
      </div>
    )
  );
}
export function DriverDashboardContent({ driverId }) {
  const [month, setMonth] = useState(vnDay().slice(0, 7)),
    [tab, setTab] = useState("overview"),
    [rating, setRating] = useState(""),
    [type, setType] = useState(""),
    [day, setDay] = useState(""),
    [page, setPage] = useState(0);
  const state = useCommerce(
    `${driverId ? `/admin/drivers/${driverId}/dashboard` : "/driver/dashboard"}?month=${month}`,
  );
  function exportCsv() {
    const lines = [
      ["Mã chuyến", "Ngày thanh toán", "Doanh thu (VNĐ)", "Mã giao dịch"],
      ...state.data.payments.map((p) => [
        p.transferId,
        p.paidAt,
        p.amount,
        p.reference,
      ]),
    ];
    const blob = new Blob(
      [
        "\uFEFF" +
          lines
            .map((row) =>
              row.map((v) => `"${String(v).replaceAll('"', '""')}"`).join(","),
            )
            .join("\r\n"),
      ],
      {
        type: "text/csv;charset=utf-8",
      },
    );
    const url = URL.createObjectURL(blob),
      a = document.createElement("a");
    a.href = url;
    a.download = `doanh-thu-tai-xe-${month}.csv`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
  const d = state.data;
  const reviews =
    d?.reviews.filter((r) => !rating || r.driverRating === Number(rating)) ||
    [];
  const events =
    d?.activities.filter(
      (a) =>
        (!type || a.eventType === type) &&
        (!day ||
          new Date(a.createdAt).toLocaleDateString("en-CA", {
            timeZone: "Asia/Ho_Chi_Minh",
          }) === day),
    ) || [];
  return (
    <>
      <section className="v2-driver-hero">
        <div>
          <p className="portal-eyebrow">NHỊP CHUYẾN XE CỦA BẠN</p>
          <h2>
            Thu nhập rõ ràng.
            <br />
            Mỗi chuyến một niềm tin.
          </h2>
          <p>Theo dõi doanh thu, hoạt động và phản hồi của khách.</p>
        </div>
        <label>
          Tháng báo cáo
          <input
            aria-label="Tháng báo cáo"
            type="month"
            min="2000-01"
            max="2200-12"
            value={month}
            onChange={(e) => {
              if (e.target.value) {
                setMonth(e.target.value);
                setPage(0);
                setDay("");
              }
            }}
          />
        </label>
      </section>
      <Notice error={state.error} />
      {!d ? (
        state.error ? (
          <section className="portal-panel">
            <button className="portal-button" onClick={state.reload}>
              Thử lại
            </button>
            <p>
              <Link to="/driver/register">Xem / tạo hồ sơ tài xế →</Link>
            </p>
          </section>
        ) : (
          <Loading />
        )
      ) : (
        <>
          <section className="portal-panel">
            <p className="portal-eyebrow">THÀNH TÍCH TOÀN THỜI GIAN</p>
            <DriverStats stats={d.lifetime} />
          </section>
          <nav className="v2-tabs" aria-label="Báo cáo tài xế">
            {[
              ["overview", "Tổng quan"],
              ["payments", "Doanh thu chi tiết"],
              ["activities", "Nhật ký hoạt động"],
              ["reviews", "Đánh giá của khách"],
            ].map(([key, label]) => (
              <button
                key={key}
                aria-pressed={tab === key}
                className={tab === key ? "active" : ""}
                onClick={() => {
                  setTab(key);
                  setPage(0);
                }}
              >
                {label}
              </button>
            ))}
          </nav>
          {tab === "overview" && (
            <>
              <div className="commerce-kpis">
                {[
                  [
                    "Doanh thu đã thanh toán",
                    currency(d.revenue),
                    d.growth == null
                      ? "Chưa có cơ sở so tháng trước"
                      : `${d.growth > 0 ? "+" : ""}${d.growth}% so tháng trước`,
                  ],
                  [
                    "Cuốc nhận trong tháng",
                    d.acceptedTrips,
                    `${d.completedTrips} cuốc hoàn thành trong tháng`,
                  ],
                  [
                    "Chuyến đã thanh toán",
                    d.paidTrips,
                    `${d.releasedTrips} cuốc hủy / bàn giao`,
                  ],
                  [
                    "Hoàn thành, chưa trả tiền",
                    currency(d.unpaidAmount),
                    "Theo tháng hoàn thành chuyến",
                  ],
                ].map(([label, value, note]) => (
                  <section className="portal-panel" key={label}>
                    <span>{label}</span>
                    <strong>{value}</strong>
                    <small>{note}</small>
                  </section>
                ))}
              </div>
              <section className="portal-panel">
                <h2>Doanh thu theo ngày · {month}</h2>
                <p className="portal-caption">
                  Tổng cước của chuyến đã thanh toán mô phỏng, theo ngày thanh toán
                  tại Việt Nam. Chưa trừ chi phí vận hành hay phí nền tảng;
                  không phải số dư có thể rút.
                </p>
                <div
                  className="v2-revenue-bars"
                  role="img"
                  aria-label="Biểu đồ doanh thu từng ngày"
                >
                  {d.daily.map((r) => (
                    <div
                      key={r.date}
                      title={`${r.date}: ${currency(r.revenue)}`}
                    >
                      <i
                        style={{
                          height: `${(r.revenue / Math.max(1, ...d.daily.map((x) => x.revenue))) * 150}px`,
                        }}
                      />
                      <small>{r.date.slice(-2)}</small>
                    </div>
                  ))}
                </div>
                <details>
                  <summary>Xem bảng số liệu từng ngày</summary>
                  <div className="portal-table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Ngày</th>
                          <th>Doanh thu</th>
                        </tr>
                      </thead>
                      <tbody>
                        {d.daily.map((r) => (
                          <tr key={r.date}>
                            <td>{r.date}</td>
                            <td>{currency(r.revenue)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                </details>
                <p>
                  Tháng trước: {currency(d.previousRevenue)} · Tháng này:{" "}
                  {currency(d.revenue)}
                </p>
              </section>
              <section className="portal-panel">
                <h2>Khách đánh giá trong tháng</h2>
                <p>
                  {d.reviews.length} đánh giá · Tài xế{" "}
                  {d.reviews.length
                    ? score(
                        d.reviews.reduce((s, r) => s + r.driverRating, 0) /
                          d.reviews.length,
                      )
                    : "—"}
                  /5 · Chất lượng{" "}
                  {d.reviews.length
                    ? score(
                        d.reviews.reduce((s, r) => s + r.qualityRating, 0) /
                          d.reviews.length,
                      )
                    : "—"}
                  /5
                </p>
                {[5, 4, 3, 2, 1].map((n) => (
                  <p key={n}>
                    {n} ★ ·{" "}
                    {d.reviews.filter((r) => r.driverRating === n).length} đánh
                    giá
                  </p>
                ))}
              </section>
            </>
          )}
          {tab === "payments" && (
            <section className="portal-panel">
              <div className="portal-section-title">
                <h2>Giao dịch tháng {month}</h2>
                <button
                  className="portal-button portal-button-light"
                  onClick={exportCsv}
                  disabled={!d.payments.length}
                >
                  Xuất CSV
                </button>
              </div>
              <p>
                Tổng {currency(d.revenue)} · {d.payments.length} giao dịch
              </p>
              <div className="portal-table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Cuốc</th>
                      <th>Ngày đón</th>
                      <th>Thanh toán lúc</th>
                      <th>Số tiền</th>
                      <th>Mã giao dịch</th>
                    </tr>
                  </thead>
                  <tbody>
                    {d.payments.slice(page * 10, page * 10 + 10).map((p) => (
                      <tr key={p.id}>
                        <td>
                          #{p.transferId} · {p.airport}
                        </td>
                        <td>{p.pickupDate}</td>
                        <td>{time(p.paidAt)}</td>
                        <td>{currency(p.amount)}</td>
                        <td>{p.reference}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
              {!d.payments.length && (
                <p>Chưa có thanh toán trong tháng đã chọn.</p>
              )}
              <Pagination
                count={d.payments.length}
                page={page}
                setPage={setPage}
              />
            </section>
          )}
          {tab === "activities" && (
            <section className="portal-panel">
              <h2>Nhật ký hoạt động</h2>
              <div className="portal-filterbar">
                <label>
                  Loại hoạt động
                  <select
                    aria-label="Loại hoạt động"
                    value={type}
                    onChange={(e) => {
                      setType(e.target.value);
                      setPage(0);
                    }}
                  >
                    <option value="">Tất cả</option>
                    {Object.entries(labels).map(([key, label]) => (
                      <option key={key} value={key}>
                        {label}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Ngày trong tháng
                  <input
                    type="date"
                    value={day}
                    min={month + "-01"}
                    max={d.daily.at(-1).date}
                    onChange={(e) => {
                      setDay(e.target.value);
                      setPage(0);
                    }}
                  />
                </label>
              </div>
              <p>
                {events.length} hoạt động phù hợp · ghi lại từ các thao tác trên
                hệ thống
              </p>
              <ol className="v2-timeline">
                {events.slice(page * 10, page * 10 + 10).map((a) => (
                  <li key={a.id}>
                    <span className="portal-chip">
                      {labels[a.eventType] || a.eventType}
                    </span>
                    <b>{a.message}</b>
                    <small>
                      {time(a.createdAt)}
                      {a.transferId ? ` · Cuốc #${a.transferId}` : ""}
                    </small>
                  </li>
                ))}
              </ol>
              {!events.length && (
                <p>Không có hoạt động phù hợp trong tháng này.</p>
              )}
              <Pagination count={events.length} page={page} setPage={setPage} />
            </section>
          )}
          {tab === "reviews" && (
            <section className="portal-panel">
              <h2>Đánh giá từ khách hàng</h2>
              <div className="v2-driver-coaching">
                <h3>Ghi nhận từ AEROVA · {month}</h3>
                <p>Quản trị viên xem xét phản hồi của khách trước khi gửi lời khen hoặc góp ý.</p>
                {d.reviewActions?.map((action) => (
                  <article key={action.id} className="v2-review-card">
                    <b>{action.actionType === "PRAISE" ? "✦ Lời khen" : "↗ Góp ý cải thiện"}</b>
                    <p>{action.note}</p>
                    <small>{time(action.createdAt)} · Dựa trên {action.reviewCount} lượt đánh giá, trung bình {action.averageRating}/5</small>
                  </article>
                ))}
                {!d.reviewActions?.length && <small>Chưa có ghi nhận trong tháng này.</small>}
              </div>
              <div className="portal-filterbar">
                <label>
                  Lọc điểm tài xế
                  <select
                    aria-label="Lọc điểm tài xế"
                    value={rating}
                    onChange={(e) => {
                      setRating(e.target.value);
                      setPage(0);
                    }}
                  >
                    <option value="">Tất cả điểm</option>
                    {[5, 4, 3, 2, 1].map((n) => (
                      <option key={n} value={n}>
                        {n} sao
                      </option>
                    ))}
                  </select>
                </label>
              </div>
              <p>
                {reviews.length} đánh giá trong tháng {month}
              </p>
              {reviews.slice(page * 10, page * 10 + 10).map((r) => (
                <article className="v2-review-card" key={r.id}>
                  <div>
                    <b>{r.customerName}</b>
                    <small>
                      Cuốc #{r.transferId} · {r.airport} · {time(r.createdAt)}
                    </small>
                  </div>
                  <p className="v2-stars">
                    Tài xế {r.driverRating}/5 ★ · Chất lượng {r.qualityRating}/5
                    ★
                  </p>
                  <p>{r.comment || "Khách không để lại nhận xét."}</p>
                </article>
              ))}
              {!reviews.length && <p>Chưa có đánh giá phù hợp.</p>}
              <Pagination
                count={reviews.length}
                page={page}
                setPage={setPage}
              />
            </section>
          )}
        </>
      )}
    </>
  );
}
