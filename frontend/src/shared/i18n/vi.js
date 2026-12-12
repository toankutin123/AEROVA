// Nghiệp vụ ngôn ngữ: chỉ dịch phần hiển thị, giữ mã vai trò/hạng vé/loại xe cho API.
export const roleNames = { USER: "Người dùng", ADMIN: "Quản trị viên" };
export const vehicleNames = { SEDAN: "Xe con", SUV: "Xe gầm cao", MPV: "Xe đa dụng", VAN: "Xe chở khách" };
export const cabinLabels = { Economy: "Phổ thông", "Premium Economy": "Phổ thông đặc biệt", Business: "Thương gia" };

const catalogLabels = {
  "Biển xanh tiết kiệm Stay": "Nơi lưu trú · Biển xanh tiết kiệm",
  "Gia đình bên biển Stay": "Nơi lưu trú · Gia đình bên biển",
  "Hẹn hò bên sóng Stay": "Nơi lưu trú · Hẹn hò bên sóng",
  "Một tuần chạm biển Stay": "Nơi lưu trú · Một tuần chạm biển",
  "Kỳ nghỉ biển cao cấp Stay": "Nơi lưu trú · Kỳ nghỉ biển cao cấp",
  "Đảo xanh vừa túi tiền Stay": "Nơi lưu trú · Đảo xanh vừa túi tiền",
  "Cả nhà ra đảo Stay": "Nơi lưu trú · Cả nhà ra đảo",
  "Tuần trăng mật trên đảo Stay": "Nơi lưu trú · Tuần trăng mật trên đảo",
  "Hoàng hôn nghỉ dưỡng Stay": "Nơi lưu trú · Hoàng hôn nghỉ dưỡng",
  "Bảy đêm giữa biển xanh Stay": "Nơi lưu trú · Bảy đêm giữa biển xanh",
  "Một đêm giữa đồi thông Stay": "Nơi lưu trú · Một đêm giữa đồi thông",
  "Gia đình giữa rừng thông Stay": "Nơi lưu trú · Gia đình giữa rừng thông",
  "Hẹn nhau mùa sương Stay": "Nơi lưu trú · Hẹn nhau mùa sương",
  "Năm đêm sống chậm Stay": "Nơi lưu trú · Năm đêm sống chậm",
  "Biệt thự giữa sắc xanh Stay": "Nơi lưu trú · Biệt thự giữa sắc xanh",
  "Coastal Stay": "Nơi lưu trú ven biển",
  "Island Retreat": "Khu nghỉ dưỡng trên đảo",
  "Pine House": "Nhà bên đồi thông",
  "THE COASTAL EDIT": "HẸN NHAU BÊN BIỂN",
  "THE ISLAND ESCAPE": "KỲ NGHỈ TRÊN ĐẢO",
  "THE HIGHLAND WEEKEND": "CUỐI TUẦN MIỀN CAO NGUYÊN",
  "THE NEXT ESCAPE": "KỲ NGHỈ TIẾP THEO",
  "EXPLORE VIETNAM": "KHÁM PHÁ VIỆT NAM",
  Hanoi: "Hà Nội", "Ho Chi Minh City": "TP. Hồ Chí Minh", "Phu Quoc": "Phú Quốc", "Da Nang": "Đà Nẵng",
  "Noi Bai International Airport": "Sân bay quốc tế Nội Bài",
  "Tan Son Nhat International Airport": "Sân bay quốc tế Tân Sơn Nhất",
  "Phu Quoc International Airport": "Sân bay quốc tế Phú Quốc",
  "Da Nang International Airport": "Sân bay quốc tế Đà Nẵng",
  "Suvarnabhumi Airport": "Sân bay Suvarnabhumi", "Changi Airport": "Sân bay Changi",
  "Narita International Airport": "Sân bay quốc tế Narita", "Incheon International Airport": "Sân bay quốc tế Incheon",
};

// Dữ liệu đã lưu trong database cũ vẫn có thể dùng nhãn mẫu tiếng Anh.
// Dịch khi đọc để không cần sửa đơn, snapshot, giá hoặc lịch sử đã lưu.
export function displayText(value) {
  if (typeof value !== "string") return value;
  const text = value.normalize("NFC");
  if (Object.hasOwn(catalogLabels, text)) return catalogLabels[text];
  const collection = /^DEMO COLLECTION\s*\/\s*(\d+)$/.exec(text);
  if (collection) return `BỘ SƯU TẬP MINH HỌA / ${collection[1]}`;
  const stay = /^(.+) Demo Stay$/.exec(text);
  if (stay) return `Nơi lưu trú minh họa tại ${displayText(stay[1])}`;
  return text.replace(/\bCombo Holidays\b/g, "Gói kỳ nghỉ")
    .replace(/\bHolidays\b/g, "kỳ nghỉ")
    .replace(/\bcombo\b/g, "gói kỳ nghỉ")
    .replace(/\bCombo\b/g, "Gói kỳ nghỉ")
    .replace(/\bvoucher\b/g, "mã giảm giá")
    .replace(/\bVoucher\b/g, "Mã giảm giá")
    .replace(/\bdemo\b/g, "mô phỏng")
    .replace(/\bDemo\b/g, "Mô phỏng")
    .replace(/\bDEMO\b/g, "MÔ PHỎNG")
    .replace(/gói kỳ nghỉ kỳ nghỉ/g, "gói kỳ nghỉ")
    .replace(/Gói kỳ nghỉ kỳ nghỉ/g, "Gói kỳ nghỉ");
}

const displayFields = new Set(["city", "airport", "airportName", "originCity", "destinationCity", "originName", "destinationName", "accent", "stay", "stayNote", "title", "short", "description", "label", "policy"]);

export function localizeDisplayData(data) {
  if (Array.isArray(data)) return data.map(localizeDisplayData);
  if (!data || typeof data !== "object") return data;
  return Object.fromEntries(Object.entries(data).map(([key, value]) => [
    key,
    displayFields.has(key) && typeof value === "string" ? displayText(value) : localizeDisplayData(value),
  ]));
}
