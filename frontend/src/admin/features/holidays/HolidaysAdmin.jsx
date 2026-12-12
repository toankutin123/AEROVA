import { useEffect, useState } from "react";
import { Link, useNavigate } from "react-router-dom";
import { api } from "../../../shared/services/auth.js";
import { currency } from "../../../shared/data/holidays.js";
import { Notice } from "../../../shared/layouts/PortalLayout.jsx";
import { useAdminData } from "../../hooks/useAdminData.jsx";
import { LoadState } from "../../hooks/useAdminData.jsx";
export const TAGS = [
  "Biển",
  "Cuối tuần",
  "Cặp đôi",
  "Gia đình",
  "Thiên nhiên",
  "Văn hóa",
  "Thành phố",
];
export const PHOTOS = [
  ["/holidays/vietnam/hanoi.jpg", "Hà Nội · ảnh chụp"],
  ["/holidays/vietnam/hue.jpg", "Huế · ảnh chụp"],
  ["/holidays/vietnam/nhatrang.jpg", "Nha Trang · ảnh chụp"],
  ["/holidays/vietnam/saigon.jpg", "TP. Hồ Chí Minh · ảnh chụp"],
  ["/holidays/vietnam/quynhon.jpg", "Quy Nhơn · ảnh chụp"],
  ["/holidays/vietnam/cantho.jpg", "Cần Thơ · ảnh chụp"],
  ["/holidays/vietnam/halong.jpg", "Hạ Long · ảnh chụp"],
  ["/holidays/vietnam/hoian.jpg", "Hội An · ảnh chụp"],
  ["/holidays/vietnam/ninhbinh.jpg", "Ninh Bình · ảnh chụp"],
  ["/holidays/vietnam/sapa.jpg", "Sa Pa · ảnh chụp"],
  ["/holidays/vietnam/phongnha.jpg", "Phong Nha · ảnh chụp"],

  ["/holidays/hanoi.svg", "Hà Nội · minh họa"],
  ["/holidays/saigon.svg", "TP. Hồ Chí Minh · minh họa"],
  ["/holidays/hue.svg", "Huế · minh họa"],
  ["/holidays/nhatrang.svg", "Nha Trang · minh họa"],
  ["/holidays/quynhon.svg", "Quy Nhơn · minh họa"],
  ["/holidays/cantho.svg", "Cần Thơ · minh họa"],
  ["/holidays/danang.jpg", "Đà Nẵng · Cầu Vàng"],
  ["/holidays/danang-beach.jpg", "Đà Nẵng · Góc trên cao"],
  ["/holidays/phuquoc-beach.jpg", "Phú Quốc · Hoàng hôn"],
  ["/holidays/phuquoc.jpg", "Phú Quốc · Kênh đào"],
  ["/holidays/dalat.jpg", "Đà Lạt · Hồ và rừng"],
];
export const INITIAL = {
  id: "",
  city: "",
  airport: "DAD",
  title: "Một khoảng trời đang chờ bạn.",
  shortText: "Một kỳ nghỉ cho riêng mình.",
  nights: 2,
  image: PHOTOS[0][0],
  gallery: [PHOTOS[0][0]],
  tags: ["Biển"],
  stay: "Nơi lưu trú mẫu",
  stayNote: "Ý tưởng nơi lưu trú",
  roomRate: 1000000,
  flights: {
    HAN: 2000000,
    SGN: 1700000,
  },
  discount: 200000,
  roomUpgrade: 400000,
  transfer: 350000,
  accent: "KỲ NGHỈ TIẾP THEO",
  description: "Kỳ nghỉ minh họa, chưa kết nối nhà cung cấp.",
  coords: "16.0544,108.2022",
  itinerary: [
    "Đến nơi, nhận phòng và nghỉ ngơi.",
    "Tự do khám phá điểm đến.",
    "Trả phòng và trở về.",
  ],
  enabled: false,
  version: 0,
};
export function HolidaysAdmin() {
  const state = useAdminData("/admin/holidays");
  const [q, setQ] = useState("");
  if (!state.data) return <LoadState state={state} />;
  const rows = state.data.filter((p) =>
    (p.city + " " + p.id + " " + p.title)
      .toLocaleLowerCase("vi")
      .includes(q.toLocaleLowerCase("vi")),
  );
  return (
    <>
      <Notice error={state.error} />
      <div className="portal-section-title">
        <p>
          {state.data.length} gói kỳ nghỉ ·{" "}
          {state.data.filter((p) => p.enabled).length} đang hiển thị
        </p>
        <Link className="portal-button" to="/admin/holidays/new">
          Thêm gói kỳ nghỉ +
        </Link>
      </div>
      <div className="portal-panel">
        <label className="portal-search">
          Tìm gói kỳ nghỉ
          <input
            type="search"
            value={q}
            onChange={(e) => setQ(e.target.value)}
            placeholder="Điểm đến, tên hoặc mã gói kỳ nghỉ"
          />
        </label>
        <div className="admin-packages">
          {rows.map((p) => (
            <article key={p.id}>
              <img src={p.image} alt={p.city} />
              <div>
                <span
                  className={`portal-chip ${p.enabled ? "is-active" : "is-muted"}`}
                >
                  {p.enabled ? "Đang hiển thị" : "Đã ẩn / bản nháp"}
                </span>
                <h2>{p.city}</h2>
                <p>{p.title}</p>
                <small>
                  {p.id} · {p.nights + 1} ngày / {p.nights} đêm
                </small>
                <p>
                  Phòng từ <strong>{currency(p.roomRate)}</strong> / đêm
                </p>
                <div className="portal-actions">
                  <Link
                    className="portal-button portal-button-light"
                    to={`/admin/holidays/${p.id}`}
                  >
                    Chỉnh sửa ↗
                  </Link>
                  {p.enabled && (
                    <Link to={`/holidays/${p.id}`}>Xem trên website</Link>
                  )}
                </div>
              </div>
            </article>
          ))}
        </div>
        {!rows.length && (
          <p className="portal-empty">Không có gói kỳ nghỉ phù hợp.</p>
        )}
      </div>
    </>
  );
}
export function HolidayEditor({ id }) {
  const isNew = id === "new",
    state = useAdminData("/admin/holidays");
  const [form, setForm] = useState(null),
    [busy, setBusy] = useState(false),
    [error, setError] = useState("");
  const navigate = useNavigate();
  useEffect(() => {
    if (state.data) {
      const p = state.data.find((x) => x.id === id);
      setForm(
        isNew
          ? structuredClone(INITIAL)
          : p
            ? {
                ...p,
                shortText: p.short,
              }
            : null,
      );
    }
  }, [state.data, id, isNew]);
  const change = (key, value) =>
    setForm((v) => ({
      ...v,
      [key]: value,
    }));
  async function save(e) {
    e.preventDefault();
    setError("");
    if (!form.tags.length) {
      setError("Chọn ít nhất một phong cách kỳ nghỉ.");
      return;
    }
    setBusy(true);
    try {
      await api(
        isNew ? "/admin/holidays" : `/admin/holidays/${id}`,
        isNew ? "POST" : "PUT",
        form,
      );
      navigate("/admin/holidays");
    } catch (e) {
      setError(e.message);
    } finally {
      setBusy(false);
    }
  }
  if (!state.data) return <LoadState state={state} />;
  if (!form)
    return (
      <div className="portal-panel">
        <h2>Không tìm thấy gói kỳ nghỉ.</h2>
        <Link to="/admin/holidays">Về danh sách</Link>
      </div>
    );
  const input = (key, label, max = 180) => (
    <label key={key}>
      {label}
      <input
        value={form[key]}
        onChange={(e) => change(key, e.target.value)}
        required
        maxLength={max}
      />
    </label>
  );
  const number = (key, label, min = 0) => (
    <label key={key}>
      {label}
      <input
        type="number"
        min={min}
        max={50000000}
        step={1}
        value={form[key]}
        onChange={(e) =>
          change(key, e.target.value === "" ? "" : Number(e.target.value))
        }
        required
      />
    </label>
  );
  return (
    <form className="portal-form admin-editor" onSubmit={save}>
      <Notice error={error || state.error} />
      <div className="portal-section-title">
        <Link to="/admin/holidays">← Danh sách gói kỳ nghỉ</Link>
        <div className="portal-actions">
          <span className="portal-chip">
            {form.enabled ? "Đang hiển thị" : "Đã ẩn / bản nháp"}
          </span>
          <button className="portal-button" disabled={busy}>
            {busy ? "Đang lưu…" : "Lưu gói kỳ nghỉ"}
          </button>
        </div>
      </div>
      <div className="admin-editor-grid">
        <div>
          <section className="portal-panel">
            <p className="portal-eyebrow">01 / ĐIỂM ĐẾN & NỘI DUNG</p>
            <h2>Kể câu chuyện kỳ nghỉ.</h2>
            <div className="portal-form-grid">
              <label>
                Mã gói kỳ nghỉ
                <input
                  value={form.id}
                  onChange={(e) => change("id", e.target.value)}
                  required
                  maxLength={60}
                  pattern="[a-z0-9]+(-[a-z0-9]+)*"
                  readOnly={!isNew}
                  placeholder="vi-du: danang-summer"
                />
                <small>
                  Chữ thường, số, dấu gạch ngang. Không đổi sau khi tạo.
                </small>
              </label>
              {input("city", "Điểm đến", 80)}
              {input("airport", "Mã sân bay (3 chữ in hoa)", 3)}
              <label>
                Số đêm
                <input
                  type="number"
                  min={1}
                  max={14}
                  value={form.nights}
                  onChange={(e) => {
                    const n = Number(e.target.value);
                    setForm((v) => ({
                      ...v,
                      nights: n,
                      itinerary:
                        n >= 1 && n <= 14
                          ? Array.from(
                              {
                                length: n + 1,
                              },
                              (_, i) => v.itinerary[i] || "",
                            )
                          : v.itinerary,
                    }));
                  }}
                  required
                />
              </label>
            </div>
            {input("title", "Tiêu đề giới thiệu")}
            {input("shortText", "Tiêu đề ngắn")}
            {input("accent", "Nhãn bộ sưu tập", 80)}
            <label>
              Mô tả
              <textarea
                rows={4}
                value={form.description}
                onChange={(e) => change("description", e.target.value)}
                maxLength={2000}
                required
              />
            </label>
            <fieldset>
              <legend>Phong cách kỳ nghỉ (chọn ít nhất 1)</legend>
              <div className="portal-tags">
                {TAGS.map((t) => (
                  <label key={t}>
                    <input
                      type="checkbox"
                      checked={form.tags.includes(t)}
                      onChange={(e) =>
                        change(
                          "tags",
                          e.target.checked
                            ? [...form.tags, t]
                            : form.tags.filter((x) => x !== t),
                        )
                      }
                    />
                    {t}
                  </label>
                ))}
              </div>
            </fieldset>
          </section>
          <section className="portal-panel">
            <p className="portal-eyebrow">02 / NƠI LƯU TRÚ & LỊCH TRÌNH</p>
            <h2>Mỗi ngày, một trải nghiệm.</h2>
            {input("stay", "Tên nơi lưu trú mẫu", 100)}
            {input("stayNote", "Mô tả nơi lưu trú mẫu")}
            {input("coords", "Tọa độ khu vực (vĩ độ,kinh độ)", 60)}
            {form.itinerary.map((line, i) => (
              <label key={i}>
                Ngày {i + 1}
                <textarea
                  rows={2}
                  value={line}
                  maxLength={500}
                  required
                  onChange={(e) =>
                    change(
                      "itinerary",
                      form.itinerary.map((v, j) =>
                        j === i ? e.target.value : v,
                      ),
                    )
                  }
                />
              </label>
            ))}
          </section>
        </div>
        <aside>
          <section className="portal-panel">
            <p className="portal-eyebrow">03 / ẢNH & HIỂN THỊ</p>
            <img
              className="admin-editor-image"
              src={form.image}
              alt="Ảnh gói kỳ nghỉ đang chọn"
            />
            <label>
              Ảnh chính
              <select
                value={form.image}
                onChange={(e) => {
                  const image = e.target.value;
                  setForm((v) => ({
                    ...v,
                    image,
                    gallery: [
                      image,
                      ...v.gallery.filter((x) => x !== image).slice(0, 3),
                    ],
                  }));
                }}
              >
                {PHOTOS.map(([src, name]) => (
                  <option key={src} value={src}>
                    {name}
                  </option>
                ))}
              </select>
            </label>
            <label>
              Ảnh thứ hai (tùy chọn)
              <select
                value={form.gallery[1] || ""}
                onChange={(e) =>
                  change(
                    "gallery",
                    e.target.value
                      ? [form.image, e.target.value]
                      : [form.image],
                  )
                }
              >
                <option value="">Chỉ dùng ảnh chính</option>
                {PHOTOS.filter(([src]) => src !== form.image).map(
                  ([src, name]) => (
                    <option key={src} value={src}>
                      {name}
                    </option>
                  ),
                )}
              </select>
            </label>
            <label>
              Trạng thái hiển thị
              <select
                value={String(form.enabled)}
                onChange={(e) => change("enabled", e.target.value === "true")}
              >
                <option value="false">Ẩn / Bản nháp</option>
                <option value="true">Hiển thị trên kỳ nghỉ</option>
              </select>
            </label>
            <p className="portal-caption">
              Ảnh điểm đến từ bộ ảnh có sẵn. Tên lưu trú và giá đang dùng để
              minh họa; chưa liên kết nhà cung cấp.
            </p>
          </section>
          <section className="portal-panel">
            <p className="portal-eyebrow">04 / BẢNG GIÁ MẪU · VNĐ</p>
            <h2>Rõ từng khoản giá.</h2>
            {["HAN", "SGN"].map((origin) => (
              <label key={origin}>
                Vé khứ hồi từ {origin === "HAN" ? "Hà Nội" : "TP. Hồ Chí Minh"}{" "}
                / khách
                <input
                  type="number"
                  min={10000}
                  max={50000000}
                  step={1}
                  value={form.flights[origin]}
                  required
                  onChange={(e) =>
                    change("flights", {
                      ...form.flights,
                      [origin]:
                        e.target.value === "" ? "" : Number(e.target.value),
                    })
                  }
                />
              </label>
            ))}
            {number("roomRate", "Phòng tiêu chuẩn / đêm", 10000)}
            {number("roomUpgrade", "Phụ thu nâng phòng / phòng / đêm")}
            {number("transfer", "Đưa đón hai chiều / xe (tối đa 3 khách)")}
            {number("discount", "Giảm một lần / cả gói")}
            <p className="portal-caption">
              Khởi hành thứ Sáu, thứ Bảy cộng 250.000₫/khách. Mỗi phòng tối đa 2
              người. Mức giảm phải nhỏ hơn giá gói thấp nhất cho 1 khách / 1
              phòng.
            </p>
          </section>
        </aside>
      </div>
      <div className="portal-editor-bottom">
        <Link to="/admin/holidays">Hủy chỉnh sửa</Link>
        <button className="portal-button" disabled={busy}>
          {busy ? "Đang lưu…" : "Lưu gói kỳ nghỉ và về danh sách"} →
        </button>
      </div>
    </form>
  );
}
