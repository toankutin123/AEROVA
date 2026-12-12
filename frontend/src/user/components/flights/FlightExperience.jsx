import { lazy, Suspense, useEffect, useRef } from "react";
import { Link } from "react-router-dom";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import AccountMenu from "../../../shared/components/AccountMenu.jsx";
import { cities } from "../../../shared/data/commerce.js";
import { currency } from "../../../shared/data/holidays.js";
import "../../styles/flight-experience.css";
import { CinemaToggle, useCinematicMotion } from "../../../shared/context/CinematicContext.jsx";
import RouteRibbon from "../../../shared/components/cinema/RouteRibbon.jsx";
import AnimatedNumber from "../../../shared/components/cinema/AnimatedNumber.jsx";
const RouteGlobe = lazy(() => import("../../../shared/components/cinema/RouteGlobe.jsx"));
const destinations = {
  DAD: {
    image: "/holidays/danang.jpg",
    place: "Cầu Vàng, Đà Nẵng",
    tag: "GIỮA MÂY TRỜI MIỀN TRUNG",
    description: "Chạm mây trời, đón nắng biển.",
    position: "center 58%",
  },
  PQC: {
    image: "/holidays/phuquoc-beach.jpg",
    place: "Đảo ngọc Phú Quốc",
    tag: "MỘT CHÚT NẮNG, MỘT CHÚT BIỂN",
    description: "Hẹn bạn nơi hoàng hôn chạm biển.",
    position: "center",
  },
  DLI: {
    image: "/holidays/dalat.jpg",
    place: "Cao nguyên Đà Lạt",
    tag: "HẸN NHAU TRONG LÀN SƯƠNG",
    description: "Chậm lại giữa những đồi thông.",
    position: "center",
  },
  HAN: {
    image: "/holidays/vietnam/hanoi.jpg",
    place: "Hà Nội, ngàn năm thương nhớ",
    tag: "CHẠM VÀO NHỊP SỐNG THỦ ĐÔ",
    description: "Một sớm bình yên giữa lòng phố cổ.",
    position: "center",
  },
  SGN: {
    image: "/holidays/vietnam/saigon.jpg",
    place: "Sài Gòn, thành phố không ngủ",
    tag: "ĐI ĐỂ THẤY NHỮNG ĐIỀU MỚI",
    description: "Theo nhịp sống của thành phố rực rỡ.",
    position: "center",
  },
  HUI: {image: "/holidays/vietnam/hue.jpg", place: "Đại Nội, Huế", tag: "KHÁM PHÁ VIỆT NAM", description: "Một điểm đến, nhiều trải nghiệm.", position: "center"},
  CXR: {image: "/holidays/vietnam/nhatrang.jpg", place: "Biển Nha Trang", tag: "KHÁM PHÁ VIỆT NAM", description: "Một điểm đến, nhiều trải nghiệm.", position: "center"},
  UIH: {image: "/holidays/vietnam/quynhon.jpg", place: "Kỳ Co, Quy Nhơn", tag: "KHÁM PHÁ VIỆT NAM", description: "Một điểm đến, nhiều trải nghiệm.", position: "center"},
  VCA: {image: "/holidays/vietnam/cantho.jpg", place: "Chợ nổi Cái Răng", tag: "KHÁM PHÁ VIỆT NAM", description: "Một điểm đến, nhiều trải nghiệm.", position: "center"},
  VDO: {image: "/holidays/vietnam/halong.jpg", place: "Vịnh Hạ Long, từ sân bay Vân Đồn", tag: "KHÁM PHÁ VIỆT NAM", description: "Một điểm đến, nhiều trải nghiệm.", position: "center"},
  VDH: {image: "/holidays/vietnam/phongnha.jpg", place: "Phong Nha, từ sân bay Đồng Hới", tag: "KHÁM PHÁ VIỆT NAM", description: "Một điểm đến, nhiều trải nghiệm.", position: "center"},
};
const stages = [
  {
    name: "Chọn chuyến",
    title: "Chuyến bay cho hành trình của bạn",
    description: "Chọn điểm đến yêu thích. Hành trình mới bắt đầu từ đây.",
  },
  {
    name: "Hành khách",
    title: "Ai sẽ cùng bạn trên chuyến bay?",
    description: "Điền thông tin đúng với giấy tờ để hành trình thật suôn sẻ.",
  },
  {
    name: "Chọn ghế",
    title: "Một chỗ ngồi, một góc nhìn mới",
    description: "Chọn hạng vé và vị trí yêu thích cho từng hành khách.",
  },
  {
    name: "Xác nhận",
    title: "Bạn đã sẵn sàng cho chuyến đi?",
    description: "Kiểm tra hành trình trước khi giữ ghế và thanh toán.",
  },
];
const shortDate = (date) =>
  new Date(`${date}T12:00:00+07:00`).toLocaleDateString("vi-VN", {
    day: "2-digit",
    month: "2-digit",
    year: "numeric",
    timeZone: "Asia/Ho_Chi_Minh",
  });
export function FlightIcon({ className = "" }) {
  return (
    <svg
      className={className}
      width="22"
      height="22"
      viewBox="0 0 24 24"
      fill="currentColor"
      aria-hidden="true"
    >
      <path d="m21.2 10.6-6.9-1.2-4.5-6.5H7.5l2.7 6.1-5.8-.5-2-2H1l1.3 5.2L1 16.9h1.4l2-2 5.8-.5-2.7 6.1h2.3l4.5-6.5 6.9-1.2c2.1-.4 2.1-1.8 0-2.2Z" />
    </svg>
  );
}
export default function FlightExperience({
  step,
  onStep,
  search,
  flights,
  cabins,
  seats,
  passengers,
  total,
  busy,
  onDestination,
  children,
}) {
  const enabled = useCinematicMotion();
  const reduced = useReducedMotion() || !enabled;
  const workspace = useRef(null),
    heading = useRef(null),
    previousStep = useRef(step);
  const destination = destinations[search.destination] || { image: "/holidays/vietnam/halong.jpg", place: `Hành trình tới ${cities[search.destination] || search.destination}`, tag: "HÀNH TRÌNH VIỆT NAM", description: "Chọn chuyến bay và bắt đầu khám phá.", position: "center", illustrative: true };
  const hasSelection = flights.some(Boolean),
    completeSelection = flights.every(Boolean);
  useEffect(() => {
    if (previousStep.current === step) return;
    previousStep.current = step;
    workspace.current?.scrollIntoView({
      behavior: reduced ? "instant" : "smooth",
      block: "start",
    });
    heading.current?.focus({
      preventScroll: true,
    });
  }, [step, reduced]);
  function explore(code) {
    onDestination(code);
    workspace.current?.scrollIntoView({
      behavior: reduced ? "instant" : "smooth",
      block: "start",
    });
  }
  return (
    <div
      className={`flight-experience ${step > 0 ? "flight-experience-compact" : ""}`}
    >
      <header className="flight-header">
        <Link to="/" className="flight-brand" aria-label="AEROVA — Trang chủ">
          <span>
            <FlightIcon />
          </span>
          AEROVA
        </Link>
        <nav className="flight-nav" aria-label="Điều hướng chính">
          <Link to="/">Khám phá</Link>
          <Link to="/flights" aria-current="page">
            Chuyến bay
          </Link>
          <Link to="/holidays">
            Kỳ nghỉ <span>↗</span>
          </Link>
        </nav>
        <div className="flight-account">
          <CinemaToggle />
          <Link className="flight-trips" to="/my-trips">
            Vé của tôi ↗
          </Link>
          <AccountMenu />
        </div>
      </header>

      <section
        className="flight-hero"
        aria-label={`Khám phá ${cities[search.destination]}`}
      >
        <AnimatePresence initial={false}>
          <motion.img
            key={destination.image}
            className="flight-hero-image"
            src={destination.image}
            alt={(destination.illustrative ? "Ảnh minh họa du lịch Việt Nam · " : "") + destination.place}
            style={{
              objectPosition: destination.position,
            }}
            initial={{
              opacity: 0,
            }}
            animate={{
              opacity: 1,
            }}
            exit={{
              opacity: 0,
            }}
            transition={{
              duration: reduced ? 0 : 0.8,
            }}
            fetchPriority="high"
          />
        </AnimatePresence>
        <div className="flight-hero-shade" />
        <span className="studio-flight-code" aria-hidden="true">{search.destination}</span>
        <Suspense fallback={<div className="cinema-globe-placeholder" aria-hidden="true" />}><RouteGlobe origin={search.origin} destination={search.destination} /></Suspense>
        <div className="flight-container flight-hero-inner">
          <div className="flight-hero-copy">
            <p className="flight-kicker">
              <span /> AEROVA / BAY ĐẾN NHỮNG MIỀN ĐẤT MỚI
            </p>
            <h1 id="page-heading" tabIndex={-1}>
              Một tấm vé,
              <br />
              <em>ngàn điều đáng nhớ.</em>
            </h1>
            <p className="flight-hero-description">
              Qua ô cửa nhỏ, một thế giới rộng mở.
              <br />
              Hãy để chuyến đi tiếp theo bắt đầu cùng AEROVA.
            </p>
            <a href="#flight-booking" className="flight-hero-link">
              Tìm chuyến bay của bạn <span>↘</span>
            </a>
          </div>
          <div className="flight-hero-location">
            <svg
              className="flight-location-mark"
              width="27"
              height="31"
              viewBox="0 0 24 28"
              fill="none"
              stroke="currentColor"
              strokeWidth="1.4"
              aria-hidden="true"
            >
              <path d="M21 10c0 7-9 15-9 15S3 17 3 10a9 9 0 1 1 18 0Z" />
              <circle cx="12" cy="10" r="3" />
            </svg>
            <div>
              <small>{destination.tag}</small>
              <strong>{destination.illustrative ? "Ảnh minh họa du lịch Việt Nam · " : ""}{destination.place}</strong>
            </div>
            <span className="flight-location-number">
              0{Object.keys(destinations).indexOf(search.destination) + 1}
            </span>
          </div>
        </div>
        <div className="flight-hero-bottom">
          <span>HÀNH TRÌNH MỚI BẮT ĐẦU TỪ ĐÂY</span>
          <span>
            VIỆT NAM, GỬI TRỌN YÊU THƯƠNG <FlightIcon />
          </span>
        </div>
      </section>

      <div
        ref={workspace}
        id="flight-booking"
        className="flight-container flight-workspace"
      >
        <nav className="flight-progress" aria-label="Các bước đặt vé">
          <ol>
            {stages.map((stage, i) => (
              <li
                key={stage.name}
                className={i === step ? "current" : i < step ? "completed" : ""}
              >
                <button
                  type="button"
                  disabled={i > step || busy}
                  aria-current={i === step ? "step" : undefined}
                  onClick={() => i < step && onStep(i)}
                >
                  <span className="flight-step-number">
                    {i < step ? "✓" : `0${i + 1}`}
                  </span>
                  <span>{stage.name}</span>
                </button>
              </li>
            ))}
          </ol>
          <span className="cinema-step-plane" style={{ "--step": step }} aria-hidden="true"><FlightIcon /></span>
          <span className="flight-progress-note">
            <span /> Chuyến đi của riêng bạn
          </span>
        </nav>
        <div className="studio-route-ribbon" aria-label="Hành trình đang tìm">
          <strong>{cities[search.origin]} <FlightIcon /> {cities[search.destination]}</strong>
          <span>{shortDate(search.date)}</span>
          <span>{search.round ? "Khứ hồi" : "Một chiều"}</span>
          <span>{passengers.length} hành khách</span>
        </div>
        <div className="flight-stage-heading">
          <div>
            <p className="flight-kicker">HÀNH TRÌNH CỦA BẠN / 0{step + 1}</p>
            <h2 ref={heading} tabIndex={-1}>
              {stages[step].title}
            </h2>
            <p>{stages[step].description}</p>
          </div>
          <span className="flight-stage-counter">
            0{step + 1}
            <i> / 04</i>
          </span>
        </div>
        <div className="flight-workspace-grid">
          <div className="flight-stage-slot">
            <AnimatePresence mode="wait" initial={false}>
              <motion.div
                key={step}
                className="flight-stage"
                initial={{
                  opacity: 0,
                  y: reduced ? 0 : 16,
                  scale: reduced ? 1 : 0.992,
                }}
                animate={{
                  opacity: 1,
                  y: 0,
                  scale: 1,
                }}
                exit={{
                  opacity: 0,
                  y: reduced ? 0 : -10,
                  scale: reduced ? 1 : 0.995,
                }}
                transition={{
                  duration: reduced ? 0 : 0.3,
                  ease: [0.22, 1, 0.36, 1],
                }}
              >
                {children}
              </motion.div>
            </AnimatePresence>
          </div>
          <aside className="flight-sidebar" aria-label="Tóm tắt hành trình">
            <div className="flight-summary">
              <div className="flight-summary-photo">
                <img
                  src={destination.image}
                  alt=""
                  style={{
                    objectPosition: destination.position,
                  }}
                />
                <span>{cities[search.destination]} đang đợi bạn.</span>
              </div>
              <div className="flight-summary-body">
                <p className="flight-kicker">HÀNH TRÌNH CỦA BẠN</p>
                <RouteRibbon origin={search.origin} destination={search.destination} compact />
                <div className="flight-summary-meta">
                  <span>{search.round ? "Khứ hồi" : "Một chiều"}</span>
                  <span>{passengers.length} hành khách</span>
                </div>
                <dl className="flight-summary-details">
                  <div>
                    <dt>Ngày đi</dt>
                    <dd>{shortDate(search.date)}</dd>
                  </div>
                  {search.round && (
                    <div>
                      <dt>Ngày về</dt>
                      <dd>{shortDate(search.returnDate)}</dd>
                    </div>
                  )}
                  {flights.map(
                    (f, i) =>
                      f && (
                        <div key={f.id}>
                          <dt>{i === 0 ? "Chuyến đi" : "Chuyến về"}</dt>
                          <dd>
                            {f.code} ·{" "}
                            {cabins[i] === "BUSINESS"
                              ? "Thương gia"
                              : "Phổ thông"}
                            {!!seats[i].length && (
                              <small>Ghế {seats[i].join(", ")}</small>
                            )}
                          </dd>
                        </div>
                      ),
                  )}
                </dl>
                <div className="flight-summary-price">
                  <span>
                    {completeSelection ? "Tổng tạm tính" : "Chuyến đã chọn"}
                  </span>
                  <strong>
                    {hasSelection ? <AnimatedNumber value={total} money /> : "Chưa chọn chuyến"}
                  </strong>
                  <small>
                    {hasSelection
                      ? completeSelection
                        ? "Theo hạng vé và số hành khách đã chọn"
                        : "Chọn đủ hai chiều để xem tổng hành trình"
                      : "Chọn chuyến bay để xem giá hành trình"}
                  </small>
                </div>
                <div className="flight-summary-hold">
                  <span>◷</span>
                  <p>
                    <b>Thảnh thơi hoàn tất đặt chỗ</b>Giữ ghế 15 phút sau khi
                    xác nhận.
                  </p>
                </div>
              </div>
            </div>
            <Link className="flight-holiday-link" to="/holidays">
              <span>
                <small>THÊM MỘT CHÚT CẢM HỨNG</small>
                <b>Bay & nghỉ dưỡng cùng kỳ nghỉ</b>
              </span>
              <span>↗</span>
            </Link>
          </aside>
        </div>
      </div>

      {step === 0 && (
        <section
          className="flight-container flight-inspiration"
          aria-labelledby="flight-inspiration-title"
        >
          <div className="flight-inspiration-heading">
            <div>
              <p className="flight-kicker">MỘT CHUYẾN ĐI, NGÀN CẢM HỨNG</p>
              <h2 id="flight-inspiration-title">
                Đi đâu để <em>thấy lòng thảnh thơi?</em>
              </h2>
            </div>
            <p>
              Chọn một điểm đến.
              <br />
              Để những điều đẹp đẽ tự tìm đến bạn.
            </p>
          </div>
          <div className="flight-destination-grid">
            {["DAD", "PQC", "DLI"]
              .filter((code) => code !== search.origin)
              .map((code, i) => (
                <button
                  key={code}
                  type="button"
                  className="flight-destination-card"
                  onClick={() => explore(code)}
                  aria-label={`Tìm chuyến đến ${cities[code]}`}
                >
                  <img
                    loading="lazy"
                    src={destinations[code].image}
                    alt={destinations[code].place}
                  />
                  <span className="flight-destination-tag">
                    0{i + 1} / VIỆT NAM
                  </span>
                  <span className="flight-destination-copy">
                    <span>
                      <strong>{cities[code]}</strong>
                      <small>{destinations[code].description}</small>
                    </span>
                    <span className="flight-destination-arrow">↗</span>
                  </span>
                </button>
              ))}
          </div>
        </section>
      )}

      <footer className="flight-container flight-footer">
        <Link to="/" className="flight-brand">
          <FlightIcon /> AEROVA
        </Link>
        <p>Những hành trình đáng mong chờ.</p>
        <span>Đặt vé & trải nghiệm thanh toán mô phỏng</span>
        <Link to="/my-trips">Hành trình của tôi ↗</Link>
      </footer>
    </div>
  );
}
