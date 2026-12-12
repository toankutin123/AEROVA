import { useEffect } from "react";

/** Độ sâu theo con trỏ chỉ áp dụng ảnh/thẻ, giữ khung nhập và nút thao tác ổn định. */
export default function useCinematicDepth(enabled) {
  useEffect(() => {
    if (!enabled || !matchMedia("(hover: hover) and (pointer: fine)").matches) return;
    let active, frame;
    const clear = () => { active?.style.removeProperty("--cinema-x"); active?.style.removeProperty("--cinema-y"); active = null; };
    const move = (event) => {
      const card = event.target.closest?.(".holiday-card, .studio-upcoming, .driver-public");
      if (card !== active) clear();
      if (!card) return;
      active = card;
      const rect = card.getBoundingClientRect(), x = (event.clientX - rect.left) / rect.width - .5, y = (event.clientY - rect.top) / rect.height - .5;
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(() => { card.style.setProperty("--cinema-x", `${x * 5}deg`); card.style.setProperty("--cinema-y", `${-y * 5}deg`); });
    };
    document.addEventListener("pointermove", move, { passive: true });
    document.addEventListener("pointerleave", clear);
    return () => { cancelAnimationFrame(frame); clear(); document.removeEventListener("pointermove", move); document.removeEventListener("pointerleave", clear); };
  }, [enabled]);
}
