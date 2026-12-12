import { motion } from "framer-motion";
import { useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";

/** Bảng sân bay cá nhân: chỉ lật ký tự khi giá trị thực thay đổi. */
export default function DepartureBoard({ value }) {
  const enabled = useCinematicMotion();
  return <span className="cinema-departure-board" aria-label={value}>
    {[...String(value)].map((letter, index) => <span className={`cinema-board-cell ${letter === " " ? "is-space" : ""}`} key={index} aria-hidden="true"><motion.span key={letter}
      initial={enabled ? { rotateX: -90, opacity: .4 } : false} animate={{ rotateX: 0, opacity: 1 }} transition={{ duration: enabled ? .5 : 0, delay: enabled ? Math.min(index * .025, .4) : 0 }}>{letter}</motion.span></span>)}
  </span>;
}
