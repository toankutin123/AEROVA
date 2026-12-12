export const REFRESH_MS = 10 * 60 * 1000;
export const STALE_MS = 30 * 60 * 1000;
export const CITIES = [
  {
    id: "hanoi",
    name: "Hà Nội",
    latitude: 21.03,
    longitude: 105.85,
  },
  {
    id: "hcm",
    name: "TP. Hồ Chí Minh",
    latitude: 10.82,
    longitude: 106.63,
  },
  {
    id: "danang",
    name: "Đà Nẵng",
    latitude: 16.05,
    longitude: 108.2,
  },
  {
    id: "phuquoc",
    name: "Phú Quốc",
    latitude: 10.23,
    longitude: 103.98,
  },
  {
    id: "tokyo",
    name: "Tokyo",
    latitude: 35.68,
    longitude: 139.69,
  },
];
const descriptions = {
  0: "Trời quang",
  1: "Ít mây",
  2: "Mây rải rác",
  3: "Trời âm u",
  45: "Sương mù",
  48: "Sương mù đóng băng",
  51: "Mưa phùn nhẹ",
  53: "Mưa phùn",
  55: "Mưa phùn dày",
  56: "Mưa phùn đóng băng nhẹ",
  57: "Mưa phùn đóng băng",
  61: "Mưa nhẹ",
  63: "Mưa vừa",
  65: "Mưa lớn",
  66: "Mưa đóng băng nhẹ",
  67: "Mưa đóng băng lớn",
  71: "Tuyết nhẹ",
  73: "Tuyết vừa",
  75: "Tuyết dày",
  77: "Hạt tuyết",
  80: "Mưa rào nhẹ",
  81: "Mưa rào",
  82: "Mưa rào lớn",
  85: "Mưa tuyết nhẹ",
  86: "Mưa tuyết lớn",
  95: "Dông",
  96: "Dông kèm mưa đá",
  99: "Dông kèm mưa đá lớn",
};
export function weatherAppearance(code, isDay = true) {
  let mode = "cloudy";
  if ([0, 1].includes(code)) mode = "sunny";
  if ([45, 48].includes(code)) mode = "fog";
  if ([51, 53, 55, 56, 57, 61, 63, 65, 66, 67, 80, 81, 82].includes(code))
    mode = "rain";
  if ([71, 73, 75, 77, 85, 86].includes(code)) mode = "snow";
  if ([95, 96, 99].includes(code)) mode = "storm";
  const label =
    code === 0 && isDay
      ? "Trời nắng"
      : descriptions[code] || "Chưa xác định trạng thái";
  return {
    mode,
    label,
  };
}
export function localTime(time, timezone) {
  if (!timezone) return "--:--";
  return new Intl.DateTimeFormat("vi-VN", {
    timeZone: timezone,
    hour: "2-digit",
    minute: "2-digit",
    hourCycle: "h23",
  }).format(time);
}
export function parseWeather(data) {
  const current = data?.current;
  if (
    !current ||
    ![
      current.time,
      current.temperature_2m,
      current.weather_code,
      current.cloud_cover,
      current.is_day,
    ].every((v) => typeof v === "number" && Number.isFinite(v)) ||
    ![0, 1].includes(current.is_day) ||
    current.cloud_cover < 0 ||
    current.cloud_cover > 100 ||
    typeof data.timezone !== "string"
  )
    throw Error("Dữ liệu thời tiết không hợp lệ.");
  localTime(Date.now(), data.timezone); // Reject invalid IANA timezone identifiers.
  const sampledAt = current.time * 1000;
  if (
    sampledAt > Date.now() + 5 * 60 * 1000 ||
    sampledAt < Date.now() - 24 * 60 * 60 * 1000
  )
    throw Error("Dữ liệu thời tiết đã quá cũ.");
  const appearance = weatherAppearance(
    current.weather_code,
    current.is_day === 1,
  );
  const cloud =
    current.cloud_cover >= 70
      ? "Mây nhiều"
      : current.cloud_cover >= 25
        ? "Mây rải rác"
        : "Ít mây";
  return {
    ...appearance,
    timezone: data.timezone,
    isDay: current.is_day === 1,
    temperature: Math.round(current.temperature_2m),
    sampledAt,
    fetchedAt: Date.now(),
    description: ["rain", "storm", "snow"].includes(appearance.mode)
      ? `${cloud} · ${appearance.label.toLowerCase()}`
      : appearance.label,
  };
}
export async function fetchJSON(url, signal) {
  const controller = new AbortController();
  const abort = () => controller.abort();
  signal?.addEventListener("abort", abort, {
    once: true,
  });
  if (signal?.aborted) controller.abort();
  const timeout = setTimeout(abort, 12000);
  try {
    const response = await fetch(url, {
      signal: controller.signal,
      credentials: "omit",
      referrerPolicy: "strict-origin-when-cross-origin",
    });
    if (!response.ok) throw Error("Dịch vụ thời tiết chưa sẵn sàng.");
    return await response.json();
  } finally {
    clearTimeout(timeout);
    signal?.removeEventListener("abort", abort);
  }
}
export async function loadWeather(position, signal) {
  const query = new URLSearchParams({
    latitude: position.latitude.toFixed(2),
    longitude: position.longitude.toFixed(2),
    current: "temperature_2m,is_day,weather_code,cloud_cover",
    timezone: "auto",
    timeformat: "unixtime",
    forecast_days: "1",
  });
  return parseWeather(
    await fetchJSON(`https://api.open-meteo.com/v1/forecast?${query}`, signal),
  );
}
export async function locateCity(position, signal) {
  // This client-only endpoint is called solely for browser-provided device coordinates.
  const query = new URLSearchParams({
    latitude: String(position.latitude),
    longitude: String(position.longitude),
    localityLanguage: "vi",
  });
  const data = await fetchJSON(
    `https://api.bigdatacloud.net/data/reverse-geocode-client?${query}`,
    signal,
  );
  const name = data.city || data.locality || data.principalSubdivision;
  if (typeof name !== "string" || !name.trim())
    throw Error("Chưa xác định được tên địa điểm.");
  return name.replace(/^Thành phố\s+/i, "");
}
