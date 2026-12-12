import { useEffect, useRef, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import { api } from "../services/auth.js";
export default function AccountMenu() {
  const { user, checking, logout, driverAccess } = useAuth();
  const [count, setCount] = useState(0),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const menu = useRef(null),
    navigate = useNavigate(),
    location = useLocation();
  useEffect(() => {
    if (menu.current) menu.current.open = false;
    if (!user) {
      setCount(0);
      return;
    }
    let live = true;
    async function refresh() {
      try {
        const value = await api("/notifications/unread");
        if (live) setCount(value.count);
      } catch {
        /* The session boundary handles expired sessions. */
      }
    }
    refresh();
    const timer = setInterval(() => {
      if (!document.hidden) refresh();
    }, 15000);
    window.addEventListener("notifications-change", refresh);
    const close = (e) => {
      if (menu.current && !menu.current.contains(e.target))
        menu.current.open = false;
    };
    const escape = (e) => {
      if (e.key === "Escape" && menu.current?.open) {
        menu.current.open = false;
        menu.current.querySelector("summary")?.focus();
      }
    };
    document.addEventListener("pointerdown", close);
    document.addEventListener("keydown", escape);
    return () => {
      live = false;
      clearInterval(timer);
      window.removeEventListener("notifications-change", refresh);
      document.removeEventListener("pointerdown", close);
      document.removeEventListener("keydown", escape);
    };
  }, [user?.id, location.pathname]);
  async function leave() {
    setBusy(true);
    setError("");
    try {
      await logout();
      navigate("/");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!user)
    return (
      <Link className="text-button" to="/login">
        {checking ? "Tài khoản" : "Đăng nhập"}
      </Link>
    );
  return (
    <div className="account-tools">
      <Link
        className="account-bell"
        to="/notifications"
        aria-label={`Thông báo, ${count} chưa đọc`}
      >
        <svg
          width="19"
          height="19"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.7"
          aria-hidden="true"
        >
          <path d="M18 8a6 6 0 0 0-12 0c0 7-3 7-3 9h18c0-2-3-2-3-9ZM10 21h4" />
        </svg>
        {count > 0 && <span>{count > 99 ? "99+" : count}</span>}
      </Link>
      <details ref={menu} className="account-menu">
        <summary>
          <span>{user.name.split(" ").filter(Boolean).at(-1)}</span>
          <span aria-hidden="true">⌄</span>
        </summary>
        <div className="account-menu-panel">
          <p>
            {user.name}
            <small>{user.email}</small>
          </p>
          <Link to="/account">Tài khoản của tôi</Link>
          <Link to="/preferences">Sở thích của tôi</Link>
          <Link to="/assistant">AEROVA AI ✧</Link>
          <Link to="/my-trips">Hành trình & chi tiêu</Link>
          <Link to="/holiday-orders">Đơn gói kỳ nghỉ của tôi</Link>
          <Link to="/transfers/new">
            Đặt xe sân bay <span>↗</span>
          </Link>
          <Link to="/transfers">Chuyến xe của tôi</Link>
          {driverAccess?.registered && <Link to="/driver/register">Hồ sơ tài xế</Link>}
          {driverAccess?.approved && <Link to="/driver/jobs">Khu vực tài xế</Link>}
          {driverAccess?.approved && <Link to="/driver/dashboard">Doanh thu tài xế</Link>}
          <Link to="/notifications">Thông báo {count > 0 && `(${count})`}</Link>
          {user.role === "ADMIN" && <Link to="/admin">Trang quản trị</Link>}
          <button onClick={leave} disabled={busy}>
            {busy ? "Đang đăng xuất…" : "Đăng xuất"}
          </button>
          {error && <p role="alert">{error}</p>}
        </div>
      </details>
    </div>
  );
}
