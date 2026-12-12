import { useEffect, useMemo, useRef, useState } from "react";
import { AnimatePresence, motion } from "framer-motion";
import { CinematicDestinationLink, useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";
import { configParams, displayDate } from "../../../shared/data/holidays.js";
import { postcardConfig, postcardDestinations } from "../../../shared/data/postcardTour.js";
import useInViewAnimation from "../../../shared/hooks/useInViewAnimation.js";
import TravelSticker, { holidaySticker } from "../../../shared/components/illustrations/TravelSticker.jsx";
import RollingSuitcase from "../../../shared/components/illustrations/RollingSuitcase.jsx";
import { DestinationPhoto, DestinationStamp } from "./HolidayDestinationVisuals.jsx";

/** Carousel dùng catalog hiện tại: mỗi vùng một combo, đồng bộ ảnh, tem, tuyến và liên kết đặt. */
export default function HolidayPostcardHero({ packages, config }) {
  const enabled = useCinematicMotion(), root = useRef(null);
  const tour = useMemo(() => postcardDestinations(packages), [packages]);
  const tourKey = tour.map(pkg => pkg.id).join("|");
  const [activeId, setActiveId] = useState(() => tour[0]?.id);
  const [paused, setPaused] = useState(false), [hovered, setHovered] = useState(false), [focused, setFocused] = useState(false);
  const visible = useInViewAnimation(root, enabled);
  const index = Math.max(0, tour.findIndex(pkg => pkg.id === activeId));
  const featured = tour[index], booking = featured && postcardConfig(featured, config);
  const playing = enabled && visible && !paused && !hovered && !focused && tour.length > 1;

  // Chờ 5 giây đầy đủ sau mỗi lần đổi cảnh hoặc tiếp tục; tab ẩn, ngoài màn hình, hover/focus đều dừng.
  useEffect(() => {
    if (!playing) return;
    const timer = setTimeout(() => setActiveId(tour[(index + 1) % tour.length].id), 5000);
    return () => clearTimeout(timer);
  }, [playing, index, tourKey]);
  // Tải trước hai ảnh cạnh cảnh hiện tại; không tải toàn bộ album lớn cùng lúc.
  useEffect(() => {
    if (!featured) return;
    for (const direction of [-1, 1]) {
      const image = new Image();
      image.src = tour[(index + direction + tour.length) % tour.length].image;
    }
  }, [index, tourKey]);
  function move(direction) {
    if (tour.length > 1) setActiveId(tour[(index + direction + tour.length) % tour.length].id);
  }
  function toggle() {
    if (paused) { setFocused(false); setHovered(false); }
    setPaused(value => !value);
  }
  if (!featured || !booking) return null;
  const number = String(index + 1).padStart(2, "0"), total = String(tour.length).padStart(2, "0");
  const light = featured.tags?.includes("Thiên nhiên") ? "#b2d1b2" : featured.tags?.includes("Biển") ? "#b6d8d3" : "#e4c3a0";
  return <section ref={root} className="holiday-hero postcard-tour" aria-label="Bưu thiếp các điểm đến" aria-roledescription="trình chiếu"
    data-city={featured.city} data-playing={playing} style={{ "--postcard-light": light }}
    onFocusCapture={() => setFocused(true)} onBlurCapture={e => { if (!e.currentTarget.contains(e.relatedTarget)) setFocused(false); }}>
    <AnimatePresence initial={false}>
      <motion.div key={featured.id} className="holiday-tour-backdrop" aria-hidden="true" initial={enabled ? { opacity: 0 } : false} animate={{ opacity: 1 }} exit={{ opacity: 0 }} transition={{ duration: enabled ? .8 : 0 }}><DestinationPhoto pkg={featured} priority /></motion.div>
    </AnimatePresence>
    <div className="holiday-hero-shade" /><div className="postcard-tour-glow" aria-hidden="true" />
    <div className="cinema-holiday-light" aria-hidden="true" /><div className="cinema-holiday-clouds" aria-hidden="true" />
    <div className="holiday-hero-content">
      <p className="holiday-kicker">KỲ NGHỈ AEROVA / NHẬT KÝ HÀNH TRÌNH</p>
      <h1 id="page-heading" tabIndex={-1}>Gom một chút nắng,<br /><em>mang về thật nhiều nhớ.</em></h1>
      <p>Một tấm vé, một nơi dừng chân, những ngày của riêng bạn.<br />Mở một bưu thiếp. Bắt đầu một kỷ niệm.</p>
      <a className="postcard-explore" href="#holiday-results">Chọn kỳ nghỉ của bạn <span>↘</span></a>
      <div className="postcard-hero-note postcard-rolling-note"><RollingSuitcase airport={featured.airport} /><span>Đi thêm một đoạn,<br /><em>nhớ thêm một nơi.</em></span></div>
      <span className="holiday-demo">BẢN TRẢI NGHIỆM · GIÁ MINH HỌA</span>
    </div>
    <div className="postcard-hero-stack" onMouseEnter={() => setHovered(true)} onMouseLeave={() => setHovered(false)}>
      <div className="postcard-back postcard-back-one" aria-hidden="true" /><div className="postcard-back postcard-back-two" aria-hidden="true" />
      <CinematicDestinationLink className="postcard-featured" to={`/holidays/${featured.id}?${configParams(booking)}`} image={featured.image} city={featured.city} aria-label={`Mở bưu thiếp ${featured.city}`}>
        <span className="postcard-tape" aria-hidden="true" />
        <motion.img key={featured.id} src={featured.image} alt={`Khung cảnh ${featured.city}`} width="1800" height="1200" fetchPriority="high"
          initial={enabled ? { opacity: .2, scale: 1.025 } : false} animate={{ opacity: 1, scale: 1 }} transition={{ duration: enabled ? .65 : 0 }}
          onError={e => { e.currentTarget.onerror = null; e.currentTarget.src = featured.airport === "DLI" ? "/holidays/dalat-fallback.svg" : "/destinations/danang.svg"; }} />
        <motion.div key={`caption-${featured.id}`} className="postcard-featured-caption" initial={enabled ? { opacity: 0, y: 5 } : false} animate={{ opacity: 1, y: 0 }} transition={{ duration: enabled ? .35 : 0 }}><div><small>BƯU THIẾP / {number}</small><strong>{featured.city}</strong><span>{featured.short}</span></div><b aria-hidden="true">↗</b></motion.div>
      </CinematicDestinationLink>
      <DestinationStamp pkg={featured} className="postcard-hero-stamp" />
      <TravelSticker kind={holidaySticker(featured)} size={150} className="postcard-hero-sticker" />
      <div className="postcard-flight-tag"><span>{booking.origin} → {featured.airport}</span><small>{displayDate(booking.date)} · {booking.adults} khách</small></div>
      <div className="postcard-tour-controls" aria-label="Điều khiển bưu thiếp" onKeyDown={e => {
        if (e.key === "ArrowLeft" || e.key === "ArrowRight") { e.preventDefault(); move(e.key === "ArrowLeft" ? -1 : 1); }
        if (e.key === "Home" || e.key === "End") { e.preventDefault(); setActiveId(tour[e.key === "Home" ? 0 : tour.length - 1].id); }
      }}>
        <button type="button" aria-label="Bưu thiếp trước" disabled={tour.length < 2} onClick={() => move(-1)}>←</button>
        <span className="postcard-tour-counter" aria-label={`Điểm đến ${index + 1} trong ${tour.length}`}>{number}<i> / {total}</i></span>
        <button type="button" aria-label="Bưu thiếp tiếp theo" disabled={tour.length < 2} onClick={() => move(1)}>→</button>
        <button type="button" className="postcard-tour-pause" aria-label={!enabled ? "Tự chuyển cảnh đang tắt theo chế độ hiệu ứng" : paused ? "Tiếp tục tự chuyển bưu thiếp" : "Tạm dừng tự chuyển bưu thiếp"} aria-pressed={paused || !enabled} disabled={!enabled || tour.length < 2} onClick={toggle}>{paused || !enabled ? "▶" : "Ⅱ"}</button>
        <div className={`postcard-tour-progress ${playing ? "is-running" : ""}`} key={`${featured.id}-${playing}`} aria-hidden="true"><i /></div>
      </div>
    </div>
    <svg className="postcard-hero-thread" viewBox="0 0 600 160" fill="none" aria-hidden="true"><path d="M4 130C180 160 155 3 290 34S445 156 598 7" stroke="#e7dfc4" strokeOpacity=".4" strokeDasharray="5 8"/><path d="m587 12 10-8-2 14" stroke="#e7dfc4"/></svg>
    <div className="holiday-hero-caption" aria-live={paused || focused ? "polite" : "off"}><strong>{featured.city}</strong><span>{tour.length} điểm đến · {packages.filter(pkg => pkg.enabled !== false).length} gói kỳ nghỉ để khám phá</span></div>
  </section>;
}
