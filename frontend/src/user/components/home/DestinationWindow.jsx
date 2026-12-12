import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { useReducedMotion } from "framer-motion";
import "../../styles/destination-window.css";
const scenes = [
  {
    code: "PQC",
    name: "Phú Quốc",
    image: "/holidays/phuquoc-beach.jpg",
    line: "Hẹn bạn nơi hoàng hôn chạm biển.",
    light: "#eec59a",
  },
  {
    code: "DAD",
    name: "Đà Nẵng",
    image: "/holidays/danang.jpg",
    line: "Một lần chạm mây trời miền Trung.",
    light: "#acd8e5",
  },
  {
    code: "DLI",
    name: "Đà Lạt",
    image: "/holidays/dalat.jpg",
    line: "Chậm lại giữa những đồi thông.",
    light: "#b7cfb2",
  },
  {
    code: "HAN",
    name: "Hà Nội",
    image: "/holidays/hanoi.svg",
    line: "Một sớm bình yên giữa lòng phố cổ.",
    light: "#dec59f",
  },
];
export default function DestinationWindow({ selection }) {
  const [index, setIndex] = useState(0),
    [paused, setPaused] = useState(false);
  const [hover, setHover] = useState(false),
    [focused, setFocused] = useState(false);
  const [visible, setVisible] = useState(true);
  const reduced = useReducedMotion(),
    root = useRef(null);
  const scene = scenes[index];
  useEffect(() => {
    const found = scenes.findIndex((s) => s.code === selection?.code);
    if (found >= 0) {
      setIndex(found);
      setPaused(true);
    }
  }, [selection]);
  useEffect(() => {
    let inView = true;
    const update = () => setVisible(inView && !document.hidden);
    update();
    document.addEventListener("visibilitychange", update);
    const observer = new IntersectionObserver(([entry]) => {
      inView = entry.isIntersecting;
      update();
    });
    if (root.current) observer.observe(root.current);
    return () => {
      document.removeEventListener("visibilitychange", update);
      observer.disconnect();
    };
  }, []);
  useEffect(() => {
    if (paused || hover || focused || reduced || !visible) return;
    const timer = setTimeout(
      () => setIndex((i) => (i + 1) % scenes.length),
      5000,
    );
    return () => clearTimeout(timer);
  }, [index, paused, hover, focused, reduced, visible]);
  function move(direction) {
    setIndex((i) => (i + direction + scenes.length) % scenes.length);
  }
  const origin =
    selection?.fromCode &&
    selection.fromCode !== scene.code &&
    ["HAN", "SGN", "DAD", "PQC", "DLI"].includes(selection.fromCode)
      ? selection.fromCode
      : scene.code === "HAN"
        ? "SGN"
        : "HAN";
  return (
    <section
      id="search"
      ref={root}
      className="destination-window"
      style={{
        "--window-light": scene.light,
      }}
      aria-label="Ô cửa nhìn ra điểm đến"
      aria-roledescription="trình chiếu"
      onMouseEnter={() => setHover(true)}
      onMouseLeave={() => setHover(false)}
      onFocusCapture={() => setFocused(true)}
      onBlurCapture={(e) => {
        if (!e.currentTarget.contains(e.relatedTarget)) setFocused(false);
      }}
    >
      <div className="destination-window-glow" aria-hidden="true" />
      <p className="window-eyebrow">Ô CỬA MỞ RA HÀNH TRÌNH MỚI</p>
      <div className="window-frame">
        <div className="window-glass">
          {scenes.map((item, i) => (
            <img
              key={item.code}
              src={item.image}
              alt={i === index ? `Khung cảnh ${item.name}` : ""}
              aria-hidden={i !== index}
              className={i === index ? "active" : ""}
            />
          ))}
          <div className="window-reflection" aria-hidden="true" />
          <span className="window-coordinate">VIỆT NAM / {scene.code}</span>
        </div>
        <span className="window-handle" aria-hidden="true" />
      </div>
      <div className="window-navigation">
        <button
          type="button"
          aria-label="Điểm đến trước"
          onClick={() => move(-1)}
        >
          ←
        </button>
        <span>
          0{index + 1}
          <i> / 0{scenes.length}</i>
        </span>
        <button
          type="button"
          aria-label="Điểm đến tiếp theo"
          onClick={() => move(1)}
        >
          →
        </button>
      </div>
      <div
        className="window-caption"
        aria-live={paused || focused ? "polite" : "off"}
      >
        <h2>{scene.name}</h2>
        <p>{scene.line}</p>
      </div>
      <Link
        className="window-fly"
        to={`/flights?origin=${origin}&destination=${scene.code}`}
      >
        Bay đến đây <span aria-hidden="true">↗</span>
      </Link>
      {!reduced && (
        <button
          className="window-pause"
          type="button"
          aria-pressed={paused}
          onClick={() => setPaused((v) => !v)}
        >
          {paused ? "▶ Tiếp tục chuyển cảnh" : "Ⅱ Tạm dừng chuyển cảnh"}
        </button>
      )}
    </section>
  );
}
