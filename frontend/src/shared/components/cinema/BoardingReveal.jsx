import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { useCinematicMotion } from "../../context/CinematicContext.jsx";
import Icon from "../Icon.jsx";

/** Chỉ mở boarding pass khi trạng thái server đã xác nhận; mỗi đơn hiện một lần mỗi phiên. */
export default function BoardingReveal({ id, confirmed, title = "VÉ ĐIỆN TỬ CỦA BẠN", children }) {
  const enabled = useCinematicMotion();
  const key = `aerova.boarding.${id}`;
  const [unseen, setUnseen] = useState(() => { try { return !sessionStorage.getItem(key); } catch { return true; } });
  const reveal = confirmed && unseen && enabled;
  useEffect(() => {
    if (!confirmed) return;
    const timer = setTimeout(() => {
      try { sessionStorage.setItem(key, "seen"); } catch { /* Vé vẫn xem được khi không có sessionStorage. */ }
      // Gỡ phong bì sau khi mở để bật lại chuyển động không phát lại hiệu ứng của đơn này.
      setUnseen(false);
    }, enabled ? 1800 : 0);
    return () => clearTimeout(timer);
  }, [confirmed, key, enabled]);
  return <div className={`cinema-boarding ${reveal ? "is-revealing" : ""} ${confirmed ? "is-confirmed" : ""}`}>
    {reveal && <div className="cinema-envelope" aria-hidden="true"><div className="cinema-envelope-flap" /><span><Icon name="plane" size={26} /> AEROVA</span><small>AN TÂM TRÊN MỖI HÀNH TRÌNH</small></div>}
    <motion.div className="cinema-boarding-ticket" initial={reveal ? { opacity: 0, y: 85, rotateX: -12, scale: .965 } : false}
      animate={{ opacity: 1, y: 0, rotateX: 0, scale: 1 }} transition={{ duration: enabled ? .95 : 0, delay: reveal ? .35 : 0, ease: [.22,1,.36,1] }}>
      {confirmed && <div className="cinema-issued-banner"><span><Icon name="ticket" size={17} /> {title}</span><span className="cinema-confirmation-stamp">✓ ĐÃ XÁC NHẬN</span></div>}
      {children}
    </motion.div>
  </div>;
}
