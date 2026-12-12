import { useEffect, useState } from "react";

/** Cho phép scene chạy khi còn nhìn thấy và tab đang mở; dọn observer/listener khi rời trang. */
export default function useInViewAnimation(node, enabled) {
  const [visible, setVisible] = useState(false);
  useEffect(() => {
    if (!enabled) { setVisible(false); return; }
    let inView = false;
    const update = () => setVisible(inView && !document.hidden);
    const observer = new IntersectionObserver(([entry]) => {
      inView = entry.isIntersecting && entry.intersectionRatio >= .05;
      update();
    }, { threshold: [0, .05] });
    if (node.current) observer.observe(node.current);
    document.addEventListener("visibilitychange", update);
    return () => { observer.disconnect(); document.removeEventListener("visibilitychange", update); };
  }, [node, enabled]);
  return enabled && visible;
}
