import { Component } from "react";

// Bắt lỗi render/effect của React để người dùng có thể phục hồi thay vì thấy nền trống.
// Không xóa phiên đăng nhập, dữ liệu cục bộ hoặc đơn hàng khi thử lại.
export default class AppErrorBoundary extends Component {
  state = { error: null };
  static getDerivedStateFromError(error) { return { error }; }
  componentDidCatch(error, info) {
    console.error("[AEROVA] Lỗi hiển thị giao diện", error, info.componentStack);
  }
  render() {
    if (!this.state.error) return this.props.children;
    return <section className="app-recovery" role="alert">
      <p className="app-recovery-brand">AEROVA / HỖ TRỢ HÀNH TRÌNH</p>
      <h1>Trang gặp sự cố hiển thị.</h1>
      <p>Vui lòng thử lại. Nếu lỗi tiếp tục xuất hiện, gửi nội dung lỗi bên dưới để kiểm tra.</p>
      <div className="app-recovery-actions">
        <button onClick={() => this.setState({ error: null })}>Thử lại</button>
        <a href="/">Về trang chủ</a>
      </div>
      <details><summary>Xem nội dung lỗi</summary><pre>{String(this.state.error?.message || "Lỗi hiển thị chưa xác định")}</pre></details>
    </section>;
  }
}
