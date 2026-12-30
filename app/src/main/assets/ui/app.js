/* The app's screens. Phone is the Java side (AppBridge). In a normal browser a stand-in is used, for testing. */
'use strict';
(() => {
const $ = id => document.getElementById(id), all = (s, f) => document.querySelectorAll(s).forEach(f);
const query = new URLSearchParams(location.search);
const store = { design: query.get('design') || 'night', alerts: [1000, 500, 200, 50], turnCards: true, arrivalCards: true, voice: false, home: '', office: '', version: 'test' };
const ride = { navigating: query.has('ride'), turn: query.get('ride') || 'right', meters: +(query.get('m') || 200), road: 'Lake View Road', eta: '7:53', left: '3.4 km', progress: .4, close: .7, passed: 'Hill Road', clock: '7:42', canRead: !query.has('setup'), canNotify: true, hasGadgetbridge: true };
const phone = window.Phone || { settings: () => JSON.stringify(store), ride: () => JSON.stringify(ride), set: (k, v) => { store[k] = JSON.parse(v); }, bars() {}, install: () => '', go: () => '', open() {} };

const DISTANCES = [1000, 500, 200, 50], PLACES = { home: 'Home', office: 'Office' };
const SWITCHES = [['turnCards', 'Turn cards', 'The turn and road name'], ['arrivalCards', 'Arrival cards', 'At the start, 5 km and 1 km left'], ['voice', 'Watch voice', 'Experiment: speaks through a Bluetooth call']];
const DARK_ICONS = ['rally', 'daylight', 'arcade'], DARK_ICONS_ON_PAGES = ['rally', 'daylight'], BAR_MILLIS = 6000, POLL_MILLIS = 500;
const still = matchMedia('(prefers-reduced-motion: reduce)');
let settings = JSON.parse(phone.settings()), now = JSON.parse(phone.ride()), page = '', chosen = '', editing = '', barUntil = 0, run = 0, needle = 0, last = 0, polled = 0, wasRiding = false;

const save = (key, value) => { settings[key] = value; phone.set(key, JSON.stringify(value)); };
function toast(text) { if (!text) return; $('toast').textContent = text; $('toast').classList.add('show'); clearTimeout(toast.timer); toast.timer = setTimeout(() => $('toast').classList.remove('show'), 4000); }

function applyDesign() {
  const d = Designs.byId(settings.design), u = d.ui, css = document.documentElement.style;
  const card = u.ct || u.f, colours = { b: u.b, f: u.f, c: u.c, a: u.a, t: u.t, ct: card, ac: u.ac || u.a, on: u.on || u.t, line: u.a };
  for (const [k, v] of Object.entries(colours)) css.setProperty('--' + k, v);
  css.setProperty('--font', d.font.replace('$', '34px')); phone.bars((page ? DARK_ICONS_ON_PAGES : DARK_ICONS).includes(d.id));
}
function show(next) { page = next; for (const id of ['designs', 'settings']) $(id).hidden = id !== next; $('ride').hidden = !!next; if (next) $(next).scrollTop = 0; render(); applyDesign(); paint(); }

// ---- text that comes from the user or from Maps is only ever set as text ----
function two(button, title, detail) { const b = document.createElement('span'), s = document.createElement('small'); b.textContent = title; s.textContent = detail; b.append(s); button.replaceChildren(b); }
function render() {
  const steps = [[now.canRead, 'Read Google Maps directions', 'access'], [now.canNotify, 'Show notifications', 'notifications'], [now.hasGadgetbridge, 'Gadgetbridge is installed', 'gadgetbridge']];
  const missing = steps.find(s => !s[0]); $('setup').hidden = !missing; if (missing) { $('setup').textContent = missing[2] === 'gadgetbridge' ? 'Install Gadgetbridge to reach your watch' : missing[2] === 'access' ? 'Finish setup: allow access to directions' : 'Finish setup: allow notifications'; $('setup').onclick = () => phone.open(missing[2]); }
  all('[data-place]', b => two(b, PLACES[b.dataset.place], settings[b.dataset.place] || 'Tap to add')); all('[data-edit]', b => two(b, PLACES[b.dataset.edit], settings[b.dataset.edit] || 'Not set'));
  all('#alerts button', b => b.setAttribute('aria-pressed', settings.alerts.includes(+b.dataset.m))); all('#switches input', i => { i.checked = settings[i.dataset.key]; });
  all('#grid button', b => b.setAttribute('aria-pressed', b.dataset.id === settings.design));
  if (!page || page === 'settings') $('checks').replaceChildren(...steps.map(([ok, text, target]) => { const b = document.createElement('button'); b.className = 'row'; b.onclick = () => phone.open(target); two(b, text, ok ? 'Done ✓' : 'Tap to fix'); return b; }));
  $('version').textContent = 'Maps to Watch ' + settings.version;
}
function build() {
  $('alerts').replaceChildren(...DISTANCES.map(m => { const b = document.createElement('button'); b.dataset.m = m; b.textContent = m + ' m'; b.onclick = () => { save('alerts', DISTANCES.filter(d => d === m ? !settings.alerts.includes(d) : settings.alerts.includes(d))); render(); }; return b; }));
  $('switches').replaceChildren(...SWITCHES.map(([key, name, detail]) => { const l = document.createElement('label'), i = document.createElement('input'); l.className = 'switch'; i.type = 'checkbox'; i.dataset.key = key; i.onchange = () => save(key, i.checked); two(l, name, detail); l.append(i); return l; }));
  $('grid').replaceChildren(...Designs.LIST.map(d => { const b = document.createElement('button'); b.dataset.id = d.id; b.innerHTML = '<span class="pair"><canvas class="phone"></canvas><canvas class="face"></canvas></span><b></b><small></small>'; b.querySelector('b').textContent = d.name; b.querySelector('small').textContent = d.line; b.onclick = () => choose(d.id); return b; }));
}
function choose(id) {
  const d = Designs.byId(id); save('design', id); applyDesign(); render(); chosen = id; $('sheet').hidden = false;
  $('sheet-title').textContent = d.name + ' is on your phone'; $('sheet-text').textContent = 'Want the same face on your watch? Connect it in Gadgetbridge first. Then tap Install here and again in Gadgetbridge.'; paint();
}
function editPlace(which) { editing = which; $('place-title').textContent = 'Where is ' + PLACES[which].toLowerCase() + '?'; $('place-text').value = settings[which]; $('place').hidden = false; $('place-text').focus(); }

// ---- drawing ----
const DEMO = [['right', 'Lake View Road', 1900, 3400], ['left', 'Station Road', 900, 1500], ['arrive', 'Lake View Park', 600, 600]];
let demoLeg = 0, demoMeters = 1900;
function demo(dt) { demoMeters -= dt * (demoMeters > 1000 ? 230 : demoMeters > 300 ? 150 : 50); if (demoMeters <= 0) { demoLeg = (demoLeg + 1) % 3; demoMeters = DEMO[demoLeg][2]; } }
function demoState() { const [turn, road, start, rest] = DEMO[demoLeg], left = rest - start + demoMeters; return { turn, road, meters: Math.max(10, Math.round(demoMeters / 10) * 10), eta: '7:53', left: left >= 1000 ? (left / 1000).toFixed(1) + ' km' : Math.round(left / 10) * 10 + ' m', progress: 1 - left / 3400, close: 1 - demoMeters / start, passed: 'Hill Road' }; }
const visible = new Set, watcher = new IntersectionObserver(es => es.forEach(e => e.isIntersecting ? visible.add(e.target) : visible.delete(e.target)));
function paint() {
  const sheet = !$('sheet').hidden;
  if (page === 'designs' || sheet) {
    const d = demoState(), s = Designs.state({ ...d, run, clock: now.clock, needle });
    if (sheet) Designs.paintFace($('sheet-face'), chosen, s); else for (const b of visible) { Designs.paintPhone(b.querySelector('.phone'), b.dataset.id, s); Designs.paintFace(b.querySelector('.face'), b.dataset.id, s); }
  } else if (!page) Designs.paintPhone($('screen'), settings.design, now.navigating ? Designs.state({ ...now, run, needle }) : Designs.state({ idle: true, road: 'Where to?', clock: now.clock, run, needle }));
}
function poll(t) {
  polled = t; const next = JSON.parse(phone.ride()), changed = ['canRead', 'canNotify', 'hasGadgetbridge'].some(k => next[k] !== now[k]); now = next; if (changed) render();
  if (now.navigating && !wasRiding) barUntil = 0; wasRiding = now.navigating; $('bar').classList.toggle('away', now.navigating && now.canRead && t >= barUntil);
}
function frame(t) {
  const dt = Math.min(.05, (t - last) / 1000 || 0); last = t; if (t - polled > POLL_MILLIS) poll(t);
  const showing = page === 'designs' || !$('sheet').hidden, moving = !still.matches, goal = Designs.needleAngle(showing ? DEMO[demoLeg][0] : now.navigating ? now.turn : 'straight');
  needle = moving ? needle + (goal - needle) * Math.min(1, dt * 5) : goal; if (moving && (showing || now.navigating)) run += dt; if (moving && showing) demo(dt);
  if (page !== 'settings' || showing) paint(); requestAnimationFrame(frame);
}

// ---- buttons ----
$('screen').onclick = () => { barUntil = barUntil > performance.now() ? 0 : performance.now() + BAR_MILLIS; poll(performance.now()); };
all('[data-open]', b => { b.onclick = () => show(b.dataset.open); }); all('.back', b => { b.onclick = () => show(''); });
all('[data-edit]', b => { b.onclick = () => editPlace(b.dataset.edit); });
all('[data-place]', b => { let held = false, timer; b.onpointerdown = () => { held = false; timer = setTimeout(() => { held = true; editPlace(b.dataset.place); }, 600); }; b.onpointerup = b.onpointerleave = b.onpointercancel = () => clearTimeout(timer); b.oncontextmenu = e => e.preventDefault(); b.onclick = () => { if (held) return; if (settings[b.dataset.place]) toast(phone.go(b.dataset.place)); else editPlace(b.dataset.place); }; });
$('install').onclick = () => { toast(phone.install(chosen)); $('sheet').hidden = true; }; $('later').onclick = () => { $('sheet').hidden = true; };
$('cancel').onclick = () => { $('place').hidden = true; }; $('place').firstElementChild.onsubmit = e => { e.preventDefault(); save(editing, $('place-text').value.trim()); $('place').hidden = true; render(); };
$('tools').onclick = () => phone.open('tools');
window.App = {
  /** The phone's Back button. False when there is nothing to close. */
  back() { for (const id of ['place', 'sheet']) if (!$(id).hidden) { $(id).hidden = true; return true; } if (page) { show(''); return true; } return false; },
  insets(top, bottom) { document.documentElement.style.setProperty('--top', top + 'px'); document.documentElement.style.setProperty('--bottom', bottom + 'px'); },
};
build(); render(); applyDesign(); all('#grid button', b => watcher.observe(b)); poll(0);
if (query.has('page')) show(query.get('page')); if (query.has('sheet')) choose(settings.design);
Designs.loadFonts().then(paint); new ResizeObserver(paint).observe(document.body); requestAnimationFrame(frame);
})();
