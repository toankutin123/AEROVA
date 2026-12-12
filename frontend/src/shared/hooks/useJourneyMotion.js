import { useEffect } from "react";

/** Hiện thẻ lần lượt khi cuộn; dọn observer khi đổi trang và tôn trọng chế độ giảm chuyển động. */
export default function useJourneyMotion(path, reduced) {
  useEffect(() => {
    if (reduced || !window.IntersectionObserver) return;
    const selector = ".holiday-card, .travel-card, .holiday-order-tile, .flight-destination-card, .commerce-kpis > article, .studio-upcoming";
    const tracked = new Set();
    let count = 0;
    const observer = new IntersectionObserver((entries) => {
      for (const entry of entries) {
        if (!entry.isIntersecting) continue;
        entry.target.classList.add("studio-reveal-visible");
        observer.unobserve(entry.target);
      }
    }, { threshold: 0.08, rootMargin: "0px 0px 36px 0px" });
    const prepare = (element) => {
      if (element.dataset.studioMotion || tracked.has(element)) return;
      element.dataset.studioMotion = "ready";
      element.style.setProperty("--studio-delay", `${(count++ % 4) * 45}ms`);
      element.classList.add("studio-reveal-pending");
      tracked.add(element);
      observer.observe(element);
    };
    const scan = (node) => {
      if (!(node instanceof Element)) return;
      if (node.matches(selector)) prepare(node);
      node.querySelectorAll(selector).forEach(prepare);
    };
    scan(document.getElementById("root"));
    const mutations = new MutationObserver((records) => {
      for (const record of records) for (const node of record.addedNodes) scan(node);
    });
    mutations.observe(document.getElementById("root"), { childList: true, subtree: true });
    return () => {
      observer.disconnect(); mutations.disconnect();
      for (const element of tracked) {
        element.classList.remove("studio-reveal-pending", "studio-reveal-visible");
        delete element.dataset.studioMotion;
      }
    };
  }, [path, reduced]);
}
