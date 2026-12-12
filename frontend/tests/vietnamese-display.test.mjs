import assert from "node:assert/strict";
import { test } from "node:test";
import { cabinLabels, localizeDisplayData, displayText } from "../src/shared/i18n/vi.js";

test("Nhãn cũ trong danh mục và snapshot được Việt hóa, giá và mã API giữ nguyên", () => {
  const original = { id: "phuquoc", airport: "PQC", role: "ADMIN", status: "CONFIRMED", cabin: "BUSINESS", config: { room: "premium", origin: "HAN" }, total: 1230000, snapshot: { stay: "Island Retreat", accent: "THE ISLAND ESCAPE" }, customer: { name: "Hanoi", comment: "Coastal Stay" } };
  const baseline = structuredClone(original);
  const value = localizeDisplayData(original);
  assert.equal(value.snapshot.stay, "Khu nghỉ dưỡng trên đảo");
  assert.equal(value.snapshot.accent, "KỲ NGHỈ TRÊN ĐẢO");
  for (const key of ["id", "airport", "role", "status", "cabin", "total"]) assert.equal(value[key], original[key]);
  assert.deepEqual(value.config, original.config);
  assert.deepEqual(value.customer, original.customer);
  assert.deepEqual(original, baseline);
});

test("Danh mục sân bay, bộ sưu tập và Unicode tổ hợp có nhãn tiếng Việt", () => {
  assert.deepEqual(localizeDisplayData([{ code: "HAN", city: "Hanoi", airport: "Noi Bai International Airport" }]), [{ code: "HAN", city: "Hà Nội", airport: "Sân bay quốc tế Nội Bài" }]);
  assert.equal(displayText("DEMO COLLECTION / 03"), "BỘ SƯU TẬP MINH HỌA / 03");
  assert.equal(displayText("Biển xanh tiết kiệm Stay"), "Nơi lưu trú · Biển xanh tiết kiệm");
  assert.equal(displayText("Nha Trang Demo Stay"), "Nơi lưu trú minh họa tại Nha Trang");
  assert.equal(displayText("ngàn điều đáng nhớ".normalize("NFD")), "ngàn điều đáng nhớ");
  assert.equal(localizeDisplayData(null), null);
});

test("Nhãn hạng ghế tiếng Việt giữ khóa Economy/Business cho lựa chọn chuyến bay", () => {
  assert.equal(cabinLabels.Economy, "Phổ thông");
  assert.equal(cabinLabels.Business, "Thương gia");
  assert.equal(cabinLabels["Premium Economy"], "Phổ thông đặc biệt");
});
