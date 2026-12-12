import { motion } from "framer-motion";
import { currency } from "../../../shared/data/holidays.js";
import { dateTime } from "../../../shared/data/commerce.js";
import { TRANSFER_REGIONS } from "../../../shared/data/transfers.js";
import { useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";
import TravelSticker from "../../../shared/components/illustrations/TravelSticker.jsx";
import AnimatedNumber from "../../../shared/components/cinema/AnimatedNumber.jsx";

/** Banner riêng cho đặt xe; các trang khác vẫn dùng banner PortalLayout hiện có. */
export function TransferHero({ airport, edit }) {
  return <header className="transfer-studio-hero">
    <div className="transfer-hero-glow" aria-hidden="true" /><div className="transfer-hero-lanes" aria-hidden="true" />
    <div className="transfer-hero-copy"><p className="portal-eyebrow">AEROVA / ĐỒNG HÀNH ĐẾN SÂN BAY</p><h1 id="page-heading" tabIndex={-1}>{edit ? "Chỉnh chuyến xe," : "Từ cửa nhà,"}<br /><em>{edit ? "khớp từng nhịp bay." : "đến cửa máy bay."}</em></h1><p>Vé của bạn dẫn đường. Chọn điểm đón, tìm chiếc xe vừa đủ.</p><span className="transfer-hero-chip"><i />{airport ? `Đưa đón tại ${TRANSFER_REGIONS[airport] || airport}` : "Chuyến đi bắt đầu từ đây"}</span></div>
    <div className="transfer-hero-art"><span className="transfer-hero-orbit" /><TravelSticker kind="car" vehicle="MPV" size={230} /><span className="transfer-hero-airport-tag">✈ <b>{airport || "AEROVA"}</b><small>ĐƯA ĐÓN SÂN BAY</small></span><TravelSticker kind="suitcase" size={88} className="transfer-hero-bag" /></div>
  </header>;
}

/** Hình tuyến cách điệu, chỉ minh họa khu vực đã chọn; không có dữ liệu GPS. */
function RouteSketch({ route, airport, direction }) {
  const enabled = useCinematicMotion();
  return <div className="transfer-route-sketch">
    <svg viewBox="0 0 360 205" fill="none" aria-hidden="true">
      <path d="M0 164Q75 125 144 157T360 138V205H0Z" fill="#c7dfcf"/><path d="M0 182Q140 148 360 163V205H0Z" fill="#b7d0c4"/>
      <g className="transfer-map-cloud"><path d="M209 34Q210 23 222 24Q235 6 251 23Q272 18 277 37Z" fill="#fff7e8" opacity=".9"/><path d="M31 54Q32 41 44 44Q54 30 69 43Q82 40 87 55Z" fill="#fff7e8" opacity=".7"/></g>
      <path d="M24 125V94L44 76 66 94V125Z" fill="#e3b28d"/><path d="M20 95 44 73 70 95" stroke="#fff4df" strokeWidth="7" strokeLinecap="round"/><path d="M37 125V107h15v18" fill="#536c70"/>
      <rect x="83" y="67" width="29" height="64" rx="4" fill="#79a9a0"/><path d="M90 79h15M90 92h15M90 105h15" stroke="#dff4e2" strokeWidth="5"/>
      <path d="M244 124V81H322V124Z" fill="#f1ddbf"/><path d="M237 80h92l-13-17h-64Z" fill="#317d82"/><path d="M262 89h18v27m11-27h18v27" stroke="#76abb2" strokeWidth="9"/><path d="M307 64V43l-17 9 17 6" stroke="#355c6e" strokeWidth="3" strokeLinejoin="round"/>
      <path d="M48 145C85 192 140 194 174 151S245 119 284 143" stroke="#91b5b6" strokeWidth="13" strokeLinecap="round"/><path d="M48 145C85 192 140 194 174 151S245 119 284 143" stroke="#f7f4db" strokeWidth="1.5" strokeDasharray="6 8"/>
      {route && <motion.path key={`${route.id}-${airport}-${direction}`} d="M48 145C85 192 140 194 174 151S245 119 284 143" stroke="#177c83" strokeWidth="3" strokeLinecap="round" initial={enabled ? { pathLength: 0 } : false} animate={{ pathLength: 1 }} transition={{ duration: enabled ? 1.3 : 0, ease: "easeInOut" }} />}
      <circle cx={direction === "TO_AIRPORT" ? 48 : 284} cy={direction === "TO_AIRPORT" ? 145 : 143} r="8" fill="#f7dfbd" stroke="#fff" strokeWidth="3"/><circle cx={direction === "TO_AIRPORT" ? 284 : 48} cy={direction === "TO_AIRPORT" ? 143 : 145} r="8" fill="#24898b" stroke="#fff" strokeWidth="3"/>
    </svg><span className="transfer-map-label transfer-map-city">{route?.name || "Điểm của bạn"}</span><span className="transfer-map-label transfer-map-airport">{airport || "Sân bay"}</span><small>Minh họa tuyến đưa đón</small>
  </div>;
}

/** Tóm tắt chỉ dùng vé, tuyến và báo giá API hiện tại; báo giá cũ không được dùng để xác nhận. */
export function TransferJourney({ form, ticket, region, preview, ready, step }) {
  const route = region?.routes.find(r => r.id === form.routeId);
  const type = form.vehicleType || (ready ? preview.recommendation.selectedVehicle : "SEDAN");
  const title = region?.name || "Hành trình của bạn";
  return <aside className="transfer-journey-preview" aria-label="Tóm tắt yêu cầu đưa đón">
    <div className="transfer-preview-heading"><div><small>ĐỒNG HÀNH CÙNG BẠN ĐẾN SÂN BAY</small><h2>{title}</h2></div><span>{String(step + 1).padStart(2, "0")} / 04</span></div>
    <RouteSketch route={route} airport={ticket?.[form.direction === "TO_AIRPORT" ? "origin" : "destination"]} direction={form.direction} />
    <div className="transfer-preview-points"><div><i /><p><small>ĐIỂM ĐÓN</small><strong>{form.direction === "TO_AIRPORT" ? form.address || "Chọn địa chỉ đón" : region?.airport || "Sân bay đến"}</strong></p></div><div><i /><p><small>ĐIỂM TRẢ</small><strong>{form.direction === "TO_AIRPORT" ? region?.airport || "Sân bay đi" : form.address || "Chọn địa chỉ điểm đến"}</strong></p></div></div>
    <div className="transfer-preview-car" key={type}><TravelSticker kind="car" vehicle={type} size={125}/><div><small>XE ĐỒNG HÀNH</small><h3>{ready ? preview.recommendation.selectedVehicle : "Chờ gợi ý xe"}</h3><p>{ticket ? `${ticket.passengers} khách` : "Theo số khách trên vé"}{route && ` · ${route.distanceKm} km`}</p></div></div>
    <dl><div><dt>Chuyến bay</dt><dd>{ticket ? `${ticket.code} · ${ticket.origin} → ${ticket.destination}` : "Chưa chọn vé"}</dd></div><div><dt>Giờ đón</dt><dd>{ready ? dateTime(preview.flightSnapshot.pickupAt) : route ? "Đang cập nhật…" : "Tính theo lịch bay"}</dd></div><div><dt>Hành lý</dt><dd>{form.largeLuggage} vali lớn · {form.smallLuggage} nhỏ</dd></div></dl>
    <div className="transfer-preview-price"><span>Tổng tiền dự kiến</span><strong>{ready ? <AnimatedNumber value={preview.fare.total} money /> : "Chọn đủ thông tin"}</strong><small>Giá chốt khi gửi yêu cầu. Thanh toán sau chuyến đi.</small></div>
  </aside>;
}

export function TransferSent({ trip, edit }) {
  return <section className="portal-panel transfer-studio-sent" role="status"><TravelSticker kind="suitcase" size={135}/><div><p className="portal-eyebrow">YÊU CẦU CỦA BẠN ĐÃ ĐƯỢC GỬI</p><h2>{edit ? "Yêu cầu xe đã được cập nhật." : "Đã gửi yêu cầu tìm tài xế."}</h2><p>Chuyến #{trip.id} · {trip.passengers} khách · {trip.pickupDate} {String(trip.pickupTime).slice(0,5)}</p><p>{trip.pickupAddress} → {trip.dropoffAddress}</p><strong>Giá đã chốt: {currency(trip.price)}</strong><p>Thông tin tài xế sẽ xuất hiện khi có người nhận chuyến.</p></div></section>;
}
