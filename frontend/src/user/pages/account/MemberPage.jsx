import { useEffect, useState } from "react";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { api } from "../../../shared/services/auth.js";
import { configParams, currency } from "../../../shared/data/holidays.js";
import PortalLayout, {
  Notice,
  Loading,
} from "../../../shared/layouts/PortalLayout.jsx";
import TravelHub from "./TravelHub.jsx";
export default function MemberPage() {
  const { user, refresh, driverAccess } = useAuth();
  const location = useLocation();
  const navigate = useNavigate();
  const saved = location.pathname === "/saved",
    password = location.pathname === "/account/password",
    trips = location.pathname === "/my-trips";
  const [name, setName] = useState(user.name),
    [phone, setPhone] = useState(user.phone || "");
  const [current, setCurrent] = useState(""),
    [next, setNext] = useState(""),
    [confirm, setConfirm] = useState("");
  const [error, setError] = useState(""),
    [success, setSuccess] = useState(""),
    [busy, setBusy] = useState(false);
  const [plans, setPlans] = useState(null),
    [retry, setRetry] = useState(0);
  useEffect(() => {
    let active = true;
    if (saved) {
      setError("");
      api("/account/plans")
        .then((v) => {
          if (active) setPlans(v);
        })
        .catch((e) => {
          if (active) setError(e.message);
        });
    }
    return () => {
      active = false;
    };
  }, [saved, retry]);
  async function submit(e) {
    e.preventDefault();
    setError("");
    setSuccess("");
    if (password && next !== confirm) {
      setError("Mật khẩu nhập lại chưa khớp.");
      return;
    }
    setBusy(true);
    try {
      if (password) {
        await api("/account/password", "POST", {
          currentPassword: current,
          password: next,
        });
        await refresh();
        navigate("/login", {
          replace: true,
          state: {
            flash: "Đã đổi mật khẩu. Vui lòng đăng nhập lại.",
            email: user.email,
          },
        });
      } else {
        await api("/account/profile", "PUT", {
          name,
          phone,
        });
        await refresh();
        setSuccess("Đã cập nhật hồ sơ của bạn.");
      }
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function remove(id) {
    setBusy(true);
    setError("");
    try {
      await api(`/account/plans/${id}`, "DELETE");
      setPlans((v) => v.filter((p) => p.id !== id));
      setSuccess("Đã bỏ lưu kế hoạch.");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  const title = saved
    ? "Những kỳ nghỉ bạn đã chọn."
    : password
      ? "An tâm cho mọi hành trình."
      : trips
        ? "Lịch sử hành trình & chi tiêu."
        : `Xin chào, ${user.name.split(" ").filter(Boolean).at(-1)}.`;
  return (
    <PortalLayout title={title}>
      <Notice error={error} success={success} />
      {saved ? (
        <>
          <div className="portal-section-title">
            <p>Lưu lại cảm hứng, tiếp tục khi bạn sẵn sàng.</p>
            <Link className="portal-button" to="/holidays">
              Khám phá kỳ nghỉ ↗
            </Link>
          </div>
          <p className="portal-caption">
            Kế hoạch tham khảo, chưa đặt vé/phòng và chưa thanh toán. Giá bên
            dưới là giá mẫu tại lúc lưu; mở lại gói kỳ nghỉ để xem giá hiện tại. Mỗi
            gói kỳ nghỉ lưu một lựa chọn mới nhất.
          </p>
          {!plans ? (
            error ? (
              <button
                className="portal-button"
                onClick={() => setRetry((v) => v + 1)}
              >
                Thử lại
              </button>
            ) : (
              <Loading />
            )
          ) : !plans.length ? (
            <div className="portal-panel portal-empty">
              <span>♡</span>
              <h2>Một khoảng trời đang chờ.</h2>
              <p>Mở một gói kỳ nghỉ, chọn “Xem kế hoạch” rồi lưu vào tài khoản.</p>
              <Link to="/holidays" className="portal-button">
                Tìm kỳ nghỉ đầu tiên
              </Link>
            </div>
          ) : (
            <div className="member-plans">
              {plans.map((p) => (
                <article className="member-plan" key={p.id}>
                  <img src={p.image} alt={p.city} />
                  <div>
                    <span className="portal-eyebrow">
                      KẾ HOẠCH ĐÃ LƯU · {p.nights + 1} NGÀY
                    </span>
                    <h2>{p.city}</h2>
                    <p>
                      {p.config.date} · {p.config.adults} khách ·{" "}
                      {p.config.rooms} phòng
                    </p>
                    <strong>{currency(p.total)}</strong>
                    <small>Giá mẫu cho cả gói tại lúc lưu</small>
                    <p className="portal-caption">
                      {p.available
                        ? "Chưa đặt dịch vụ hoặc thanh toán."
                        : "Gói kỳ nghỉ đã ngừng hiển thị. Kế hoạch cũ vẫn được giữ để tham khảo."}
                    </p>
                    <div className="portal-actions">
                      {p.available && (
                        <Link
                          to={`/holidays/${p.packageId}?${configParams(p.config)}`}
                        >
                          Mở lại kế hoạch ↗
                        </Link>
                      )}
                      <button
                        className="portal-text-button"
                        disabled={busy}
                        onClick={() => remove(p.id)}
                      >
                        Bỏ lưu
                      </button>
                    </div>
                  </div>
                </article>
              ))}
            </div>
          )}
        </>
      ) : trips ? (
        <TravelHub />
      ) : (
        <div className="member-profile-grid">
          <form className="portal-panel portal-form" onSubmit={submit}>
            <p className="portal-eyebrow">
              {password ? "BẢO MẬT TÀI KHOẢN" : "THÔNG TIN CÁ NHÂN"}
            </p>
            <h2>{password ? "Đổi mật khẩu" : "Hồ sơ của bạn"}</h2>
            {password ? (
              <>
                <label>
                  Mật khẩu hiện tại
                  <input
                    type="password"
                    autoComplete="current-password"
                    value={current}
                    onChange={(e) => setCurrent(e.target.value)}
                    required
                    maxLength={128}
                  />
                </label>
                <label>
                  Mật khẩu mới
                  <input
                    type="password"
                    autoComplete="new-password"
                    value={next}
                    onChange={(e) => setNext(e.target.value)}
                    required
                    minLength={8}
                    maxLength={128}
                  />
                </label>
                <label>
                  Nhập lại mật khẩu mới
                  <input
                    type="password"
                    autoComplete="new-password"
                    value={confirm}
                    onChange={(e) => setConfirm(e.target.value)}
                    required
                    minLength={8}
                    maxLength={128}
                  />
                </label>
                <p className="portal-caption">
                  8–128 ký tự. Sau khi đổi, bạn sẽ cần đăng nhập lại trên tất cả
                  thiết bị.
                </p>
              </>
            ) : (
              <>
                <label>
                  Họ và tên
                  <input
                    autoComplete="name"
                    value={name}
                    onChange={(e) => setName(e.target.value)}
                    required
                    minLength={2}
                    maxLength={80}
                  />
                </label>
                <label>
                  Thư điện tử
                  <input type="email" value={user.email} readOnly />
                  <small>Thư điện tử đăng nhập được giữ cố định.</small>
                </label>
                <label>
                  Số điện thoại
                  <input
                    type="tel"
                    autoComplete="tel"
                    value={phone}
                    onChange={(e) => setPhone(e.target.value)}
                    maxLength={20}
                    placeholder="Ví dụ: 090 123 4567"
                  />
                </label>
              </>
            )}
            <button className="portal-button" disabled={busy}>
              {busy ? "Đang lưu…" : password ? "Đổi mật khẩu" : "Lưu thay đổi"}{" "}
              <span>→</span>
            </button>
          </form>
          <aside className="member-welcome">
            <img src="/holidays/phuquoc-beach.jpg" alt="Hoàng hôn ở Phú Quốc" />
            <div>
              <span className="portal-eyebrow">THẾ GIỚI RỘNG MỞ</span>
              <h2>
                Một chút nắng.
                <br />
                Một chuyến đi mới.
              </h2>
              <p>Những điều đẹp đẽ có thể bắt đầu từ một kế hoạch nhỏ.</p>
              <Link to="/holidays">Khám phá Kỳ nghỉ AEROVA ↗</Link>
              {!password && !driverAccess?.registered && <Link to="/driver/register">Tìm hiểu chương trình tài xế ↗</Link>}
            </div>
          </aside>
        </div>
      )}
    </PortalLayout>
  );
}
