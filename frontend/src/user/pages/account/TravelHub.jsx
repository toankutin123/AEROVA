import { useState } from "react";
import { Link } from "react-router-dom";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { Notice, Loading } from "../../../shared/layouts/PortalLayout.jsx";
import { currency } from "../../../shared/data/holidays.js";
import { cities, vnDay } from "../../../shared/data/commerce.js";
import { BookingV2List } from "../../../shared/features/booking/BookingList.jsx";
import FlightReviewForm from "../../components/flights/FlightReviewForm.jsx";
import HolidayReviewForm from "../../../shared/features/holidays/HolidayReviewForm.jsx";
import UpcomingJourney from "../../components/account/UpcomingJourney.jsx";
import "../../styles/travel-hub.css";
import "../../styles/holiday-orders.css";

const dateTime = (value) => new Date(value).toLocaleString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", dateStyle: "medium", timeStyle: "short" });
const date = (value) => new Date(`${value}T12:00:00+07:00`).toLocaleDateString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh" });
const place = (code) => cities[code] || code;

function TravelCard({ row, kind, onReviewed }) {
  const [open, setOpen] = useState(false);
  const flight = kind === "flight";
  const upcoming = row.status === "CONFIRMED" && row.paymentStatus === "SUCCEEDED" && !row.completed &&
    (flight ? new Date(row.departure) > new Date() : row.departureDate >= vnDay());
  const state = row.completed ? "Đã trải nghiệm" : upcoming ? "Sắp khởi hành" :
    row.status === "REFUNDED" || row.refundedAt || Number(row.refundedAmount) > 0 ? "Đã hoàn tiền" :
      row.status === "CONFIRMED" ? "Đang thực hiện" : "Chưa hoàn tất";
  const amount = Number(row.paidAmount || 0) - (flight ? Number(row.refundedAmount || 0) : row.refundedAt ? Number(row.paidAmount || 0) : 0);
  return <article className="travel-card">
    {!flight && <Link className="travel-card-image" to={`/holiday-orders/${row.id}`} aria-label={`Xem chi tiết gói kỳ nghỉ ${row.city || row.title}`}><img src={row.image || "/holidays/danang.jpg"} alt={`Khung cảnh ${row.city || row.title}`} loading="lazy" onError={(e) => { e.currentTarget.onerror = null; e.currentTarget.src = "/holidays/danang.jpg"; }} /><span>{row.city}</span></Link>}
    <div className="travel-card-top"><span className="travel-type">{flight ? "✈ VÉ MÁY BAY" : "✦ GÓI KỲ NGHỈ"}</span><span className={`travel-state ${row.completed ? "is-done" : ""}`}>{state}</span></div>
    <h3>{place(row.origin)} <span aria-hidden="true">→</span> {place(row.destination)}</h3>
    {!flight && <p className="travel-card-title">{row.title} · {row.travelers} khách · {row.nights} đêm</p>}
    <p>{flight ? `${row.code} · ${dateTime(row.departure)}` : `${date(row.departureDate)} – ${date(row.returnDate)}`}</p>
    <div className="travel-card-bottom"><div><small>{flight ? row.pnr || `Vé #${row.id}` : `Gói kỳ nghỉ #${row.id}`} · Giá đặt {currency(row.total)}</small><small>Đã chi sau hoàn</small><strong>{currency(Math.max(0, amount))}</strong></div>
      {flight && row.orderId ? <Link to={`/my-trips/${row.orderId}`}>Xem vé →</Link> : !flight ? <Link to={`/holiday-orders/${row.id}`}>Chi tiết gói kỳ nghỉ →</Link> : null}
    </div>
    {row.completed && (row.reviewRating != null ? <p className="travel-reviewed">★ {row.reviewRating}/5 · Bạn đã đánh giá hành trình này</p> : <button className="travel-review-toggle" type="button" aria-expanded={open} onClick={() => setOpen(!open)}>{open ? "Thu gọn đánh giá ↑" : `Đánh giá ${flight ? "chuyến bay" : "combo"} này ↗`}</button>)}
    {open && row.completed && row.reviewRating == null && (flight ? <FlightReviewForm leg={{ id: row.id }} onSaved={onReviewed} /> : <HolidayReviewForm orderId={row.id} onSaved={onReviewed} />)}
  </article>;
}

export default function TravelHub() {
  const state = useCommerce("/account/journeys", 15000);
  const [tab, setTab] = useState("overview");
  const [filter, setFilter] = useState("all");
  const d = state.data;
  const matches = (row, kind) => {
    if (filter === "all") return true;
    if (filter === "completed") return row.completed;
    const upcoming = row.status === "CONFIRMED" && row.paymentStatus === "SUCCEEDED" && !row.completed &&
      (kind === "flight" ? new Date(row.departure) > new Date() : row.departureDate >= vnDay());
    return filter === "upcoming" ? upcoming : !row.completed && !upcoming;
  };
  if (!d) return <><Notice error={state.error} />{state.error ? <button className="portal-button" onClick={state.reload}>Thử lại</button> : <Loading />}</>;
  const max = Math.max(1, ...d.monthly.map((x) => Number(x.flights)));
  return <div className="travel-hub">
    <div className="travel-hero"><div><p className="portal-eyebrow">AEROVA / HÀNH TRÌNH CỦA TÔI</p><h2>Hành trình của bạn, trong một nơi.</h2><p>Xem lại những nơi đã đến, khoản đã chi và chia sẻ cảm nhận sau chuyến đi.</p></div><span>✈</span></div>
    <div className="travel-metrics" aria-label="Chi tiêu và hành trình"><article><small>Tổng đã chi sau hoàn</small><strong>{currency(d.summary.totalSpend)}</strong><span>Thanh toán mô phỏng · vé bay và gói kỳ nghỉ</span></article><article><small>Vé máy bay</small><strong>{currency(d.summary.flightSpend)}</strong><span>{d.summary.completedFlights} chặng đã bay</span></article><article><small>Gói kỳ nghỉ</small><strong>{currency(d.summary.holidaySpend)}</strong><span>{d.summary.completedHolidays} kỳ nghỉ đã kết thúc</span></article><article><small>Chờ bạn đánh giá</small><strong>{d.summary.reviewableFlights + d.summary.reviewableHolidays}</strong><span>Chuyến bay và gói kỳ nghỉ đã đi</span></article></div>
    <nav className="travel-tabs" aria-label="Lịch sử tài khoản">{[["overview","Tổng quan"],["flights","Lịch sử chuyến bay"],["holidays","Lịch sử gói kỳ nghỉ"],["manage","Quản lý đặt vé"]].map(([key,label]) => <button key={key} type="button" className={tab === key ? "active" : ""} aria-current={tab === key ? "page" : undefined} onClick={() => setTab(key)}>{label}</button>)}</nav>
    <Notice error={state.error} />
    {tab === "overview" && <><UpcomingJourney flights={d.flights} holidays={d.holidays} /><div className="travel-insights"><section className="portal-panel"><p className="portal-eyebrow">ĐIỂM ĐẾN QUEN THUỘC</p><h3>Tuyến bạn thường bay</h3><p>Đếm các chặng đã bay và đã thanh toán của riêng bạn.</p>{d.routes.length ? <ol className="travel-routes">{d.routes.map((route) => <li key={`${route.origin}-${route.destination}`}><span>{place(route.origin)} <b>→</b> {place(route.destination)}</span><strong>{route.flights} chuyến</strong></li>)}</ol> : <p>Chưa có chuyến bay đã hoàn thành. Khám phá một hành trình mới nhé.</p>}</section><section className="portal-panel"><p className="portal-eyebrow">6 THÁNG GẦN ĐÂY</p><h3>Nhịp những chuyến bay</h3><p>Số chặng đã bay theo tháng khởi hành.</p><div className="travel-chart" role="img" aria-label="Số chuyến bay đã hoàn thành trong sáu tháng gần đây">{d.monthly.map((item) => <div key={item.month} title={`${item.month}: ${item.flights} chuyến`}><strong>{item.flights}</strong><i style={{ height: `${Math.max(5, Number(item.flights) / max * 110)}px` }} /><small>{item.month.slice(5)}</small></div>)}</div></section></div><div className="travel-actions"><Link to="/flights">Tìm vé máy bay ↗</Link><Link to="/holidays">Khám phá gói kỳ nghỉ ↗</Link><button type="button" onClick={() => { setFilter("completed"); setTab("flights"); }}>Đánh giá chuyến đã bay →</button></div></>}
    {(tab === "flights" || tab === "holidays") && <><div className="travel-list-head"><div><h3>{tab === "flights" ? "Vé máy bay của tôi" : "Gói kỳ nghỉ của tôi"}</h3><p>Mỗi hành trình giữ nguyên trạng thái, số tiền thực chi và liên kết tới chi tiết.</p></div><label>Hiển thị<select value={filter} onChange={(e) => setFilter(e.target.value)}><option value="all">Tất cả</option><option value="completed">Đã trải nghiệm</option><option value="upcoming">Sắp tới</option><option value="other">Khác / chưa hoàn tất</option></select></label></div><div className="travel-card-grid">{(tab === "flights" ? d.flights : d.holidays).filter((r) => matches(r, tab === "flights" ? "flight" : "holiday")).map((r) => <TravelCard key={r.id} row={r} kind={tab === "flights" ? "flight" : "holiday"} onReviewed={state.reload} />)}</div>{!(tab === "flights" ? d.flights : d.holidays).some((r) => matches(r, tab === "flights" ? "flight" : "holiday")) && <div className="portal-panel travel-empty"><h3>Chưa có hành trình trong mục này.</h3><Link to={tab === "flights" ? "/flights" : "/holidays"}>Khám phá ngay →</Link></div>}</>}
    {tab === "manage" && <BookingV2List />}
    <p className="portal-caption">Số tiền hiển thị là thanh toán mô phỏng thành công trừ khoản đã hoàn; không bao gồm đơn chưa thanh toán hay chi phí chuyến xe.</p>
  </div>;
}
