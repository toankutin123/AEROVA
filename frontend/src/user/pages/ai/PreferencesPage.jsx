import { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import PortalLayout, {
  Notice,
  Loading,
} from "../../../shared/layouts/PortalLayout.jsx";
import { api } from "../../../shared/services/auth.js";
import {
  STYLES,
  COMPANIONS,
  TIMES,
  ORIGINS,
  preferencesChanged,
} from "../../../shared/data/personalization.js";
import "../../styles/personalization.css";
export default function PreferencesPage() {
  const [form, setForm] = useState(null),
    [busy, setBusy] = useState(false),
    [error, setError] = useState(""),
    [success, setSuccess] = useState("");
  async function load() {
    setError("");
    try {
      setForm(await api("/personalization/preferences"));
    } catch (e) {
      setError(e.message);
    }
  }
  useEffect(() => {
    load();
  }, []);
  const change = (key, value) => setForm((p) => ({ ...p, [key]: value }));
  async function save(e) {
    e.preventDefault();
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      setForm(await api("/personalization/preferences", "PUT", form));
      preferencesChanged();
      setSuccess(
        "Đã lưu sở thích. Gợi ý kỳ nghỉ sẽ dùng lựa chọn mới của bạn.",
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  async function clear(all) {
    if (
      !window.confirm(
        all
          ? "Xóa sở thích, phản hồi gợi ý và tắt cá nhân hóa?"
          : "Xóa các mục quan tâm và gói kỳ nghỉ đã ẩn?",
      )
    )
      return;
    setBusy(true);
    setError("");
    setSuccess("");
    try {
      const result = await api(
        all ? "/personalization/preferences" : "/personalization/feedback",
        "DELETE",
      );
      if (all) setForm(result);
      preferencesChanged();
      setSuccess(
        all ? "Đã xóa sở thích và tắt cá nhân hóa." : "Đã xóa phản hồi gợi ý.",
      );
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  return (
    <PortalLayout
      title="Một hành trình đúng gu bạn."
      eyebrow="SỞ THÍCH CỦA TÔI"
    >
      <div className="ai-intro">
        <span className="ai-spark">✧</span>
        <div>
          <h2>Bạn chọn chia sẻ. AEROVA chọn gợi ý.</h2>
          <p>
            Thiết lập phong cách và ngân sách để tìm gói kỳ nghỉ phù hợp hơn. Bạn có
            thể sửa hoặc xóa bất cứ lúc nào.
          </p>
        </div>
        <Link to="/assistant" className="ai-primary">
          Trò chuyện với AI ↗
        </Link>
      </div>
      <Notice error={error} success={success} />
      {error && (
        <button onClick={load} disabled={busy} className="ai-link">
          Tải lại sở thích đã lưu
        </button>
      )}
      {!form && !error ? (
        <Loading />
      ) : (
        form && (
          <form className="ai-preferences" onSubmit={save}>
            <fieldset disabled={busy}>
              <div className="ai-switches">
                <label>
                  <input
                    type="checkbox"
                    checked={form.enabled}
                    onChange={(e) => change("enabled", e.target.checked)}
                  />
                  <span>
                    <b>Bật cá nhân hóa</b>
                    <small>
                      Dùng sở thích đã lưu để sắp xếp gợi ý. Tắt sẽ xóa phản hồi
                      quan tâm và ẩn gói kỳ nghỉ.
                    </small>
                  </span>
                </label>
                <label>
                  <input
                    type="checkbox"
                    checked={form.behaviorLearning}
                    onChange={(e) =>
                      change("behaviorLearning", e.target.checked)
                    }
                    disabled={!form.enabled}
                  />
                  <span>
                    <b>Học từ phản hồi của tôi</b>
                    <small>
                      Chỉ dùng nút “Quan tâm” bạn chủ động chọn; không tự theo
                      dõi lịch sử duyệt.
                    </small>
                  </span>
                </label>
              </div>
              <div className="ai-form-grid">
                <label>
                  Thường khởi hành từ
                  <select
                    value={form.origin}
                    onChange={(e) => change("origin", e.target.value)}
                  >
                    {Object.entries(ORIGINS).map(([v, l]) => (
                      <option key={v} value={v}>
                        {l}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Ngân sách tối đa mỗi người (VNĐ)
                  <input
                    type="number"
                    min="0"
                    max="100000000"
                    step="1"
                    required
                    value={form.budgetPerPerson}
                    onChange={(e) =>
                      change("budgetPerPerson", Number(e.target.value))
                    }
                  />
                  <small>
                    Áp dụng tổng gói kỳ nghỉ chia số khách. Nhập 0 nếu không giới hạn.
                  </small>
                </label>
              </div>
              <div className="ai-field">
                <p>Phong cách yêu thích</p>
                <div className="ai-chips">
                  {Object.entries(STYLES).map(([v, l]) => (
                    <button
                      type="button"
                      key={v}
                      aria-pressed={form.styles.includes(v)}
                      onClick={() =>
                        change(
                          "styles",
                          form.styles.includes(v)
                            ? form.styles.filter((s) => s !== v)
                            : [...form.styles, v],
                        )
                      }
                    >
                      {l}
                    </button>
                  ))}
                </div>
              </div>
              <div className="ai-form-grid">
                <label>
                  Thường đi cùng
                  <select
                    value={form.companions}
                    onChange={(e) => change("companions", e.target.value)}
                  >
                    {Object.entries(COMPANIONS).map(([v, l]) => (
                      <option key={v} value={v}>
                        {l}
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Giờ bay yêu thích
                  <select
                    value={form.flightTime}
                    onChange={(e) => change("flightTime", e.target.value)}
                  >
                    {Object.entries(TIMES).map(([v, l]) => (
                      <option key={v} value={v}>
                        {l}
                      </option>
                    ))}
                  </select>
                </label>
              </div>
              <label className="ai-check">
                <input
                  type="checkbox"
                  checked={form.directOnly}
                  onChange={(e) => change("directOnly", e.target.checked)}
                />{" "}
                Ưu tiên bay thẳng
              </label>
              <p className="ai-muted">
                Giờ bay và ưu tiên bay thẳng được lưu làm ngữ cảnh cho AI; hiện
                chưa dùng để lọc lịch bay thực tế của gói kỳ nghỉ.
              </p>
              <div className="ai-actions">
                <button className="ai-primary" type="submit">
                  {busy ? "Đang xử lý…" : "Lưu sở thích"}
                </button>
                <Link to="/holidays">Xem gợi ý của tôi ↗</Link>
              </div>
            </fieldset>
            <div className="ai-delete">
              <button
                className="ai-link"
                type="button"
                disabled={busy}
                onClick={() => clear(false)}
              >
                Xóa phản hồi gợi ý
              </button>
              <button
                className="ai-link"
                type="button"
                disabled={busy}
                onClick={() => clear(true)}
              >
                Xóa toàn bộ sở thích
              </button>
            </div>
          </form>
        )
      )}
    </PortalLayout>
  );
}
