import HolidayPhotoCredit from "../../components/holidays/HolidayPhotoCredit.jsx";
import HolidayPostcardHero from "../../components/holidays/HolidayPostcardHero.jsx";
import { DestinationPhoto, DestinationStamp } from "../../components/holidays/HolidayDestinationVisuals.jsx";
import PersonalizedHolidays from "../../../shared/features/ai/PersonalizedHolidays.jsx";
import HolidaySocialProof from "../../components/holidays/HolidaySocialProof.jsx";
import { useCommerce } from "../../../shared/hooks/useCommerce.js";
import { filterHolidays } from "../../../shared/data/holidayFilters.js";
import useCatalog from "../../../shared/hooks/useCatalog.js";
import { useAuth } from "../../../shared/context/AuthContext.jsx";
import { api } from "../../../shared/services/auth.js";
import { useLocation } from "react-router-dom";
import { useEffect, useRef, useState } from "react";
import { Link, useParams, useSearchParams } from "react-router-dom";
import { motion, useReducedMotion } from "framer-motion";
import TravelSticker, { categoryStickers, holidaySticker } from "../../../shared/components/illustrations/TravelSticker.jsx";
import { CinematicDestinationLink, useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";
import {
  ORIGINS,
  currency,
  today,
  addDays,
  defaultDate,
  displayDate,
  validDate,
  configFrom,
  validateConfig,
  quote,
  configParams,
} from "../../../shared/data/holidays.js";
const Arrow = () => <span aria-hidden="true">↗</span>;
function Reveal({ children, className = "" }) {
  const cinematic = useCinematicMotion();
  const reduced = useReducedMotion() || !cinematic;
  return (
    <motion.div
      className={className}
      initial={
        reduced
          ? false
          : {
              opacity: 0,
              y: 18,
            }
      }
      whileInView={{
        opacity: 1,
        y: 0,
      }}
      viewport={{
        once: true,
        amount: 0.1,
      }}
      transition={{
        duration: 0.55,
      }}
    >
      {children}
    </motion.div>
  );
}
function DemoNote() {
  return <span className="holiday-demo">BẢN TRẢI NGHIỆM · GIÁ MINH HỌA</span>;
}
function HolidayFooter() {
  return (
    <footer className="holiday-footer">
      <Link to="/" className="holiday-wordmark">
        ✈ AEROVA
      </Link>
      <p>Những hành trình đáng mong chờ.</p>
      <nav aria-label="Điều hướng kỳ nghỉ">
        <Link to="/holidays">Tất cả gói kỳ nghỉ</Link>
        <Link to="/#flights">Chỉ tìm vé máy bay</Link>
        <Link to="/my-trips">Chuyến đi của tôi</Link>
      </nav>
      <small>
        Ảnh điểm đến mang tính gợi mở; nơi lưu trú và dịch vụ trong gói kỳ nghỉ là dữ
        liệu mẫu.
      </small>
    </footer>
  );
}
function PriceLabel({ value }) {
  return (
    <>
      <strong>{currency(value)}</strong>
      <span>/ khách</span>
    </>
  );
}
function CatalogState({ state }) {
  return (
    <div className="holidays-page holiday-not-found">
      <p className="holiday-kicker">KỲ NGHỈ AEROVA</p>
      <h1 id="page-heading" tabIndex={-1}>
        {state.loading
          ? "Đang tìm những kỳ nghỉ…"
          : state.error
            ? "Chưa tải được kỳ nghỉ."
            : "Những kỳ nghỉ mới sắp đến."}
      </h1>
      <p>
        {state.error ||
          (!state.loading && "Hiện chưa có gói kỳ nghỉ được mở. Hãy quay lại sau.")}
      </p>
      {!state.loading && (
        <button className="holiday-primary" onClick={state.reload}>
          Tải lại
        </button>
      )}
      <Link to="/">Về trang chủ</Link>
    </div>
  );
}
export default function HolidaysPage() {
  const state = useCatalog();
  if (state.loading || state.error || !state.packages.length)
    return <CatalogState state={state} />;
  return <HolidayListing PACKAGES={state.packages} />;
}
function HolidayListing({ PACKAGES }) {
  const [params, setParams] = useSearchParams();
  const cinematic = useCinematicMotion();
  const reduced = useReducedMotion() || !cinematic;
  const initial = configFrom(params);
  const [draft, setDraft] = useState({
    ...initial,
    destination: params.get("destination") || "all",
  });
  const [error, setError] = useState("");
  const [category, setCategory] = useState("Tất cả");
  const [sort, setSort] = useState("featured");
  const [budget, setBudget] = useState("all");
  const [query, setQuery] = useState("");
  const destinations = [
    ...new Map(PACKAGES.map((p) => [p.airport, p.city])).entries(),
  ];
  const applied = {
    ...configFrom(params),
  };
  applied.rooms = Math.max(
    Math.ceil(applied.adults / 2),
    Math.min(applied.rooms, applied.adults),
  );
  const requestedDestination = params.get("destination");
  const destination = PACKAGES.some(
    (p) =>
      p.id === requestedDestination ||
      `airport:${p.airport}` === requestedDestination,
  )
    ? requestedDestination
    : "all";
  useEffect(() => {
    setDraft({
      ...configFrom(params),
      destination: params.get("destination") || "all",
    });
  }, [params]);
  function submit(e) {
    e.preventDefault();
    if (!validDate(draft.date)) {
      setError("Chọn ngày từ hôm nay đến 180 ngày tới.");
      return;
    }
    const next = {
      ...draft,
      rooms: Math.ceil(draft.adults / 2),
    };
    const values = configParams(next);
    if (draft.destination !== "all")
      values.set("destination", draft.destination);
    setParams(values);
    setError("");
    document.getElementById("holiday-results")?.scrollIntoView({
      behavior: reduced ? "instant" : "smooth",
      block: "start",
    });
  }
  const visible = filterHolidays(PACKAGES, applied, {
    destination,
    category,
    budget,
    sort,
    query,
  });
  const featured = PACKAGES.find((pkg) => pkg.id === "phuquoc") || PACKAGES[0];
  return (
    <div className="holidays-page holiday-journal">
      <HolidayPostcardHero packages={PACKAGES} config={applied} />
      <div className="holiday-search-wrap">
        <form className="holiday-search" onSubmit={submit}>
          <label>
            <span>KHỞI HÀNH TỪ</span>
            <select
              aria-label="Nơi khởi hành"
              value={draft.origin}
              onChange={(e) =>
                setDraft({
                  ...draft,
                  origin: e.target.value,
                })
              }
            >
              {Object.entries(ORIGINS).map(([code, name]) => (
                <option value={code} key={code}>
                  {name}
                </option>
              ))}
            </select>
          </label>
          <label>
            <span>BẠN MUỐN ĐẾN</span>
            <select
              aria-label="Điểm đến gói kỳ nghỉ"
              value={draft.destination}
              onChange={(e) =>
                setDraft({
                  ...draft,
                  destination: e.target.value,
                })
              }
            >
              <option value="all">Bất cứ nơi đâu</option>
              {destinations.map(([code, city]) => (
                <option key={code} value={`airport:${code}`}>
                  {city} · tất cả gói kỳ nghỉ
                </option>
              ))}
              {PACKAGES.map((p) => (
                <option key={p.id} value={p.id}>
                  {p.city} — {p.short}
                </option>
              ))}
            </select>
          </label>
          <label>
            <span>NGÀY KHỞI HÀNH</span>
            <input
              aria-label="Ngày khởi hành gói kỳ nghỉ"
              type="date"
              required
              min={today()}
              max={addDays(today(), 180)}
              value={draft.date}
              onChange={(e) =>
                setDraft({
                  ...draft,
                  date: e.target.value,
                })
              }
            />
          </label>
          <label>
            <span>NGƯỜI LỚN</span>
            <select
              aria-label="Số khách gói kỳ nghỉ"
              value={draft.adults}
              onChange={(e) =>
                setDraft({
                  ...draft,
                  adults: Number(e.target.value),
                })
              }
            >
              {[1, 2, 3, 4, 5, 6].map((n) => (
                <option key={n} value={n}>
                  {n} khách · {Math.ceil(n / 2)} phòng
                </option>
              ))}
            </select>
          </label>
          <button className="holiday-primary" type="submit">
            Tìm kỳ nghỉ <Arrow />
          </button>
          {error && (
            <p className="holiday-error" role="alert">
              {error}
            </p>
          )}
        </form>
        <div className="holiday-benefits">
          <span>✈ Vé khứ hồi</span>
          <i />
          <span>⌂ Nơi lưu trú</span>
          <i />
          <span>☼ Bữa sáng</span>
          <small>Một kế hoạch, đầy đủ hơn.</small>
        </div>
      </div>
      <PersonalizedHolidays />
      <section
        className="holiday-collection holiday-container"
        id="holiday-results"
      >
        <Reveal className="holiday-section-heading">
          <div>
            <p className="holiday-kicker">KỲ NGHỈ ĐƯỢC CHỌN LỌC / KHÁM PHÁ ĐIỂM ĐẾN</p>
            <h2>
              Đi theo cách
              <br />
              <em>bạn thấy vui.</em>
            </h2>
          </div>
          <p>
            Biển xanh, một hòn đảo hay những đồi thông.
            <br />
            Những gợi ý nhỏ cho một khoảng nghỉ thật đẹp.
          </p>
        </Reveal>
        <label className="holiday-keyword">
          Tìm gói kỳ nghỉ theo tên, nơi ở hoặc phong cách
          <input
            type="search"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Ví dụ: gia dinh, tiet kiem, Đà Lạt…"
            aria-label="Tìm kiếm gói kỳ nghỉ"
          />
        </label>
        <div className="holiday-filters">
          <div
            className="holiday-categories"
            role="group"
            aria-label="Phong cách kỳ nghỉ"
          >
            {[
              "Tất cả",
              "Biển",
              "Cuối tuần",
              "Cặp đôi",
              "Gia đình",
              "Thiên nhiên",
              "Văn hóa",
              "Thành phố",
            ].map((c) => (
              <button
                key={c}
                aria-pressed={category === c}
                onClick={() => setCategory(c)}
              >
                <TravelSticker kind={categoryStickers[c]} size={54} />
                <span>{c}</span>
              </button>
            ))}
          </div>
          <div className="holiday-sort">
            <label className="sr-only" htmlFor="holiday-budget">
              Ngân sách mỗi khách
            </label>
            <select
              id="holiday-budget"
              value={budget}
              onChange={(e) => setBudget(e.target.value)}
            >
              <option value="all">Mọi ngân sách</option>
              <option value="3500000">Tối đa 3,5 triệu / khách</option>
              <option value="5000000">Tối đa 5 triệu / khách</option>
              <option value="8000000">Tối đa 8 triệu / khách</option>
            </select>
            <label className="sr-only" htmlFor="holiday-sort">
              Sắp xếp gói kỳ nghỉ
            </label>
            <select
              id="holiday-sort"
              value={sort}
              onChange={(e) => setSort(e.target.value)}
            >
              <option value="featured">Gợi ý cho bạn</option>
              <option value="price">Giá từ thấp đến cao</option>
              <option value="price-desc">Giá từ cao đến thấp</option>
            </select>
          </div>
        </div>
        <div className="holiday-result-meta">
          <span aria-live="polite">
            {visible.length} gói kỳ nghỉ mẫu · Từ {ORIGINS[applied.origin]} ·{" "}
            {displayDate(applied.date)} · {applied.adults} người lớn /{" "}
            {applied.rooms} phòng
          </span>
          <span>Giá mẫu đã gồm thuế, phí giả định</span>
        </div>
        <div className="holiday-card-grid">
          {visible.map((pkg, i) => {
            const price = quote(pkg, applied);
            return (
              <Reveal className={`holiday-card postcard-card postcard-tilt-${i % 3}`} key={pkg.id}>
                <CinematicDestinationLink
                  to={`/holidays/${pkg.id}?${configParams(applied)}`}
                  image={pkg.image} city={pkg.city}
                  className="holiday-card-image"
                  aria-label={`Xem gói kỳ nghỉ ${pkg.city}`}
                >
                  <DestinationPhoto pkg={pkg} />
                  <DestinationStamp pkg={pkg} />
                  <TravelSticker kind={holidaySticker(pkg)} size={86} className="postcard-card-sticker" />
                  <span className="holiday-duration">
                    {pkg.nights + 1} ngày · {pkg.nights} đêm
                  </span>
                  <span className="holiday-image-arrow">
                    <Arrow />
                  </span>
                </CinematicDestinationLink>
                <div className="holiday-card-body">
                  <HolidaySocialProof social={pkg.social} compact />
                  <div className="holiday-card-eyebrow">
                    <span>{pkg.accent}</span>
                    <span>BƯU THIẾP {String(i + 1).padStart(2, "0")}</span>
                  </div>
                  <h3>
                    <CinematicDestinationLink to={`/holidays/${pkg.id}?${configParams(applied)}`} image={pkg.image} city={pkg.city}>
                      {pkg.city}
                    </CinematicDestinationLink>
                  </h3>
                  <p className="holiday-card-line">{pkg.short}</p>
                  <p className="postcard-card-route">{ORIGINS[applied.origin]} <span aria-hidden="true">→</span> {pkg.city}</p>
                  <div className="holiday-inclusions">
                    <span>✈ Vé khứ hồi</span>
                    <span>⌂ {pkg.nights} đêm nghỉ</span>
                    <span>☼ Bữa sáng</span>
                  </div>
                  <div className="holiday-savings">
                    Ưu đãi mẫu: −{currency(price.discount)} / gói
                  </div>
                  <div className="holiday-card-price">
                    <div>
                      <small>Giá minh họa theo lựa chọn</small>
                      <div>
                        <PriceLabel value={price.perPerson} />
                      </div>
                    </div>
                    <Link
                      to={`/holidays/${pkg.id}?${configParams(applied)}`}
                      aria-label={`Chi tiết ${pkg.city}`}
                    >
                      <Arrow />
                    </Link>
                  </div>
                </div>
              </Reveal>
            );
          })}
        </div>
        {!visible.length && (
          <div className="holiday-empty">
            <span aria-hidden="true">⌁</span>
            <h3>Chưa có kỳ nghỉ phù hợp bộ lọc.</h3>
            <p>Thử đổi điểm đến, phong cách hoặc ngân sách.</p>
            <button
              className="holiday-primary"
              onClick={() => {
                setCategory("Tất cả");
                setBudget("all");
                setQuery("");
                setParams(configParams(applied));
              }}
            >
              Xem tất cả gói kỳ nghỉ <Arrow />
            </button>
          </div>
        )}
        <p className="holiday-fineprint">
          Các gói kỳ nghỉ, nơi lưu trú và mức giảm giá là dữ liệu minh họa. Chưa kiểm
          tra chuyến bay, phòng trống hoặc ưu đãi thực tế. Giá mỗi khách được
          chia từ tổng gói; xem chi tiết để điều chỉnh phòng và dịch vụ.
        </p>
      </section>
      <section className="holiday-feature holiday-container">
        <Reveal className="holiday-feature-inner">
          <div className="holiday-feature-photo">
            <DestinationPhoto pkg={featured} />
            <span>
              BỚT LO TOAN.
              <br />
              <em>Thêm trải nghiệm.</em>
            </span>
          </div>
          <div className="holiday-feature-copy">
            <p className="holiday-kicker">NIỀM VUI KHI ĐI CÙNG NHAU</p>
            <h2>
              Gom những điều cần.
              <br />
              <em>Thêm những điều thích.</em>
            </h2>
            <p>
              Một chuyến bay, một nơi dừng chân và những ngày thuộc về bạn. Tự
              chọn phòng, xem ngày gần kề và thêm đưa đón khi cần.
            </p>
            <div className="holiday-feature-points">
              <div>
                <span>01</span>
                <p>
                  <strong>Mọi khoản đều rõ</strong>Vé, phòng, ưu đãi và dịch vụ
                  thêm được tách trong bảng giá.
                </p>
              </div>
              <div>
                <span>02</span>
                <p>
                  <strong>Thử nhiều lựa chọn</strong>Đổi ngày, số khách hoặc
                  loại phòng để so sánh tổng tiền.
                </p>
              </div>
            </div>
            <Link
              className="holiday-outline"
              to={`/holidays/phuquoc?${configParams(applied)}`}
            >
              Khám phá kỳ nghỉ trên đảo <Arrow />
            </Link>
          </div>
        </Reveal>
      </section>
      <section className="holiday-how holiday-container">
        <p className="holiday-kicker">BA BƯỚC CHO MỘT KỲ NGHỈ</p>
        <h2>
          Kỳ nghỉ gần hơn <em>bạn nghĩ.</em>
        </h2>
        <div>
          {[
            [
              "01",
              "Chọn nơi muốn đến",
              "Tìm một gói kỳ nghỉ theo điểm đến và nhịp đi của bạn.",
            ],
            [
              "02",
              "Điều chỉnh theo ý mình",
              "Chọn ngày đi, số khách, phòng và dịch vụ thêm.",
            ],
            [
              "03",
              "Xem kế hoạch trọn vẹn",
              "Kiểm tra tổng giá mẫu và tải kế hoạch để tham khảo.",
            ],
          ].map(([n, title, body]) => (
            <article key={n}>
              <TravelSticker kind={n === "01" ? "camera" : n === "02" ? "suitcase" : "ticket"} size={94} />
              <span>{n}</span>
              <h3>{title}</h3>
              <p>{body}</p>
            </article>
          ))}
        </div>
      </section>
      <HolidayFooter />
    </div>
  );
}
export function HolidayDetail() {
  const state = useCatalog();
  if (state.loading || state.error) return <CatalogState state={state} />;
  return <HolidayDetailContent PACKAGES={state.packages} />;
}
function HolidayGuestReviews({ packageId }) {
  const state = useCommerce(`/holidays/${packageId}/reviews`, 0);
  return <section className="holiday-detail-section holiday-guest-reviews" aria-label="Đánh giá gói kỳ nghỉ">
    <p className="holiday-kicker">CẢM NHẬN CỦA KHÁCH</p>
    <h2>Khách đã đi <em>kể lại.</em></h2>
    {state.error ? <p role="alert">Chưa tải được đánh giá. <button type="button" onClick={state.reload}>Thử lại</button></p> :
      !state.data ? <p>Đang tải đánh giá…</p> : !state.data.length ? <p>Chưa có đánh giá từ khách đã trải nghiệm gói kỳ nghỉ này.</p> :
      <div className="holiday-guest-grid">{state.data.map((item, index) => <article key={`${item.createdAt}-${index}`}>
        <strong><span aria-hidden="true">★</span> {item.rating}/5</strong><small>Khách đã trải nghiệm · {new Date(item.createdAt).toLocaleDateString("vi-VN")}</small>
        <p>{item.comment}</p><small>Lưu trú: {item.stayRating}/5</small>
      </article>)}</div>}
  </section>;
}
function HolidayDetailContent({ PACKAGES }) {
  const { user } = useAuth();
  const [saveBusy, setSaveBusy] = useState(false);
  const [saveMessage, setSaveMessage] = useState("");
  const location = useLocation();
  const { id } = useParams();
  const pkg = PACKAGES.find((p) => p.id === id);
  const [params, setParams] = useSearchParams();
  const cinematic = useCinematicMotion();
  const reduced = useReducedMotion() || !cinematic;
  const routeConfig = () => {
    const c = configFrom(params);
    return pkg?.airport === c.origin
      ? {
          ...c,
          origin: c.origin === "HAN" ? "SGN" : "HAN",
        }
      : c;
  };
  const [config, setConfig] = useState(routeConfig);
  const [error, setError] = useState("");
  const [photoIndex, setPhotoIndex] = useState(0);
  const dialog = useRef(null);
  const openButton = useRef(null);
  useEffect(() => {
    setConfig(routeConfig());
    setError("");
  }, [id, params]);
  useEffect(() => {
    document.title = `${pkg ? `Gói kỳ nghỉ ${pkg.city}` : "Không tìm thấy gói kỳ nghỉ"} — Kỳ nghỉ AEROVA`;
  }, [pkg]);
  if (!pkg)
    return (
      <div className="holidays-page holiday-not-found">
        <p className="holiday-kicker">KỲ NGHỈ AEROVA</p>
        <h1 id="page-heading" tabIndex={-1}>
          Chưa tìm thấy gói kỳ nghỉ này.
        </h1>
        <p>Hãy khám phá các kỳ nghỉ đang có trong bản thử.</p>
        <Link className="holiday-primary" to="/holidays">
          Xem tất cả gói kỳ nghỉ <Arrow />
        </Link>
      </div>
    );
  const validation = validateConfig(config);
  const price = validation ? null : quote(pkg, config);
  const backParams = configParams({
    ...config,
    date: validDate(config.date) ? config.date : defaultDate(),
  });
  function update(patch) {
    setConfig((c) => ({
      ...c,
      ...patch,
    }));
    setError("");
  }
  function changeAdults(value) {
    update({
      adults: value,
      rooms: Math.max(Math.ceil(value / 2), Math.min(config.rooms, value)),
    });
  }
  function review(e) {
    e?.preventDefault();
    if (validation) {
      setError(validation);
      return;
    }
    setParams(configParams(config), {
      replace: true,
      preventScrollReset: true,
    });
    dialog.current?.showModal();
  }
  function close() {
    dialog.current?.close();
    openButton.current?.focus({
      preventScroll: true,
    });
  }
  async function saveToAccount() {
    setSaveBusy(true);
    setSaveMessage("");
    try {
      await api("/account/plans", "POST", {
        packageId: pkg.id,
        config,
      });
      setSaveMessage(
        "Đã lưu kế hoạch vào tài khoản. Giá được tính lại và lưu bởi hệ thống.",
      );
    } catch (e) {
      setSaveMessage(e.message);
    } finally {
      setSaveBusy(false);
    }
  }
  function download() {
    if (!price) return;
    const content = `KỲ NGHỈ AEROVA — KẾ HOẠCH THAM KHẢO\nBẢN MINH HỌA — CHƯA ĐẶT VÉ/PHÒNG, CHƯA THANH TOÁN\n\n${pkg.city} · ${pkg.nights + 1} ngày ${pkg.nights} đêm\n${ORIGINS[config.origin]} → ${pkg.city}\n${config.date} → ${price.returnDate}\n${config.adults} người lớn / ${config.rooms} phòng ${config.room === "premium" ? "nâng hạng" : "tiêu chuẩn"}\n\nVé khứ hồi: ${currency(price.flights)}\nPhòng và bữa sáng: ${currency(price.stay)}\nĐưa đón: ${currency(price.transfer)}\nGiảm giá mẫu: -${currency(price.discount)}\nTỔNG GIÁ MẪU: ${currency(price.total)}\nGiá đã gồm thuế/phí giả định. Không phải báo giá hoặc xác nhận dịch vụ.\n\nNơi lưu trú: ${pkg.stay} (tên giả định, chưa có nhà cung cấp).\nLịch bay, địa chỉ khách sạn, hành lý và điều kiện đổi/hủy cần xác nhận khi kết nối dịch vụ thật.\n`;
    const blob = new Blob(["\uFEFF", content], {
      type: "text/plain;charset=utf-8",
    });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = `aerova-ke-hoach-${pkg.id}.txt`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
  }
  const nearby = Array.from(
    {
      length: 5,
    },
    (_, i) =>
      addDays(validDate(config.date) ? config.date : defaultDate(), i - 2),
  ).filter(validDate);
  return (
    <div className="holidays-page holiday-detail holiday-journal-detail">
      <div className="holiday-container">
        <nav className="holiday-breadcrumb" aria-label="Đường dẫn">
          <Link to={`/holidays?${backParams}`}>Kỳ nghỉ</Link>
          <span>/</span>
          <span>{pkg.city}</span>
        </nav>
        <div className="holiday-detail-heading">
          <div>
            <p className="holiday-kicker">
              {pkg.accent} / {pkg.nights + 1} NGÀY {pkg.nights} ĐÊM
            </p>
            <h1 id="page-heading" tabIndex={-1}>
              {pkg.city}
              <em>, chờ bạn.</em>
            </h1>
            <p>{pkg.title}</p>
            <HolidaySocialProof social={pkg.social} />
          </div>
          <div className="postcard-detail-mementos"><TravelSticker kind={holidaySticker(pkg)} size={105} /><DemoNote /></div>
        </div>
        <div className="holiday-detail-photo">
          <DestinationPhoto
            pkg={{
              ...pkg,
              image: pkg.gallery[photoIndex] || pkg.image,
            }}
            priority
          />
          <DestinationStamp pkg={pkg} className="postcard-detail-stamp" />
          <span>
            {pkg.city}, Việt Nam{" "}
            <span>Ảnh điểm đến · Không phải ảnh nơi lưu trú trong gói</span>
          </span>
        </div>
        <HolidayPhotoCredit image={pkg.gallery[photoIndex] || pkg.image} />
        {pkg.gallery.length > 1 && (
          <div
            className="holiday-gallery"
            role="group"
            aria-label="Ảnh điểm đến"
          >
            {pkg.gallery.map((photo, index) => (
              <button
                key={photo}
                aria-pressed={photoIndex === index}
                onClick={() => setPhotoIndex(index)}
                aria-label={`Xem ảnh ${index + 1} của ${pkg.city}`}
              >
                <img src={photo} alt="" />
                <span>Góc nhìn 0{index + 1}</span>
              </button>
            ))}
          </div>
        )}
        <div className="holiday-detail-grid">
          <div className="holiday-detail-main">
            <div className="holiday-detail-tabs">
              <a href="#holiday-overview">Tổng quan</a>
              <a href="#holiday-stay">Nơi lưu trú</a>
              <a href="#holiday-itinerary">Lịch trình</a>
              <a href="#holiday-conditions">Điều kiện</a>
            </div>
            <section id="holiday-overview" className="holiday-detail-section">
              <p className="holiday-kicker">KỲ NGHỈ CỦA RIÊNG BẠN</p>
              <h2>{pkg.short}</h2>
              <p>{pkg.description}</p>
              <div className="holiday-included-grid">
                <div>
                  <span>✈</span>
                  <strong>Vé máy bay khứ hồi</strong>
                  <small>
                    {config.origin} ⇄ {pkg.airport} · Hạng phổ thông mẫu
                  </small>
                </div>
                <div>
                  <span>⌂</span>
                  <strong>{pkg.nights} đêm lưu trú</strong>
                  <small>Phòng 2 người lớn · Gồm bữa sáng mẫu</small>
                </div>
                <div>
                  <span>☼</span>
                  <strong>Tự do khám phá</strong>
                  <small>Lịch trình gợi ý · Không có tour kèm theo</small>
                </div>
              </div>
              <p className="holiday-fineprint">
                Giờ bay, hãng khai thác và hành lý chưa được xác định. Bản mô
                phỏng chưa kết nối kho vé hoặc phòng.
              </p>
            </section>
            <section id="holiday-stay" className="holiday-detail-section">
              <p className="holiday-kicker">NÁN LẠI THÊM MỘT CHÚT</p>
              <h2>
                Một nơi để <em>nghỉ ngơi.</em>
              </h2>
              <div className="holiday-stay-card">
                <div className="holiday-stay-mark" aria-hidden="true">
                  <TravelSticker kind="suitcase" size={90} />
                  <span>
                    AEROVA
                    <br />
                    GỢI Ý NƠI LƯU TRÚ
                  </span>
                </div>
                <div>
                  <span className="holiday-small-label">
                    NƠI LƯU TRÚ GIẢ ĐỊNH
                  </span>
                  <h3>{pkg.stay}</h3>
                  <p>
                    {pkg.stayNote}. Tên và tiện ích dùng để minh họa lựa chọn
                    gói kỳ nghỉ, chưa có địa chỉ khách sạn hoặc đối tác xác nhận.
                  </p>
                  <a
                    href={`https://www.google.com/maps/search/?api=1&query=${encodeURIComponent(pkg.coords)}`}
                    target="_blank"
                    rel="noreferrer"
                  >
                    Xem khu vực {pkg.city} trên bản đồ ↗
                  </a>
                </div>
              </div>
              <div
                className="holiday-room-options"
                role="group"
                aria-label="Loại phòng"
              >
                {[
                  [
                    "standard",
                    "Phòng tiêu chuẩn",
                    "Một giường đôi hoặc hai giường đơn",
                  ],
                  [
                    "premium",
                    "Phòng nâng hạng",
                    "Ý tưởng phòng rộng hơn, thêm không gian nghỉ ngơi",
                  ],
                ].map(([value, title, note]) => (
                  <button
                    key={value}
                    aria-pressed={config.room === value}
                    onClick={() =>
                      update({
                        room: value,
                      })
                    }
                  >
                    <span className="holiday-radio" />
                    <span>
                      <strong>{title}</strong>
                      <small>{note}</small>
                      <b>
                        {value === "standard"
                          ? "Đã tính trong giá gói"
                          : `+${currency(pkg.roomUpgrade)} / phòng / đêm`}
                      </b>
                    </span>
                  </button>
                ))}
              </div>
            </section>
            <section id="holiday-itinerary" className="holiday-detail-section">
              <p className="holiday-kicker">NHỮNG NGÀY ĐÁNG NHỚ</p>
              <h2>
                Những ngày <em>của riêng bạn.</em>
              </h2>
              <p className="postcard-journal-note">Từng ngày, một trang nhớ. Ảnh gợi mở từ điểm đến; lịch trình được mô tả bên dưới.</p>
              <ol className="holiday-itinerary postcard-diary">
                {pkg.itinerary.map((line, i) => (
                  <motion.li key={line} initial={reduced ? false : { opacity: 0, x: -20 }} whileInView={{ opacity: 1, x: 0 }} viewport={{ once: true, amount: .45 }} transition={{ duration: .55 }}>
                    <div className="postcard-day-photo"><img src={pkg.gallery[i % pkg.gallery.length] || pkg.image} alt={`Ảnh gợi mở ${pkg.city}`} loading="lazy" /><span aria-hidden="true">NGÀY {String(i + 1).padStart(2, "0")}</span></div>
                    <div className="postcard-day-content">
                      <TravelSticker kind={i === 0 ? "car" : i === pkg.itinerary.length - 1 ? "ticket" : holidaySticker(pkg)} size={62} />
                      <strong>
                        Ngày {i + 1}
                        {validDate(config.date)
                          ? ` · ${displayDate(addDays(config.date, i))}`
                          : ""}
                      </strong>
                      <p>{line}</p>
                    </div>
                  </motion.li>
                ))}
              </ol>
            </section>
            <HolidayGuestReviews packageId={pkg.id} />
            <section id="holiday-conditions" className="holiday-detail-section">
              <p className="holiday-kicker">THÔNG TIN CẦN BIẾT</p>
              <h2>
                Rõ ràng trước <em>mỗi chuyến đi.</em>
              </h2>
              <div className="holiday-conditions">
                {[
                  [
                    "Giá gói kỳ nghỉ đang bao gồm những gì?",
                    `Bảng giá mẫu gồm vé khứ hồi, ${pkg.nights} đêm phòng và bữa sáng. Thuế, phí giả định đã gộp trong các khoản. Đưa đón chỉ tính khi bạn chọn; chi phí ăn uống khác, tour và hành lý mua thêm chưa bao gồm.`,
                  ],
                  [
                    "Mức giảm giá và phụ thu áp dụng thế nào?",
                    `Giảm mẫu ${currency(pkg.discount)} cho toàn bộ gói, không phải mỗi khách. Ngày khởi hành thứ Sáu hoặc thứ Bảy có phụ thu mẫu 250.000₫/khách. Phòng nâng hạng tính theo phòng/đêm. Đây là quy tắc mô phỏng, không phải ưu đãi từ hãng hoặc khách sạn.`,
                  ],
                  [
                    "Có thể đổi, hủy hoặc thanh toán không?",
                    "Bạn có thể tạo đơn và thanh toán mô phỏng, giữ giá 30 phút. Hủy đơn chưa thanh toán hoặc hoàn đủ tiền mô phỏng trước ngày khởi hành. Muốn đổi cấu hình, hãy hủy theo điều kiện rồi tạo đơn mới. Chưa phát hành vé/phòng hoặc thu tiền thật.",
                  ],
                  [
                    "Đi cùng trẻ em hoặc nhóm đông hơn thì sao?",
                    "Bản thử hiện hỗ trợ 1–6 người lớn, tối đa 3 phòng và tối đa 2 người lớn/phòng. Chưa mô phỏng giá trẻ em, giường phụ hoặc nhóm đông hơn.",
                  ],
                ].map(([q, a]) => (
                  <details key={q}>
                    <summary>
                      {q}
                      <span aria-hidden="true">+</span>
                    </summary>
                    <p>{a}</p>
                  </details>
                ))}
              </div>
            </section>
          </div>
          <aside className="holiday-booking-column">
            <form
              id="holiday-config"
              className="holiday-booking"
              onSubmit={review}
            >
              <div className="postcard-booking-top"><p className="holiday-kicker">HÀNH TRÌNH TIẾP THEO</p><TravelSticker kind="ticket" size={58} /></div>
              <h2>
                Kỳ nghỉ theo <em>ý bạn.</em>
              </h2>
              <div className="holiday-booking-fields">
                <label>
                  Khởi hành từ
                  <select
                    aria-label="Khởi hành từ"
                    value={config.origin}
                    onChange={(e) =>
                      update({
                        origin: e.target.value,
                      })
                    }
                  >
                    {Object.entries(ORIGINS)
                      .filter(([code]) => code !== pkg.airport)
                      .map(([code, name]) => (
                        <option value={code} key={code}>
                          {name}
                        </option>
                      ))}
                  </select>
                </label>
                <label>
                  Ngày khởi hành
                  <input
                    aria-label="Ngày khởi hành"
                    type="date"
                    required
                    min={today()}
                    max={addDays(today(), 180)}
                    value={config.date}
                    onChange={(e) =>
                      update({
                        date: e.target.value,
                      })
                    }
                  />
                </label>
                <label>
                  Người lớn
                  <select
                    aria-label="Người lớn"
                    value={config.adults}
                    onChange={(e) => changeAdults(Number(e.target.value))}
                  >
                    {[1, 2, 3, 4, 5, 6].map((n) => (
                      <option key={n} value={n}>
                        {n} người lớn
                      </option>
                    ))}
                  </select>
                </label>
                <label>
                  Số phòng
                  <select
                    aria-label="Số phòng"
                    value={config.rooms}
                    onChange={(e) =>
                      update({
                        rooms: Number(e.target.value),
                      })
                    }
                  >
                    {[1, 2, 3].map((n) => (
                      <option
                        key={n}
                        value={n}
                        disabled={n * 2 < config.adults || n > config.adults}
                      >
                        {n} phòng
                      </option>
                    ))}
                  </select>
                </label>
              </div>
              <div className="holiday-date-hint">
                {validDate(config.date) ? (
                  <>
                    Ngày về / trả phòng:{" "}
                    <strong>
                      {displayDate(addDays(config.date, pkg.nights))}
                    </strong>{" "}
                    · {pkg.nights} đêm
                  </>
                ) : (
                  "Chọn ngày để xem giá mẫu."
                )}
              </div>
              <div className="holiday-date-picker">
                <span>
                  Thử ngày gần kề <small>giá mẫu / khách</small>
                </span>
                <div>
                  {nearby.map((date) => {
                    const candidate = {
                      ...config,
                      date,
                    };
                    const value = validateConfig(candidate)
                      ? null
                      : quote(pkg, candidate);
                    return (
                      <button
                        key={date}
                        type="button"
                        aria-pressed={config.date === date}
                        onClick={() =>
                          update({
                            date,
                          })
                        }
                      >
                        <span>{displayDate(date)}</span>
                        <strong>
                          {value
                            ? `${(value.perPerson / 1000000).toFixed(2)}tr`
                            : "—"}
                        </strong>
                      </button>
                    );
                  })}
                </div>
              </div>
              <label className="holiday-transfer">
                <input
                  type="checkbox"
                  checked={config.transfer}
                  onChange={(e) =>
                    update({
                      transfer: e.target.checked,
                    })
                  }
                />
                <span>
                  <strong>Thêm đưa đón sân bay</strong>
                  <small>
                    Hai chiều · {currency(pkg.transfer)} / xe tối đa 3 khách
                    <br />
                    Tự tính số xe theo số người lớn.
                  </small>
                </span>
              </label>
              {price ? (
                <div className="holiday-price-breakdown" aria-live="polite">
                  <div>
                    <span>Vé khứ hồi · {config.adults} khách</span>
                    <strong>{currency(price.flights)}</strong>
                  </div>
                  <div>
                    <span>
                      {config.rooms} phòng{" "}
                      {config.room === "premium" ? "nâng hạng" : "tiêu chuẩn"} ×{" "}
                      {pkg.nights} đêm
                    </span>
                    <strong>{currency(price.stay)}</strong>
                  </div>
                  {price.transfer > 0 && (
                    <div>
                      <span>Đưa đón · {Math.ceil(config.adults / 3)} xe</span>
                      <strong>{currency(price.transfer)}</strong>
                    </div>
                  )}
                  <div className="holiday-discount-row">
                    <span>Ưu đãi gói kỳ nghỉ mẫu</span>
                    <strong>−{currency(price.discount)}</strong>
                  </div>
                  <div className="holiday-total">
                    <span>
                      Tổng giá minh họa<small>Đã gồm thuế, phí giả định</small>
                    </span>
                    <strong data-testid="holiday-total">
                      {currency(price.total)}
                    </strong>
                  </div>
                  <p className="holiday-per-person">
                    Khoảng {currency(price.perPerson)} / khách
                  </p>
                </div>
              ) : (
                <p className="holiday-error" role="alert">
                  {validation}
                </p>
              )}
              {error && error !== validation && (
                <p className="holiday-error" role="alert">
                  {error}
                </p>
              )}
              <button
                className="holiday-primary"
                type="submit"
                ref={openButton}
              >
                Xem kế hoạch <Arrow />
              </button>
              <Link
                className="holiday-primary"
                to={`/holiday-checkout/${pkg.id}?${configParams(config)}`}
              >
                Đặt gói kỳ nghỉ & thanh toán mô phỏng <Arrow />
              </Link>
              <p className="holiday-booking-note">
                Đặt đơn mô phỏng · Không thu tiền thật
              </p>
            </form>
          </aside>
        </div>
      </div>
      <div className="holiday-mobile-bar">
        <div>
          <small>Tổng giá mẫu</small>
          <strong>
            {price ? currency(price.total) : "Chọn lại thông tin"}
          </strong>
        </div>
        <button
          onClick={() => {
            document.getElementById("holiday-config")?.scrollIntoView({
              behavior: reduced ? "instant" : "smooth",
              block: "start",
            });
            document.querySelector("#holiday-config input")?.focus({
              preventScroll: true,
            });
          }}
        >
          Chọn kỳ nghỉ <Arrow />
        </button>
      </div>
      <dialog
        ref={dialog}
        className="holiday-review"
        onCancel={() =>
          openButton.current?.focus({
            preventScroll: true,
          })
        }
      >
        <button
          className="holiday-dialog-close"
          onClick={close}
          aria-label="Đóng kế hoạch"
        >
          ×
        </button>
        <DemoNote />
        <h2>
          Kỳ nghỉ của bạn,
          <br />
          <em>đã thành hình.</em>
        </h2>
        <p className="holiday-review-destination">
          {ORIGINS[config.origin]} → {pkg.city}
        </p>
        {price && (
          <>
            <p>
              {displayDate(config.date)} – {displayDate(price.returnDate)} ·{" "}
              {config.adults} người lớn · {config.rooms} phòng{" "}
              {config.room === "premium" ? "nâng hạng" : "tiêu chuẩn"}
            </p>
            <div className="holiday-review-total">
              <span>Tổng giá mẫu</span>
              <strong>{currency(price.total)}</strong>
            </div>
          </>
        )}
        <p className="holiday-fineprint">
          Đây là kế hoạch tham khảo. Chưa có dịch vụ được giữ chỗ, chưa phát
          hành vé và chưa thanh toán.
        </p>
        <Link
          className="holiday-primary"
          to={`/holiday-checkout/${pkg.id}?${configParams(config)}`}
        >
          Đặt gói kỳ nghỉ & thanh toán mô phỏng <Arrow />
        </Link>
        {user ? (
          <button
            className="holiday-primary"
            onClick={saveToAccount}
            disabled={saveBusy}
          >
            {saveBusy ? "Đang lưu…" : "Lưu vào tài khoản"}
          </button>
        ) : (
          <Link
            className="holiday-primary"
            to="/login"
            state={{
              from: location.pathname + "?" + configParams(config),
            }}
          >
            Đăng nhập để lưu kế hoạch
          </Link>
        )}
        {saveMessage && (
          <p role="status">
            {saveMessage} <Link to="/saved">Xem kỳ nghỉ đã lưu</Link>
          </p>
        )}
        <button className="holiday-primary" onClick={download}>
          Tải kế hoạch (.txt) <span aria-hidden="true">↓</span>
        </button>
        <button className="holiday-review-back" onClick={close}>
          Tiếp tục điều chỉnh
        </button>
      </dialog>
      <HolidayFooter />
    </div>
  );
}
