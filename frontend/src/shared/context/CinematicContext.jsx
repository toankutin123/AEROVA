import { createContext, useContext, useEffect, useRef, useState } from "react";
import { createPortal } from "react-dom";
import { Link, useLocation, useNavigate } from "react-router-dom";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";

const Cinema = createContext(null);
const savedMotion = () => { try { return localStorage.getItem("aerova.cinema-motion") !== "off"; } catch { return true; } };

/** Tùy chọn chuyển động và chuyển ảnh combo sang trang chi tiết; không can thiệp dữ liệu đặt chỗ. */
export function CinematicProvider({ children }) {
  const systemReduced = useReducedMotion();
  const [preferred, setPreferred] = useState(savedMotion);
  const [journey, setJourney] = useState(null);
  const enabled = preferred && !systemReduced;
  const navigate = useNavigate(), location = useLocation();
  const active = useRef(null);
  useEffect(() => {
    document.documentElement.dataset.cinema = enabled ? "on" : "off";
    return () => { delete document.documentElement.dataset.cinema; };
  }, [enabled]);
  useEffect(() => { if (!enabled) setJourney(null); }, [enabled]);
  useEffect(() => {
    if (!journey?.navigated) return;
    let frame, timer;
    const started = performance.now();
    const ready = () => {
      if (location.pathname !== journey.path) { setJourney(null); return; }
      const photo = document.querySelector(".holiday-detail-photo img");
      if ((photo?.complete && photo.naturalWidth) || performance.now() - started > 1800) {
        timer = setTimeout(() => setJourney(null), 100);
      } else frame = requestAnimationFrame(ready);
    };
    frame = requestAnimationFrame(ready);
    return () => { cancelAnimationFrame(frame); clearTimeout(timer); };
  }, [journey?.navigated, journey?.path, location.pathname]);
  // Dọn cảnh chuyển khi đổi trang hoặc ảnh không tải được.
  useEffect(() => { active.current = journey; }, [journey]);
  const begin = (event, to, image, city) => {
    if (!enabled || event.defaultPrevented || event.button !== 0 || event.metaKey || event.ctrlKey || event.shiftKey || event.altKey) return;
    const node = event.currentTarget.closest(".holiday-card")?.querySelector("img") || event.currentTarget.querySelector("img");
    if (!node) return;
    event.preventDefault();
    if (active.current) { setJourney(null); navigate(to); return; }
    const box = node.getBoundingClientRect();
    setJourney({ id: performance.now(), to, path: to.split("?")[0], image, city, box, navigated: false });
  };
  const toggle = () => setPreferred((value) => {
    try { localStorage.setItem("aerova.cinema-motion", value ? "off" : "on"); } catch { /* Trình duyệt hạn chế lưu trữ vẫn dùng được hiệu ứng. */ }
    return !value;
  });
  return <Cinema.Provider value={{ enabled, systemReduced, toggle, begin }}>
    {children}
    {createPortal(<AnimatePresence>{journey && <motion.div key={journey.id} className="cinema-destination-transition" aria-hidden="true"
      initial={{ top: journey.box.top, left: journey.box.left, width: journey.box.width, height: journey.box.height, borderRadius: 20, opacity: 1 }}
      animate={{ top: 0, left: 0, width: window.innerWidth, height: window.innerHeight, borderRadius: 0, opacity: 1 }}
      exit={{ opacity: 0, scale: 1.025, transition: { duration: .4 } }}
      transition={{ duration: .55, ease: [.22, 1, .36, 1] }}
      onAnimationComplete={(definition) => {
        // Exit cũng gọi callback; cảnh đã hủy không được điều hướng lại.
        if (definition?.opacity === 0 || journey.navigated) return;
        navigate(journey.to);
        setJourney((value) => value?.id === journey.id ? { ...value, navigated: true } : value);
      }}>
      <img src={journey.image} alt="" /><div className="cinema-transition-caption"><small>AEROVA / ĐIỂM ĐẾN TIẾP THEO</small><strong>{journey.city}</strong><span>Một khoảng trời mới đang mở ra.</span></div>
    </motion.div>}</AnimatePresence>, document.body)}
  </Cinema.Provider>;
}

export const useCinematicMotion = () => useContext(Cinema)?.enabled ?? false;
export function CinemaToggle() {
  const cinema = useContext(Cinema);
  if (!cinema) return null;
  return <button className="cinema-motion-toggle" type="button" disabled={cinema.systemReduced} onClick={cinema.toggle}
    aria-pressed={cinema.enabled} aria-label={cinema.systemReduced ? "Đang dùng chế độ giảm chuyển động của hệ thống" : cinema.enabled ? "Dừng hiệu ứng chuyển động" : "Bật hiệu ứng chuyển động"}
    title={cinema.systemReduced ? "Giảm chuyển động theo hệ thống" : cinema.enabled ? "Dừng hiệu ứng" : "Bật hiệu ứng"}>
    <svg viewBox="0 0 20 20" width="16" height="16" fill="none" stroke="currentColor" strokeWidth="1.5" aria-hidden="true">{cinema.enabled ? <><path d="M7 5v10M13 5v10" /></> : <path d="m7 4 8 6-8 6Z" />}</svg>
    <span>{cinema.systemReduced ? "Giảm chuyển động" : cinema.enabled ? "Hiệu ứng" : "Đã dừng"}</span>
  </button>;
}

export function CinematicDestinationLink({ to, image, city, onClick, children, ...props }) {
  const cinema = useContext(Cinema);
  return <Link {...props} to={to} onClick={(event) => { onClick?.(event); cinema?.begin(event, to, image, city); }}>{children}</Link>;
}
