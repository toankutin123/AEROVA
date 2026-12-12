import { useEffect, useRef, useState } from "react";
import * as THREE from "three";
import { useCinematicMotion } from "../../context/CinematicContext.jsx";

const airports = { HAN: [21.2187, 105.8042], SGN: [10.8188, 106.6519], DAD: [16.0439, 108.1994], PQC: [10.1698, 103.9931], DLI: [11.7506, 108.3733], HUI: [16.4015,107.7026], CXR: [11.9982,109.2194], UIH: [13.9550,109.0420], VCA: [10.0851,105.7119], HPH: [20.8194,106.7249], VDO: [21.1178,107.4140], VDH: [17.5150,106.5906], BMV: [12.6683,108.1203], VCL: [15.4033,108.7059] };
// Đường bờ cách điệu để tạo bề mặt địa cầu, không dùng làm bản đồ dẫn đường.
const continents = [
  [[-168,70],[-132,72],[-120,55],[-97,50],[-60,52],[-54,32],[-81,24],[-96,17],[-112,30],[-130,48]],
  [[-81,11],[-60,9],[-35,-6],[-47,-23],[-65,-55],[-76,-28]],
  [[-17,35],[11,37],[34,31],[49,12],[37,-20],[19,-35],[9,-20],[-13,7]],
  [[-10,37],[-5,60],[25,71],[61,72],[100,78],[165,60],[178,45],[143,35],[123,20],[111,1],[99,7],[87,23],[72,8],[51,28],[34,42]],
  [[112,-11],[137,-11],[154,-26],[143,-39],[117,-34]], [[-53,60],[-22,65],[-30,83],[-55,82]],
];
const point = (lat, lon, radius) => {
  const phi = THREE.MathUtils.degToRad(lat), theta = THREE.MathUtils.degToRad(lon);
  return new THREE.Vector3(radius * Math.cos(phi) * Math.sin(theta), radius * Math.sin(phi), radius * Math.cos(phi) * Math.cos(theta));
};
function inside(x, y, polygon) {
  let hit = false;
  for (let i = 0, j = polygon.length - 1; i < polygon.length; j = i++) {
    const [xi, yi] = polygon[i], [xj, yj] = polygon[j];
    if ((yi > y) !== (yj > y) && x < (xj - xi) * (y - yi) / (yj - yi) + xi) hit = !hit;
  }
  return hit;
}

/** Địa cầu procedural: đường bay lấy đúng mã sân bay, tự dừng khi khuất màn hình. */
export default function RouteGlobe({ origin = "HAN", destination = "DAD", routes, compact = false }) {
  const host = useRef(null), lastOrientation = useRef(null);
  const enabled = useCinematicMotion();
  const [fallback, setFallback] = useState(false);
  const signature = JSON.stringify((routes || [{ origin, destination }]).filter(r => airports[r.origin] && airports[r.destination] && r.origin !== r.destination).slice(0, 5));
  useEffect(() => {
    const node = host.current;
    let renderer, frame, resize, visibility, lost, observer;
    const scene = new THREE.Scene();
    let disposed = false, visible = true, contextLost = false;
    setFallback(false);
    try {
      renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true, powerPreference: "low-power" });
      renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.6));
      renderer.setClearColor(0x000000, 0);
      renderer.outputColorSpace = THREE.SRGBColorSpace;
      node.appendChild(renderer.domElement);
      renderer.domElement.setAttribute("aria-hidden", "true");
      renderer.domElement.dataset.routeGlobe = "ready";
      const camera = new THREE.PerspectiveCamera(38, 1, .1, 50);
      camera.position.set(0, 0, 7.5);
      const world = new THREE.Group(); scene.add(world);
      world.add(new THREE.Mesh(new THREE.SphereGeometry(2, 48, 32), new THREE.MeshPhongMaterial({ color: 0x062a40, emissive: 0x041621, specular: 0x3e8997, shininess: 24 })));
      scene.add(new THREE.AmbientLight(0x87bccc, 1.7));
      const key = new THREE.DirectionalLight(0x9ff8ec, 3); key.position.set(-3, 4, 5); scene.add(key);
      const rim = new THREE.DirectionalLight(0x578fc4, 2); rim.position.set(4, -2, -3); scene.add(rim);
      const atmosphere = new THREE.Mesh(new THREE.SphereGeometry(2.045, 48, 32), new THREE.ShaderMaterial({
        transparent: true, depthWrite: false, blending: THREE.AdditiveBlending,
        vertexShader: "varying vec3 n; varying vec3 v; void main(){vec4 p=modelViewMatrix*vec4(position,1.);n=normalize(normalMatrix*normal);v=normalize(-p.xyz);gl_Position=projectionMatrix*p;}",
        fragmentShader: "varying vec3 n; varying vec3 v; void main(){float f=pow(1.-max(dot(normalize(n),normalize(v)),0.),3.5);gl_FragColor=vec4(.18,.78,.82,f*.72);}",
      }));
      world.add(atmosphere);
      const land = [];
      for (let lat = -56; lat < 82; lat += 2.6) for (let lon = -180; lon < 180; lon += 2.6) {
        if (continents.some(polygon => inside(lon, lat, polygon))) point(lat, lon, 2.012).toArray(land, land.length);
      }
      const landGeometry = new THREE.BufferGeometry(); landGeometry.setAttribute("position", new THREE.Float32BufferAttribute(land, 3));
      world.add(new THREE.Points(landGeometry, new THREE.PointsMaterial({ color: 0x7ecbc5, size: .028, transparent: true, opacity: .76 })));
      const grid = new THREE.LineBasicMaterial({ color: 0x4aa3b0, transparent: true, opacity: .17 });
      const line = (points) => world.add(new THREE.Line(new THREE.BufferGeometry().setFromPoints(points), grid));
      for (let lat = -60; lat <= 60; lat += 30) line(Array.from({ length: 121 }, (_, i) => point(lat, i * 3, 2.005)));
      for (let lon = -180; lon < 180; lon += 30) line(Array.from({ length: 91 }, (_, i) => point(-90 + i * 2, lon, 2.005)));
      const paths = JSON.parse(signature), travelers = [], pins = [];
      const palette = [0xb4f5de, 0xf6c291, 0x81b9ec, 0xc8b6ed, 0x7ee1cf];
      paths.forEach((route, index) => {
        const a = point(...airports[route.origin], 2.03), b = point(...airports[route.destination], 2.03);
        const samples = Array.from({ length: 81 }, (_, i) => a.clone().lerp(b, i / 80).normalize().multiplyScalar(2.03 + Math.sin(Math.PI * i / 80) * .52));
        const curve = new THREE.CatmullRomCurve3(samples);
        world.add(new THREE.Mesh(new THREE.TubeGeometry(curve, 80, .012, 5, false), new THREE.MeshBasicMaterial({ color: palette[index] })));
        for (const p of [a, b]) {
          const pin = new THREE.Mesh(new THREE.SphereGeometry(.045, 12, 8), new THREE.MeshBasicMaterial({ color: palette[index] })); pin.position.copy(p); world.add(pin); pins.push(pin);
          const ring = new THREE.Mesh(new THREE.RingGeometry(.085, .10, 24), new THREE.MeshBasicMaterial({ color: palette[index], transparent: true, opacity: .65, side: THREE.DoubleSide })); ring.position.copy(p); ring.quaternion.setFromUnitVectors(new THREE.Vector3(0,0,1), p.clone().normalize()); world.add(ring);
        }
        // Máy bay trang trí trên đường cung; không biểu diễn vị trí chuyến bay thực tế.
        const shape = new THREE.Shape(); shape.moveTo(0,.11); shape.lineTo(.025,.015); shape.lineTo(.10,-.055); shape.lineTo(.025,-.04); shape.lineTo(.022,-.10); shape.lineTo(-.022,-.10); shape.lineTo(-.025,-.04); shape.lineTo(-.10,-.055); shape.lineTo(-.025,.015); shape.closePath();
        const plane = new THREE.Mesh(new THREE.ShapeGeometry(shape), new THREE.MeshBasicMaterial({ color: 0xffffff, side: THREE.DoubleSide })); world.add(plane); travelers.push({ plane, curve, offset: index * .17 });
      });
      const first = paths[0] || { origin, destination };
      const middle = point(...(airports[first.origin] || airports.HAN), 1).add(point(...(airports[first.destination] || airports.DAD), 1)).normalize();
      const target = new THREE.Quaternion().setFromUnitVectors(middle, new THREE.Vector3(0, 0, 1));
      const start = lastOrientation.current?.clone() || target.clone();
      const started = performance.now();
      const paint = (now = performance.now()) => {
        if (disposed || contextLost) return;
        // Timestamp của RAF có thể sớm hơn lúc effect khởi tạo trong cùng một frame.
        // Chặn thời gian âm để phép nội suy luôn nằm trong miền hợp lệ của đường cung.
        const seconds = Math.max(0, now - started) / 1000;
        world.quaternion.copy(start).slerp(target, enabled ? Math.min(1, seconds / .8) : 1);
        if (enabled) world.rotateY(Math.sin(seconds * .24) * .075);
        lastOrientation.current = world.quaternion.clone();
        for (const { plane, curve, offset } of travelers) {
          const progress = enabled ? (seconds / 6 + offset) % 1 : .5;
          plane.position.copy(curve.getPointAt(progress));
          plane.quaternion.copy(world.quaternion).invert();
          const tangent = curve.getTangentAt(progress).applyQuaternion(world.quaternion);
          plane.rotateZ(Math.atan2(-tangent.x, tangent.y));
        }
        pins.forEach((pin, i) => pin.scale.setScalar(enabled ? 1 + Math.sin(seconds * 2 + i) * .16 : 1));
        renderer.render(scene, camera);
        if (enabled && visible && !document.hidden) frame = requestAnimationFrame(paint);
      };
      const resume = () => { cancelAnimationFrame(frame); if (!disposed && !contextLost && visible && !document.hidden) frame = requestAnimationFrame(paint); };
      resize = new ResizeObserver(() => {
        const width = node.clientWidth, height = node.clientHeight;
        if (!width || !height) return;
        renderer.setSize(width, height); camera.aspect = width / height; camera.updateProjectionMatrix();
        resume();
      }); resize.observe(node);
      observer = new IntersectionObserver(([entry]) => { visible = entry.isIntersecting; resume(); }, { threshold: .02 }); observer.observe(node);
      visibility = resume; document.addEventListener("visibilitychange", visibility);
      lost = (event) => { event.preventDefault(); contextLost = true; cancelAnimationFrame(frame); setFallback(true); };
      renderer.domElement.addEventListener("webglcontextlost", lost);
      paint();
    } catch { setFallback(true); }
    return () => {
      disposed = true; cancelAnimationFrame(frame); resize?.disconnect(); observer?.disconnect();
      document.removeEventListener("visibilitychange", visibility);
      renderer?.domElement.removeEventListener("webglcontextlost", lost);
      scene.traverse(object => { object.geometry?.dispose(); const materials = Array.isArray(object.material) ? object.material : [object.material]; materials.forEach(material => material?.dispose()); });
      renderer?.dispose(); renderer?.domElement.remove();
    };
  }, [signature, enabled]);
  return <div className={`cinema-globe ${compact ? "is-compact" : ""} ${fallback ? "is-fallback" : ""}`} aria-hidden="true">
    <div className="cinema-orbit cinema-orbit-one" /><div className="cinema-orbit cinema-orbit-two" />
    <div ref={host} className="cinema-globe-canvas" />
    {fallback && <svg className="cinema-globe-fallback" viewBox="0 0 400 400"><defs><radialGradient id="fallback-globe"><stop stopColor="#226e79" /><stop offset="1" stopColor="#082a42" /></radialGradient></defs><circle cx="200" cy="200" r="145" fill="url(#fallback-globe)" stroke="#67c8cc" /><ellipse cx="200" cy="200" rx="68" ry="145" fill="none" stroke="#65b0bc" opacity=".4" /><ellipse cx="200" cy="200" rx="145" ry="45" fill="none" stroke="#65b0bc" opacity=".4" /><path d="M180 170Q285 95 245 240" fill="none" stroke="#c9f9e7" strokeWidth="3" /><circle cx="180" cy="170" r="6" fill="#edba88" /><circle cx="245" cy="240" r="6" fill="#edba88" /></svg>}
    <span className="cinema-globe-caption">AEROVA / KẾT NỐI THẾ GIỚI CỦA BẠN</span>
  </div>;
}
