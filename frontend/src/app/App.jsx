import PreferencesPage from "../user/pages/ai/PreferencesPage.jsx";
import AssistantPage from "../user/pages/ai/AssistantPage.jsx";
import { HolidayCheckout } from "../user/pages/holidays/HolidayCheckout.jsx";
import { HolidayOrders } from "../shared/features/holidays/HolidayOrders.jsx";
import {
  lazy,
  Suspense,
  useCallback,
  useEffect,
  useMemo,
  useState,
} from "react";
import { AnimatePresence, motion, useReducedMotion } from "framer-motion";
import {
  Link,
  NavLink,
  Navigate,
  Route,
  Routes,
  useLocation,
} from "react-router-dom";
import HomePage from "../user/pages/home/HomePage.jsx";
import Icon from "../shared/components/Icon.jsx";
import useLocalWeather from "../user/hooks/useLocalWeather.js";
import { WeatherControls } from "../user/components/home/LocalWeather.jsx";
import HolidaysPage, {
  HolidayDetail,
} from "../user/pages/holidays/HolidaysPage.jsx";
import AuthPage from "../user/pages/auth/AuthPage.jsx";
import AdminPage from "../admin/pages/AdminPage.jsx";
import AccountMenu from "../shared/components/AccountMenu.jsx";
import FloatingAssistant from "../user/components/ai/FloatingAssistant.jsx";
import { FlightBookingV2 as FlightsPage } from "../user/pages/flights/FlightBookingPage.jsx";
import { BookingDetailPage } from "../user/pages/flights/BookingDetailPage.jsx";
import { TicketCheck } from "../user/pages/flights/TicketCheckPage.jsx";
import TransferPage from "../user/pages/transfers/TransferPage.jsx";
import AccountPage from "../user/pages/account/MemberPage.jsx";
import { RequireAuth, RequireAdmin } from "../shared/auth/RouteGuards.jsx";
import useJourneyMotion from "../shared/hooks/useJourneyMotion.js";
import { CinemaToggle, useCinematicMotion } from "../shared/context/CinematicContext.jsx";
import useCinematicDepth from "../shared/hooks/useCinematicDepth.js";
const AirplaneScene = lazy(
  () => import("../user/components/home/AirplaneScene.jsx"),
);
function PlaneMark() {
  return (
    <svg viewBox="0 0 28 28" aria-hidden="true">
      <path
        d="M25.4 14.8 16.8 12l-5.2-8.3-2.4.8 2.6 7-6.9-1.2-2.6-2.6-1.6.6 1.5 4.5 7.8 2.1-7.8 2.1-1.5 4.5 1.6.6 2.6-2.6 6.9-1.2-2.6 7 2.4.8 5.2-8.3 8.6-2.8c1.1-.4 1.1-2 0-2.4Z"
        fill="currentColor"
      />
    </svg>
  );
}
function WeatherOverlay({ mode, reduced }) {
  const [lightning, setLightning] = useState({
    active: false,
    x: 70,
  });
  const drops = useMemo(
    () =>
      Array.from(
        {
          length: 72,
        },
        (_, id) => ({
          id,
          left: (id * 11.7) % 100,
          delay: -((id * 0.19) % 2.8),
          duration: 0.62 + ((id * 37) % 65) / 100,
          length: 70 + ((id * 23) % 90),
          drift: 18 + ((id * 29) % 18),
        }),
      ),
    [],
  );
  useEffect(() => {
    if (mode !== "storm" || reduced) {
      setLightning({
        active: false,
        x: 70,
      });
      return;
    }
    let waiting, fading;
    const schedule = () => {
      waiting = window.setTimeout(
        () => {
          setLightning({
            active: true,
            x: 12 + Math.random() * 76,
          });
          fading = window.setTimeout(() => {
            setLightning((v) => ({
              ...v,
              active: false,
            }));
            schedule();
          }, 240);
        },
        2600 + Math.random() * 3600,
      );
    };
    schedule();
    return () => {
      window.clearTimeout(waiting);
      window.clearTimeout(fading);
    };
  }, [mode, reduced]);
  return (
    <div
      className={`storm-overlay ${["storm", "rain", "snow"].includes(mode) ? "active" : ""} weather-overlay-${mode}`}
      aria-hidden="true"
    >
      <div className={`lightning-flash ${lightning.active ? "active" : ""}`} />
      <div
        className={`lightning-bolt ${lightning.active ? "active" : ""}`}
        style={{
          left: `${lightning.x}%`,
        }}
      >
        <i className="bolt-main" />
        <i className="bolt-branch" />
      </div>
      <div className="storm-rain">
        {drops.map((d) => (
          <span
            key={d.id}
            className="rain-drop"
            style={{
              left: `${d.left}%`,
              height: `${d.length}px`,
              animationDuration: `${d.duration}s`,
              animationDelay: `${d.delay}s`,
              "--rain-drift": `${d.drift}vw`,
            }}
          />
        ))}
      </div>
    </div>
  );
}
export default function App() {
  const [sceneStatus, setSceneStatus] = useState("loading");
  const weather = useLocalWeather();
  const weatherMode = weather.mode;
  const location = useLocation();
  const cinemaEnabled = useCinematicMotion();
  const reduced = useReducedMotion() || (location.pathname !== "/" && !cinemaEnabled);
  useJourneyMotion(location.pathname, reduced);
  const isHome = location.pathname === "/";
  useCinematicDepth(cinemaEnabled && !isHome);
  const isAdmin =
    location.pathname === "/admin" || location.pathname.startsWith("/admin/");
  const isMember =
    [
      "/preferences",
      "/assistant",
      "/account",
      "/account/password",
      "/saved",
      "/my-trips",
      "/flights",
      "/notifications",
      "/ticket-check",
    ].includes(location.pathname) ||
    location.pathname.startsWith("/my-trips/") ||
    location.pathname.startsWith("/transfers") ||
    location.pathname.startsWith("/driver/");
  const isPortal =
    isAdmin ||
    isMember ||
    location.pathname.startsWith("/holiday-orders") ||
    location.pathname.startsWith("/holiday-checkout");
  const isHolidays =
    location.pathname === "/holidays" ||
    location.pathname.startsWith("/holidays/");
  const sceneMode = isHome
    ? "home"
    : isHolidays || isPortal
      ? "holidays"
      : location.pathname === "/register"
        ? "register"
        : location.pathname === "/login"
          ? "login"
          : "account";
  const handleSceneLoaded = useCallback(() => setSceneStatus("ready"), []);
  const handleSceneError = useCallback(() => setSceneStatus("error"), []);
  useEffect(() => {
    const labels = {
      "/holidays": "Vé bay & kỳ nghỉ",
      "/flights": "Đặt vé máy bay",
      "/holidays/danang": "Gói kỳ nghỉ Đà Nẵng",
      "/holidays/phuquoc": "Gói kỳ nghỉ Phú Quốc",
      "/holidays/dalat": "Gói kỳ nghỉ Đà Lạt",
      "/login": "Đăng nhập",
      "/register": "Tạo tài khoản",
      "/forgot-password": "Quên mật khẩu",
      "/reset-password": "Đặt lại mật khẩu",
      "/account": "Tài khoản",
      "/my-trips": "Chuyến đi của tôi",
      "/transfers": "Chuyến xe của tôi",
      "/transfers/new": "Đặt xe sân bay",
      "/driver/register": "Đăng ký tài xế",
      "/driver/jobs": "Khu vực tài xế",
      "/notifications": "Thông báo",
    };
    document.title = `${labels[location.pathname] || (isAdmin ? "Quản trị" : location.pathname === "/saved" ? "Kỳ nghỉ đã lưu" : "Vượt qua tầng mây")} — AEROVA`;
    window.scrollTo({
      top: 0,
      behavior: "instant",
    });
  }, [location.pathname]);
  useEffect(() => {
    if (!isHome || !location.hash) return;
    const timer = window.setTimeout(
      () =>
        document.getElementById(location.hash.slice(1))?.scrollIntoView({
          behavior: reduced ? "instant" : "smooth",
          block: "start",
        }),
      650,
    );
    return () => window.clearTimeout(timer);
  }, [isHome, location.hash, reduced]);
  function focusPage() {
    (location.hash === "#search"
      ? document.querySelector("#search a, #search select")
      : document.getElementById("page-heading")
    )?.focus({
      preventScroll: true,
    });
  }
  return (
    <main
      data-weather={weatherMode}
      data-night={!weather.isDay}
      data-cinematic={cinemaEnabled ? "on" : "off"}
      className={`app-shell ${isHome ? "home-shell" : isPortal ? "portal-shell" : isHolidays ? "holidays-shell" : "auth-shell"}`}
    >
      {!isPortal && !isHolidays && (
        <Suspense fallback={<div className="scene-mount" aria-hidden="true" />}>
          <AirplaneScene
            onLoaded={handleSceneLoaded}
            onError={handleSceneError}
            weatherMode={weatherMode}
            isDay={weather.isDay}
            sceneMode={sceneMode}
            motionEnabled={isHome || cinemaEnabled}
          />
        </Suspense>
      )}
      <div className="sky-vignette" aria-hidden="true" />
      <div className="grain" aria-hidden="true" />
      <WeatherOverlay mode={weatherMode} reduced={reduced} />
      {!isHolidays && !isPortal && <WeatherControls weather={weather} />}
      {!isPortal && (
        <header className="topbar">
          <Link className="brand" to="/" aria-label="AEROVA — trang chủ">
            <span className="brand-mark">
              <PlaneMark />
            </span>
            <span>AEROVA</span>
          </Link>
          <nav className="nav-links" aria-label="Điều hướng chính">
            <NavLink to="/" end>
              Trang chủ
            </NavLink>
            <Link to="/flights">Chuyến bay</Link>
            <NavLink to="/holidays">Kỳ nghỉ</NavLink>
            <NavLink to="/account">Thành viên AEROVA</NavLink>
          </nav>
          <div className="nav-actions">
            {!isHome && <CinemaToggle />}
            <Link
              className="mobile-holidays-link"
              to={isHolidays ? "/" : "/holidays"}
            >
              {isHolidays ? "Trang chủ" : "Kỳ nghỉ"}
            </Link>
            <AccountMenu />
            <Link className="nav-cta" to="/my-trips">
              <span className="nav-cta-full">Chuyến đi của tôi</span><span className="nav-cta-short">Chuyến đi</span> <Icon name="arrow" size={16} />
            </Link>
          </div>
        </header>
      )}
      <AnimatePresence mode="wait" initial={false}>
        <motion.div
          className={`page-layer ${isHome ? "home-page" : isHolidays ? "holiday-page-layer" : "auth-page"}`}
          key={location.pathname}
          initial={{
            opacity: 0,
            y: reduced ? 0 : 18,
            scale: reduced ? 1 : 0.992,
            filter: reduced ? "none" : "blur(5px)",
          }}
          animate={{
            opacity: 1,
            y: 0,
            scale: 1,
            filter: "blur(0px)",
            transitionEnd: {
              filter: "none",
            },
          }}
          exit={{
            opacity: 0,
            y: reduced ? 0 : -12,
            scale: reduced ? 1 : 0.994,
            filter: reduced ? "none" : "blur(4px)",
            transition: {
              duration: reduced ? 0 : 0.18,
            },
          }}
          transition={{
            duration: reduced ? 0 : 0.58,
            ease: [0.22, 1, 0.36, 1],
          }}
          onAnimationComplete={focusPage}
        >
          <Routes location={location}>
            <Route
              path="/flights"
              element={
                <RequireAuth>
                  <FlightsPage />
                </RequireAuth>
              }
            />
            <Route
              path="/my-trips/:id"
              element={
                <RequireAuth>
                  <BookingDetailPage />
                </RequireAuth>
              }
            />
            <Route
              path="/ticket-check"
              element={
                <RequireAuth>
                  <TicketCheck />
                </RequireAuth>
              }
            />
            <Route
              path="/admin/*"
              element={
                <RequireAdmin>
                  <AdminPage />
                </RequireAdmin>
              }
            />
            <Route
              path="/transfers/*"
              element={
                <RequireAuth>
                  <TransferPage />
                </RequireAuth>
              }
            />
            <Route
              path="/driver/*"
              element={
                <RequireAuth>
                  <TransferPage />
                </RequireAuth>
              }
            />
            <Route
              path="/notifications"
              element={
                <RequireAuth>
                  <TransferPage />
                </RequireAuth>
              }
            />
            <Route
              path="/holiday-checkout/:id"
              element={
                <RequireAuth>
                  <HolidayCheckout />
                </RequireAuth>
              }
            />
            <Route
              path="/holiday-orders"
              element={
                <RequireAuth>
                  <HolidayOrders />
                </RequireAuth>
              }
            />
            <Route
              path="/holiday-orders/:id"
              element={
                <RequireAuth>
                  <HolidayOrders />
                </RequireAuth>
              }
            />
            <Route
              path="/saved"
              element={
                <RequireAuth>
                  <AccountPage />
                </RequireAuth>
              }
            />
            <Route
              path="/account/password"
              element={
                <RequireAuth>
                  <AccountPage />
                </RequireAuth>
              }
            />
            <Route path="/holidays" element={<HolidaysPage />} />
            <Route
              path="/holidays/:id"
              element={<HolidayDetail key={location.pathname} />}
            />
            <Route
              path="/"
              element={<HomePage sceneStatus={sceneStatus} weather={weather} />}
            />
            <Route
              path="/login"
              element={<AuthPage key="login" mode="login" />}
            />
            <Route
              path="/register"
              element={<AuthPage key="register" mode="register" />}
            />
            <Route
              path="/forgot-password"
              element={<AuthPage key="forgot" mode="forgot" />}
            />
            <Route
              path="/reset-password"
              element={<AuthPage key="reset" mode="reset" />}
            />
            <Route
              path="/preferences"
              element={
                <RequireAuth>
                  <PreferencesPage />
                </RequireAuth>
              }
            />
            <Route
              path="/assistant"
              element={
                <RequireAuth>
                  <AssistantPage />
                </RequireAuth>
              }
            />
            <Route
              path="/account"
              element={
                <RequireAuth>
                  <AccountPage />
                </RequireAuth>
              }
            />
            <Route
              path="/my-trips"
              element={
                <RequireAuth>
                  <AccountPage trips />
                </RequireAuth>
              }
            />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </motion.div>
      </AnimatePresence>
      <FloatingAssistant />
      {!isHome && !isHolidays && !isPortal && (
        <div className="footer-note">
          AEROVA / {new Date().getFullYear()} — THẾ GIỚI RỘNG MỞ
        </div>
      )}
    </main>
  );
}
