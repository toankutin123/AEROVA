import { Link, Navigate, useLocation } from "react-router-dom";
import AuthLayout from "../layouts/AuthLayout.jsx";
import { useAuth } from "../context/AuthContext.jsx";
import { useIsPresent } from "framer-motion";
export function RequireAuth({ children }) {
  const { user, checking, checkError, refresh, loggingOut } = useAuth();
  const location = useLocation();
  const isPresent = useIsPresent();
  // An outgoing route must never redirect after logout while its exit animation runs.
  if (!user && (!isPresent || loggingOut)) return null;
  if (checking)
    return (
      <AuthLayout mode="account">
        <div className="account-loading" role="status">
          <i className="button-spinner" />
          Đang kiểm tra phiên đăng nhập…
        </div>
      </AuthLayout>
    );
  if (!user && checkError)
    return (
      <AuthLayout mode="account">
        <h1 id="page-heading" tabIndex={-1}>
          Chưa thể kết nối.
        </h1>
        <p>{checkError}</p>
        <button className="auth-secondary" onClick={refresh}>
          Thử lại
        </button>
        <Link className="auth-switch-note" to="/login">
          Về đăng nhập
        </Link>
      </AuthLayout>
    );
  if (!user)
    return (
      <Navigate
        to="/login"
        replace
        state={{
          from: location.pathname + location.search,
        }}
      />
    );
  return children;
}
export function RequireAdmin({ children }) {
  const { user } = useAuth();
  return (
    <RequireAuth>
      {user?.role === "ADMIN" ? (
        children
      ) : (
        <div className="portal-denied">
          <span className="portal-eyebrow">AEROVA · 403</span>
          <h1 id="page-heading" tabIndex={-1}>
            Khu vực quản trị.
          </h1>
          <p>Tài khoản của bạn không có quyền truy cập trang này.</p>
          <Link className="portal-button" to="/account">
            Về tài khoản của tôi
          </Link>
        </div>
      )}
    </RequireAuth>
  );
}
