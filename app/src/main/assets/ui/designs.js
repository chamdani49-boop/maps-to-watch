/* The 13 designs. Each one draws the phone screen and the watch face, so the two always match.
   The app shows them live, and watchface/make_design_faces.py exports the face layers from this same file. */
'use strict';
const Designs = (() => {
const TAU = Math.PI * 2, FACE_W = 410, FACE_H = 502, PHONE_W = 360;
let x, W, H;

// ---- drawing helpers ----
const rect = (a, b, c, d, f, r = 0) => { x.fillStyle = f; x.beginPath(); x.roundRect(a, b, c, d, r); x.fill(); };
const box = (a, b, c, d, s, l, r = 0) => { x.strokeStyle = s; x.lineWidth = l; x.beginPath(); x.roundRect(a, b, c, d, r); x.stroke(); };
const circ = (a, b, r, f) => { x.fillStyle = f; x.beginPath(); x.arc(a, b, r, 0, TAU); x.fill(); };
const ring = (a, b, r, s, l) => { x.strokeStyle = s; x.lineWidth = l; x.beginPath(); x.arc(a, b, r, 0, TAU); x.stroke(); };
const arc = (a, b, r, from, to, s, l) => { x.strokeStyle = s; x.lineWidth = l; x.lineCap = 'round'; x.beginPath(); x.arc(a, b, r, from, to); x.stroke(); };
const poly = (p, f) => { x.fillStyle = f; x.beginPath(); p.forEach((q, i) => i ? x.lineTo(...q) : x.moveTo(...q)); x.closePath(); x.fill(); };
const line = (p, s, l) => { x.strokeStyle = s; x.lineWidth = l; x.lineCap = x.lineJoin = 'round'; x.beginPath(); p.forEach((q, i) => i ? x.lineTo(...q) : x.moveTo(...q)); x.stroke(); };
const vg = (a, b, ...c) => { const g = x.createLinearGradient(0, a, 0, b); c.forEach((k, i) => g.addColorStop(i / (c.length - 1), k)); return g; };
/** Text that shrinks to fit, then loses its end, so a long road name never runs off the screen. */
function txt(t, a, b, size, f, c, al = 'center', max = 0) {
  const set = s => { x.font = f.replace('$', s + 'px'); return x.measureText(t).width; };
  let s = size, w = set(s);
  if (max && w > max) { s = Math.max(size * .62, size * max / w); w = set(s); while (w > max && t.length > 2) { t = t.replace(/.…?$/u, '…'); w = x.measureText(t).width; } }
  x.fillStyle = c; x.textAlign = al; x.textBaseline = 'alphabetic'; x.fillText(t, a, b);
}

// ---- turns ----
const isLeft = n => n === 'left' || n === 'slight_left';
/** The turn sign, centred on cx, cy. s = size, l = line width. */
function turn(n, cx, cy, s, l, col) {
  x.save(); x.translate(cx, cy); if (isLeft(n)) x.scale(-1, 1);
  x.strokeStyle = x.fillStyle = col; x.lineWidth = l; x.lineCap = x.lineJoin = 'round';
  const go = (...p) => { x.beginPath(); p.forEach((q, i) => i ? x.lineTo(q[0] * s, q[1] * s) : x.moveTo(q[0] * s, q[1] * s)); x.stroke(); };
  if (n === 'arrive') {
    x.lineWidth = Math.min(l, s * .1); go([-.28, .5], [-.28, -.45]);
    x.beginPath(); [[-.28, -.45], [.42, -.45], [.22, -.18], [.42, .09], [-.28, .09]].forEach((q, i) => i ? x.lineTo(q[0] * s, q[1] * s) : x.moveTo(q[0] * s, q[1] * s)); x.closePath(); x.fill(); x.stroke();
  } else if (n === 'left' || n === 'right') {
    x.beginPath(); x.moveTo(-.36 * s, .5 * s); x.lineTo(-.36 * s, .02 * s); x.quadraticCurveTo(-.36 * s, -.2 * s, -.14 * s, -.2 * s); x.lineTo(.44 * s, -.2 * s); x.stroke();
    go([.18, -.46], [.44, -.2], [.18, .06]);
  } else if (n === 'slight_left' || n === 'slight_right') {
    go([-.24, .5], [-.24, .14], [.3, -.4]); go([-.06, -.42], [.32, -.42], [.32, -.04]);
  } else if (n === 'u_turn') {
    x.beginPath(); x.moveTo(-.32 * s, .5 * s); x.lineTo(-.32 * s, -.12 * s); x.arc(-.02 * s, -.12 * s, .3 * s, Math.PI, 0); x.lineTo(.28 * s, .3 * s); x.stroke();
    go([.06, .12], [.28, .34], [.5, .12]);
  } else if (n === 'roundabout') {
    x.beginPath(); x.arc(0, -.06 * s, .27 * s, Math.PI * .5, Math.PI * 1.98); x.stroke(); go([0, .21], [0, .5]); go([.08, -.12], [.27, .06], [.46, -.14]);
  } else if (n === 'unknown') {
    x.beginPath(); x.arc(0, -.2 * s, .24 * s, Math.PI * 1.05, Math.PI * .28); x.quadraticCurveTo(0, .06 * s, 0, .2 * s); x.stroke(); go([0, .46], [0, .47]);
  } else { go([0, .5], [0, -.42]); go([-.3, -.14], [0, -.44], [.3, -.14]); }
  x.restore();
}
/** Where the road goes after the turn, as steps from the turn point (y up is negative). Null means straight on. */
const EXIT = { right: [1, -.12], left: [-1, -.12], slight_right: [.75, -.75], slight_left: [-.75, -.75], u_turn: [.5, .7], roundabout: [.9, -.35] };
const DOTS = {
  right: ['.....1...', '.....11..', '.1111111.', '111111111', '11111111.', '11...11..', '11...1...', '11.......', '11.......'],
  slight_right: ['...111111', '....11111', '.....1111', '....11111', '...111.11', '..111...1', '.111.....', '.11......', '.11......'],
  straight: ['....1....', '...111...', '..11111..', '.1111111.', '...111...', '...111...', '...111...', '...111...', '...111...'],
  u_turn: ['.11111...', '1111111..', '11...11..', '11...11..', '11...11..', '11.111111', '11..1111.', '11...11..', '11.......'],
  roundabout: ['..1111...', '.111111..', '11....11.', '11..11111', '11...111.', '.11...1..', '..111....', '...11....', '...11....'],
  unknown: ['..11111..', '.11...11.', '......11.', '.....11..', '....11...', '....11...', '.........', '....11...', '....11...'],
  arrive: ['111111111', '11..11..1', '1..11..11', '11..11..1', '1..11..11', '111111111', '1........', '1........', '1........'],
};
function dotTurn(n, X, Y, c, r, col) {
  const flip = isLeft(n), rows = DOTS[n.replace('left', 'right')] || DOTS.straight;
  rows.forEach((row, j) => [...row].forEach((v, i) => { if (v === '1') circ(X + (flip ? 8 - i : i) * c, Y + j * c, r, col); }));
}
const icon = n => n === 'idle' ? 'straight' : n;

// ---- a few shared scenes ----
const trip = (s, y, f, c1, c2, k = 1, q = 36) => {
  if (!s.eta && !s.left) return;
  txt(s.eta, q, y, 34 * k, f, c1, 'left'); if (s.eta) txt('arrive', q, y + 24, 17, f, c2, 'left');
  txt(s.left, 360 - q, y, 34 * k, f, c1, 'right'); if (s.left) txt('left', 360 - q, y + 24, 17, f, c2, 'right');
};
function rider(cx, y, k) {
  const g = x.createRadialGradient(cx, y + 8 * k, 10 * k, cx, y + 8 * k, 78 * k); g.addColorStop(0, 'rgba(108,98,255,.75)'); g.addColorStop(1, 'rgba(108,98,255,0)');
  x.fillStyle = g; x.fillRect(cx - 80 * k, y - 72 * k, 160 * k, 160 * k);
  const tip = [cx, y - 46 * k], L = [cx - 46 * k, y + 32 * k], R = [cx + 46 * k, y + 32 * k], M = [cx, y - 8 * k];
  poly([tip, L, M], '#fff'); poly([tip, R, M], '#d6d4fc'); poly([L, M, R, [cx, y + 15 * k]], '#9692f6');
}
/** Night road between top and bottom. The lane bends into the turn only when it is close. */
function nightRoad(top, bottom, n, close, run, posts) {
  const cx = W / 2, V = '108,98,255', at = (a, b, y) => a + (b - a) * (y - top) / (bottom - top), lt = W * .035, lb = W * .17;
  const fade = (c, a0, a1) => vg(top, bottom, `rgba(${c},${a0})`, `rgba(${c},${a1})`);
  poly([[cx - W * .1, top], [cx + W * .1, top], [cx + W * .72, bottom], [cx - W * .72, bottom]], fade('42,42,56', 0, 1));
  for (const s of [-1, 1]) poly([[cx + s * W * .1, top], [cx + s * W * .108, top], [cx + s * W * .75, bottom], [cx + s * W * .7, bottom]], fade(V, .05, 1));
  if (posts) for (let i = 0; i < 7; i++) { const z = ((i + (run * 1.6) % 1) / 7) ** 2.4, y = top + (bottom - top) * z; for (const s of [-1, 1]) { const px = cx + s * at(W * .12, W * .84, y), h = 2 + 34 * z; x.fillStyle = `rgba(180,174,255,${.15 + .75 * z})`; x.fillRect(px - 1 - z * 2, y - h, 2 + z * 4, h); } }
  const e = close && EXIT[n], y0 = e ? top + (bottom - top) * .16 : top, hw = at(lt, lb, y0);
  poly([[cx - hw, y0], [cx + hw, y0], [cx + lb, bottom], [cx - lb, bottom]], fade(V, e || n === 'arrive' ? 1 : .05, 1));
  if (e) { x.lineJoin = 'miter'; const far = [cx + e[0] * W * .62, y0 + hw + e[1] * W * (n === 'u_turn' ? .16 : .24)]; if (n === 'u_turn') { line([[cx, y0 + hw], [cx + W * .24, y0 + hw], [cx + W * .26, far[1] + 26]], `rgb(${V})`, hw * 1.5); poly([[cx + W * .19, far[1] + 24], [cx + W * .33, far[1] + 24], [cx + W * .26, far[1] + 52]], `rgb(${V})`); } else line([[cx, y0 + hw], far], `rgb(${V})`, hw * 1.7); }
  if (n === 'arrive') { const p = W * .05; x.fillStyle = '#ff8c32'; x.beginPath(); x.arc(cx, top, p, Math.PI * .85, Math.PI * 2.15); x.lineTo(cx, top + p * 2.1); x.closePath(); x.fill(); circ(cx, top, p * .42, '#fff'); }
}
function laneLight(top, bottom, run) {
  const cx = W / 2, at = y => W * .035 + W * .135 * (y - top) / (bottom - top);
  for (let i = 0; i < 2; i++) { const z = 1 - ((i / 2 + run * .5) % 1), y = top + (bottom - top) * z, y2 = Math.min(bottom, y + (bottom - top) * .3 * (.25 + z)); x.globalAlpha = .6 * Math.sin(Math.PI * z); poly([[cx - at(y), y], [cx + at(y), y], [cx + at(y2), y2], [cx - at(y2), y2]], vg(y, y2, 'rgba(225,222,255,0)', 'rgba(225,222,255,1)', 'rgba(225,222,255,0)')); }
  x.globalAlpha = 1;
}
function hills(list) {
  for (const [X, Y, n, g, q] of list) for (let i = n; i > 0; i--) {
    x.beginPath(); for (let a = 0; a <= TAU + .01; a += .12) { const r = i * g * (1 + .16 * Math.sin(a * 3 + q) + .1 * Math.sin(a * 5 + q * 2)), A = X + Math.cos(a) * r, B = Y + Math.sin(a) * r * .86; a ? x.lineTo(A, B) : x.moveTo(A, B); }
    x.closePath(); x.fillStyle = ['#0f5a64', '#0d515c'][i % 2]; x.fill(); x.strokeStyle = i % 4 ? '#2f8b90' : '#62bcb8'; x.lineWidth = i % 4 ? 1.6 : 3; x.stroke();
  }
}
function route(n, X, y0, y1, l, reach) {
  const O = '#ff8a1f', e = EXIT[n], p = [[X, y0], [X - 12, (y0 + y1) / 2 + 20], [X, y1]];
  if (e) p.push([X + e[0] * reach, y1 + e[1] * reach * .7]); else if (n !== 'arrive') p.push([X, y1 - reach * .35]);
  line(p, '#06333b', l + 10); line(p, O, l);
  if (n === 'arrive') { circ(X, y1, l * 1.3, '#fff'); circ(X, y1, l * .7, O); }
  else { const b = p[p.length - 1], a = p[p.length - 2], t = Math.atan2(b[1] - a[1], b[0] - a[0]), c = Math.cos(t), s = Math.sin(t), k = l * 1.35; poly([[b[0] + c * k * 1.3, b[1] + s * k * 1.3], [b[0] - s * k, b[1] + c * k], [b[0] + s * k, b[1] - c * k]], O); }
  circ(X, y0, l * 1.25, '#fff'); circ(X, y0, l * .75, '#1f7bff');
}
function tulip(n, X, Y, S, c) {
  x.save(); x.translate(X, Y); if (isLeft(n)) x.scale(-1, 1);
  const e = EXIT[n.replace('left', 'right')], thin = S * .035, fat = S * .09;
  if (n === 'roundabout') { line([[0, .5 * S], [0, .16 * S]], c, fat); ring(0, 0, .16 * S, c, thin * 1.6); line([[-.15 * S, -.04 * S], [-.44 * S, -.16 * S]], c, thin); line([[0, -.16 * S], [0, -.48 * S]], c, thin); line([[.15 * S, -.04 * S], [.4 * S, -.14 * S]], c, fat); }
  else {
    line([[0, .02 * S], [-.42 * S, -.12 * S]], c, thin); if (n !== 'straight') line([[0, 0], [.06 * S, -.48 * S]], c, thin);
    line([[0, .5 * S], [0, 0]], c, fat);
    if (n === 'arrive') { line([[0, 0], [0, -.3 * S]], c, fat); rect(-.2 * S, -.52 * S, .4 * S, .24 * S, '#fff'); for (let i = 0; i < 4; i++) for (let j = 0; j < 3; j++) if ((i + j) % 2) rect(-.2 * S + i * .1 * S, -.52 * S + j * .08 * S, .1 * S, .08 * S, c); box(-.2 * S, -.52 * S, .4 * S, .24 * S, c, 3); }
    else if (n === 'unknown') txt('?', .24 * S, -.1 * S, S * .4, '700 $ "Courier Prime"', c);
    else if (n === 'u_turn') line([[0, 0], [.24 * S, 0], [.24 * S, .22 * S]], c, fat);
    else line([[0, 0], e ? [e[0] * .4 * S, e[1] * .4 * S - (e[1] > -.2 ? .1 * S : 0)] : [0, -.36 * S]], c, fat);
  }
  if (n !== 'arrive' && n !== 'unknown') { const [a, b, t] = n === 'u_turn' ? [.24, .36, Math.PI / 2] : n === 'right' || n === 'left' ? [.54, -.2, -.35] : n === 'roundabout' ? [.54, -.2, -.38] : e ? [.38, -.38, -Math.PI / 4] : [0, -.5, -Math.PI / 2]; x.translate(a * S, b * S); x.rotate(t); poly([[.05 * S, 0], [-.15 * S, -.13 * S], [-.15 * S, .13 * S]], c); }
  x.restore(); circ(X, Y + .5 * S, S * .09, c);
}
const flower = (X, Y, r, a) => { for (let i = 0; i < 8; i++) { const q = a + i * TAU / 8; circ(X + Math.cos(q) * r * .62, Y + Math.sin(q) * r * .62, r * .36, i % 2 ? '#ff5fa2' : '#fff'); } circ(X, Y, r * .42, '#ffd21c'); circ(X, Y, r * .2, '#d3182c'); };
const scallops = (y, down) => { for (let i = 0; i < W / 30 + 1; i++) { x.fillStyle = i % 2 ? '#ffd21c' : '#ff7a1a'; x.beginPath(); x.arc(i * 30, y, 19, down ? 0 : Math.PI, down ? Math.PI : TAU); x.fill(); circ(i * 30, y + (down ? 7 : -7), 5, '#0a8a4a'); } };
function sunset(h, R) {
  const cx = W / 2; rect(0, 0, W, h, vg(0, h, '#12042e', '#5a0f7a', '#ff3d8b'));
  x.save(); x.beginPath(); x.rect(0, 0, W, h); x.clip(); circ(cx, h - 30, R, vg(h - 30 - R, h, '#ffe14d', '#ff5a5a')); for (let i = 0; i < 6; i++) rect(cx - R, h - R * .75 + i * R * .15, R * 2, 3 + i * 1.6, '#a01f80'); x.restore();
  poly([[0, h], [0, h - 60], [W * .13, h - 95], [W * .24, h - 30], [W * .32, h]], '#1b0638'); poly([[W, h], [W, h - 80], [W * .88, h - 110], [W * .76, h - 34], [W * .68, h]], '#1b0638');
  rect(0, h, W, H - h, vg(h, H, '#1b0040', '#07001a')); for (let i = -9; i < 10; i++) line([[cx + i * 16, h], [cx + i * 105, H]], '#1fe5ff', 1.6); line([[0, h], [W, h]], '#ff7ae0', 3);
}
const floorLines = (h, run) => { for (let i = 0; i < 9; i++) { const z = ((i + run) % 9 / 9) ** 2.4; line([[0, h + (H - h) * z], [W, h + (H - h) * z]], '#1fe5ff', 1 + 2 * z); } };
const neon = (n, X, Y, S, l) => { x.save(); x.shadowColor = '#1fe5ff'; x.shadowBlur = 26; turn(n, X, Y, S, l, '#1fe5ff'); x.restore(); turn(n, X, Y, S, l * .42, '#fff'); };
function radarScreen(cx, cy, R) { for (let i = 1; i < 5; i++) ring(cx, cy, R * i / 4, '#1c6b50', 2); line([[cx - R, cy], [cx + R, cy]], '#17553f', 1.5); line([[cx, cy - R], [cx, cy + R]], '#17553f', 1.5); }
function radarRoute(n, cx, cy, by, R, l) {
  const C = '#4dffb0', e = EXIT[n]; line([[cx, cy], [cx, by]], C, l);
  if (e) { const k = R * .36, b = [cx + e[0] * k, by + (Math.abs(e[1]) < .2 ? 0 : e[1] * k)], t = Math.atan2(b[1] - by, b[0] - cx); line([[cx, by], b], C, l); x.save(); x.translate(...b); x.rotate(t); poly([[24, 0], [-4, -15], [-4, 15]], C); x.restore(); }
  ring(cx, by, 16, C, 3); circ(cx, by, 8, n === 'arrive' ? '#ffb347' : '#fff'); poly([[cx, cy - 20], [cx + 15, cy + 15], [cx, cy + 7], [cx - 15, cy + 15]], '#fff');
}
const ANGLE = { right: .2, left: -.2, slight_right: .11, slight_left: -.11, u_turn: .27, roundabout: .25 };
const needleAngle = n => (ANGLE[n] || 0) * TAU;
function dial(cx, cy, R) {
  const Br = '#e7b866', Q = '#fff6e6'; circ(cx, cy, R, Br); circ(cx, cy, R - 7, '#5c1224');
  for (let i = 0; i < 60; i++) { const a = i * TAU / 60, l = i % 5 ? 8 : 20; line([[cx + Math.sin(a) * (R - 14), cy - Math.cos(a) * (R - 14)], [cx + Math.sin(a) * (R - 14 - l), cy - Math.cos(a) * (R - 14 - l)]], i % 5 ? '#c99aa3' : Q, i % 5 ? 2 : 5); }
}
function needle(cx, cy, R, a) { const Br = '#e7b866'; x.save(); x.translate(cx, cy); x.rotate(a); poly([[-9, 30], [9, 30], [4, -R + 48], [0, -R + 30], [-4, -R + 48]], Br); poly([[-20, -R + 74], [20, -R + 74], [0, -R + 30]], Br); x.restore(); circ(cx, cy, 15, Br); circ(cx, cy, 6, '#5c1224'); }
const G = 6, block = (a, b, c, d, k) => { x.fillStyle = k; x.fillRect(Math.round(a / G) * G, Math.round(b / G) * G, Math.max(G, Math.round(c / G) * G), Math.max(G, Math.round(d / G) * G)); };
function city(h) {
  rect(0, 0, W, h, '#5ec8ff'); for (const [a, b] of [[40, h * .66], [250, h * .74]]) { block(a, b, 84, 18, '#fff'); block(a + 18, b - 12, 42, 12, '#fff'); }
  for (let i = 0; i < W / 42; i++) { const q = [42, 78, 54, 96, 60, 36][i % 6]; block(i * 42, h - q, 42, q, ['#3568b8', '#2a559c'][i % 2]); for (let j = 0; j < q / 24 - 1; j++) block(i * 42 + 12, h - q + 12 + j * 24, 6, 6, '#ffe45c'); }
}
function track(h, k, run, over = H - h) { for (let y = h; y < H; y += G) { const z = (y - h) / (H - h), e = Math.floor(7 / (z + .13) + run * 7) % 2 === 0, c = W / 2 + k * Math.max(0, 1 - (y - h) / over) ** 2 * W * .7, q = W * (.05 + .5 * z), r = (a, w, f) => { x.fillStyle = f; x.fillRect(Math.round(a), y, Math.round(w), G); }; r(0, W, e ? '#3fbf4a' : '#2fa53c'); r(c - q * 1.16, q * 2.32, e ? '#fff' : '#e3262e'); r(c - q, q * 2, '#55565f'); if (e) r(c - q * .04, q * .08, '#fff'); } }
const BIKE = ['....rr....', '...rrrr...', '...rkkr...', '..bbbbbb..', '.bbbbbbbb.', '.bybbbbyb.', '..kkkkkk..', '...krrk...', '....kk....', '....kk....', '....kk....'], BIKE_COLOURS = { r: '#e3262e', k: '#15151c', b: '#2438c8', y: '#ffe45c' };
const bike = (cx, y, g) => BIKE.forEach((R, j) => [...R].forEach((v, i) => { if (BIKE_COLOURS[v]) { x.fillStyle = BIKE_COLOURS[v]; x.fillRect(cx - 5 * g + i * g, y + j * g, g + .5, g + .5); } }));
const bend = n => (EXIT[n] ? Math.sign(EXIT[n][0]) * (n.startsWith('slight') ? .5 : 1) : 0);

// ---- fonts ----
const FIG = '700 $ Figtree', BAR = '700 $ "Barlow Semi Condensed"', SAI = '700 $ "Saira Condensed"', OVE = '800 $ Overpass', DOT = '900 $ Doto', ORB = '800 $ Orbitron', COU = '700 $ "Courier Prime"', B61 = '700 $ "B612 Mono"', ANT = '400 $ Anton', BUN = '400 $ Bungee', JOS = '700 $ "Josefin Sans"', CHI = '800 $ Chivo', PIX = '400 $ "Press Start 2P"';

/* Face layout: bg() is the fixed picture. layers change with the turn ("turn"), how close it is ("stage") or both.
   anim has 10 pictures, one for each second. num, unit and clock are drawn by the watch from number pictures.
   Layers, anim and the number area must not overlap each other. */
const LIST = [
{ id: 'cockpit', name: 'Cockpit', line: 'A sports bike dashboard. The ring fills as you get closer.', font: SAI, ui: { b: '#0b0b10', f: '#fff', c: '#1e1e28', a: '#6c62ff', t: '#fff' },
  phone(s) {
    rect(0, 0, W, H, '#0b0b10'); const cy = 236, a0 = TAU * .375, all = TAU * .75;
    txt(s.idle ? 'Ready to ride' : 'Navigating', 30, 62, 21, SAI, '#fff', 'left');
    arc(180, cy, 146, a0, a0 + all, '#2c2c38', 14); if (!s.idle) { x.globalAlpha = .3; arc(180, cy, 146, a0, a0 + all * s.close, '#6c62ff', 26); x.globalAlpha = 1; arc(180, cy, 146, a0, a0 + all * s.close, '#8b83ff', 14); }
    watch('night', s, 180 - 78, cy - 95, 156); txt(s.road, 180, 446, 38, SAI, '#fff', 'center', 310);
    if (!s.idle) { turn(s.turn, 82, 528, 62, 12, s.turn === 'arrive' ? '#ff8c32' : '#a49dff'); txt(s.num, 200, 552, 76, SAI, '#fff', 'center', 150); txt(s.unit, 270, 552, 26, SAI, '#cfcde2', 'left', 70); }
    if (s.eta || s.left) rect(30, H - 122, 300, 2, '#33333f'); trip(s, H - 74, SAI, '#fff', '#b4b2c8', 1.1);
  },
  face: {
    bg() { rect(0, 0, W, H, '#0b0b10'); arc(205, 251, 186, TAU * .375, TAU * 1.125, '#2c2c38', 18); txt(':', 205, 442, 44, SAI, '#cfcde2'); },
    layers: [{ r: [0, 40, 410, 370], by: 'stage', d(n, g) { const k = { far: .2, ahead: .55, close: .9, go: .08 }[g]; if (n !== 'idle' && k) arc(205, 251, 186, TAU * .375, TAU * (.375 + .75 * k), '#8b83ff', 18); } },
      { r: [145, 92, 120, 110], by: 'turn', d(n) { turn(icon(n), 205, 147, 84, 17, n === 'arrive' ? '#ff8c32' : n === 'idle' ? '#4a4a5a' : '#a49dff'); } }],
    num: { cx: 205, y: 208, cw: 62, ch: 104, size: 118, f: SAI, c: '#fff' }, unit: { r: [100, 206, 210, 148], y: 344, size: 32, f: SAI, c: '#cfcde2' }, clock: { cx: 205, y: 404, cw: 24, ch: 46, size: 44, f: SAI, c: '#cfcde2' },
  } },
{ id: 'glass', name: 'Glass cards', line: 'Clean see-through cards. The easiest to understand.', font: FIG, ui: { b: '#1b1656', f: '#fff', c: '#ffffff24', a: '#8b83ff', t: '#120f38' },
  phone(s) {
    const g = x.createRadialGradient(306, 60, 0, 306, 60, 600), card = (y, h) => { rect(20, y, 320, h, '#ffffff1c', 26); box(20, y, 320, h, '#ffffff3d', 1, 26); };
    g.addColorStop(0, '#5a50e8'); g.addColorStop(.32, '#2b2580'); g.addColorStop(.75, '#120f38'); rect(0, 0, W, H, g);
    txt(s.idle ? 'Ready to ride' : 'Navigating', 24, 78, 28, FIG, '#fff', 'left'); card(100, 200); watch('glass', s, 38, 118, 134);
    turn(s.turn, 258, 158, 62, 11, s.turn === 'arrive' ? '#ffb27a' : '#fff'); txt(s.num, 258, 248, 58, FIG, '#fff', 'center', 140); txt(s.unit, 258, 276, 19, FIG, '#dedcf5');
    card(316, 92); txt(s.idle ? 'Start any route in Google Maps' : 'Next road', 40, 348, 16, FIG, '#dedcf5', 'left', 280); txt(s.road, 40, 384, 27, FIG, '#fff', 'left', 280);
    if (s.eta || s.left) { card(424, 116); trip(s, 470, FIG, '#fff', '#d3d1ee', .85, 40); rect(40, 516, 280, 9, '#ffffff2e', 5); rect(40, 516, Math.max(9, 280 * s.p), 9, '#fff', 5); }
  },
  face: {
    bg() { const g = x.createRadialGradient(350, 40, 0, 350, 40, 560); g.addColorStop(0, '#5a50e8'); g.addColorStop(.4, '#2b2580'); g.addColorStop(1, '#120f38'); rect(0, 0, W, H, g); for (const [y, h] of [[62, 232], [310, 112]]) { rect(26, y, 358, h, '#ffffff1c', 44); box(26, y, 358, h, '#ffffff4d', 2, 44); } txt(':', 205, 388, 62, FIG, '#fff'); },
    layers: [{ r: [44, 112, 120, 130], by: 'turn', d(n) { turn(icon(n), 106, 176, 92, 17, n === 'arrive' ? '#ffb27a' : n === 'idle' ? '#8a84d0' : '#fff'); } }],
    num: { cx: 272, y: 112, cw: 57, ch: 92, size: 92, f: FIG, c: '#fff' }, unit: { r: [178, 106, 196, 152], y: 246, size: 30, f: FIG, c: '#dedcf5' }, clock: { cx: 205, y: 332, cw: 44, ch: 66, size: 66, f: FIG, c: '#fff' },
  } },
{ id: 'night', name: 'Night road', line: 'Your first face: a glowing violet road that bends at the turn.', font: BAR, ui: { b: '#000', f: '#fff', c: '#17152e', a: '#6c62ff', t: '#fff' },
  phone(s) {
    rect(0, 0, W, H, '#000'); nightRoad(292, H, s.turn, s.near, s.run, true); laneLight(s.near ? 350 : 292, H, s.run); rider(180, H - 250, 1);
    rect(22, 56, 90, 90, '#000', 23); box(24, 58, 86, 86, '#fff', 4, 22); turn(s.turn, 67, 101, 48, 9, s.turn === 'arrive' ? '#ff8c32' : '#a49dff');
    txt(s.num, 128, 128, 80, BAR, '#fff', 'left', 140); txt(s.unit, 136 + x.measureText(s.num).width, 128, 26, BAR, '#d6d4ea', 'left', 90); txt(s.road, 24, 188, 29, BAR, '#fff', 'left', 312);
    if (s.eta || s.left) { rect(20, H - 104, 320, 80, '#0e0d1c', 30); box(20, H - 104, 320, 80, '#4a43b8', 1.5, 30); trip(s, H - 64, BAR, '#fff', '#b4b2c8', .9, 44); }
  },
  // Drawn like NavNight.bin, which is made by watchface/make_night_face.py.
  face: { ready: 'NavNight',
    bg() { rect(0, 0, W, H, '#000'); txt(':', 205, 474, 38, FIG, '#969696'); },
    layers: [{ r: [0, 164, 410, 270], by: 'both', d(n, g) { nightRoad(164, 500, icon(n), g === 'close', 0, false); rider(205, 340, 1.35); rect(0, 420, W, 82, vg(420, 502, '#0000', '#000')); } },
      { r: [38, 40, 100, 100], by: 'turn', d(n) { box(40, 42, 96, 96, n === 'idle' ? '#5a5a64' : '#fff', 4, 28); if (n !== 'idle') turn(n, 88, 90, 56, 10, n === 'arrive' ? '#ff8c32' : '#887eff'); } }],
    num: { cx: 260, y: 34, cw: 54, ch: 88, size: 86, f: FIG, c: '#fff' }, unit: { r: [152, 34, 216, 122], y: 149, size: 26, f: FIG, c: '#969696' }, clock: { cx: 205, y: 440, cw: 30, ch: 48, size: 38, f: FIG, c: '#969696' },
  } },
{ id: 'sign', name: 'Road sign', line: 'The big green board above the highway.', font: OVE, ui: { b: '#0a5c36', f: '#fff', c: '#0a7a45', a: '#fff', t: '#0a5c36' },
  phone(s) {
    const g = '#0a7a45'; rect(0, 0, W, H, vg(0, 520, '#12263f', '#e08a5b')); poly([[150, 470], [210, 470], [560, H], [-200, H]], '#33363d');
    for (let i = 0; i < 6; i++) { const z = ((i + s.run) % 6 / 6) ** 2.2, y = 470 + (H - 470) * z; poly([[178 - 7 * z, y], [182 + 7 * z, y], [183 + 9 * z, y + 8 + 50 * z], [177 - 9 * z, y + 8 + 50 * z]], '#fff'); }
    rect(0, 470, W, 3, '#e6b08a'); rect(40, 60, 12, 420, '#7d828c'); rect(308, 60, 12, 420, '#7d828c'); rect(0, 72, W, 14, '#9aa0aa');
    rect(16, 52, 328, 312, g, 24); box(25, 61, 310, 294, '#fff', 5, 17); turn(s.turn, 92, 160, 96, 21, '#fff'); txt(s.num, 244, 182, 84, OVE, '#fff', 'center', 158); txt(s.unit, 244, 216, 28, OVE, '#fff'); rect(44, 248, 272, 4, '#fff'); txt(s.road, 180, 308, 36, OVE, '#fff', 'center', 276);
    if (s.eta || s.left) { rect(28, 384, 304, 84, '#1450a8', 14); box(34, 390, 292, 72, '#fff', 3, 10); trip(s, 424, OVE, '#fff', '#dfe9ff', .82, 50); }
  },
  face: {
    bg() { rect(0, 0, W, H, '#04130c'); rect(14, 14, 382, 474, '#0a7a45', 78); box(27, 27, 356, 448, '#fff', 7, 66); rect(60, 320, 290, 5, '#fff'); txt(':', 205, 412, 64, OVE, '#fff'); },
    layers: [{ r: [44, 96, 138, 190], by: 'turn', d(n) { x.globalAlpha = n === 'idle' ? .45 : 1; turn(icon(n), 110, 190, 100, 22, '#fff'); x.globalAlpha = 1; } }],
    num: { cx: 278, y: 126, cw: 52, ch: 92, size: 82, f: OVE, c: '#fff' }, unit: { r: [190, 120, 176, 148], y: 254, size: 34, f: OVE, c: '#fff' }, clock: { cx: 205, y: 356, cw: 40, ch: 66, size: 64, f: OVE, c: '#fff' },
  } },
{ id: 'dots', name: 'Dot matrix', line: 'Only dots. They turn red near the turn.', font: DOT, ui: { b: '#000', f: '#fff', c: '#1d1d1d', a: '#ff2a2a', t: '#fff' },
  phone(s) {
    rect(0, 0, W, H, '#000'); for (let a = 8; a < W; a += 16) for (let b = 8; b < H; b += 16) circ(a, b, 1.4, '#3a3a3a');
    dotTurn(s.turn, 52, 72, 32, 13.2, s.near ? '#ff2a2a' : '#fff'); txt(s.num.replace('.', ' '), 180, 500, 170, DOT, '#fff', 'center', 320); if (s.far) circ(180, 488, 12, '#fff'); txt(s.unit, 180, 540, 36, DOT, '#fff');
    if (!s.idle) for (let i = 0; i < 19; i++) circ(27 + i * 17, 574, 6, i / 19 < s.p ? '#ff2a2a' : '#3d3d3d'); txt(s.road, 180, 622, 32, DOT, '#fff', 'center', 320); trip(s, H - 74, DOT, '#fff', '#c4c4c4');
  },
  face: {
    bg() { rect(0, 0, W, H, '#000'); for (let i = 0; i < 10; i++) circ(115 + i * 20, 416, 5.5, '#444'); txt(':', 205, 470, 44, DOT, '#fff'); },
    layers: [{ r: [120, 46, 170, 170], by: 'both', d(n, g) { dotTurn(icon(n), 133, 59, 18, 7.4, n === 'idle' ? '#4a4a4a' : g === 'close' ? '#ff2a2a' : '#fff'); } }],
    anim: { r: [105, 406, 200, 20], d(i) { for (let k = 0; k <= i; k++) circ(115 + k * 20, 416, 5.5, '#ff2a2a'); } },
    num: { cx: 205, y: 228, cw: 88, ch: 122, size: 138, f: DOT, c: '#fff' }, unit: { r: [60, 226, 290, 174], y: 388, size: 36, f: DOT, c: '#fff' }, clock: { cx: 205, y: 436, cw: 27, ch: 40, size: 44, f: DOT, c: '#fff' },
  } },
{ id: 'neon', name: 'Neon sunset', line: 'An 80s night drive with a rushing floor.', font: ORB, ui: { b: '#1b0040', f: '#fff', c: '#3a0a5e', a: '#ff7ae0', t: '#1b0040' },
  phone(s) {
    const h = 460; sunset(h, 112); floorLines(h, s.run * 1.5); neon(s.turn, 180, 122, 130, 25); txt(s.num, 180, 264, 82, ORB, '#fff', 'center', 300); txt(s.unit, 180, 298, 25, ORB, '#fff');
    rect(20, 500, 320, 64, '#07001a', 14); box(20, 500, 320, 64, '#ff7ae0', 2.5, 14); txt(s.road, 180, 541, 25, ORB, '#fff', 'center', 290); if (s.eta || s.left) { rect(20, H - 112, 320, 84, '#07001a', 14); trip(s, H - 72, ORB, '#fff', '#d9c6ff', .78); }
  },
  face: {
    bg() { sunset(330, 84); rect(130, 410, 150, 58, '#07001a', 14); txt(':', 205, 453, 38, ORB, '#fff'); },
    layers: [{ r: [28, 50, 150, 160], by: 'turn', d(n) { if (n === 'idle') turn('straight', 106, 130, 88, 10, '#8a5aa8'); else neon(n, 106, 130, 88, 18); } }],
    anim: { r: [0, 332, 410, 74], d(i) { x.save(); x.beginPath(); x.rect(0, 334, 410, 72); x.clip(); for (let k = 0; k < 6; k++) { const z = ((k + i / 10) / 6) ** 1.8, y = 334 + 72 * z; rect(0, y, W, 2, '#1fe5ff'); } x.restore(); } },
    num: { cx: 280, y: 78, cw: 56, ch: 74, size: 66, f: ORB, c: '#fff' }, unit: { r: [186, 76, 188, 118], y: 186, size: 27, f: ORB, c: '#fff' }, clock: { cx: 205, y: 416, cw: 28, ch: 46, size: 36, f: ORB, c: '#fff' },
  } },
{ id: 'rally', name: 'Rally roadbook', line: 'The paper roll Dakar riders follow.', font: COU, ui: { b: '#ff6a13', f: '#111', c: '#fbfaf4', a: '#111', t: '#fff' },
  phone(s) {
    const K = '#111'; rect(0, 0, W, H, '#fbfaf4'); for (let i = 0; i < 18; i++) { const y = (i * 50 + s.run * 22) % 900 - 20; circ(14, y, 6, '#c9c5b6'); circ(346, y, 6, '#c9c5b6'); }
    rect(30, 48, 300, 374, '#fff'); box(30, 48, 300, 374, K, 5); rect(30, 48, 300, 54, '#ff6a13'); box(30, 48, 300, 54, K, 5); txt(s.idle ? 'READY' : 'NOW', 46, 85, 30, COU, K, 'left'); if (!s.idle) txt(s.num + ' ' + (s.unit === 'metres' ? 'm' : s.unit), 316, 85, 34, COU, K, 'right', 180);
    tulip(s.turn, 180, 274, 230, K); rect(30, 436, 300, 82, '#fff'); box(30, 436, 300, 82, K, 4); txt(s.road, 180, 486, 32, COU, K, 'center', 275);
    if (s.passed) { rect(30, 532, 300, 72, '#ebe8dc'); box(30, 532, 300, 72, '#77746a', 3); txt('Passed', 48, 562, 18, COU, '#55524a', 'left'); txt(s.passed, 48, 588, 22, COU, '#55524a', 'left', 264); } trip(s, H - 74, COU, K, '#55524a');
  },
  face: {
    bg() { rect(0, 0, W, H, '#fbfaf4'); rect(0, 0, W, 96, '#ff6a13'); txt(':', 205, 74, 50, COU, '#111'); rect(222, 96, 5, H, '#111'); for (let i = 0; i < 4; i++) circ(268 + i * 29, 390, 9, '#cfccbf'); },
    layers: [{ r: [4, 170, 216, 240], by: 'turn', d(n) { tulip(icon(n), 110, 290, 168, n === 'idle' ? '#b9b5a6' : '#111'); } }],
    anim: { r: [256, 378, 110, 24], d(i) { for (let k = 0; k <= i % 4; k++) circ(268 + k * 29, 390, 9, '#ff6a13'); } },
    num: { cx: 314, y: 200, cw: 48, ch: 84, size: 80, f: COU, c: '#111' }, unit: { r: [230, 196, 170, 144], y: 326, size: 32, f: COU, c: '#111' }, clock: { cx: 205, y: 34, cw: 32, ch: 50, size: 52, f: COU, c: '#111' },
  } },
{ id: 'radar', name: 'Radar', line: 'The turn is a dot that moves towards you.', font: B61, ui: { b: '#020d0a', f: '#d9ffee', c: '#0a2a20', a: '#4dffb0', t: '#02251a' },
  phone(s) {
    const cx = 180, cy = 330, R = 225, a = s.run * 1.3; rect(0, 0, W, H, '#020d0a'); radarScreen(cx, cy, R);
    for (let i = 0; i < 26; i++) { x.fillStyle = `rgba(77,255,176,${.24 * (1 - i / 26)})`; x.beginPath(); x.moveTo(cx, cy); x.arc(cx, cy, R, a - (i + 1) * .04, a - i * .04 + .004); x.fill(); }
    if (!s.idle) radarRoute(s.turn, cx, cy, cy - R * (.14 + .46 * Math.min(1, s.m / 1900)), R, 7); else poly([[cx, cy - 20], [cx + 15, cy + 15], [cx, cy + 7], [cx - 15, cy + 15]], '#fff');
    rect(0, 0, W, 104, '#020d0a'); turn(s.turn, 56, 66, 46, 9, '#4dffb0'); txt(s.num, 215, 86, 60, B61, '#fff', 'right', 130); txt(s.unit, 228, 86, 24, B61, '#4dffb0', 'left', 110); txt(s.road, 180, 612, 30, B61, '#fff', 'center', 320); if (s.eta || s.left) rect(28, H - 118, 304, 3, '#1c6b50'); trip(s, H - 68, B61, '#fff', '#4dffb0', .85);
  },
  face: {
    bg() { rect(0, 0, W, H, '#020d0a'); radarScreen(205, 310, 180); rect(95, 22, 220, 116, '#020d0a', 14); rect(130, 420, 150, 48, '#020d0a', 8); txt(':', 205, 456, 36, B61, '#fff'); },
    layers: [{ r: [70, 146, 270, 186], by: 'both', d(n, g) { if (n === 'idle' || g === 'go') poly([[205, 290], [220, 325], [205, 317], [190, 325]], '#fff'); else radarRoute(n, 205, 310, { far: 214, ahead: 234, close: 262 }[g], 190, 9); } }],
    anim: { r: [40, 340, 330, 74], d(i) { const a = Math.PI * (.12 + .76 * (9 - i) / 9); x.save(); x.beginPath(); x.rect(40, 340, 330, 74); x.clip(); for (let k = 0; k < 8; k++) { x.fillStyle = `rgba(77,255,176,${.42 * (1 - k / 8)})`; x.beginPath(); x.moveTo(205, 310); x.arc(205, 310, 180, a + k * .05, a + (k + 1) * .05 + .004); x.fill(); } x.restore(); } },
    num: { cx: 205, y: 30, cw: 54, ch: 74, size: 74, f: B61, c: '#fff' }, unit: { r: [104, 28, 202, 106], y: 130, size: 25, f: B61, c: '#4dffb0' }, clock: { cx: 205, y: 424, cw: 25, ch: 40, size: 36, f: B61, c: '#fff' },
  } },
{ id: 'daylight', name: 'Daylight', line: 'Huge black on yellow, for bright sun.', font: ANT, ui: { b: '#ffd60a', f: '#111', c: '#111', a: '#111', t: '#ffd60a', ct: '#fff', ac: '#ffd60a', on: '#111' },
  phone(s) {
    const K = '#111'; rect(0, 0, W, H, '#ffd60a'); turn(s.turn, 180, 184, 240, 54, K); txt(s.num, 180, 530, 210, ANT, K, 'center', 310); txt(s.unit, 324, 576, 32, ANT, K, 'right'); txt(s.road, 36, 576, 30, ANT, K, 'left', s.unit.length > 3 ? 180 : 250);
    rect(0, 604, W, H - 604, K); if (!s.idle) rect(0, 604, W * s.p, 9, '#ff4b1f'); trip(s, H - 78, ANT, '#fff', '#ffd60a', 1.2);
  },
  face: {
    bg() { rect(0, 0, W, H, '#ffd60a'); rect(0, 398, W, 104, '#111'); txt(':', 285, 454, 44, ANT, '#fff'); },
    layers: [{ r: [105, 28, 200, 198], by: 'turn', d(n) { turn(icon(n), 205, 128, 150, 34, n === 'idle' ? '#d2ac00' : '#111'); } }],
    num: { cx: 205, y: 230, cw: 86, ch: 158, size: 142, f: ANT, c: '#111' }, unit: { r: [60, 228, 290, 240], x: 130, y: 452, size: 40, f: ANT, c: '#ffd60a', patch: [60, 228, 290, 162] }, clock: { cx: 285, y: 408, cw: 23, ch: 56, size: 42, f: ANT, c: '#fff' },
  } },
{ id: 'truck', name: 'Truck art', line: 'Hand-painted colours from Indian highways.', font: BUN, ui: { b: '#d3182c', f: '#fff', c: '#0b3fa8', a: '#ffd21c', t: '#3a0a10' },
  phone(s) {
    rect(0, 0, W, H, '#0b3fa8'); rect(0, 0, W, 48, '#d3182c'); scallops(48, 1); const r = s.run * .5; circ(180, 212, 122, '#ffd21c'); circ(180, 212, 111, '#0a8a4a'); for (let i = 0; i < 16; i++) circ(180 + Math.cos(i * TAU / 16) * 98, 212 + Math.sin(i * TAU / 16) * 98, 6, '#fff'); circ(180, 212, 84, '#d3182c'); turn(s.turn, 180, 212, 98, 22, '#fff'); flower(40, 350, 34, r); flower(320, 350, 34, -r);
    txt(s.num, 180, 412, 88, BUN, '#ffd21c', 'center', 210); txt(s.unit, 180, 448, 28, BUN, '#fff'); rect(18, 470, 324, 70, '#ffd21c', 12); rect(24, 476, 312, 58, '#d3182c', 9); txt(s.road, 180, 514, 26, BUN, '#fff', 'center', 290); txt('Horn OK please', 180, 582, 22, BUN, '#ffd21c'); scallops(H - 140, 0); rect(0, H - 140, W, 140, '#d3182c'); trip(s, H - 76, BUN, '#fff', '#ffd21c', .85);
  },
  face: {
    bg() { rect(0, 0, W, H, '#0b3fa8'); rect(0, 0, W, 60, '#d3182c'); scallops(60, 1); rect(0, 442, W, 60, '#d3182c'); scallops(442, 0); circ(116, 218, 92, '#ffd21c'); circ(116, 218, 82, '#d3182c'); txt(':', 205, 392, 44, BUN, '#fff'); },
    layers: [{ r: [54, 156, 124, 124], by: 'turn', d(n) { x.globalAlpha = n === 'idle' ? .5 : 1; turn(icon(n), 116, 218, 92, 21, '#fff'); x.globalAlpha = 1; } }],
    anim: { r: [28, 330, 66, 90], d(i) { flower(61, 376, 30, i * TAU / 40); } },
    num: { cx: 298, y: 162, cw: 54, ch: 78, size: 76, f: BUN, c: '#ffd21c' }, unit: { r: [214, 158, 170, 126], y: 274, size: 28, f: BUN, c: '#fff' }, clock: { cx: 205, y: 352, cw: 34, ch: 50, size: 44, f: BUN, c: '#fff' },
  } },
{ id: 'chrono', name: 'Chronograph', line: 'A classic dial. The brass needle points to your turn.', font: JOS, ui: { b: '#2a0710', f: '#fff6e6', c: '#5c1224', a: '#e7b866', t: '#2a0710' },
  phone(s) {
    const cx = 180, cy = 250, Br = '#e7b866', Q = '#fff6e6'; rect(0, 0, W, H, '#2a0710'); dial(cx, cy, 160); needle(cx, cy, 160, s.needle);
    rect(cx - 82, cy + 38, 164, 74, '#1c050b', 14); box(cx - 82, cy + 38, 164, 74, Br, 3, 14); txt(s.num, s.unit ? cx - 18 : cx, cy + 95, 56, JOS, Q, 'center', 92); txt(s.unit === 'metres' ? 'm' : s.unit === 'km' ? 'km' : '', cx + 52, cy + 95, 26, JOS, Br);
    txt(s.road, cx, 476, 36, JOS, Q, 'center', 320); for (const [X, v, l, p] of [[96, s.eta, 'arrive', .5], [264, s.left, 'left', s.p]]) if (v) { const y = H - 162; ring(X, y, 66, '#7a2b3c', 9); arc(X, y, 66, -TAU / 4, -TAU / 4 + TAU * Math.max(.02, p), Br, 9); txt(v, X, y + 6, 31, JOS, Q, 'center', 100); txt(l, X, y + 32, 18, JOS, Br); }
  },
  face: {
    bg() { rect(0, 0, W, H, '#1c050b'); dial(205, 212, 186); rect(105, 250, 200, 118, '#1c050b', 20); box(105, 250, 200, 118, '#e7b866', 3, 20); txt(':', 205, 460, 48, JOS, '#fff6e6'); },
    layers: [{ r: [59, 50, 292, 196], by: 'turn', d(n) { if (n !== 'idle') { needle(205, 212, 186, needleAngle(n)); if (n === 'u_turn' || n === 'roundabout' || n === 'unknown') { circ(130, 150, 34, '#1c050b'); turn(n, 130, 150, 36, 7, '#fff6e6'); } } } }],
    num: { cx: 205, y: 256, cw: 50, ch: 72, size: 76, f: JOS, c: '#fff6e6' }, unit: { r: [110, 254, 190, 108], y: 354, size: 27, f: JOS, c: '#e7b866' }, clock: { cx: 205, y: 412, cw: 28, ch: 58, size: 50, f: JOS, c: '#fff6e6' },
  } },
{ id: 'contour', name: 'Contour map', line: 'A trail map with your orange route.', font: CHI, ui: { b: '#06333b', f: '#fff', c: '#0f5a64', a: '#ff8a1f', t: '#06333b' },
  phone(s) {
    rect(0, 0, W, H, '#0c4a55'); hills([[60, 430, 12, 25, 1], [320, 270, 9, 24, 3]]); if (!s.idle) route(s.turn, 180, 560, 390 - 90 * Math.min(1, s.m / 1900), 17, 125); else { circ(180, 440, 21, '#fff'); circ(180, 440, 13, '#1f7bff'); }
    rect(0, 0, W, 212, '#06333b'); turn(s.turn, 82, 112, 88, 19, '#ff8a1f'); txt(s.num, 236, 128, 86, CHI, '#fff', 'center', 190); txt(s.unit, 236, 160, 26, CHI, '#fff'); txt(s.road, 180, 198, 24, CHI, '#b8ebe6', 'center', 320); rect(0, H - 122, W, 122, '#06333b'); trip(s, H - 70, CHI, '#fff', '#b8ebe6');
  },
  face: {
    bg() { rect(0, 0, W, H, '#0c4a55'); hills([[60, 360, 9, 26, 1], [360, 250, 7, 24, 3]]); rect(0, 0, W, 166, '#06333b'); rect(132, 440, 146, 50, '#06333b', 14); txt(':', 205, 477, 34, CHI, '#fff'); },
    layers: [{ r: [58, 172, 294, 264], by: 'both', d(n, g) { if (n === 'idle' || g === 'go') { circ(205, 408, 24, '#fff'); circ(205, 408, 14, '#1f7bff'); } else route(n, 205, 408, g === 'close' ? 296 : 252, 19, 96); } },
      { r: [54, 36, 116, 112], by: 'turn', d(n) { turn(icon(n), 112, 92, 76, 17, n === 'idle' ? '#2f8b90' : '#ff8a1f'); } }],
    num: { cx: 268, y: 36, cw: 54, ch: 80, size: 80, f: CHI, c: '#fff' }, unit: { r: [178, 34, 184, 124], y: 146, size: 28, f: CHI, c: '#fff' }, clock: { cx: 205, y: 443, cw: 24, ch: 44, size: 34, f: CHI, c: '#fff' },
  } },
{ id: 'arcade', name: 'Arcade', line: 'You are the rider in an 8-bit racing game.', font: PIX, ui: { b: '#15151c', f: '#fff', c: '#2a559c', a: '#ffe45c', t: '#15151c' },
  phone(s) {
    const h = 330; city(h); track(h, s.near ? bend(s.turn) : 0, s.run); bike(180 + (s.near ? bend(s.turn) * 8 : 0), 520 + Math.round(Math.sin(s.run * 9)) * 2, 12);
    rect(18, 48, 324, 150, '#15151c'); box(18, 48, 324, 150, '#fff', 6); turn(s.turn, 80, 112, 78, 18, '#ffe45c'); txt(s.num, 232, 122, 56, PIX, '#fff', 'center', 185); txt(s.unit, 232, 150, 18, PIX, '#ffe45c'); txt(s.road, 180, 184, 17, PIX, '#fff', 'center', 300);
    if (s.eta || s.left) { rect(0, H - 72, W, 72, '#15151c'); txt(s.eta ? 'ETA ' + s.eta : '', 20, H - 28, 15, PIX, '#fff', 'left', 190); txt(s.left, 340, H - 28, 15, PIX, '#ffe45c', 'right', 130); }
  },
  face: {
    bg() { city(234); track(234, 0, 0); bike(205, 330, 9); rect(42, 34, 326, 122, '#15151c'); box(42, 34, 326, 122, '#fff', 6); rect(118, 440, 174, 44, '#15151c'); txt(':', 205, 473, 24, PIX, '#fff'); },
    layers: [{ r: [54, 48, 92, 94], by: 'turn', d(n) { turn(icon(n), 100, 95, 60, 15, n === 'idle' ? '#6a6a50' : '#ffe45c'); } }, { r: [0, 234, 410, 84], by: 'both', d(n, g) { const k = g === 'close' ? bend(n) : 0; if (k) { x.save(); x.beginPath(); x.rect(0, 234, 410, 84); x.clip(); track(234, k, 0, 84); x.restore(); } } }],
    anim: { r: [150, 429, 110, 8], d(i) { for (let k = 0; k < 10; k++) rect(151 + k * 11, 430, 8, 6, k <= i ? '#ffe45c' : '#55565f'); } },
    num: { cx: 256, y: 52, cw: 60, ch: 58, size: 50, f: PIX, c: '#fff' }, unit: { r: [156, 46, 200, 98], y: 138, size: 20, f: PIX, c: '#ffe45c' }, clock: { cx: 205, y: 444, cw: 28, ch: 36, size: 24, f: PIX, c: '#fff' },
  } },
];
const byId = id => LIST.find(d => d.id === id) || LIST[2];

// ---- the watch face, from the same parts the watch uses ----
const GO = 'GO', READY = 'Ready';
function glyph(c, f, colour, size, X, Y, w, h) { x.font = f.replace('$', size + 'px'); const m = x.measureText('0'); x.fillStyle = colour; x.textAlign = 'center'; x.textBaseline = 'alphabetic'; x.fillText(c, X + w / 2, Y + h / 2 + m.actualBoundingBoxAscent / 2 - m.actualBoundingBoxDescent / 2); }
function digits(text, p, left) { [...text].forEach((c, i) => glyph(c, p.f, p.c, p.size, left + i * p.cw, p.y, p.cw, p.ch)); }
function unit(F, kind, cover = true) {
  const u = F.unit, n = F.num, label = { metres: 'metres', km: 'km', go: 'ahead', idle: '' }[kind], X = u.x || n.cx;
  if (kind === 'go' || kind === 'idle') { if (cover) { x.save(); x.beginPath(); x.rect(...(u.patch || u.r)); x.clip(); F.bg(); x.restore(); } if (kind === 'go') glyph(GO, n.f, n.c, Math.min(n.size, n.cw * 1.55), n.cx - n.cw, n.y, n.cw * 2, n.ch); else txt(READY, n.cx, n.y + n.ch * .62, Math.min(n.size * .6, 52), n.f, n.c, 'center', u.r[2] - 12); }
  if (kind === 'km') { x.font = n.f.replace('$', n.size + 'px'); const m = x.measureText('0'), r = Math.max(5, n.size * .068); circ(n.cx, n.y + n.ch / 2 + m.actualBoundingBoxAscent / 2 - r, r, n.c); }
  if (label) txt(label, X, u.y, u.size, u.f, u.c);
}
const stageOf = s => s.idle ? 'idle' : !s.unit || s.unit === 'ahead' ? 'go' : s.far ? 'far' : s.near ? 'close' : 'ahead';
const use = (ctx, w, h, f) => { const old = [x, W, H]; x = ctx; W = w; H = h; x.save(); try { f(); } finally { x.restore(); [x, W, H] = old; } };
function drawFace(ctx, id, s) {
  use(ctx, FACE_W, FACE_H, () => {
    const F = byId(id).face, g = stageOf(s), n = s.idle ? 'idle' : s.turn, clip = (r, f) => { x.save(); x.beginPath(); x.rect(...r); x.clip(); f(); x.restore(); };
    F.bg(); for (const l of F.layers) clip(l.r, () => l.d(n, g)); if (F.anim) clip(F.anim.r, () => F.anim.d(Math.floor(s.run) % 10));
    const [hh, mm] = s.clock.split(':'), c = F.clock; digits(hh.padStart(2, '0'), c, c.cx - 2.5 * c.cw); digits(mm, c, c.cx + .5 * c.cw);
    if (g !== 'go' && g !== 'idle') { const t = s.num.replace('.', ''); digits(t, F.num, F.num.cx - t.length * F.num.cw / 2); }
    unit(F, g === 'idle' || g === 'go' ? g : s.far ? 'km' : 'metres', false);
  });
}
/** A small live watch inside a phone screen. */
function watch(id, s, X, Y, w) { const k = w / FACE_W, h = FACE_H * k, r = w * .25; rect(X - 6, Y - 6, w + 12, h + 12, '#1d1d24', r + 6); box(X - 6, Y - 6, w + 12, h + 12, '#5b5b69', 2, r + 6); x.save(); x.beginPath(); x.roundRect(X, Y, w, h, r); x.clip(); x.translate(X, Y); x.scale(k, k); drawFace(x, id, s); x.restore(); }

/** Fits a canvas to its size on screen and returns the drawing scale. */
function fit(c) { const r = Math.min(2.5, devicePixelRatio || 1), w = Math.round(c.clientWidth * r), h = Math.round(c.clientHeight * r); if (!w || !h) return null; if (c.width !== w || c.height !== h) { c.width = w; c.height = h; } return c.getContext('2d'); }
function paintPhone(c, id, s) { const g = fit(c); if (!g) return; const h = Math.max(700, PHONE_W * c.height / c.width), k = c.height / h; g.setTransform(1, 0, 0, 1, 0, 0); g.fillStyle = byId(id).ui.b; g.fillRect(0, 0, c.width, c.height); g.setTransform(k, 0, 0, k, (c.width - PHONE_W * k) / 2, 0); use(g, PHONE_W, h, () => { x.beginPath(); x.rect(0, 0, W, H); x.clip(); byId(id).phone(s); }); }
function paintFace(c, id, s) { const g = fit(c); if (!g) return; g.setTransform(c.width / FACE_W, 0, 0, c.height / FACE_H, 0, 0); drawFace(g, id, s); }

/** What to show, from the same facts the app sends to the watch. meters < 0 means Maps gave no distance. */
function state({ turn: n = 'straight', meters = 0, road = '', eta = '', left = '', progress = 0, close = 0, passed = '', run = 0, clock = '', needle: a = 0, idle = false }) {
  const far = meters >= 1000, none = idle || meters < 0;
  return { turn: idle ? 'straight' : n, m: Math.max(0, meters), road, eta, left, p: Math.min(1, Math.max(0, progress)), close: Math.min(1, Math.max(.02, close)), passed, run, clock, needle: a, idle, far, near: !none && meters <= 300,
    num: none ? GO : far ? Math.min(9.9, Math.round(meters / 100) / 10).toFixed(1) : String(meters), unit: idle ? '' : none ? 'ahead' : far ? 'km' : 'metres' };
}
const loadFonts = () => Promise.allSettled(LIST.map(d => document.fonts.load(d.font.replace('$', '20px'))));

/** The separate pictures of one face, for the watch face builder. */
function faceParts(id) {
  const F = byId(id).face, out = {}, TURNS = ['straight', 'left', 'right', 'slight_left', 'slight_right', 'u_turn', 'roundabout', 'arrive', 'unknown'], STAGES = ['close', 'ahead', 'far'];
  const shoot = (name, [X, Y, w, h], draw, under = true) => { const c = document.createElement('canvas'); c.width = w; c.height = h; const g = c.getContext('2d'); g.translate(-X, -Y); use(g, FACE_W, FACE_H, () => { if (under) F.bg(); draw(); }); out[name] = c.toDataURL('image/png'); };
  shoot('background', [0, 0, FACE_W, FACE_H], () => {});
  F.layers.forEach((l, i) => { shoot(`layer${i}_idle`, l.r, () => l.d('idle', 'idle')); shoot(`layer${i}_go`, l.r, () => l.d('straight', 'go')); for (const n of TURNS) for (const g of STAGES) shoot(`layer${i}_${n}_${g}`, l.r, () => l.d(n, g)); });
  if (F.anim) for (let i = 0; i < 10; i++) shoot(`anim_${i}`, F.anim.r, () => F.anim.d(i));
  for (const k of ['metres', 'km', 'go', 'idle']) shoot(`unit_${k}`, F.unit.r, () => unit(F, k));
  const num = (p, name, chars) => [...chars].forEach((c, i) => shoot(`${name}_${i}`, [0, 0, p.cw, p.ch], () => glyph(c, p.f, p.c, p.size, 0, 0, p.cw, p.ch), false));
  num(F.num, 'number', '0123456789-.'); num(F.clock, 'clock', '0123456789');
  return { id, name: byId(id).name, layers: F.layers.map(l => l.r), anim: F.anim ? F.anim.r : null, unit: F.unit.r, patch: F.unit.patch || F.unit.r, number: F.num, clock: F.clock, pictures: out };
}
return { LIST, byId, paintPhone, paintFace, state, loadFonts, faceParts, needleAngle };
})();
