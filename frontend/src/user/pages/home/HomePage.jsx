import { useEffect, useRef, useState } from "react";
import { Link } from "react-router-dom";
import { motion, useReducedMotion } from "framer-motion";
import { WeatherCard } from "../../components/home/LocalWeather.jsx";
import DestinationWindow from "../../components/home/DestinationWindow.jsx";
import Icon from "../../../shared/components/Icon.jsx";
import { cabinLabels } from "../../../shared/i18n/vi.js";
const destinations = [
  {
    code: "DAD",
    name: "Đà Nẵng",
    country: "VIỆT NAM",
    type: "Biển",
    line: "Một chút nắng. Một khoảng trời riêng.",
    image: "danang",
    days: [
      "Dạo biển Mỹ Khê, ngắm thành phố về chiều.",
      "Dành một ngày khám phá Sơn Trà.",
      "Cà phê ven sông trước khi trở về.",
    ],
  },
  {
    code: "PQC",
    name: "Phú Quốc",
    country: "VIỆT NAM",
    type: "Biển",
    line: "Chậm lại giữa những sắc xanh.",
    image: "phuquoc",
    days: [
      "Đón gió biển và ngắm hoàng hôn.",
      "Khám phá bờ biển, dành thời gian nghỉ ngơi.",
      "Ghé chợ địa phương, thưởng thức món đảo.",
    ],
  },
  {
    code: "HAN",
    name: "Hà Nội",
    country: "VIỆT NAM",
    type: "Thành phố",
    line: "Một thành phố, nghìn câu chuyện.",
    image: "hanoi",
    days: [
      "Đi bộ quanh hồ Hoàn Kiếm và phố cổ.",
      "Khám phá bảo tàng, thưởng thức cà phê.",
      "Bữa sáng địa phương và một vòng phố nhỏ.",
    ],
  },
  {
    code: "NRT",
    name: "Tokyo",
    country: "NHẬT BẢN",
    type: "Thành phố",
    line: "Chạm vào một nhịp sống mới.",
    image: "tokyo",
    days: [
      "Dạo Asakusa, khám phá những con phố nhỏ.",
      "Trải nghiệm Shibuya và các khu vườn.",
      "Khám phá ẩm thực trước hành trình trở về.",
    ],
  },
];
const tickets = [
  {
    from: "HAN",
    fromName: "Hà Nội",
    to: "DAD",
    toName: "Đà Nẵng",
    price: 1290000,
    category: "Cuối tuần",
    duration: "1 giờ 25 phút",
    direct: true,
  },
  {
    from: "SGN",
    fromName: "TP. Hồ Chí Minh",
    to: "PQC",
    toName: "Phú Quốc",
    price: 990000,
    category: "Cuối tuần",
    duration: "1 giờ",
    direct: true,
  },
  {
    from: "HAN",
    fromName: "Hà Nội",
    to: "NRT",
    toName: "Tokyo",
    price: 4590000,
    category: "Khám phá",
    duration: "5 giờ 10 phút",
    direct: true,
  },
  {
    from: "SGN",
    fromName: "TP. Hồ Chí Minh",
    to: "HAN",
    toName: "Hà Nội",
    price: 1490000,
    category: "Khám phá",
    duration: "2 giờ 10 phút",
    direct: true,
  },
];
const faqs = [
  [
    "Tôi có thể đặt vé trực tiếp tại đây chưa?",
    "Có. Bạn có thể chọn chuyến, nhập hành khách, chọn ghế, xác nhận và thanh toán mô phỏng. Ghế được giữ 15 phút sau khi xác nhận; vé có mã vé và được lưu trong Chuyến đi của tôi. Đây là hệ thống trải nghiệm, chưa phát hành vé của hãng hàng không thực tế.",
  ],
  [
    "Giá trong các thẻ chuyến bay được tính như thế nào?",
    "Các thẻ ở trang chủ là gợi ý minh họa. Trang đặt vé hiển thị lịch bay và giá từng hạng được quản lý trong hệ thống; tổng tiền dựa trên hạng vé và số hành khách bạn chọn. Mã giảm giá hợp lệ được áp dụng trước khi thanh toán mô phỏng.",
  ],
  [
    "Trợ lý hành trình có phải AI đang hoạt động không?",
    "Mục cảm hứng trên trang chủ dùng gợi ý mẫu. Trợ lý AEROVA AI trong tài khoản và bong bóng chat sử dụng mô hình AI khi backend đã cấu hình khóa API OpenRouter. Bạn có thể bổ sung sở thích để nhận gợi ý phù hợp hơn.",
  ],
  [
    "Tôi nên kiểm tra gì trước ngày bay?",
    "Hãy kiểm tra thông tin hành khách, giấy tờ cần thiết, điều kiện hành lý và hướng dẫn làm thủ tục của hãng khai thác. Các yêu cầu cụ thể sẽ tùy chuyến bay và loại vé.",
  ],
  [
    "Tài khoản AEROVA dùng để làm gì?",
    "Một tài khoản để quản lý vé, gói kỳ nghỉ, chuyến xe sân bay, lịch sử chi tiêu và thông báo. Sau hành trình, bạn có thể đánh giá chuyến bay, gói kỳ nghỉ và dịch vụ đưa đón đã sử dụng.",
  ],
];
const money = (value) => new Intl.NumberFormat("vi-VN").format(value) + " ₫";
function Arrow({ diagonal = false }) {
  return <span aria-hidden="true">{diagonal ? "↗" : "→"}</span>;
}
function Reveal({ children, className = "", ...props }) {
  const reduced = useReducedMotion();
  return (
    <motion.div
      className={className}
      initial={
        reduced
          ? false
          : {
              opacity: 0,
              y: 26,
            }
      }
      whileInView={{
        opacity: 1,
        y: 0,
      }}
      viewport={{
        once: true,
        amount: 0.12,
      }}
      transition={{
        duration: 0.65,
        ease: [0.22, 1, 0.36, 1],
      }}
      {...props}
    >
      {children}
    </motion.div>
  );
}
function SectionHeading({ number, eyebrow, title, emphasis, children }) {
  return (
    <div className="section-heading">
      <div>
        <p className="section-kicker">
          <span>{number} /</span> {eyebrow}
        </p>
        <h2>
          {title}
          <br />
          <em>{emphasis}</em>
        </h2>
      </div>
      {children && <div className="section-intro">{children}</div>}
    </div>
  );
}
function fold(text) {
  return text
    .normalize("NFD")
    .replace(/[\u0300-\u036f]/g, "")
    .replace(/đ/g, "d")
    .toLowerCase();
}
export default function HomePage({ sceneStatus, weather }) {
  const reduced = useReducedMotion();
  const [selection, setSelection] = useState(null);
  const [destinationFilter, setDestinationFilter] = useState("Tất cả");
  const [flightFilter, setFlightFilter] = useState("Giá tốt");
  const [search, setSearch] = useState(null);
  const [prompt, setPrompt] = useState("");
  const [suggestion, setSuggestion] = useState(null);
  const [promptError, setPromptError] = useState("");
  const [cabin, setCabin] = useState("Economy");
  const heroRef = useRef(null);
  useEffect(() => {
    const shell = heroRef.current?.closest(".app-shell");
    let frame;
    function update() {
      cancelAnimationFrame(frame);
      frame = requestAnimationFrame(() => {
        const progress = Math.min(
          1,
          window.scrollY / (heroRef.current?.offsetHeight || innerHeight),
        );
        shell?.style.setProperty("--hero-fade", String(1 - progress));
      });
    }
    update();
    window.addEventListener("scroll", update, {
      passive: true,
    });
    window.addEventListener("resize", update);
    return () => {
      cancelAnimationFrame(frame);
      window.removeEventListener("scroll", update);
      window.removeEventListener("resize", update);
      shell?.style.removeProperty("--hero-fade");
    };
  }, []);
  function goTo(id, focus = false) {
    const element = document.getElementById(id);
    element?.scrollIntoView({
      behavior: reduced ? "instant" : "smooth",
      block: "start",
    });
    if (focus)
      element?.focus({
        preventScroll: true,
      });
  }
  function selectRoute(code, fromCode, selectedCabin) {
    setSelection({
      code,
      fromCode,
      cabin: selectedCabin,
      nonce: Date.now(),
    });
    goTo("search");
    document.querySelector("#search .window-fly")?.focus({
      preventScroll: true,
    });
  }
  function searchFlights(payload) {
    setSearch(payload);
    setFlightFilter("Tất cả");
    goTo("flight-heading", true);
  }
  function inspire(e) {
    e.preventDefault();
    if (!prompt.trim()) {
      setPromptError("Hãy nhập một điểm đến hoặc sở thích của bạn.");
      return;
    }
    const text = fold(prompt);
    const exact = destinations.find((d) => text.includes(fold(d.name)));
    const beach = /bien|nghi duong|dao|hoang hon/.test(text);
    const city = /thanh pho|am thuc|van hoa|pho co/.test(text);
    const match =
      exact ||
      (beach ? destinations[1] : city ? destinations[2] : destinations[0]);
    setPromptError("");
    setSuggestion({
      destination: match,
      exact: Boolean(exact || beach || city),
      request: prompt.trim(),
    });
  }
  let visibleTickets = search
    ? tickets.filter(
        (t) => t.from === search.from.code && t.to === search.to.code,
      )
    : tickets;
  if (flightFilter === "Cuối tuần")
    visibleTickets = visibleTickets.filter((t) => t.category === "Cuối tuần");
  if (flightFilter === "Bay thẳng")
    visibleTickets = visibleTickets.filter((t) => t.direct);
  if (flightFilter === "Giá tốt")
    visibleTickets = [...visibleTickets]
      .sort((a, b) => a.price - b.price)
      .slice(0, 3);
  return (
    <>
      <section
        className="home-hero"
        ref={heroRef}
        aria-label="Bắt đầu hành trình"
      >
        <div className="hero-copy">
          <p className="eyebrow">
            <span />
            BAY CÙNG AEROVA
          </p>
          <h1 id="page-heading" tabIndex={-1}>
            Vượt qua tầng mây,
            <br />
            <em>thế giới rộng mở.</em>
          </h1>
          <p className="hero-subtitle">
            Mỗi chuyến bay mở ra một câu chuyện mới. Câu chuyện tiếp theo là của
            bạn.
          </p>
        </div>
        <DestinationWindow onSearch={searchFlights} selection={selection} />
        <WeatherCard weather={weather} />
        <button
          className="scroll-cue explore-cue"
          onClick={() => goTo("destinations")}
        >
          <span>CUỘN ĐỂ KHÁM PHÁ</span>
          <span className="mouse">
            <i />
          </span>
        </button>
        <span className="hero-coordinate">NHẬT KÝ AEROVA — TẬP 01</span>
      </section>
      <div className="home-content">
        <nav className="studio-service-strip" aria-label="Bắt đầu hành trình">
          {[["/flights", "plane", "CHỌN MỘT ĐIỂM ĐẾN", "Đặt vé máy bay"], ["/holidays", "sparkle", "BAY VÀ NGHỈ DƯỠNG", "Khám phá kỳ nghỉ"], ["/transfers/new", "car", "TỪ NHÀ ĐẾN SÂN BAY", "Đặt xe đưa đón"]].map(([to, icon, caption, label]) =>
            <Link className="studio-service-card" key={to} to={to}><span><Icon name={icon} size={24} /></span><div><small>{caption}</small><strong>{label}</strong></div><b aria-hidden="true">↗</b></Link>
          )}
        </nav>
        <section className="discover-section content-section" id="destinations">
          <Reveal>
            <SectionHeading
              number="01"
              eyebrow="MỘT NƠI NÀO ĐÓ ĐANG ĐỢI"
              title="Đi xa một chút,"
              emphasis="thấy mình mới hơn."
            >
              <p>
                Từ biển xanh yên ả đến những thành phố không ngủ. Chọn nơi khiến
                bạn muốn xách vali lên.
              </p>
            </SectionHeading>
          </Reveal>
          <div className="section-toolbar">
            <span className="editorial-note">
              Bốn điểm đến. Vô vàn cảm hứng.
            </span>
            <div
              className="filter-pills"
              role="group"
              aria-label="Loại điểm đến"
            >
              {["Tất cả", "Biển", "Thành phố"].map((f) => (
                <button
                  key={f}
                  aria-pressed={destinationFilter === f}
                  onClick={() => setDestinationFilter(f)}
                >
                  {f}
                </button>
              ))}
            </div>
          </div>
          <div className="destination-grid">
            {destinations
              .filter(
                (d) =>
                  destinationFilter === "Tất cả" ||
                  d.type === destinationFilter,
              )
              .map((d) => (
                <Reveal className="destination-card" key={d.code}>
                  <button
                    onClick={() => selectRoute(d.code)}
                    aria-label={`Khám phá ${d.name}`}
                  >
                    <div className="destination-art">
                      <img
                        src={`/destinations/${d.image}.svg`}
                        alt={`Minh họa ${d.name}`}
                        width="600"
                        height="760"
                        loading="lazy"
                      />
                      <span className="destination-index">
                        0{destinations.indexOf(d) + 1}
                      </span>
                      <span className="destination-code">{d.code}</span>
                      <span className="destination-open">
                        <Arrow diagonal />
                      </span>
                    </div>
                    <div className="destination-caption">
                      <span>
                        {d.country} / {d.type}
                      </span>
                      <h3>{d.name}</h3>
                      <p>{d.line}</p>
                    </div>
                  </button>
                </Reveal>
              ))}
          </div>
          <p className="illustration-note">
            KHÁM PHÁ ĐIỂM ĐẾN / Bộ minh họa cảm hứng du lịch AEROVA
          </p>
        </section>
        <section className="flights-section content-section" id="flights">
          <Reveal>
            <SectionHeading
              number="02"
              eyebrow="HÀNH TRÌNH TIẾP THEO"
              title="Một tấm vé,"
              emphasis="nhiều điều mong chờ."
            >
              <p>Khám phá cách chọn chuyến bay phù hợp với nhịp đi của bạn.</p>
              <span className="demo-badge">Dữ liệu minh họa · Chưa mở bán</span>
            </SectionHeading>
          </Reveal>
          <div className="section-toolbar">
            <h3 id="flight-heading" tabIndex={-1}>
              {search
                ? `${search.from.code} → ${search.to.code}`
                : "Hành trình gợi ý"}
            </h3>
            <div
              className="filter-pills"
              role="group"
              aria-label="Lọc chuyến bay"
            >
              {["Giá tốt", "Cuối tuần", "Bay thẳng", "Tất cả"].map((f) => (
                <button
                  key={f}
                  aria-pressed={flightFilter === f}
                  onClick={() => setFlightFilter(f)}
                >
                  {f}
                </button>
              ))}
            </div>
          </div>
          {search && (
            <div className="search-summary">
              <span>
                Yêu cầu của bạn: {search.departure}
                {search.tripType === "round"
                  ? ` → ${search.returnDate}`
                  : " · Một chiều"}{" "}
                · {search.passengers} khách · {search.cabin}. Các thẻ bên dưới
                chỉ minh họa đường bay, chưa kiểm tra ngày hoặc hạng ghế.
              </span>
              <button onClick={() => setSearch(null)}>
                Xóa bộ lọc đường bay ×
              </button>
            </div>
          )}
          <div className="ticket-grid" aria-live="polite">
            {visibleTickets.length ? (
              visibleTickets.map((t) => (
                <article className="flight-ticket" key={t.from + t.to}>
                  <div className="ticket-top">
                    <span>AEROVA / KHÁM PHÁ</span>
                    <span>{t.category}</span>
                  </div>
                  <div className="ticket-route">
                    <div>
                      <strong>{t.from}</strong>
                      <span>{t.fromName}</span>
                    </div>
                    <div className="route-line">
                      <span>✈</span>
                      <small>{t.duration}</small>
                    </div>
                    <div>
                      <strong>{t.to}</strong>
                      <span>{t.toName}</span>
                    </div>
                  </div>
                  <div className="ticket-bottom">
                    <div>
                      <small>Giá mẫu / khách / chiều</small>
                      <strong>{money(t.price)}</strong>
                    </div>
                    <button
                      onClick={() => selectRoute(t.to, t.from, "Economy")}
                      aria-label={`Chọn hành trình ${t.from} đến ${t.to}`}
                    >
                      <Arrow />
                    </button>
                  </div>
                </article>
              ))
            ) : (
              <div className="empty-flights">
                <h3>Chưa có hành trình mẫu phù hợp.</h3>
                <p>
                  Chúng mình hiện có một số đường bay minh họa; đây không phải
                  kết quả kiểm tra tình trạng vé.
                </p>
                <button
                  className="outline-button"
                  onClick={() => {
                    setSearch(null);
                    setFlightFilter("Tất cả");
                  }}
                >
                  Xem tất cả hành trình mẫu <Arrow />
                </button>
              </div>
            )}
          </div>
          <Link className="outline-button" to="/flights">
            Mở lịch bay & thanh toán mô phỏng →
          </Link>
          <p className="fine-print">
            Giá và thời lượng dùng để trình bày giao diện, không phải báo giá
            hay lịch bay thực tế. Chọn hành trình để điền form; thao tác này
            không giữ chỗ hoặc tạo vé.
          </p>
        </section>
        <section className="experience-section" id="experience">
          <div className="experience-orbit" aria-hidden="true" />
          <Reveal className="experience-inner">
            <div className="experience-copy">
              <p className="section-kicker">03 / TRẢI NGHIỆM TRÊN MÂY</p>
              <h2>
                Hành trình đẹp
                <br />
                bắt đầu từ <em>cảm giác.</em>
              </h2>
              <p>
                Một khoảng dừng giữa hai điểm đến. Chọn hạng ghế bạn muốn khám
                phá cho chuyến đi sắp tới.
              </p>
              <div
                className="cabin-options"
                role="group"
                aria-label="Hạng ghế gợi ý"
              >
                {["Economy", "Premium Economy", "Business"].map((c) => (
                  <button
                    key={c}
                    aria-pressed={cabin === c}
                    onClick={() => setCabin(c)}
                  >
                    {cabinLabels[c]}
                  </button>
                ))}
              </div>
              <div className="cabin-description" aria-live="polite">
                <h3>{cabinLabels[cabin]}</h3>
                <p>
                  {cabin === "Business"
                    ? "Dành thêm sự riêng tư và thoải mái cho hành trình của bạn."
                    : cabin === "Premium Economy"
                      ? "Thêm không gian để thư giãn và tận hưởng chuyến đi."
                      : "Bắt đầu những khám phá mới với lựa chọn gần gũi, linh hoạt."}
                </p>
              </div>
              <button
                className="light-button"
                onClick={() => selectRoute("DAD", undefined, cabin)}
              >
                Chọn hạng ghế này <Arrow />
              </button>
              <small className="experience-note">
                Giới thiệu ý tưởng trải nghiệm. Dịch vụ thực tế tùy hãng và loại
                vé.
              </small>
            </div>
            <div className="airplane-window" aria-hidden="true">
              <div className="window-sun" />
              <div className="window-cloud cloud-one" />
              <div className="window-cloud cloud-two" />
              <div className="window-wing" />
              <span>
                CÒN NHIỀU ĐIỀU
                <br />
                <em>đang chờ bạn.</em>
              </span>
            </div>
            <span className="experience-coordinate">
              TẠM RỜI NHỊP SỐNG THƯỜNG NGÀY / AEROVA
            </span>
          </Reveal>
        </section>
        <section className="assistant-section content-section" id="inspiration">
          <Reveal>
            <SectionHeading
              number="04"
              eyebrow="CHƯA BIẾT ĐI ĐÂU?"
              title="Bắt đầu bằng"
              emphasis="một điều bạn thích."
            >
              <p>
                Biển, ẩm thực hay những con phố lạ? Thử phác thảo một hành trình
                từ cảm hứng của bạn.
              </p>
            </SectionHeading>
          </Reveal>
          <Reveal className="inspiration-layout">
            <div className="inspiration-aside">
              <span className="sparkle" aria-hidden="true">
                ✧
              </span>
              <h3>
                Chuyến đi tiếp theo,
                <br />
                <em>bắt đầu từ đây.</em>
              </h3>
              <p>Góc trải nghiệm trợ lý hành trình</p>
              <span className="demo-badge">Gợi ý mẫu · Chưa kết nối AI</span>
              <p className="assistant-limit">
                Bản thử nghiệm ghép từ khóa với 4 điểm đến và lịch trình 3 ngày
                có sẵn. Chưa tính ngân sách, ngày đi hoặc tình trạng vé.
              </p>
            </div>
            <div className="inspiration-composer">
              <form onSubmit={inspire}>
                <label htmlFor="trip-prompt">
                  Chuyến đi trong mơ của bạn thế nào?
                </label>
                <textarea
                  id="trip-prompt"
                  rows="3"
                  maxLength="500"
                  value={prompt}
                  onChange={(e) => setPrompt(e.target.value)}
                  placeholder="Mình muốn đến một nơi có biển, ngắm hoàng hôn và nghỉ ngơi…"
                  aria-describedby={promptError ? "prompt-error" : undefined}
                  aria-invalid={Boolean(promptError)}
                />
                <div className="prompt-examples">
                  {[
                    "Biển và hoàng hôn",
                    "Ẩm thực Hà Nội",
                    "Khám phá Tokyo",
                  ].map((p) => (
                    <button
                      type="button"
                      key={p}
                      onClick={() => {
                        setPrompt(p);
                        document.getElementById("trip-prompt")?.focus();
                      }}
                    >
                      {p} <span>↗</span>
                    </button>
                  ))}
                </div>
                {promptError && (
                  <p id="prompt-error" className="form-error" role="alert">
                    {promptError}
                  </p>
                )}
                <button type="submit" className="primary-home-button">
                  Gợi ý hành trình mẫu <Arrow />
                </button>
              </form>
              <div aria-live="polite">
                {suggestion && (
                  <div className="suggestion-result">
                    <p className="section-kicker">MỘT Ý TƯỞNG DÀNH CHO BẠN</p>
                    <h3>03 ngày ở {suggestion.destination.name}</h3>
                    <p>
                      {suggestion.exact
                        ? "Lịch trình mẫu theo điểm đến hoặc sở thích bạn nhập."
                        : "Chưa nhận ra điểm đến trong yêu cầu. Bạn có thể tham khảo Đà Nẵng hoặc thử một trong các gợi ý phía trên."}
                    </p>
                    <ol>
                      {suggestion.destination.days.map((day, i) => (
                        <li key={day}>
                          <span>NGÀY 0{i + 1}</span>
                          <p>{day}</p>
                        </li>
                      ))}
                    </ol>
                    <button
                      className="text-link"
                      onClick={() => selectRoute(suggestion.destination.code)}
                    >
                      Chọn {suggestion.destination.name} làm điểm đến <Arrow />
                    </button>
                  </div>
                )}
              </div>
            </div>
          </Reveal>
        </section>
        <section className="faq-section content-section" id="faq">
          <Reveal className="faq-layout">
            <div>
              <p className="section-kicker">05 / TRƯỚC KHI CẤT CÁNH</p>
              <h2>
                Để bạn
                <br />
                <em>an tâm hơn.</em>
              </h2>
              <p>
                Những điều nhỏ cần biết
                <br />
                trước một hành trình lớn.
              </p>
            </div>
            <div className="faq-list">
              {faqs.map(([q, a], i) => (
                <details key={q}>
                  <summary>
                    <span className="faq-number">0{i + 1}</span>
                    <span>{q}</span>
                    <span className="faq-plus" aria-hidden="true">
                      +
                    </span>
                  </summary>
                  <p>{a}</p>
                </details>
              ))}
            </div>
          </Reveal>
        </section>
        <footer className="home-footer">
          <div className="footer-invite">
            <p className="section-kicker">THẾ GIỚI ĐANG CHỜ BẠN</p>
            <h2>
              Điều tuyệt vời tiếp theo
              <br />
              <em>bắt đầu từ đây.</em>
            </h2>
            <div>
              <button className="light-button" onClick={() => goTo("search")}>
                Tìm hành trình <Arrow />
              </button>
              <Link className="footer-account" to="/register">
                Tạo tài khoản AEROVA <Arrow diagonal />
              </Link>
            </div>
          </div>
          <div className="footer-bottom">
            <Link className="footer-brand" to="/">
              ✈ AEROVA
            </Link>
            <nav aria-label="Liên kết cuối trang">
              <a href="#destinations">Điểm đến</a>
              <Link to="/holidays">Vé bay & kỳ nghỉ</Link>
              <a href="#inspiration">Cảm hứng</a>
              <a href="#faq">Câu hỏi thường gặp</a>
              <Link to="/account">Tài khoản</Link>
            </nav>
            <span>© {new Date().getFullYear()} AEROVA</span>
          </div>
        </footer>
      </div>
    </>
  );
}
