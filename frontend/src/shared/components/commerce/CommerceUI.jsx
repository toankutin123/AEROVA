import { Notice, Loading } from "../../layouts/PortalLayout.jsx";
import "../../styles/commerce.css";
export function State({ state }) {
  return state.error ? (
    <div className="portal-panel">
      <Notice error={state.error} />
      <button className="portal-button" onClick={state.reload}>
        Thử lại
      </button>
    </div>
  ) : (
    <Loading />
  );
}
export function Table({ headers, children }) {
  return (
    <div className="portal-table-wrap">
      <table>
        <thead>
          <tr>
            {headers.map((h) => (
              <th key={h}>{h}</th>
            ))}
          </tr>
        </thead>
        <tbody>{children}</tbody>
      </table>
    </div>
  );
}
export function Pager({ count, page, setPage, size = 12 }) {
  return (
    count > size && (
      <div className="portal-actions commerce-pager">
        <button
          className="portal-button portal-button-light"
          disabled={page === 0}
          onClick={() => setPage(page - 1)}
        >
          ← Trước
        </button>
        <span>
          Trang {page + 1} / {Math.ceil(count / size)} · {count} dòng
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
