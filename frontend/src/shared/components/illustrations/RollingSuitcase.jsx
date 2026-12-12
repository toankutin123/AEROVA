import { useId, useRef } from "react";
import { useCinematicMotion } from "../../context/CinematicContext.jsx";
import useInViewAnimation from "../../hooks/useInViewAnimation.js";

/** Cảnh người kéo vali: tay nắm kéo dài, vali nghiêng, bánh lăn và bước chân đồng bộ trên mặt đường. */
export default function RollingSuitcase({ airport }) {
  const id = useId().replace(/:/g, ""), root = useRef(null);
  const enabled = useCinematicMotion(), playing = useInViewAnimation(root, enabled);
  return <span ref={root} className={`rolling-suitcase ${playing ? "is-playing" : enabled ? "is-paused" : "is-still"}`} aria-hidden="true">
    <svg viewBox="0 0 240 132" fill="none" focusable="false">
      <defs>
        <linearGradient id={`${id}-bag`} x1="50" y1="55" x2="88" y2="104" gradientUnits="userSpaceOnUse"><stop stopColor="#a9ebe2"/><stop offset=".45" stopColor="#42aaa7"/><stop offset="1" stopColor="#15516b"/></linearGradient>
        <linearGradient id={`${id}-coat`} x1="115" y1="42" x2="132" y2="79" gradientUnits="userSpaceOnUse"><stop stopColor="#fff0d2"/><stop offset="1" stopColor="#d6ab7d"/></linearGradient>
      </defs>
      <path d="M9 118H231" stroke="#dbe9d8" strokeOpacity=".7" strokeWidth="1.3"/>
      <path className="rolling-road-marks" d="M14 125H40M57 125H83M100 125H126M143 125H169M186 125H212" stroke="#d3e9df" strokeOpacity=".4" strokeWidth="1.4" strokeLinecap="round"/>
      <g className="rolling-waypoint"><path d="M217 78V117" stroke="#b8d6c6" strokeWidth="1.5"/><path d="M206 79h29l-4 8h-25Z" fill="#e8efdb"/><text x="219" y="84.8" fill="#386b70" fontSize="5" fontWeight="700" textAnchor="middle">{airport}</text><circle cx="218" cy="68" r="3" fill="#f2d6a5"/></g>
      <g className="rolling-travel-party">
        <ellipse cx="105" cy="117" rx="49" ry="3.8" fill="#0a283e25"/>
        <g className="rolling-bag">
          <path d="M58 63V43Q58 39 62 39H76Q80 39 80 43V63" stroke="#fff7e4" strokeWidth="5"/><path d="M58 63V43Q58 39 62 39H76Q80 39 80 43V63" stroke="#75b5b8" strokeWidth="2"/>
          <rect x="49" y="60" width="40" height="47" rx="10" fill={`url(#${id}-bag)`} stroke="#fff8ea" strokeWidth="3"/>
          <path d="M57 68V98M80 68V98" stroke="#cff6e8" strokeOpacity=".5" strokeWidth="2" strokeLinecap="round"/>
          <rect x="62" y="78" width="17" height="12" rx="3" fill="#f9e3be" transform="rotate(-8 70 84)"/><path d="m65 84 4-1 3-4 2 1-1 3 3 1-1 2-3-1-2 3-1-1v-2l-4 1Z" fill="#387a80"/>
          <path className="rolling-bag-tag" d="m85 62 10 5-1 13-11-4Z" fill="#e9ab87" stroke="#fff8ea" strokeWidth="1.5"/>
          {[58,81].map(x => <g key={x} className="rolling-bag-wheel" style={{ transformOrigin: `${x}px 109px` }}><circle cx={x} cy="109" r="6" fill="#1b3f52" stroke="#e9f2e7" strokeWidth="1.5"/><path d={`M${x-3} 109h6M${x} 106v6`} stroke="#97c8c5" strokeWidth="1.2"/></g>)}
        </g>
        <g className="rolling-person">
          <g className="rolling-leg rolling-leg-back"><path d="m121 76-4 19 3 17" stroke="#305b70" strokeWidth="8" strokeLinecap="round"/><path d="m117 113 11 2" stroke="#eff1dc" strokeWidth="5" strokeLinecap="round"/></g>
          <g className="rolling-leg rolling-leg-front"><path d="m128 76 5 17 1 20" stroke="#50788a" strokeWidth="8" strokeLinecap="round"/><path d="m133 114 11 1" stroke="#fff2d5" strokeWidth="5" strokeLinecap="round"/></g>
          <rect x="108" y="43" width="15" height="29" rx="7" fill="#397e82" stroke="#ecf4df" strokeWidth="1.5"/>
          <path d="M117 43Q120 38 128 40Q136 42 135 54L132 79H116Z" fill={`url(#${id}-coat)`} stroke="#fff5df" strokeWidth="1.4"/>
          <path d="m117 46-11 8-11-11" stroke="#ecc8a0" strokeWidth="6" strokeLinecap="round" strokeLinejoin="round"/>
          <path d="m117 46-8 5" stroke="#fff0d2" strokeWidth="8" strokeLinecap="round"/>
          <path className="rolling-arm" d="m133 47 6 11-3 13" stroke="#ecc8a0" strokeWidth="6" strokeLinecap="round" strokeLinejoin="round"/>
          <path d="M122 38v8" stroke="#e4ba91" strokeWidth="7"/>
          <path d="M116 23Q116 15 126 15Q137 16 137 26l3 3-4 2v6q-2 6-10 4-11-1-10-18Z" fill="#f3d3ac"/>
          <path d="M115 23Q111 10 124 10Q136 10 137 23Z" fill="#e9cca1"/><path d="M111 22h29" stroke="#fff1d8" strokeWidth="4" strokeLinecap="round"/><circle cx="134" cy="27" r="1.2" fill="#3f5863"/>
          <path d="m120 45 6 4 8-5" stroke="#cc9674" strokeWidth="3" strokeLinecap="round"/>
        </g>
      </g>
    </svg>
  </span>;
}
