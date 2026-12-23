// Every screen of the phone: its HTML template and its logic. {{x}} is filled from renderVals().
window.SCREENS = {};
window.DCLogic = class { constructor() { this.state = {}; } setState(p) { this.state = { ...this.state, ...(typeof p === 'function' ? p(this.state) : p) }; if (this.draw) this.draw(); } renderVals() { return {}; } };

/* ---------- Ambient ---------- */
SCREENS.Ambient = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<h1 style="position: absolute; width: 1px; height: 1px; margin: 0; overflow: hidden; clip-path: inset(50%)">Ambient clock, 13:08</h1><span style="height: 20px"></span>
<div style="display: flex; justify-content: center"><svg aria-hidden="true" width="350" height="350" viewBox="0 0 350 350" style="display: block"><sc-for list="{{art}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg></div>
<div style="display: flex; flex-direction: column; align-items: center; gap: 18px; font-size: 16px; color: #A3A3A3"><span>Tuesday 22 December</span><span style="display: flex; gap: 18px; color: #F5F5F5"><svg role="img" aria-label="Messages waiting" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{m}}"></path></svg><svg role="img" aria-label="Missed call" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{c}}"></path></svg></span><span>78%</span></div>
<div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px"><sc-for list="{{st}}" as="s" hint-placeholder-count="3"><button onClick="{{s.p}}" aria-pressed="{{s.on}}" style="height: 48px; border: 1px solid {{s.l}}; border-radius: 24px; background: transparent; color: {{s.c}}; font-size: 14px; font-weight: 600">{{s.n}}</button></sc-for></div>
</div>`, make() {
const SM = {
  Phone: 'M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z',
  Messages: 'M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  Contacts: 'M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8M4 20c.5-4 3.500-6 8-6s7.500 2 8 6',
  Settings: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Clock: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3.500 2',
  Calculator: 'M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8.500 7.500h7M8.500 12v.01M12 12v.01M15.500 12v.01M8.500 16.500v.01M12 16.500v.01M15.500 16.500v.01',
  Calendar: 'M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8 3v4M16 3v4',
  Files: 'M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  Gallery: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM4 16l4.500-4.500 4 4 2.500-2.500 5 5M15.500 8.500v.01',
  Camera: 'M5 8h2.500L9 5.500h6L16.500 8H19a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7',
  Music: 'M9 18V6l11-2v12M6.500 15.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5M17.500 13.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5',
  Recorder: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21',
  Browser: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18',
  Privacy: 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6zM9 12l2 2 4-4',
  Themes: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 3v18M12 8h7.500M12 12h9M12 16h7.500',
  Store: 'M5 8h14l1 11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM9 8V7a3 3 0 0 1 6 0v1',
  Maps: 'M12 21c-4-5-7-8-7-11.500a7 7 0 0 1 14 0C19 13 16 16 12 21zM12 7.500a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Notes: 'M7 3h8l4 4v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM9 11h6M9 15h6',
  Weather: 'M8 18a4 4 0 0 1 0-8a5 5 0 0 1 9.700 1A3.500 3.500 0 0 1 17 18z',
  Mail: 'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3.500 7.500L12 13l8.500-5.500'
};
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
const D5 = { 0: '01110100011000110001100011000101110', 1: '00100011000010000100001000010001110', 2: '01110100010000100110010001000011111', 3: '11110000010000101110000010000111110', 4: '00010001100101010010111110001000010', 8: '01110100011000101110100011000101110' };
class Component extends DCLogic {
  state = { k: 'Digits' };
  renderVals() {
    const k = this.state.k, h = 13, m = 8;
    const digit = (c, r) => { for (const [n, x, y] of [[1, 6, 3], [3, 13, 3], [0, 6, 12], [8, 13, 12]]) { const a = c - x, b = r - y; if (a >= 0 && a < 5 && b >= 0 && b < 7) return D5[n][b * 5 + a] === '1' ? .85 : -1; } return -1; };
    const ring = (c, r) => { const x = c - 12, y = r - 12, d = Math.hypot(x, y); const a = (Math.atan2(x, -y) + 2 * Math.PI) % (2 * Math.PI), H = ((h % 12 + m / 60) / 12) * 2 * Math.PI, M = (m / 60) * 2 * Math.PI; const hand = (t, L) => d <= L && Math.abs(x * Math.cos(t) + y * Math.sin(t)) < .75 && x * Math.sin(t) - y * Math.cos(t) > -.5; return hand(H, 6) || hand(M, 9.5) ? .95 : Math.abs(d - 11.5) < .5 ? .4 : -1; };
    const line = (c, r) => (r === 9 && c <= h + .5 ? .85 : r === 9 && c < 24 ? .15 : r === 14 && c <= Math.floor(m / 60 * 24) ? .85 : r === 14 && c < 24 ? .15 : -1);
    const f = { Digits: digit, Hands: ring, Lines: line }[k];
    return {
      art: field(25, 25, 14, (c, r) => { const v = f(c, r); return v < 0 ? 0 : v; }).filter((q, i) => f(i % 25, Math.floor(i / 25)) >= 0),
      m: SM.Messages, c: SM.Phone,
      st: ['Digits', 'Hands', 'Lines'].map((n) => ({ n, on: n === k, l: n === k ? '#F5F5F5' : '#3D3D3D', c: n === k ? '#F5F5F5' : '#A3A3A3', p: () => this.setState({ k: n }) }))
    };
  }
}
return Component; } };

/* ---------- Browser ---------- */
SCREENS.Browser = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Browser</h1><button aria-label="New tab" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"></path></svg></button></div><div style="display: flex; flex-direction: column; align-items: flex-start; gap: 2px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 120px; line-height: 120px; letter-spacing: -5px">214</span><span style="font-size: 16px; color: #A3A3A3">trackers blocked today</span></div>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px"><sc-for list="{{sites}}" as="s" hint-placeholder-count="8"><button style="padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 13px"><span style="width: 100%; height: 76px; border-radius: 24px; background: #171717; display: flex; align-items: center; justify-content: center; font-family: Doto, monospace; font-weight: 900; font-size: 34px">{{s.i}}</span>{{s.n}}</button></sc-for></div>
<div style="padding: 4px 18px; border-radius: 28px; background: #171717"><div style="height: 58px; display: flex; align-items: center; justify-content: space-between; font-size: 15px"><span style="font-weight: 500">Forget everything on close</span><button onClick="{{f1}}" aria-pressed="{{a}}" aria-label="{{l1}}" style="width: 60px; height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center"><span style="width: 60px; height: 34px; box-sizing: border-box; padding: 4px; border-radius: 17px; border: 1px solid #7A7A7A; background: {{sa.track}}; display: flex; justify-content: {{sa.side}}"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{sa.knob}}"></span></span></button></div><div style="height: 58px; display: flex; align-items: center; justify-content: space-between; font-size: 15px"><span style="font-weight: 500">Always ask before location</span><button onClick="{{f2}}" aria-pressed="{{b}}" aria-label="{{l2}}" style="width: 60px; height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center"><span style="width: 60px; height: 34px; box-sizing: border-box; padding: 4px; border-radius: 17px; border: 1px solid #7A7A7A; background: {{sb.track}}; display: flex; justify-content: {{sb.side}}"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{sb.knob}}"></span></span></button></div></div>
<label style="height: 60px; box-sizing: border-box; padding: 0 20px; border-radius: 30px; background: #F5F5F5; color: #111111; display: flex; align-items: center; gap: 12px"><svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 11h12v9H6zM9 11V8a3 3 0 0 1 6 0v3"></path></svg><input aria-label="Search or type an address" value="" placeholder="Search or type an address" style="flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; color: #111111; font: inherit; font-size: 16px"></label>
</div>`, make() {
const sw = (on) => ({ track: on ? '#F5F5F5' : 'transparent', side: on ? 'flex-end' : 'flex-start', knob: on ? '#111111' : '#A3A3A3' });
class Component extends DCLogic {
  state = { a: true, b: true };
  renderVals() {
    const { a, b } = this.state;
    return { a, b, sa: sw(a), sb: sw(b), l1: 'Forget everything on close', l2: 'Always ask before location', f1: () => this.setState({ a: !a }), f2: () => this.setState({ b: !b }),
      sites: ['News', 'Mail', 'Maps', 'Train', 'Code', 'Books', 'Films', 'Notes'].map((n) => ({ n, i: n[0] })) };
  }
}
return Component; } };

/* ---------- Calculator ---------- */
SCREENS.Calculator = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #E8E8E6; color: #111111">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Calculator</h1></div><div style="display: flex; flex-direction: column; align-items: flex-end; gap: 8px" aria-live="polite"><span style="min-height: 26px; font-size: 20px; color: #575757">{{past}}</span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 76px; line-height: 80px; letter-spacing: -3px">{{now}}</span></div>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 10px"><sc-for list="{{keys}}" as="k" hint-placeholder-count="20"><button onClick="{{k.p}}" aria-label="{{k.a}}" style="aspect-ratio: 1 / 1; border: 0; border-radius: 50%; background: {{k.b}}; color: {{k.c}}; font-family: Doto, monospace; font-weight: 900; font-size: 34px">{{k.t}}</button></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { cur: '450', acc: 1200, op: '+', fresh: false };
  press(t) {
    const s = this.state;
    const show = (n) => String(Math.round(n * 1e6) / 1e6).slice(0, 8);
    const run = () => { const a = s.acc, b = parseFloat(s.cur); return s.op === '+' ? a + b : s.op === '-' ? a - b : s.op === '\u00d7' ? a * b : b === 0 ? NaN : a / b; };
    if (/^[0-9]$/.test(t)) return this.setState({ cur: s.fresh || s.cur === '0' ? t : (s.cur + t).slice(0, 8), fresh: false });
    if (t === '.') return this.setState({ cur: s.fresh ? '0.' : s.cur.includes('.') ? s.cur : s.cur + '.', fresh: false });
    if (t === 'C') return this.setState({ cur: '0', acc: null, op: null, fresh: false });
    if (t === '<') return this.setState({ cur: s.cur.length > 1 ? s.cur.slice(0, -1) : '0' });
    if (t === '%') return this.setState({ cur: show(parseFloat(s.cur) / 100) });
    const r = s.op && s.acc !== null && !s.fresh ? run() : parseFloat(s.cur);
    const bad = !Number.isFinite(r);
    this.setState({ cur: bad ? 'Error' : show(r), acc: bad || t === '=' ? null : r, op: bad || t === '=' ? null : t, fresh: true });
  }
  renderVals() {
    const s = this.state, name = { C: 'Clear', '<': 'Delete', '%': 'Percent', '\u00f7': 'Divide', '\u00d7': 'Multiply', '-': 'Minus', '+': 'Plus', '=': 'Equals', '.': 'Point' };
    return {
      now: s.cur, past: s.op ? s.acc + ' ' + s.op : '',
      keys: ['C', '<', '%', '\u00f7', '7', '8', '9', '\u00d7', '4', '5', '6', '-', '1', '2', '3', '+', '0', '.', '00', '='].map((t) => {
        const op = '\u00f7\u00d7-+'.includes(t), eq = t === '=';
        return { t, a: name[t] || t, b: eq ? '#111111' : op ? '#CFCFCC' : '#FFFFFF', c: eq ? '#F5F5F5' : '#111111', p: () => { if (t === '00') { if (!s.fresh && s.cur !== '0') this.setState({ cur: (s.cur + '00').slice(0, 8) }); } else this.press(t); } };
      })
    };
  }
}
return Component; } };

/* ---------- Calendar ---------- */
SCREENS.Calendar = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">December</h1><button aria-label="Add event" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"></path></svg></button></div><div><div style="display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); padding-bottom: 8px; text-align: center; font-size: 13px; color: #A3A3A3"><span>Mon</span><span>Tue</span><span>Wed</span><span>Thu</span><span>Fri</span><span>Sat</span><span>Sun</span></div>
<div style="display: grid; grid-template-columns: repeat(7, minmax(0, 1fr)); row-gap: 6px"><sc-for list="{{days}}" as="d" hint-placeholder-count="35"><button onClick="{{d.p}}" aria-label="{{d.a}}" aria-pressed="{{d.on}}" style="height: 60px; padding: 0; border: 0; border-radius: 25px; background: {{d.b}}; color: {{d.c}}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 24px; line-height: 24px">{{d.n}}</span><span style="height: 6px; display: flex; gap: 3px"><sc-for list="{{d.e}}" as="e" hint-placeholder-count="1"><span style="width: 6px; height: 6px; border-radius: 50%; background: currentColor"></span></sc-for></span></button></sc-for></div></div>
<div style="height: 280px; display: flex; flex-direction: column; gap: 10px"><span style="font-size: 16px; font-weight: 600">{{title}}</span><sc-for list="{{ev}}" as="e" hint-placeholder-count="3"><div style="height: 70px; box-sizing: border-box; padding: 0 18px; border-radius: 24px; background: #171717; display: grid; grid-template-columns: 84px 1fr; align-items: center"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 24px">{{e.t}}</span><span style="font-size: 15px; font-weight: 500">{{e.n}}</span></div></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { d: 22 };
  renderVals() {
    const ev = { 3: [['18:00', 'Dentist']], 9: [['10:00', 'Bill payment']], 15: [['20:00', 'Dinner with Kabir']], 22: [['11:30', 'Team meeting'], ['17:00', 'Pick up parcel'], ['20:30', 'Call Meera']], 25: [['12:00', 'Christmas lunch']], 27: [['19:00', 'Meet Diya'], ['21:00', 'Movie']], 31: [['22:00', 'New year eve']] };
    const s = this.state.d, week = ['Tuesday', 'Wednesday', 'Thursday', 'Friday', 'Saturday', 'Sunday', 'Monday'];
    return {
      title: week[(s - 1) % 7] + ' ' + s,
      ev: (ev[s] || [['Free', 'Nothing planned']]).map(([t, n]) => ({ t, n })),
      days: Array.from({ length: 35 }, (_, i) => { const n = i; const ok = n >= 1 && n <= 31, on = n === s; return { n: ok ? n : '', a: ok ? n + ' December' : 'Empty', on, b: on ? '#F5F5F5' : 'transparent', c: on ? '#111111' : '#F5F5F5', e: ok && ev[n] ? ev[n].map(() => ({})) : [], p: () => ok && this.setState({ d: n }) }; })
    };
  }
}
return Component; } };

/* ---------- Camera ---------- */
SCREENS.Camera = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<h1 style="position: absolute; width: 1px; height: 1px; margin: 0; overflow: hidden; clip-path: inset(50%)">Camera</h1>
<div style="display: flex; justify-content: space-between; align-items: center; gap: 8px; font-size: 14px; font-weight: 600"><button onClick="{{flash}}" style="height: 48px; padding: 0 18px; border: 0; border-radius: 24px; background: {{fb}}; color: {{fc}}">{{flashName}}</button><button onClick="{{timer}}" style="height: 48px; padding: 0 18px; border: 0; border-radius: 24px; background: {{tb}}; color: {{tcol}}">{{timerName}}</button><a href="CameraPro.dc.html" style="margin-left: auto; height: 48px; box-sizing: border-box; padding: 0 24px; border-radius: 24px; background: #F5F5F5; color: #111111; text-decoration: none; display: flex; align-items: center; font-family: Doto, monospace; font-weight: 900; font-size: 24px">Pro</a></div>
<div style="position: relative; height: 516px; border-radius: 32px; overflow: hidden; background: #0D0D0D"><svg role="img" aria-label="Viewfinder showing hills and a low sun" width="350" height="516" viewBox="0 0 350 516"><sc-for list="{{view}}" as="d" hint-placeholder-count="20"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="#F5F5F5" fill-opacity="{{d.o}}"></circle></sc-for></svg>
<div style="position: absolute; left: 0; right: 0; bottom: 14px; display: flex; justify-content: center"><div style="display: flex; gap: 4px; padding: 4px; border-radius: 28px; background: rgba(0,0,0,0.82)"><sc-for list="{{zoom}}" as="z" hint-placeholder-count="3"><button onClick="{{z.p}}" aria-label="{{z.a}}" aria-pressed="{{z.on}}" style="width: 48px; height: 48px; padding: 0; border: 0; border-radius: 50%; background: {{z.b}}; color: {{z.c}}; font-size: 14px; font-weight: 600">{{z.n}}</button></sc-for></div></div></div>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 6px"><sc-for list="{{modes}}" as="m" hint-placeholder-count="4"><button onClick="{{m.p}}" aria-pressed="{{m.on}}" style="height: 44px; padding: 0; border: 0; border-radius: 22px; background: {{m.b}}; color: {{m.c}}; font-size: 14px; font-weight: 600">{{m.n}}</button></sc-for></div>
<div style="display: flex; justify-content: space-between; align-items: center; padding: 0 12px"><button aria-label="{{shotLabel}}" style="width: 64px; height: 64px; padding: 0; border: 0; border-radius: 22px; background: #171717; color: #F5F5F5; font-family: Doto, monospace; font-weight: 900; font-size: 30px">{{shots}}</button><button onClick="{{shoot}}" aria-label="{{act}}" style="width: 94px; height: 94px; padding: 0; border: 3px solid #F5F5F5; border-radius: 50%; background: transparent; display: flex; align-items: center; justify-content: center"><span style="width: {{core}}; height: {{core}}; border-radius: {{coreR}}; background: #F5F5F5"></span></button><button onClick="{{turn}}" aria-label="Switch camera" style="width: 64px; height: 64px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M4 9a8 8 0 0 1 14-3l2 2M20 4v4h-4M20 15a8 8 0 0 1-14 3l-2-2M4 20v-4h4"></path></svg></button></div>
</div>`, make() {
const paint = (f, w, h, p) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(.08, Math.min(1, f((c + .5) / w, (r + .5) / w))); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.12 + .36 * v), o: .25 + .75 * v }); } return o; };
class Component extends DCLogic {
  state = { m: 'Photo', z: 1, flash: 0, timer: 0, shots: 9, rec: false, front: false };
  scene() {
    const s = this.state, k = [s.z, s.m === 'Night', s.front].join();
    if (this.key === k) return this.memo;
    const zoom = [.6, 1, 2][s.z], boost = s.m === 'Night' ? 1.5 : 1;
    const hills = (x, y) => Math.hypot(x - .68, y - .42) < .125 ? 1 : y > 1.08 + .07 * Math.sin(x * 6 + 2) ? .9 : y > .88 + .12 * Math.sin(x * 5) ? .5 : y > .74 + .1 * Math.cos(x * 4) ? .3 : .05 + .09 * y;
    const face = (x, y) => Math.hypot(x - .5, (y - .62) * .85) < .2 ? .95 : Math.hypot((x - .5) * .8, y - 1.3) < .36 ? .7 : .1;
    const f = s.front ? face : hills;
    this.key = k;
    return (this.memo = paint((x, y) => boost * f(.5 + (x - .5) / zoom, .74 + (y - .74) / zoom), 25, 37, 14));
  }
  renderVals() {
    const s = this.state, look = (on) => ({ on, b: on ? '#F5F5F5' : 'transparent', c: on ? '#111111' : '#F5F5F5' });
    const chip = (on) => (on ? ['#F5F5F5', '#111111'] : ['#171717', '#F5F5F5']), [fb, fc] = chip(s.flash), [tb, tcol] = chip(s.timer), video = s.m === 'Video';
    return {
      view: this.scene(), fb, fc, tb, tcol,
      flashName: ['Flash off', 'Flash auto', 'Flash on'][s.flash], flash: () => this.setState({ flash: (s.flash + 1) % 3 }),
      timerName: ['No timer', '3 sec', '10 sec'][s.timer], timer: () => this.setState({ timer: (s.timer + 1) % 3 }),
      zoom: ['.6', '1x', '2'].map((n, i) => ({ n, a: ['Wide', 'Normal', 'Zoom 2 times'][i], ...look(i === s.z), p: () => this.setState({ z: i }) })),
      modes: ['Night', 'Photo', 'Video', 'Portrait'].map((n) => ({ n, ...look(n === s.m), p: () => this.setState({ m: n, rec: false }) })),
      shots: s.shots, shotLabel: s.shots + ' photos in gallery', act: video ? (s.rec ? 'Stop video' : 'Start video') : 'Take photo',
      core: s.rec ? '34px' : '76px', coreR: s.rec ? '9px' : '50%',
      shoot: () => this.setState(video ? { rec: !s.rec, shots: s.rec ? s.shots + 1 : s.shots } : { shots: s.shots + 1 }), turn: () => this.setState({ front: !s.front })
    };
  }
}
return Component; } };

/* ---------- CameraPro ---------- */
SCREENS.CameraPro = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<h1 style="position: absolute; width: 1px; height: 1px; margin: 0; overflow: hidden; clip-path: inset(50%)">Camera</h1>
<div style="display: flex; justify-content: space-between; align-items: center; height: 48px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 40px; line-height: 44px; letter-spacing: -2px">{{tc}}</span><span style="text-align: right; font-size: 13px; line-height: 17px; color: #A3A3A3"><span style="color: #F5F5F5; font-weight: 600">{{status}}</span><br>1h 42m left</span></div>
<div style="display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 6px"><sc-for list="{{stats}}" as="s" hint-placeholder-count="5"><button onClick="{{s.p}}" aria-pressed="{{s.on}}" style="height: 60px; padding: 0; border: 0; border-radius: 20px; background: {{s.b}}; color: {{s.c}}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 3px"><span style="font-size: 12px">{{s.n}}</span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 21px; line-height: 21px; letter-spacing: -1px">{{s.v}}</span></button></sc-for></div>
<div style="position: relative; height: 406px; border-radius: 28px; overflow: hidden; background: #0D0D0D; outline: {{frame}} solid #F5F5F5">
<svg role="img" aria-label="Viewfinder showing hills and a low sun" width="350" height="406" viewBox="0 0 350 406"><sc-for list="{{view}}" as="d" hint-placeholder-count="20"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="#F5F5F5" fill-opacity="{{d.o}}"></circle></sc-for><sc-if value="{{guides}}" hint-placeholder-val="{{ true }}"><path d="M116.500 0v406M233.500 0v406M0 135.500h350M0 270.500h350" stroke="#F5F5F5" stroke-opacity="0.55" stroke-width="1" fill="none"></path></sc-if></svg>
<div style="position: absolute; left: 10px; bottom: 10px; width: 132px; box-sizing: border-box; padding: 10px; border-radius: 18px; background: rgba(0,0,0,0.82)"><svg role="img" aria-label="Histogram" width="112" height="44" viewBox="0 0 112 44" style="display: block"><sc-for list="{{histo}}" as="h" hint-placeholder-count="40"><circle cx="{{h.x}}" cy="{{h.y}}" r="2.400" fill="#F5F5F5"></circle></sc-for></svg></div>
<div style="position: absolute; right: 10px; bottom: 10px; box-sizing: border-box; padding: 10px; border-radius: 18px; background: rgba(0,0,0,0.82); display: flex; flex-direction: column; gap: 6px; font-size: 12px"><sc-for list="{{audio}}" as="m" hint-placeholder-count="2"><span style="display: flex; align-items: center; gap: 6px"><span style="width: 9px">{{m.n}}</span><sc-for list="{{m.d}}" as="d" hint-placeholder-count="12"><span style="width: 6px; height: 6px; border-radius: 50%; background: {{d.c}}"></span></sc-for></span></sc-for></div></div>
<div style="padding: 10px 16px 4px; border-radius: 26px; background: #171717; display: flex; flex-direction: column"><span style="display: flex; justify-content: space-between; font-size: 14px"><span style="font-weight: 600">{{dialName}}</span><span style="color: #A3A3A3">{{dialHint}}</span></span><div style="display: flex; justify-content: space-between"><sc-for list="{{dial}}" as="d" hint-placeholder-count="6"><button onClick="{{d.p}}" aria-pressed="{{d.on}}" style="flex: 1; height: 52px; padding: 0; border: 0; background: transparent; color: {{d.c}}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px; font-size: 12px"><span style="height: 18px; display: flex; align-items: center"><span style="width: {{d.s}}; height: {{d.s}}; border-radius: 50%; background: {{d.c}}"></span></span>{{d.v}}</button></sc-for></div></div>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 6px"><sc-for list="{{tools}}" as="t" hint-placeholder-count="4"><button onClick="{{t.p}}" aria-pressed="{{t.on}}" style="height: 44px; padding: 0; border: 1px solid {{t.l}}; border-radius: 22px; background: {{t.b}}; color: {{t.c}}; font-size: 14px; font-weight: 600">{{t.n}}</button></sc-for></div>
<div style="display: flex; justify-content: space-between; align-items: center"><a href="Camera.dc.html" style="width: 72px; height: 60px; border-radius: 20px; background: #171717; color: #F5F5F5; font-size: 14px; font-weight: 600; text-decoration: none; display: flex; align-items: center; justify-content: center">Simple</a><button onClick="{{rec}}" aria-label="{{recLabel}}" style="width: 86px; height: 86px; padding: 0; border: 3px solid #F5F5F5; border-radius: 50%; background: transparent; display: flex; align-items: center; justify-content: center"><span style="width: {{core}}; height: {{core}}; border-radius: {{coreR}}; background: #F5F5F5"></span></button><button onClick="{{mode}}" style="width: 72px; height: 60px; padding: 0; border: 0; border-radius: 20px; background: #171717; color: #F5F5F5; font-size: 14px; font-weight: 600">{{modeName}}</button></div>
</div>`, make() {
const paint = (f, w, h, p) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(.08, Math.min(1, f((c + .5) / w, (r + .5) / w))); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.12 + .36 * v), o: .25 + .75 * v }); } return o; };
class Component extends DCLogic {
  state = { sel: 'ISO', FPS: 0, Shutter: 2, ISO: 2, WB: 4, Focus: 0, Guides: true, Zebra: false, Peaking: false, Steady: true, rec: false, f: 0, video: true };
  componentWillUnmount() { clearInterval(this.timer); }
  toggleRec() {
    if (!this.state.video) return;
    const on = !this.state.rec;
    clearInterval(this.timer);
    if (on) { const t0 = Date.now(); this.timer = setInterval(() => this.setState({ f: (Date.now() - t0) / 1000 }), 200); }
    this.setState({ rec: on, f: on ? 0 : this.state.f });
  }
  scene(gain) {
    const s = this.state, k = [gain, s.Zebra, s.Peaking].join();
    if (this.key === k) return this.memo;
    const W = 25, H = 29, P = 14, out = [], bins = Array(16).fill(0);
    const f = (x, y) => Math.hypot(x - .68, y - .3) < .12 ? .95 : y > .86 + .07 * Math.sin(x * 6 + 2) ? .5 : y > .66 + .12 * Math.sin(x * 5) ? .3 : y > .54 + .1 * Math.cos(x * 4) ? .18 : .05 + .06 * y;
    for (let r = 0; r < H; r++) for (let c = 0; c < W; c++) {
      const x = (c + .5) / W, y = (r + .5) / W, raw = f(x, y), v = Math.min(1, raw * gain);
      bins[Math.min(15, Math.floor(v * 15.99))]++;
      const edge = s.Peaking && Math.abs(raw - f(x, y - 1 / W)) > .1, stripe = s.Zebra && v > .9 && (r + c) % 3 === 0;
      out.push({ x: (c + .5) * P, y: (r + .5) * P, r: stripe ? 1.5 : edge ? 6.8 : P * (.1 + .36 * v), o: edge ? 1 : .22 + .7 * v });
    }
    const top = Math.max(...bins.slice(1)), histo = [];
    bins.forEach((n, i) => { const h = n ? Math.max(1, Math.round(Math.min(1, Math.sqrt(n / top)) * 6)) : 0; for (let j = 0; j < h; j++) histo.push({ x: 4 + i * 6.9, y: 40 - j * 7 }); });
    this.key = k;
    return (this.memo = { view: out, histo });
  }
  renderVals() {
    const s = this.state;
    const V = { FPS: ['24', '25', '30', '60'], Shutter: ['45°', '90°', '180°', '270°', '360°'], ISO: ['100', '200', '400', '800', '1600', '3200'], WB: ['2800', '3200', '4300', '5000', '5600', '6500'], Focus: ['Auto', '0.1', '0.5', '1 m', '3 m', '∞'] };
    const hint = { FPS: 'Frames per second', Shutter: 'Shutter angle', ISO: 'Sensor brightness', WB: 'White balance, kelvin', Focus: 'Focus distance' };
    const gain = Math.pow(2, (s.ISO - 2) * .6) * Math.pow([.25, .5, 1, 1.5, 2][s.Shutter], .6);
    const pick = (on) => ({ on, b: on ? '#F5F5F5' : '#171717', c: on ? '#111111' : '#F5F5F5', l: on ? '#F5F5F5' : '#4A4A4A' });
    const two = (n) => String(Math.floor(n)).padStart(2, '0'), fps = Number(V.FPS[s.FPS]);
    const loud = (o) => s.rec ? 5 + Math.round(4 * Math.abs(Math.sin(s.f * 3 + o))) : 4 + o;
    return {
      ...this.scene(gain), guides: s.Guides, frame: s.rec ? '3px' : '0px',
      tc: s.video ? two(s.f / 60) + ':' + two(s.f % 60) + ':' + two((s.f % 1) * fps) : 'PHOTO',
      status: s.rec ? 'Recording' : s.video ? '4K, H.265' : 'RAW + JPEG',
      stats: Object.keys(V).map((n) => ({ n, v: V[n][s[n]], ...pick(n === s.sel), p: () => this.setState({ sel: n }) })),
      dialName: s.sel === 'WB' ? 'White balance' : s.sel, dialHint: hint[s.sel],
      dial: V[s.sel].map((v, i) => ({ v, on: i === s[s.sel], s: i === s[s.sel] ? '18px' : '8px', c: i === s[s.sel] ? '#F5F5F5' : '#A3A3A3', p: () => this.setState({ [s.sel]: i }) })),
      tools: ['Guides', 'Zebra', 'Peaking', 'Steady'].map((n) => ({ n, ...pick(s[n]), p: () => this.setState({ [n]: !s[n] }) })),
      audio: ['L', 'R'].map((n, k) => ({ n, d: Array.from({ length: 12 }, (_, i) => ({ c: i < loud(k) ? '#F5F5F5' : '#4A4A4A' })) })),
      rec: () => this.toggleRec(), recLabel: !s.video ? 'Take photo' : s.rec ? 'Stop recording' : 'Start recording', core: s.rec ? '32px' : '68px', coreR: s.rec ? '8px' : '50%',
      mode: () => { clearInterval(this.timer); this.setState({ video: !s.video, rec: false, f: 0 }); }, modeName: s.video ? 'Photo' : 'Video'
    };
  }
}
return Component; } };

/* ---------- Chat ---------- */
SCREENS.Chat = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 0 0; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; align-items: center; gap: 12px; padding: 0 20px"><button aria-label="Back" style="width: 48px; height: 48px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M15 5l-7 7 7 7"></path></svg></button><h1 style="flex: 1; margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 36px; line-height: 40px">Meera</h1><button aria-label="Call Meera" style="width: 48px; height: 48px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h3l2 5-2.500 1.500a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z"></path></svg></button></div>
<div style="flex: 1; min-height: 0; padding: 16px 20px; display: flex; flex-direction: column; justify-content: flex-end; gap: 8px; font-size: 16px; line-height: 22px; overflow: hidden">
<span style="align-self: center; font-size: 13px; color: #A3A3A3">Today</span>
<sc-for list="{{msgs}}" as="m" hint-placeholder-count="4"><span style="max-width: 250px; padding: 10px 16px; border-radius: 22px; align-self: {{m.a}}; background: {{m.b}}; color: {{m.c}}">{{m.x}}</span></sc-for></div>
<div style="padding: 0 12px 10px; display: flex; gap: 8px"><div style="flex: 1; min-height: 52px; box-sizing: border-box; padding: 14px 18px; border-radius: 26px; background: #171717; font-size: 16px; line-height: 24px">{{draft}}<span aria-hidden="true" style="display: inline-block; width: 2px; height: 20px; margin-left: 2px; background: #F5F5F5; vertical-align: middle"></span></div><button onClick="{{send}}" aria-label="Send" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20V5M5 12l7-7 7 7"></path></svg></button></div>
<div style="padding: 10px 6px 24px; background: #111111; display: flex; flex-direction: column; gap: 8px">
<div style="display: flex; justify-content: space-between; padding: 0 10px 2px; font-size: 13px; color: #A3A3A3"><span>Keyboard, no internet access</span><span>English, हिन्दी</span></div>
<sc-for list="{{rows}}" as="r" hint-placeholder-count="4"><div style="display: flex; justify-content: center; gap: 5px"><sc-for list="{{r.k}}" as="k" hint-placeholder-count="10"><button onClick="{{k.p}}" aria-label="{{k.aria}}" style="width: {{k.w}}; height: 48px; padding: 0; border: 0; border-radius: 14px; background: {{k.b}}; color: {{k.c}}; font-size: {{k.f}}; font-weight: 500">{{k.t}}</button></sc-for></div></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { draft: 'On my way', sent: [] };
  renderVals() {
    const add = (s) => () => this.setState({ draft: (this.state.draft + s).slice(0, 60) });
    const key = (t) => ({ t, aria: t, p: add(t), w: '33px', b: '#2A2A2A', c: '#F5F5F5', f: '20px' });
    const wide = (t, aria, p, w, on) => ({ t, aria, p, w, b: on ? '#F5F5F5' : '#3D3D3D', c: on ? '#111111' : '#F5F5F5', f: '14px' });
    const send = () => { if (this.state.draft.trim()) this.setState({ sent: [...this.state.sent, this.state.draft.trim()].slice(-3), draft: '' }); };
    const base = [['Are you coming today?', 0], ['Yes, around 7', 1], ['Bring the charger please', 0], ['Reached home, call you later', 0]];
    return {
      draft: this.state.draft, send,
      msgs: [...base, ...this.state.sent.map((x) => [x, 1])].map(([x, me]) => ({ x, a: me ? 'flex-end' : 'flex-start', b: me ? '#F5F5F5' : '#1F1F1F', c: me ? '#111111' : '#F5F5F5' })),
      rows: [{ k: [...'qwertyuiop'].map(key) }, { k: [...'asdfghjkl'].map(key) },
        { k: [...[...'zxcvbnm'].map(key), wide('Del', 'Delete', () => this.setState({ draft: this.state.draft.slice(0, -1) }), '66px')] },
        { k: [wide(',', 'Comma', add(','), '48px'), wide('space', 'Space', add(' '), '190px'), wide('.', 'Full stop', add('.'), '48px'), wide('Send', 'Send', send, '72px', true)] }]
    };
  }
}
return Component; } };

/* ---------- Clock ---------- */
SCREENS.Clock = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Clock</h1><button aria-label="Add alarm" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"></path></svg></button></div><div role="img" aria-label="Clock dial made of 60 dots, 12:55" style="position: relative; width: 320px; height: 320px; align-self: center"><svg aria-hidden="true" width="320" height="320" viewBox="0 0 320 320"><sc-for list="{{ring}}" as="r" hint-placeholder-count="60"><circle cx="{{r.x}}" cy="{{r.y}}" r="{{r.r}}" fill="{{r.c}}"></circle></sc-for></svg><div style="position: absolute; inset: 0; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 70px; line-height: 70px; letter-spacing: -3px">12:55</span><span style="font-size: 15px; color: #A3A3A3">Tuesday</span></div></div>
<div style="display: flex; flex-direction: column; gap: 10px"><sc-for list="{{al}}" as="a" hint-placeholder-count="3"><div style="height: 84px; box-sizing: border-box; padding: 0 18px; border-radius: 28px; background: #171717; display: flex; align-items: center; justify-content: space-between"><span style="display: flex; flex-direction: column; gap: 4px; color: {{a.c}}"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 36px; line-height: 36px">{{a.t}}</span><span style="font-size: 13px">{{a.n}}</span></span><button onClick="{{a.flip}}" aria-pressed="{{a.on}}" aria-label="{{a.t}}" style="width: 60px; height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center"><span style="width: 60px; height: 34px; box-sizing: border-box; padding: 4px; border-radius: 17px; border: 1px solid #7A7A7A; background: {{a.s.track}}; display: flex; justify-content: {{a.s.side}}"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{a.s.knob}}"></span></span></button></div></sc-for></div>
<div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; padding: 6px; border-radius: 32px; background: #171717"><button aria-pressed="true" style="height: 48px; border: 0; border-radius: 24px; background: #F5F5F5; color: #111111; font-size: 14px; font-weight: 600">Alarm</button><button style="height: 48px; border: 0; border-radius: 24px; background: transparent; color: #F5F5F5; font-size: 14px; font-weight: 600">Timer</button><button style="height: 48px; border: 0; border-radius: 24px; background: transparent; color: #F5F5F5; font-size: 14px; font-weight: 600">Stopwatch</button></div>
</div>`, make() {
const sw = (on) => ({ track: on ? '#F5F5F5' : 'transparent', side: on ? 'flex-end' : 'flex-start', knob: on ? '#111111' : '#A3A3A3' });
class Component extends DCLogic {
  state = { 0: true, 1: false, 2: true };
  renderVals() {
    return {
      ring: Array.from({ length: 60 }, (_, i) => { const a = (i / 60) * 2 * Math.PI, big = i % 5 === 0; return { x: 160 + 148 * Math.sin(a), y: 160 - 148 * Math.cos(a), r: big ? 6 : 4, c: i <= 55 ? '#F5F5F5' : '#3D3D3D' }; }),
      al: [['06:30', 'Weekdays'], ['08:00', 'Weekend'], ['22:30', 'Wind down, every day']].map(([t, n], i) => ({ t, n, on: this.state[i], c: this.state[i] ? '#F5F5F5' : '#8C8C8C', s: sw(this.state[i]), flip: () => this.setState({ [i]: !this.state[i] }) }))
    };
  }
}
return Component; } };

/* ---------- Contacts ---------- */
SCREENS.Contacts = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Contacts</h1><button aria-label="Add contact" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"></path></svg></button></div><label style="height: 52px; box-sizing: border-box; padding: 0 18px; border-radius: 26px; background: #171717; color: #A3A3A3; display: flex; align-items: center; gap: 12px"><svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16 16l5 5"></path></svg><input aria-label="Search contacts" placeholder="Search contacts" style="flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; color: #F5F5F5; font: inherit; font-size: 16px"></label><div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px"><sc-for list="{{fav}}" as="f" hint-placeholder-count="4"><button style="padding: 0; border: 0; background: transparent; color: inherit; display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 14px"><span style="width: 76px; height: 76px; border-radius: 50%; background: {{f.b}}; color: {{f.c}}; display: flex; align-items: center; justify-content: center; font-family: Doto, monospace; font-weight: 900; font-size: 38px">{{f.i}}</span>{{f.n}}</button></sc-for></div>
<div style="display: flex; gap: 14px"><div style="flex: 1; display: flex; flex-direction: column"><sc-for list="{{people}}" as="p" hint-placeholder-count="8"><button style="height: 58px; padding: 0; border: 0; background: transparent; color: inherit; display: grid; grid-template-columns: 44px 1fr; align-items: center; text-align: left"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 30px">{{p.l}}</span><span style="display: flex; flex-direction: column"><span style="font-size: 16px; font-weight: 500">{{p.n}}</span><span style="font-size: 13px; color: #A3A3A3">{{p.k}}</span></span></button></sc-for></div>
<div aria-hidden="true" style="width: 14px; display: flex; flex-direction: column; justify-content: space-between; align-items: center"><sc-for list="{{az}}" as="a" hint-placeholder-count="26"><span style="width: {{a.s}}; height: {{a.s}}; border-radius: 50%; background: {{a.c}}"></span></sc-for></div></div>
</div>`, make() {
class Component extends DCLogic {
  renderVals() {
    const has = 'ADIKMNRST';
    return {
      fav: [['Meera', '#F5F5F5', '#111111'], ['Kabir', '#171717', '#F5F5F5'], ['Diya', '#171717', '#F5F5F5'], ['Rohan', '#171717', '#F5F5F5']].map(([n, b, c]) => ({ n, b, c, i: n[0] })),
      people: [['A', 'Aarav', 'Mobile'], ['', 'Ananya', 'Work'], ['D', 'Diya', 'Mobile'], ['I', 'Ishaan', 'Mobile'], ['K', 'Kabir', 'Mobile'], ['M', 'Meera', 'Home'], ['N', 'Nisha', 'Work'], ['R', 'Rohan', 'Mobile']].map(([l, n, k]) => ({ l, n, k })),
      az: Array.from({ length: 26 }, (_, i) => { const on = has.includes(String.fromCharCode(65 + i)); return { s: on ? '10px' : '5px', c: on ? '#F5F5F5' : '#4A4A4A' }; })
    };
  }
}
return Component; } };

/* ---------- Drawer ---------- */
SCREENS.Drawer = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 28px 20px 24px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; flex-direction: column; gap: 14px"><span aria-hidden="true" style="align-self: center; width: 44px; height: 5px; border-radius: 3px; background: #5A5A5A"></span>
<label style="height: 56px; box-sizing: border-box; padding: 0 20px; border-radius: 28px; background: #171717; color: #A3A3A3; display: flex; align-items: center; gap: 12px"><svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16 16l5 5"></path></svg><input aria-label="Search apps" placeholder="Search apps" value="{{q}}" onChange="{{type}}" style="flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; color: #F5F5F5; font: inherit; font-size: 16px"></label></div>
<div style="flex: 1; min-height: 0; padding-top: 20px; display: flex; flex-direction: column; gap: 20px">
<sc-if value="{{idle}}" hint-placeholder-val="{{ true }}"><div style="padding: 16px 0; border-radius: 32px; background: #171717; display: grid; grid-template-columns: repeat(4, minmax(0, 1fr))"><sc-for list="{{top}}" as="k" hint-placeholder-count="4"><button style="padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 13px"><span style="width: 60px; height: 60px; border-radius: 50%; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="27" height="27" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.d}}"></path></svg></span>{{k.n}}</button></sc-for></div></sc-if>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); row-gap: 18px"><sc-for list="{{all}}" as="k" hint-placeholder-count="20"><button style="padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 13px"><span style="width: 60px; height: 60px; border-radius: 50%; background: #171717; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="27" height="27" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.d}}"></path></svg></span>{{k.n}}</button></sc-for></div>
<sc-if value="{{none}}" hint-placeholder-val="{{ false }}"><span style="align-self: center; font-size: 16px; color: #A3A3A3">No app with that name</span></sc-if></div>
</div>`, make() {
const SM = {
  Phone: 'M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z',
  Messages: 'M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  Contacts: 'M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8M4 20c.5-4 3.500-6 8-6s7.500 2 8 6',
  Settings: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Clock: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3.500 2',
  Calculator: 'M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8.500 7.500h7M8.500 12v.01M12 12v.01M15.500 12v.01M8.500 16.500v.01M12 16.500v.01M15.500 16.500v.01',
  Calendar: 'M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8 3v4M16 3v4',
  Files: 'M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  Gallery: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM4 16l4.500-4.500 4 4 2.500-2.500 5 5M15.500 8.500v.01',
  Camera: 'M5 8h2.500L9 5.500h6L16.500 8H19a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7',
  Music: 'M9 18V6l11-2v12M6.500 15.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5M17.500 13.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5',
  Recorder: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21',
  Browser: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18',
  Privacy: 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6zM9 12l2 2 4-4',
  Themes: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 3v18M12 8h7.500M12 12h9M12 16h7.500',
  Store: 'M5 8h14l1 11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM9 8V7a3 3 0 0 1 6 0v1',
  Maps: 'M12 21c-4-5-7-8-7-11.500a7 7 0 0 1 14 0C19 13 16 16 12 21zM12 7.500a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Notes: 'M7 3h8l4 4v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM9 11h6M9 15h6',
  Weather: 'M8 18a4 4 0 0 1 0-8a5 5 0 0 1 9.700 1A3.500 3.500 0 0 1 17 18z',
  Mail: 'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3.500 7.500L12 13l8.500-5.500'
};
class Component extends DCLogic {
  state = { q: '' };
  renderVals() {
    const q = this.state.q.trim().toLowerCase(), mk = (n) => ({ n, d: SM[n] });
    const all = Object.keys(SM).sort().filter((n) => n.toLowerCase().includes(q));
    return { q: this.state.q, type: (e) => this.setState({ q: e && e.target ? e.target.value : '' }), idle: !q, none: !all.length, top: ['Phone', 'Messages', 'Camera', 'Browser'].map(mk), all: all.map(mk) };
  }
}
return Component; } };

/* ---------- Files ---------- */
SCREENS.Files = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Files</h1><button aria-label="Search files" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16 16l5 5"></path></svg></button></div><div style="padding: 18px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 14px"><div style="display: flex; justify-content: space-between; align-items: center"><span style="font-size: 15px; font-weight: 600">28 GB free</span><span style="font-size: 14px; color: #A3A3A3">of 45 GB</span></div><div aria-hidden="true" style="display: grid; grid-template-columns: repeat(25, minmax(0, 1fr)); gap: 4px"><sc-for list="{{use}}" as="d" hint-placeholder-count="25"><span style="aspect-ratio: 1 / 1; border-radius: 50%; background: {{d.c}}"></span></sc-for></div><div style="display: flex; gap: 16px; font-size: 13px; color: #A3A3A3"><sc-for list="{{leg}}" as="l" hint-placeholder-count="4"><span style="display: flex; align-items: center; gap: 6px"><span style="width: 10px; height: 10px; border-radius: 50%; background: {{l.c}}"></span>{{l.n}}</span></sc-for></div></div><div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px"><sc-for list="{{cat}}" as="c" hint-placeholder-count="6"><button style="height: 84px; box-sizing: border-box; padding: 0 18px; border: 0; border-radius: 26px; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: space-between; text-align: left"><span style="display: flex; flex-direction: column; gap: 2px"><span style="font-size: 15px; font-weight: 600">{{c.n}}</span><span style="font-size: 13px; color: #A3A3A3">{{c.s}}</span></span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 26px">{{c.k}}</span></button></sc-for></div>
<div style="display: flex; flex-direction: column"><span style="font-size: 15px; font-weight: 600; padding-bottom: 6px">Recent</span><sc-for list="{{rec}}" as="r" hint-placeholder-count="4"><button style="height: 52px; padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; align-items: center; justify-content: space-between; font-size: 15px"><span>{{r.n}}</span><span style="font-size: 14px; color: #A3A3A3">{{r.s}}</span></button></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  renderVals() {
    const c = ['#F5F5F5', '#B5B5B5', '#808080', '#3D3D3D'];
    return {
      use: Array.from({ length: 100 }, (_, i) => ({ c: i < 18 ? c[0] : i < 30 ? c[1] : i < 38 ? c[2] : c[3] })),
      leg: ['System', 'Apps', 'Media', 'Free'].map((n, i) => ({ n, c: c[i] })),
      cat: [['Images', '1.8 GB', 412], ['Videos', '1.2 GB', 36], ['Audio', '0.4 GB', 90], ['Documents', '0.1 GB', 58], ['Downloads', '0.2 GB', 14], ['App files', '86 MB', 9]].map(([n, s, k]) => ({ n, s, k })),
      rec: [['Menu.pdf', '1.7 MB'], ['Notes backup.zip', '640 KB'], ['Voice 14.m4a', '3.2 MB'], ['Ticket.pdf', '210 KB']].map(([n, s]) => ({ n, s }))
    };
  }
}
return Component; } };

/* ---------- Gestures ---------- */
SCREENS.Gestures = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Gestures</h1></div><div style="border-radius: 28px; background: #171717; padding: 14px 16px; display: flex; flex-direction: column; gap: 8px"><svg aria-hidden="true" width="318" height="168" viewBox="0 0 318 168" style="display: block"><sc-for list="{{demo}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg><span style="display: flex; justify-content: space-between; font-size: 14px"><span style="font-weight: 600">{{selName}}</span><span style="color: #A3A3A3">{{selAct}}</span></span></div>
<div style="display: flex; flex-direction: column"><sc-for list="{{rows}}" as="r" hint-placeholder-count="9"><div style="height: 56px; display: grid; grid-template-columns: 1fr auto 60px; gap: 10px; align-items: center"><button onClick="{{r.pick}}" style="height: 48px; padding: 0; border: 0; background: transparent; color: {{r.c}}; text-align: left; font-size: 15px; font-weight: 600">{{r.n}}</button><button onClick="{{r.next}}" aria-label="{{r.aria}}" style="height: 44px; padding: 0 14px; border: 0; border-radius: 22px; background: #171717; color: #F5F5F5; font-size: 13px">{{r.a}}</button><button onClick="{{r.flip}}" aria-pressed="{{r.on}}" aria-label="{{r.n}}" style="width: 60px; height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center"><span style="width: 60px; height: 34px; box-sizing: border-box; padding: 4px; border-radius: 17px; border: 1px solid #7A7A7A; background: {{r.s.track}}; display: flex; justify-content: {{r.s.side}}"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{r.s.knob}}"></span></span></button></div></sc-for></div>
</div>`, make() {
const sw = (on) => ({ track: on ? '#F5F5F5' : 'transparent', side: on ? 'flex-end' : 'flex-start', knob: on ? '#111111' : '#A3A3A3' });
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
class Component extends DCLogic {
  state = { sel: 0, on: [1, 1, 1, 1, 1, 1, 1, 1, 0], act: [0, 0, 0, 0, 0, 0, 0, 0, 0] };
  renderVals() {
    const G = [['Swipe up', ['Home', 'All apps'], 'up'], ['Swipe up and hold', ['Recent apps', 'Split screen'], 'hold'], ['Swipe from edge', ['Back', 'Off'], 'side'], ['Swipe down', ['Notifications', 'Search'], 'down'], ['Double tap', ['Lock screen', 'Torch'], 'tap'], ['Three fingers down', ['Screenshot', 'Recorder'], 'three'], ['Power twice', ['Camera', 'Torch'], 'power'], ['Hold volume', ['Next song', 'Torch'], 'vol'], ['Turn face down', ['Sensors off', 'Silent'], 'flip']];
    const s = this.state, kind = G[s.sel][2], W = 27, H = 14;
    const near = (a, b, w) => Math.max(0, 1 - Math.abs(a - b) / w);
    const f = (c, r) => {
      const x = c - 13, y = r - 6.5;
      if (kind === 'up' || kind === 'hold') { const head = Math.abs(x) <= r - 1 && r <= 4 && r >= 1, tail = Math.abs(x) < 1 && r > 4; return kind === 'hold' && r === 0 && Math.abs(x) < 6 ? .9 : head ? 1 : tail ? 1 - (r - 4) / 12 : .05; }
      if (kind === 'down' || kind === 'three') { const xs = kind === 'three' ? [-7, 0, 7] : [0]; return Math.max(.05, ...xs.map((k) => (Math.abs(x - k) <= 12 - r && r >= 9 && r <= 12 && Math.abs(x - k) <= 3 ? 1 : Math.abs(x - k) < 1 && r < 9 ? .15 + r / 11 : 0))); }
      if (kind === 'side') { const h = c >= 16 && c <= 20 && Math.abs(y) <= 20.5 - c; return h ? 1 : c < 16 && Math.abs(y) < 1 ? .15 + c / 18 : .05; }
      if (kind === 'tap') { const d = Math.hypot(x, y); return d < 1.6 ? 1 : Math.max(.05, near(d, 5, 1) * .8); }
      if (kind === 'power' || kind === 'vol') { const top = kind === 'power' ? 6 : 1; return c === 18 || c === 8 ? .35 : c === 20 && r >= top && r < top + 5 ? 1 : c > 21 && Math.abs(r - top - 2) <= 24 - c + 1 && c < 25 && kind === 'power' ? .7 : .05; }
      return Math.abs(x) <= 6 && Math.abs(y) < 5 ? (Math.abs(x) > 5 || Math.abs(y) > 4 ? .9 : .22) : .05;
    };
    return {
      demo: field(W, H, 318 / W, f), selName: G[s.sel][0], selAct: s.on[s.sel] ? G[s.sel][1][s.act[s.sel]] : 'Off',
      rows: G.map(([n, a], i) => ({ n, a: a[s.act[i]], aria: 'Change what ' + n + ' does, now ' + a[s.act[i]], on: !!s.on[i], c: i === s.sel ? '#F5F5F5' : '#B5B5B5', s: sw(!!s.on[i]), pick: () => this.setState({ sel: i }), flip: () => this.setState({ sel: i, on: s.on.map((v, k) => (k === i ? !v : v)) }), next: () => this.setState({ sel: i, act: s.act.map((v, k) => (k === i ? 1 - v : v)) }) }))
    };
  }
}
return Component; } };

/* ---------- Icons ---------- */
SCREENS.Icons = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Icons</h1></div><div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); row-gap: 20px"><sc-for list="{{ic}}" as="k" hint-placeholder-count="16"><div style="display: flex; flex-direction: column; align-items: center; gap: 8px; font-size: 13px"><span style="width: 74px; height: 74px; box-sizing: border-box; border-radius: {{k.r}}; background: {{k.b}}; color: {{k.c}}; border: 1px solid {{k.l}}; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="34" height="34" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.g}}"></path></svg></span>{{k.n}}</div></sc-for></div>
<div style="padding: 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 14px"><sc-for list="{{sets}}" as="t" hint-placeholder-count="2"><div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px"><sc-for list="{{t.o}}" as="o" hint-placeholder-count="3"><button onClick="{{o.p}}" aria-pressed="{{o.on}}" style="height: 46px; border: 1px solid {{o.l}}; border-radius: 23px; background: {{o.b}}; color: {{o.c}}; font-size: 14px; font-weight: 600">{{o.n}}</button></sc-for></div></sc-for></div>
</div>`, make() {
const SM = {
  Phone: 'M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z',
  Messages: 'M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  Contacts: 'M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8M4 20c.5-4 3.500-6 8-6s7.500 2 8 6',
  Settings: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Clock: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3.500 2',
  Calculator: 'M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8.500 7.500h7M8.500 12v.01M12 12v.01M15.500 12v.01M8.500 16.500v.01M12 16.500v.01M15.500 16.500v.01',
  Calendar: 'M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8 3v4M16 3v4',
  Files: 'M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  Gallery: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM4 16l4.500-4.500 4 4 2.500-2.500 5 5M15.500 8.500v.01',
  Camera: 'M5 8h2.500L9 5.500h6L16.500 8H19a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7',
  Music: 'M9 18V6l11-2v12M6.500 15.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5M17.500 13.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5',
  Recorder: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21',
  Browser: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18',
  Privacy: 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6zM9 12l2 2 4-4',
  Themes: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 3v18M12 8h7.500M12 12h9M12 16h7.500',
  Store: 'M5 8h14l1 11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM9 8V7a3 3 0 0 1 6 0v1',
  Maps: 'M12 21c-4-5-7-8-7-11.500a7 7 0 0 1 14 0C19 13 16 16 12 21zM12 7.500a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Notes: 'M7 3h8l4 4v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM9 11h6M9 15h6',
  Weather: 'M8 18a4 4 0 0 1 0-8a5 5 0 0 1 9.700 1A3.500 3.500 0 0 1 17 18z',
  Mail: 'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3.500 7.500L12 13l8.500-5.500'
};
class Component extends DCLogic {
  state = { shape: 'Circle', style: 'Dark' };
  renderVals() {
    const s = this.state, R = { Circle: '50%', Soft: '24px', Square: '8px' }[s.shape], K = { Dark: ['#171717', '#F5F5F5', '#171717'], Light: ['#F5F5F5', '#111111', '#F5F5F5'], Line: ['transparent', '#F5F5F5', '#6B6B6B'] }[s.style];
    const set = (key, names) => ({ o: names.map((n) => { const on = s[key] === n; return { n, on, b: on ? '#F5F5F5' : 'transparent', c: on ? '#111111' : '#F5F5F5', l: on ? '#F5F5F5' : '#5A5A5A', p: () => this.setState({ [key]: n }) }; }) });
    return { ic: Object.keys(SM).slice(0, 16).map((n) => ({ n, r: R, b: K[0], c: K[1], l: K[2], g: SM[n] })), sets: [set('shape', ['Circle', 'Soft', 'Square']), set('style', ['Dark', 'Light', 'Line'])] };
  }
}
return Component; } };

/* ---------- InCall ---------- */
SCREENS.InCall = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; flex-direction: column; gap: 6px"><span style="font-size: 16px; color: #A3A3A3">{{note}}</span><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 84px; line-height: 84px; letter-spacing: -4px">Meera</h1></div>
<span style="font-family: Doto, monospace; font-weight: 900; font-size: 64px; line-height: 64px; letter-spacing: -2px">{{time}}</span>
<svg aria-hidden="true" width="350" height="126" viewBox="0 0 350 126" style="display: block"><sc-for list="{{wave}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg>
<div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px"><sc-for list="{{b}}" as="k" hint-placeholder-count="6"><button onClick="{{k.p}}" aria-pressed="{{k.on}}" style="height: 104px; padding: 0; border: 0; border-radius: 34px; background: {{k.b}}; color: {{k.c}}; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 10px; font-size: 14px; font-weight: 600"><svg aria-hidden="true" width="28" height="28" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.d}}"></path></svg>{{k.n}}</button></sc-for></div>
<a href="Phone.dc.html" style="height: 92px; border-radius: 46px; background: #F5F5F5; color: #111111; font-size: 18px; font-weight: 600; text-decoration: none; display: flex; align-items: center; justify-content: center">End call</a>
</div>`, make() {
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
class Component extends DCLogic {
  state = { s: 184, Mute: false, Speaker: false, Hold: false };
  componentDidMount() { this.timer = setInterval(() => this.setState({ s: this.state.s + 1 }), 1000); }
  componentWillUnmount() { clearInterval(this.timer); }
  renderVals() {
    const s = this.state, two = (n) => String(Math.floor(n)).padStart(2, '0');
    const B = [['Mute', 'M9 6a3 3 0 0 1 6 0v5a3 3 0 0 1-6 0zM5 11a7 7 0 0 0 14 0M12 18v3M4 4l16 16'], ['Speaker', 'M4 9v6h4l6 5V4L8 9zM18 9a4 4 0 0 1 0 6'], ['Keypad', 'M5 5v.01M12 5v.01M19 5v.01M5 12v.01M12 12v.01M19 12v.01M5 19v.01M12 19v.01M19 19v.01'], ['Hold', 'M8 5v14M16 5v14'], ['Add call', 'M12 5v14M5 12h14'], ['Message', 'M4 5h16v11H10l-5 4v-4H4z']];
    return {
      time: two(s.s / 60) + ':' + two(s.s % 60), note: s.Hold ? 'On hold' : s.Mute ? 'You are muted' : 'Mobile, on this phone only',
      wave: field(25, 9, 14, (c, r) => { const h = s.Hold ? 0 : Math.round(4 * Math.abs(Math.sin(c * .9 + s.s) * Math.cos(c * .31 + s.s * .5))); return Math.abs(r - 4) <= h ? (s.Mute ? .4 : 1) : .05; }),
      b: B.map(([n, d]) => { const on = !!s[n]; return { n, d, on, b: on ? '#F5F5F5' : '#171717', c: on ? '#111111' : '#F5F5F5', p: () => { if (n in s) this.setState({ [n]: !on }); } }; })
    };
  }
}
return Component; } };

/* ---------- Incoming ---------- */
SCREENS.Incoming = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; flex-direction: column; gap: 6px"><span style="font-size: 16px; color: #A3A3A3">Incoming call, mobile</span><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 84px; line-height: 84px; letter-spacing: -4px">Meera</h1></div>
<svg aria-hidden="true" width="350" height="406" viewBox="0 0 350 406" style="display: block"><sc-for list="{{art}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg>
<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px"><button onClick="{{hush}}" aria-pressed="{{quiet}}" style="height: 52px; border: 0; border-radius: 26px; background: #171717; color: #F5F5F5; font-size: 15px; font-weight: 600">{{hushName}}</button><a href="Chat.dc.html" style="height: 52px; border-radius: 26px; background: #171717; color: #F5F5F5; font-size: 15px; font-weight: 600; text-decoration: none; display: flex; align-items: center; justify-content: center">Reply by message</a></div>
<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px"><a href="Phone.dc.html" style="height: 92px; box-sizing: border-box; border: 2px solid #F5F5F5; border-radius: 46px; color: #F5F5F5; font-size: 18px; font-weight: 600; text-decoration: none; display: flex; align-items: center; justify-content: center">Decline</a><a href="InCall.dc.html" style="height: 92px; border-radius: 46px; background: #F5F5F5; color: #111111; font-size: 18px; font-weight: 600; gap: 10px; text-decoration: none; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h3l2 5-2.500 1.500a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z"></path></svg>Answer</a></div>
</div>`, make() {
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
const LET = ['10001', '11011', '10101', '10101', '10001', '10001', '10001'];
class Component extends DCLogic {
  state = { t: 0, quiet: false };
  componentDidMount() { this.mq = matchMedia('(prefers-reduced-motion: reduce)'); this.go = () => { clearInterval(this.timer); if (!this.mq.matches) this.timer = setInterval(() => { if (!this.state.quiet) this.setState({ t: this.state.t + 1 }); }, 90); }; this.go(); this.mq.addEventListener('change', this.go); }
  componentWillUnmount() { clearInterval(this.timer); this.mq.removeEventListener('change', this.go); }
  renderVals() {
    const { t, quiet } = this.state;
    return {
      quiet, hushName: quiet ? 'Silenced' : 'Silence', hush: () => this.setState({ quiet: !quiet }),
      art: field(25, 29, 14, (c, r) => { const x = c - 12, y = r - 14, d = Math.hypot(x, y); const gx = Math.floor((x + 5) / 2), gy = Math.floor((y + 7) / 2); if (gx >= 0 && gx < 5 && gy >= 0 && gy < 7 && LET[gy][gx] === '1') return 1; if (d < 9) return .02; return quiet ? .12 : .1 + .75 * Math.pow(Math.max(0, Math.cos((d - 9) * .8 - t * .35)), 3) * Math.max(0, 1 - (d - 9) / 12); })
    };
  }
}
return Component; } };

/* ---------- Lock ---------- */
SCREENS.Lock = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 48px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
  <div style="display: flex; justify-content: space-between; font-size: 16px"><span>Tuesday 22 December</span><span style="color: #A3A3A3">24° Clear</span></div>

  <h1 style="margin: 0" aria-label="12:36">
    <span aria-hidden="true" style="display: grid; grid-template-columns: repeat(13, minmax(0, 1fr)); gap: 6px">
      <sc-for list="{{dots}}" as="d" hint-placeholder-count="234"><span style="aspect-ratio: 1 / 1; border-radius: 50%; background: {{d.c}}"></span></sc-for>
    </span>
  </h1>

  <button onClick="{{toggle}}" aria-expanded="{{open}}" style="width: 100%; min-height: 64px; box-sizing: border-box; padding: 14px 18px; border: 0; border-radius: 28px; background: #171717; color: #F5F5F5; text-align: left; display: flex; flex-direction: column; gap: 10px">
    <span style="width: 100%; display: flex; justify-content: space-between; align-items: center; min-height: 36px"><span style="font-size: 16px; font-weight: 600">3 notifications</span><span style="font-size: 14px; color: #A3A3A3">{{hint}}</span></span>
    <sc-if value="{{open}}" hint-placeholder-val="{{ false }}">
      <span style="display: flex; flex-direction: column; gap: 8px; font-size: 15px">
        <span style="display: flex; justify-content: space-between"><span>Messages</span><span style="color: #A3A3A3">2, content hidden</span></span>
        <span style="display: flex; justify-content: space-between"><span>Calendar</span><span style="color: #A3A3A3">1, content hidden</span></span>
      </span>
    </sc-if>
  </button>

  <div style="display: flex; justify-content: space-between; align-items: center">
    <button aria-label="Torch" style="width: 60px; height: 60px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round"><path d="M7 3h10v4l-3 4v10h-4V11L7 7zM12 14v2"></path></svg></button>
    <span style="font-size: 14px; color: #A3A3A3">Touch the sensor to unlock</span>
    <button aria-label="Camera" style="width: 60px; height: 60px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linejoin="round" stroke-linecap="round"><path d="M3 8h4l2-3h6l2 3h4v11H3zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7"></path></svg></button>
  </div>
</div>`, make() {
const GLYPH = {
  0: ['01110', '10001', '10001', '10001', '10001', '10001', '01110'],
  1: ['00100', '01100', '00100', '00100', '00100', '00100', '01110'],
  2: ['01110', '10001', '00001', '00110', '01000', '10000', '11111'],
  3: ['11110', '00001', '00001', '01110', '00001', '00001', '11110'],
  6: ['00110', '01000', '10000', '11110', '10001', '10001', '01110']
};
class Component extends DCLogic {
  state = { open: false };
  renderVals() {
    const on = new Set();
    [[1, 1, 1], [2, 1, 7], [3, 10, 1], [6, 10, 7]].forEach(([n, r, c]) =>
      GLYPH[n].forEach((line, y) => [...line].forEach((b, x) => { if (b === '1') on.add((r + y) * 13 + c + x); })));
    return {
      open: this.state.open,
      hint: this.state.open ? 'Tap to hide' : 'Tap to see apps',
      toggle: () => this.setState({ open: !this.state.open }),
      dots: Array.from({ length: 234 }, (_, i) => ({ c: on.has(i) ? '#F5F5F5' : '#1F1F1F' }))
    };
  }
}
return Component; } };

/* ---------- Messages ---------- */
SCREENS.Messages = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Messages</h1><button aria-label="New message" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 5v14M5 12h14"></path></svg></button></div><div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px"><sc-for list="{{tabs}}" as="t" hint-placeholder-count="4"><button onClick="{{t.pick}}" aria-pressed="{{t.on}}" style="height: 44px; border: 0; border-radius: 22px; background: {{t.b}}; color: {{t.c}}; font-size: 14px; font-weight: 600">{{t.n}}</button></sc-for></div>
<div style="height: 540px; display: flex; flex-direction: column; gap: 6px"><sc-for list="{{list}}" as="m" hint-placeholder-count="7"><button style="height: 72px; padding: 0; border: 0; background: transparent; color: inherit; display: grid; grid-template-columns: 52px 1fr auto; gap: 14px; align-items: center; text-align: left"><span style="width: 52px; height: 52px; border-radius: {{m.r}}; background: #171717; display: flex; align-items: center; justify-content: center; font-family: Doto, monospace; font-weight: 900; font-size: 26px">{{m.i}}</span><span style="min-width: 0; display: flex; flex-direction: column; gap: 2px"><span style="font-size: 16px; font-weight: 600">{{m.n}}</span><span style="font-size: 14px; color: #A3A3A3; white-space: nowrap; overflow: hidden; text-overflow: ellipsis">{{m.p}}</span></span><span style="display: flex; flex-direction: column; align-items: flex-end; gap: 8px; font-size: 13px; color: #A3A3A3">{{m.t}}<span style="width: 10px; height: 10px; border-radius: 50%; background: {{m.u}}"></span></span></button></sc-for></div>
<div style="padding: 14px 18px; border-radius: 26px; background: #F5F5F5; color: #111111; display: flex; align-items: center; gap: 12px; font-size: 14px"><svg aria-hidden="true" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6z"></path></svg><span>One-time codes delete themselves after 10 minutes</span></div>
</div>`, make() {
class Component extends DCLogic {
  state = { tab: 'All' };
  renderVals() {
    const all = [['Meera', 'Reached home, call you later', '12:09', 1, 'People'], ['Bank code', '\u2022\u2022\u2022\u2022\u2022\u2022 Tap to show', '11:52', 1, 'Codes'], ['Kabir', 'Send me the design when it is done', '10:40', 0, 'People'], ['Electricity', 'Your bill is ready to view', '09:30', 0, 'Business'], ['Diya', 'Ok, see you on Sunday', 'Mon', 0, 'People'], ['Delivery code', '\u2022\u2022\u2022\u2022 Tap to show', 'Mon', 0, 'Codes'], ['Courier', 'Your parcel was delivered', 'Sun', 0, 'Business']];
    const tab = this.state.tab;
    return {
      tabs: ['All', 'People', 'Codes', 'Business'].map((n) => ({ n, on: n === tab, b: n === tab ? '#F5F5F5' : '#171717', c: n === tab ? '#111111' : '#F5F5F5', pick: () => this.setState({ tab: n }) })),
      list: all.filter((m) => tab === 'All' || m[4] === tab).map(([n, p, t, u, k]) => ({ n, p, t, i: n[0], u: u ? '#F5F5F5' : 'transparent', r: k === 'People' ? '50%' : '18px' }))
    };
  }
}
return Component; } };

/* ---------- Motion ---------- */
SCREENS.Motion = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<h1 style="position: absolute; width: 1px; height: 1px; margin: 0; overflow: hidden; clip-path: inset(50%)">Animations</h1><div role="img" aria-label="{{desc}}" style="align-self: center"><svg aria-hidden="true" width="350" height="574" viewBox="0 0 350 574" style="display: block"><sc-for list="{{art}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg></div>
<div style="display: flex; justify-content: space-between; align-items: center"><span style="display: flex; flex-direction: column; gap: 3px"><span style="font-size: 18px; font-weight: 600">{{k}}</span><span style="font-size: 14px; color: #A3A3A3">{{desc}}</span></span><button onClick="{{play}}" style="width: 92px; height: 48px; border: 0; border-radius: 24px; background: #171717; color: #F5F5F5; font-size: 14px; font-weight: 600">{{playName}}</button></div>
<div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px"><sc-for list="{{tab}}" as="s" hint-placeholder-count="3"><button onClick="{{s.p}}" aria-pressed="{{s.on}}" style="height: 56px; border: 0; border-radius: 28px; background: {{s.b}}; color: {{s.c}}; font-size: 15px; font-weight: 600">{{s.n}}</button></sc-for></div>
</div>`, make() {
const ICON = {
  Phone: '011000000111000000111000000011000000001100000000110110000011111000001111000000110',
  Messages: '011111110111111111111111111110101011111111111111111111011111110001100000001000000',
  Contacts: '000111000001111100001111100000111000000000000001111100011111110111111111111111111',
  Settings: '000111000010111010001111100111000111111000111111000111001111100010111010000111000',
  Clock: '001111100010000010100010001100010001100011101100000001100000001010000010001111100',
  Calculator: '111111111111111111000000000110111011110111011000000000110111011110111011000000000',
  Calendar: '010000010111111111111111111100000001101010101100000001101010101100000001111111111',
  Files: '000000000111100000111111111111111111100000001100000001100000001111111111000000000',
  Gallery: '111111111100000001101100001101100001100000101100101111101111111111111111111111111',
  Camera: '000111000111111111110000011100111001100111001100111001110000011111111111000000000',
  Music: '000111111000111111000100001000100001000100001011100111111101111111101111011000110',
  Recorder: '000111000000111000000111000010111010010111010010000010001111100000010000001111100',
  Browser: '001111100010010010100010001111111111100010001111111111100010001010010010001111100',
  Privacy: '111111111111111111111101111111000111111101111011111110001111100000111000000010000',
  Themes: '001111100010001110100001111100001111100001111100001111100001111010001110001111100',
  Store: '001111100010000010111111111111111111110111011111000111111111111111111111111111111'
};
const glyph = (n, p, k) => [...ICON[n]].flatMap((b, i) => (b === '1' ? [{ x: (i % 9 + .5) * p, y: (Math.floor(i / 9) + .5) * p, r: p * (k || .42) }] : []));
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
class Component extends DCLogic {
  state = { k: 'Charging', t: 40, on: true };
  componentDidMount() { this.mq = matchMedia('(prefers-reduced-motion: reduce)'); this.go = () => { clearInterval(this.timer); if (this.state.on && !this.mq.matches) this.timer = setInterval(() => this.setState({ t: (this.state.t + 1) % 60 }), 50); }; this.go(); this.mq.addEventListener('change', this.go); }
  componentWillUnmount() { clearInterval(this.timer); this.mq.removeEventListener('change', this.go); }
  renderVals() {
    const { k, t, on } = this.state, W = 25, H = 41, ease = (x) => 1 - Math.pow(1 - Math.min(1, Math.max(0, x)), 3);
    const F = {
      Charging: (c, r) => { const level = H - ease(t / 32) * H * .78, w = Math.sin(c * .5 + t * .1047 * 2) * 1.2; return r > level + w ? .35 + .65 * Math.max(0, 1 - Math.abs(r - (H - t * 1.1)) / 7) : .02; },
      Unlock: (c, r) => { const d = Math.hypot(c - 24, r - 15), R = ease(t / 42) * 46; return d < R - 6 ? .04 : Math.max(.04, 1 - Math.abs(d - R + 2) / 4) * (t > 48 ? .3 : 1); },
      'Open app': (c, r) => { const e = ease((t - 8) / 26), x = c - 12, y = r - 20, hw = 5.5 + e * 8, hh = 5.5 + e * 16; const inside = Math.abs(x) <= hw && Math.abs(y) <= hh, a = x + 4, b = y + 4; const ic = a >= 0 && a < 9 && b >= 0 && b < 9 && ICON.Messages[b * 9 + a] === '1'; return ic ? 1 - e * .85 : inside && (Math.abs(x) > hw - 1.2 || Math.abs(y) > hh - 1.2) ? .9 : inside ? .14 + .1 * e : .02; }
    };
    const desc = { Charging: 'Dots fill to the battery level', Unlock: 'Ripple starts at the side sensor', 'Open app': 'The icon grows into the app' };
    return {
      k, desc: desc[k], art: field(W, H, 14, F[k]), playName: on ? 'Pause' : 'Play',
      play: () => { this.state.on = !on; this.go(); this.setState({ on: !on }); },
      tab: Object.keys(F).map((n) => ({ n, on: n === k, b: n === k ? '#F5F5F5' : '#171717', c: n === k ? '#111111' : '#F5F5F5', p: () => this.setState({ k: n, t: this.mq && this.mq.matches ? 40 : 0 }) }))
    };
  }
}
return Component; } };

/* ---------- Music ---------- */
SCREENS.Music = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Music</h1><button aria-label="Search music" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16 16l5 5"></path></svg></button></div><svg role="img" aria-label="Record made of dots" width="300" height="300" viewBox="0 0 300 300" style="align-self: center"><sc-for list="{{disc}}" as="d" hint-placeholder-count="60"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="{{d.c}}"></circle></sc-for></svg>
<div style="display: flex; flex-direction: column; gap: 14px"><div style="display: flex; justify-content: space-between; align-items: flex-end"><span style="display: flex; flex-direction: column; gap: 2px"><span style="font-size: 22px; font-weight: 600">{{t.n}}</span><span style="font-size: 15px; color: #A3A3A3">{{t.a}}</span></span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 24px; line-height: 24px;">{{t.l}}</span></div><div aria-hidden="true" style="display: grid; grid-template-columns: repeat(30, minmax(0, 1fr)); gap: 4px"><sc-for list="{{bar}}" as="d" hint-placeholder-count="30"><span style="aspect-ratio: 1 / 1; border-radius: 50%; background: {{d.c}}"></span></sc-for></div></div>
<div style="display: flex; justify-content: center; align-items: center; gap: 20px"><button onClick="{{prev}}" aria-label="Previous" style="width: 64px; height: 64px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M18 5v14L8 12zM5 5h2v14H5z"></path></svg></button><button onClick="{{play}}" aria-label="{{pl}}" style="width: 92px; height: 92px; border: 0; border-radius: 50%; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="34" height="34" viewBox="0 0 24 24" fill="currentColor"><path d="{{icon}}"></path></svg></button><button onClick="{{next}}" aria-label="Next" style="width: 64px; height: 64px; border: 0; border-radius: 50%; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="currentColor"><path d="M6 5v14l10-7zM17 5h2v14h-2z"></path></svg></button></div>
<div style="padding: 6px 18px; border-radius: 28px; background: #171717"><sc-for list="{{list}}" as="s" hint-placeholder-count="3"><button onClick="{{s.p}}" style="width: 100%; height: 48px; padding: 0; border: 0; background: transparent; color: {{s.c}}; display: flex; align-items: center; justify-content: space-between; font-size: 15px"><span style="font-weight: 500">{{s.n}}</span><span>{{s.l}}</span></button></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { i: 0, on: true };
  renderVals() {
    const T = [['Slow Signal', 'Paper Lamps', '3:42', 13], ['Night Platform', 'Paper Lamps', '4:05', 5], ['Monsoon Tape', 'Low Tide Radio', '2:58', 21]];
    const { i, on } = this.state, go = (k) => () => this.setState({ i: (k + 3) % 3 });
    const disc = [];
    [28, 50, 72, 94, 116, 138].forEach((R, k) => { const n = 10 + k * 8; for (let j = 0; j < n; j++) { const a = (j / n) * 2 * Math.PI + k * .3 + i; const lit = Math.sin(a * 2 + k * .8 + i * 2) > .1; disc.push({ x: 150 + R * Math.cos(a), y: 150 + R * Math.sin(a), r: lit ? 6 : 3.500, c: lit ? '#F5F5F5' : '#4A4A4A' }); } });
    disc.push({ x: 150, y: 150, r: 12, c: '#F5F5F5' });
    return {
      disc, t: { n: T[i][0], a: T[i][1], l: T[i][2] }, bar: Array.from({ length: 30 }, (_, k) => ({ c: k < T[i][3] ? '#F5F5F5' : '#3D3D3D' })),
      play: () => this.setState({ on: !on }), pl: on ? 'Pause' : 'Play', icon: on ? 'M6 4h4v16H6zM14 4h4v16h-4z' : 'M7 4l13 8-13 8z', prev: go(i - 1), next: go(i + 1),
      list: T.map(([n, , l], k) => ({ n, l, c: k === i ? '#F5F5F5' : '#A3A3A3', p: go(k) }))
    };
  }
}
return Component; } };

/* ---------- Network ---------- */
SCREENS.Network = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Network</h1></div><div style="display: flex; justify-content: space-between; align-items: flex-end"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 72px; line-height: 62px; letter-spacing: -3px">1.2</span><span style="text-align: right; font-size: 14px; line-height: 20px; color: #A3A3A3"><span style="color: #F5F5F5; font-size: 16px; font-weight: 600">GB used today</span><br>86 MB in background</span></div>
<div role="img" aria-label="Data used in each hour today" style="align-self: center"><svg aria-hidden="true" width="350" height="84" viewBox="0 0 350 84" style="display: block"><sc-for list="{{day}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg></div>
<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 8px"><sc-for list="{{tiles}}" as="t" hint-placeholder-count="4"><button onClick="{{t.p}}" aria-pressed="{{t.on}}" style="height: 68px; padding: 0 18px; border: 0; border-radius: 26px; background: {{t.b}}; color: {{t.c}}; text-align: left; display: flex; flex-direction: column; justify-content: center; gap: 2px"><span style="font-size: 15px; font-weight: 600">{{t.n}}</span><span style="font-size: 13px">{{t.v}}</span></button></sc-for></div>
<div style="padding: 14px 16px 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 10px"><span style="display: flex; justify-content: space-between; font-size: 15px"><span style="font-weight: 600">Private DNS</span><span style="font-size: 14px; color: #A3A3A3">{{dnsNote}}</span></span><div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 6px"><sc-for list="{{dns}}" as="d" hint-placeholder-count="3"><button onClick="{{d.p}}" aria-pressed="{{d.on}}" style="height: 44px; padding: 0; border: 1px solid {{d.l}}; border-radius: 22px; background: {{d.b}}; color: {{d.c}}; font-size: 14px; font-weight: 600">{{d.n}}</button></sc-for></div></div>
<div style="padding: 4px 18px; border-radius: 28px; background: #171717; display: flex; flex-direction: column"><sc-for list="{{tog}}" as="t" hint-placeholder-count="4"><div style="height: 52px; display: flex; align-items: center; justify-content: space-between"><span style="font-size: 15px; font-weight: 500">{{t.n}}</span><button onClick="{{t.flip}}" aria-pressed="{{t.on}}" aria-label="{{t.n}}" style="width: 60px; height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center"><span style="width: 60px; height: 34px; box-sizing: border-box; padding: 4px; border-radius: 17px; border: 1px solid #7A7A7A; background: {{t.s.track}}; display: flex; justify-content: {{t.s.side}}"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{t.s.knob}}"></span></span></button></div></sc-for></div>
<div style="padding: 4px 18px; border-radius: 28px; background: #171717; display: flex; flex-direction: column"><sc-for list="{{use}}" as="u" hint-placeholder-count="2"><button style="height: 48px; padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; align-items: center; justify-content: space-between; font-size: 15px"><span style="font-weight: 500">{{u.n}}</span><span style="font-size: 14px; color: #A3A3A3">{{u.v}}</span></button></sc-for></div>
</div>`, make() {
const sw = (on) => ({ track: on ? '#F5F5F5' : 'transparent', side: on ? 'flex-end' : 'flex-start', knob: on ? '#111111' : '#A3A3A3' });
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
class Component extends DCLogic {
  state = { t: [true, true, false, false], dns: 1, g: [true, true, true, false] };
  renderVals() {
    const s = this.state, look = (on) => ({ on, b: on ? '#F5F5F5' : '#171717', c: on ? '#111111' : '#F5F5F5', l: on ? '#F5F5F5' : '#4A4A4A' });
    const h = [0, 0, 0, 0, 0, 0, 1, 2, 3, 2, 4, 3, 5, 6, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0];
    return {
      day: field(24, 6, 350 / 24, (c, r) => (6 - r <= h[c] ? 1 : c > 13 ? .03 : .14)),
      tiles: [['Wi-Fi', 'Home'], ['SIM 1', '4G, calls ready'], ['Hotspot', 'Share internet'], ['VPN', 'Hide your address']].map(([n, v], i) => ({ n, v: s.t[i] ? (i > 1 ? 'On' : v) : i > 1 ? v : 'Off', ...look(s.t[i]), p: () => this.setState({ t: s.t.map((x, k) => (k === i ? !x : x)) }) })),
      dnsNote: ['Uses your network', 'Blocks ads and trackers', 'Blocks malware'][s.dns], dns: ['Normal', 'No ads', 'Safe'].map((n, i) => ({ n, ...look(i === s.dns), p: () => this.setState({ dns: i }) })),
      tog: ['Calls over 4G', 'Calls over Wi-Fi', 'New identity on each Wi-Fi', 'Block internet if VPN drops'].map((n, i) => ({ n, on: s.g[i], s: sw(s.g[i]), flip: () => this.setState({ g: s.g.map((x, k) => (k === i ? !x : x)) }) })),
      use: [['Data by app', 'Browser, 640 MB']].map(([n, v]) => ({ n, v }))
    };
  }
}
return Component; } };

/* ---------- Permission ---------- */
SCREENS.Permission = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 14px 14px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div aria-hidden="true" style="height: 120px; display: flex; align-items: center; justify-content: center; color: #6B6B6B"><svg width="108" height="108" viewBox="0 0 108 108"><sc-for list="{{cam}}" as="q" hint-placeholder-count="20"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="currentColor"></circle></sc-for></svg></div>
<div role="dialog" aria-label="Location request" style="padding: 24px 20px 20px; border-radius: 40px; background: #171717; display: flex; flex-direction: column; gap: 18px"><h1 style="margin: 0; font-size: 24px; line-height: 30px; font-weight: 600">Camera wants to know where you are</h1>
<div style="border-radius: 28px; overflow: hidden; background: #000000"><svg aria-hidden="true" width="310" height="217" viewBox="0 0 310 217" style="display: block"><sc-for list="{{map}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg></div>
<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 6px; padding: 5px; border-radius: 30px; background: #000000"><sc-for list="{{how}}" as="k" hint-placeholder-count="2"><button onClick="{{k.p}}" aria-pressed="{{k.on}}" style="height: 48px; border: 0; border-radius: 24px; background: {{k.b}}; color: {{k.c}}; font-size: 15px; font-weight: 600">{{k.n}}</button></sc-for></div>
<span style="font-size: 14px; color: #A3A3A3">{{note}}</span>
<div style="display: flex; flex-direction: column; gap: 8px"><button style="height: 58px; border: 0; border-radius: 29px; background: #F5F5F5; color: #111111; font-size: 16px; font-weight: 600">Do not allow</button><button style="height: 58px; border: 0; border-radius: 29px; background: #2A2A2A; color: #F5F5F5; font-size: 16px; font-weight: 600">Only this time</button><button style="height: 58px; border: 0; border-radius: 29px; background: #2A2A2A; color: #F5F5F5; font-size: 16px; font-weight: 600">While using the app</button></div></div>
</div>`, make() {
const ICON = {
  Phone: '011000000111000000111000000011000000001100000000110110000011111000001111000000110',
  Messages: '011111110111111111111111111110101011111111111111111111011111110001100000001000000',
  Contacts: '000111000001111100001111100000111000000000000001111100011111110111111111111111111',
  Settings: '000111000010111010001111100111000111111000111111000111001111100010111010000111000',
  Clock: '001111100010000010100010001100010001100011101100000001100000001010000010001111100',
  Calculator: '111111111111111111000000000110111011110111011000000000110111011110111011000000000',
  Calendar: '010000010111111111111111111100000001101010101100000001101010101100000001111111111',
  Files: '000000000111100000111111111111111111100000001100000001100000001111111111000000000',
  Gallery: '111111111100000001101100001101100001100000101100101111101111111111111111111111111',
  Camera: '000111000111111111110000011100111001100111001100111001110000011111111111000000000',
  Music: '000111111000111111000100001000100001000100001011100111111101111111101111011000110',
  Recorder: '000111000000111000000111000010111010010111010010000010001111100000010000001111100',
  Browser: '001111100010010010100010001111111111100010001111111111100010001010010010001111100',
  Privacy: '111111111111111111111101111111000111111101111011111110001111100000111000000010000',
  Themes: '001111100010001110100001111100001111100001111100001111100001111010001110001111100',
  Store: '001111100010000010111111111111111111110111011111000111111111111111111111111111111'
};
const glyph = (n, p, k) => [...ICON[n]].flatMap((b, i) => (b === '1' ? [{ x: (i % 9 + .5) * p, y: (Math.floor(i / 9) + .5) * p, r: p * (k || .42) }] : []));
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
class Component extends DCLogic {
  state = { exact: false };
  renderVals() {
    const e = this.state.exact;
    return {
      cam: glyph('Camera', 12), note: e ? 'It will know the exact building.' : 'It will only know the area, within about 3 km.',
      map: field(20, 14, 15.5, (c, r) => { const d = Math.hypot(c - 11.5, r - 6.5); const road = Math.abs(r - 9 + Math.round(c * .2)) < .6 || Math.abs(c - 6 - Math.round(r * .2)) < .6; return e ? (d < 1 ? 1 : road ? .3 : .03) : d < 4.6 ? .85 : road ? .3 : .03; }),
      how: [['Area', false], ['Exact', true]].map(([n, v]) => ({ n, on: v === e, b: v === e ? '#F5F5F5' : 'transparent', c: v === e ? '#111111' : '#F5F5F5', p: () => this.setState({ exact: v }) }))
    };
  }
}
return Component; } };

/* ---------- Phone ---------- */
SCREENS.Phone = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Phone</h1><button aria-label="Search calls" style="width: 52px; height: 52px; border: 0; border-radius: 50%; background: #171717; color: inherit; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16 16l5 5"></path></svg></button></div><div style="display: flex; flex-direction: column">
<sc-for list="{{calls}}" as="c" hint-placeholder-count="3"><button style="height: 56px; padding: 0; border: 0; background: transparent; color: inherit; display: flex; align-items: center; justify-content: space-between; text-align: left"><span style="display: flex; flex-direction: column"><span style="font-size: 16px; font-weight: 600">{{c.n}}</span><span style="font-size: 13px; color: #A3A3A3">{{c.k}}</span></span><span style="font-size: 14px; color: #A3A3A3">{{c.t}}</span></button></sc-for></div>
<div style="height: 48px; display: flex; align-items: center; justify-content: center; font-family: Doto, monospace; font-weight: 900; font-size: 38px; letter-spacing: -1px" aria-live="polite">{{num}}</div>
<div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px"><sc-for list="{{keys}}" as="k" hint-placeholder-count="12"><button onClick="{{k.press}}" aria-label="{{k.d}}" style="height: 76px; border: 0; border-radius: 38px; background: #171717; color: #F5F5F5; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 2px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 34px; line-height: 34px">{{k.d}}</span><span style="height: 14px; font-size: 12px; line-height: 14px; color: #A3A3A3">{{k.l}}</span></button></sc-for></div>
<div style="display: flex; gap: 8px"><button style="flex: 1; height: 68px; border: 0; border-radius: 34px; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: center; gap: 10px; font-size: 17px; font-weight: 600"><svg aria-hidden="true" width="22" height="22" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M6 3h3l2 5-2.500 1.500a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z"></path></svg>Call</button><button onClick="{{back}}" aria-label="Delete last digit" style="width: 96px; height: 68px; border: 0; border-radius: 34px; background: #171717; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M8 5h13v14H8l-6-7zM12 9.500l5 5M17 9.500l-5 5"></path></svg></button></div>
</div>`, make() {
class Component extends DCLogic {
  state = { n: '' };
  renderVals() {
    return {
      num: this.state.n,
      back: () => this.setState({ n: this.state.n.slice(0, -1) }),
      calls: [{ n: 'Meera', k: 'Missed', t: '12:10' }, { n: 'Kabir', k: 'Outgoing, 4 min', t: '10:42' }, { n: 'Unknown number', k: 'Silenced', t: '09:15' }],
      keys: [['1', ''], ['2', 'ABC'], ['3', 'DEF'], ['4', 'GHI'], ['5', 'JKL'], ['6', 'MNO'], ['7', 'PQRS'], ['8', 'TUV'], ['9', 'WXYZ'], ['*', ''], ['0', '+'], ['#', '']].map(([d, l]) => ({ d, l, press: () => this.setState({ n: (this.state.n + d).slice(0, 13) }) }))
    };
  }
}
return Component; } };

/* ---------- Power ---------- */
SCREENS.Power = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Volume</h1></div><div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px"><sc-for list="{{v}}" as="k" hint-placeholder-count="3"><div style="padding: 16px 0 12px; border-radius: 34px; background: #171717; display: flex; flex-direction: column; align-items: center; gap: 10px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 32px; line-height: 32px">{{k.x}}</span><div style="display: flex; flex-direction: column"><sc-for list="{{k.d}}" as="d" hint-placeholder-count="10"><button onClick="{{d.p}}" aria-label="{{d.a}}" style="width: 100px; height: 30px; padding: 0; border: 0; background: transparent; display: flex; align-items: center; justify-content: center"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{d.c}}"></span></button></sc-for></div><span style="font-size: 14px; font-weight: 600">{{k.n}}</span></div></sc-for></div>
<h2 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px">Power</h2>
<div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px"><sc-for list="{{pw}}" as="k" hint-placeholder-count="4"><button onClick="{{k.p}}" aria-pressed="{{k.on}}" style="height: 92px; box-sizing: border-box; padding: 0 18px; border: 0; border-radius: 30px; background: {{k.b}}; color: {{k.c}}; text-align: left; display: flex; flex-direction: column; justify-content: center; gap: 4px"><span style="font-size: 16px; font-weight: 600">{{k.n}}</span><span style="font-size: 13px">{{k.s}}</span></button></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { v: [6, 4, 8], arm: null };
  renderVals() {
    const s = this.state;
    return {
      v: ['Media', 'Ring', 'Alarm'].map((n, i) => ({ n, x: s.v[i] * 10, d: Array.from({ length: 10 }, (_, k) => { const lv = 10 - k; return { a: n + ' ' + lv * 10 + ' percent', c: lv <= s.v[i] ? '#F5F5F5' : '#4A4A4A', p: () => this.setState({ v: s.v.map((q, j) => (j === i ? (q === lv ? lv - 1 : lv) : q)) }) }; }) })),
      pw: [['Lockdown', 'PIN only, sensors off'], ['Emergency', 'Call for help'], ['Restart', 'Close everything'], ['Power off', 'Shut down']].map(([n, t]) => { const on = s.arm === n; return { n, on, s: on ? 'Tap again to confirm' : t, b: on ? '#F5F5F5' : '#171717', c: on ? '#111111' : '#F5F5F5', p: () => this.setState({ arm: on ? null : n }) }; })
    };
  }
}
return Component; } };

/* ---------- Privacy ---------- */
SCREENS.Privacy = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #E8E8E6; color: #111111">
  <h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 52px; line-height: 52px; letter-spacing: -1px">Privacy</h1>

  <div style="padding: 18px; border-radius: 28px; background: #FFFFFF; display: flex; flex-direction: column; gap: 14px">
    <span style="font-size: 15px; font-weight: 600">Used in the last 24 hours</span>
    <sc-for list="{{rows}}" as="r" hint-placeholder-count="3">
      <div style="display: flex; flex-direction: column; gap: 7px">
        <div style="display: flex; justify-content: space-between; font-size: 14px"><span>{{r.name}}</span><span style="color: #575757">{{r.last}}</span></div>
        <div aria-hidden="true" style="display: grid; grid-template-columns: repeat(24, minmax(0, 1fr)); gap: 3px"><sc-for list="{{r.hours}}" as="h" hint-placeholder-count="24"><span style="aspect-ratio: 1 / 1; border-radius: 50%; background: {{h.c}}"></span></sc-for></div>
      </div>
    </sc-for>
    <div style="display: flex; justify-content: space-between; font-size: 13px; color: #575757"><span>Yesterday 13:00</span><span>Now</span></div>
  </div>

  <div style="padding: 18px; border-radius: 28px; background: #FFFFFF; display: flex; flex-direction: column; gap: 6px">
    <div style="display: flex; justify-content: space-between; align-items: baseline; padding-bottom: 4px"><span style="font-size: 15px; font-weight: 600">Internet access</span><span style="font-size: 14px; color: #575757">{{count}}</span></div>
    <sc-for list="{{apps}}" as="a" hint-placeholder-count="5">
      <div style="height: 50px; display: flex; align-items: center; justify-content: space-between">
        <span style="display: flex; flex-direction: column"><span style="font-size: 15px">{{a.name}}</span><span style="font-size: 13px; color: #575757">{{a.sent}}</span></span>
        <button onClick="{{a.flip}}" aria-pressed="{{a.on}}" aria-label="{{a.aria}}" style="width: 96px; height: 44px; border-radius: 22px; border: 1px solid #111111; background: {{a.bg}}; color: {{a.fg}}; font-size: 14px; font-weight: 600">{{a.label}}</button>
      </div>
    </sc-for>
  </div>

  <button onClick="{{panic}}" aria-pressed="{{locked}}" style="height: 72px; padding: 0 20px; border: 0; border-radius: 28px; background: #111111; color: #F5F5F5; display: flex; align-items: center; justify-content: space-between; text-align: left"><span style="display: flex; flex-direction: column"><span style="font-size: 16px; font-weight: 600">{{panicTitle}}</span><span style="font-size: 13px">{{panicSub}}</span></span><svg aria-hidden="true" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M5 11h14v10H5zM8 11V8a4 4 0 0 1 8 0v3"></path></svg></button>
</div>`, make() {
const USE = [['Location', 'Maps, 11:34', [3, 4, 8, 20, 22]], ['Camera', 'Camera, 09:53', [7, 20]], ['Microphone', 'Not used', []]];
const APPS = [['Keyboard', 'Nothing sent'], ['Browser', '18 MB sent today'], ['Gallery', 'Nothing sent'], ['Messages', '2 MB sent today'], ['Calculator', 'Nothing sent']];
class Component extends DCLogic {
  state = { on: [false, true, false, true, false], locked: false };
  renderVals() {
    const { on, locked } = this.state;
    const live = on.map((v) => v && !locked);
    return {
      locked,
      rows: USE.map(([name, last, hit]) => ({ name, last, hours: Array.from({ length: 24 }, (_, i) => ({ c: hit.includes(i) ? '#111111' : '#D0D0CE' })) })),
      count: live.filter(Boolean).length + ' of 5 allowed',
      apps: APPS.map(([name, sent], i) => ({
        name, sent, on: live[i], label: live[i] ? 'Allowed' : 'Blocked', aria: 'Internet for ' + name + (live[i] ? ', allowed' : ', blocked'),
        bg: live[i] ? '#111111' : '#FFFFFF', fg: live[i] ? '#F5F5F5' : '#111111',
        flip: () => this.setState({ locked: false, on: live.map((v, k) => (k === i ? !v : v)) })
      })),
      panicTitle: locked ? 'Lockdown is on' : 'Lockdown',
      panicSub: locked ? 'Tap to go back to your choices' : 'Cut internet for every app at once',
      panic: () => this.setState({ locked: !locked })
    };
  }
}
return Component; } };

/* ---------- Quick ---------- */
SCREENS.Quick = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
  <div style="display: flex; justify-content: space-between; align-items: flex-end">
    <h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 60px; line-height: 56px; letter-spacing: -2px">12:36</h1>
    <span style="font-size: 15px; color: #A3A3A3; text-align: right">Tue 22 Dec<br>78% battery</span>
  </div>

  <div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px">
    <sc-for list="{{tiles}}" as="t" hint-placeholder-count="6">
      <button onClick="{{t.flip}}" aria-pressed="{{t.on}}" style="height: 76px; box-sizing: border-box; padding: 0 16px; border: 0; border-radius: 26px; background: {{t.bg}}; color: {{t.fg}}; display: flex; align-items: center; gap: 12px; text-align: left">
        <svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="{{t.d}}"></path></svg>
        <span style="display: flex; flex-direction: column"><span style="font-size: 15px; font-weight: 600">{{t.name}}</span><span style="font-size: 13px">{{t.sub}}</span></span>
      </button>
    </sc-for>
  </div>

  <div style="padding: 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 12px">
    <div style="display: flex; justify-content: space-between; font-size: 15px"><span style="font-weight: 600">Sensors</span><span style="color: #A3A3A3">{{sensorNote}}</span></div>
    <div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px">
      <sc-for list="{{sensors}}" as="s" hint-placeholder-count="3">
        <button onClick="{{s.flip}}" aria-pressed="{{s.on}}" style="height: 60px; border: 1px solid {{s.line}}; border-radius: 20px; background: {{s.bg}}; color: {{s.fg}}; display: flex; flex-direction: column; align-items: center; justify-content: center"><span style="font-size: 15px; font-weight: 600">{{s.name}}</span><span style="font-size: 13px">{{s.label}}</span></button>
      </sc-for>
    </div>
  </div>

  <div style="padding: 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 6px">
    <div style="display: flex; justify-content: space-between; font-size: 15px"><span style="font-weight: 600">Brightness</span><span style="color: #A3A3A3">{{level}}</span></div>
    <div style="display: grid; grid-template-columns: repeat(10, minmax(0, 1fr))">
      <sc-for list="{{steps}}" as="b" hint-placeholder-count="10"><button onClick="{{b.pick}}" aria-label="{{b.label}}" style="height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center; justify-content: center"><span style="width: 22px; height: 22px; border-radius: 50%; background: {{b.c}}"></span></button></sc-for>
    </div>
  </div>

  <div style="display: flex; flex-direction: column; gap: 10px">
    <div style="padding: 14px 18px; border-radius: 24px; background: #F5F5F5; color: #111111; display: flex; flex-direction: column; gap: 2px"><span style="display: flex; justify-content: space-between; font-size: 15px"><span style="font-weight: 600">Camera asked for location</span><span>12:21</span></span><span style="font-size: 14px">Blocked. Tap to allow it once.</span></div>
    <div style="padding: 14px 18px; border-radius: 24px; background: #171717; display: flex; flex-direction: column; gap: 2px"><span style="display: flex; justify-content: space-between; font-size: 15px"><span style="font-weight: 600">Calendar</span><span style="color: #A3A3A3">11:00</span></span><span style="font-size: 14px; color: #A3A3A3">Team meeting in 30 minutes</span></div>
  </div>
</div>`, make() {
const TILES = [
  ['Wi-Fi', 'Home', 'Off', 'M3 9a13 13 0 0 1 18 0M6 12.500a8.500 8.500 0 0 1 12 0M9 16a4 4 0 0 1 6 0M12 19.500v.01'],
  ['Mobile data', '4G', 'Off', 'M5 20v-4M10 20v-8M15 20V8M20 20V4'],
  ['Bluetooth', 'On', 'Off', 'M7 7l10 10-5 4V3l5 4L7 17'],
  ['Torch', 'On', 'Off', 'M7 3h10v4l-3 4v10h-4V11L7 7z'],
  ['Focus', 'On', 'Off', 'M20 14A8.500 8.500 0 1 1 10 4a7 7 0 0 0 10 10z'],
  ['Tracker shield', '214 blocked', 'Off', 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6z']
];
class Component extends DCLogic {
  state = { on: [true, true, false, false, false, true], Camera: false, Mic: false, Location: false, level: 6 };
  renderVals() {
    const s = this.state;
    const look = (on) => ({ on, bg: on ? '#F5F5F5' : '#171717', fg: on ? '#111111' : '#F5F5F5' });
    const names = ['Camera', 'Mic', 'Location'];
    const allowed = names.filter((n) => s[n]);
    return {
      tiles: TILES.map(([name, a, b, d], i) => ({ name, d, sub: s.on[i] ? a : b, ...look(s.on[i]), flip: () => this.setState({ on: s.on.map((v, k) => (k === i ? !v : v)) }) })),
      sensors: names.map((name) => ({ name, label: s[name] ? 'On' : 'Off', ...look(s[name]), line: s[name] ? '#F5F5F5' : '#6B6B6B', flip: () => this.setState({ [name]: !s[name] }) })),
      sensorNote: allowed.length ? allowed.length + ' on' : 'All off for every app',
      level: s.level * 10 + '%',
      steps: Array.from({ length: 10 }, (_, i) => ({ c: i < s.level ? '#F5F5F5' : '#4A4A4A', label: 'Brightness ' + (i + 1) * 10 + ' percent', pick: () => this.setState({ level: i + 1 }) }))
    };
  }
}
return Component; } };

/* ---------- Recents ---------- */
SCREENS.Recents = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 0 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; height: 56px; padding: 0 20px"><span style="display: flex; flex-direction: column"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 36px; line-height: 38px">{{name}}</h1><span style="font-size: 14px; color: #A3A3A3">{{note}}</span></span></div>
<div style="position: relative; height: 560px; overflow: hidden"><sc-for list="{{cards}}" as="k" hint-placeholder-count="4"><button onClick="{{k.p}}" aria-label="{{k.n}}" style="position: absolute; left: {{k.l}}; top: {{k.t}}; width: 270px; height: {{k.h}}; padding: 0; border: 0; border-radius: 34px; background: {{k.b}}; color: {{k.c}}; display: flex; flex-direction: column; align-items: center; justify-content: center"><svg aria-hidden="true" width="112" height="112" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.2" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.g}}"></path></svg></button></sc-for><sc-if value="{{none}}" hint-placeholder-val="{{ false }}"><span style="position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; font-size: 16px; color: #A3A3A3">No open apps</span></sc-if></div>
<div style="display: flex; justify-content: center; gap: 10px; height: 56px"><sc-for list="{{dock}}" as="k" hint-placeholder-count="4"><button onClick="{{k.p}}" aria-label="{{k.n}}" style="width: 56px; height: 56px; padding: 0; border: 0; border-radius: 50%; background: {{k.b}}; color: {{k.c}}; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="24" height="24" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.g}}"></path></svg></button></sc-for></div>
<div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px; padding: 0 20px"><button onClick="{{close}}" style="height: 52px; border: 0; border-radius: 26px; background: #171717; color: #F5F5F5; font-size: 14px; font-weight: 600">Close</button><button style="height: 52px; border: 0; border-radius: 26px; background: #171717; color: #F5F5F5; font-size: 14px; font-weight: 600">Split</button><button onClick="{{clear}}" style="height: 52px; border: 0; border-radius: 26px; background: #F5F5F5; color: #111111; font-size: 14px; font-weight: 600">Close all</button></div>
</div>`, make() {
const SM = {
  Phone: 'M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z',
  Messages: 'M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  Contacts: 'M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8M4 20c.5-4 3.500-6 8-6s7.500 2 8 6',
  Settings: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Clock: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3.500 2',
  Calculator: 'M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8.500 7.500h7M8.500 12v.01M12 12v.01M15.500 12v.01M8.500 16.500v.01M12 16.500v.01M15.500 16.500v.01',
  Calendar: 'M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8 3v4M16 3v4',
  Files: 'M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  Gallery: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM4 16l4.500-4.500 4 4 2.500-2.500 5 5M15.500 8.500v.01',
  Camera: 'M5 8h2.500L9 5.500h6L16.500 8H19a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7',
  Music: 'M9 18V6l11-2v12M6.500 15.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5M17.500 13.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5',
  Recorder: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21',
  Browser: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18',
  Privacy: 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6zM9 12l2 2 4-4',
  Themes: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 3v18M12 8h7.500M12 12h9M12 16h7.500',
  Store: 'M5 8h14l1 11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM9 8V7a3 3 0 0 1 6 0v1',
  Maps: 'M12 21c-4-5-7-8-7-11.500a7 7 0 0 1 14 0C19 13 16 16 12 21zM12 7.500a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Notes: 'M7 3h8l4 4v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM9 11h6M9 15h6',
  Weather: 'M8 18a4 4 0 0 1 0-8a5 5 0 0 1 9.700 1A3.500 3.500 0 0 1 17 18z',
  Mail: 'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3.500 7.500L12 13l8.500-5.500'
};
class Component extends DCLogic {
  state = { open: ['Messages', 'Browser', 'Music', 'Camera'], i: 1 };
  renderVals() {
    const s = this.state, note = { Messages: 'Used now', Browser: '6 trackers blocked', Music: 'Playing in background', Camera: 'Camera is off' };
    const mk = (n, k) => { const d = k - s.i, on = !d; return { n, l: 60 + d * 286 + 'px', t: on ? '0px' : '30px', h: on ? '560px' : '500px', b: on ? '#F5F5F5' : '#171717', c: on ? '#111111' : '#8C8C8C', g: SM[n], p: () => this.setState({ i: k }) }; };
    return {
      none: !s.open.length, name: s.open[s.i] || 'Recent', note: note[s.open[s.i]] || 'All clear', cards: s.open.map(mk), dock: s.open.map(mk),
      close: () => this.setState({ open: s.open.filter((_, k) => k !== s.i), i: Math.max(0, s.i - 1) }), clear: () => this.setState({ open: [], i: 0 })
    };
  }
}
return Component; } };

/* ---------- Recorder ---------- */
SCREENS.Recorder = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Recorder</h1></div><div style="display: flex; flex-direction: column; align-items: center; gap: 6px"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 96px; line-height: 96px; letter-spacing: -4px">00:42</span><span style="font-size: 15px; color: #A3A3A3">{{note}}</span></div>
<div aria-hidden="true" style="height: 170px; display: grid; grid-template-columns: repeat(25, minmax(0, 1fr)); gap: 4px; align-items: center"><sc-for list="{{wave}}" as="w" hint-placeholder-count="25"><span style="display: flex; flex-direction: column; gap: 4px"><sc-for list="{{w.d}}" as="d" hint-placeholder-count="5"><span style="aspect-ratio: 1 / 1; border-radius: 50%; background: {{w.c}}"></span></sc-for></span></sc-for></div>
<div style="display: flex; justify-content: center"><button onClick="{{flip}}" aria-label="{{act}}" style="width: 112px; height: 112px; border: 0; border-radius: 50%; background: #F5F5F5; display: flex; align-items: center; justify-content: center"><span style="width: 40px; height: 40px; border-radius: {{shape}}; background: #111111"></span></button></div>
<div style="padding: 6px 18px; border-radius: 28px; background: #171717"><sc-for list="{{old}}" as="o" hint-placeholder-count="3"><button style="width: 100%; height: 60px; padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; align-items: center; justify-content: space-between; text-align: left"><span style="display: flex; flex-direction: column"><span style="font-size: 15px; font-weight: 600">{{o.n}}</span><span style="font-size: 13px; color: #A3A3A3">{{o.d}}</span></span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 22px">{{o.l}}</span></button></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { on: true };
  renderVals() {
    const on = this.state.on;
    return {
      note: on ? 'Recording, saved only on this phone' : 'Paused', act: on ? 'Pause recording' : 'Resume recording', shape: on ? '8px' : '50%', flip: () => this.setState({ on: !on }),
      wave: Array.from({ length: 25 }, (_, i) => ({ c: i < 18 ? '#F5F5F5' : '#4A4A4A', d: Array.from({ length: i < 18 ? 1 + 2 * Math.round(4 * Math.abs(Math.sin(i * 1.1) * Math.cos(i * .35))) : 1 }, () => ({})) })),
      old: [['Meeting', 'Today', '18:20'], ['Voice 14', 'Yesterday', '03:05'], ['Idea', '18 December', '00:51']].map(([n, d, l]) => ({ n, d, l }))
    };
  }
}
return Component; } };

/* ---------- Settings ---------- */
SCREENS.Settings = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Settings</h1></div><div style="padding: 16px 0 12px"><label style="height: 52px; box-sizing: border-box; padding: 0 18px; border-radius: 26px; background: #171717; color: #A3A3A3; display: flex; align-items: center; gap: 12px"><svg aria-hidden="true" width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="M11 4a7 7 0 1 0 0 14a7 7 0 1 0 0-14M16 16l5 5"></path></svg><input aria-label="Search settings" placeholder="Search settings" style="flex: 1; min-width: 0; border: 0; outline: 0; background: transparent; color: #F5F5F5; font: inherit; font-size: 16px"></label></div>
<div style="flex: 1; min-height: 0; overflow-y: auto; scrollbar-width: none; display: flex; flex-direction: column; gap: 10px"><sc-for list="{{groups}}" as="g" hint-placeholder-count="5"><div style="flex-shrink: 0; border-radius: 28px; overflow: hidden; display: flex; flex-direction: column; gap: 2px"><sc-for list="{{g.r}}" as="r" hint-placeholder-count="3"><button style="height: 64px; padding: 0 16px; border: 0; border-radius: 6px; background: #171717; color: #F5F5F5; display: grid; grid-template-columns: 40px 1fr; gap: 14px; align-items: center; text-align: left"><span style="width: 40px; height: 40px; border-radius: 50%; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="21" height="21" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="{{r.d}}"></path></svg></span><span style="display: flex; flex-direction: column; gap: 1px"><span style="font-size: 16px; font-weight: 500">{{r.n}}</span><span style="font-size: 13px; color: #A3A3A3">{{r.s}}</span></span></button></sc-for></div></sc-for></div>
</div>`, make() {
const SM = {
  Phone: 'M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z',
  Messages: 'M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  Contacts: 'M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8M4 20c.5-4 3.500-6 8-6s7.500 2 8 6',
  Settings: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Clock: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3.500 2',
  Calculator: 'M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8.500 7.500h7M8.500 12v.01M12 12v.01M15.500 12v.01M8.500 16.500v.01M12 16.500v.01M15.500 16.500v.01',
  Calendar: 'M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8 3v4M16 3v4',
  Files: 'M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  Gallery: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM4 16l4.500-4.500 4 4 2.500-2.500 5 5M15.500 8.500v.01',
  Camera: 'M5 8h2.500L9 5.500h6L16.500 8H19a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7',
  Music: 'M9 18V6l11-2v12M6.500 15.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5M17.500 13.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5',
  Recorder: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21',
  Browser: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18',
  Privacy: 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6zM9 12l2 2 4-4',
  Themes: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 3v18M12 8h7.500M12 12h9M12 16h7.500',
  Store: 'M5 8h14l1 11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM9 8V7a3 3 0 0 1 6 0v1',
  Maps: 'M12 21c-4-5-7-8-7-11.500a7 7 0 0 1 14 0C19 13 16 16 12 21zM12 7.500a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Notes: 'M7 3h8l4 4v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM9 11h6M9 15h6',
  Weather: 'M8 18a4 4 0 0 1 0-8a5 5 0 0 1 9.700 1A3.500 3.500 0 0 1 17 18z',
  Mail: 'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3.500 7.500L12 13l8.500-5.500'
};
class Component extends DCLogic {
  renderVals() {
    const G = [
      [['Osmium Privacy', 'Who can see, hear and track you', SM.Privacy]],
      [['Network & internet', 'Wi-Fi, SIM, hotspot, VPN', 'M3 9a13 13 0 0 1 18 0M6 12.500a8.500 8.500 0 0 1 12 0M9 16a4 4 0 0 1 6 0M12 19.500v.01'], ['Connected devices', 'Bluetooth, pairing', 'M7 7l10 10-5 4V3l5 4L7 17']],
      [['Apps', 'Recent apps, default apps', 'M5 5h5v5H5zM14 5h5v5h-5zM5 14h5v5H5zM14 14h5v5h-5z'], ['Notifications', 'History, conversations', 'M6 16V11a6 6 0 0 1 12 0v5l2 2H4zM10 21h4'], ['Sound & vibration', 'Volume, ringtone', 'M4 9v6h4l6 5V4L8 9zM18 9a4 4 0 0 1 0 6']],
      [['Display & touch', 'Dark theme, font size', 'M12 8a4 4 0 1 0 0 8a4 4 0 1 0 0-8M12 3v1.500M12 19.500V21M3 12h1.500M19.500 12H21M5.600 5.600l1 1M17.400 17.400l1 1M18.400 5.600l-1 1M6.600 17.400l-1 1'], ['Wallpaper & style', 'Colours, icons, clock', SM.Themes]],
      [['Security & privacy', 'Screen lock, permissions', SM.Privacy], ['Location', 'On, 2 apps have access', SM.Maps]],
      [['Battery', '78%, about 1 day left', 'M3 8h15v8H3zM21 11v2M6 11v2M9 11v2'], ['Storage', '38% used, 28 GB free', SM.Files]],
      [['System', 'Languages, gestures, updates', SM.Settings], ['About phone', 'POCO M2 Pro', 'M8 3h8a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H8a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM11 18h2']]
    ];
    return { groups: G.map((g) => ({ r: g.map(([n, s, d]) => ({ n, s, d })) })) };
  }
}
return Component; } };

/* ---------- Setup ---------- */
SCREENS.Setup = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; height: 44px"><span role="img" aria-label="{{stepLabel}}" style="display: flex; gap: 8px"><sc-for list="{{prog}}" as="p" hint-placeholder-count="5"><span style="width: 12px; height: 12px; border-radius: 50%; background: {{p.c}}"></span></sc-for></span><span style="font-size: 14px; color: #A3A3A3">{{count}}</span></div>
<svg aria-hidden="true" width="216" height="216" viewBox="0 0 216 216" style="align-self: center"><sc-for list="{{art}}" as="q" hint-placeholder-count="20"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="currentColor"></circle></sc-for></svg>
<div style="display: flex; flex-direction: column; gap: 10px; min-height: 130px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 50px; letter-spacing: -1px">{{title}}</h1><span style="font-size: 16px; line-height: 23px; color: #A3A3A3">{{body}}</span></div>
<div style="height: 210px; display: flex; flex-direction: column; gap: 8px"><sc-for list="{{opt}}" as="o" hint-placeholder-count="3"><button onClick="{{o.p}}" aria-pressed="{{o.on}}" style="height: 64px; padding: 0 20px; border: 0; border-radius: 24px; background: {{o.b}}; color: {{o.c}}; display: flex; align-items: center; justify-content: space-between; text-align: left"><span style="font-size: 16px; font-weight: 600">{{o.n}}</span><span style="font-size: 14px">{{o.v}}</span></button></sc-for></div>
<div style="display: flex; gap: 8px"><button onClick="{{back}}" style="width: 110px; height: 68px; border: 0; border-radius: 34px; background: #171717; color: #F5F5F5; font-size: 16px; font-weight: 600">Back</button><button onClick="{{next}}" style="flex: 1; height: 68px; border: 0; border-radius: 34px; background: #F5F5F5; color: #111111; font-size: 17px; font-weight: 600">{{nextName}}</button></div>
</div>`, make() {
const ICON = {
  Phone: '011000000111000000111000000011000000001100000000110110000011111000001111000000110',
  Messages: '011111110111111111111111111110101011111111111111111111011111110001100000001000000',
  Contacts: '000111000001111100001111100000111000000000000001111100011111110111111111111111111',
  Settings: '000111000010111010001111100111000111111000111111000111001111100010111010000111000',
  Clock: '001111100010000010100010001100010001100011101100000001100000001010000010001111100',
  Calculator: '111111111111111111000000000110111011110111011000000000110111011110111011000000000',
  Calendar: '010000010111111111111111111100000001101010101100000001101010101100000001111111111',
  Files: '000000000111100000111111111111111111100000001100000001100000001111111111000000000',
  Gallery: '111111111100000001101100001101100001100000101100101111101111111111111111111111111',
  Camera: '000111000111111111110000011100111001100111001100111001110000011111111111000000000',
  Music: '000111111000111111000100001000100001000100001011100111111101111111101111011000110',
  Recorder: '000111000000111000000111000010111010010111010010000010001111100000010000001111100',
  Browser: '001111100010010010100010001111111111100010001111111111100010001010010010001111100',
  Privacy: '111111111111111111111101111111000111111101111011111110001111100000111000000010000',
  Themes: '001111100010001110100001111100001111100001111100001111100001111010001110001111100',
  Store: '001111100010000010111111111111111111110111011111000111111111111111111111111111111'
};
const glyph = (n, p, k) => [...ICON[n]].flatMap((b, i) => (b === '1' ? [{ x: (i % 9 + .5) * p, y: (Math.floor(i / 9) + .5) * p, r: p * (k || .42) }] : []));
class Component extends DCLogic {
  state = { i: 0, pick: [0, 0, 1, 0], net: [true, true, true] };
  renderVals() {
    const S = [
      ['Hello', 'Choose your language. You can change it later.', 'Browser', [['English', ''], ['हिन्दी', ''], ['Hinglish', '']]],
      ['Private', 'These start switched on. Nothing is sent to us.', 'Privacy', [['Block trackers', ''], ['New apps offline', ''], ['Hide lock screen text', '']]],
      ['Google', 'Some apps need it for notifications.', 'Store', [['No Google', 'Most private'], ['microG', 'Recommended'], ['Decide later', '']]],
      ['Theme', 'The whole phone follows your choice.', 'Themes', [['Ink', 'Black'], ['Paper', 'White'], ['Graphite', 'Grey']]],
      ['Ready', 'Swipe up from the bottom any time to come home.', 'Clock', []]
    ];
    const s = this.state, [title, body, art, list] = S[s.i];
    return {
      title, body, art: glyph(art, 24), count: s.i + 1 + ' of 5', stepLabel: 'Step ' + (s.i + 1) + ' of 5', prog: S.map((_, k) => ({ c: k <= s.i ? '#F5F5F5' : '#3D3D3D' })),
      opt: list.map(([n, v], k) => { const many = s.i === 1, on = many ? s.net[k] : s.pick[s.i] === k; return { n, v: many ? (on ? 'On' : 'Off') : v, on, b: on ? '#F5F5F5' : '#171717', c: on ? '#111111' : '#F5F5F5', p: () => this.setState(many ? { net: s.net.map((x, j) => (j === k ? !x : x)) } : { pick: s.pick.map((x, j) => (j === s.i ? k : x)) }) }; }),
      back: () => this.setState({ i: Math.max(0, s.i - 1) }), next: () => this.setState({ i: (s.i + 1) % 5 }), nextName: s.i === 4 ? 'Start' : 'Next'
    };
  }
}
return Component; } };

/* ---------- Themes ---------- */
SCREENS.Themes = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 24px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: {{t.bg}}; color: {{t.fg}}">
  <h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 52px; line-height: 52px; letter-spacing: -1px">Themes</h1>

  <div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px 12px">
    <sc-for list="{{themes}}" as="x" hint-placeholder-count="6">
      <button onClick="{{x.pick}}" aria-pressed="{{x.on}}" style="border: 0; padding: 0; background: transparent; color: {{t.fg}}; display: flex; flex-direction: column; align-items: center; gap: 8px">
        <span style="width: 100%; height: 196px; box-sizing: border-box; padding: 14px 10px; border-radius: 20px; border: 2px solid {{x.ring}}; background: {{x.bg}}; color: {{x.fg}}; display: flex; flex-direction: column; justify-content: space-between">
          <span style="font-family: Doto, monospace; font-weight: 900; font-size: 28px; line-height: 28px; text-align: left">11:47</span>
          <span style="height: 44px; border-radius: 12px; background: {{x.card}}"></span>
          <span style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 7px">
            <sc-for list="{{x.icons}}" as="i" hint-placeholder-count="6"><span style="aspect-ratio: 1 / 1; border-radius: {{i.r}}; background: {{i.c}}"></span></sc-for>
          </span>
        </span>
        <span style="font-size: 14px; font-weight: 500">{{x.name}}</span>
      </button>
    </sc-for>
  </div>

  <div style="display: flex; flex-direction: column; gap: 16px; padding: 16px; border-radius: 28px; background: {{t.card}}">
    <sc-for list="{{groups}}" as="g" hint-placeholder-count="2">
      <div style="display: flex; flex-direction: column; gap: 8px">
        <span style="font-size: 14px; color: {{t.mute}}">{{g.name}}</span>
        <div style="display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px">
          <sc-for list="{{g.options}}" as="o" hint-placeholder-count="3">
            <button onClick="{{o.pick}}" aria-pressed="{{o.on}}" style="height: 44px; border-radius: 14px; border: 1px solid {{o.line}}; background: {{o.bg}}; color: {{o.fg}}; font-size: 14px; font-weight: 500">{{o.name}}</button>
          </sc-for>
        </div>
      </div>
    </sc-for>
  </div>
</div>`, make() {
const THEMES = [
  { name: 'Ink', bg: '#000000', card: '#171717', fg: '#F5F5F5', mute: '#A3A3A3', dim: '#3D3D3D' },
  { name: 'Paper', bg: '#E8E8E6', card: '#FFFFFF', fg: '#111111', mute: '#575757', dim: '#B9B9B6' },
  { name: 'Graphite', bg: '#2A2C2E', card: '#393C3F', fg: '#F1F2F3', mute: '#BDC1C5', dim: '#5B6064' },
  { name: 'Blueprint', bg: '#0B1B3A', card: '#14294F', fg: '#E6EEFF', mute: '#A3B6DC', dim: '#36507F' },
  { name: 'Phosphor', bg: '#07120B', card: '#102216', fg: '#B8F5C8', mute: '#7DB58D', dim: '#28492F' },
  { name: 'Amber', bg: '#140D02', card: '#261B08', fg: '#FFC66B', mute: '#C7964A', dim: '#4D3916' }
];
const RADII = { Circle: '50%', Soft: '30%', Square: '4%' };
class Component extends DCLogic {
  state = { theme: 1, shape: 'Circle', icons: 'Filled' };
  renderVals() {
    const s = this.state;
    const t = THEMES[s.theme];
    const group = (name, key, opts) => ({
      name,
      options: opts.map((o) => {
        const on = s[key] === o;
        return { name: o, on, bg: on ? t.fg : 'transparent', fg: on ? t.bg : t.fg, line: on ? t.fg : t.mute, pick: () => this.setState({ [key]: o }) };
      })
    });
    return {
      t,
      themes: THEMES.map((x, i) => ({
        ...x,
        on: i === s.theme,
        ring: i === s.theme ? t.fg : t.dim,
        pick: () => this.setState({ theme: i }),
        icons: Array.from({ length: 6 }, (_, n) => ({ r: RADII[s.shape], c: s.icons === 'Filled' ? x.fg : s.icons === 'Muted' ? x.dim : n % 2 ? x.dim : x.fg }))
      })),
      groups: [group('Icon shape', 'shape', ['Circle', 'Soft', 'Square']), group('Icon fill', 'icons', ['Filled', 'Muted', 'Mixed'])]
    };
  }
}
return Component; } };

/* ---------- Update ---------- */
SCREENS.Update = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 28px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; justify-content: space-between; align-items: center; min-height: 52px"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 52px; letter-spacing: -1px">Update</h1></div><div style="display: flex; justify-content: space-between; align-items: flex-end"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 112px; line-height: 96px; letter-spacing: -5px">{{big}}</span><span style="text-align: right; font-size: 14px; line-height: 20px; color: #A3A3A3"><span style="color: #F5F5F5; font-size: 16px; font-weight: 600">{{status}}</span><br>{{sub}}</span></div>
<div role="progressbar" aria-label="Update progress" aria-valuenow="{{pct}}" style="align-self: center"><svg aria-hidden="true" width="350" height="112" viewBox="0 0 350 112" style="display: block"><sc-for list="{{bar}}" as="q" hint-placeholder-count="40"><circle cx="{{q.x}}" cy="{{q.y}}" r="{{q.r}}" fill="{{q.c}}"></circle></sc-for></svg></div>
<div style="padding: 18px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 12px"><sc-for list="{{notes}}" as="n" hint-placeholder-count="4"><div style="display: grid; grid-template-columns: 88px 1fr; gap: 10px; font-size: 15px; line-height: 20px"><span style="color: #A3A3A3">{{n.k}}</span><span style="font-weight: 500">{{n.t}}</span></div></sc-for></div>
<div style="padding: 4px 18px; border-radius: 28px; background: #171717; display: flex; flex-direction: column"><sc-for list="{{tog}}" as="t" hint-placeholder-count="3"><div style="height: 56px; display: flex; align-items: center; justify-content: space-between"><span style="font-size: 15px; font-weight: 500">{{t.n}}</span><button onClick="{{t.flip}}" aria-pressed="{{t.on}}" aria-label="{{t.n}}" style="width: 60px; height: 44px; padding: 0; border: 0; background: transparent; display: flex; align-items: center"><span style="width: 60px; height: 34px; box-sizing: border-box; padding: 4px; border-radius: 17px; border: 1px solid #7A7A7A; background: {{t.s.track}}; display: flex; justify-content: {{t.s.side}}"><span style="width: 24px; height: 24px; border-radius: 50%; background: {{t.s.knob}}"></span></span></button></div></sc-for></div>
<div style="display: flex; flex-direction: column; gap: 12px"><span style="font-size: 14px; line-height: 19px; color: #A3A3A3">Your apps, photos and settings stay. The phone restarts once and cannot be used for a few minutes.</span><button onClick="{{go}}" style="height: 68px; border: 0; border-radius: 34px; background: {{bb}}; color: {{bc}}; font-size: 17px; font-weight: 600">{{act}}</button></div>
</div>`, make() {
const sw = (on) => ({ track: on ? '#F5F5F5' : 'transparent', side: on ? 'flex-end' : 'flex-start', knob: on ? '#111111' : '#A3A3A3' });
const field = (w, h, p, f) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(0, Math.min(1, f(c, r))); const k = Math.round(42 + 203 * v); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.16 + .26 * v), c: 'rgb(' + k + ',' + k + ',' + k + ')' }); } return o; };
class Component extends DCLogic {
  state = { p: 0, step: 0, a: true, b: true, c: true };
  componentWillUnmount() { clearInterval(this.timer); }
  advance() {
    const s = this.state.step;
    clearInterval(this.timer);
    if (s === 1) return this.setState({ step: 0, p: 0 });
    if (s === 2) return this.setState({ step: 3 });
    if (s === 3) return this.setState({ step: 0, p: 0 });
    this.setState({ step: 1, p: 0 });
    this.timer = setInterval(() => { const p = Math.min(100, this.state.p + 2); if (p === 100) clearInterval(this.timer); this.setState({ p, step: p === 100 ? 2 : 1 }); }, 100);
  }
  renderVals() {
    const s = this.state, k = s.step;
    return {
      big: k === 1 ? s.p + '%' : '1.1', pct: k === 3 ? 100 : s.p,
      status: ['Ready to download', 'Downloading', 'Checked and safe', 'Up to date'][k], sub: ['420 MB, you have 1.0', Math.round(s.p * 4.2) + ' of 420 MB', 'Signature matches', 'Installed just now'][k],
      bar: field(25, 8, 14, (c, r) => ((c * 8 + (7 - r)) / 200 < (k === 3 ? 100 : s.p) / 100 ? 1 : .08)),
      notes: [['Security', 'December 2026 patches'], ['New', 'Turn face down to switch sensors off'], ['Better', 'App drawer opens faster'], ['Fixed', 'Clock widget after restart']].map(([a, t]) => ({ k: a, t })),
      tog: [['a', 'Download on Wi-Fi by itself'], ['b', 'Ask before installing'], ['c', 'Back up before updating']].map(([q, n]) => ({ n, on: s[q], s: sw(s[q]), flip: () => this.setState({ [q]: !s[q] }) })),
      go: () => this.advance(), act: ['Download', 'Cancel', 'Restart and install', 'Check again'][k], bb: k === 1 || k === 3 ? '#171717' : '#F5F5F5', bc: k === 1 || k === 3 ? '#F5F5F5' : '#111111'
    };
  }
}
return Component; } };

/* ---------- Widgets ---------- */
SCREENS.Widgets = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 24px; display: flex; flex-direction: column; justify-content: space-between; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
  <h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 52px; line-height: 52px; letter-spacing: -1px">Widgets</h1>

  <div style="display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 12px">
    <div style="height: 169px; box-sizing: border-box; padding: 12px; border-radius: 50%; background: #F5F5F5; display: flex">
      <svg role="img" aria-label="Analog clock showing 11:47" viewBox="0 0 100 100" width="145" height="145"><g fill="#111111"><circle cx="50" cy="6" r="3"></circle><circle cx="94" cy="50" r="3"></circle><circle cx="50" cy="94" r="3"></circle><circle cx="6" cy="50" r="3"></circle><circle cx="72" cy="11.900" r="1.500"></circle><circle cx="88.100" cy="28" r="1.500"></circle><circle cx="88.100" cy="72" r="1.500"></circle><circle cx="72" cy="88.100" r="1.500"></circle><circle cx="28" cy="88.100" r="1.500"></circle><circle cx="11.900" cy="72" r="1.500"></circle><circle cx="11.900" cy="28" r="1.500"></circle><circle cx="28" cy="11.900" r="1.500"></circle></g><g stroke="#111111" stroke-linecap="round"><line x1="50" y1="50" x2="47.200" y2="25.200" stroke-width="6"></line><line x1="50" y1="50" x2="12.900" y2="42.900" stroke-width="3"></line></g><circle cx="50" cy="50" r="5" fill="#111111"></circle></svg>
    </div>
    <div style="height: 169px; box-sizing: border-box; padding: 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; justify-content: space-between">
      <span style="font-size: 14px; color: #A3A3A3">Next alarm</span>
      <div><div style="font-family: Doto, monospace; font-weight: 900; font-size: 48px; line-height: 48px; letter-spacing: -2px">06:30</div><div style="font-size: 13px; color: #A3A3A3">Tomorrow</div></div>
    </div>
  </div>

  <div style="box-sizing: border-box; padding: 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 12px">
    <div style="display: flex; justify-content: space-between; align-items: baseline"><span style="font-size: 14px; color: #A3A3A3">2026, 9 days left</span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 26px; line-height: 26px">97%</span></div>
    <div role="img" aria-label="356 of 365 days passed" style="display: grid; grid-template-columns: repeat(31, minmax(0, 1fr)); gap: 3px">
      <sc-for list="{{days}}" as="d" hint-placeholder-count="365"><span style="aspect-ratio: 1 / 1; border-radius: 50%; background: {{d.color}}"></span></sc-for>
    </div>
  </div>

  <div style="box-sizing: border-box; padding: 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; gap: 10px">
    <span style="font-size: 14px; color: #A3A3A3">Who used what today</span>
    <sc-for list="{{log}}" as="r" hint-placeholder-count="3">
      <div style="display: grid; grid-template-columns: 84px 1fr auto; align-items: center; font-size: 15px"><span style="font-weight: 600">{{r.app}}</span><span>{{r.what}}</span><span style="color: #A3A3A3; font-size: 14px">{{r.when}}</span></div>
    </sc-for>
  </div>

  <div style="box-sizing: border-box; padding: 12px 12px 12px 16px; border-radius: 28px; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: space-between; gap: 12px">
    <div style="flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 10px"><span style="font-size: 15px; font-weight: 600">{{playLabel}}</span>
      <div aria-hidden="true" style="display: flex; align-items: center; gap: 4px; height: 32px"><sc-for list="{{bars}}" as="b" hint-placeholder-count="30"><span style="width: 4px; height: {{b.h}}; border-radius: 2px; background: {{b.c}}"></span></sc-for></div>
    </div>
    <button onClick="{{toggle}}" aria-label="{{playAction}}" style="width: 64px; height: 64px; border: 0; border-radius: 50%; background: #111111; color: #F5F5F5; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="26" height="26" viewBox="0 0 24 24" fill="currentColor"><path d="{{icon}}"></path></svg></button>
  </div>
</div>`, make() {
class Component extends DCLogic {
  state = { playing: true };
  renderVals() {
    const p = this.state.playing;
    return {
      days: Array.from({ length: 365 }, (_, i) => ({ color: i < 356 ? '#F5F5F5' : '#4A4A4A' })),
      log: [
        { app: 'Camera', what: 'Location', when: '10:12' },
        { app: 'Phone', what: 'Microphone', when: '09:48' },
        { app: 'Browser', what: 'Blocked: camera', when: '09:05' }
      ],
      bars: Array.from({ length: 30 }, (_, i) => ({ h: (p ? 8 + Math.round(12 * Math.abs(Math.sin(i * 0.9)) + 12 * Math.abs(Math.sin(i * 0.37))) : 6) + 'px', c: i < 13 ? '#111111' : '#A8A8A8' })),
      playLabel: p ? 'Playing' : 'Paused',
      playAction: p ? 'Pause' : 'Play',
      icon: p ? 'M6 4h4v16H6zM14 4h4v16h-4z' : 'M7 4l13 8-13 8z',
      toggle: () => this.setState({ playing: !p })
    };
  }
}
return Component; } };

/* ---------- Gallery ---------- */
SCREENS.Gallery = { html: `<div style="position: relative; width: 390px; height: 867px; box-sizing: border-box; padding: 44px 14px 30px; display: flex; flex-direction: column; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 44px; line-height: 50px">{{title}}</h1>
<div style="flex: 1; min-height: 0; padding-top: 6px; overflow-y: auto; scrollbar-width: none">
<sc-if value="{{grid}}"><div><sc-for list="{{months}}" as="g"><div><div style="padding: 16px 4px 10px; font-size: 15px; font-weight: 600">{{g.m}}</div><div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 3px"><sc-for list="{{g.p}}" as="p"><button onClick="{{p.open}}" aria-label="{{p.a}}" style="position: relative; aspect-ratio: 1; padding: 0; border: 0; border-radius: 8px; overflow: hidden; background: #171717; transform: scale({{p.z}})"><svg aria-hidden="true" width="100%" height="100%" viewBox="0 0 90 120" preserveAspectRatio="xMidYMid slice" style="display: block"><sc-for list="{{p.d}}" as="d"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="{{d.f}}" fill-opacity="{{d.o}}"></circle></sc-for></svg><span style="position: absolute; left: 5px; top: 5px; width: 20px; height: 20px; box-sizing: border-box; border: 2px solid #fffffe; border-radius: 50%; background: {{p.dot}}; opacity: {{p.sel}}"></span></button></sc-for></div></div></sc-for></div></sc-if>
<sc-if value="{{alb}}"><div style="padding-top: 14px; display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 20px 12px"><sc-for list="{{albums}}" as="a"><button onClick="{{a.p}}" style="padding: 0; border: 0; background: transparent; color: #F5F5F5; text-align: left"><span style="display: block; aspect-ratio: 1; border-radius: 20px; overflow: hidden; background: #171717"><svg aria-hidden="true" width="100%" height="100%" viewBox="0 0 90 120" preserveAspectRatio="xMidYMid slice" style="display: block"><sc-for list="{{a.d}}" as="d"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="{{d.f}}" fill-opacity="{{d.o}}"></circle></sc-for></svg></span><span style="display: block; margin-top: 10px; font-size: 15px; font-weight: 600">{{a.n}}</span><span style="font-size: 13px; color: #A3A3A3">{{a.c}}</span></button></sc-for></div></sc-if>
<sc-if value="{{none}}"><div style="height: 100%; display: flex; align-items: center; justify-content: center; text-align: center; font-size: 16px; color: #A3A3A3">The bin is empty.<br><br>Deleted photos stay here for 30 days.</div></sc-if>
</div>
<div style="display: flex; gap: 6px; padding-top: 10px"><sc-for list="{{bar}}" as="b"><button onClick="{{b.p}}" style="flex: 1; border: 0; border-radius: 25px; height: 50px; font-size: 15px; font-weight: 600; background: {{b.bg}}; color: {{b.fg}}">{{b.n}}</button></sc-for></div>
<sc-if value="{{view}}"><div style="position: absolute; inset: 0; background: #000001; color: #fffffe; display: flex; flex-direction: column; justify-content: space-between; padding: 46px 14px 34px"><span style="padding-left: 6px; font-size: 15px">{{when}}</span><div style="height: 482px; border-radius: 4px; overflow: hidden"><svg aria-hidden="true" width="100%" height="100%" viewBox="0 0 90 120" preserveAspectRatio="xMidYMid slice" style="display: block"><sc-for list="{{big}}" as="d"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="{{d.f}}" fill-opacity="{{d.o}}"></circle></sc-for></svg></div><div style="display: flex; gap: 6px"><sc-for list="{{acts}}" as="b"><button onClick="{{b.p}}" style="flex: 1; border: 0; border-radius: 25px; height: 50px; font-size: 15px; font-weight: 600; background: #1f1f1e; color: #fffffe">{{b.n}}</button></sc-for></div></div></sc-if>
</div>`, make() {
const ring = (x, y, cx, cy, R, w) => Math.abs(Math.hypot(x - cx, y - cy) - R) < w;
const ART = [
  (x, y) => Math.hypot(x - .68, y - .36) < .17 ? 1 : y > .85 + .12 * Math.sin(x * 7) ? .6 : .12,
  (x, y) => .5 + .5 * Math.sin(Math.hypot(x - .5, y - .66) * 24),
  (x, y) => y > .35 + Math.abs(x - .42) * 1.5 ? .9 : y > .75 + Math.abs(x - .85) * 1.3 ? .5 : .12,
  (x, y) => .12 + .85 * Math.pow(Math.abs(Math.sin(y * 7 + Math.sin(x * 5) * 1.3)), 2),
  (x, y) => Math.hypot(x - .5, y - .6) < .34 && Math.hypot(x - .66, y - .5) > .3 ? 1 : (x * 97 + y * 61) % 1 < .06 ? .7 : .1,
  (x, y) => 1.33 - y < [.3, .75, .5, 1, .62, .38][Math.floor(x * 6)] ? .8 : .12,
  (x, y) => .12 + .8 * x * (1 - y / 1.33),
  (x, y) => ring(x, y, .36, .66, .24, .06) || ring(x, y, .66, .66, .24, .06) ? 1 : .12,
  (x, y) => .15 + .8 * Math.pow(Math.abs(Math.sin((x + y) * 5)), 3)
];
const paint = (f, w, h, p) => { const o = []; for (let r = 0; r < h; r++) for (let c = 0; c < w; c++) { const v = Math.max(.08, Math.min(1, f((c + .5) / w, (r + .5) / w))); o.push({ x: (c + .5) * p, y: (r + .5) * p, r: p * (.12 + .36 * v), o: .25 + .75 * v }); } return o; };
const ink = (l, f) => l.map((d) => ({ ...d, f }));
const SMALL = ART.map((f) => ink(paint(f, 9, 12, 10), '#F5F5F5')), BIG = [];
const N = 22, DAY = [23, 23, 22, 21, 20, 20, 18, 17, 15, 12, 9, 5, 30, 28, 27, 25, 22, 19, 16, 11, 8, 2];
class Component extends DCLogic {
  state = { tab: 0, album: -1, open: -1, sel: [], bin: [], pick: false };
  back() {
    const s = this.state;
    if (s.open >= 0) this.setState({ open: -1 }); else if (s.pick) this.setState({ pick: false, sel: [] }); else if (s.album >= 0) this.setState({ album: -1 }); else if (s.tab) this.setState({ tab: 0 }); else return false;
    return true;
  }
  renderVals() {
    const s = this.state, set = (o) => () => this.setState(o), live = [...Array(N).keys()].filter((i) => !s.bin.includes(i));
    const AL = [['Camera', (i) => i % 3 !== 2], ['Screenshots', (i) => i % 3 === 2], ['Chat images', (i) => i % 4 === 1], ['Downloads', (i) => i % 5 === 0]].map(([n, f]) => [n, live.filter(f)]).filter((a) => a[1].length);
    const list = s.tab === 2 ? s.bin : s.tab === 1 ? (s.album >= 0 && AL[s.album] ? AL[s.album][1] : []) : live, albums = s.tab === 1 && s.album < 0;
    const tile = (i) => ({ a: 'Photo ' + (i + 1), d: SMALL[i % 9], z: s.sel.includes(i) ? .88 : 1, sel: s.pick ? 1 : 0, dot: s.sel.includes(i) ? '#fffffe' : '#00000066', open: () => (s.pick ? this.setState({ sel: s.sel.includes(i) ? s.sel.filter((x) => x !== i) : [...s.sel, i] }) : this.setState({ open: i })) });
    const share = () => phone.toast('Location, phone ka naam aur chhupi jaankari hata di. Ab share hoga.'), b = (n, p, on) => ({ n, p, bg: on ? '#F5F5F5' : '#171717', fg: on ? '#111111' : '#F5F5F5' });
    const o = s.open;
    return {
      title: s.pick ? s.sel.length + ' selected' : s.tab === 2 ? 'Bin' : s.tab === 0 ? 'Gallery' : s.album >= 0 && AL[s.album] ? AL[s.album][0] : 'Albums',
      grid: !albums && list.length > 0, alb: albums, none: s.tab === 2 && !list.length,
      months: [['December', 0, 12], ['November', 12, N]].map(([m, a, z]) => ({ m, p: list.filter((i) => i >= a && i < z).map(tile) })).filter((g) => g.p.length),
      albums: AL.map(([n, l], k) => ({ n, c: l.length, d: SMALL[l[0] % 9], p: set({ album: k }) })),
      bar: s.pick ? [b('Share', () => { if (s.sel.length) share(); }), b('Delete', () => this.setState({ bin: [...s.bin, ...s.sel], sel: [], pick: false })), b('Cancel', set({ pick: false, sel: [] }))]
        : [b('Photos', set({ tab: 0, album: -1 }), s.tab === 0), b('Albums', set({ tab: 1, album: -1 }), s.tab === 1), b('Bin', set({ tab: 2, album: -1 }), s.tab === 2), ...(s.tab === 0 ? [b('Select', set({ pick: true }))] : [])],
      view: o >= 0, when: o >= 0 ? DAY[o] + (o < 12 ? ' December' : ' November') + ' 2026, 5:4' + o % 10 + ' pm' : '', big: o >= 0 ? (BIG[o % 9] ||= ink(paint(ART[o % 9], 24, 32, 3.75), '#fffffe')) : [],
      acts: s.tab === 2 ? [{ n: 'Restore', p: () => this.setState({ bin: s.bin.filter((x) => x !== o), open: -1 }) }]
        : [{ n: 'Share', p: share }, { n: 'Details', p: () => phone.toast('Is photo mein jagah save hai. Share karte waqt hat jayegi.') }, { n: 'Delete', p: () => this.setState({ bin: [...s.bin, o], open: -1 }) }]
    };
  }
}
return Component; } };

/* ---------- Main ---------- */
SCREENS.Main = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 44px 20px 30px; display: flex; flex-direction: column; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<sc-if value="{{home}}"><div style="flex: 1; display: flex; flex-direction: column; justify-content: space-between">
<div><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 104px; line-height: 112px; letter-spacing: -3px">12:36</h1><div style="display: flex; justify-content: space-between; font-size: 15px; color: #A3A3A3"><span>Wednesday 23 December</span><span>Alarm Thu 7:00 am</span></div></div>
<div style="display: flex; gap: 12px"><div style="flex: 1; height: 168px; box-sizing: border-box; padding: 14px 16px 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; justify-content: space-between"><div style="display: flex; justify-content: space-between; align-items: center"><span style="font-size: 14px; color: #A3A3A3">Battery</span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 26px">56%</span></div><svg aria-hidden="true" width="133" height="100" viewBox="0 0 133 100"><sc-for list="{{bat}}" as="d"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="{{d.c}}"></circle></sc-for></svg></div><div style="flex: 1; height: 168px; box-sizing: border-box; padding: 14px 16px 16px; border-radius: 28px; background: #171717; display: flex; flex-direction: column; justify-content: space-between"><div style="display: flex; justify-content: space-between; align-items: center"><span style="font-size: 14px; color: #A3A3A3">Year</span><span style="font-family: Doto, monospace; font-weight: 900; font-size: 26px">97%</span></div><svg aria-hidden="true" width="133" height="100" viewBox="0 0 133 100"><sc-for list="{{year}}" as="d"><circle cx="{{d.x}}" cy="{{d.y}}" r="{{d.r}}" fill="{{d.c}}"></circle></sc-for></svg></div></div>
<div style="display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); row-gap: 14px"><sc-for list="{{fav}}" as="k"><button style="padding: 0; border: 0; background: transparent; color: #F5F5F5; display: flex; flex-direction: column; align-items: center; gap: 6px; font-size: 13px"><span style="width: 56px; height: 56px; border-radius: 50%; background: #171717; display: flex; align-items: center; justify-content: center"><svg aria-hidden="true" width="26" height="26" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.7" stroke-linecap="round" stroke-linejoin="round"><path d="{{k.d}}"></path></svg></span>{{k.n}}</button></sc-for></div>
<div style="display: flex; gap: 8px"><button onClick="{{find}}" style="flex: 1; height: 52px; padding: 0 18px; border: 0; border-radius: 26px; background: #171717; color: #F5F5F5; font-size: 15px; font-weight: 600">Search apps</button><button onClick="{{edit}}" style="height: 52px; padding: 0 18px; border: 0; border-radius: 26px; background: #171717; color: #F5F5F5; font-size: 15px; font-weight: 600">Customise</button></div>
</div></sc-if>
<sc-if value="{{custom}}"><div style="flex: 1; display: flex; flex-direction: column">
<h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 44px; line-height: 50px">Customise</h1>
<span style="margin-top: 24px; font-size: 14px; color: #A3A3A3">Theme</span>
<div style="margin-top: 8px; display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 8px"><sc-for list="{{sw}}" as="s"><button aria-pressed="{{s.on}}" onClick="{{s.p}}" style="height: 104px; padding: 12px 14px; border: {{s.w}}px solid {{s.b}}; border-radius: 20px; background: {{s.bg}}; color: {{s.fg}}; display: flex; flex-direction: column; justify-content: flex-end; text-align: left"><span style="font-family: Doto, monospace; font-weight: 900; font-size: 36px; line-height: 38px">12</span><span style="font-size: 14px; font-weight: 600">{{s.n}}</span></button></sc-for></div>
<span style="margin-top: 24px; font-size: 14px; color: #A3A3A3">Icon shape</span>
<div style="margin-top: 8px; display: flex; gap: 8px"><sc-for list="{{shapes}}" as="s"><button aria-pressed="{{s.on}}" onClick="{{s.p}}" style="flex: 1; height: 48px; border: 0; border-radius: 26px; background: {{s.bg}}; color: {{s.fg}}; font-size: 15px; font-weight: 600">{{s.n}}</button></sc-for></div>
<button onClick="{{done}}" style="margin-top: auto; height: 52px; padding: 0 18px; border: 0; border-radius: 26px; background: #F5F5F5; color: #111111; font-size: 15px; font-weight: 600">Done</button>
</div></sc-if>
</div>`, make() {
const SM = {
  Phone: 'M6 3h3l2 5-2.5 1.5a11 11 0 0 0 6 6L16 13l5 2v3a3 3 0 0 1-3 3A15 15 0 0 1 3 6a3 3 0 0 1 3-3z',
  Messages: 'M5 5h14a2 2 0 0 1 2 2v8a2 2 0 0 1-2 2h-8l-5 4v-4H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2z',
  Contacts: 'M12 4a4 4 0 1 0 0 8a4 4 0 1 0 0-8M4 20c.5-4 3.500-6 8-6s7.500 2 8 6',
  Settings: 'M4 7h9M17 7h3M4 17h3M11 17h9M15 5a2 2 0 1 0 0 4a2 2 0 1 0 0-4M9 15a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Clock: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 7v5l3.500 2',
  Calculator: 'M7 3h10a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM8.500 7.500h7M8.500 12v.01M12 12v.01M15.500 12v.01M8.500 16.500v.01M12 16.500v.01M15.500 16.500v.01',
  Calendar: 'M6 5h12a2 2 0 0 1 2 2v11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM4 10h16M8 3v4M16 3v4',
  Files: 'M3 8a2 2 0 0 1 2-2h4l2 2h8a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z',
  Gallery: 'M6 4h12a2 2 0 0 1 2 2v12a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V6a2 2 0 0 1 2-2zM4 16l4.500-4.500 4 4 2.500-2.500 5 5M15.500 8.500v.01',
  Camera: 'M5 8h2.500L9 5.500h6L16.500 8H19a2 2 0 0 1 2 2v7a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2v-7a2 2 0 0 1 2-2zM12 10a3.500 3.500 0 1 0 0 7a3.500 3.500 0 1 0 0-7',
  Music: 'M9 18V6l11-2v12M6.500 15.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5M17.500 13.500a2.500 2.500 0 1 0 0 5a2.500 2.500 0 1 0 0-5',
  Recorder: 'M12 3a3 3 0 0 0-3 3v5a3 3 0 0 0 6 0V6a3 3 0 0 0-3-3zM5.500 11a6.500 6.500 0 0 0 13 0M12 17.500V21',
  Browser: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M3 12h18M12 3c4 5 4 13 0 18M12 3c-4 5-4 13 0 18',
  Privacy: 'M12 3l8 3v6c0 5-3.500 8-8 9c-4.500-1-8-4-8-9V6zM9 12l2 2 4-4',
  Themes: 'M12 3a9 9 0 1 0 0 18a9 9 0 1 0 0-18M12 3v18M12 8h7.500M12 12h9M12 16h7.500',
  Store: 'M5 8h14l1 11a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2zM9 8V7a3 3 0 0 1 6 0v1',
  Maps: 'M12 21c-4-5-7-8-7-11.500a7 7 0 0 1 14 0C19 13 16 16 12 21zM12 7.500a2 2 0 1 0 0 4a2 2 0 1 0 0-4',
  Notes: 'M7 3h8l4 4v12a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2zM9 11h6M9 15h6',
  Weather: 'M8 18a4 4 0 0 1 0-8a5 5 0 0 1 9.700 1A3.500 3.500 0 0 1 17 18z',
  Mail: 'M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2zM3.500 7.500L12 13l8.500-5.500'
};
const grid = (on, n, cols, p) => Array.from({ length: n }, (_, i) => ({ x: (i % cols + .5) * p, y: 100 - (Math.ceil(n / cols) - Math.floor(i / cols) - .5) * p, r: p * .36, c: i < on ? '#F5F5F5' : '#3D3D3D' }));
const BAT = grid(28, 50, 10, 13.3), YEAR = grid(357, 365, 23, 5.78);
class Component extends DCLogic {
  state = { theme: 0, custom: false, shape: 0 };
  back() { if (!this.state.custom) return false; this.setState({ custom: false }); return true; }
  renderVals() {
    const s = this.state, pick = (names, now, set) => names.map((n, i) => ({ n, on: i === now, bg: i === now ? '#F5F5F5' : '#171717', fg: i === now ? '#111111' : '#F5F5F5', p: () => set(i) }));
    return {
      home: !s.custom, custom: s.custom, bat: BAT, year: YEAR,
      fav: ['Phone', 'Messages', 'Browser', 'Camera', 'Gallery', 'Privacy', 'Calendar', 'Settings'].map((n) => ({ n, d: SM[n] })),
      find: () => phone.go('Drawer'), edit: () => this.setState({ custom: true }), done: () => this.back(),
      sw: ['Ink', 'Paper', 'Graphite', 'Blueprint', 'Phosphor', 'Amber'].map((n, i) => { const t = phone.themes[i], on = i === s.theme; return { n, on, bg: t[0].toLowerCase() + 'ff', fg: t[2].toLowerCase() + 'ff', w: on ? 3 : 1, b: on ? '#F5F5F5' : '#3D3D3D', p: () => this.setState({ theme: i }) }; }),
      shapes: pick(['Circle', 'Soft', 'Square'], s.shape, (i) => { this.setState({ shape: i }); phone.toast('Asli phone par sab icons ka aakaar badal jayega.'); })
    };
  }
}
return Component; } };

/* ---------- OsmiumPrivacy ---------- */
SCREENS.OsmiumPrivacy = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 40px 20px 0; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5; overflow-y: auto; scrollbar-width: none">
<sc-if value="{{home}}"><div>
<svg role="img" aria-label="Privacy" width="246" height="42" viewBox="0 0 246 42" style="display: block"><sc-for list="{{dots}}" as="q"><circle cx="{{q.x}}" cy="{{q.y}}" r="2.4" fill="{{q.c}}"></circle></sc-for></svg>
<div style="padding: 28px 4px 10px; font-size: 14px; color: #A3A3A3">Protection</div>
<sc-for list="{{prot}}" as="r"><button onClick="{{r.p}}" style="width: 100%; min-height: 64px; box-sizing: border-box; margin: 0 0 6px; padding: 12px 18px; border: 0; border-radius: 18px; background: #171717; color: #F5F5F5; display: flex; align-items: center; gap: 14px; text-align: left"><span style="flex: 1; display: flex; flex-direction: column"><span style="font-size: 17px">{{r.t}}</span><span style="font-size: 13px; color: #A3A3A3">{{r.s}}</span></span><span style="font-size: 16px; font-weight: 500; color: {{r.c}}">{{r.e}}</span></button></sc-for>
<div style="padding: 22px 4px 10px; font-size: 14px; color: #A3A3A3">Who has access</div>
<sc-for list="{{groups}}" as="r"><button onClick="{{r.p}}" style="width: 100%; min-height: 64px; box-sizing: border-box; margin: 0 0 6px; padding: 12px 18px; border: 0; border-radius: 18px; background: #171717; color: #F5F5F5; display: flex; align-items: center; gap: 14px; text-align: left"><span style="flex: 1; display: flex; flex-direction: column"><span style="font-size: 17px">{{r.t}}</span><span style="font-size: 13px; color: #A3A3A3">{{r.s}}</span></span><span style="font-size: 16px; font-weight: 500; color: {{r.c}}">{{r.e}}</span></button></sc-for>
<div style="padding: 16px 4px 44px; font-size: 13px; color: #A3A3A3">This app has no internet permission. What it finds stays on this phone.</div>
</div></sc-if>
<sc-if value="{{inside}}"><div style="padding-bottom: 44px">
<button onClick="{{back}}" style="height: 48px; padding: 0; border: 0; background: transparent; color: #A3A3A3; font-size: 15px">‹&nbsp; Privacy</button>
<h1 style="margin: 0; font-size: 30px; line-height: 38px; font-weight: 500">{{title}}</h1><div style="font-size: 15px; color: #A3A3A3">{{why}}</div>
<sc-for list="{{lists}}" as="l"><div><div style="padding: 26px 4px 10px; font-size: 14px; color: #A3A3A3">{{l.h}}</div>
<sc-for list="{{l.a}}" as="r"><button onClick="{{r.p}}" style="width: 100%; min-height: 64px; box-sizing: border-box; margin: 0 0 6px; padding: 12px 18px; border: 0; border-radius: 18px; background: #171717; color: #F5F5F5; display: flex; align-items: center; gap: 14px; text-align: left"><span style="width: 36px; height: 36px; flex-shrink: 0; border-radius: 50%; background: #F5F5F5; color: #111111; display: flex; align-items: center; justify-content: center; font-weight: 600">{{r.i}}</span><span style="display: flex; flex-direction: column"><span style="font-size: 17px">{{r.t}}</span><span style="font-size: 13px; color: #A3A3A3">{{r.s}}</span></span></button></sc-for></div></sc-for>
</div></sc-if>
</div>`, make() {
const L = { P: '11110100011000111110100001000010000', R: '11110100011000111110101001001010001', I: '11111001000010000100001000010011111', V: '10001100011000110001100010101000100', A: '01110100011000111111100011000110001', C: '01110100011000010000100001000101110', Y: '10001100010101000100001000010000100' };
const DOTS = [...'PRIVACY'].flatMap((ch, n) => [...L[ch]].map((b, i) => ({ x: (n * 6 + i % 5 + .5) * 6, y: (Math.floor(i / 5) + .5) * 6, c: b === '1' ? '#F5F5F5' : '#1F1F1F' })));
// [name, why, your apps, system apps]
const DATA = [
  ['Camera', 'Can take photos and video', ['Chat app', 'Payments app'], ['Camera']],
  ['Microphone', 'Can record sound', ['Chat app'], ['Camera', 'Phone', 'Recorder']],
  ['Location', 'Can see where you are', ['Maps:Allowed all the time', 'Weather'], ['Camera']],
  ['SMS', 'Can read messages, OTPs included', ['Payments app'], ['Messages', 'Phone']],
  ['Contacts', 'Can read your contact list', ['Chat app'], ['Contacts', 'Messages', 'Phone']],
  ['Call history', 'Can see who you called', [], ['Phone']],
  ['Screen reading', 'Accessibility access: can read and press anything on screen', [], []],
  ['Notification reading', 'Can read every notification', [], ['Launcher']],
  ['Known trackers', 'Analytics, ad and hidden helper apps found on this phone', [], []]
];
class Component extends DCLogic {
  state = { open: -1, dns: true, hide: true, lock: false };
  back() { if (this.state.open < 0) return false; this.setState({ open: -1 }); return true; }
  renderVals() {
    const s = this.state, g = DATA[s.open], set = (k) => () => this.setState({ [k]: !s[k] }), oo = (v) => (v ? 'On' : 'Off'), cc = (v) => (v ? '#F5F5F5' : '#A3A3A3');
    const app = (x) => { const [t, n] = x.split(':'); return { t, s: n || '', i: t[0], p: () => phone.toast('Asli phone par ' + t + ' ki settings khulegi. Wahin se access band hoga.') }; };
    return {
      home: !g, inside: !!g, dots: DOTS, back: () => this.back(),
      prot: [
        { t: 'Block trackers and ads', s: s.dns ? 'On, through dns.adguard-dns.com' : 'Off', e: oo(s.dns), c: cc(s.dns), p: set('dns') },
        { t: 'Hide lock screen messages', s: s.hide ? 'Message text stays hidden until you unlock' : 'Message text can show on the lock screen', e: oo(s.hide), c: cc(s.hide), p: set('hide') },
        { t: 'Lockdown', s: s.lock ? 'Locks now. Only your PIN opens it, not fingerprint' : 'Tap to allow this, then use it here or from quick settings', e: s.lock ? 'Lock' : 'Set up', c: '#F5F5F5', p: () => { if (s.lock) phone.go('Pin'); else { this.setState({ lock: true }); phone.toast('Lockdown taiyaar. Ab Lock dabao.'); } } }
      ],
      groups: DATA.map(([t, , a, b], i) => { const n = a.length + b.length; return { t, s: n ? a.length + ' of your apps, ' + b.length + ' system' : 'None', e: String(n), c: cc(n), p: () => { if (n) this.setState({ open: i }); } }; }),
      title: g ? g[0] : '', why: g ? g[1] : '',
      lists: g ? [['Your apps', g[2]], ['System apps', g[3]]].filter((x) => x[1].length).map(([h, a]) => ({ h, a: a.map(app) })) : []
    };
  }
}
return Component; } };

/* ---------- Pin ---------- */
SCREENS.Pin = { html: `<div style="width: 390px; height: 867px; box-sizing: border-box; padding: 110px 40px 60px; display: flex; flex-direction: column; justify-content: space-between; align-items: center; font-family: Geist, system-ui, sans-serif; background: #000000; color: #F5F5F5">
<div style="display: flex; flex-direction: column; align-items: center; gap: 10px; text-align: center"><h1 style="margin: 0; font-family: Doto, monospace; font-weight: 900; font-size: 52px; line-height: 54px">Lockdown</h1><span style="font-size: 16px; color: #A3A3A3">Fingerprint is off. Enter your PIN</span></div>
<div style="display: flex; gap: 18px"><sc-for list="{{d}}" as="k"><span style="width: 16px; height: 16px; border-radius: 50%; background: {{k.c}}"></span></sc-for></div>
<div style="display: grid; grid-template-columns: repeat(3, 84px); gap: 14px 22px"><sc-for list="{{n}}" as="k"><button onClick="{{k.p}}" aria-label="{{k.a}}" style="height: 84px; border: 0; border-radius: 50%; background: {{k.b}}; color: #F5F5F5; font-size: 28px">{{k.t}}</button></sc-for></div>
</div>`, make() {
class Component extends DCLogic {
  state = { n: 0 };
  renderVals() {
    const n = this.state.n;
    return {
      d: [0, 1, 2, 3].map((i) => ({ c: i < n ? '#F5F5F5' : '#3D3D3D' })),
      n: [1, 2, 3, 4, 5, 6, 7, 8, 9, '', 0, '⌫'].map((t) => ({ t, a: t === '⌫' ? 'Delete' : String(t), b: t === '' || t === '⌫' ? 'transparent' : '#171717', p: () => {
        if (t === '') return;
        if (t === '⌫') return this.setState({ n: Math.max(0, n - 1) });
        this.setState({ n: n + 1 });
        if (n + 1 >= 4) setTimeout(() => { this.state.n = 0; phone.go('Main'); }, 180);
      } }))
    };
  }
}
return Component; } };
