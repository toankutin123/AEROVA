import { useEffect, useRef, useState } from "react";
import {
  CITIES,
  REFRESH_MS,
  STALE_MS,
  loadWeather,
  locateCity,
} from "../../shared/services/weather.js";
function initialSource() {
  try {
    const saved = localStorage.getItem("aerova-weather-city");
    return CITIES.some((c) => c.id === saved) ? saved : "device";
  } catch {
    return "device";
  }
}
export default function useLocalWeather() {
  const [source, setSource] = useState(initialSource);
  const [position, setPosition] = useState(null);
  const [place, setPlace] = useState(null);
  const [geoError, setGeoError] = useState("");
  const [nameError, setNameError] = useState(false);
  const [data, setData] = useState(null);
  const [error, setError] = useState("");
  const [loading, setLoading] = useState(false);
  const [attempt, setAttempt] = useState(0);
  const [refreshKey, setRefreshKey] = useState(0);
  const [now, setNow] = useState(Date.now());
  const [preview, setPreview] = useState(null);
  const lastRequest = useRef(0);
  useEffect(() => {
    const timer = setInterval(() => setNow(Date.now()), 15000);
    return () => clearInterval(timer);
  }, []);
  useEffect(() => {
    try {
      if (source === "device") localStorage.removeItem("aerova-weather-city");
      else localStorage.setItem("aerova-weather-city", source);
    } catch {
      /* Storage can be disabled. */
    }
    setPosition(null);
    setData(null);
    setPlace(null);
    setGeoError("");
    setError("");
    setNameError(false);
    const city = CITIES.find((c) => c.id === source);
    if (city) {
      setPosition({
        ...city,
        source,
      });
      setPlace({
        key: `${source}|${city.latitude}|${city.longitude}`,
        name: city.name,
      });
      return;
    }
    if (!window.isSecureContext || !navigator.geolocation) {
      setGeoError(
        "Không truy cập được vị trí. Hãy dùng HTTPS hoặc chọn thành phố.",
      );
      return;
    }
    let active = true;
    const watch = navigator.geolocation.watchPosition(
      (result) => {
        if (!active) return;
        const { latitude, longitude } = result.coords;
        if (
          !Number.isFinite(latitude) ||
          !Number.isFinite(longitude) ||
          Math.abs(latitude) > 90 ||
          Math.abs(longitude) > 180
        ) {
          setGeoError("Vị trí không hợp lệ. Hãy chọn thành phố.");
          return;
        }
        setGeoError("");
        setPosition((previous) =>
          previous &&
          Math.hypot(
            previous.latitude - latitude,
            previous.longitude - longitude,
          ) < 0.025
            ? previous
            : {
                latitude,
                longitude,
                source: "device",
              },
        );
      },
      (failure) => {
        if (!active) return;
        setGeoError(
          failure.code === 1
            ? "Chưa được cấp quyền vị trí. Bạn có thể cho phép trong trình duyệt hoặc chọn thành phố."
            : "Chưa lấy được vị trí. Hãy thử lại hoặc chọn thành phố.",
        );
        if (failure.code === 1) {
          setPosition(null);
          setData(null);
          setPlace(null);
        }
      },
      {
        enableHighAccuracy: false,
        timeout: 12000,
        maximumAge: 60000,
      },
    );
    return () => {
      active = false;
      navigator.geolocation.clearWatch(watch);
    };
  }, [source, attempt]);
  useEffect(() => {
    if (!position) return;
    if (source !== "device" || position.source !== "device") return;
    let active = true;
    const controller = new AbortController();
    setPlace(null);
    setNameError(false);
    locateCity(position, controller.signal)
      .then((name) => {
        if (active)
          setPlace({
            key: `${source}|${position.latitude}|${position.longitude}`,
            name,
          });
      })
      .catch(() => {
        if (active) setNameError(true);
      });
    return () => {
      active = false;
      controller.abort();
    };
  }, [position, source]);
  // Clear previous-location data immediately; never label another city's weather as local.
  useEffect(() => {
    setData(null);
    setError("");
  }, [position]);
  useEffect(() => {
    if (!position || position.source !== source) {
      setLoading(false);
      return;
    }
    let active = true;
    const controller = new AbortController();
    lastRequest.current = Date.now();
    setLoading(true);
    setError("");
    loadWeather(position, controller.signal)
      .then((value) => {
        if (active) {
          setData({
            ...value,
            positionKey: `${source}|${position.latitude}|${position.longitude}`,
          });
          setNow(Date.now());
        }
      })
      .catch(() => {
        if (active)
          setError(
            "Không cập nhật được thời tiết. Kiểm tra kết nối rồi thử lại.",
          );
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
      controller.abort();
    };
  }, [position, source, refreshKey]);
  useEffect(() => {
    const refreshIfDue = () => {
      setNow(Date.now());
      if (
        position &&
        !document.hidden &&
        Date.now() - lastRequest.current >= REFRESH_MS
      )
        setRefreshKey((k) => k + 1);
    };
    const timer = setInterval(refreshIfDue, 60000);
    document.addEventListener("visibilitychange", refreshIfDue);
    window.addEventListener("online", refreshIfDue);
    return () => {
      clearInterval(timer);
      document.removeEventListener("visibilitychange", refreshIfDue);
      window.removeEventListener("online", refreshIfDue);
    };
  }, [position]);
  const currentData =
    position?.source === source &&
    data?.positionKey === `${source}|${position.latitude}|${position.longitude}`
      ? data
      : null;
  const stale = currentData ? now - currentData.sampledAt > STALE_MS : false;
  function chooseSource(value) {
    setPreview(null);
    setSource(value);
    if (value === source && value === "device") setAttempt((n) => n + 1);
  }
  function refresh() {
    if (!position) setAttempt((n) => n + 1);
    else setRefreshKey((k) => k + 1);
  }
  return {
    source,
    placeName:
      position?.source === source
        ? place?.key === `${source}|${position.latitude}|${position.longitude}`
          ? place.name
          : "Vị trí của bạn"
        : "Chưa có vị trí",
    position,
    nameError,
    geoError,
    data: currentData,
    error,
    loading,
    now,
    stale,
    preview,
    setPreview,
    chooseSource,
    refresh,
    mode: preview || (currentData && !stale ? currentData.mode : "cloudy"),
    isDay: preview ? true : currentData && !stale ? currentData.isDay : true,
  };
}
