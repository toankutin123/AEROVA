import { useState } from "react";
import { Link } from "react-router-dom";
import { Notice } from "../../layouts/PortalLayout.jsx";
import { currency } from "../../data/holidays.js";
import "../../styles/commerce.css";
import { useCommerce } from "../../hooks/useCommerce.js";
import { State } from "../../components/commerce/CommerceUI.jsx";
import { statusName } from "../../data/commerce.js";
import { Table } from "../../components/commerce/CommerceUI.jsx";
import { cities } from "../../data/commerce.js";
import { dateTime } from "../../data/commerce.js";
import { Pager } from "../../components/commerce/CommerceUI.jsx";
import { PaymentBox } from "../payment/PaymentBox.jsx";
export function BookingHistory({ admin = false }) {
  const state = useCommerce(admin ? "/admin/bookings" : "/bookings"),
    [page, setPage] = useState(0),
    [status, setStatus] = useState(""),
    [q, setQ] = useState(""),
    [selected, setSelected] = useState(null),
    [success, setSuccess] = useState("");
  if (!state.data) return <State state={state} />;
  const rows = state.data.filter(
    (b) =>
      (!status || b.status === status) &&
      `${b.id} ${b.code} ${b.displayName} ${b.origin} ${b.destination}`
        .toLowerCase()
        .includes(q.toLowerCase()),
  );
  return (
    <>
      <Notice error={state.error} success={success} />
      <section className="portal-panel">
        <div className="portal-section-title">
          <h2>{admin ? "Đơn vé máy bay" : "Vé bay của tôi"}</h2>
          <Link className="portal-button" to="/flights">
            Tìm chuyến bay ↗
          </Link>
        </div>
        <div className="portal-filterbar">
          <label>
            Tìm mã đơn / chuyến bay
            <input
              value={q}
              onChange={(e) => {
                setQ(e.target.value);
                setPage(0);
              }}
            />
          </label>
          <label>
            Trạng thái
            <select
              value={status}
              onChange={(e) => {
                setStatus(e.target.value);
                setPage(0);
              }}
            >
              <option value="">Tất cả</option>
              {["PENDING_PAYMENT", "CONFIRMED", "CANCELLED"].map((s) => (
                <option key={s} value={s}>
                  {statusName[s]}
                </option>
              ))}
            </select>
          </label>
        </div>
        <Table
          headers={[
            "Đơn vé / hành khách",
            "Hành trình",
            "Khởi hành",
            "Tổng tiền",
            "Trạng thái",
          ]}
        >
          {rows.slice(page * 12, page * 12 + 12).map((b) => (
            <tr key={b.id}>
              <td>
                <strong>
                  #{b.id} · {b.code}
                </strong>
                <small>
                  {admin ? b.displayName : ""} · {b.passengers} khách
                </small>
              </td>
              <td>
                {cities[b.origin]} → {cities[b.destination]}
              </td>
              <td>{dateTime(b.departure)}</td>
              <td>
                {currency(b.total)}
                {b.reference && (
                  <small className="commerce-reference">{b.reference}</small>
                )}
              </td>
              <td>
                <span className="portal-chip">{statusName[b.status]}</span>
                {!admin && b.status === "PENDING_PAYMENT" && (
                  <button
                    className="portal-text-button"
                    onClick={() => setSelected(b)}
                  >
                    Thanh toán
                  </button>
                )}
              </td>
            </tr>
          ))}
        </Table>
        {!rows.length && (
          <p className="portal-empty">Chưa có đơn vé phù hợp.</p>
        )}
        <Pager count={rows.length} page={page} setPage={setPage} />
        <p className="portal-caption">
          Đơn và giao dịch trong môi trường mô phỏng; không phải vé do hãng hàng
          không phát hành.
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
              state.reload();
              setSuccess(
                "Thanh toán mô phỏng thành công. Đơn vé đã được xác nhận.",
              );
            }}
          />
          <button
            className="portal-text-button"
            onClick={() => setSelected(null)}
          >
            Đóng
          </button>
        </section>
      )}
      {!admin && (
        <p>
          <Link to="/transfers">
            Xem chuyến xe, thanh toán và đánh giá tài xế →
          </Link>
        </p>
      )}
    </>
  );
}
