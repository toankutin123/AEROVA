import { useState, useRef } from "react";
import { Link, useNavigate } from "react-router-dom";
import { FlightImpacts } from "../flights/FlightImpacts.jsx";
import { api } from "../../services/auth.js";
import { Notice } from "../../layouts/PortalLayout.jsx";
import { BookingHistory } from "./BookingHistory.jsx";
import { useCommerce } from "../../hooks/useCommerce.js";
import { currency } from "../../data/holidays.js";
import "../../styles/booking-v2.css";
import { Load } from "./bookingHelpers.jsx";
import { bookingStatus } from "./bookingHelpers.jsx";
import { time } from "./bookingHelpers.jsx";
export function BookingV2List({ admin = false }) {
  const state = useCommerce(admin ? "/admin/v2/bookings" : "/v2/bookings"),
    [query, setQuery] = useState(""),
    [status, setStatus] = useState(""),
    [page, setPage] = useState(0);
  const navigate = useNavigate(),
    key = useRef(null),
    [demoBusy, setDemoBusy] = useState(false),
    [demoError, setDemoError] = useState("");
  async function createDemo() {
    if (demoBusy) return;
    setDemoBusy(true);
    setDemoError("");
    key.current ||= crypto.randomUUID();
    try {
      const o = await api("/admin/v2/bookings/demo", "POST", {
        requestKey: key.current,
      });
      key.current = null;
      navigate(`/admin/bookings/${o.id}`);
    } catch (e) {
      setDemoError(e.message);
    } finally {
      setDemoBusy(false);
    }
  }
  if (!state.data) return <Load state={state} />;
  const rows = state.data.filter(
    (o) =>
      (!status || o.status === status) &&
      `${o.pnr} ${o.contactName} ${(o.ticketNumbers || []).join(" ")}`
        .toLowerCase()
        .includes(query.toLowerCase()),
  );
  return (
    <>
      {!admin && <FlightImpacts onChange={state.reload} />}
      <Notice error={demoError || state.error} />
      <section className="portal-panel">
        <div className="portal-section-title">
          <h2>Quản lý đặt vé máy bay</h2>
          {admin && (
            <button
              className="portal-button portal-button-light"
              disabled={demoBusy}
              onClick={createDemo}
            >
              {demoBusy ? "Đang tạo vé…" : "Tạo 1 vé mô phỏng ngẫu nhiên"}
            </button>
          )}
          <Link className="portal-button" to="/flights">
            Đặt chuyến bay +
          </Link>
        </div>
        <div className="portal-filterbar">
          {admin && (
            <p className="portal-caption">
              Nút mô phỏng tạo một vé đã thanh toán mô phỏng cho tài khoản quản trị viên
              hiện tại, chọn ngẫu nhiên chuyến còn ghế. Có ghi nhận doanh thu
              mô phỏng.
            </p>
          )}
          <label>
            Tìm PNR / mã vé / tên
            <input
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
              aria-label="Trạng thái đặt chỗ"
              value={status}
              onChange={(e) => {
                setStatus(e.target.value);
                setPage(0);
              }}
            >
              <option value="">Tất cả</option>
              {Object.entries(bookingStatus).map(([v, l]) => (
                <option value={v} key={v}>
                  {l}
                </option>
              ))}
            </select>
          </label>
        </div>
        <div className="portal-table-wrap">
          <table>
            <thead>
              <tr>
                {[
                  "Mã đặt chỗ",
                  "Người liên hệ",
                  "Hành trình",
                  "Tổng tiền",
                  "Trạng thái",
                  "",
                ].map((s, i) => (
                  <th key={i}>{s}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {rows.slice(page * 10, page * 10 + 10).map((o) => (
                <tr key={o.id}>
                  <td>
                    <strong>{o.pnr}</strong>
                    <small>{time(o.createdAt)}</small>
                    {(o.ticketNumbers || []).map((number) => (
                      <small className="v2-ticket-number" key={number}>
                        {number}
                      </small>
                    ))}
                  </td>
                  <td>{o.contactName}</td>
                  <td>{o.legCount === 2 ? "Khứ hồi" : "Một chiều"}</td>
                  <td>{currency(o.total)}</td>
                  <td>{bookingStatus[o.status]}</td>
                  <td>
                    <Link
                      to={`${admin ? "/admin/bookings" : "/my-trips"}/${o.id}`}
                    >
                      Chi tiết →
                    </Link>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {!rows.length && <p>Chưa có đơn phù hợp.</p>}
        {rows.length > 10 && (
          <div className="portal-actions">
            <button
              className="portal-button"
              disabled={page === 0}
              onClick={() => setPage(page - 1)}
            >
              ← Trước
            </button>
            <span>
              {page + 1}/{Math.ceil(rows.length / 10)}
            </span>
            <button
              className="portal-button"
              disabled={(page + 1) * 10 >= rows.length}
              onClick={() => setPage(page + 1)}
            >
              Tiếp →
            </button>
          </div>
        )}
      </section>
      <details className="portal-panel">
        <summary>Đơn vé phiên bản cũ</summary>
        <BookingHistory admin={admin} />
      </details>
    </>
  );
}
