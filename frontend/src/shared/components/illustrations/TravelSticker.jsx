import { useEffect, useId, useRef, useState } from "react";
import { useCinematicMotion } from "../../context/CinematicContext.jsx";

/** Sticker SVG tự vẽ: không có emoji/GIF ngoài, dừng khi khuất màn hình hoặc khách tắt hiệu ứng. */
export default function TravelSticker({ kind = "suitcase", vehicle = "SEDAN", className = "", size = 128 }) {
  const id = useId().replace(/:/g, ""), node = useRef(null);
  const enabled = useCinematicMotion(), [visible, setVisible] = useState(false);
  useEffect(() => {
    if (!enabled) { setVisible(false); return; }
    let inView = false;
    const update = () => setVisible(inView && !document.hidden);
    const observer = new IntersectionObserver(([entry]) => { inView = entry.isIntersecting; update(); }, { rootMargin: "30px" });
    observer.observe(node.current); document.addEventListener("visibilitychange", update);
    return () => { observer.disconnect(); document.removeEventListener("visibilitychange", update); };
  }, [enabled]);
  const fill = name => `url(#${id}-${name})`;
  const carTop = vehicle === "VAN" ? "M32 92V55Q32 47 42 47H117Q128 47 132 59L143 92Z" : vehicle === "SEDAN" ? "M39 92 53 59Q56 54 65 54H104Q112 54 118 63L133 92Z" : "M33 92 45 55Q48 48 58 48H112Q124 48 128 61L138 92Z";
  return <span ref={node} className={`travel-sticker sticker-${kind} ${enabled ? visible ? "is-playing" : "is-paused" : "is-still"} ${className}`} style={{ width: size, height: size }} aria-hidden="true" data-sticker={kind}>
    <svg viewBox="0 0 160 160" fill="none" focusable="false">
      <defs>
        <linearGradient id={`${id}-teal`} x1="40" y1="30" x2="125" y2="145" gradientUnits="userSpaceOnUse"><stop stopColor="#6bc5bd"/><stop offset=".48" stopColor="#258c91"/><stop offset="1" stopColor="#12465e"/></linearGradient>
        <linearGradient id={`${id}-cream`} x1="40" y1="30" x2="130" y2="140" gradientUnits="userSpaceOnUse"><stop stopColor="#fff8e8"/><stop offset=".65" stopColor="#ead1ad"/><stop offset="1" stopColor="#caab84"/></linearGradient>
        <linearGradient id={`${id}-coral`} x1="45" y1="40" x2="125" y2="140" gradientUnits="userSpaceOnUse"><stop stopColor="#ffcdab"/><stop offset=".5" stopColor="#e69a76"/><stop offset="1" stopColor="#b96c59"/></linearGradient>
        <linearGradient id={`${id}-glass`} x1="50" y1="60" x2="120" y2="100" gradientUnits="userSpaceOnUse"><stop stopColor="#a6dee1"/><stop offset="1" stopColor="#376d87"/></linearGradient>
        <radialGradient id={`${id}-face`}><stop stopColor="#ffe4c5"/><stop offset="1" stopColor="#d4a481"/></radialGradient>
      </defs>
      <ellipse cx="80" cy="145" rx="46" ry="6" fill="#102f4420" className="sticker-shadow"/>
      <g className="sticker-body">
        {kind === "suitcase" && <>
          <path d="M64 41V25Q64 19 70 19H93Q100 19 100 26V41" stroke="#fffaf2" strokeWidth="12"/><path d="M64 41V25Q64 19 70 19H93Q100 19 100 26V41" stroke="#385b68" strokeWidth="6"/>
          <rect x="37" y="38" width="91" height="101" rx="20" fill={fill("teal")} stroke="#fffaf2" strokeWidth="5"/>
          <path d="M54 51V120M113 51V120" stroke="#c2eeea" strokeOpacity=".42" strokeWidth="4" strokeLinecap="round"/><path d="M48 48Q85 35 118 50" stroke="#b4f1e8" strokeOpacity=".5" strokeWidth="3"/>
          <rect x="64" y="82" width="40" height="28" rx="7" fill={fill("cream")} transform="rotate(-12 84 96)"/><path d="m73 95 9-3 5-8 3 1-2 6 9 1-1 3-9 1-3 6-3-1 1-6-9 2Z" fill="#286276"/>
          <g className="sticker-tag"><path d="m120 44 8 5" stroke="#fff0d5" strokeWidth="2"/><path d="m120 48 20 4 3 25-23-4Z" fill={fill("coral")} stroke="#fffaf2" strokeWidth="3"/><path d="m126 59 10 2m-9 5 8 1" stroke="#fff5e6" strokeWidth="2" strokeLinecap="round"/></g>
          <rect x="49" y="133" width="13" height="13" rx="5" fill="#244654"/><rect x="106" y="133" width="13" height="13" rx="5" fill="#244654"/>
        </>}
        {kind === "camera" && <>
          <path d="M44 52Q25 30 26 74" stroke="#e4b18d" strokeWidth="7" strokeLinecap="round"/><path d="M61 50 68 37H102L111 50" fill={fill("teal")} stroke="#fffaf2" strokeWidth="4"/>
          <rect x="24" y="49" width="116" height="82" rx="19" fill={fill("cream")} stroke="#fffaf2" strokeWidth="5"/><rect x="28" y="66" width="108" height="40" rx="6" fill={fill("teal")}/>
          <circle cx="84" cy="90" r="31" fill="#163f50" stroke="#f3dfc2" strokeWidth="7"/><circle cx="84" cy="90" r="23" fill={fill("glass")}/><circle cx="84" cy="90" r="12" fill="#1c435b"/><path d="M70 79Q75 69 89 74" stroke="#dcffff" strokeWidth="5" strokeLinecap="round" opacity=".65"/>
          <rect x="115" y="56" width="16" height="10" rx="3" fill="#fff"/><g className="sticker-flash"><path d="m123 17 3 12 12 3-12 3-3 12-3-12-12-3 12-3Z" fill="#ffdb8f"/><path d="m37 20 2 7 7 2-7 2-2 7-2-7-7-2 7-2Z" fill="#faf4de"/></g>
        </>}
        {kind === "island" && <>
          <circle cx="110" cy="46" r="24" fill={fill("coral")} stroke="#fffaf2" strokeWidth="4"/>
          <path d="M15 124Q39 107 64 116Q102 99 145 124L138 143H23Z" fill={fill("glass")} stroke="#fffaf2" strokeWidth="4"/>
          <path d="M36 122Q66 87 123 121Q92 137 36 122Z" fill={fill("cream")}/>
          <path d="M83 121Q98 81 86 55" stroke="#a68162" strokeWidth="10" strokeLinecap="round"/><path d="M81 119Q94 83 84 57" stroke="#edd0a8" strokeWidth="3"/>
          <g className="sticker-palm"><path d="M85 61Q36 43 34 73Q57 61 85 61Z" fill="#268b85" stroke="#d3f0df" strokeWidth="2"/><path d="M85 61Q64 14 44 36Q69 39 85 61Z" fill="#54af93"/><path d="M85 61Q109 25 137 44Q109 47 85 61Z" fill="#6ebd9f"/><path d="M85 61Q125 51 140 79Q107 60 85 61Z" fill="#1f787d"/></g>
          <g className="sticker-waves" stroke="#d9ffff" strokeWidth="3" strokeLinecap="round"><path d="M26 132h25m13 5h31m18-9h21"/></g>
        </>}
        {kind === "mountain" && <>
          <circle cx="115" cy="41" r="20" fill={fill("coral")}/><path d="m18 130 43-81 35 62 21-44 30 63Z" fill={fill("teal")} stroke="#fffaf2" strokeWidth="5" strokeLinejoin="round"/><path d="m46 78 15-29 16 28-16-8Z" fill="#e4f1ed"/><path d="m107 87 10-20 10 20-10-6Z" fill="#e9e9d7"/>
          <g className="sticker-cloud"><path d="M23 43Q20 30 33 29Q41 8 53 29Q72 23 76 40Q57 50 23 43Z" fill="#fff9ec" stroke="#fff" strokeWidth="3"/></g><path d="m28 144 18-35 18 35m-12-11 9-15 9 15" fill="#70af95"/>
        </>}
        {kind === "family" && <>
          <path d="M22 132Q22 97 48 97Q77 99 78 132Z" fill={fill("teal")} stroke="#fffaf2" strokeWidth="5"/><path d="M79 133Q80 93 107 93Q136 95 138 133Z" fill={fill("coral")} stroke="#fffaf2" strokeWidth="5"/>
          <circle cx="50" cy="69" r="27" fill={fill("face")} stroke="#fffaf2" strokeWidth="4"/><path d="M25 65Q24 34 50 36Q74 36 76 66Q62 50 42 54Z" fill="#294651"/><circle cx="43" cy="70" r="2" fill="#294651"/><circle cx="58" cy="70" r="2" fill="#294651"/><path d="M44 81q7 6 14 0" stroke="#b67c62" strokeWidth="2" strokeLinecap="round"/>
          <circle cx="109" cy="65" r="28" fill={fill("face")} stroke="#fffaf2" strokeWidth="4"/><path d="M81 63Q80 31 109 32Q142 35 135 76Q129 51 97 51Z" fill="#765446"/><circle cx="102" cy="67" r="2" fill="#294651"/><circle cx="117" cy="67" r="2" fill="#294651"/><path d="M102 79q7 6 14 0" stroke="#b67c62" strokeWidth="2" strokeLinecap="round"/><path className="sticker-wave-hand" d="m26 117-12-21" stroke="#e4bf99" strokeWidth="12" strokeLinecap="round"/>
          <path className="sticker-heart" d="M82 16Q92 5 99 17Q103 27 82 39Q61 25 66 17Q73 5 82 16Z" fill="#ea9d80" stroke="#fffaf2" strokeWidth="3"/>
        </>}
        {kind === "car" && <>
          <path d={carTop} fill={fill("cream")} stroke="#fffaf2" strokeWidth="5" strokeLinejoin="round"/>
          <path d={vehicle === "VAN" ? "M44 60H119L125 85H44Z" : "m55 65-10 21h78l-13-21Z"} fill={fill("glass")} stroke="#d7eff0" strokeWidth="3"/><path d="M85 61v26" stroke="#eff5e9" strokeWidth="3"/>
          <path d="M20 98Q20 88 34 88H130Q145 88 145 101V119Q145 128 133 128H30Q18 128 18 118Z" fill={fill("teal")} stroke="#fffaf2" strokeWidth="5"/>
          <path d="m29 96 101 1" stroke="#a8e4d9" strokeWidth="3" opacity=".7"/><path d="M54 121h53" stroke="#16465a" strokeWidth="5" strokeLinecap="round"/>
          <rect x="22" y="101" width="18" height="10" rx="4" fill="#ffeed2" className="sticker-headlight"/><rect x="122" y="101" width="16" height="10" rx="4" fill="#ffeed2" className="sticker-headlight"/>
          <g className="sticker-wheel" style={{ transformOrigin: "44px 126px" }}><circle cx="44" cy="126" r="16" fill="#163647" stroke="#fffaf2" strokeWidth="4"/><circle cx="44" cy="126" r="7" fill="#86a4ab"/><path d="M44 120v12m-6-6h12" stroke="#d9e9e3" strokeWidth="2"/></g>
          <g className="sticker-wheel" style={{ transformOrigin: "120px 126px" }}><circle cx="120" cy="126" r="16" fill="#163647" stroke="#fffaf2" strokeWidth="4"/><circle cx="120" cy="126" r="7" fill="#86a4ab"/><path d="M120 120v12m-6-6h12" stroke="#d9e9e3" strokeWidth="2"/></g>
        </>}
        {kind === "driver" && <>
          <path d="M32 138Q32 91 78 94Q121 94 121 138Z" fill={fill("teal")} stroke="#fffaf2" strokeWidth="5"/><path d="m67 94 13 28 13-28" fill="#fff2da"/><path d="m79 102-5 19 6 9 6-9-4-19Z" fill="#d79377"/>
          <rect x="66" y="82" width="27" height="22" rx="10" fill={fill("face")}/><ellipse cx="79" cy="64" rx="29" ry="33" fill={fill("face")} stroke="#fffaf2" strokeWidth="4"/><circle cx="70" cy="66" r="2.5" fill="#254351"/><circle cx="89" cy="66" r="2.5" fill="#254351"/><path d="M70 80q9 8 18 0" stroke="#a9755b" strokeWidth="3" strokeLinecap="round"/>
          <path d="M46 51Q43 24 77 23Q112 25 112 49Z" fill={fill("teal")} stroke="#fffaf2" strokeWidth="4"/><path d="M48 50q31-7 64 0" stroke="#204453" strokeWidth="8" strokeLinecap="round"/><path d="m72 35 8 2 8-2-2 9-6 4-6-4Z" fill="#f1d7ae"/>
          <g className="sticker-wave-hand"><path d="m111 113 20-23" stroke="#298b91" strokeWidth="15" strokeLinecap="round"/><path d="m131 90 2-22m0 10 10-7" stroke="#e8c49e" strokeWidth="13" strokeLinecap="round"/></g>
        </>}
        {kind === "ticket" && <>
          <path d="M24 44Q24 36 33 36H130Q139 36 139 45V70Q117 80 139 90V115Q139 125 129 125H33Q24 125 24 116V90Q44 80 24 70Z" fill={fill("cream")} stroke="#fffaf2" strokeWidth="5"/><path d="M107 44v73" stroke="#b09b7c" strokeWidth="2" strokeDasharray="4 5"/><path d="m45 65 12 5 12-17 5 2-7 18 26 5-2 5-26-1-10 16-5-2 5-17-12-9Z" fill="#277d87"/>
          <g className="sticker-ticket-seal"><circle cx="107" cy="116" r="24" fill={fill("teal")} stroke="#fffaf2" strokeWidth="5"/><path d="m96 115 8 8 14-17" stroke="#f4f7dd" strokeWidth="5" strokeLinecap="round" strokeLinejoin="round"/></g>
        </>}
      </g>
    </svg>
  </span>;
}

/** Sticker gắn với tag thực của combo, không làm thay đổi bộ lọc hay giá. */
export function holidaySticker(pkg) {
  return pkg.tags?.includes("Biển") ? "island" : pkg.tags?.includes("Thiên nhiên") ? "mountain" : pkg.tags?.includes("Gia đình") ? "family" : "camera";
}
export const categoryStickers = { "Tất cả": "suitcase", "Biển": "island", "Cuối tuần": "ticket", "Cặp đôi": "family", "Gia đình": "family", "Thiên nhiên": "mountain", "Văn hóa": "camera", "Thành phố": "camera" };
