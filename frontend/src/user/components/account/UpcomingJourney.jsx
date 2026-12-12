import { Link } from "react-router-dom";
import Icon from "../../../shared/components/Icon.jsx";
import { cities, vnDay } from "../../../shared/data/commerce.js";
import DepartureBoard from "./DepartureBoard.jsx";

const photos = {
  HAN: "/holidays/hanoi.svg", SGN: "/holidays/saigon.svg",
  DAD: "/holidays/danang-beach.jpg", PQC: "/holidays/phuquoc-beach.jpg", DLI: "/holidays/dalat.jpg",
};
const place = (code) => cities[code] || code;

/** Hành trình gần nhất từ vé/combo đã thanh toán của tài khoản đang đăng nhập. */
export default function UpcomingJourney({ flights, holidays }) {
  // Không lấy đơn chưa thanh toán, đã hủy hay hoàn thành làm hành trình sắp tới.
  const paid = (row) => row.status === "CONFIRMED" && row.paymentStatus === "SUCCEEDED" && !row.completed;
  const journeys = [
    ...flights.filter((row) => paid(row) && row.orderId && new Date(row.departure) > new Date())
      .map((row) => ({ ...row, kind: "flight", startsAt: new Date(row.departure).getTime() })),
    ...holidays.filter((row) => paid(row) && row.departureDate >= vnDay())
      .map((row) => ({ ...row, kind: "holiday", startsAt: new Date(`${row.departureDate}T00:00:00+07:00`).getTime() })),
  ].sort((a, b) => a.startsAt - b.startsAt);
  const next = journeys[0];
  const image = next?.image || photos[next?.destination] || "/holidays/phuquoc-beach.jpg";
  // Đếm theo ngày Việt Nam để không sai mốc ngày khi trình duyệt ở múi giờ khác.
  const startDay = next && (next.kind === "holiday" ? next.departureDate : new Date(next.departure).toLocaleDateString("en-CA", { timeZone: "Asia/Ho_Chi_Minh" }));
  const days = startDay ? Math.round((new Date(`${startDay}T00:00:00+07:00`) - new Date(`${vnDay()}T00:00:00+07:00`)) / 86400000) : 0;
  const departure = next && new Date(next.kind === "flight" ? next.departure : `${next.departureDate}T12:00:00+07:00`).toLocaleString("vi-VN", {
    timeZone: "Asia/Ho_Chi_Minh", dateStyle: "medium", ...(next.kind === "flight" ? { timeStyle: "short" } : {}),
  });
  const target = next ? next.kind === "flight" ? `/my-trips/${next.orderId}` : `/holiday-orders/${next.id}` : "/flights";
  return <article className="studio-upcoming">
    <div className="studio-upcoming-photo">
      <img src={image} alt="" loading="lazy" onError={(event) => { event.currentTarget.onerror = null; event.currentTarget.src = "/holidays/phuquoc-beach.jpg"; }} />
      <span>AEROVA / HÀNH TRÌNH TIẾP THEO</span>
    </div>
    <div className="studio-upcoming-body">
      <div className="studio-upcoming-top">
        <p className="portal-eyebrow">{next ? "HÀNH TRÌNH SẮP TỚI" : "MỘT ĐIỂM ĐẾN MỚI ĐANG ĐỢI"}</p>
        {next && <span>{days === 0 ? "Khởi hành hôm nay" : `Còn ${days} ngày`}</span>}
      </div>
      <h3>{next ? `${place(next.origin)} → ${place(next.destination)}` : "Bạn muốn đi đâu tiếp theo?"}</h3>
      <p>{next ? next.kind === "flight" ? `${next.code} · ${departure} · ${next.pnr || "Vé đã xác nhận"}` : `${next.title} · ${departure} · ${next.travelers} khách` : "Chọn một chuyến bay, tìm một kỳ nghỉ. Vé, gói kỳ nghỉ và những kỷ niệm sẽ cùng hiện ở đây."}</p>
      {next?.kind === "flight" && <div className="cinema-departure-meta"><small>CHUYẾN SẮP KHỞI HÀNH</small><DepartureBoard value={`${next.code}  ${next.origin} → ${next.destination}`} /></div>}
      <div className="studio-upcoming-actions">
        <Link className="portal-button" to={target}><Icon name={next ? "ticket" : "plane"} size={17} /> {next ? next.kind === "flight" ? "Mở vé của tôi" : "Xem gói kỳ nghỉ của tôi" : "Tìm chuyến bay"} →</Link>
        <Link to={next ? "/transfers/new" : "/holidays"}>{next ? "Đặt xe ra sân bay ↗" : "Khám phá kỳ nghỉ ↗"}</Link>
      </div>
    </div>
  </article>;
}
