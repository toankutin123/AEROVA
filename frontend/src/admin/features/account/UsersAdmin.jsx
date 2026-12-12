import { useEffect, useRef, useState } from "react";
import { roleNames } from "../../../shared/i18n/vi.js";
import { api } from "../../../shared/services/auth.js";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { useAdminData } from "../../hooks/useAdminData.jsx";
import { LoadState } from "../../hooks/useAdminData.jsx";
export function Users() {
  const state = useAdminData("/admin/users");
  const { user } = useAuth();
  const [q, setQ] = useState(""),
    [role, setRole] = useState("all"),
    [status, setStatus] = useState("all"),
    [selected, setSelected] = useState(null),
    [busy, setBusy] = useState(false),
    [actionError, setActionError] = useState(""),
    [success, setSuccess] = useState("");
  const dialog = useRef(null);
  useEffect(() => {
    if (selected) dialog.current?.showModal();
  }, [selected?.id]);
  function choose(u) {
    setSelected({
      ...u,
    });
    setActionError("");
    setSuccess("");
  }
  async function save(e) {
    e.preventDefault();
    setBusy(true);
    setActionError("");
    try {
      const u = await api(`/admin/users/${selected.id}/access`, "PUT", {
        role: selected.role,
        enabled: selected.enabled,
      });
      state.setData((v) => v.map((x) => (x.id === u.id ? u : x)));
      dialog.current.close();
      setSelected(null);
      setSuccess(
        "Đã cập nhật quyền và trạng thái. Nếu có thay đổi, các phiên cũ của tài khoản sẽ hết hiệu lực.",
      );
    } catch (e) {
      setActionError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <LoadState state={state} />;
  const rows = state.data.filter(
    (u) =>
      (u.name + " " + u.email)
        .toLocaleLowerCase("vi")
        .includes(q.toLocaleLowerCase("vi")) &&
      (role === "all" || u.role === role) &&
      (status === "all" || u.enabled === (status === "active")),
  );
  return (
    <>
      <Notice error={state.error} success={success} />
      <section className="portal-panel">
        <div className="portal-section-title">
          <div>
            <span className="portal-eyebrow">QUYỀN TRUY CẬP</span>
            <h2>{state.data.length} tài khoản, một cộng đồng.</h2>
          </div>
          <span className="portal-chip">NGƯỜI DÙNG / QUẢN TRỊ</span>
        </div>
        <div className="portal-filterbar">
          <label className="portal-search">
            Tìm người dùng
            <input
              type="search"
              value={q}
              onChange={(e) => setQ(e.target.value)}
              placeholder="Họ tên hoặc email"
            />
          </label>
          <label>
            Vai trò
            <select value={role} onChange={(e) => setRole(e.target.value)}>
              <option value="all">Tất cả vai trò</option>
              <option value="USER">Người dùng</option>
              <option value="ADMIN">Quản trị viên</option>
            </select>
          </label>
          <label>
            Trạng thái
            <select value={status} onChange={(e) => setStatus(e.target.value)}>
              <option value="all">Tất cả trạng thái</option>
              <option value="active">Hoạt động</option>
              <option value="locked">Đã khóa</option>
            </select>
          </label>
        </div>
        <div className="portal-table-wrap">
          <table>
            <thead>
              <tr>
                <th>Người dùng</th>
                <th>Vai trò</th>
                <th>Trạng thái</th>
                <th>Tham gia</th>
                <th>Thao tác</th>
              </tr>
            </thead>
            <tbody>
              {rows.map((u) => (
                <tr key={u.id}>
                  <td>
                    <strong>
                      {u.name} {u.id === user.id && <small>(Bạn)</small>}
                    </strong>
                    <small>{u.email}</small>
                    {u.phone && <small>{u.phone}</small>}
                  </td>
                  <td>
                    <span className="portal-chip">{roleNames[u.role] || "Chưa xác định"}</span>
                  </td>
                  <td>
                    <span
                      className={`portal-chip ${u.enabled ? "is-active" : "is-muted"}`}
                    >
                      {u.enabled ? "Hoạt động" : "Đã khóa"}
                    </span>
                  </td>
                  <td>{new Date(u.joinedAt).toLocaleDateString("vi-VN")}</td>
                  <td>
                    <button
                      className="portal-text-button"
                      onClick={() => choose(u)}
                    >
                      Quản lý<span className="sr-only"> {u.email}</span>
                    </button>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {!rows.length && (
          <p className="portal-empty">Không có tài khoản phù hợp bộ lọc.</p>
        )}
        <p className="portal-caption">
          Đăng ký mới luôn là NGƯỜI DÙNG. Thay đổi vai trò hoặc khóa tài khoản sẽ vô
          hiệu hóa phiên đăng nhập cũ. Không tự khóa hoặc hạ quyền của chính
          mình.
        </p>
      </section>
      <dialog
        ref={dialog}
        className="portal-dialog"
        onCancel={(e) => {
          if (busy) e.preventDefault();
          else setSelected(null);
        }}
      >
        {selected && (
          <form className="portal-form" onSubmit={save}>
            <p className="portal-eyebrow">QUẢN LÝ TÀI KHOẢN</p>
            <h2>{selected.name}</h2>
            <p>{selected.email}</p>
            <Notice error={actionError} />
            <label>
              Vai trò tài khoản
              <select
                disabled={selected.id === user.id || busy}
                value={selected.role}
                onChange={(e) =>
                  setSelected({
                    ...selected,
                    role: e.target.value,
                  })
                }
              >
                <option value="USER">Người dùng</option>
                <option value="ADMIN">Quản trị viên</option>
              </select>
            </label>
            <label>
              Trạng thái tài khoản
              <select
                disabled={selected.id === user.id || busy}
                value={String(selected.enabled)}
                onChange={(e) =>
                  setSelected({
                    ...selected,
                    enabled: e.target.value === "true",
                  })
                }
              >
                <option value="true">Hoạt động</option>
                <option value="false">Đã khóa</option>
              </select>
            </label>
            <p className="portal-caption">
              Quyền QUẢN TRỊ cho phép quản lý tài khoản và toàn bộ gói kỳ nghỉ. Người
              được thay đổi quyền cần đăng nhập lại.
            </p>
            <div className="portal-actions">
              <button
                className="portal-button"
                disabled={busy || selected.id === user.id}
              >
                {busy ? "Đang lưu…" : "Xác nhận thay đổi"}
              </button>
              <button
                type="button"
                className="portal-text-button"
                disabled={busy}
                onClick={() => {
                  dialog.current.close();
                  setSelected(null);
                }}
              >
                Hủy
              </button>
            </div>
          </form>
        )}
      </dialog>
    </>
  );
}
