import { useEffect, useRef, useState } from "react";
import { Link, NavLink, useNavigate, useLocation } from "react-router-dom";
import { useAuth } from "../context/AuthContext.jsx";
import AccountMenu from "../components/AccountMenu.jsx";
import Icon from "../components/Icon.jsx";
import { CinemaToggle } from "../context/CinematicContext.jsx";
export default function PortalLayout({
  admin = false,
  title,
  eyebrow,
  hero,
  children,
}) {
  const { user, logout, driverAccess } = useAuth();
  const navigate = useNavigate();
  const { pathname } = useLocation();
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [menuOpen, setMenuOpen] = useState(false);
  const sidebar = useRef(null), menuButton = useRef(null);
  useEffect(() => setMenuOpen(false), [pathname]);
  // Đóng ngăn kéo khi chuyển sang màn hình lớn để nội dung không còn bị inert.
  useEffect(() => {
    const desktop = window.matchMedia("(min-width: 1025px)");
    const resize = (event) => { if (event.matches) setMenuOpen(false); };
    desktop.addEventListener("change", resize);
    return () => desktop.removeEventListener("change", resize);
  }, []);
  // Menu điện thoại giữ focus trong bảng điều hướng và đóng bằng Escape.
  useEffect(() => {
    if (!menuOpen) return;
    const frame = requestAnimationFrame(() => sidebar.current?.querySelector("button, a")?.focus());
    const keyboard = (event) => {
      if (event.key === "Escape") { setMenuOpen(false); menuButton.current?.focus(); }
      if (event.key !== "Tab") return;
      const items = [...(sidebar.current?.querySelectorAll("a[href], button:not([disabled])") || [])];
      if (!items.length) return;
      if (event.shiftKey && document.activeElement === items[0]) { event.preventDefault(); items.at(-1).focus(); }
      else if (!event.shiftKey && document.activeElement === items.at(-1)) { event.preventDefault(); items[0].focus(); }
    };
    document.addEventListener("keydown", keyboard);
    return () => { cancelAnimationFrame(frame); document.removeEventListener("keydown", keyboard); };
  }, [menuOpen]);
  const groups = admin
    ? [
        ["TỔNG QUAN", [["/admin", "dashboard", "Bảng điều hành"], ["/admin/assistant", "sparkle", "Trợ lý AI quản trị"], ["/admin/payments", "wallet", "Thanh toán"], ["/admin/vouchers", "gift", "Phát mã giảm giá"]]],
        ["ĐIỀU HÀNH HÀNH TRÌNH", [["/admin/bookings", "ticket", "Vé máy bay"], ["/admin/flights", "plane", "Quản lý chuyến bay"], ["/admin/flight-impacts", "route", "Vé bị ảnh hưởng"], ["/admin/holiday-orders", "calendar", "Đơn gói kỳ nghỉ"], ["/admin/transfers", "car", "Chuyến đưa đón"]]],
        ["KHÁCH HÀNG & DỊCH VỤ", [["/admin/users", "user", "Người dùng"], ["/admin/holidays", "sparkle", "Gói kỳ nghỉ"], ["/admin/drivers", "shield", "Hồ sơ tài xế"], ["/admin/reviews", "heart", "Đánh giá chuyến đi"], ["/notifications", "bell", "Thông báo"]]],
      ]
    : [
        ["HÀNH TRÌNH CỦA BẠN", [["/my-trips", "route", "Chuyến đi của tôi"], ["/holiday-orders", "sparkle", "Gói kỳ nghỉ của tôi"], ["/transfers", "car", "Chuyến xe của tôi"], ["/saved", "heart", "Kỳ nghỉ đã lưu"]]],
        ["BẮT ĐẦU KHÁM PHÁ", [["/flights", "plane", "Đặt vé máy bay"], ["/transfers/new", "car", "Đặt xe sân bay"], ["/assistant", "sparkle", "Trợ lý AEROVA AI"]]],
        ["TÀI KHOẢN", [["/account", "user", "Hồ sơ của tôi"], ["/preferences", "heart", "Sở thích của tôi"], ["/notifications", "bell", "Thông báo"], ["/account/password", "shield", "Đổi mật khẩu"]]],
        ...(driverAccess?.registered ? [["KHÔNG GIAN TÀI XẾ", [["/driver/register", "shield", "Hồ sơ tài xế"], ...(driverAccess?.approved ? [["/driver/jobs", "car", "Nhận chuyến"], ["/driver/dashboard", "chart", "Doanh thu & đánh giá"]] : [])]]] : []),
      ];
  async function leave() {
    setBusy(true);
    try {
      await logout();
      navigate("/", {
        replace: true,
      });
    } catch (e) {
      setError(e.message);
      setBusy(false);
    }
  }
  return (
    <div className={`portal-layout ${admin ? "portal-admin" : "portal-member"} ${menuOpen ? "studio-menu-open" : ""}`}>
      {menuOpen && <button className="studio-menu-scrim" aria-label="Đóng điều hướng" onClick={() => { setMenuOpen(false); menuButton.current?.focus(); }} />}
      <aside ref={sidebar} id="studio-sidebar" className="portal-sidebar" role={menuOpen ? "dialog" : undefined} aria-modal={menuOpen ? true : undefined} aria-label={admin ? "Điều hướng quản trị" : "Điều hướng tài khoản"}>
        <button className="studio-menu-close" aria-label="Đóng điều hướng" onClick={() => { setMenuOpen(false); menuButton.current?.focus(); }}><Icon name="close" /></button>
        <Link className="portal-brand" to="/">
          <span className="studio-brand-mark"><Icon name="plane" size={25} /></span>
          <span>
            AEROVA<small>{admin ? "TRUNG TÂM QUẢN TRỊ" : "KHÔNG GIAN THÀNH VIÊN"}</small>
          </span>
        </Link>
        <nav aria-label={admin ? "Quản trị" : "Tài khoản"}>
          {groups.map(([heading, links]) => <div className="studio-nav-group" key={heading}>
            <p className="portal-nav-label">{heading}</p>
            {links.map(([to, icon, label]) => <NavLink
              key={to}
              to={to}
              onClick={() => setMenuOpen(false)}
              end={to === "/admin" || to === "/account" || to === "/transfers"}
            >
              <span aria-hidden="true"><Icon name={icon} size={19} /></span>
              {label}
            </NavLink>
            )}
          </div>)}
        </nav>
        <div className="portal-sidebar-bottom">
          <Link to="/holidays">
            Khám phá kỳ nghỉ <span>↗</span>
          </Link>
          {user.role === "ADMIN" && (
            <Link to={admin ? "/account" : "/admin"}>
              {admin ? "Tài khoản cá nhân" : "Trang quản trị"} <span>↗</span>
            </Link>
          )}
          <div className="portal-person">
            <b>{user.name.charAt(0)}</b>
            <div>
              <strong>{user.name}</strong>
              <small>{admin ? "Quản trị viên" : user.email}</small>
            </div>
          </div>
          <button onClick={leave} disabled={busy}>
            {busy ? "Đang đăng xuất…" : "Đăng xuất"} <span>→</span>
          </button>
        </div>
      </aside>
      <div className="portal-main" inert={menuOpen ? true : undefined}>
        <header className="portal-topline">
          <div className="studio-top-brand"><button ref={menuButton} type="button" className="studio-menu-toggle" aria-label="Mở điều hướng" aria-controls="studio-sidebar" aria-expanded={menuOpen} onClick={() => setMenuOpen(true)}><Icon name="menu" /></button><span>AEROVA <b>/</b> {admin ? "QUẢN TRỊ" : "KHÔNG GIAN CỦA TÔI"}</span></div>
          <div className="portal-top-actions">
            <CinemaToggle />
            <Link to="/">Xem trang web ↗</Link>
            <AccountMenu />
          </div>
        </header>
        <div className="portal-content">
          {hero || <div className="portal-heading studio-page-hero">
            <div className="cinema-hero-light" aria-hidden="true" />
            <img className="studio-heading-photo" src={admin ? "/holidays/danang-beach.jpg" : "/holidays/phuquoc-beach.jpg"} alt="" />
            <div>
              <p className="portal-eyebrow">
                {eyebrow ||
                  (admin
                    ? "MỖI HÀNH TRÌNH, MỘT CHÚT CHĂM CHÚT"
                    : "HÀNH TRÌNH TIẾP THEO")}
              </p>
              <h1 id="page-heading" tabIndex={-1}>
                {title}
              </h1>
              <div className="studio-heading-meta"><span><i /> {admin ? "Không gian điều hành AEROVA" : "Mỗi hành trình, một dấu ấn riêng"}</span><span><Icon name="calendar" size={14} /> {new Date().toLocaleDateString("vi-VN", { timeZone: "Asia/Ho_Chi_Minh", day: "2-digit", month: "2-digit", year: "numeric" })}</span></div>
            </div>
            <span className="portal-role">{admin ? "QUẢN TRỊ" : "THÀNH VIÊN AEROVA"}</span>
          </div>}
          {error && (
            <p className="portal-alert" role="alert">
              {error}
            </p>
          )}
          {children}
          <footer className="portal-footer">
            AEROVA — Những hành trình đáng mong chờ.
            <span>Vé & kỳ nghỉ · Bản trải nghiệm</span>
          </footer>
        </div>
      </div>
    </div>
  );
}
export function Notice({ error, success }) {
  return error ? (
    <p className="portal-alert" role="alert">
      {error}
    </p>
  ) : success ? (
    <p className="portal-success" role="status">
      {success}
    </p>
  ) : null;
}
export function Loading() {
  return (
    <div className="portal-panel portal-loading" role="status">
      Đang tải dữ liệu…
    </div>
  );
}
