import { test } from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { readHolidayCatalog } from "../src/shared/data/holidayCatalog.js";

const samples = ["holidays", "holidays-extra-15", "holidays-destinations"].flatMap(name =>
  JSON.parse(readFileSync(new URL(`../../backend/src/main/resources/demo/${name}.json`, import.meta.url))));

test("Đọc đúng danh mục mẫu hiện có và giữ nguyên giá, mã, tuyến, lịch trình", () => {
  const before = structuredClone(samples), result = readHolidayCatalog(samples);
  assert.deepEqual(samples, before);
  assert.deepEqual(result, samples);
  assert.notEqual(result[0], samples[0]);
  assert.notEqual(result[0].tags, samples[0].tags);
});
test("Null ở các mảng mô tả dùng giá trị an toàn, không tự tạo giá", () => {
  const pkg = { ...samples[0], tags: null, gallery: null, itinerary: null, short: null };
  const result = readHolidayCatalog([pkg])[0];
  assert.deepEqual(result.tags, []);
  assert.deepEqual(result.gallery, [pkg.image]);
  assert.deepEqual(result.itinerary, []);
  assert.equal(result.short, "");
  for (const key of ["flights", "roomRate", "roomUpgrade", "transfer", "discount"]) assert.deepEqual(result[key], pkg[key]);
  assert.equal(pkg.tags, null);
});
test("Null, object hoặc mục danh mục sai định dạng bị từ chối trước khi render", () => {
  for (const data of [null, {}, { items: samples }, "[]", [null], [{ ...samples[0], tags: "Biển" }]])
    assert.throws(() => readHolidayCatalog(data), /Dữ liệu kỳ nghỉ chưa hợp lệ/);
  assert.deepEqual(readHolidayCatalog([]), []);
});
test("Thiếu giá hoặc giá không hợp lệ không được thay bằng số giả để đặt chỗ", () => {
  for (const change of [{ flights: null }, { roomRate: undefined }, { roomRate: "1000000" }, { discount: -1 }, { nights: 0 }, { flights: { HAN: Infinity } }])
    assert.throws(() => readHolidayCatalog([{ ...samples[0], ...change }]), /Dữ liệu kỳ nghỉ chưa hợp lệ/);
});
