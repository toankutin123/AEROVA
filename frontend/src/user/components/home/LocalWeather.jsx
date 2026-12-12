import { useEffect, useRef } from "react";
import { CITIES, localTime } from "../../../shared/services/weather.js";
import Icon from "../../../shared/components/Icon.jsx";
export function WeatherControls({ weather }) {
  const details = useRef(null);
  useEffect(() => {
    const outside = (e) => {
      if (!details.current?.contains(e.target))
        details.current?.removeAttribute("open");
    };
    const escape = (e) => {
      if (e.key === "Escape" && details.current?.open) {
        details.current.removeAttribute("open");
        details.current.querySelector("summary")?.focus();
      }
    };
    document.addEventListener("pointerdown", outside);
    document.addEventListener("keydown", escape);
    return () => {
      document.removeEventListener("pointerdown", outside);
      document.removeEventListener("keydown", escape);
    };
  }, []);
  return (
    <div className="weather-controls">
      <div
        className="weather-switch glass-chip"
        role="group"
        aria-label="Chế độ thời tiết"
      >
        <button
          type="button"
          className={!weather.preview ? "active" : ""}
          aria-pressed={!weather.preview}
          onClick={() => weather.setPreview(null)}
        >
          <span
            className={`weather-live-dot ${weather.data && !weather.stale ? "connected" : ""}`}
          />
          Tự động
        </button>
        <details className="weather-settings" ref={details}>
          <summary aria-label="Cài đặt vị trí và thời tiết">
            Vị trí <span aria-hidden="true">⌄</span>
          </summary>
          <div className="weather-settings-panel">
            <p className="weather-panel-title">Bầu trời nơi bạn ở</p>
            <label htmlFor="weather-location">Lấy thời tiết theo</label>
            <select
              id="weather-location"
              value={weather.source}
              onChange={(e) => weather.chooseSource(e.target.value)}
            >
              <option value="device">Vị trí thiết bị</option>
              {CITIES.map((city) => (
                <option key={city.id} value={city.id}>
                  {city.name}
                </option>
              ))}
            </select>
            <p className="weather-permission-note">
              Khi bạn cho phép, vị trí thiết bị được gửi đến Open‑Meteo và
              BigDataCloud để lấy thời tiết và tên thành phố. AEROVA không lưu
              tọa độ.
            </p>
            {weather.geoError && (
              <p className="weather-error" role="status">
                {weather.geoError}
              </p>
            )}
            <div className="weather-panel-actions">
              <button
                type="button"
                disabled={weather.loading}
                onClick={weather.refresh}
              >
                {weather.loading ? "Đang cập nhật…" : "Cập nhật lại"}
              </button>
              {weather.source === "device" && (
                <button
                  type="button"
                  onClick={() => weather.chooseSource("device")}
                >
                  Lấy lại vị trí
                </button>
              )}
            </div>
            <div className="weather-preview">
              <span>Xem thử hiệu ứng</span>
              <button
                type="button"
                aria-pressed={weather.preview === "sunny"}
                onClick={() => weather.setPreview("sunny")}
              >
                <Icon name="sun" size={13} />
                Nắng
              </button>
              <button
                type="button"
                aria-pressed={weather.preview === "storm"}
                onClick={() => weather.setPreview("storm")}
              >
                <Icon name="storm" size={13} />
                Dông
              </button>
            </div>
            {weather.preview && (
              <p className="weather-permission-note">
                Đang xem thử. Bấm “Tự động” để trở lại thời tiết địa phương.
              </p>
            )}
          </div>
        </details>
      </div>
    </div>
  );
}
export function WeatherCard({ weather }) {
  const { data, now, stale, preview } = weather;
  const openSettings = () => {
    const details = document.querySelector(".weather-settings");
    if (details) {
      details.open = true;
      details.scrollIntoView({
        behavior: "instant",
        block: "center",
      });
      details.querySelector("select")?.focus({
        preventScroll: true,
      });
    }
  };
  return (
    <aside
      className="local-weather-card glass-chip"
      aria-label="Thời tiết tại vị trí của bạn"
      data-state={stale ? "stale" : data ? "ready" : "pending"}
    >
      <span className="local-weather-icon" aria-hidden="true">
        <Icon size={30} name={data ? {
          sunny: data.isDay ? "sun" : "moon", cloudy: "cloud", rain: "rain",
          storm: "storm", fog: "fog", snow: "snow",
        }[data.mode] : "location"} />
      </span>
      <div className="local-weather-copy">
        <div className="local-weather-heading">
          <strong>{weather.placeName}</strong>
          <span aria-hidden="true">—</span>
          <time>{localTime(now, data?.timezone)}</time>
          {data && (
            <span className="weather-temperature">{data.temperature}°C</span>
          )}
        </div>
        <p className="local-weather-description">
          {data
            ? data.description
            : weather.geoError
              ? "Cần chọn vị trí để lấy thời tiết"
              : weather.error
                ? "Chưa có dữ liệu thời tiết"
                : "Đang lấy vị trí và thời tiết…"}
        </p>
        <p className="local-weather-meta">
          {preview ? "Đang xem thử hiệu ứng · " : ""}
          {data
            ? `${weather.source === "device" ? (weather.geoError ? "Vị trí gần nhất" : "Theo vị trí") : "Thành phố đã chọn"} · Dữ liệu ${localTime(data.sampledAt, data.timezone)}${stale ? " · Đã cũ" : ""}`
            : weather.position
              ? "Đang chờ dữ liệu thời tiết"
              : "Cho phép vị trí hoặc chọn thành phố"}
        </p>
        {weather.nameError && (
          <p className="local-weather-meta">
            Chưa lấy được tên thành phố; thời tiết vẫn theo tọa độ.
          </p>
        )}
        {weather.error && (
          <p className="weather-inline-error" role="status">
            {data
              ? "Chưa làm mới được dữ liệu. "
              : "Không kết nối được thời tiết. "}
            <button onClick={weather.refresh} disabled={weather.loading}>
              Thử lại
            </button>
          </p>
        )}
        <div className="weather-card-links">
          <button type="button" onClick={openSettings}>
            {weather.source === "device" ? "Chọn vị trí" : "Đổi thành phố"}
          </button>
          <span aria-hidden="true">·</span>
          <a href="https://open-meteo.com/" target="_blank" rel="noreferrer">
            Open‑Meteo
          </a>
          {weather.source === "device" && (
            <>
              <span aria-hidden="true">/</span>
              <a
                href="https://www.bigdatacloud.com/"
                target="_blank"
                rel="noreferrer"
              >
                BigDataCloud
              </a>
            </>
          )}
        </div>
      </div>
    </aside>
  );
}
