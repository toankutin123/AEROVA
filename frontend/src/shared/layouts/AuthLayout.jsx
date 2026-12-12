import { Link } from "react-router-dom";
import Icon from "../components/Icon.jsx";
const copy = {
  login: [
    "CHÀO MỪNG BẠN ĐẾN VỚI AEROVA",
    "Hành trình mới,",
    "bắt đầu từ bạn.",
    "Đăng nhập và sẵn sàng cho những điểm đến tiếp theo.",
  ],
  register: [
    "THẾ GIỚI RỘNG MỞ",
    "Thêm điểm đến,",
    "thêm trải nghiệm.",
    "Một tài khoản cho tất cả những hành trình phía trước.",
  ],
  forgot: [
    "AEROVA LUÔN ĐỒNG HÀNH",
    "Một bước nhỏ,",
    "để trở lại bầu trời.",
    "Lấy lại quyền truy cập và tiếp tục hành trình của bạn.",
  ],
  reset: [
    "MỘT KHỞI ĐẦU MỚI",
    "An tâm trở lại,",
    "sẵn sàng cất cánh.",
    "Tạo mật khẩu mới để bảo vệ những hành trình của bạn.",
  ],
  account: [
    "AEROVA CỦA BẠN",
    "Cả thế giới,",
    "đang chờ bạn.",
    "Quản lý tài khoản và chuẩn bị cho điểm đến tiếp theo.",
  ],
};
export default function AuthLayout({ mode = "login", children }) {
  const [eyebrow, title, italic, subtitle] = copy[mode] || copy.account;
  return (
    <section className={`auth-layout auth-layout-${mode}`}>
      <div className="auth-story">
        <Link className="back-home" to="/">
          <Icon name="back" size={16} />
          Về trang chủ
        </Link>
        <div className="story-copy">
          <p className="eyebrow">
            <span />
            {eyebrow}
          </p>
          <h2>
            {title}
            <br />
            <em>{italic}</em>
          </h2>
          <p>{subtitle}</p>
        </div>
        <div className="journey-note">
          <span className="journey-note-icon">
            <Icon name="plane" size={22} />
          </span>
          <div>
            <strong>Vượt qua tầng mây.</strong>
            <span>Mỗi hành trình bắt đầu bằng một kết nối.</span>
          </div>
          <span className="journey-line" aria-hidden="true" />
        </div>
      </div>
      <div className="auth-card">{children}</div>
    </section>
  );
}
