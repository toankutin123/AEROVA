import test from "node:test";
import assert from "node:assert/strict";
import {
  filterDriverJobs,
  DRIVER_JOB_FILTERS,
} from "../src/shared/data/transfers.js";
const jobs = [
  { id: 1, status: "COMPLETED", pickupDate: "2026-09-01", pickupTime: "08:00" },
  { id: 2, status: "ACCEPTED", pickupDate: "2026-09-25", pickupTime: "10:00" },
  { id: 3, status: "ARRIVED", pickupDate: "2026-09-24", pickupTime: "09:00" },
  {
    id: 4,
    status: "IN_PROGRESS",
    pickupDate: "2026-09-24",
    pickupTime: "08:00",
  },
  { id: 5, status: "EN_ROUTE", pickupDate: "2026-09-24", pickupTime: "08:30" },
  { id: 6, status: "CANCELLED", pickupDate: "2026-09-23", pickupTime: "08:00" },
  { id: 7, status: "COMPLETED", pickupDate: "2026-09-22", pickupTime: "08:00" },
];
test("active driver jobs exclude history and put earlier pickups first without mutating source", () => {
  const before = structuredClone(jobs);
  assert.deepEqual(
    filterDriverJobs(jobs, "ACTIVE").map((x) => x.id),
    [4, 5, 3, 2],
  );
  assert.deepEqual(jobs, before);
});
test("each status filter contains only its jobs and completed history starts with latest", () => {
  for (const [key] of DRIVER_JOB_FILTERS.filter(
    ([k]) => !["ALL", "ACTIVE"].includes(k),
  ))
    assert.ok(filterDriverJobs(jobs, key).every((t) => t.status === key));
  assert.deepEqual(
    filterDriverJobs(jobs, "COMPLETED").map((x) => x.id),
    [7, 1],
  );
  assert.equal(filterDriverJobs(jobs, "ALL").length, 7);
  assert.deepEqual(filterDriverJobs([], "ACTIVE"), []);
});
