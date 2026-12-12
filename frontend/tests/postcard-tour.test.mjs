import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { postcardConfig, postcardDestinations } from "../src/shared/data/postcardTour.js";
const read = name => JSON.parse(readFileSync(new URL(`../../backend/src/main/resources/demo/${name}.json`, import.meta.url)));
const catalog = [...read("holidays"), ...read("holidays-extra-15"), ...read("holidays-destinations")];

test("tour visits nine distinct airport regions without repeating combos or mutating catalog", () => {
  const before = JSON.stringify(catalog), tour = postcardDestinations(catalog);
  assert.equal(tour.length, 9);
  assert.equal(new Set(tour.map(pkg => pkg.airport)).size, 9);
  assert.deepEqual(tour.slice(0, 3).map(pkg => pkg.id), ["phuquoc", "danang", "dalat"]);
  assert.ok(tour.some(pkg => pkg.city === "Hà Nội"));
  assert.equal(JSON.stringify(catalog), before);
});
test("Hanoi postcard changes only its own origin to SGN and preserves booking preferences", () => {
  const hanoi = catalog.find(pkg => pkg.airport === "HAN");
  const config = { origin: "HAN", date: "2026-11-20", adults: 4, rooms: 2, room: "premium", transfer: true };
  assert.deepEqual(postcardConfig(hanoi, config), { ...config, origin: "SGN" });
  assert.equal(config.origin, "HAN");
  const danang = catalog.find(pkg => pkg.id === "danang");
  assert.deepEqual(postcardConfig(danang, config), config);
});
test("closed or unbookable packages stay out of tour; empty/single-place catalogs are supported", () => {
  const pkg = catalog.find(pkg => pkg.id === "danang");
  assert.deepEqual(postcardDestinations([]), []);
  assert.deepEqual(postcardDestinations([{ ...pkg, enabled: false }, { ...pkg, id: "no-fares", flights: {} }]), []);
  assert.equal(postcardConfig({ ...pkg, airport: "HAN", flights: { HAN: 1000000 } }, { origin: "HAN" }), null);
  assert.equal(postcardDestinations([pkg, { ...pkg, id: "same-place" }]).length, 1);
});
