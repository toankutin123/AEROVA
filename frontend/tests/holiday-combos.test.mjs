import test from "node:test";
import assert from "node:assert/strict";
import { readFileSync, existsSync } from "node:fs";
import { quote } from "../src/shared/data/holidays.js";
import { filterHolidays } from "../src/shared/data/holidayFilters.js";
const read = (name) =>
  JSON.parse(
    readFileSync(
      new URL(
        `../../backend/src/main/resources/demo/${name}.json`,
        import.meta.url,
      ),
    ),
  );
const extra = read("holidays-extra-15");
const packages = [...read("holidays"), ...extra];
const monday = new Date();
monday.setDate(monday.getDate() + ((8 - monday.getDay()) % 7 || 7));
const date = (d) =>
  `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}-${String(d.getDate()).padStart(2, "0")}`;
const config = {
  origin: "HAN",
  date: date(monday),
  adults: 2,
  rooms: 1,
  room: "standard",
  transfer: false,
};
const find = (id) => packages.find((p) => p.id === id);
test("15 unique additions, images and itineraries present, draft hidden", () => {
  assert.equal(extra.length, 15);
  assert.equal(new Set(packages.map((p) => p.id)).size, 19);
  assert.equal(filterHolidays(packages, config).length, 18);
  for (const p of extra) {
    assert.equal(p.itinerary.length, p.nights + 1);
    for (const image of [p.image, ...p.gallery])
      assert.ok(
        existsSync(new URL(`../public${image}`, import.meta.url)),
        image,
      );
  }
});
test("destination groups, legacy links and accent insensitive combined search", () => {
  for (const airport of ["DAD", "PQC", "DLI"])
    assert.equal(
      filterHolidays(packages, config, { destination: `airport:${airport}` })
        .length,
      6,
    );
  assert.equal(
    filterHolidays(packages, config, { destination: "danang-family" }).length,
    1,
  );
  assert.equal(
    filterHolidays(packages, config, { query: "TIET KIEM" })[0].id,
    "danang-budget",
  );
  assert.ok(
    filterHolidays(packages, config, {
      query: "da lat",
      category: "Gia đình",
    }).every((p) => p.airport === "DLI"),
  );
  assert.equal(
    filterHolidays(packages, config, {
      destination: "airport:DAD",
      query: "phu quoc",
    }).length,
    0,
  );
});
test("inclusive budget boundaries react to weekend surcharge", () => {
  assert.equal(quote(find("danang-family"), config).perPerson, 3500000);
  assert.equal(quote(find("phuquoc-premium"), config).perPerson, 5000000);
  for (const [id, budget] of [
    ["danang-family", 3500000],
    ["phuquoc-premium", 5000000],
  ]) {
    assert.ok(
      filterHolidays(packages, config, { budget }).some((p) => p.id === id),
    );
    const friday = new Date(monday);
    friday.setDate(friday.getDate() + 4);
    assert.ok(
      !filterHolidays(
        packages,
        { ...config, date: date(friday) },
        { budget },
      ).some((p) => p.id === id),
    );
  }
});
test("sort both directions without mutating catalogue", () => {
  const before = packages.map((p) => p.id);
  const asc = filterHolidays(packages, config, { sort: "price" }).map(
    (p) => quote(p, config).total,
  );
  assert.deepEqual(
    asc,
    [...asc].sort((a, b) => a - b),
  );
  assert.deepEqual(
    filterHolidays(packages, config, { sort: "price-desc" }).map(
      (p) => quote(p, config).total,
    ),
    [...asc].reverse(),
  );
  assert.deepEqual(
    packages.map((p) => p.id),
    before,
  );
});
test("group pricing, two transfers and zero fees", () => {
  const p = find("danang-family");
  const group = {
    ...config,
    adults: 4,
    rooms: 2,
    room: "premium",
    transfer: true,
  };
  assert.equal(quote(p, group).total, 16500000);
  assert.equal(quote(p, group).transfer, 700000);
  assert.equal(
    quote(find("danang-longstay"), { ...group, transfer: true }).transfer,
    0,
  );
  const work = find("dalat-workation");
  assert.equal(
    quote(work, { ...config, room: "premium" }).total,
    quote(work, config).total,
  );
  assert.equal(quote(work, config).discount, 0);
  assert.throws(() => quote(p, { ...config, adults: 3, rooms: 1 }));
  for (const p of extra)
    for (const origin of ["HAN", "SGN"])
      for (const adults of [1, 2, 3, 4, 6])
        assert.ok(
          quote(p, { ...group, origin, adults, rooms: Math.ceil(adults / 2) })
            .total > 0,
        );
});
