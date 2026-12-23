// 36 x 36 dots of the Osmium mark, one hex digit of brightness each
const COV = '0000000000000000000000000000000000000018dffffffffffffffffffffffffffd810001ca2000000000000000000000000002ac1008a000000000000000000000000000000a800d20000000000000000000000000000002d00f00066661037600000000000000000000f00f00099cf15e7810000000000000000000f00f00000b90bb8500000000000000000000f00f00003f20dd6f40000000000000000000f00f0000ab00ba0e60000000000000000000f00f0002f4003ddc10000000000000000000f00f00000000001000000000000000000000f00f00000000000000000000000000000000f00f00000000000000000000000000000000f00f00000003689851000000000000000000f00f000002bffffffe800000000000000000f00f00002efffffffffb0000000000000000f00f0000cfff8103cfff7000001221000000f00f0004fff900001dffe0005cffffeb1000f00f0009fff2000008fff304ffffffff1000f00f000bffe0000005fff609ff92136b1000f00f000cffd0000004fff709ff9200000000f00f000bffe0000004fff606ffffec820000f00f0009fff2000007fff4008fffffff4000f00f0005fff800000dffe10001479effa000f00f0000dfff5001afff8002100006ffc000f00f00004ffffedffffc1007eb878dff9000f00f000004dfffffffa10007fffffffd2000f00f000000059bba8300000158abba610000f00f00000000000000000000000000000000f00f00000000000000000000000000000000f00d20000000000000000000000000000002d008a000000000000000000000000000000a8001ca2000000000000000000000000002ac100018dffffffffffffffffffffffffffd8100000000000000000000000000000000000000';
const $ = (s) => document.querySelector(s), calm = matchMedia('(prefers-reduced-motion: reduce)');

// ---- themes: the screens are drawn in Ink greys, which become variables here ----
const THEMES = [['#000000', '#171717', '#F5F5F5', '#A3A3A3', '#3D3D3D'], ['#E8E8E6', '#FFFFFF', '#111111', '#575757', '#D0D0CE'], ['#2A2C2E', '#393C3F', '#F1F2F3', '#BDC1C5', '#5B6064'], ['#0B1B3A', '#14294F', '#E6EEFF', '#A3B6DC', '#36507F'], ['#07120B', '#102216', '#B8F5C8', '#7DB58D', '#28492F'], ['#140D02', '#261B08', '#FFC66B', '#C7964A', '#4D3916']];
const ROLE = { '000000': 'bg', 171717: 'card', F5F5F5: 'fg', 111111: 'on', A3A3A3: 'mute', B5B5B5: 'mute', '8C8C8C': 'mute', '7A7A7A': 'mute', '3D3D3D': 'dim', '4A4A4A': 'dim', '5A5A5A': 'dim', '6B6B6B': 'dim', '2A2A2A': 'dim', '1F1F1F': 'off', 575757: 'soft' };
const OWN = ['Themes', 'Privacy', 'Camera']; // screens that keep their own colours
let theme = 0;
const paint = (s) => s.replace(/#([0-9A-F]{6})\b/gi, (m, h) => (ROLE[h.toUpperCase()] ? 'var(--' + ROLE[h.toUpperCase()] + ')' : m)).replace(/rgb\((\d+), ?\1, ?\1\)/g, (m, k) => 'color-mix(in srgb, var(--fg) ' + Math.round(Math.min(k, 245) / 2.45) + '%, var(--bg))');
function setTheme(i) {
  theme = i;
  const [bg, card, fg, mute, dim] = THEMES[i], v = { bg, card, fg, mute, dim, on: i ? bg : '#111111', off: `color-mix(in srgb, ${dim} 45%, ${bg})`, soft: `color-mix(in srgb, ${bg} 70%, ${fg})` };
  for (const k in v) $('#screen').style.setProperty('--' + k, v[k]);
}

// ---- a very small template engine: {{x}}, sc-for, sc-if, onClick ----
const get = (path, scope) => path.trim().split('.').reduce((o, k) => (o == null ? o : o[k]), scope);
const fill = (s, scope) => s.replace(/\{\{([^}]+)\}\}/g, (m, p) => { const v = get(p, scope); return v == null ? '' : v; });
function build(node, scope, out, own) {
  if (node.nodeType === 3) return out.append(fill(node.data, scope));
  if (node.nodeType !== 1) return;
  const tag = node.localName, kids = (sc, to) => node.childNodes.forEach((n) => build(n, sc, to, own)), at = (n) => get(node.getAttribute(n).replace(/[{}]/g, ''), scope);
  if (tag === 'sc-for') return (at('list') || []).forEach((v) => kids({ ...scope, [node.getAttribute('as')]: v }, out));
  if (tag === 'sc-if') return at('value') ? kids(scope, out) : undefined;
  const el = document.createElementNS(node.namespaceURI, tag);
  for (const { name, value } of node.attributes) {
    if (name.startsWith('hint-')) continue;
    if (name === 'onclick' || name === 'onchange') (el._on ||= {})[name === 'onclick' ? 'click' : 'input'] = get(value.replace(/[{}]/g, ''), scope);
    else if (name === 'href') { el.setAttribute('href', '#'); el._go = value.replace('.dc.html', ''); }
    else { const v = fill(value, scope); if (!(name === 'disabled' && v === 'false')) el.setAttribute(name, own ? v : paint(v)); }
  }
  kids(scope, el);
  out.append(el);
}
function morph(a, b) { // change only what differs, so focus and scroll stay
  const A = [...a.childNodes], B = [...b.childNodes];
  B.forEach((n, i) => {
    const o = A[i];
    if (!o) return a.append(n);
    if (o.nodeType !== n.nodeType || o.nodeName !== n.nodeName) return o.replaceWith(n);
    if (n.nodeType === 3) { if (o.data !== n.data) o.data = n.data; return; }
    for (const { name } of [...o.attributes]) if (!n.hasAttribute(name)) o.removeAttribute(name);
    for (const { name, value } of n.attributes) if (o.getAttribute(name) !== value) o.setAttribute(name, value);
    o._on = n._on; o._go = n._go;
    if (n.localName === 'input' && n.hasAttribute('value') && o.value !== n.value) o.value = n.value;
    morph(o, n);
  });
  A.slice(B.length).forEach((n) => n.remove());
}

// ---- the start-up animation, same drawing as the real boot file ----
const boot = (() => {
  let raf = 0, end = 0;
  const N = 36, m = 17.5, R = m * Math.SQRT2, ease = (v) => (v = Math.max(0, Math.min(1, v))) * v * (3 - 2 * v);
  function frame(cx, show, phase, amb) {
    cx.fillStyle = '#000'; cx.fillRect(0, 0, 720, 720);
    for (let r = 0; r < N; r++) for (let k = 0; k < N; k++) {
      const d = Math.hypot(r - m, k - m), v = parseInt(COV[r * N + k], 16) / 15, lit = v > .12, w = Math.max(0, Math.cos(2 * Math.PI * (d / R - phase))) ** 6;
      const on = ease((show * (R + 7) - d) / 7), base = (.1 + .22 * w) * amb * ease((amb * (R + 4) - d) / 4), b = lit ? base + (v * (.8 + .2 * w) - base) * on : base * (1 - .35 * on);
      if (b < .015) continue;
      const g = Math.round(b * 255);
      cx.fillStyle = `rgb(${g} ${g} ${g})`; cx.beginPath(); cx.arc(10 + k * 20, 10 + r * 20, 2.2 + (lit ? 6.6 * v * on : 0) + 1.2 * w * (1 - on), 0, 7); cx.fill();
    }
  }
  return {
    stop() { cancelAnimationFrame(raf); clearTimeout(end); },
    start(stage) {
      stage.innerHTML = '<div style="width:390px;height:867px;background:#000;display:grid;place-items:center"><canvas width="720" height="720" style="width:260px;height:260px" role="img" aria-label="Osmium start-up animation"></canvas></div>';
      const cx = stage.querySelector('canvas').getContext('2d'), t0 = performance.now();
      if (calm.matches) frame(cx, 1, 0, 1);
      else (function tick() { const i = (performance.now() - t0) / 1000 * 30; frame(cx, ease((i - 18) / 40), (i - 60) / 60, ease((i + 1) / 24)); raf = requestAnimationFrame(tick); })();
      end = setTimeout(() => { if (!touring) phone.go('Lock'); }, calm.matches ? 1500 : 5200);
    }
  };
})();

// ---- screens and moving between them ----
const live = {}, INFO = {};
let now = '', trail = [], stopLast = () => {}, toastTimer = 0, touring = 0;
const phone = {
  themes: THEMES,
  go(key, back) {
    if (key === now) return;
    stopLast(); $('#toast').hidden = true;
    if (now && !back && !['Boot', 'Lock', 'Pin', 'Incoming'].includes(now)) trail.push(now);
    if (key === 'Main' || key === 'Lock') trail = [];
    now = key;
    const stage = document.createElement('div');
    stage.className = 'stage';
    $('#stage').replaceWith(stage);
    stage.id = 'stage';
    stage.classList.add(back ? 'in-back' : 'in');
    $('#screen').dataset.key = key;
    if (key === 'Boot') { boot.start(stage); stopLast = boot.stop; }
    else {
      const c = (live[key] ||= make(key)), own = OWN.includes(key);
      if (key === 'Main' || key === 'Themes') c.state.theme = theme;
      c.draw = () => {
        if ((key === 'Main' || key === 'Themes') && c.state.theme !== theme) setTheme(c.state.theme);
        const f = document.createElement('div');
        c.html.childNodes.forEach((n) => build(n, c.vals, f, own));
        morph(stage, f);
      };
      const draw = c.draw;
      c.draw = () => { c.vals = c.renderVals(); draw(); };
      c.draw();
      if (c.componentDidMount) c.componentDidMount();
      stopLast = () => { if (c.componentWillUnmount) c.componentWillUnmount(); c.draw = null; };
    }
    about(key);
  },
  back() {
    if (live[now] && live[now].back && live[now].back()) return; // an app's own inner page first
    if (['Lock', 'Pin', 'Boot', 'Main'].includes(now)) return;
    phone.go(trail.pop() || 'Main', true);
  },
  home() { if (now === 'Pin' || now === 'Boot') return; phone.go('Main'); },
  toast(s) { const t = $('#toast'); t.textContent = s; t.hidden = false; clearTimeout(toastTimer); toastTimer = setTimeout(() => (t.hidden = true), 3200); }
};
window.phone = phone;
function make(key) {
  const c = new (SCREENS[key].make())();
  c.html = new DOMParser().parseFromString('<body>' + SCREENS[key].html.replace(/>\s*\n\s*</g, '><'), 'text/html').body;
  return c;
}

// ---- taps: the screen's own buttons first, then opening apps by name ----
const APP = { Photos: 'Gallery', Privacy: 'OsmiumPrivacy' }, ROW = { 'Osmium Privacy': 'OsmiumPrivacy', 'Security & privacy': 'OsmiumPrivacy', 'Network & internet': 'Network', 'Wallpaper & style': 'Themes', Notifications: 'Quick', System: 'Update', 'Display & touch': 'Ambient' };
let dragged = false;
$('#screen').addEventListener('click', (e) => {
  if (dragged) { dragged = false; e.preventDefault(); return; }
  const b = e.target.closest('button,a');
  if (now === 'Boot') return phone.go('Lock');
  if (now === 'Lock' && (!b || b.getAttribute('aria-label') === 'Camera')) return phone.go(b ? 'Camera' : 'Main');
  if (!b) return;
  if (b._go) { e.preventDefault(); return phone.go(b._go); }
  const label = b.textContent.trim(), was = now, r = live.Recents;
  if (now === 'Recents' && r.state.open[r.state.i] === b.getAttribute('aria-label')) return phone.go(b.getAttribute('aria-label'));
  if (b._on && b._on.click) b._on.click(e);
  else if (was === 'Main' || was === 'Drawer') { const k = APP[label] || label; if (SCREENS[k]) phone.go(k); else if (label) phone.toast(label + ' ka design abhi nahi bana.'); }
  else if (was === 'Settings') { const k = ROW[b.querySelector('span:last-child > span')?.textContent.trim()]; if (k) phone.go(k); else phone.toast('Ye Android 17 ka apna page hai, bas rang hamare.'); }
  if (was === 'Power' && live.Power.state.arm === null) {
    if (label.startsWith('Lockdown')) phone.go('Pin');
    if (label.startsWith('Restart') || label.startsWith('Power off')) phone.go('Boot');
  }
});
$('#screen').addEventListener('input', (e) => { if (e.target._on && e.target._on.input) e.target._on.input(e); });

// ---- gestures ----
let from = null, scale = 1;
$('#screen').addEventListener('pointerdown', (e) => {
  const q = $('#screen').getBoundingClientRect();
  from = { x: (e.clientX - q.left) / scale, y: (e.clientY - q.top) / scale, t: Date.now() };
  dragged = false;
  if (e.target.closest('.edge')) e.target.setPointerCapture(e.pointerId);
});
addEventListener('pointerup', (e) => {
  if (!from) return;
  const q = $('#screen').getBoundingClientRect(), f = from, x = (e.clientX - q.left) / scale - f.x, y = (e.clientY - q.top) / scale - f.y, held = Date.now() - f.t > 450;
  from = null;
  const act = (fn) => { dragged = true; setTimeout(() => (dragged = false), 60); fn(); };
  if (Math.abs(x) > 60 && Math.abs(x) > Math.abs(y) && ((f.x < 22 && x > 0) || (f.x > 368 && x < 0))) act(phone.back);
  else if (y < -60 && f.y > 825) act(() => (now === 'Lock' ? phone.go('Main') : held ? phone.go('Recents') : phone.home()));
  else if (y > 60 && f.y < 45 && !['Lock', 'Pin', 'Boot'].includes(now)) act(() => phone.go('Quick'));
  else if (y < -60 && now === 'Lock') act(() => phone.go('Main'));
  else if (y < -60 && now === 'Main') act(() => phone.go('Drawer'));
  else if (y > 60 && f.y < 110 && now === 'Drawer') act(phone.back);
});
addEventListener('pointercancel', () => (from = null));

// ---- the panel beside the phone ----
const D = 'Design', B = 'Ban gaya';
const LIST = [
  ['Shuruaat', [['Boot', 'Boot animation', B, 'Phone on hote hi dots se Os ban jata hai. Yehi asli file phone mein jayegi.'], ['Setup', 'First start', D, 'Pehli baar chalu karne par bhasha, theme aur privacy chuno. Koi account nahi maangta.'], ['Lock', 'Lock screen', 'v2.0', 'Badi dot ghadi. Message ka text chhupa rehta hai. Kahin bhi tap karo ya upar swipe karo.']]],
  ['Roz ka use', [['Main', 'Osmium Home', B, 'Asli app jaisi. Customise dabakar theme badlo, poora phone badal jayega. Upar swipe karo to app drawer.'], ['Drawer', 'App drawer', B, 'Saare apps, smooth icons aur search. Home par upar swipe karne se khulta hai.'], ['Quick', 'Quick settings', D, 'Upar se niche swipe karo. Camera, mic aur location yahin se band. Version 1.0 mein stock wali rahegi, hamare rangon mein.'], ['Recents', 'Recent apps', D, 'Khule hue apps. Beech wale par tap karke wapas jao.'], ['Gestures', 'Gestures', 'v1.0', 'Android ke gestures 1.0 mein honge. Double tap aur face down jaise extra baad mein.'], ['Power', 'Volume and power', D, 'Volume dots mein. Lockdown ya Restart par do baar tap karke dekho.'], ['Ambient', 'Ambient clock', D, 'Charging ke waqt dikhne wali dheemi ghadi.'], ['Motion', 'Animations', D, 'Charging, unlock aur baaki dot animations.']]],
  ['Privacy', [['OsmiumPrivacy', 'Osmium Privacy app', B, 'Yehi app ban chuki hai. Kisi bhi row par tap karo. Lockdown set karke dabao to sirf PIN chalega: koi bhi 4 number.'], ['Privacy', 'Privacy dashboard', D, 'Agla kadam: har app ka internet yahin se band.'], ['Permission', 'Permission request', D, 'App kuch maange to saaf bhasha mein poochta hai.'], ['Network', 'Network', D, 'DNS, VPN aur kaun sa app net use kar raha hai.']]],
  ['System', [['Settings', 'Settings', 'v1.0', 'Android 17 ki stock Settings, hamare rang mein. Sabse upar Osmium Privacy jodi hai.'], ['Themes', 'Themes', D, '6 theme. Chunte hi poora phone badalta hai. Version 1.0 mein black and white wali aayegi.'], ['Widgets', 'Widgets', 'v1.1', 'Hamare apne widgets.'], ['Icons', 'App icons', 'v1.0', 'Smooth icon set.'], ['Update', 'System update', D, 'Bina reinstall ke naya version.']]],
  ['Calls aur messages', [['Incoming', 'Incoming call', D, 'Call aane par. Answer dabao.'], ['InCall', 'During a call', D, 'Call ke beech ki screen.'], ['Phone', 'Phone', D, 'Dialer aur recent calls.'], ['Contacts', 'Contacts', D, 'Contacts isi phone par rehte hain.'], ['Messages', 'Messages', D, 'SMS list, OTP alag se.'], ['Chat', 'Chat and keyboard', D, 'Chat aur hamara keyboard.']]],
  ['Baaki apps', [['Camera', 'Camera', 'v1.2', 'Seedhi saadi camera. Pro button dabao.'], ['CameraPro', 'Camera Pro', 'v1.2', 'Blackmagic se inspired: ISO, shutter, focus.'], ['Gallery', 'Osmium Gallery', B, 'Photo kholo, Share dabao: location hat jati hai. Delete kiya to Bin mein 30 din. Select se kai photo ek saath.'], ['Music', 'Music', D, 'Phone ke gaane.'], ['Recorder', 'Recorder', D, 'Awaaz record karo.'], ['Clock', 'Clock', D, 'Alarm, timer, stopwatch.'], ['Calculator', 'Calculator', D, 'Button dabao, asli hisaab karta hai.'], ['Calendar', 'Calendar', D, 'Din aur events.'], ['Files', 'Files', D, 'Phone ki files.'], ['Browser', 'Browser', D, 'Tracker rokne wala browser.']]]
];
const ORDER = LIST.flatMap((g) => g[1].map((s) => s[0]));
LIST.forEach((g) => g[1].forEach((s) => (INFO[s[0]] = s)));
INFO.Pin = ['Pin', 'Lockdown', B, 'Fingerprint band. Koi bhi 4 number dabao, phone khul jayega.'];
$('#list').innerHTML = LIST.map(([h, s]) => `<section><h3>${h}</h3><div>${s.map(([k, n, v]) => `<button data-k="${k}">${n}${v === B ? '<b>bana</b>' : ''}</button>`).join('')}</div></section>`).join('');
const LONG = { [B]: 'Ban gaya, phone par test baaki', [D]: 'Abhi sirf design', 'v1.0': 'Version 1.0 mein aayega', 'v1.1': 'Version 1.1 mein aayega', 'v1.2': 'Version 1.2 mein aayega', 'v2.0': 'Version 2.0 mein aayega' };
function about(key) {
  const [, n, v, t] = INFO[key];
  $('#name').textContent = n; $('#state').textContent = LONG[v]; $('#text').textContent = t;
  $('#state').classList.toggle('done', v === B);
  document.querySelectorAll('#list button').forEach((b) => b.setAttribute('aria-current', b.dataset.k === key));
}
const jump = (key) => { if (key === now && key === 'Boot') now = ''; phone.go(key); };
function tour(on) {
  clearInterval(touring); touring = 0;
  $('#play').textContent = on ? 'Roko' : 'Poora demo chalao';
  if (!on) return;
  jump('Boot');
  touring = setInterval(() => { const i = ORDER.indexOf(now) + 1; if (i && i < ORDER.length) phone.go(ORDER[i]); else tour(false); }, 5000);
}
$('#play').onclick = () => tour(!touring);
const step = (d) => { if (touring) tour(false); jump(ORDER[(Math.max(0, ORDER.indexOf(now)) + d + ORDER.length) % ORDER.length]); };
$('#next').onclick = () => step(1); $('#prev').onclick = () => step(-1);
$('#list').onclick = (e) => { const b = e.target.closest('button'); if (!b) return; if (touring) tour(false); jump(b.dataset.k); if (innerWidth < 720) $('#phone').scrollIntoView({ block: 'start', behavior: calm.matches ? 'auto' : 'smooth' }); };
$('#screen').addEventListener('pointerdown', () => { if (touring) tour(false); });
$('#kBack').onclick = () => phone.back(); $('#kHome').onclick = () => phone.home(); $('#kRecent').onclick = () => { if (!['Pin', 'Boot', 'Lock'].includes(now)) phone.go('Recents'); };
$('#kLock').onclick = () => { if (now !== 'Pin') phone.go(now === 'Lock' ? 'Main' : 'Lock'); };
function size() { scale = Math.min(1, Math.max(.6, (innerHeight - 100) / 893), (innerWidth < 720 ? innerWidth - 32 : innerWidth * .5) / 416); $('#phone').style.setProperty('--s', scale); }
addEventListener('resize', size); size(); setTheme(0); phone.go('Boot');
