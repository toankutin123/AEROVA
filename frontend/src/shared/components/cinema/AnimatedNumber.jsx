import { useEffect, useRef, useState } from "react";
import { useCinematicMotion } from "../../context/CinematicContext.jsx";

/** Nội suy số hiển thị; giá trị cuối cùng luôn là giá trị API đã cung cấp. */
export default function AnimatedNumber({ value, money = false }) {
  const target = Number(value) || 0;
  const enabled = useCinematicMotion();
  const [shown, setShown] = useState(target);
  const current = useRef(target), first = useRef(true);
  useEffect(() => {
    if (!enabled) { current.current = target; setShown(target); return; }
    const from = first.current ? 0 : current.current;
    first.current = false;
    let frame;
    const started = performance.now();
    const tick = (now) => {
      const p = Math.max(0, Math.min(1, (now - started) / 850));
      const number = from + (target - from) * (1 - Math.pow(1 - p, 3));
      current.current = number; setShown(number);
      if (p < 1) frame = requestAnimationFrame(tick);
    };
    frame = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frame);
  }, [target, enabled]);
  const format = (number) => Intl.NumberFormat("vi-VN").format(Math.round(number)) + (money ? "₫" : "");
  return <span className="cinema-number"><span aria-hidden="true">{format(shown)}</span><span className="sr-only">{format(target)}</span></span>;
}
