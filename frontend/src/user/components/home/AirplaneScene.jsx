import { useEffect, useRef } from "react";
import * as THREE from "three";
import { GLTFLoader } from "three/examples/jsm/loaders/GLTFLoader.js";
import { Sky } from "three/examples/jsm/objects/Sky.js";
function makeCloudTexture() {
  const canvas = document.createElement("canvas");
  canvas.width = 512;
  canvas.height = 256;
  const ctx = canvas.getContext("2d");
  ctx.clearRect(0, 0, canvas.width, canvas.height);

  // Deterministic-ish cloud puff layout. We use many radial puffs to keep it procedural.
  const puffs = [
    [74, 154, 72],
    [128, 118, 82],
    [191, 142, 92],
    [256, 112, 105],
    [326, 137, 90],
    [397, 121, 78],
    [447, 157, 60],
    [113, 174, 75],
    [181, 178, 95],
    [269, 178, 108],
    [353, 174, 90],
    [415, 176, 72],
  ];
  for (const [x, y, r] of puffs) {
    const g = ctx.createRadialGradient(x, y, 0, x, y, r);
    g.addColorStop(0, "rgba(255,255,255,0.98)");
    g.addColorStop(0.45, "rgba(255,255,255,0.80)");
    g.addColorStop(0.75, "rgba(245,251,255,0.28)");
    g.addColorStop(1, "rgba(255,255,255,0)");
    ctx.fillStyle = g;
    ctx.beginPath();
    ctx.arc(x, y, r, 0, Math.PI * 2);
    ctx.fill();
  }
  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.needsUpdate = true;
  return texture;
}
function makeRoundPointTexture(coreAlpha = 1.0, edgeAlpha = 0.0) {
  const canvas = document.createElement("canvas");
  canvas.width = 128;
  canvas.height = 128;
  const ctx = canvas.getContext("2d");
  const cx = canvas.width * 0.5;
  const cy = canvas.height * 0.5;
  const r = canvas.width * 0.5;
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const g = ctx.createRadialGradient(cx, cy, 0, cx, cy, r);
  g.addColorStop(0.0, `rgba(255,255,255,${coreAlpha})`);
  g.addColorStop(0.38, `rgba(255,255,255,${coreAlpha})`);
  g.addColorStop(
    0.72,
    `rgba(255,255,255,${Math.max(edgeAlpha, coreAlpha * 0.45)})`,
  );
  g.addColorStop(1.0, "rgba(255,255,255,0)");
  ctx.fillStyle = g;
  ctx.beginPath();
  ctx.arc(cx, cy, r, 0, Math.PI * 2);
  ctx.fill();
  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.needsUpdate = true;
  return texture;
}
function createCloudLayer(
  scene,
  texture,
  count,
  rangeZ,
  yRange,
  scaleRange,
  opacityRange,
) {
  const group = new THREE.Group();
  const items = [];
  for (let i = 0; i < count; i++) {
    const material = new THREE.SpriteMaterial({
      map: texture,
      transparent: true,
      depthWrite: false,
      opacity: THREE.MathUtils.lerp(
        opacityRange[0],
        opacityRange[1],
        Math.random(),
      ),
      color: new THREE.Color(0xffffff),
      fog: true,
    });
    const sprite = new THREE.Sprite(material);
    const s = THREE.MathUtils.lerp(scaleRange[0], scaleRange[1], Math.random());
    sprite.scale.set(s * 2.05, s, 1);
    sprite.position.set(
      THREE.MathUtils.randFloatSpread(40),
      THREE.MathUtils.randFloat(yRange[0], yRange[1]),
      THREE.MathUtils.randFloat(rangeZ[0], rangeZ[1]),
    );
    sprite.userData.baseX = sprite.position.x;
    sprite.userData.speed = THREE.MathUtils.randFloat(0.18, 0.42);
    sprite.userData.baseOpacity = material.opacity;
    group.add(sprite);
    items.push(sprite);
  }
  scene.add(group);
  return {
    group,
    items,
  };
}
function createRainSystem(scene, count = 1100) {
  const positions = new Float32Array(count * 2 * 3);
  const drops = [];
  for (let i = 0; i < count; i++) {
    drops.push({
      x: THREE.MathUtils.randFloat(-20, 20),
      y: THREE.MathUtils.randFloat(-9, 14),
      z: THREE.MathUtils.randFloat(-18, 10),
      len: THREE.MathUtils.randFloat(0.35, 0.95),
      speed: THREE.MathUtils.randFloat(8.5, 16.5),
      drift: THREE.MathUtils.randFloat(1.3, 2.5),
    });
  }
  const geo = new THREE.BufferGeometry();
  geo.setAttribute("position", new THREE.BufferAttribute(positions, 3));
  const mat = new THREE.LineBasicMaterial({
    color: 0xcfe8ff,
    transparent: true,
    opacity: 0.44,
    depthWrite: false,
    blending: THREE.AdditiveBlending,
    toneMapped: false,
    fog: true,
  });
  const lines = new THREE.LineSegments(geo, mat);
  lines.renderOrder = 8;
  scene.add(lines);
  return {
    lines,
    geo,
    mat,
    positions,
    drops,
  };
}
function resetRainDrop(drop) {
  drop.x = THREE.MathUtils.randFloat(12, 24);
  drop.y = THREE.MathUtils.randFloat(9, 16);
  drop.z = THREE.MathUtils.randFloat(-18, 10);
  drop.len = THREE.MathUtils.randFloat(0.35, 0.95);
  drop.speed = THREE.MathUtils.randFloat(8.5, 16.5);
  drop.drift = THREE.MathUtils.randFloat(1.3, 2.5);
}
function updateRainSystem(system, delta, weatherMode, reducedMotion) {
  if (!system) return;
  // Rain is now rendered as a screen-space storm overlay in App.jsx.
  // We keep this stub only to avoid changing the rest of the scene lifecycle.
  system.lines.visible = false;
}
function makeWindStreakTexture() {
  const canvas = document.createElement("canvas");
  canvas.width = 512;
  canvas.height = 32;
  const ctx = canvas.getContext("2d");
  ctx.clearRect(0, 0, canvas.width, canvas.height);
  const gradient = ctx.createLinearGradient(0, 0, canvas.width, 0);
  gradient.addColorStop(0.0, "rgba(255,255,255,0)");
  gradient.addColorStop(0.12, "rgba(220,244,255,0.04)");
  gradient.addColorStop(0.34, "rgba(226,247,255,0.42)");
  gradient.addColorStop(0.68, "rgba(255,255,255,0.92)");
  gradient.addColorStop(0.92, "rgba(233,248,255,0.18)");
  gradient.addColorStop(1.0, "rgba(255,255,255,0)");
  ctx.fillStyle = gradient;
  ctx.fillRect(0, 8, canvas.width, 16);

  // Fine core highlight so the streak reads as compressed air, not smoke.
  const core = ctx.createLinearGradient(0, 0, canvas.width, 0);
  core.addColorStop(0.0, "rgba(255,255,255,0)");
  core.addColorStop(0.38, "rgba(255,255,255,0.12)");
  core.addColorStop(0.74, "rgba(255,255,255,0.88)");
  core.addColorStop(1.0, "rgba(255,255,255,0)");
  ctx.fillStyle = core;
  ctx.fillRect(0, 14, canvas.width, 4);
  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.wrapS = THREE.ClampToEdgeWrapping;
  texture.wrapT = THREE.ClampToEdgeWrapping;
  texture.needsUpdate = true;
  return texture;
}
function createEngineWindTrails(aircraft, fallbackSize, texture) {
  const group = new THREE.Group();
  group.name = "Aircraft Airflow Trails";
  const streaks = [];
  aircraft.updateMatrixWorld(true);
  function objectCenter(names, fallback) {
    let target = null;
    for (const name of names) {
      target = aircraft.getObjectByName(name);
      if (target) break;
    }
    if (!target) return fallback.clone();
    const box = new THREE.Box3().setFromObject(target);
    const worldCenter = box.getCenter(new THREE.Vector3());
    return aircraft.worldToLocal(worldCenter.clone());
  }
  function objectBounds(names) {
    let target = null;
    for (const name of names) {
      target = aircraft.getObjectByName(name);
      if (target) break;
    }
    if (!target) return null;
    const box = new THREE.Box3().setFromObject(target);
    const min = aircraft.worldToLocal(box.min.clone());
    const max = aircraft.worldToLocal(box.max.clone());
    return new THREE.Box3(
      new THREE.Vector3(
        Math.min(min.x, max.x),
        Math.min(min.y, max.y),
        Math.min(min.z, max.z),
      ),
      new THREE.Vector3(
        Math.max(min.x, max.x),
        Math.max(min.y, max.y),
        Math.max(min.z, max.z),
      ),
    );
  }
  function addRibbon({
    baseX,
    baseY,
    baseZ,
    length,
    thickness,
    color = 0xe8f8ff,
    opacity = 0.28,
    speed = 2.2,
    travel = 4.0,
    phase = Math.random() * 8,
    wobble = 0.03,
    wobbleSpeed = 1.5,
    broadWake = false,
  }) {
    const material = new THREE.MeshBasicMaterial({
      map: texture,
      color,
      transparent: true,
      opacity: 0.0,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      side: THREE.DoubleSide,
      toneMapped: false,
    });
    const ribbon = new THREE.Group();
    const planeA = new THREE.Mesh(
      new THREE.PlaneGeometry(length, thickness),
      material,
    );
    const planeB = new THREE.Mesh(
      new THREE.PlaneGeometry(length, thickness * 0.82),
      material,
    );
    planeB.rotation.x = Math.PI / 2;
    ribbon.add(planeA, planeB);
    ribbon.position.set(baseX, baseY, baseZ);
    ribbon.userData = {
      baseX,
      baseY,
      baseZ,
      length,
      travel,
      speed,
      phase,
      wobble,
      wobbleSpeed,
      baseOpacity: opacity,
      material,
      broadWake,
      baseColor: new THREE.Color(color),
    };
    group.add(ribbon);
    streaks.push(ribbon);
  }
  const fallbackX = -fallbackSize.x * 0.04;
  const fallbackY = fallbackSize.y * 0.3;
  const fallbackZ = -fallbackSize.z * 0.24;
  const engineCenters = [
    objectCenter(
      ["R Engine Nacelle", "Right Engine Nacelle", "Engine Nacelle R"],
      new THREE.Vector3(fallbackX, fallbackY, fallbackZ),
    ),
    objectCenter(
      ["L Engine Nacelle", "Left Engine Nacelle", "Engine Nacelle L"],
      new THREE.Vector3(fallbackX, -fallbackY, fallbackZ),
    ),
  ];
  const hues = [0xdff6ff, 0xffffff, 0xbfeaff, 0xe9f9ff];

  // Dense, fast compressed-air streams behind both engines.
  engineCenters.forEach((center, engineIndex) => {
    for (let i = 0; i < 18; i++) {
      const length = THREE.MathUtils.randFloat(2.6, 6.4);
      const spread = i < 5 ? 0.16 : 0.42;
      const thickness = THREE.MathUtils.randFloat(0.018, 0.058);
      const y = center.y + THREE.MathUtils.randFloatSpread(spread);
      const z = center.z + THREE.MathUtils.randFloatSpread(spread * 0.72);
      addRibbon({
        baseX: center.x - THREE.MathUtils.randFloat(0.4, 0.95) - length * 0.5,
        baseY: y,
        baseZ: z,
        length,
        thickness,
        color: hues[(i + engineIndex) % hues.length],
        opacity: THREE.MathUtils.randFloat(0.26, 0.58),
        speed: THREE.MathUtils.randFloat(2.1, 4.1),
        travel: THREE.MathUtils.randFloat(3.2, 6.2),
        phase: Math.random() * 10 + engineIndex * 1.71,
        wobble: THREE.MathUtils.randFloat(0.012, 0.045),
        wobbleSpeed: THREE.MathUtils.randFloat(1.3, 2.8),
      });
    }

    // Wide translucent core wake gives the engine flow body without looking like smoke.
    addRibbon({
      baseX: center.x - 0.9 - 3.2,
      baseY: center.y,
      baseZ: center.z,
      length: 6.4,
      thickness: 0.15,
      color: 0xe6f7ff,
      opacity: 0.22,
      speed: 1.25,
      travel: 3.3,
      phase: engineIndex * 0.85,
      wobble: 0.014,
      wobbleSpeed: 0.74,
      broadWake: true,
    });
  });

  // Wing airflow: lots of thin streaks peel off the trailing edge instead of leaving the airplane isolated.
  const wingConfigs = [
    {
      names: ["Right Wing"],
      side: 1,
    },
    {
      names: ["Left Wing"],
      side: -1,
    },
  ];
  wingConfigs.forEach(({ names, side }) => {
    const bounds = objectBounds(names);
    const rootY = side * fallbackSize.y * 0.1;
    const tipY = side * fallbackSize.y * 0.48;
    const trailingX = bounds
      ? bounds.min.x + (bounds.max.x - bounds.min.x) * 0.12
      : -fallbackSize.x * 0.12;
    const baseZ = bounds ? (bounds.min.z + bounds.max.z) * 0.5 : 0;
    for (let i = 0; i < 14; i++) {
      const spanT = (i + 0.65) / 14;
      const y = THREE.MathUtils.lerp(rootY, tipY, spanT);
      const length =
        THREE.MathUtils.lerp(2.0, 4.8, spanT) *
        THREE.MathUtils.randFloat(0.88, 1.14);
      addRibbon({
        baseX:
          trailingX -
          0.15 -
          length * 0.5 -
          THREE.MathUtils.randFloat(0.0, 0.45),
        baseY: y + THREE.MathUtils.randFloatSpread(0.1),
        baseZ: baseZ + THREE.MathUtils.randFloatSpread(0.1),
        length,
        thickness: THREE.MathUtils.randFloat(0.01, 0.03),
        color: i % 3 === 0 ? 0xffffff : 0xd9f3ff,
        opacity: THREE.MathUtils.randFloat(0.13, 0.32),
        speed: THREE.MathUtils.randFloat(1.7, 3.5),
        travel: THREE.MathUtils.randFloat(2.8, 5.0),
        phase: Math.random() * 9 + side * 0.63,
        wobble: THREE.MathUtils.randFloat(0.008, 0.025),
        wobbleSpeed: THREE.MathUtils.randFloat(0.8, 1.8),
      });
    }

    // Stronger wing-tip wake for the visual 'speed' silhouette.
    for (let i = 0; i < 5; i++) {
      const length = THREE.MathUtils.randFloat(4.8, 8.4);
      addRibbon({
        baseX: trailingX - 0.45 - length * 0.5,
        baseY: tipY + THREE.MathUtils.randFloatSpread(0.14),
        baseZ: baseZ + THREE.MathUtils.randFloatSpread(0.12),
        length,
        thickness: THREE.MathUtils.randFloat(0.018, 0.045),
        color: 0xe9f9ff,
        opacity: THREE.MathUtils.randFloat(0.22, 0.42),
        speed: THREE.MathUtils.randFloat(1.4, 2.6),
        travel: THREE.MathUtils.randFloat(3.8, 6.4),
        phase: Math.random() * 10,
        wobble: THREE.MathUtils.randFloat(0.018, 0.04),
        wobbleSpeed: THREE.MathUtils.randFloat(0.75, 1.4),
      });
    }
  });

  // Nose / leading-edge airflow. These streaks start just ahead of the fuselage and sweep backward
  // around the nose so the aircraft looks like it is pushing through dense air, not floating statically.
  const fuselageBounds = objectBounds(["Fuselage"]);
  const noseX = fuselageBounds ? fuselageBounds.max.x : fallbackSize.x * 0.5;
  const bodyY = fuselageBounds
    ? Math.max(0.42, (fuselageBounds.max.y - fuselageBounds.min.y) * 0.5)
    : fallbackSize.y * 0.075;
  const bodyZ = fuselageBounds
    ? Math.max(0.34, (fuselageBounds.max.z - fuselageBounds.min.z) * 0.5)
    : fallbackSize.z * 0.2;
  for (let i = 0; i < 28; i++) {
    const angle =
      (i / 28) * Math.PI * 2 + THREE.MathUtils.randFloatSpread(0.16);
    const ringScale = THREE.MathUtils.randFloat(0.72, 1.34);
    const y = Math.cos(angle) * bodyY * ringScale;
    const z = Math.sin(angle) * bodyZ * ringScale;
    const length = THREE.MathUtils.randFloat(2.3, 5.8);
    addRibbon({
      baseX: noseX + THREE.MathUtils.randFloat(0.18, 0.95) - length * 0.5,
      baseY: y,
      baseZ: z,
      length,
      thickness: THREE.MathUtils.randFloat(0.01, 0.034),
      color: i % 4 === 0 ? 0xffffff : 0xdff6ff,
      opacity: THREE.MathUtils.randFloat(0.14, 0.34),
      speed: THREE.MathUtils.randFloat(2.7, 5.0),
      travel: THREE.MathUtils.randFloat(2.8, 5.8),
      phase: Math.random() * 12,
      wobble: THREE.MathUtils.randFloat(0.006, 0.022),
      wobbleSpeed: THREE.MathUtils.randFloat(1.0, 2.2),
    });
  }

  // A few brighter headwind lines cross the upper and lower nose to make the pressure flow readable.
  for (let i = 0; i < 10; i++) {
    const length = THREE.MathUtils.randFloat(3.8, 7.2);
    addRibbon({
      baseX: noseX + THREE.MathUtils.randFloat(0.55, 1.55) - length * 0.5,
      baseY: THREE.MathUtils.randFloatSpread(bodyY * 2.2),
      baseZ: THREE.MathUtils.randFloatSpread(bodyZ * 2.1),
      length,
      thickness: THREE.MathUtils.randFloat(0.012, 0.026),
      color: 0xf7fdff,
      opacity: THREE.MathUtils.randFloat(0.16, 0.3),
      speed: THREE.MathUtils.randFloat(3.2, 5.4),
      travel: THREE.MathUtils.randFloat(4.0, 7.0),
      phase: Math.random() * 14,
      wobble: THREE.MathUtils.randFloat(0.004, 0.014),
      wobbleSpeed: THREE.MathUtils.randFloat(0.9, 1.7),
    });
  }

  // A few long ambient speed lines around the fuselage make the whole shot feel like forward motion.
  for (let i = 0; i < 14; i++) {
    const length = THREE.MathUtils.randFloat(4.5, 9.0);
    addRibbon({
      baseX: THREE.MathUtils.randFloat(-4.5, 0.2) - length * 0.5,
      baseY: THREE.MathUtils.randFloatSpread(fallbackSize.y * 0.78),
      baseZ: THREE.MathUtils.randFloat(
        -fallbackSize.z * 0.55,
        fallbackSize.z * 0.55,
      ),
      length,
      thickness: THREE.MathUtils.randFloat(0.008, 0.025),
      color: 0xe8f8ff,
      opacity: THREE.MathUtils.randFloat(0.08, 0.22),
      speed: THREE.MathUtils.randFloat(1.8, 3.6),
      travel: THREE.MathUtils.randFloat(4.0, 7.0),
      phase: Math.random() * 12,
      wobble: THREE.MathUtils.randFloat(0.008, 0.02),
      wobbleSpeed: THREE.MathUtils.randFloat(0.7, 1.6),
    });
  }
  aircraft.add(group);
  return {
    group,
    streaks,
  };
}
function updateWindTrails(
  effect,
  time,
  motionScale,
  windTint = null,
  brightness = 1,
) {
  if (!effect) return;
  const visibleScale = THREE.MathUtils.lerp(0.32, 1.0, motionScale);
  for (const streak of effect.streaks) {
    const u = streak.userData;
    const cycle = ((time * u.speed + u.phase) % u.travel) / u.travel;
    const pulse = Math.sin(Math.PI * cycle);
    const drift = cycle * u.travel;
    streak.position.x = u.baseX - drift;
    streak.position.y =
      u.baseY + Math.sin(time * u.wobbleSpeed + u.phase) * u.wobble;
    streak.position.z =
      u.baseZ +
      Math.cos(time * (u.wobbleSpeed * 0.83) + u.phase) * u.wobble * 0.7;
    streak.scale.x = u.broadWake
      ? 1.0 + cycle * 0.1
      : 0.82 + (1 - cycle) * 0.34;
    streak.scale.y = 0.92 + pulse * 0.2;
    if (windTint) u.material.color.copy(u.baseColor).lerp(windTint, 0.58);
    u.material.opacity = u.baseOpacity * pulse * visibleScale * brightness;
  }
}
function makeFanDiscTexture() {
  const canvas = document.createElement("canvas");
  canvas.width = 256;
  canvas.height = 256;
  const ctx = canvas.getContext("2d");
  const cx = 128;
  const cy = 128;
  ctx.clearRect(0, 0, 256, 256);

  // Eleven spokes instead of a perfectly symmetric 12-blade image. The slight asymmetry
  // makes the rotation readable at 60 FPS without looking like a static flower.
  for (let i = 0; i < 11; i++) {
    const a = (i / 11) * Math.PI * 2;
    ctx.save();
    ctx.translate(cx, cy);
    ctx.rotate(a);
    const grad = ctx.createLinearGradient(18, 0, 112, 0);
    grad.addColorStop(0, "rgba(255,255,255,0.30)");
    grad.addColorStop(0.55, "rgba(185,207,224,0.52)");
    grad.addColorStop(1, "rgba(65,82,98,0.05)");
    ctx.fillStyle = grad;
    ctx.beginPath();
    ctx.moveTo(18, -4.5);
    ctx.lineTo(108, -13);
    ctx.lineTo(102, 2.5);
    ctx.lineTo(22, 5.5);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
  }

  // A single moving highlight breaks the radial symmetry further and reads as specular motion.
  const hg = ctx.createRadialGradient(166, 84, 0, 166, 84, 52);
  hg.addColorStop(0, "rgba(255,255,255,0.40)");
  hg.addColorStop(1, "rgba(255,255,255,0)");
  ctx.fillStyle = hg;
  ctx.fillRect(100, 18, 128, 128);
  const texture = new THREE.CanvasTexture(canvas);
  texture.colorSpace = THREE.SRGBColorSpace;
  texture.needsUpdate = true;
  return texture;
}
function createEngineFanSystems(aircraft, fanTexture) {
  const systems = [];
  aircraft.updateMatrixWorld(true);
  const centerInAircraft = (object) => {
    const box = new THREE.Box3().setFromObject(object);
    const worldCenter = box.getCenter(new THREE.Vector3());
    return aircraft.worldToLocal(worldCenter.clone());
  };
  const sizeInAircraft = (object) => {
    const box = new THREE.Box3().setFromObject(object);
    const worldSize = box.getSize(new THREE.Vector3());
    return worldSize;
  };
  for (const side of ["R", "L"]) {
    const hub = aircraft.getObjectByName(`${side} Engine Hub`);
    const intake = aircraft.getObjectByName(`${side} Engine Intake`);
    const blades = [];
    for (let i = 1; i <= 24; i++) {
      const blade = aircraft.getObjectByName(`${side} Fan Blade ${i}`);
      if (blade) blades.push(blade);
    }
    if (!blades.length) continue;
    const center = hub ? centerInAircraft(hub) : centerInAircraft(blades[0]);
    const pivot = new THREE.Group();
    pivot.name = `${side} Engine Fan Spinner`;
    pivot.position.copy(center);
    aircraft.add(pivot);

    // Use dark metallic fan blades with alternating highlights. A perfectly uniform 12-blade
    // wheel can look stationary while spinning, so the small tonal variation makes motion legible.
    const fanDark = new THREE.MeshStandardMaterial({
      color: 0x33414d,
      metalness: 0.82,
      roughness: 0.24,
      envMapIntensity: 1.8,
    });
    const fanMid = fanDark.clone();
    fanMid.color.setHex(0x718292);
    const fanHighlight = fanDark.clone();
    fanHighlight.color.setHex(0xc4d2dc);
    fanHighlight.metalness = 0.92;
    fanHighlight.roughness = 0.16;
    blades.forEach((blade, index) => {
      pivot.attach(blade);
      blade.material =
        index === 0 ? fanHighlight : index % 3 === 0 ? fanMid : fanDark;
    });

    // A transparent radial disc sits just in front of the authored blades. It rotates with the
    // same pivot and gives a readable turbine blur instead of being hidden by the intake backing.
    let blurDisc = null;
    if (fanTexture) {
      const intakeSize = intake
        ? sizeInAircraft(intake)
        : new THREE.Vector3(0, 0.62, 0.62);
      const radius = Math.max(
        0.22,
        Math.min(intakeSize.y, intakeSize.z) * 0.44,
      );
      const discMat = new THREE.MeshBasicMaterial({
        map: fanTexture,
        transparent: true,
        opacity: 0.28,
        depthWrite: false,
        depthTest: true,
        blending: THREE.NormalBlending,
        side: THREE.DoubleSide,
        toneMapped: false,
      });
      blurDisc = new THREE.Mesh(new THREE.CircleGeometry(radius, 64), discMat);
      blurDisc.name = `${side} Engine Fan Motion Disc`;
      blurDisc.rotation.y = Math.PI / 2;
      blurDisc.position.x = 0.038;
      blurDisc.renderOrder = 4;
      pivot.add(blurDisc);
    }
    systems.push({
      side,
      pivot,
      blurDisc,
      speed: 0,
      phase: side === "R" ? 0 : Math.PI * 0.5,
      ownedMaterials: [
        fanDark,
        fanMid,
        fanHighlight,
        blurDisc?.material,
      ].filter(Boolean),
    });
  }
  return systems;
}
function updateEngineFans(systems, delta, time, motionScale) {
  if (!systems?.length) return;

  // Slightly slower than the previous build so individual motion remains visible instead of
  // aliasing into a static-looking radial pattern.
  const cruiseSpeed = THREE.MathUtils.lerp(8.5, 20.0, motionScale);
  const surge = Math.sin(time * 0.42) * 1.45 * motionScale;
  systems.forEach((system) => {
    const target =
      cruiseSpeed + surge + Math.sin(time * 0.67 + system.phase) * 0.55;
    system.speed = THREE.MathUtils.lerp(
      system.speed,
      target,
      1 - Math.pow(0.002, delta),
    );
    system.pivot.rotation.x -= system.speed * delta;
    if (system.blurDisc?.material) {
      const speedN = THREE.MathUtils.clamp(system.speed / 20, 0, 1);
      system.blurDisc.material.opacity = THREE.MathUtils.lerp(
        0.16,
        0.34,
        speedN,
      );
    }
  });
}
function createPixelNavigationLights(aircraft) {
  // Pure JSX/Three.js lights: no light meshes are baked into the GLB.
  // sizeAttenuation:false makes `size` behave like screen pixels.
  const lights = [];
  const coreTexture = makeRoundPointTexture(1.0, 0.26);
  const haloTexture = makeRoundPointTexture(0.95, 0.0);
  function makePixelLight(name, position, color, sizePx, haloPx) {
    const root = new THREE.Group();
    root.name = name;
    root.position.copy(position);
    const coreGeo = new THREE.BufferGeometry();
    coreGeo.setAttribute(
      "position",
      new THREE.Float32BufferAttribute([0, 0, 0], 3),
    );
    const coreMat = new THREE.PointsMaterial({
      map: coreTexture,
      alphaMap: coreTexture,
      color,
      size: sizePx,
      sizeAttenuation: false,
      transparent: true,
      alphaTest: 0.02,
      opacity: 1,
      depthWrite: false,
      depthTest: true,
      blending: THREE.AdditiveBlending,
      toneMapped: false,
    });
    const core = new THREE.Points(coreGeo, coreMat);
    core.renderOrder = 50;
    root.add(core);
    const haloGeo = coreGeo.clone();
    const haloMat = new THREE.PointsMaterial({
      map: haloTexture,
      alphaMap: haloTexture,
      color,
      size: haloPx,
      sizeAttenuation: false,
      transparent: true,
      alphaTest: 0.01,
      opacity: 0.2,
      depthWrite: false,
      depthTest: true,
      blending: THREE.AdditiveBlending,
      toneMapped: false,
    });
    const halo = new THREE.Points(haloGeo, haloMat);
    halo.renderOrder = 49;
    root.add(halo);
    aircraft.add(root);
    const item = {
      root,
      core,
      halo,
      coreGeo,
      haloGeo,
      coreMat,
      haloMat,
    };
    lights.push(item);
    return item;
  }

  // Model-local coordinates. +Y is right/starboard, -Y is left/port.
  const green = makePixelLight(
    "Starboard Green Pixel Light",
    new THREE.Vector3(-1.43, 4.18, 0.13),
    0x39ff79,
    10,
    24,
  );
  const red = makePixelLight(
    "Port Red Pixel Light",
    new THREE.Vector3(-1.43, -4.18, 0.13),
    0xff384d,
    10,
    24,
  );
  const beacon = makePixelLight(
    "Top Red Beacon Pixel Light",
    new THREE.Vector3(-0.35, 0.0, 0.74),
    0xff2638,
    8,
    20,
  );
  return {
    lights,
    green,
    red,
    beacon,
    coreTexture,
    haloTexture,
  };
}
function updatePixelNavigationLights(system, time, nightAmount, reducedMotion) {
  if (!system) return;
  const environmentBoost = THREE.MathUtils.lerp(0.48, 1.0, nightAmount);

  // Strong, visible wing-tip pulse. Different phase prevents a UI-like synchronous blink.
  const wingPulseA = reducedMotion
    ? 0.76
    : 0.46 + 0.54 * Math.pow(Math.max(0, Math.sin(time * 4.8)), 4);
  const wingPulseB = reducedMotion
    ? 0.76
    : 0.46 + 0.54 * Math.pow(Math.max(0, Math.sin(time * 4.8 + 0.62)), 4);
  system.green.coreMat.opacity = wingPulseA * environmentBoost;
  system.red.coreMat.opacity = wingPulseB * environmentBoost;
  system.green.haloMat.opacity =
    wingPulseA * THREE.MathUtils.lerp(0.1, 0.38, nightAmount);
  system.red.haloMat.opacity =
    wingPulseB * THREE.MathUtils.lerp(0.1, 0.38, nightAmount);

  // Red anti-collision beacon: short, obvious flash around once per second.
  const cycle = time % 1.05;
  const beaconFlash = reducedMotion
    ? 0.68
    : cycle < 0.09
      ? 1.0
      : cycle < 0.18
        ? THREE.MathUtils.lerp(1.0, 0.0, (cycle - 0.09) / 0.09)
        : 0.08;
  system.beacon.coreMat.opacity = beaconFlash * environmentBoost;
  system.beacon.haloMat.opacity =
    beaconFlash * THREE.MathUtils.lerp(0.08, 0.46, nightAmount);
}
function disposePixelNavigationLights(system) {
  if (!system) return;
  for (const item of system.lights) {
    item.coreGeo.dispose();
    item.haloGeo.dispose();
    item.coreMat.dispose();
    item.haloMat.dispose();
  }
  system.coreTexture?.dispose?.();
  system.haloTexture?.dispose?.();
}
function smooth01(v) {
  const x = THREE.MathUtils.clamp(v, 0, 1);
  return x * x * (3 - 2 * x);
}
function sampleDayCycle(progress) {
  // 0.00 day -> 0.34 sunset -> 0.68 night -> 1.00 day.
  const stops = [
    {
      t: 0.0,
      sunPhi: 72.0,
      sunTheta: 128.0,
      turbidity: 5.7,
      rayleigh: 2.05,
      mie: 0.003,
      mieG: 0.84,
      exposure: 0.98,
      fog: 0xbddded,
      key: 0xffecd1,
      keyI: 4.1,
      hemiSky: 0xd6eeff,
      hemiGround: 0x66727f,
      hemiI: 2.05,
      rim: 0x7cbcff,
      rimI: 2.45,
      warm: 0xffcd97,
      warmI: 6.8,
      glow: 0xffddb2,
      glowA: 0.12,
      cloud: 0xf8fcff,
      cloudMul: 0.92,
      particle: 0xf4fbff,
      particleOpacity: 0.24,
      planeTint: 0xcfddea,
      planeTintMix: 0.11,
      envI: 1.36,
      wind: 0xe7f9ff,
      windB: 0.88,
      night: 0.0,
      sunset: 0.0,
    },
    {
      t: 0.34,
      sunPhi: 88.8,
      sunTheta: 118.0,
      turbidity: 9.0,
      rayleigh: 1.15,
      mie: 0.008,
      mieG: 0.9,
      exposure: 0.96,
      fog: 0xe4a77f,
      key: 0xffad67,
      keyI: 6.3,
      hemiSky: 0x8ab8d8,
      hemiGround: 0x76514b,
      hemiI: 1.65,
      rim: 0xffcf9a,
      rimI: 3.6,
      warm: 0xff824a,
      warmI: 21.0,
      glow: 0xff8f55,
      glowA: 0.3,
      cloud: 0xffc79e,
      cloudMul: 0.86,
      particle: 0xffddb7,
      particleOpacity: 0.42,
      planeTint: 0xffc08d,
      planeTintMix: 0.1,
      envI: 1.8,
      wind: 0xffe0c1,
      windB: 1.05,
      night: 0.0,
      sunset: 1.0,
    },
    {
      t: 0.68,
      sunPhi: 100.5,
      sunTheta: 106.0,
      turbidity: 2.8,
      rayleigh: 0.22,
      mie: 0.0012,
      mieG: 0.78,
      exposure: 0.6,
      fog: 0x07172d,
      key: 0x9bbde8,
      keyI: 0.72,
      hemiSky: 0x183a63,
      hemiGround: 0x030913,
      hemiI: 0.72,
      rim: 0x63a9ff,
      rimI: 4.1,
      warm: 0x27406c,
      warmI: 1.2,
      glow: 0x244c84,
      glowA: 0.08,
      cloud: 0x5f7fa2,
      cloudMul: 0.42,
      particle: 0xd8eaff,
      particleOpacity: 0.74,
      planeTint: 0x9fc7ff,
      planeTintMix: 0.18,
      envI: 0.88,
      wind: 0x9fd8ff,
      windB: 1.34,
      night: 1.0,
      sunset: 0.0,
    },
    {
      t: 1.0,
      sunPhi: 72.0,
      sunTheta: 128.0,
      turbidity: 5.7,
      rayleigh: 2.05,
      mie: 0.003,
      mieG: 0.84,
      exposure: 0.98,
      fog: 0xbddded,
      key: 0xffecd1,
      keyI: 4.1,
      hemiSky: 0xd6eeff,
      hemiGround: 0x66727f,
      hemiI: 2.05,
      rim: 0x7cbcff,
      rimI: 2.45,
      warm: 0xffcd97,
      warmI: 6.8,
      glow: 0xffddb2,
      glowA: 0.12,
      cloud: 0xf8fcff,
      cloudMul: 0.92,
      particle: 0xf4fbff,
      particleOpacity: 0.24,
      planeTint: 0xcfddea,
      planeTintMix: 0.11,
      envI: 1.36,
      wind: 0xe7f9ff,
      windB: 0.88,
      night: 0.0,
      sunset: 0.0,
    },
  ];
  let a = stops[0];
  let b = stops[1];
  for (let i = 0; i < stops.length - 1; i++) {
    if (progress >= stops[i].t && progress <= stops[i + 1].t) {
      a = stops[i];
      b = stops[i + 1];
      break;
    }
  }
  const local = smooth01((progress - a.t) / Math.max(0.0001, b.t - a.t));
  const lerpNum = (k) => THREE.MathUtils.lerp(a[k], b[k], local);
  const lerpColor = (k) =>
    new THREE.Color(a[k]).lerp(new THREE.Color(b[k]), local);
  return {
    sunPhi: lerpNum("sunPhi"),
    sunTheta: lerpNum("sunTheta"),
    turbidity: lerpNum("turbidity"),
    rayleigh: lerpNum("rayleigh"),
    mie: lerpNum("mie"),
    mieG: lerpNum("mieG"),
    exposure: lerpNum("exposure"),
    fog: lerpColor("fog"),
    key: lerpColor("key"),
    keyI: lerpNum("keyI"),
    hemiSky: lerpColor("hemiSky"),
    hemiGround: lerpColor("hemiGround"),
    hemiI: lerpNum("hemiI"),
    rim: lerpColor("rim"),
    rimI: lerpNum("rimI"),
    warm: lerpColor("warm"),
    warmI: lerpNum("warmI"),
    glow: lerpColor("glow"),
    glowA: lerpNum("glowA"),
    cloud: lerpColor("cloud"),
    cloudMul: lerpNum("cloudMul"),
    particle: lerpColor("particle"),
    particleOpacity: lerpNum("particleOpacity"),
    planeTint: lerpColor("planeTint"),
    planeTintMix: lerpNum("planeTintMix"),
    envI: lerpNum("envI"),
    wind: lerpColor("wind"),
    windB: lerpNum("windB"),
    night: lerpNum("night"),
    sunset: lerpNum("sunset"),
  };
}
export default function AirplaneScene({
  onLoaded,
  onError,
  weatherMode = "sunny",
  sceneMode = "home",
  isDay = true,
  motionEnabled = true,
}) {
  const mountRef = useRef(null);
  const settingsRef = useRef({
    weatherMode,
    sceneMode,
    isDay,
    motionEnabled,
  });
  useEffect(() => {
    settingsRef.current = {
      weatherMode,
      sceneMode,
      isDay,
      motionEnabled,
    };
  }, [weatherMode, sceneMode, isDay, motionEnabled]);
  useEffect(() => {
    const mount = mountRef.current;
    if (!mount) return;
    let disposed = false;
    const prefersReducedMotion = window.matchMedia(
      "(prefers-reduced-motion: reduce)",
    ).matches;
    const coarsePointer = window.matchMedia("(pointer: coarse)").matches;
    const scene = new THREE.Scene();
    scene.fog = new THREE.FogExp2(0xc9e3f4, 0.0125);
    const camera = new THREE.PerspectiveCamera(
      36,
      mount.clientWidth / mount.clientHeight,
      0.1,
      500,
    );
    // Higher camera gives the hero the top-down 3/4 view from the reference: both wings read clearly
    // while the nose still points diagonally toward the upper-right of the composition.
    const baseCamera = new THREE.Vector3(10.8, 8.8, 14.4);
    camera.position.copy(baseCamera);
    let renderer;
    try {
      renderer = new THREE.WebGLRenderer({
        antialias: true,
        alpha: false,
        powerPreference: "high-performance",
      });
    } catch {
      onError?.();
      return;
    }
    renderer.setSize(mount.clientWidth, mount.clientHeight);
    renderer.setPixelRatio(
      Math.min(window.devicePixelRatio, coarsePointer ? 1.5 : 2),
    );
    renderer.outputColorSpace = THREE.SRGBColorSpace;
    renderer.toneMapping = THREE.ACESFilmicToneMapping;
    renderer.toneMappingExposure = 1.08;
    renderer.shadowMap.enabled = true;
    renderer.shadowMap.type = THREE.PCFSoftShadowMap;
    renderer.domElement.className = "three-canvas";
    mount.appendChild(renderer.domElement);

    // Physically-inspired sky.
    const sky = new Sky();
    sky.scale.setScalar(450000);
    scene.add(sky);
    const skyUniforms = sky.material.uniforms;
    skyUniforms.turbidity.value = 7.3;
    skyUniforms.rayleigh.value = 1.55;
    skyUniforms.mieCoefficient.value = 0.0042;
    skyUniforms.mieDirectionalG.value = 0.86;
    const sun = new THREE.Vector3();
    sun.setFromSphericalCoords(
      1,
      THREE.MathUtils.degToRad(77),
      THREE.MathUtils.degToRad(132),
    );
    skyUniforms.sunPosition.value.copy(sun);

    // A subtle dark dome guarantees that the night phase reads as true night even on displays
    // where the physical Sky shader stays a little too bright near the horizon.
    const nightDomeMat = new THREE.MeshBasicMaterial({
      color: 0x031020,
      transparent: true,
      opacity: 0,
      side: THREE.BackSide,
      depthWrite: false,
      fog: false,
    });
    const nightDome = new THREE.Mesh(
      new THREE.SphereGeometry(440000, 32, 20),
      nightDomeMat,
    );
    nightDome.renderOrder = -1;
    scene.add(nightDome);
    const starCount = 720;
    const starPositions = new Float32Array(starCount * 3);
    for (let i = 0; i < starCount; i++) {
      const r = THREE.MathUtils.randFloat(120, 220);
      const theta = Math.random() * Math.PI * 2;
      const phi = Math.acos(THREE.MathUtils.randFloat(-0.15, 1.0));
      starPositions[i * 3] = r * Math.sin(phi) * Math.cos(theta);
      starPositions[i * 3 + 1] = r * Math.cos(phi);
      starPositions[i * 3 + 2] = r * Math.sin(phi) * Math.sin(theta);
    }
    const starGeo = new THREE.BufferGeometry();
    starGeo.setAttribute(
      "position",
      new THREE.BufferAttribute(starPositions, 3),
    );
    const starMat = new THREE.PointsMaterial({
      color: 0xdbeaff,
      size: 0.16,
      transparent: true,
      opacity: 0,
      depthWrite: false,
      fog: false,
    });
    const stars = new THREE.Points(starGeo, starMat);
    scene.add(stars);

    // Generate a matching PMREM environment so PBR paint has sky reflections.
    const pmrem = new THREE.PMREMGenerator(renderer);
    const envScene = new THREE.Scene();
    const envSky = new Sky();
    envSky.scale.setScalar(100);
    Object.keys(envSky.material.uniforms).forEach((key) => {
      if (skyUniforms[key]) {
        const src = skyUniforms[key].value;
        envSky.material.uniforms[key].value = src?.clone ? src.clone() : src;
      }
    });
    envScene.add(envSky);
    let envTarget = pmrem.fromScene(envScene, 0.04);
    scene.environment = envTarget.texture;
    let lastEnvRefresh = 0;

    // Lighting.
    const hemi = new THREE.HemisphereLight(0xd8efff, 0x566372, 2.35);
    scene.add(hemi);
    const key = new THREE.DirectionalLight(0xffe3b3, 5.2);
    key.position.set(9, 13, -7);
    key.castShadow = true;
    key.shadow.mapSize.set(2048, 2048);
    key.shadow.camera.near = 0.1;
    key.shadow.camera.far = 80;
    key.shadow.bias = -0.00015;
    scene.add(key);
    const rim = new THREE.DirectionalLight(0x78bfff, 2.6);
    rim.position.set(-12, 6, 10);
    scene.add(rim);
    const warmFill = new THREE.PointLight(0xffc37d, 14, 45, 2);
    warmFill.position.set(7, 1, -12);
    scene.add(warmFill);

    // Dedicated cinematic illumination that fades in only after sunset. This keeps the aircraft
    // readable against the night sky instead of letting the white fuselage disappear into darkness.
    const nightTarget = new THREE.Object3D();
    scene.add(nightTarget);
    const nightSpot = new THREE.SpotLight(
      0xd7eaff,
      0,
      85,
      THREE.MathUtils.degToRad(34),
      0.58,
      1.35,
    );
    nightSpot.position.set(8.5, 13.0, 10.5);
    nightSpot.target = nightTarget;
    scene.add(nightSpot);
    const nightFill = new THREE.PointLight(0x74aaff, 0, 35, 1.7);
    nightFill.position.set(-4.0, 4.5, 7.0);
    scene.add(nightFill);
    const stormFlash = new THREE.PointLight(0xeaf5ff, 0, 120, 1.4);
    stormFlash.position.set(9.5, 12.5, 4.0);
    scene.add(stormFlash);

    // Cloud layers.
    const cloudTexture = makeCloudTexture();
    const windTexture = makeWindStreakTexture();
    const fanTexture = makeFanDiscTexture();
    const farClouds = createCloudLayer(
      scene,
      cloudTexture,
      16,
      [-42, -18],
      [-7, 9],
      [5.5, 10],
      [0.18, 0.4],
    );
    const midClouds = createCloudLayer(
      scene,
      cloudTexture,
      14,
      [-20, -6],
      [-6, 7],
      [4.5, 8.5],
      [0.24, 0.52],
    );
    const nearClouds = createCloudLayer(
      scene,
      cloudTexture,
      12,
      [5, 20],
      [-8, 2.5],
      [5.2, 9.5],
      [0.28, 0.62],
    );
    const rainSystem = createRainSystem(scene, 1200);
    rainSystem.lines.visible = settingsRef.current.weatherMode === "storm";

    // A soft horizon glow plane behind the airplane.
    const glowMaterial = new THREE.ShaderMaterial({
      transparent: true,
      depthWrite: false,
      uniforms: {
        uColor: {
          value: new THREE.Color(0xffd7a6),
        },
        uOpacity: {
          value: 0.22,
        },
      },
      vertexShader: `
        varying vec2 vUv;
        void main(){ vUv=uv; gl_Position=projectionMatrix*modelViewMatrix*vec4(position,1.0); }
      `,
      fragmentShader: `
        varying vec2 vUv;
        uniform vec3 uColor;
        uniform float uOpacity;
        void main(){
          vec2 p=vUv-0.5;
          float d=length(p*vec2(1.0,1.6));
          float a=smoothstep(0.72,0.0,d)*uOpacity;
          gl_FragColor=vec4(uColor,a);
        }
      `,
    });
    const glow = new THREE.Mesh(new THREE.PlaneGeometry(34, 18), glowMaterial);
    glow.position.set(3, -1, -20);
    scene.add(glow);

    // Tiny atmospheric particles.
    const particlesCount = 520;
    const positions = new Float32Array(particlesCount * 3);
    for (let i = 0; i < particlesCount; i++) {
      positions[i * 3] = THREE.MathUtils.randFloatSpread(36);
      positions[i * 3 + 1] = THREE.MathUtils.randFloat(-7, 10);
      positions[i * 3 + 2] = THREE.MathUtils.randFloat(-25, 12);
    }
    const pGeo = new THREE.BufferGeometry();
    pGeo.setAttribute("position", new THREE.BufferAttribute(positions, 3));
    const pMat = new THREE.PointsMaterial({
      color: 0xffffff,
      size: 0.035,
      transparent: true,
      opacity: 0.38,
      depthWrite: false,
    });
    const particles = new THREE.Points(pGeo, pMat);
    scene.add(particles);

    // Aircraft hierarchy: the outer pose group controls the climb angle in world space.
    // The GLB itself is Z-up, so the inner group converts it to Y-up without changing the authored mesh.
    const motionGroup = new THREE.Group();
    motionGroup.position.set(-1.15, 0.25, -0.2);
    scene.add(motionGroup);
    const flightPoseGroup = new THREE.Group();
    const baseClimbPitch = THREE.MathUtils.degToRad(20.0);
    const baseBank = THREE.MathUtils.degToRad(-4.5);
    flightPoseGroup.rotation.z = baseClimbPitch;
    flightPoseGroup.rotation.x = baseBank;
    motionGroup.add(flightPoseGroup);
    const aircraftGroup = new THREE.Group();
    aircraftGroup.rotation.x = -Math.PI / 2;
    aircraftGroup.rotation.y = THREE.MathUtils.degToRad(-6.5);
    flightPoseGroup.add(aircraftGroup);
    let aircraft = null;
    let windTrails = null;
    let engineFans = [];
    let pixelNavigationLights = null;
    let aircraftLoadedAt = null;
    const loader = new GLTFLoader();
    loader.load(
      "/models/premium_airliner_v4_16_cockpit_wrap_body.glb",
      (gltf) => {
        // Loading can finish after StrictMode cleanup or unmount.
        if (disposed) {
          gltf.scene.traverse((obj) => {
            obj.geometry?.dispose();
            const materials = obj.material
              ? Array.isArray(obj.material)
                ? obj.material
                : [obj.material]
              : [];
            materials.forEach((material) => {
              Object.values(material).forEach((v) => {
                if (v?.isTexture) v.dispose();
              });
              material.dispose();
            });
          });
          return;
        }
        aircraft = gltf.scene;
        aircraft.traverse((obj) => {
          if (!obj.isMesh) return;
          obj.castShadow = true;
          obj.receiveShadow = true;
          const mats = Array.isArray(obj.material)
            ? obj.material
            : [obj.material];
          mats.forEach((m) => {
            if (!m) return;
            if (m.color && !m.userData.__baseColor)
              m.userData.__baseColor = m.color.clone();
            if (m.emissive && !m.userData.__baseEmissive)
              m.userData.__baseEmissive = m.emissive.clone();
            if ("envMapIntensity" in m) m.envMapIntensity = 1.65;
            if ("roughness" in m)
              m.roughness = Math.max(0.16, Math.min(0.52, m.roughness ?? 0.32));
            m.needsUpdate = true;
          });
        });

        // Normalize and place by actual bounds rather than assuming author scale.
        const box = new THREE.Box3().setFromObject(aircraft);
        const size = new THREE.Vector3();
        const center = new THREE.Vector3();
        box.getSize(size);
        box.getCenter(center);
        const scale = 10.4 / Math.max(size.x, size.y, size.z);
        aircraft.scale.setScalar(scale);
        aircraft.position.copy(center).multiplyScalar(-scale);
        aircraftGroup.add(aircraft);
        aircraft.updateMatrixWorld(true);
        windTrails = createEngineWindTrails(aircraft, size, windTexture);
        engineFans = createEngineFanSystems(aircraft, fanTexture);
        pixelNavigationLights = createPixelNavigationLights(aircraft);
        aircraftLoadedAt = clock.elapsedTime;
        onLoaded?.();
      },
      undefined,
      () => {
        if (!disposed) onError?.();
      },
    );
    const pointer = new THREE.Vector2();
    const pointerTarget = new THREE.Vector2();
    const lookTarget = new THREE.Vector3(0.25, -0.15, -0.55);
    const clock = new THREE.Clock();
    const cruisePosition = new THREE.Vector3(-1.15, 0.25, -0.2);
    const entranceStart = new THREE.Vector3(-6.2, -2.15, -4.8);
    const smoothedMotion = entranceStart.clone();
    const targetMotion = new THREE.Vector3();
    let raf = 0;
    let hidden = document.hidden;
    const shell = mount.closest(".app-shell");
    let lastThemeCssUpdate = -1;
    const aircraftWorldPosition = new THREE.Vector3();
    const nightFillOffset = new THREE.Vector3(-3.2, 3.6, 5.6);
    let pageBlend = settingsRef.current.sceneMode === "home" ? 0 : 1;
    let scrollBlend = 0;
    let renderedWeather = null;
    let overcastFill = 0;
    let registerBlend = settingsRef.current.sceneMode === "register" ? 1 : 0;
    function onPointerMove(e) {
      if (coarsePointer) return;
      pointerTarget.x = (e.clientX / window.innerWidth) * 2 - 1;
      pointerTarget.y = -((e.clientY / window.innerHeight) * 2 - 1);
    }
    function onResize() {
      const w = mount.clientWidth;
      const h = mount.clientHeight;
      if (!w || !h) return;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
      renderer.setPixelRatio(
        Math.min(window.devicePixelRatio, coarsePointer ? 1.5 : 2),
      );
    }
    function onVisibility() {
      hidden = document.hidden;
      if (!hidden && !raf) animate();
    }
    const resizeObserver = new ResizeObserver(onResize);
    resizeObserver.observe(mount);
    window.addEventListener("pointermove", onPointerMove, {
      passive: true,
    });
    window.addEventListener("resize", onResize);
    document.addEventListener("visibilitychange", onVisibility);
    function driftLayer(layer, delta, multiplier) {
      for (const sprite of layer.items) {
        sprite.position.x -= sprite.userData.speed * delta * multiplier;
        if (sprite.position.x < -28) sprite.position.x = 28;
      }
    }
    function animate() {
      if (hidden) {
        raf = 0;
        return;
      }
      raf = requestAnimationFrame(animate);
      const delta = Math.min(clock.getDelta(), 0.05);
      const t = clock.elapsedTime;
      const { weatherMode, sceneMode, isDay } = settingsRef.current;
      // Giữ cảnh đăng nhập đứng yên khi khách dừng hiệu ứng; trang chủ giữ chuyển động cũ.
      if (sceneMode !== "home" && !settingsRef.current.motionEnabled && aircraft && t - aircraftLoadedAt > 2) return;
      // The Holidays pages are opaque; retain the renderer but skip GPU work.
      if (sceneMode === "holidays") return;
      const heroHeight =
        document.querySelector(".home-hero")?.offsetHeight ||
        window.innerHeight;
      const scrollTarget =
        sceneMode === "home" ? Math.min(1, window.scrollY / heroHeight) : 0;
      scrollBlend = prefersReducedMotion
        ? 0
        : THREE.MathUtils.damp(scrollBlend, scrollTarget, 5, delta);
      // Keep the lightweight frame loop alive so scrolling back resumes immediately.
      // Skip all scene updates and GPU drawing while the opaque content covers the hero.
      if (sceneMode === "home" && window.scrollY > heroHeight + 80) return;
      const pageTarget = sceneMode === "home" ? 0 : 1;
      pageBlend = prefersReducedMotion
        ? pageTarget
        : THREE.MathUtils.damp(pageBlend, pageTarget, 3.8, delta);
      registerBlend = prefersReducedMotion
        ? 0
        : THREE.MathUtils.damp(
            registerBlend,
            sceneMode === "register" ? 1 : 0,
            3.8,
            delta,
          );
      const motionScale = prefersReducedMotion ? 0.18 : 1;
      pointer.lerp(pointerTarget, 1 - Math.pow(0.001, delta));

      // Cinematic top-down 3/4 camera. Pointer movement is deliberately restrained so the silhouette
      // stays close to the requested reference angle instead of turning into a free model viewer.
      const cameraBreath = Math.sin(t * 0.22) * 0.045 * motionScale;
      camera.position.x =
        baseCamera.x +
        pageBlend * 1.3 +
        registerBlend * 0.8 +
        pointer.x * 0.3 * motionScale +
        cameraBreath;
      camera.position.y =
        baseCamera.y -
        pageBlend * 0.45 +
        registerBlend * 0.25 +
        pointer.y * 0.22 * motionScale +
        Math.sin(t * 0.31) * 0.045 * motionScale;
      camera.position.z =
        baseCamera.z + pageBlend * 1.8 - pointer.x * 0.18 * motionScale;
      camera.lookAt(
        lookTarget.x + pageBlend * 2.6 + pointer.x * 0.14 * motionScale,
        lookTarget.y + pageBlend * 0.8 + pointer.y * 0.08 * motionScale,
        lookTarget.z,
      );

      // Day/night comes from the weather location, not the browser timezone.
      const dayProgress =
        isDay && weatherMode !== "storm"
          ? 0.035 + Math.sin(t * 0.018) * 0.025
          : 0.68;
      const tod = sampleDayCycle(dayProgress);
      let lightningFlash = 0;
      if (weatherMode === "sunny" && isDay) {
        tod.night = 0;
        tod.sunset *= 0.35;
        tod.exposure += 0.09;
        tod.turbidity = THREE.MathUtils.lerp(tod.turbidity, 3.9, 0.74);
        tod.rayleigh = THREE.MathUtils.lerp(tod.rayleigh, 2.65, 0.68);
        tod.mie = THREE.MathUtils.lerp(tod.mie, 0.0021, 0.55);
        tod.fog.lerp(new THREE.Color(0xc8e6f7), 0.52);
        tod.key.lerp(new THREE.Color(0xffefcf), 0.48);
        tod.keyI += 1.35;
        tod.hemiSky.lerp(new THREE.Color(0xeaf7ff), 0.45);
        tod.hemiGround.lerp(new THREE.Color(0x7a8d9e), 0.25);
        tod.hemiI += 0.42;
        tod.rim.lerp(new THREE.Color(0x8fd1ff), 0.45);
        tod.rimI += 0.48;
        tod.warm.lerp(new THREE.Color(0xffd28d), 0.62);
        tod.warmI += 3.8;
        tod.glow.lerp(new THREE.Color(0xffe2a7), 0.52);
        tod.glowA += 0.15;
        tod.cloud.lerp(new THREE.Color(0xffffff), 0.36);
        tod.cloudMul *= 0.78;
        tod.particleOpacity *= 0.55;
        tod.planeTint.lerp(new THREE.Color(0xc8d7e4), 0.56);
        tod.planeTintMix += 0.06;
        tod.envI += 0.14;
      } else if (weatherMode === "storm") {
        const seed =
          Math.sin(t * 0.53) +
          Math.sin(t * 1.73 + 1.2) * 0.58 +
          Math.sin(t * 3.42 + 0.4) * 0.26;
        const pulse = (seed + 1.84) / 3.68;
        lightningFlash =
          !prefersReducedMotion && pulse > 0.958
            ? Math.pow((pulse - 0.958) / 0.042, 2)
            : 0;
        tod.night = isDay ? 0.28 : 0.85;
        tod.sunset = 0;
        tod.exposure = 0.66 + lightningFlash * 0.34;
        tod.turbidity = 13.5;
        tod.rayleigh = 0.34;
        tod.mie = 0.0145;
        tod.mieG = 0.92;
        tod.fog = new THREE.Color(0x506372);
        tod.key = new THREE.Color(0xd6e5f5);
        tod.keyI = 1.55 + lightningFlash * 5.4;
        tod.hemiSky = new THREE.Color(0x889bb0);
        tod.hemiGround = new THREE.Color(0x1c2631);
        tod.hemiI = 0.9 + lightningFlash * 1.2;
        tod.rim = new THREE.Color(0xa1c7ef);
        tod.rimI = 1.7 + lightningFlash * 2.8;
        tod.warm = new THREE.Color(0x2b3d53);
        tod.warmI = 0.85;
        tod.glow = new THREE.Color(0x88accc);
        tod.glowA = 0.04 + lightningFlash * 0.08;
        tod.cloud = new THREE.Color(0xc5cfda);
        tod.cloudMul = 1.04 + lightningFlash * 0.16;
        tod.particle = new THREE.Color(0xd4e5f5);
        tod.particleOpacity = 0.08;
        tod.planeTint = new THREE.Color(0xb4c4d5);
        tod.planeTintMix = 0.22;
        tod.envI = 0.82 + lightningFlash * 0.24;
        tod.wind = new THREE.Color(0xc9e2f7);
        tod.windB = 1.22;
      }
      if (["cloudy", "rain", "fog", "snow"].includes(weatherMode)) {
        const wet = weatherMode === "rain";
        tod.sunset = 0;
        tod.turbidity = wet ? 10 : 7;
        tod.rayleigh = isDay ? 1.1 : 0.22;
        tod.glowA = 0.02;
        tod.cloudMul = wet || weatherMode === "fog" ? 1.4 : 1.12;
        tod.cloud.lerp(new THREE.Color(isDay ? 0xb8c7cf : 0x65788e), 0.7);
        tod.fog.lerp(new THREE.Color(isDay ? 0xa7becd : 0x182f49), 0.7);
        tod.keyI = isDay ? 3.2 : tod.keyI * 0.65;
        tod.hemiI = isDay ? 2.2 : tod.hemiI;
        tod.rimI = isDay ? 3.0 : tod.rimI;
        tod.warmI = isDay ? 2.8 : tod.warmI * 0.1;
        tod.exposure = isDay ? 0.9 : 0.6;
        tod.particleOpacity *= 0.35;
      }
      scene.fog.density = THREE.MathUtils.damp(
        scene.fog.density,
        weatherMode === "fog" ? 0.026 : 0.0125,
        2,
        delta,
      );
      // Interpolate lighting and sky so periodic API updates do not cause a hard cut.
      if (!renderedWeather)
        renderedWeather = Object.fromEntries(
          Object.entries(tod).map(([k, v]) => [k, v?.isColor ? v.clone() : v]),
        );
      const blend = prefersReducedMotion ? 1 : 1 - Math.exp(-delta * 2.3);
      for (const [key, value] of Object.entries(tod)) {
        if (value?.isColor) {
          renderedWeather[key].lerp(value, blend);
          value.copy(renderedWeather[key]);
        } else {
          renderedWeather[key] = THREE.MathUtils.lerp(
            renderedWeather[key],
            value,
            blend,
          );
          tod[key] = renderedWeather[key];
        }
      }
      skyUniforms.turbidity.value = tod.turbidity;
      skyUniforms.rayleigh.value = tod.rayleigh;
      skyUniforms.mieCoefficient.value = tod.mie;
      skyUniforms.mieDirectionalG.value = tod.mieG;
      sun.setFromSphericalCoords(
        1,
        THREE.MathUtils.degToRad(tod.sunPhi),
        THREE.MathUtils.degToRad(tod.sunTheta),
      );
      skyUniforms.sunPosition.value.copy(sun);
      renderer.toneMappingExposure = tod.exposure;
      scene.fog.color.copy(tod.fog);
      key.color.copy(tod.key);
      key.intensity = tod.keyI;
      hemi.color.copy(tod.hemiSky);
      hemi.groundColor.copy(tod.hemiGround);
      hemi.intensity = tod.hemiI;
      rim.color.copy(tod.rim);
      rim.intensity = tod.rimI;
      warmFill.color.copy(tod.warm);
      warmFill.intensity = tod.warmI;
      glowMaterial.uniforms.uColor.value.copy(tod.glow);
      glowMaterial.uniforms.uOpacity.value = tod.glowA;
      nightDomeMat.opacity = tod.night * 0.78;
      starMat.opacity = tod.night * 0.72;
      stars.rotation.y = t * 0.0025;

      // Clouds, haze particles and the wind themselves inherit the time-of-day palette.
      for (const layer of [farClouds, midClouds, nearClouds]) {
        for (const sprite of layer.items) {
          sprite.material.color.copy(tod.cloud);
          sprite.material.opacity = sprite.userData.baseOpacity * tod.cloudMul;
        }
      }
      pMat.color.copy(tod.particle);
      pMat.opacity = tod.particleOpacity;

      // Tint the GLB paint via its original authored colors, while the PBR light rig does most of the work.
      // White paint warms at sunset and cools at night; navy/gold retain their identity instead of being replaced.
      if (aircraft) {
        aircraft.traverse((obj) => {
          if (!obj.isMesh) return;
          const mats = Array.isArray(obj.material)
            ? obj.material
            : [obj.material];
          mats.forEach((m) => {
            if (!m) return;
            if (m.color && m.userData.__baseColor) {
              const lum =
                m.userData.__baseColor.r * 0.2126 +
                m.userData.__baseColor.g * 0.7152 +
                m.userData.__baseColor.b * 0.0722;
              const mix =
                tod.planeTintMix * THREE.MathUtils.lerp(0.4, 1.0, lum);
              m.color.copy(m.userData.__baseColor).lerp(tod.planeTint, mix);
              if (lum > 0.78) {
                const daylightContrast = THREE.MathUtils.lerp(
                  0.9,
                  1.0,
                  tod.night * 0.95 + tod.sunset * 0.55,
                );
                m.color.multiplyScalar(daylightContrast);
              }
            }
            if ("envMapIntensity" in m) m.envMapIntensity = tod.envI;
            if (m.emissive && m.userData.__baseEmissive) {
              m.emissive
                .copy(m.userData.__baseEmissive)
                .lerp(tod.rim, tod.night * 0.035);
            }
          });
        });
      }

      // Refresh the reflection environment occasionally, not every frame, to avoid a PMREM performance spike.
      Object.keys(envSky.material.uniforms).forEach((keyName) => {
        if (!skyUniforms[keyName]) return;
        const src = skyUniforms[keyName].value;
        if (envSky.material.uniforms[keyName].value?.copy && src?.isVector3)
          envSky.material.uniforms[keyName].value.copy(src);
        else
          envSky.material.uniforms[keyName].value = src?.clone
            ? src.clone()
            : src;
      });
      const overcast = ["cloudy", "rain", "fog", "snow"].includes(weatherMode);
      if (t - lastEnvRefresh > 2.4 && !overcast) {
        const nextEnv = pmrem.fromScene(envScene, 0.04);
        scene.environment = nextEnv.texture;
        envTarget.dispose();
        envTarget = nextEnv;
        lastEnvRefresh = t;
      }

      // Keep the DOM chrome readable as the WebGL world enters night. This only updates a few times per second.
      if (shell && t - lastThemeCssUpdate > 0.12) {
        const uiInk = new THREE.Color(0x102d4b).lerp(
          new THREE.Color(0xeaf4ff),
          tod.night * 0.92,
        );
        const uiSoft = new THREE.Color(0x36536d).lerp(
          new THREE.Color(0xbdd3ea),
          tod.night * 0.88,
        );
        shell.style.setProperty("--ui-ink", `#${uiInk.getHexString()}`);
        shell.style.setProperty("--ui-soft", `#${uiSoft.getHexString()}`);
        shell.style.setProperty("--scene-night", tod.night.toFixed(3));
        shell.style.setProperty("--scene-sunset", tod.sunset.toFixed(3));
        lastThemeCssUpdate = t;
      }

      // A real night key/fill rig fades in with the sky cycle and follows the aircraft.
      motionGroup.getWorldPosition(aircraftWorldPosition);
      nightTarget.position.copy(aircraftWorldPosition);
      const overcastTarget =
        isDay && ["cloudy", "rain", "fog", "snow"].includes(weatherMode)
          ? 1
          : 0;
      overcastFill = prefersReducedMotion
        ? overcastTarget
        : THREE.MathUtils.damp(overcastFill, overcastTarget, 2.3, delta);
      nightSpot.intensity = tod.night * 82 + tod.sunset * 9 + overcastFill * 55;
      nightSpot.color.copy(
        new THREE.Color(0xcfe5ff).lerp(
          new THREE.Color(0xffdcc0),
          tod.sunset * 0.42,
        ),
      );
      nightFill.position.copy(aircraftWorldPosition).add(nightFillOffset);
      nightFill.intensity =
        tod.night * 13.5 + tod.sunset * 2.0 + overcastFill * 9;
      nightFill.color.copy(
        new THREE.Color(0x6fa9ff).lerp(
          new THREE.Color(0xffb274),
          tod.sunset * 0.3,
        ),
      );
      stormFlash.intensity = weatherMode === "storm" ? lightningFlash * 36 : 0;
      stormFlash.color.copy(new THREE.Color(0xeaf5ff));

      // Fan animation and aviation lights live on the aircraft itself, so they follow pitch/roll/translation.
      updateEngineFans(engineFans, delta, t, motionScale);
      updatePixelNavigationLights(
        pixelNavigationLights,
        t,
        tod.night,
        prefersReducedMotion,
      );

      // Aircraft flight motion: one elegant entrance, then slow forward cruise with gentle bank.
      // This intentionally avoids the toy-like up/down bobbing of a typical model viewer.
      const sinceLoad =
        aircraftLoadedAt == null ? 0 : Math.max(0, t - aircraftLoadedAt);
      const entranceDuration = prefersReducedMotion ? 0.01 : 2.6;
      let entrance = Math.min(1, sinceLoad / entranceDuration);
      entrance =
        entrance * entrance * entrance * (entrance * (entrance * 6 - 15) + 10); // smootherstep

      const cruiseT = Math.max(0, sinceLoad - entranceDuration);
      const glideX = Math.sin(cruiseT * 0.23) * 0.34;
      const glideY =
        Math.sin(cruiseT * 0.64) * 0.105 + Math.sin(cruiseT * 0.19) * 0.045;
      const glideZ = Math.sin(cruiseT * 0.31) * 0.26;
      targetMotion.copy(entranceStart).lerp(cruisePosition, entrance);
      if (entrance > 0.995) {
        targetMotion.x += glideX * motionScale;
        targetMotion.y += glideY * motionScale;
        targetMotion.z += glideZ * motionScale;
      }
      targetMotion.x += scrollBlend * 2.8;
      targetMotion.y += scrollBlend * 5;
      targetMotion.z -= scrollBlend * 8;
      motionGroup.scale.setScalar(1 - scrollBlend * 0.52);
      smoothedMotion.lerp(targetMotion, 1 - Math.pow(0.00003, delta));
      motionGroup.position.copy(smoothedMotion);

      // Keep the nose visibly pitched upward, then layer in restrained roll/yaw so the aircraft feels alive.
      const introExtraPitch = THREE.MathUtils.degToRad(6.0) * (1 - entrance);
      const cruisePitch =
        Math.sin(cruiseT * 0.22) * THREE.MathUtils.degToRad(1.35) * motionScale;
      const pointerPitch =
        pointer.y * THREE.MathUtils.degToRad(1.0) * motionScale;
      flightPoseGroup.rotation.z =
        baseClimbPitch +
        introExtraPitch +
        cruisePitch +
        pointerPitch +
        scrollBlend * 0.18;
      const cruiseRoll =
        Math.sin(cruiseT * 0.3) * THREE.MathUtils.degToRad(1.9) * motionScale;
      const pointerRoll =
        -pointer.x * THREE.MathUtils.degToRad(1.0) * motionScale;
      flightPoseGroup.rotation.x = baseBank + cruiseRoll + pointerRoll;
      flightPoseGroup.rotation.y =
        Math.sin(cruiseT * 0.17) * THREE.MathUtils.degToRad(0.55) * motionScale;

      // Add a subtle climb arc to the existing cruise path. It loops instead of drifting off-screen.
      if (entrance > 0.995) {
        motionGroup.position.y += Math.sin(cruiseT * 0.24) * 0.06 * motionScale;
      }

      // Animated engine airflow: translucent compressed-air streaks, never smoke or exhaust flames.
      updateWindTrails(windTrails, t, motionScale, tod.wind, tod.windB);

      // The world streams past the aircraft to sell forward speed. Near clouds move fastest.
      particles.rotation.y += delta * 0.009 * motionScale;
      const weatherCloudSpeed = weatherMode === "storm" ? 1.65 : 0.92;
      driftLayer(farClouds, delta, 0.58 * motionScale * weatherCloudSpeed);
      driftLayer(midClouds, delta, 1.18 * motionScale * weatherCloudSpeed);
      driftLayer(nearClouds, delta, 2.15 * motionScale * weatherCloudSpeed);
      updateRainSystem(rainSystem, delta, weatherMode, prefersReducedMotion);

      // Diffuse overcast lighting avoids unstable dark reflections from the atmospheric cube map.
      scene.environment = overcast ? null : envTarget.texture;
      renderer.render(scene, camera);
    }
    animate();

    // WebGL context resilience.
    function contextLost(e) {
      e.preventDefault();
      cancelAnimationFrame(raf);
      raf = 0;
    }
    function contextRestored() {
      if (disposed) return;
      if (aircraft) onLoaded?.();
      if (!raf) animate();
    }
    renderer.domElement.addEventListener(
      "webglcontextlost",
      contextLost,
      false,
    );
    renderer.domElement.addEventListener(
      "webglcontextrestored",
      contextRestored,
      false,
    );
    return () => {
      disposed = true;
      resizeObserver.disconnect();
      cancelAnimationFrame(raf);
      window.removeEventListener("pointermove", onPointerMove);
      window.removeEventListener("resize", onResize);
      document.removeEventListener("visibilitychange", onVisibility);
      renderer.domElement.removeEventListener("webglcontextlost", contextLost);
      renderer.domElement.removeEventListener(
        "webglcontextrestored",
        contextRestored,
      );
      scene.traverse((obj) => {
        if (obj.geometry) obj.geometry.dispose?.();
        if (obj.material) {
          const mats = Array.isArray(obj.material)
            ? obj.material
            : [obj.material];
          mats.forEach((m) => {
            if (
              m.map &&
              m.map !== cloudTexture &&
              m.map !== windTexture &&
              m.map !== fanTexture
            )
              m.map.dispose?.();
            m.dispose?.();
          });
        }
      });
      if (shell) {
        shell.style.removeProperty("--ui-ink");
        shell.style.removeProperty("--ui-soft");
        shell.style.removeProperty("--scene-night");
        shell.style.removeProperty("--scene-sunset");
      }
      cloudTexture.dispose();
      windTexture.dispose();
      disposePixelNavigationLights(pixelNavigationLights);
      fanTexture.dispose();
      envTarget.dispose();
      pmrem.dispose();
      renderer.dispose();
      if (renderer.domElement.parentNode === mount)
        mount.removeChild(renderer.domElement);
    };
  }, [onLoaded, onError]);
  return (
    <div
      ref={mountRef}
      className="scene-mount"
      data-scene-mode={sceneMode}
      aria-hidden="true"
    />
  );
}
