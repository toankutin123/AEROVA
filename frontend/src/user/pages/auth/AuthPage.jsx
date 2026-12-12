import { useEffect, useRef, useState } from "react";
import { Link, Navigate, useLocation, useNavigate } from "react-router-dom";
import AuthLayout from "../../../shared/layouts/AuthLayout.jsx";
import Icon from "../../../shared/components/Icon.jsx";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { authApi } from "../../../shared/services/auth.js";
const savedEmail = () => {
  try {
    return localStorage.getItem("aerova.email") || "";
  } catch {
    return "";
  }
};
const titles = {
  login: "Chào mừng trở lại.",
  register: "Bắt đầu hành trình.",
  forgot: "Quên mật khẩu?",
  reset: "Mật khẩu mới.",
};
const subtitles = {
  login: "Đăng nhập để kết nối với những hành trình của bạn.",
  register: "Tạo tài khoản AEROVA chỉ với vài thông tin.",
  forgot:
    "Nhập email đã đăng ký. Chúng tôi sẽ giúp bạn lấy lại quyền truy cập.",
  reset: "Chọn một mật khẩu mới, dễ nhớ với bạn và khó đoán với người khác.",
};
function InputField({ id, label, icon, error, password = false, ...props }) {
  const [visible, setVisible] = useState(false);
  return (
    <div className={`auth-field ${error ? "has-error" : ""}`}>
      <label htmlFor={id}>{label}</label>
      <div className="auth-input-wrap">
        <Icon name={icon} size={18} />
        <input
          id={id}
          aria-invalid={!!error}
          aria-describedby={error ? `${id}-note` : undefined}
          {...props}
          type={
            password ? (visible ? "text" : "password") : props.type || "text"
          }
        />
        {password && (
          <button
            className="password-toggle"
            type="button"
            aria-label={`${visible ? "Ẩn" : "Hiện"} ${label.toLowerCase()}`}
            aria-pressed={visible}
            onClick={() => setVisible((v) => !v)}
          >
            <Icon name={visible ? "eyeOff" : "eye"} size={18} />
          </button>
        )}
      </div>
      {error && (
        <span id={`${id}-note`} className="input-error">
          {error}
        </span>
      )}
    </div>
  );
}
export default function AuthPage({ mode }) {
  const { user, login } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const [name, setName] = useState("");
  const [email, setEmail] = useState(location.state?.email || savedEmail());
  const [password, setPassword] = useState("");
  const [confirm, setConfirm] = useState("");
  const [remember, setRemember] = useState(!!savedEmail());
  const [errors, setErrors] = useState({});
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [success, setSuccess] = useState("");
  const alive = useRef(true);
  const token = new URLSearchParams(location.hash.slice(1)).get("token") || "";
  const requested = location.state?.from || "";
  const destination = (account) => {
    if (
      typeof requested === "string" &&
      /^\/flights(?:\?[^#]*)?$/.test(requested)
    )
      return requested;
    if (account?.role === "ADMIN") return "/admin";
    if (
      [
        "/account",
        "/my-trips",
        "/saved",
        "/account/password",
        "/transfers",
        "/transfers/new",
        "/driver/register",
        "/driver/jobs",
        "/notifications",
      ].includes(requested) ||
      /^\/holidays\/[a-z0-9-]+(?:\?.*)?$/.test(requested)
    )
      return requested;
    return "/account";
  };
  const next = destination(null);
  useEffect(() => {
    alive.current = true;
    return () => {
      alive.current = false;
    };
  }, []);
  if (user && ["login", "register"].includes(mode))
    return <Navigate to={destination(user)} replace />;
  async function submit(e) {
    e.preventDefault();
    if (busy) return;
    const invalid = {};
    if (mode === "register" && name.trim().length < 2)
      invalid.name = "Nhập họ tên từ 2 ký tự.";
    if (mode !== "reset" && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim()))
      invalid.email = "Nhập địa chỉ email hợp lệ.";
    if (mode !== "forgot" && !password)
      invalid.password = "Vui lòng nhập mật khẩu.";
    if (["register", "reset"].includes(mode)) {
      if (password.length < 8)
        invalid.password = "Mật khẩu cần ít nhất 8 ký tự.";
      if (password !== confirm)
        invalid.confirm = "Mật khẩu nhập lại chưa khớp.";
    }
    setErrors(invalid);
    setError("");
    if (Object.keys(invalid).length) {
      requestAnimationFrame(() =>
        document.getElementById(Object.keys(invalid)[0])?.focus(),
      );
      return;
    }
    setBusy(true);
    try {
      if (mode === "login") {
        const account = await login({
          email: email.trim(),
          password,
        });
        try {
          if (remember) localStorage.setItem("aerova.email", email.trim());
          else localStorage.removeItem("aerova.email");
        } catch {
          /* optional preference */
        }
        if (alive.current)
          navigate(destination(account), {
            replace: true,
          });
      } else if (mode === "register") {
        await authApi.register({
          name: name.trim(),
          email: email.trim(),
          password,
        });
        if (alive.current)
          navigate("/login", {
            replace: true,
            state: {
              email: email.trim(),
              from: next,
              flash:
                "Tạo tài khoản thành công. Đăng nhập để bắt đầu hành trình.",
            },
          });
      } else if (mode === "forgot") {
        const result = await authApi.forgot(email.trim());
        if (alive.current) setSuccess(result.message);
      } else {
        const result = await authApi.reset(token, password);
        if (alive.current)
          navigate("/login", {
            replace: true,
            state: {
              flash: result.message,
            },
          });
      }
    } catch (err) {
      if (alive.current) setError(err.message);
    } finally {
      if (alive.current) setBusy(false);
    }
  }
  return (
    <AuthLayout mode={mode}>
      <div className="auth-card-top">
        <span className="tiny-label">THÀNH VIÊN AEROVA</span>
        <span className="mini-plane">
          <Icon name="plane" size={18} />
        </span>
      </div>
      {["login", "register"].includes(mode) && (
        <nav className="auth-tabs" aria-label="Tài khoản">
          <Link
            to="/login"
            state={{
              from: next,
            }}
            className={mode === "login" ? "selected" : ""}
            aria-current={mode === "login" ? "page" : undefined}
          >
            Đăng nhập
          </Link>
          <Link
            to="/register"
            state={{
              from: next,
            }}
            className={mode === "register" ? "selected" : ""}
            aria-current={mode === "register" ? "page" : undefined}
          >
            Tạo tài khoản
          </Link>
        </nav>
      )}
      <div className="auth-heading">
        <h1 id="page-heading" tabIndex={-1}>
          {titles[mode]}
        </h1>
        <p>{subtitles[mode]}</p>
      </div>
      {location.state?.flash && (
        <div className="auth-notice success" role="status">
          <Icon name="check" />
          <span>{location.state.flash}</span>
        </div>
      )}
      {success ? (
        <div className="recovery-success" role="status">
          <span className="success-orbit">
            <Icon name="mail" size={30} />
          </span>
          <h2>Yêu cầu đã được tiếp nhận.</h2>
          <p>{success}</p>
          <p className="input-hint">
            Liên kết có hiệu lực 15 phút và chỉ dùng một lần.
          </p>
          <button
            className="auth-secondary"
            type="button"
            onClick={() => setSuccess("")}
          >
            Dùng email khác
          </button>
        </div>
      ) : mode === "reset" && !token ? (
        <div className="auth-notice" role="alert">
          <span>
            Liên kết không hợp lệ.{" "}
            <Link to="/forgot-password">Yêu cầu liên kết mới</Link>
          </span>
        </div>
      ) : (
        <form onSubmit={submit} noValidate aria-busy={busy}>
          <fieldset disabled={busy}>
            {mode === "register" && (
              <InputField
                id="name"
                label="Họ và tên"
                icon="user"
                placeholder="Nguyễn Minh Anh"
                autoComplete="name"
                maxLength={80}
                value={name}
                onChange={(e) => setName(e.target.value)}
                error={errors.name}
                required
              />
            )}
            {mode !== "reset" && (
              <InputField
                id="email"
                label="Địa chỉ email"
                icon="mail"
                type="email"
                placeholder="ban@example.com"
                autoComplete="email"
                inputMode="email"
                autoCapitalize="none"
                spellCheck={false}
                maxLength={254}
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                error={errors.email}
                required
              />
            )}
            {mode !== "forgot" && (
              <InputField
                id="password"
                label={mode === "reset" ? "Mật khẩu mới" : "Mật khẩu"}
                icon="lock"
                password
                placeholder={
                  mode === "login" ? "Nhập mật khẩu của bạn" : "Ít nhất 8 ký tự"
                }
                autoComplete={
                  mode === "login" ? "current-password" : "new-password"
                }
                maxLength={128}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                error={errors.password}
                required
              />
            )}
            {["register", "reset"].includes(mode) && (
              <InputField
                id="confirm"
                label="Nhập lại mật khẩu"
                icon="lock"
                password
                placeholder="Nhập lại mật khẩu"
                autoComplete="new-password"
                maxLength={128}
                value={confirm}
                onChange={(e) => setConfirm(e.target.value)}
                error={errors.confirm}
                required
              />
            )}
            {mode === "login" && (
              <div className="auth-options">
                <label className="remember-email">
                  <input
                    type="checkbox"
                    checked={remember}
                    onChange={(e) => setRemember(e.target.checked)}
                  />
                  Ghi nhớ email
                </label>
                <Link
                  to="/forgot-password"
                  state={{
                    email,
                  }}
                >
                  Quên mật khẩu?
                </Link>
              </div>
            )}
            {error && (
              <div className="auth-notice" role="alert">
                {error}
              </div>
            )}
            <button
              className="search-button auth-submit"
              type="submit"
              disabled={busy}
            >
              <span>
                {busy
                  ? "Đang xử lý…"
                  : {
                      login: "Đăng nhập",
                      register: "Tạo tài khoản",
                      forgot: "Gửi liên kết khôi phục",
                      reset: "Cập nhật mật khẩu",
                    }[mode]}
              </span>
              <span className="search-arrow">
                {busy ? (
                  <i className="button-spinner" />
                ) : (
                  <Icon name="arrow" />
                )}
              </span>
            </button>
          </fieldset>
        </form>
      )}
      <p className="auth-switch-note">
        {mode === "login" ? (
          <>
            Chưa có tài khoản?{" "}
            <Link
              to="/register"
              state={{
                from: next,
              }}
            >
              Tham gia AEROVA
            </Link>
          </>
        ) : mode === "register" ? (
          <>
            Đã có tài khoản?{" "}
            <Link
              to="/login"
              state={{
                from: next,
              }}
            >
              Đăng nhập
            </Link>
          </>
        ) : (
          <Link to="/login">
            <Icon name="back" size={14} />
            Quay lại đăng nhập
          </Link>
        )}
      </p>
      <div className="auth-trust">
        <Icon name="shield" size={15} />
        <span>An tâm kết nối. Sẵn sàng khám phá.</span>
      </div>
    </AuthLayout>
  );
}
