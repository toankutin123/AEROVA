import test from "node:test";
import assert from "node:assert/strict";
import fs from "node:fs";
import { readHolidayCatalog } from "../src/shared/data/holidayCatalog.js";
import { filterHolidays } from "../src/shared/data/holidayFilters.js";
import { quote, validDate } from "../src/shared/data/holidays.js";
const dataset=JSON.parse(fs.readFileSync(new URL("../../backend/src/main/resources/demo/aerova-vietnam-large.json",import.meta.url),"utf8"));
const packages=readHolidayCatalog(dataset.tables.holiday_packages.map(row=>row.payload));
const config={origin:"SGN",date:"2026-10-17",adults:2,rooms:1,room:"standard",transfer:false};
test("42 new packages satisfy the display contract and have actual JPEG assets",()=>{
 assert.equal(packages.length,42);assert.equal(new Set(packages.map(p=>p.city)).size,14);
 for(const pkg of packages){assert(pkg.image.endsWith(".jpg"));const path=new URL("../public"+pkg.image,import.meta.url);assert.deepEqual(fs.readFileSync(path).subarray(0,2),Buffer.from([255,216]));assert.equal(pkg.itinerary.length,pkg.nights+1);}
});
test("Hanoi unaccented search does not match generic khám phá / nơi lưu trú",()=>{
 const rows=filterHolidays(packages,config,{query:"ha noi"});assert.equal(rows.length,3);assert(rows.every(p=>p.city==="Hà Nội"));assert.equal(filterHolidays(packages,config,{query:"ha noi",category:"Biển"}).length,0);
});
test("Gateway grouping, departure exclusion and price sorting work with new destinations",()=>{
 const rows=filterHolidays(packages,config,{destination:"airport:HAN",sort:"price"});assert.equal(rows.length,9);assert(rows.every(p=>p.airport==="HAN"));const totals=rows.map(p=>quote(p,config).total);assert.deepEqual(totals,[...totals].sort((a,b)=>a-b));assert.equal(filterHolidays(packages,{...config,origin:"HAN"},{destination:"airport:HAN"}).length,0);
});
test("Budget filter excludes all prices above the chosen per-person amount",()=>{
 const rows=filterHolidays(packages,config,{budget:"5000000"});assert(rows.length>0&&rows.length<packages.length);assert(rows.every(p=>quote(p,config).perPerson<=5000000));
});
test("Future holiday payment snapshots equal the production price formula",()=>{
 const upcoming=dataset.tables.holiday_orders.filter(order=>validDate(order.snapshot.config.date));assert(upcoming.length>0);
 for(const order of upcoming){const pkg=packages.find(p=>p.id===order.package_id),price=quote(pkg,order.snapshot.config);assert.equal(price.total,order.total,String(order.id));assert.equal(price.flights,order.snapshot.flights);assert.equal(price.stay,order.snapshot.stayTotal);assert.equal(price.transfer,order.snapshot.transferTotal);}
});
