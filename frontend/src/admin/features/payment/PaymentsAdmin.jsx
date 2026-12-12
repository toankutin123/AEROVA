import { Link } from "react-router-dom";
import { useState } from "react";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { currency } from "../../../shared/data/holidays.js";
import "../../../shared/styles/commerce.css";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { State } from "../../../shared/components/commerce/CommerceUI.jsx";
import { Table } from "../../../shared/components/commerce/CommerceUI.jsx";
import { methods } from "../../../shared/data/commerce.js";
import { dateTime } from "../../../shared/data/commerce.js";
import { Pager } from "../../../shared/components/commerce/CommerceUI.jsx";
export function PaymentsAdmin() {
  const state = useCommerce("/admin/payments"),
    [page, setPage] = useState(0),
    [day, setDay] = useState("");
  if (!state.data) return <State state={state} />;
  const rows = state.data.filter(
    (p) =>
      !day ||
      new Date(p.paidAt).toLocaleDateString("en-CA", {
        timeZone: "Asia/Ho_Chi_Minh",
      }) === day,
  );
  return (
    <section className="portal-panel portal-form">
      <h2>Giao dịch đã thanh toán</h2>
      <Notice error={state.error} />
      <label>
        Ngày thanh toán
        <input
          type="date"
          value={day}
          onChange={(e) => {
            setDay(e.target.value);
            setPage(0);
          }}
        />
      </label>
      <p>
        {rows.length} giao dịch · Đã thu{" "}
        {currency(rows.reduce((s, p) => s + p.amount, 0))} · Đã hoàn cho các
        giao dịch này{" "}
        {currency(rows.reduce((s, p) => s + (p.refundedAmount || 0), 0))} · Tiền
        mô phỏng
      </p>
      <p className="portal-caption">Bộ lọc này theo ngày thu tiền; số tiền hoàn của các giao dịch có thể thuộc ngày khác. Dashboard trừ tiền hoàn theo ngày hoàn thực tế.</p>
      <Table
        headers={[
          "Mã / khách hàng",
          "Dịch vụ",
          "Số tiền / hoàn",
          "Phương thức",
          "Thời gian",
        ]}
      >
        {rows.slice(page * 12, page * 12 + 12).map((p) => (
          <tr key={p.id}>
            <td>
              <strong>{p.displayName}</strong>
              <small className="commerce-reference">{p.reference}</small>
            </td>
            <td>
              {p.orderId ? <Link to={`/admin/bookings/${p.orderId}`}>Đơn vé #{p.orderId} · Chặng #{p.bookingId}</Link> : p.holidayOrderId
                ? `Gói kỳ nghỉ #${p.holidayOrderId}`
                : p.bookingId
                  ? `Vé #${p.bookingId}`
                  : `Xe #${p.transferId}`}
            </td>
            <td>
              {currency(p.amount)}
              {p.refundedAmount > 0 && (
                <small>Đã hoàn {currency(p.refundedAmount)} · {dateTime(p.refundedAt)}</small>
              )}
            </td>
            <td>{methods[p.method]}</td>
            <td>{dateTime(p.paidAt)}</td>
          </tr>
        ))}
      </Table>
      {!rows.length && <p>Không có giao dịch trong ngày đã chọn.</p>}
      <Pager count={rows.length} page={page} setPage={setPage} />
    </section>
  );
}
