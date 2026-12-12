import Icon from "../Icon.jsx";
import { cities } from "../../data/commerce.js";

/** Đường bay trang trí hiển thị đúng điểm đi/đến; không mô phỏng vị trí chuyến bay thật. */
export default function RouteRibbon({ origin, destination, compact = false }) {
  return <div className={`cinema-route ${compact ? "is-compact" : ""}`} aria-label={`${cities[origin] || origin} đến ${cities[destination] || destination}`}>
    <div><small>ĐIỂM ĐI</small><strong key={origin}>{origin}</strong><span>{cities[origin] || origin}</span></div>
    <div className="cinema-route-track" aria-hidden="true"><i /><span><Icon name="plane" size={20} /></span><i /></div>
    <div><small>ĐIỂM ĐẾN</small><strong key={destination}>{destination}</strong><span>{cities[destination] || destination}</span></div>
  </div>;
}
