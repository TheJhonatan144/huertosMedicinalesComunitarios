/*
 * Vistas 3D de ALLPANA (huerto, bodega y podio del ranking) sobre Three.js (/vendor/three).
 * Solo presentación: los nombres, cantidades y puntos se leen del HTML que pinta el servidor, que además es la
 * alternativa cuando el navegador no tiene WebGL. Nada de aquí guarda datos ni otorga puntos.
 * El contenedor de cada vista es un [data-e3d] dentro de .e3d-zona.
 */
(() => {
if (window.E3D) { window.E3D.montar(); return; }
const T = window.THREE;
if (!T) return;
const PI = Math.PI, V = (x, y, z) => new T.Vector3(x, y, z);
const quieto = window.matchMedia('(prefers-reduced-motion: reduce)').matches;
const rnd = (a, b) => a + Math.random() * (b - a);

/* ---------- materiales y piezas ---------- */
const cache = {};
const mat = (c, o = {}) => { const k = c + JSON.stringify(o); return cache[k] || (cache[k] = new T.MeshStandardMaterial(Object.assign({ color: c, roughness: .62, metalness: .02 }, o))); };
const oro = () => mat('#ffc52b', { metalness: .25, roughness: .3, emissive: '#b97700', emissiveIntensity: .5 });
function M(geo, material, x = 0, y = 0, z = 0, padre) { const m = new T.Mesh(geo, material); m.position.set(x, y, z); m.castShadow = true; m.receiveShadow = true; if (padre) padre.add(m); return m; }
const G = (padre, x = 0, y = 0, z = 0) => { const g = new T.Group(); g.position.set(x, y, z); if (padre) padre.add(g); return g; };
const esfera = (r, c, x, y, z, p, o) => M(new T.SphereGeometry(r, 28, 20), mat(c, o), x, y, z, p);
const cil = (a, b, h, c, x, y, z, p, s = 24) => M(new T.CylinderGeometry(a, b, h, s), mat(c), x, y, z, p);
const capsula = (r, l, c, x, y, z, p) => M(new T.CapsuleGeometry(r, l, 6, 14), mat(c), x, y, z, p);
function caja(w, h, d, c, x, y, z, p, r = .08) {
  const s = new T.Shape(), a = w / 2 - r, b = h / 2 - r;
  s.moveTo(-a, -b - r); s.lineTo(a, -b - r); s.quadraticCurveTo(a + r, -b - r, a + r, -b); s.lineTo(a + r, b); s.quadraticCurveTo(a + r, b + r, a, b + r);
  s.lineTo(-a, b + r); s.quadraticCurveTo(-a - r, b + r, -a - r, b); s.lineTo(-a - r, -b); s.quadraticCurveTo(-a - r, -b - r, -a, -b - r);
  const g = new T.ExtrudeGeometry(s, { depth: Math.max(.01, d - 2 * r), bevelEnabled: true, bevelSize: r * .7, bevelThickness: r, bevelSegments: 3, curveSegments: 6 });
  g.center();
  return M(g, typeof c === 'string' ? mat(c) : c, x, y, z, p);
}
const hojaGeo = (() => { let g; return () => { if (g) return g; const s = new T.Shape(); s.moveTo(0, 0); s.bezierCurveTo(.2, .38, .72, .34, 1, 0); s.bezierCurveTo(.72, -.34, .2, -.38, 0, 0); g = new T.ExtrudeGeometry(s, { depth: .02, bevelEnabled: true, bevelSize: .025, bevelThickness: .03, bevelSegments: 2 }); return g; }; })();
function hoja(p, x, y, z, largo, rumbo, alza, color = '#4fa52a') { const g = G(p, x, y, z); g.rotation.y = rumbo; const i = G(g); i.rotation.z = alza; const m = M(hojaGeo(), mat(color, { side: T.DoubleSide }), 0, 0, 0, i); m.scale.set(largo, largo, largo); m.rotation.x = -PI / 2.4; return g; }
function estrella(r, p, x, y, z, material) {
  const s = new T.Shape();
  for (let i = 0; i < 10; i++) { const a = PI / 2 + i * PI / 5, q = i % 2 ? r * .5 : r; i ? s.lineTo(Math.cos(a) * q, Math.sin(a) * q) : s.moveTo(Math.cos(a) * q, Math.sin(a) * q); }
  const g = new T.ExtrudeGeometry(s, { depth: r * .25, bevelEnabled: true, bevelSize: r * .1, bevelThickness: r * .12, bevelSegments: 3 }); g.center();
  return M(g, material || oro(), x, y, z, p);
}
function lienzo(w, h, pintar) { const c = document.createElement('canvas'); c.width = w; c.height = h; pintar(c.getContext('2d'), w, h); const t = new T.CanvasTexture(c); t.colorSpace = T.SRGBColorSpace; t.anisotropy = 8; return t; }
const FUENTE = '"Lilita One", "Nunito", system-ui, sans-serif';
function texto(ctx, t, x, y, tam, color, borde, max) {
  ctx.textAlign = 'center'; ctx.textBaseline = 'middle'; ctx.font = tam + 'px ' + FUENTE;
  while (max && ctx.measureText(t).width > max && tam > 10) { tam -= 2; ctx.font = tam + 'px ' + FUENTE; }
  if (borde) { ctx.lineJoin = 'round'; ctx.lineWidth = tam * .2; ctx.strokeStyle = borde; ctx.strokeText(t, x, y); }
  ctx.fillStyle = color; ctx.fillText(t, x, y);
}
function tablilla(p, w, h, lineas, x, y, z, fondo = '#fff0c9', canto = '#8a4a1c') {
  const g = G(p, x, y, z); caja(w, h, .18, canto, 0, 0, 0, g);
  const px = 220, tex = lienzo(w * px, h * px, (c, W, H) => { c.fillStyle = fondo; c.fillRect(0, 0, W, H); const n = lineas.length; lineas.forEach((l, i) => texto(c, l[0], W / 2, H * (i + .5) / n * .92 + H * .04, l[1] * px, l[2], l[3], W * .92)); });
  M(new T.PlaneGeometry(w - .12, h - .12), new T.MeshBasicMaterial({ map: tex, toneMapped: false }), 0, 0, .125, g).castShadow = false;
  return g;
}
const madera = (base, veta) => lienzo(512, 512, (c, W, H) => { c.fillStyle = base; c.fillRect(0, 0, W, H); c.strokeStyle = veta; c.lineCap = 'round'; for (let i = 0; i < 90; i++) { c.lineWidth = rnd(2, 7); c.globalAlpha = rnd(.25, .7); const x = rnd(0, W), y = rnd(0, H), l = rnd(60, 220); c.beginPath(); c.moveTo(x, y); c.quadraticCurveTo(x + rnd(-14, 14), y + l / 2, x + rnd(-8, 8), y + l); c.stroke(); } });

/* ---------- figuras ---------- */
function trofeo(p, x, y, z, e = 1) {
  const g = G(p, x, y, z); g.scale.setScalar(e);
  const pts = [[0, 0], [.2, 0], [.2, .05], [.06, .09], [.05, .2], [.16, .26], [.24, .42], [.26, .56], [.23, .57], [.2, .45], [0, .34]].map(q => new T.Vector2(q[0], q[1]));
  M(new T.LatheGeometry(pts, 32), oro(), 0, 0, 0, g);
  [-1, 1].forEach(s => { const a = M(new T.TorusGeometry(.11, .025, 10, 20, PI), oro(), s * .25, .43, 0, g); a.rotation.z = -s * PI / 2; });
  estrella(.09, g, 0, .45, .27);
  return g;
}
function cara(g, y, r) {
  [-1, 1].forEach(s => { esfera(r * .15, '#24140a', s * r * .36, y + r * .08, r * .92, g, { roughness: .2 }); esfera(r * .05, '#ffffff', s * r * .32, y + r * .14, r * 1.06, g, { emissive: '#ffffff', emissiveIntensity: .7 }); const m = esfera(r * .12, '#ff8a7a', s * r * .6, y - r * .2, r * .76, g); m.scale.set(1.2, .7, .4); });
  const b = M(new T.SphereGeometry(r * .22, 20, 12, 0, PI * 2, PI / 2, PI / 2), mat('#7a1f14'), 0, y - r * .18, r * .9, g); b.scale.set(1.15, 1, .5);
}
function mascota(tipo, p) {
  const g = G(p), verde = '#86cf3f', osc = '#4c9a26';
  [-1, 1].forEach(s => { capsula(.09, .22, verde, s * .17, .22, 0, g); const pie = esfera(.14, osc, s * .2, .08, .06, g); pie.scale.set(1, .6, 1.3); });
  const torso = esfera(.34, verde, 0, .62, 0, g); torso.scale.set(1, 1.15, .9);
  hoja(g, -.08, .66, .28, .42, PI - .25, .5, osc); hoja(g, .08, .66, .28, .42, .25, .5, osc);
  const s = tipo === 'p' ? -1 : 1;
  const arriba = capsula(.07, .34, verde, s * .46, .82, .05, g); arriba.rotation.z = -s * 1.05;
  const abajo = capsula(.07, .3, verde, -s * .4, .58, .05, g); abajo.rotation.z = -s * .6;
  trofeo(g, s * .66, .86, .1, .85);
  const y = 1.36;
  if (tipo === 'p') {
    for (let i = 0; i < 15; i++) { const a = i / 15 * PI * 2, q = esfera(.2, '#fffaf0', Math.cos(a) * .55, y + Math.sin(a) * .55, -.06, g, { roughness: .45 }); q.scale.set(1.45, .62, .35); q.rotation.z = a; }
    esfera(.43, '#ffc21f', 0, y, 0, g, { roughness: .5 });
  } else {
    for (let i = 0; i < 13; i++) { const a = PI * (.04 + i * .077), l = rnd(.6, .9); const c = new T.QuadraticBezierCurve3(V(Math.cos(a) * .15, y + .3, -.1), V(Math.cos(a) * .5, y + .35 + Math.sin(a) * l, -.15 + rnd(-.1, .1)), V(Math.cos(a) * (.55 + l * .35), y + .12 + Math.sin(a) * l * .9, rnd(-.25, .2))); M(new T.TubeGeometry(c, 14, .045, 8), mat(i % 2 ? '#7fbf2e' : '#a6d843'), 0, 0, 0, g); esfera(.045, '#a6d843', c.v2.x, c.v2.y, c.v2.z, g); }
    esfera(.43, '#b4e35c', 0, y, 0, g, { roughness: .5 });
  }
  cara(g, y, .43);
  return g;
}
function flor(p, x, y, z, r = .13) { const g = G(p, x, y, z); for (let i = 0; i < 9; i++) { const a = i / 9 * PI * 2, q = esfera(r * .5, '#fffdf4', Math.cos(a) * r * .72, 0, Math.sin(a) * r * .72, g); q.scale.set(1.35, .3, .62); q.rotation.y = -a; } const c = esfera(r * .42, '#ffb51c', 0, r * .14, 0, g); c.scale.y = .7; return g; }
function planta(tipo, p) {
  const g = G(p);
  if (tipo === 'hierba') {
    for (let i = 0; i < 26; i++) { const a = rnd(0, PI * 2), d = rnd(.25, .75), h = rnd(.8, 1.35); const c = new T.QuadraticBezierCurve3(V(Math.cos(a) * .08, 0, Math.sin(a) * .08), V(Math.cos(a) * d * .45, h * 1.25, Math.sin(a) * d * .45), V(Math.cos(a) * d, h * .72, Math.sin(a) * d)); M(new T.TubeGeometry(c, 12, .028, 6), mat(['#6fae25', '#8cc63a', '#a9d94a'][i % 3]), 0, 0, 0, g); }
  } else if (tipo === 'manzanilla') {
    for (let i = 0; i < 9; i++) { const a = i * 2.4, d = .08 + i * .045, h = rnd(.6, 1.15); const c = new T.QuadraticBezierCurve3(V(0, 0, 0), V(Math.cos(a) * d * .4, h * .7, Math.sin(a) * d * .4), V(Math.cos(a) * d, h, Math.sin(a) * d)); M(new T.TubeGeometry(c, 10, .022, 6), mat('#4f9a2c'), 0, 0, 0, g); hoja(g, c.getPoint(.45).x, c.getPoint(.45).y, c.getPoint(.45).z, .24, a + 1.6, .5, '#5cae33'); const f = flor(g, c.v2.x, c.v2.y, c.v2.z, .15); f.rotation.x = .5; }
  } else if (tipo === 'romero') {
    for (let i = 0; i < 6; i++) { const a = i * 1.1, d = .05 + i * .03, h = rnd(.6, .95); cil(.022, .03, h, '#7a5a30', Math.cos(a) * d, h / 2, Math.sin(a) * d, g, 8); for (let j = 1; j < 12; j++) hoja(g, Math.cos(a) * d, h * j / 12, Math.sin(a) * d, .2, a + j * 2.4, .65, '#2f7d4a'); }
  } else {
    for (let i = 0; i < 4; i++) for (let j = 0; j < 5; j++) hoja(g, 0, .14 + i * .14, 0, .34 - i * .05, j * 1.256 + i * .6, .25 + i * .18, i % 2 ? '#58bd3c' : '#3f9f2e');
  }
  return g;
}
function maceta(p, x, y, z, r, tipo, e = 1) { const g = G(p, x, y, z); cil(r, r * .72, r * 1.25, '#c8672f', 0, r * .62, 0, g); cil(r * 1.12, r * 1.12, r * .24, '#e07f3e', 0, r * 1.26, 0, g); cil(r * .94, r * .94, .04, '#4a2a12', 0, r * 1.39, 0, g); if (tipo) { const q = planta(tipo, g); q.position.y = r * 1.38; q.scale.setScalar(e); } return g; }
function regadera(p) { const g = G(p); cil(.34, .38, .55, '#2e9bea', 0, .29, 0, g); cil(.36, .36, .07, '#1670bd', 0, .57, 0, g); const c = cil(.05, .09, .72, '#2e9bea', .55, .42, 0, g); c.rotation.z = -.95; const r = cil(.16, .06, .14, '#1670bd', .87, .64, 0, g); r.rotation.z = -.95; const a = M(new T.TorusGeometry(.27, .05, 10, 26, PI), mat('#1670bd'), -.05, .6, 0, g); a.rotation.z = .1; const b = M(new T.TorusGeometry(.2, .05, 10, 24, PI), mat('#1670bd'), -.38, .32, 0, g); b.rotation.z = PI / 2; return g; }
function azadon(p) { const g = G(p); const m = cil(.05, .06, 1.7, '#b57a3c', 0, .85, 0, g); m.rotation.z = 0; caja(.62, .34, .08, '#8f9aa3', 0, 1.62, .2, g, .03).rotation.x = -.9; cil(.09, .09, .2, '#5d6870', 0, 1.68, 0, g); g.rotation.z = -.22; return g; }
function saco(p, color, rotulo, sobre) { const g = G(p); const pts = [[0, 0], [.34, 0], [.46, .18], [.45, .55], [.3, .84], [.14, .9], [.22, 1.04], [0, 1.0]].map(q => new T.Vector2(q[0], q[1])); const c = M(new T.LatheGeometry(pts, 26), mat(color, { roughness: .95, side: T.DoubleSide }), 0, 0, 0, g); c.scale.z = .8; const n = M(new T.TorusGeometry(.17, .035, 8, 22), mat('#6b4a22'), 0, .9, 0, g); n.rotation.x = PI / 2; tablilla(g, .62, .36, [[rotulo, .15, '#5a2c08']], 0, .42, .36); for (let i = 0; i < 14; i++) esfera(.045, sobre, rnd(-.55, .55), .04, rnd(.38, .62), g); return g; }
function compostera(p) { const g = G(p); for (let i = 0; i < 4; i++) { caja(.96, .14, .06, '#9a6128', 0, .1 + i * .19, .46, g, .02); caja(.96, .14, .06, '#9a6128', 0, .1 + i * .19, -.46, g, .02); caja(.06, .14, .9, '#87521f', .48, .1 + i * .19, 0, g, .02); caja(.06, .14, .9, '#87521f', -.48, .1 + i * .19, 0, g, .02); } [-1, 1].forEach(a => [-1, 1].forEach(b => caja(.11, .9, .11, '#6b3c14', a * .48, .45, b * .46, g, .02))); const t = esfera(.44, '#4a2c14', 0, .66, 0, g, { roughness: 1 }); t.scale.y = .42; for (let i = 0; i < 9; i++) hoja(g, rnd(-.28, .28), .84, rnd(-.28, .28), .2, rnd(0, 6), rnd(0, .6), i % 2 ? '#7cb938' : '#c9a63a'); return g; }
function articulo(tipo, rotulo = 'Semillas') {
  const g = G();
  if (tipo === 'azadon') azadon(g); else if (tipo === 'regadera') regadera(g);
  else if (tipo === 'semillas') { saco(g, '#d9b36c', rotulo, '#e9d08a'); flor(g, .34, .95, .25, .17).rotation.x = .9; }
  else if (tipo === 'romero') { maceta(g, 0, 0, 0, .34, 'romero', .9); }
  else if (tipo === 'menta') { caja(1.2, .18, .62, '#3f4a52', 0, .09, 0, g); [-1, 0, 1].forEach(i => maceta(g, i * .39, .14, 0, .16, 'menta', .78)); }
  else if (tipo === 'abono') saco(g, '#5f9b46', 'Abono', '#4a2c14'); else compostera(g);
  return g;
}

/* ---------- escenario ---------- */
function escenario(host, o) {
  const r = new T.WebGLRenderer({ antialias: true, alpha: true, preserveDrawingBuffer: true });
  r.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2)); r.shadowMap.enabled = true; r.shadowMap.type = T.PCFSoftShadowMap; r.outputColorSpace = T.SRGBColorSpace;
  const c = r.domElement; c.style.cssText = 'display:block;width:100%;height:100%;touch-action:pan-y;cursor:grab';
  c.setAttribute('role', 'img'); c.setAttribute('aria-label', o.etiqueta);
  host.appendChild(c);
  const escena = new T.Scene(), cam = new T.PerspectiveCamera(o.fov || 32, 1, .1, 200);
  escena.add(new T.HemisphereLight('#fff8e6', '#4c6b2a', 1.55));
  const sol = new T.DirectionalLight('#fff1cc', 2.1); sol.position.set(5, 9, 7); sol.castShadow = true; sol.shadow.mapSize.set(1536, 1536);
  Object.assign(sol.shadow.camera, { left: -9, right: 9, top: 9, bottom: -9 }); sol.shadow.bias = -.0005; sol.shadow.normalBias = .02; escena.add(sol);
  const mira = V(...o.mira), base = V(...o.cam).sub(mira), dist = base.length(), el0 = Math.asin(base.y / dist), az0 = Math.atan2(base.x, base.z);
  let az = az0, el = el0, obj = az0, objE = el0, arrastre = null, movido = 0, ultimo = 0;
  const tareas = [], tocables = [], rayo = new T.Raycaster();
  const medir = () => { const w = host.clientWidth, h = host.clientHeight; if (!w || !h) return; r.setSize(w, h, false); cam.aspect = w / h; const k = Math.max(1, (o.aspecto || 1.5) / cam.aspect); cam.userData.d = dist * k; cam.updateProjectionMatrix(); };
  new ResizeObserver(medir).observe(host); medir();
  const tocar = e => { const q = c.getBoundingClientRect(); rayo.setFromCamera(new T.Vector2((e.clientX - q.left) / q.width * 2 - 1, -(e.clientY - q.top) / q.height * 2 + 1), cam); const h = rayo.intersectObjects(tocables, true)[0]; let n = h && h.object; while (n && !n.userData.alTocar) n = n.parent; return n; };
  c.addEventListener('pointerdown', e => { arrastre = [e.clientX, e.clientY]; movido = 0; c.setPointerCapture(e.pointerId); c.style.cursor = 'grabbing'; });
  c.addEventListener('pointermove', e => {
    if (arrastre) { const dx = e.clientX - arrastre[0], dy = e.clientY - arrastre[1]; movido += Math.abs(dx) + Math.abs(dy); obj = T.MathUtils.clamp(obj - dx * .006, az0 - o.giro, az0 + o.giro); objE = T.MathUtils.clamp(objE + dy * .004, .08, .9); arrastre = [e.clientX, e.clientY]; ultimo = performance.now(); }
    else c.style.cursor = tocar(e) ? 'pointer' : 'grab';
  });
  c.addEventListener('pointerup', e => { arrastre = null; c.style.cursor = 'grab'; if (movido < 8) { const n = tocar(e); if (n) n.userData.alTocar(); } });
  c.addEventListener('pointercancel', () => arrastre = null);
  let visible = true; new IntersectionObserver(x => visible = x[0].isIntersecting).observe(host);
  const reloj = new T.Clock(); let t = 0;
  const cuadro = () => {
    requestAnimationFrame(cuadro); if (!visible) return;
    const dt = Math.min(reloj.getDelta(), .05); t += dt;
    const vaiven = !quieto && !arrastre && performance.now() - ultimo > 3000 ? Math.sin(t * .35) * .07 : 0;
    az += (obj + vaiven - az) * .1; el += (objE - el) * .1;
    const d = cam.userData.d || dist; cam.position.set(mira.x + Math.sin(az) * Math.cos(el) * d, mira.y + Math.sin(el) * d, mira.z + Math.cos(az) * Math.cos(el) * d); cam.lookAt(mira);
    for (let i = tareas.length - 1; i >= 0; i--) if (tareas[i](t, dt) === false) tareas.splice(i, 1);
    r.render(escena, cam);
  };
  cuadro();
  return { escena, tareas, restablecer: () => { obj = az0; objE = el0; }, quitar: g => { const i = tocables.indexOf(g); if (i >= 0) tocables.splice(i, 1); }, tocable: (g, fn) => { g.userData.alTocar = fn; tocables.push(g); } };
}
function salto(S, g, alto = .7) { if (g.userData.saltando || quieto) return; g.userData.saltando = true; const y = g.position.y, ry = g.rotation.y; let q = 0; S.tareas.push((t, dt) => { q += dt / .75; const k = Math.min(q, 1); g.position.y = y + Math.sin(k * PI) * alto; g.rotation.y = ry + k * PI * 2; const s = 1 + Math.sin(k * PI * 3) * .08 * (1 - k); g.scale.set(1 / s, s, 1 / s); if (k >= 1) { g.position.y = y; g.rotation.y = ry; g.scale.set(1, 1, 1); g.userData.saltando = false; return false; } }); }
function confeti(S, x, y, z, n = 70) {
  if (quieto) return; const col = ['#ffc928', '#ff7f50', '#b9ee55', '#fff3a0', '#ff6fae', '#4fc3f7'];
  for (let i = 0; i < n; i++) { const m = M(new T.BoxGeometry(.11, .02, .07), mat(col[i % col.length]), x, y, z, S.escena); m.castShadow = false; const v = V(rnd(-2.4, 2.4), rnd(1.5, 4.6), rnd(-1.6, 2.4)), w = V(rnd(-9, 9), rnd(-9, 9), rnd(-9, 9)); let vida = 1.8; S.tareas.push((t, dt) => { vida -= dt; v.y -= 6.5 * dt; m.position.addScaledVector(v, dt); m.rotation.x += w.x * dt; m.rotation.y += w.y * dt; if (vida < .4) m.scale.setScalar(Math.max(.01, vida / .4)); if (vida <= 0) { S.escena.remove(m); return false; } }); }
}
function nube(p, x, y, z, e) { const g = G(p, x, y, z); [[0, 0, 0, .5], [.5, -.05, .1, .36], [-.5, -.08, 0, .34], [.18, .22, -.05, .34]].forEach(q => { const m = esfera(q[3], '#ffffff', q[0], q[1], q[2], g, { emissive: '#dff3ff', emissiveIntensity: .35 }); m.castShadow = false; }); g.scale.setScalar(e); return g; }
function arbusto(p, x, y, z, e) { const g = G(p, x, y, z); [['#3f9230', 0, .35, 0, .45], ['#57ad35', .35, .22, .15, .32], ['#2f7f2a', -.35, .24, .05, .34], ['#72c443', .05, .62, .1, .26]].forEach(q => esfera(q[4], q[0], q[1], q[2], q[3], g, { roughness: .9 })); g.scale.setScalar(e); return g; }

/* ---------- ficha de datos ---------- */
function ficha(el, titulo, lineas, href, rotulo) {
  if (!el) return; el.replaceChildren(); const h = document.createElement('h2'); h.textContent = titulo; el.appendChild(h);
  lineas.forEach(l => { const p = document.createElement('p'); p.textContent = l; el.appendChild(p); });
  if (href) { const a = document.createElement('a'); a.href = href; a.textContent = rotulo; el.appendChild(a); }
  el.scrollIntoView({ block: 'nearest', behavior: quieto ? 'auto' : 'smooth' });
}
function botones(host, lista) {
  const contenedor = document.createElement('div');
  contenedor.className = 'e3d-botones';
  lista.forEach(([texto, accion, shuar]) => {
    const boton = document.createElement('button');
    boton.type = 'button';
    boton.textContent = texto;
    if (shuar) {
      const traduccion = document.createElement('small');
      traduccion.className = 'etiqueta-shuar';
      traduccion.lang = 'jiv';
      traduccion.textContent = shuar;
      boton.appendChild(traduccion);
    }
    boton.addEventListener('click', accion);
    contenedor.appendChild(boton);
  });
  host.appendChild(contenedor);
  return contenedor;
}

/* ---------- podio ---------- */
function podio(host) {
  const filas = [...document.querySelectorAll('[data-fila-ranking]')].map(f => ({ ...f.dataset }));
  if (!filas.length) throw new Error('Ranking vacío');
  const S = escenario(host, { cam: [0, 4.6, 13.4], mira: [0, 2.35, 0], giro: .75, fov: 33, aspecto: 1.25, etiqueta: 'Podio 3D del ranking comunitario. Arrastra para girar; la tabla de abajo tiene los mismos datos.' });
  const E = S.escena, info = document.getElementById('gp-ficha');
  cil(8, 8.3, .5, '#5ea330', 0, -.27, -1, E, 56);
  const corteza = madera('#8a5426', '#4a270c'), anillos = lienzo(512, 512, (c) => { c.fillStyle = '#e9b56c'; c.fillRect(0, 0, 512, 512); c.strokeStyle = '#b5752f'; c.lineWidth = 9; for (let k = 30; k < 240; k += 36) { c.beginPath(); c.ellipse(256 + k * .03, 256, k, k * .97, 0, 0, PI * 2); c.stroke(); } });
  const mc = new T.MeshStandardMaterial({ map: corteza, roughness: .9 }), ma = new T.MeshStandardMaterial({ map: anillos, roughness: .7 });
  const tocon = (x, z, rad, h) => {
    const g = G(E, x, 0, z);
    M(new T.CylinderGeometry(rad, rad * 1.06, h, 44), [mc, ma, mc], 0, h / 2, 0, g);
    for (let i = 0; i < 7; i++) { const a = i / 7 * PI * 2 + .3; const q = capsula(rad * .14, rad * .5, '#7a4a20', Math.cos(a) * rad * 1.08, .1, Math.sin(a) * rad * 1.08, g); q.rotation.set(Math.sin(a) * 1.25, 0, -Math.cos(a) * 1.25); }
    const liana = M(new T.TorusGeometry(rad * 1.05, .05, 8, 60), mat('#4c8a24'), 0, h * .24, 0, g); liana.rotation.x = PI / 2 + .09;
    for (let i = 0; i < 12; i++) { const a = i / 12 * PI * 2; hoja(g, Math.cos(a) * rad * 1.08, h * .24 + Math.sin(a) * rad * .09, Math.sin(a) * rad * 1.08, .3, -a + 1.2, .3, i % 2 ? '#62b22b' : '#3f8f22'); }
    return g;
  };
  const placa = (g, n, rad, y, color, borde) => { const q = tablilla(g, .95, .95, [[String(n), .62, color, borde]], 0, y, rad * 1.05 + .05, '#a5622a', '#5a3010'); [-1, 1].forEach(s => { for (let i = 0; i < 6; i++) { const a = -PI / 2 + s * (.45 + i * .38); hoja(q, Math.cos(a) * .4, Math.sin(a) * .4, .17, .17, 0, a + s * PI / 2, color); } }); estrella(.17, q, 0, .56, .1, mat(color, { metalness: .5, roughness: .3 })); };
  const c1 = tocon(0, 0, 1.55, 1.9), c2 = tocon(-3.15, .25, .92, 1.25), c3 = tocon(3.15, .25, .92, .9);
  placa(c1, 1, 1.55, 1.32, '#ffd23a', '#7a4200'); placa(c2, 2, .92, .76, '#e8eef2', '#4d5c66'); placa(c3, 3, .92, .5, '#e8975a', '#6b2f0c');
  const corto = n => n.replace(/^Comunidad\s+(Demo\s+)?/i, '');
  // Dos empatadas en la cima comparten el tocón central; en otro caso, un puesto por tocón (centro, izquierda, derecha).
  const empate = filas.length >= 2 && filas[0].posicion === filas[1].posicion && (!filas[2] || filas[2].posicion !== filas[0].posicion);
  const troncos = [{ g: c1, x: 0, h: 1.9, z: .1 }, { g: c2, x: -3.15, h: 1.25, z: .25 }, { g: c3, x: 3.15, h: .9, z: .25 }];
  const lugares = empate
    ? [{ f: filas[0], x: -.74, h: 1.9, z: .1, rz: 2.45 }, { f: filas[1], x: .74, h: 1.9, z: .1, rz: 2.45 }]
    : filas.slice(0, 3).map((f, i) => ({ f, x: troncos[i].x, h: troncos[i].h, z: troncos[i].z, rz: i ? 1.55 : 2.45 }));
  [[c1, 1.55, 1.32, '#ffd23a', '#7a4200'], [c2, .92, .76, '#e8eef2', '#4d5c66'], [c3, .92, .5, '#e8975a', '#6b2f0c']].forEach(([g, rad, y, color, borde], i) => {
    const f = empate ? (i ? null : filas[0]) : filas[i];
    placa(g, f ? f.posicion : i + 1, rad, y, color, borde);
  });
  lugares.forEach(({ f, x, h, z, rz }, i) => {
    const m = mascota(i % 2 ? 's' : 'p', E); m.position.set(x, h, z);
    const rot = tablilla(E, 1.38, .46, [[corto(f.nombre), .19, '#5a2c08'], [f.puntos + ' pts', .15, '#2f7a1d']], x, .5, rz);
    const elegir = () => { salto(S, m); confeti(S, x, h + 1.5, .4); ficha(info, f.nombre, [f.provincia, 'Puesto ' + f.posicion, f.puntos + ' puntos'], f.url, 'Ver su huerto'); };
    S.tocable(m, elegir); S.tocable(rot, elegir);
    S.tareas.push(t => { if (!m.userData.saltando && !quieto) m.position.y = h + Math.abs(Math.sin(t * 2.2 + i * 1.6)) * .07; });
  });
  troncos.slice(empate ? 1 : filas.length).forEach((tr, k) => {
    const n = (empate ? 2 : filas.length + 1) + k;
    const b = G(tr.g, 0, tr.h, 0); cil(.05, .07, .5, '#3f7f1f', 0, .25, 0, b); hoja(b, 0, .46, 0, .45, 0, .45, '#83c83a'); hoja(b, 0, .46, 0, .45, PI, .45, '#62b22b');
    tablilla(b, .46, .46, [['?', .3, '#7d4316']], 0, 1.02, 0, '#fff3d6', '#7d4316');
    S.tareas.push(t => { if (!quieto) b.rotation.z = Math.sin(t * 1.6 + n) * .08; });
    S.tocable(tr.g, () => { salto(S, b, .5); ficha(info, 'Puesto ' + n + ' por conquistar', ['El orden cambia cuando se aprueban actividades.']); });
  });
  const letrero = G(E, 0, 4.85, -.5);
  tablilla(letrero, 4.6, 1.05, [[empate ? '¡GANADORES!' : '¡GANADOR!', .68, '#ffd23a', '#4a2000']], 0, 0, 0, '#9a5722', '#4d2609').scale.z = 1.8;
  [-1, 1].forEach(s => { const a = caja(.8, .7, .16, '#7d4316', s * 2.5, -.2, -.14, letrero); a.rotation.z = -s * .2; trofeo(letrero, s * 2.55, .25, .15, 1.25); for (let i = 0; i < 9; i++) hoja(letrero, s * rnd(1.9, 2.4), rnd(-.5, .55), -.15, rnd(.55, .85), 0, (s > 0 ? 0 : PI) + rnd(-.9, .9), i % 2 ? '#4f9a24' : '#2f7a1d'); });
  const es = [estrella(.3, letrero, -.75, .72, .1), estrella(.46, letrero, 0, .92, .15), estrella(.3, letrero, .75, .72, .1)];
  S.tareas.push(t => { if (!quieto) es.forEach((e, i) => e.rotation.y = Math.sin(t * 1.5 + i) * .55); });
  [[-5.1, -2.2], [5.1, -2.2]].forEach(([x, z], j) => { cil(.45, .7, 7, '#7a4a20', x, 3.4, z, E, 16); for (let i = 0; i < 9; i++) esfera(rnd(.6, 1), ['#2f7a1d', '#46961f', '#62b22b'][i % 3], x + rnd(-1, 1.1) * (j ? -1 : 1), rnd(5.3, 6.7), z + rnd(-.5, .6), E, { roughness: .95 }); });
  [-6, -3.7, 3.8, 6.1].forEach((x, i) => arbusto(E, x, 0, i % 2 ? -1.6 : -2.6, 1.3));
  [[-2.1, 1.7], [2.2, 1.9], [-4.3, 1.2], [4.4, 1], [1.9, -2], [-1.8, -2.2]].forEach(q => flor(E, q[0], .12, q[1], .26));
  const luz = []; for (let i = 0; i < 26; i++) { const m = estrella(rnd(.05, .09), E, rnd(-5, 5), rnd(1, 5.5), rnd(-2.5, 1), mat('#fff6b0', { emissive: '#ffe36a', emissiveIntensity: 1 })); m.castShadow = false; luz.push(m); }
  S.tareas.push(t => { if (!quieto) luz.forEach((m, i) => { m.rotation.y = t * 2 + i; m.scale.setScalar(.7 + Math.sin(t * 3 + i) * .35); }); });
  botones(host, [['Celebrar', () => { confeti(S, -1.2, 4, .6, 90); confeti(S, 1.2, 4, .6, 90); }], ['Centrar vista', S.restablecer]]);
  setTimeout(() => confeti(S, 0, 4.2, .8, 110), 500);
}

/* ---------- huerto ---------- */
// Cada tipo de cultivo dibuja su estructura y dice dónde va cada planta; cada tipo de cerca, su tramo.
const barro = '#c4683a', tierraOsc = '#4a2a12';
const vidrio = c => mat(c, { transparent: true, opacity: .55, roughness: .15 });
function maceta(g, color = barro) {
  cil(.5, .34, .48, color, 0, -.24, 0, g);
  const borde = M(new T.TorusGeometry(.5, .07, 8, 30), mat(color), 0, 0, 0, g); borde.rotation.x = PI / 2;
  cil(.45, .45, .06, tierraOsc, 0, -.01, 0, g);
}
function monticulo(g) {
  const m = esfera(.72, tierraOsc, 0, -.04, 0, g, { roughness: 1 }); m.scale.set(1, .2, 1);
  for (let k = 0; k < 14; k++) esfera(rnd(.03, .07), '#7a5030', rnd(-.55, .55), .08, rnd(-.55, .55), g);
}
const piso = (p, color, h = .12) => caja(7.1, h, 4.9, color, 0, h / 2, 0, p, .03);
function muro(p, color, alto, z) {
  caja(7.2, alto, .3, color, 0, alto / 2, z, p, .04);
  caja(7.5, .22, .55, '#a84f2c', 0, alto + .08, z, p, .05);
}
const enRejilla = (n, paso, fn) => {
  const filas = Math.ceil(n / 3);
  return Array.from({ length: n }, (_, i) => fn(-2.15 + (i % 3) * 2.15, Math.floor(i / 3), filas, (Math.floor(i / 3) - (filas - 1) / 2) * paso));
};

const CULTIVOS = {
  TIERRA_SURCOS(p, n) {
    const filas = Math.ceil(n / 3), paso = filas > 2 ? 1.5 : 2.2;
    caja(6.8, .34, 4.7, '#6b4322', 0, .17, 0, p, .06);
    for (let r = 0; r < filas * 2; r++) {
      const z = (r - (filas * 2 - 1) / 2) * paso / 2, lomo = cil(.34, .34, 6.5, r % 2 ? '#5c3718' : '#80522a', 0, .34, z, p);
      lomo.rotation.z = PI / 2; lomo.scale.set(1, 1, .8);
    }
    return enRejilla(n, paso, (x, r, f, z) => ({ x, y: .66, z: z - paso / 4, s: f > 2 ? .72 : .95, base: monticulo, cartel: [.3, .74] }));
  },
  TIERRA_CAMADAS(p, n) {
    piso(p, '#d9b77e');
    [-2.15, 0, 2.15].forEach(x => { caja(1.75, .5, 4.4, '#5c3718', x, .32, 0, p, .1); caja(1.55, .06, 4.2, '#7a5030', x, .57, 0, p, .02); });
    return enRejilla(n, Math.ceil(n / 3) > 2 ? 1.45 : 2.1, (x, r, f, z) => ({ x, y: .62, z, s: f > 2 ? .72 : .95, base: monticulo, cartel: [.3, .74] }));
  },
  TIERRA_CAMELLONES(p, n) {
    const filas = Math.ceil(n / 3), paso = filas > 2 ? 1.6 : 2.3;
    caja(7, .16, 4.9, '#4d8f2e', 0, .08, 0, p, .03);
    for (let r = 0; r < filas; r++) {
      const z = (r - (filas - 1) / 2) * paso, lomo = cil(.68, .68, 6.4, '#6b4322', 0, .16, z, p);
      lomo.rotation.z = PI / 2;
    }
    for (let r = 0; r <= filas; r++) caja(6.6, .06, .34, vidrio('#3fb6f0'), 0, .2, (r - filas / 2) * paso, p, .02);
    return enRejilla(n, paso, (x, r, f, z) => ({ x, y: .86, z, s: f > 2 ? .72 : .95, base: monticulo, cartel: [.3, .74] }));
  },
  TIERRA_TERRAZAS(p, n) {
    const filas = Math.ceil(n / 3), paso = filas > 2 ? 1.5 : 2.2, alto = r => .4 + (filas - 1 - r) * .6;
    for (let r = 0; r < filas; r++) {
      const h = alto(r), z = (r - (filas - 1) / 2) * paso;
      caja(6.7, h, paso * .94, '#6b4322', 0, h / 2, z, p, .05);
      for (let i = 0; i < 12; i++) { const q = esfera(.24, i % 2 ? '#b9b2a4' : '#9d968a', -3.05 + i * .555, h * .5, z + paso * .47, p); q.scale.set(1.15, Math.min(1.6, h * 1.7), .55); }
    }
    return enRejilla(n, paso, (x, r, f, z) => ({ x, y: alto(r) + .06, z, s: f > 2 ? .66 : .9, base: monticulo, cartel: [.3, .74] }));
  },
  VERTICAL_PAREDES(p, n) {
    const filas = Math.ceil(n / 3), alto = filas * 1.15 + .9;
    caja(7, alto, .22, '#a5672c', 0, alto / 2, -.9, p, .04);
    for (let i = 0; i < 9; i++) caja(.05, alto - .2, .04, '#7d4316', -3.1 + i * .775, alto / 2, -.76, p, .01);
    [-3.6, 3.6].forEach(x => caja(.3, alto + .4, .34, '#6b3f1b', x, (alto + .4) / 2, -.9, p, .06));
    const y = r => .7 + (filas - 1 - r) * 1.15;
    for (let r = 0; r < filas; r++) caja(6.9, .12, .85, '#7d4316', 0, y(r) - .38, -.4, p, .03);
    return enRejilla(n, 1, (x, r) => ({ x, y: y(r) + .03, z: -.35, s: .7, base: g => maceta(g) }));
  },
  COLGANTE_TECHOS(p, n) {
    const filas = Math.ceil(n / 3), z = r => -.9 + r * .85, y = r => filas > 2 ? 2.6 - r * .85 : 2.3 - r * 1.05;
    [-3.55, 3.55].forEach(x => [-1.2, 1.1].forEach(zz => caja(.24, 3.9, .24, '#7d4316', x, 1.95, zz, p, .05)));
    [-3.55, 3.55].forEach(x => caja(.22, .2, 2.7, '#a5672c', x, 3.95, -.05, p, .04));
    for (let r = 0; r < filas; r++) caja(7.4, .14, .18, '#a5672c', 0, 3.95, z(r), p, .03);
    return enRejilla(n, 1, (x, r) => {
      const desfase = r % 2 ? .45 : -.25;
      [-.34, .34].forEach(dx => { const largo = 3.9 - y(r), c = cil(.015, .015, largo, '#e8d3a0', x + desfase + dx / 2, y(r) + largo / 2, z(r), p, 6); c.rotation.z = -dx / largo; });
      return { x: x + desfase, y: y(r), z: z(r), s: .68, base: g => maceta(g) };
    });
  },
  PISO_MACETAS(p, n) {
    piso(p, '#cdb58f');
    return enRejilla(n, Math.ceil(n / 3) > 2 ? 1.55 : 2.2, (x, r, f, z) => ({ x, y: .6, z, s: f > 2 ? .8 : 1.05, base: g => maceta(g) }));
  },
  PISO_BOTELLAS_PATIO(p, n) {
    piso(p, '#c9bfae');
    return enRejilla(n, Math.ceil(n / 3) > 2 ? 1.5 : 2.1, (x, r, f, z) => ({ x, y: .56, z, s: f > 2 ? .8 : 1, base: g => {
      const cuerpo = capsula(.4, .95, vidrio('#7fd6c2'), 0, -.1, 0, g); cuerpo.rotation.z = PI / 2;
      const tapa = cil(.14, .14, .18, '#e8452c', .93, -.1, 0, g); tapa.rotation.z = PI / 2;
      caja(1.25, .12, .55, tierraOsc, -.05, .03, 0, g, .04);
    } }));
  },
  PISO_LLANTAS_PATIO(p, n) {
    piso(p, '#c9bfae');
    const colores = ['#e8452c', '#ffc52b', '#2e9bea', '#5cb52f'];
    let i = 0;
    return enRejilla(n, Math.ceil(n / 3) > 2 ? 1.6 : 2.2, (x, r, f, z) => { const color = colores[i++ % 4]; return { x, y: .55, z, s: f > 2 ? .76 : 1, cartel: [0, .92], base: g => {
      [-.3, -.02].forEach((yy, k) => { const t = M(new T.TorusGeometry(.55, .19, 12, 30), mat(k ? color : '#2b2b2e'), 0, yy, 0, g); t.rotation.x = PI / 2; });
      cil(.5, .5, .1, tierraOsc, 0, .02, 0, g);
    } }; });
  },
  PISO_TERRAZA(p, n) {
    caja(7.2, .4, 5, '#b5654a', 0, .2, 0, p, .04);
    for (let i = 0; i < 9; i++) caja(.04, .02, 4.9, '#8f4a34', -3.2 + i * .8, .41, 0, p, .005);
    caja(7.4, .75, .25, '#f2d9a6', 0, .7, -2.55, p, .04);
    [-3.62, 3.62].forEach(x => caja(.25, .55, 5.2, '#f2d9a6', x, .6, 0, p, .04));
    return enRejilla(n, Math.ceil(n / 3) > 2 ? 1.5 : 2.1, (x, r, f, z) => ({ x, y: .88, z, s: f > 2 ? .74 : .95, base: g => {
      caja(1.45, .46, .95, '#a5672c', 0, -.23, 0, g, .08); caja(1.25, .08, .75, tierraOsc, 0, 0, 0, g, .02);
    } }));
  },
  PISO_GRADAS(p, n) {
    const filas = Math.ceil(n / 3), paso = filas > 2 ? 1.45 : 2, alto = r => .35 + (filas - 1 - r) * .7;
    for (let r = 0; r < filas; r++) {
      const h = alto(r), z = (r - (filas - 1) / 2) * paso;
      caja(6.8, h, paso, '#c2bbae', 0, h / 2, z, p, .03); caja(6.9, .1, .16, '#8f887c', 0, h, z + paso / 2 - .06, p, .02);
    }
    [-3.6, 3.6].forEach(x => { const h = alto(0) + .5; caja(.22, h, paso * filas, '#a84f2c', x, h / 2, 0, p, .05); });
    return enRejilla(n, paso, (x, r, f, z) => ({ x, y: alto(r) + .42, z, s: f > 2 ? .68 : .85, base: g => maceta(g) }));
  },
  PISO_BALCONES(p, n) {
    const filas = Math.ceil(n / 3), y = r => .85 + (filas - 1 - r) * 1.35, alto = filas * 1.35 + 1;
    muro(p, '#f2d9a6', alto, -1.3);
    for (let r = 0; r < filas; r++) {
      const base = y(r) - .42;
      [-1.08, 1.08].forEach(x => caja(.75, .9, .1, '#6b4322', x, base + .5, -1.12, p, .04));
      caja(6.9, .15, 1.15, '#a89f90', 0, base, -.6, p, .04);
      for (let i = 0; i < 23; i++) caja(.05, .3, .05, '#3f4a52', -3.3 + i * .3, base + .22, -.06, p, .01);
      caja(6.8, .07, .09, '#3f4a52', 0, base + .39, -.06, p, .02);
    }
    return enRejilla(n, 1, (x, r) => ({ x, y: y(r) + .05, z: -.55, s: .7, base: g => maceta(g) }));
  },
  PISO_FILOS_VENTANA(p, n) {
    const filas = Math.ceil(n / 3), y = r => .75 + (filas - 1 - r) * 1.45, alto = filas * 1.45 + .8;
    muro(p, '#e9c98f', alto, -1.1);
    return enRejilla(n, 1, (x, r) => {
      caja(1.55, 1.05, .12, '#6b4322', x, y(r) + .42, -.92, p, .04);
      caja(1.35, .86, .06, '#8fd4ff', x, y(r) + .42, -.84, p, .02);
      caja(.07, .86, .05, '#6b4322', x, y(r) + .42, -.8, p, .01);
      caja(1.75, .13, .68, '#b9b2a4', x, y(r) - .34, -.66, p, .03);
      return { x, y: y(r) + .03, z: -.6, s: .62, base: g => { caja(1.4, .42, .7, barro, 0, -.22, 0, g, .08); caja(1.2, .08, .5, tierraOsc, 0, 0, 0, g, .02); } };
    });
  }
};

const CERCAS = {
  VIVA(g, n) { for (let i = 0; i < n; i++) { const u = (i - (n - 1) / 2) * .62; arbusto(g, u, 0, rnd(-.08, .08), rnd(.78, 1)); if (i % 2) flor(g, u, .62, .3, .14); } },
  NATURAL(g, n) {
    for (let i = 0; i < n * 3; i++) {
      const u = (i - (n * 3 - 1) / 2) * .207, h = 1.25 + (i % 3) * .09;
      cil(.085, .095, h, i % 2 ? '#c9a94e' : '#b8953c', u, h / 2, 0, g, 10);
      [.35, .8].forEach(k => cil(.1, .1, .04, '#7d6420', u, h * k, 0, g, 10));
    }
    [.38, .95].forEach(y => caja(n * .62, .08, .06, '#6b4322', 0, y, .1, g, .02));
  },
  RECICLADO(g, n) {
    const colores = ['#4fc3f7', '#7ddb6a', '#ffd23a', '#ff7f6e'];
    for (let i = 0; i < n * 2; i++) {
      const u = (i - (n * 2 - 1) / 2) * .31;
      capsula(.12, .42, vidrio(colores[i % 4]), u, .42, 0, g); capsula(.12, .42, vidrio(colores[(i + 2) % 4]), u, 1.0, 0, g);
      cil(.06, .06, .1, '#e8452c', u, 1.38, 0, g, 10);
    }
    [.2, .72, 1.28].forEach(y => caja(n * .62, .07, .05, '#8a5426', 0, y, -.14, g, .01));
  },
  METALICO(g, n) {
    for (let i = 0; i <= n / 2; i++) cil(.07, .07, 1.35, '#8c979e', (i - n / 4) * 1.24, .68, 0, g, 10);
    [.35, .72, 1.1].forEach(y => {
      caja(n * .62, .035, .035, '#c3ccd1', 0, y, 0, g, .005);
      for (let i = 0; i < n * 2; i++) { const q = caja(.03, .16, .03, '#dfe6ea', (i - (n * 2 - 1) / 2) * .31, y, 0, g, .005); q.rotation.z = PI / 4; }
    });
  },
  CONVENCIONAL(g, n) {
    const ancho = n * .62, cols = Math.round(ancho / .62);
    for (let f = 0; f < 4; f++) for (let i = 0; i < cols; i++) {
      const u = (i - (cols - 1) / 2) * .62 + (f % 2 ? .12 : -.12);
      caja(.58, .24, .28, (i + f) % 3 ? '#b5563b' : '#a0472f', u, .13 + f * .27, 0, g, .03);
    }
    caja(ancho + .2, .1, .4, '#d9c394', 0, 1.14, 0, g, .02);
  }
};

function huerto(host) {
  const zona = host.closest('.e3d-zona');
  const previa = host.dataset.vista === 'previa';
  const plantas = previa
    ? ['manzanilla', 'menta', 'romero', 'hierba-luisa'].map(s => ({ sprite: s, nombre: '' }))
    : [...zona.querySelectorAll('.hv-slot[data-nombre]')].map(f => ({ ...f.dataset }));
  const parcelas = Math.max(6, plantas.length);
  const { urlPlantas, urlPlantar, urlActividad } = host.dataset;
  const recien = new URLSearchParams(location.search).get('nueva');
  const lista = v => (v || '').split(',').filter(Boolean);
  let tipo = lista(host.dataset.disenos)[0] || 'TIERRA_SURCOS', cercas = lista(host.dataset.cercas);
  const S = escenario(host, { cam: [3.6, 6.4, 10.4], mira: [0, .9, 0], giro: 1.3, fov: 35, aspecto: 1.45,
    etiqueta: 'Huerto 3D con ' + (plantas.length ? plantas.length + ' plantas' : 'ninguna planta') + '. Arrastra para girar.' });
  const E = S.escena, info = host.parentElement.querySelector('.e3d-ficha');
  const isla = G(E); cil(5.6, 5.6, .5, '#6fbf3a', 0, -.26, 0, isla, 64); cil(5.55, 4.4, 1.1, '#8a5426', 0, -1.05, 0, isla, 64); cil(4.4, 3.2, .6, '#6b3f1b', 0, -1.88, 0, isla, 40);
  const especie = c => c === 'hierba-luisa' ? 'hierba' : c === 'manzanilla' ? 'manzanilla' : ['romero', 'tomillo', 'ruda'].includes(c) ? 'romero' : 'hojas';
  let capa = null, tocables = [];
  const dibujar = () => {
    if (capa) { E.remove(capa); tocables.forEach(S.quitar); capa.traverse(o => { if (o.geometry) o.geometry.dispose(); }); }
    const actual = capa = G(E); tocables = [];
    const tocar = (g, fn) => { if (previa) return; S.tocable(g, fn); tocables.push(g); };
    const animar = fn => S.tareas.push(t => { if (!actual.parent) return false; if (!quieto) fn(t); });
    const lados = [[0, -3.9, 0, 11], [-4.6, -.7, PI / 2, 7], [4.6, -.7, PI / 2, 7]];
    if (cercas.length) lados.forEach(([x, z, giro, n], i) => { const g = G(actual, x, 0, z); g.rotation.y = giro; (CERCAS[cercas[i % cercas.length]] || CERCAS.NATURAL)(g, n); });
    (CULTIVOS[tipo] || CULTIVOS.TIERRA_SURCOS)(actual, parcelas).forEach((sitio, i) => {
      const g = G(actual, sitio.x, sitio.y, sitio.z); g.scale.setScalar(sitio.s); sitio.base(g);
      const p = plantas[i], mundo = [sitio.x, sitio.y + 1.3, sitio.z];
      if (p) {
        const revision = p.estado === 'PENDIENTE' ? 'En revisión' : p.estado === 'APROBADA' ? 'Aprobada' : '';
        const pl = planta(especie(p.sprite), g); pl.position.y = .08; pl.scale.setScalar(1.1);
        if (p.nombre) tablilla(g, 1.5, .46, revision ? [[p.nombre, .2, '#5a2c08'], [revision, .13, '#a35c00']] : [[p.nombre, .22, '#5a2c08']], 0, ...(sitio.cartel || [-.12, .74])).rotation.x = -.35;
        tocar(g, () => { salto(S, pl, .45); confeti(S, ...mundo, 30); ficha(info, p.nombre, [p.nombre + ' está sembrada en el huerto.'].concat(revision ? ['Ficha: ' + revision.toLowerCase() + '.'] : []), urlPlantas, 'Ver plantas'); });
        animar(t => { if (!pl.userData.saltando) pl.rotation.z = Math.sin(t * 1.4 + i * 2) * .04; });
        if (p.nombre && recien === p.nombre) setTimeout(() => { salto(S, pl, .9); confeti(S, ...mundo, 90); }, 400);
      } else if (!previa) {
        const mas = G(g, 0, .55, 0); caja(.42, .12, .12, oro(), 0, 0, 0, mas, .04); caja(.12, .42, .12, oro(), 0, 0, 0, mas, .04);
        animar(t => { mas.position.y = .55 + Math.sin(t * 2 + i) * .09; mas.rotation.y = t * 1.1 + i; });
        tocar(g, () => { salto(S, mas, .6); if (urlPlantar) location.assign(urlPlantar); else ficha(info, 'Parcela libre', ['Aquí cabe una nueva planta.']); });
      }
    });
  };
  dibujar();
  const reg = regadera(G(E, -4.35, 0, 2.5)); reg.scale.setScalar(1.25);
  let regando = false;
  const regar = () => {
    if (regando) return; regando = true; let q = 0; const gotas = [];
    ficha(info, '¡Riego de práctica!', ['Este riego es solo un efecto del juego. Para sumar puntos hay que registrar la actividad de riego y que sea aprobada.'], urlActividad, 'Registrar actividad');
    const nube1 = nube(E, -1.1, 4.3, 0, 1.3);
    S.tareas.push((t, dt) => {
      q += dt; nube1.position.x = -2.15 + Math.min(q / 2.6, 1) * 2.15;
      if (q < 2.6) for (let i = 0; i < 4; i++) { const m = esfera(.05, '#59c3ff', nube1.position.x + rnd(-.8, .8), 3.9, rnd(-1.4, 1.4), E, { emissive: '#1d7fd0', emissiveIntensity: .5 }); m.scale.y = 2; gotas.push(m); }
      for (let i = gotas.length - 1; i >= 0; i--) { gotas[i].position.y -= 6 * dt; if (gotas[i].position.y < .55) { E.remove(gotas[i]); gotas[i].geometry.dispose(); gotas.splice(i, 1); } }
      if (q > 2.6 && !gotas.length) { E.remove(nube1); regando = false; return false; }
    });
  };
  if (!previa) S.tocable(reg, regar);
  const bomba = G(E, 4.15, 0, 2.2); cil(.3, .36, .14, '#00695c', 0, .07, 0, bomba); cil(.17, .2, 1.05, '#12998a', 0, .64, 0, bomba); cil(.23, .23, .16, '#35c4b2', 0, 1.22, 0, bomba); const pico = cil(.07, .07, .5, '#12998a', -.34, .9, 0, bomba); pico.rotation.z = PI / 2; const palanca = caja(.82, .1, .1, '#35c4b2', .3, 1.45, 0, bomba, .03); palanca.rotation.z = .5;
  if (!previa) S.tocable(bomba, () => { salto(S, bomba, .25); regar(); });
  for (let i = 0; i < 26; i++) { const a = rnd(0, PI * 2), d = rnd(4, 5.2), x = Math.cos(a) * d, z = Math.sin(a) * d; if (Math.abs(x) < 3.8 && Math.abs(z) < 2.8) continue; flor(E, x, .09, z, rnd(.13, .2)); }
  const nubes = [nube(E, -4.6, 4.6, -3, 1), nube(E, 3.9, 5, -3.5, .8)];
  const astro = esfera(.55, '#ffd23a', 3.8, 4.6, -4.5, E, { emissive: '#ffb300', emissiveIntensity: .8 }); astro.castShadow = false;
  const bicho = G(E); [-1, 1].forEach(s => { const a = esfera(.14, '#ff7fbf', s * .12, 0, 0, bicho); a.scale.set(1, .15, .8); }); capsula(.03, .16, '#5a2c08', 0, 0, 0, bicho).rotation.x = PI / 2;
  S.tareas.push(t => { if (quieto) { bicho.position.set(-1, 2.2, 1); return; } nubes[0].position.x = -4.6 + Math.sin(t * .18) * 1.2; nubes[1].position.x = 3.9 + Math.cos(t * .15) * 1; bicho.position.set(Math.sin(t * .7) * 3, 2.4 + Math.sin(t * 2.1) * .35, Math.cos(t * .5) * 1.8); bicho.rotation.y = t * .7 + PI / 2; bicho.children[0].rotation.z = Math.sin(t * 22) * .8; bicho.children[1].rotation.z = -Math.sin(t * 22) * .8; });

  // Cambiar de espacio (pestañas sobre la escena) o previsualizar lo elegido en el formulario
  const pestanas = [...zona.querySelectorAll('[data-ver-tipo]')];
  pestanas.forEach(b => b.addEventListener('click', () => {
    tipo = b.dataset.verTipo; pestanas.forEach(o => o.setAttribute('aria-pressed', String(o === b))); dibujar();
  }));
  const form = previa && document.querySelector('[data-tipo-form]');
  if (form) form.addEventListener('change', e => {
    const marcados = n => [...form.querySelectorAll('input[name="' + n + '"]:checked')].map(c => c.value);
    cercas = marcados('cercas');
    tipo = marcados('diseno')[0] || tipo;
    dibujar();
  });
  const acciones = previa ? [['Centrar vista', S.restablecer]] : [['Regar', regar, host.dataset.shuarRegar], ['Centrar vista', S.restablecer]];
  if (urlPlantar) acciones.unshift(['+ Plantar', () => location.assign(urlPlantar), host.dataset.shuarPlantar]);
  botones(host, acciones);
}

/* ---------- bodega ---------- */
const enBodega = () => [...document.querySelectorAll('.bd-objeto[data-categoria]')].map(li => {
  const nombre = li.querySelector('.bd-nombre .etiqueta-espanol').textContent.trim(), c = li.dataset.categoria;
  const tipo = c === 'HERRAMIENTA' ? (/regader/i.test(nombre) ? 'regadera' : 'azadon')
    : c === 'SEMILLA' ? 'semillas' : c === 'ESQUEJE' || c === 'ESTACA' ? 'romero' : c === 'PLANTULA' ? 'menta' : c === 'ABONO' ? 'abono' : 'compost';
  const editar = li.querySelector('.bd-acciones a');
  return { li, nombre, tipo, rotulo: nombre.replace(/^semillas?\s+(de\s+)?/i, ''), cant: li.querySelector('.bd-cant').textContent.trim(), cat: li.querySelector('.bd-cat .etiqueta-espanol').textContent.trim(), url: editar && editar.getAttribute('href') };
});
function bodega(host) {
  const S = escenario(host, { cam: [0, 4.3, 12.4], mira: [0, 2.15, 0], giro: .8, fov: 33, aspecto: 1.55, etiqueta: 'Bodega 3D con los artículos en estantes. Toca un artículo para ver su cantidad; la lista de abajo tiene los mismos datos.' });
  const E = S.escena, info = host.parentElement.querySelector('.e3d-ficha');
  const tabla = new T.MeshStandardMaterial({ map: madera('#a9672d', '#5a3010'), roughness: .85 });
  caja(10.4, .3, 3.6, tabla, 0, -.16, 0, E);
  for (let i = 0; i < 16; i++) caja(.64, 4.8, .2, i % 2 ? '#8a5024' : '#955a2a', -4.95 + i * .66, 2.4, -1.45, E, .05);
  [-5.3, 5.3].forEach(x => { caja(.36, 5, .36, '#5a3010', x, 2.5, -1.25, E); caja(.36, 4.7, .36, '#5a3010', x, 2.35, 1.35, E); });
  const techo = G(E, 0, 5.05, -.2); caja(11.4, .26, 2.9, '#6b3710', 0, 0, 0, techo); for (let i = 0; i < 20; i++) caja(.54, .12, 3.05, i % 2 ? '#3f8f2a' : '#57a834', -5.45 + i * .574, .2, 0, techo, .04); techo.rotation.x = .1;
  caja(10.2, .18, 1.25, tabla, 0, 2.25, -.7, E);
  [-3.6, 0, 3.6].forEach(x => { const q = caja(.14, .8, .14, '#5a3010', x, 1.85, -1.05, E); q.rotation.x = .7; });
  tablilla(E, 2.9, .55, [['Bodega del huerto', .3, '#ffe27a', '#4a2000']], 0, 4.55, 1.2, '#9a5722', '#4d2609');
  const sitios = [[-3.9, 2.34, -.7], [-1.4, 2.34, -.7], [1.4, 2.34, -.7], [3.9, 2.34, -.7], [-3.9, 0, .55], [-1.4, 0, .55], [1.4, 0, .55], [3.9, 0, .55]];
  const todos = enBodega(), porPagina = sitios.length, paginas = Math.ceil(todos.length / porPagina);
  let pagina = 0, estante = null, puestos = [];
  const pintar = () => {
    if (estante) { E.remove(estante); puestos.forEach(S.quitar); }
    const actual = estante = G(E); puestos = [];
    todos.slice(pagina * porPagina, (pagina + 1) * porPagina).forEach((art, i) => {
      const [x, y, z] = sitios[i], g = G(actual, x, y, z), a = articulo(art.tipo, art.rotulo); g.add(a); a.scale.setScalar(art.tipo === 'azadon' ? .9 : 1.05);
      tablilla(g, 1.75, .36, [[art.nombre, .17, '#5a2c08']], 0, y ? -.02 : .24, y ? .66 : 1.25);
      const ins = tablilla(g, .52, .42, [[art.cant, .24, '#ffffff', '#1d5a10']], .7, y ? 1.3 : 1.45, .1, '#5cb52f', '#1d5a10');
      S.tocable(g, () => { salto(S, a, .35); confeti(S, x, y + 1.6, z + .5, 24); fichaArticulo(info, art); });
      puestos.push(g);
      S.tareas.push(t => { if (!actual.parent) return false; if (!quieto) ins.position.y = (y ? 1.3 : 1.45) + Math.sin(t * 2 + i) * .05; });
    });
  };
  pintar();
  estrella(.3, E, -4.3, 4.5, 1.2); estrella(.3, E, 4.3, 4.5, 1.2);
  const acciones = [['Centrar vista', S.restablecer]];
  if (paginas > 1) acciones.unshift(['Más artículos', () => { pagina = (pagina + 1) % paginas; pintar(); }]);
  botones(host, acciones);
}
function fichaArticulo(info, art) {
  ficha(info, art.nombre, ['Cantidad: ' + art.cant, art.cat], art.url, 'Editar');
  const eliminar = art.li.querySelector('.bd-acciones button[type="submit"]');
  if (!info || !eliminar) return;
  const b = document.createElement('button'); b.type = 'button'; b.className = 'btn btn-outline-danger btn-sm'; b.textContent = 'Eliminar';
  b.addEventListener('click', () => eliminar.click());
  info.appendChild(b);
}

/* ---------- montaje ---------- */
const hay = (() => { try { const c = document.createElement('canvas'); return !!(c.getContext('webgl2') || c.getContext('webgl')); } catch (e) { return false; } })();
async function montar() {
  if (!hay) { document.querySelectorAll('.e3d-zona').forEach(z => z.classList.add('e3d-fallo')); return; }
  try { await Promise.race([Promise.all([document.fonts.load('40px "Lilita One"'), document.fonts.load('800 30px Nunito')]), new Promise(k => setTimeout(k, 1500))]); } catch (e) {}
  document.querySelectorAll('[data-e3d]').forEach(h => {
    if (h.dataset.listo) return; h.dataset.listo = '1';
    try { ({ podio, huerto, bodega })[h.dataset.e3d](h); h.closest('.e3d-zona').classList.add('e3d-activa'); }
    catch (e) { console.error(e); h.closest('.e3d-zona').classList.add('e3d-fallo'); }
  });
}
window.E3D = { montar };
montar(); setTimeout(montar, 900);
})();
