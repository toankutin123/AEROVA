import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { api } from "../../services/auth.js";
import PortalLayout, { Notice, Loading } from "../../layouts/PortalLayout.jsx";
import { useAuth } from "../../context/AuthContext.jsx";
import { useCommerce } from "../../hooks/useCommerce.js";
import { vnDay } from "../../data/commerce.js";
const categories = {
  FLIGHT: "Chuyến bay",
  TRANSFER: "Chuyến xe",
  PAYMENT: "Thanh toán",
  REVIEW: "Đánh giá",
  DRIVER: "Tài xế",
  SYSTEM: "Hệ thống",
};
export default function DailyNotifications() {
  const { user } = useAuth();
  const [day, setDay] = useState(vnDay()),
    [category, setCategory] = useState(""),
    [unread, setUnread] = useState(false),
    [error, setError] = useState(""),
    [busy, setBusy] = useState(false),
    [page, setPage] = useState(0);
  const lastToday = useRef(vnDay());
  const state = useCommerce(
    `/notifications?date=${day}&category=${category}&unread=${unread}`,
    15000,
  );
  useEffect(() => {
    const t = setInterval(() => {
      const now = vnDay();
      if (now !== lastToday.current) {
        const old = lastToday.current;
        setDay((d) => (d === old ? now : d));
        lastToday.current = now;
      }
    }, 30000);
    return () => clearInterval(t);
  }, []);
  async function read(ids) {
    setBusy(true);
    setError("");
    try {
      for (const id of ids) await api(`/notifications/${id}/read`, "PUT");
      state.reload();
      window.dispatchEvent(new Event("notifications-change"));
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  const rows = state.data || [];
  return (
    <PortalLayout
      admin={user.role === "ADMIN"}
      title="Tin mới trên hành trình."
      eyebrow="THÔNG BÁO THEO NGÀY"
    >
      <Notice error={error || state.error} />
      <section className="portal-panel portal-form">
        <div className="portal-filterbar">
          <label>
            Ngày thông báo
            <input
              type="date"
              value={day}
              onChange={(e) => {
                setDay(e.target.value);
                setPage(0);
              }}
            />
          </label>
          <label>
            Phân loại
            <select
              aria-label="Phân loại"
              value={category}
              onChange={(e) => {
                setCategory(e.target.value);
                setPage(0);
              }}
            >
              <option value="">Tất cả loại</option>
              {Object.entries(categories).map(([v, l]) => (
                <option key={v} value={v}>
                  {l}
                </option>
              ))}
            </select>
          </label>
          <label>
            Trạng thái
            <select
              aria-label="Trạng thái thông báo"
              value={String(unread)}
              onChange={(e) => {
                setUnread(e.target.value === "true");
                setPage(0);
              }}
            >
              <option value="false">Tất cả</option>
              <option value="true">Chưa đọc</option>
            </select>
          </label>
          <button
            className="portal-button portal-button-light"
            onClick={() => {
              setDay(vnDay());
              setPage(0);
            }}
          >
            Hôm nay
          </button>
        </div>
        <p className="portal-caption">
          Giờ Việt Nam · Cập nhật mỗi 15 giây khi đang mở trang · Xóa ngày để
          xem toàn bộ lịch sử.
        </p>
        <button
          disabled={busy || !rows.some((n) => !n.read)}
          className="portal-text-button"
          onClick={() => read(rows.filter((n) => !n.read).map((n) => n.id))}
        >
          Đánh dấu đã đọc các thông báo đang lọc
        </button>
      </section>
      {!state.data && !state.error ? (
        <Loading />
      ) : !rows.length ? (
        <div className="portal-panel">Không có thông báo phù hợp bộ lọc.</div>
      ) : (
        <>
          <p>
            {rows.length} thông báo · {rows.filter((n) => !n.read).length} chưa
            đọc
          </p>
          <div className="notification-list">
            {rows.slice(page * 20, page * 20 + 20).map((n) => (
              <article
                key={n.id}
                className={`portal-panel ${n.read ? "" : "unread"}`}
              >
                <span aria-label={n.read ? "Đã đọc" : "Chưa đọc"}>
                  {n.read ? "○" : "●"}
                </span>
                <div>
                  <span className="portal-chip">
                    {categories[n.category] || n.category}
                  </span>
                  <h2>{n.title}</h2>
                  <p>{n.message}</p>
                  <small>
                    {new Date(n.createdAt).toLocaleString("vi-VN", {
                      timeZone: "Asia/Ho_Chi_Minh",
                    })}
                  </small>
                  <div className="portal-actions">
                    {!n.read && (
                      <button
                        className="portal-text-button"
                        disabled={busy}
                        onClick={() => read([n.id])}
                      >
                        Đánh dấu đã đọc
                      </button>
                    )}
                    {n.link && <Link to={n.link}>Xem chi tiết ↗</Link>}
                  </div>
                </div>
              </article>
            ))}
          </div>
          {rows.length > 20 && (
            <div className="portal-actions">
              <button
                className="portal-button"
                disabled={page === 0}
                onClick={() => setPage(page - 1)}
              >
                ← Trước
              </button>
              <span>
                {page + 1}/{Math.ceil(rows.length / 20)}
              </span>
              <button
                className="portal-button"
                disabled={(page + 1) * 20 >= rows.length}
                onClick={() => setPage(page + 1)}
              >
                Tiếp →
              </button>
            </div>
          )}
        </>
      )}
    </PortalLayout>
  );
}
