import test from 'node:test';
import assert from 'node:assert/strict';
import { weatherAppearance, localTime, parseWeather } from '../src/shared/services/weather.js';
test('WMO light rain never becomes thunder; snow and fog remain distinct', () => {
 for (const code of [51,53,55,56,57,61,63,65,66,67,80,81,82]) assert.equal(weatherAppearance(code).mode,'rain');
 for (const code of [95,96,99]) assert.equal(weatherAppearance(code).mode,'storm');
 for (const code of [71,73,75,77,85,86]) assert.equal(weatherAppearance(code).mode,'snow');
 assert.equal(weatherAppearance(45).mode,'fog');
 assert.equal(weatherAppearance(3).mode,'cloudy');
 assert.equal(weatherAppearance(999).label,'Chưa xác định trạng thái');
 assert.equal(weatherAppearance(0,false).label,'Trời quang');
});
test('clock uses destination timezone across midnight, not device timezone', () => {
 const time=new Date('2026-01-01T17:00:00Z');
 assert.equal(localTime(time,'Asia/Ho_Chi_Minh'),'00:00');
 assert.equal(localTime(time,'Asia/Tokyo'),'02:00');
 assert.equal(localTime(time,'America/New_York'),'12:00');
});
const valid=()=>({timezone:'Asia/Ho_Chi_Minh',current:{time:Math.floor(Date.now()/1000),temperature_2m:27.4,weather_code:61,cloud_cover:94,is_day:1}});
test('weather description combines real cloud coverage with WMO rain intensity',()=>{
 const data=parseWeather(valid());assert.equal(data.description,'Mây nhiều · mưa nhẹ');assert.equal(data.temperature,27);assert.equal(data.mode,'rain');
});
test('reject malformed, old, and future data instead of showing false local weather',()=>{
 for(const value of [null,{}, {...valid(),timezone:'bad/timezone'}, {...valid(),current:{...valid().current,weather_code:null}}, {...valid(),current:{...valid().current,time:0}}, {...valid(),current:{...valid().current,time:Date.now()/1000+3600}}]) assert.throws(()=>parseWeather(value));
});
