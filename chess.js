/* GZ Arena — الشطرنج
   محرك كامل (كل القواعد) + بوت بـ3 مستويات (Web Worker) + لعب فردي + غرف أونلاين بجولات ومتفرجين.
   بيتحمّل من index.html بـ import('/chess.js') وبيتوصّل بالموقع من خلال install(ctx). */

/* ============================== المحرك ============================== */
/* لازم الدالة دي تفضل مكتفية بنفسها (من غير أي متغيرات برّاها) — لأننا بنشغّلها جوه Web Worker من نص الدالة نفسه */
export function ChessEngine() {
  const FILES = 'abcdefgh';
  const sqName = i => FILES[i & 7] + (8 - (i >> 3));
  const sqIdx = s => (8 - (+s[1])) * 8 + FILES.indexOf(s[0]);
  const isW = p => p === p.toUpperCase();
  const START = 'rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1';

  const KNT = [], KGT = [], RAY = [];
  const DIRS = [[-1, 0], [1, 0], [0, 1], [0, -1], [-1, 1], [-1, -1], [1, 1], [1, -1]];
  for (let s = 0; s < 64; s++) {
    const r = s >> 3, c = s & 7;
    KNT[s] = []; KGT[s] = []; RAY[s] = [];
    for (const [dr, dc] of [[-2, -1], [-2, 1], [-1, -2], [-1, 2], [1, -2], [1, 2], [2, -1], [2, 1]]) {
      const rr = r + dr, cc = c + dc;
      if (rr >= 0 && rr < 8 && cc >= 0 && cc < 8) KNT[s].push(rr * 8 + cc);
    }
    for (const [dr, dc] of DIRS) {
      const rr = r + dr, cc = c + dc;
      if (rr >= 0 && rr < 8 && cc >= 0 && cc < 8) KGT[s].push(rr * 8 + cc);
      const ray = []; let r2 = r + dr, c2 = c + dc;
      while (r2 >= 0 && r2 < 8 && c2 >= 0 && c2 < 8) { ray.push(r2 * 8 + c2); r2 += dr; c2 += dc; }
      RAY[s].push(ray);
    }
  }

  function parse(fen) {
    const [bd, t, c, ep, hm, fm] = fen.split(' ');
    const b = [];
    for (const ch of bd) {
      if (ch === '/') continue;
      if (ch >= '1' && ch <= '8') { for (let i = 0; i < +ch; i++) b.push(''); } else b.push(ch);
    }
    return { b, t, c: c === '-' ? '' : c, ep: ep === '-' ? -1 : sqIdx(ep), hm: +hm || 0, fm: +fm || 1 };
  }

  function key(pos) {
    let s = '', e = 0;
    for (let i = 0; i < 64; i++) {
      const p = pos.b[i];
      if (p) { if (e) { s += e; e = 0; } s += p; } else e++;
      if ((i & 7) === 7) { if (e) { s += e; e = 0; } if (i < 63) s += '/'; }
    }
    return s + ' ' + pos.t + ' ' + (pos.c || '-') + ' ' + (pos.ep < 0 ? '-' : sqName(pos.ep));
  }

  function att(b, sq, w) { /* المربع sq متهدّد من قطع اللون w؟ */
    const r = sq >> 3, c = sq & 7;
    const pr = w ? r + 1 : r - 1;
    if (pr >= 0 && pr < 8) {
      const pp = w ? 'P' : 'p';
      if (c > 0 && b[pr * 8 + c - 1] === pp) return true;
      if (c < 7 && b[pr * 8 + c + 1] === pp) return true;
    }
    const kn = w ? 'N' : 'n', kg = w ? 'K' : 'k';
    for (const t of KNT[sq]) if (b[t] === kn) return true;
    for (const t of KGT[sq]) if (b[t] === kg) return true;
    for (let d = 0; d < 8; d++) {
      for (const t of RAY[sq][d]) {
        const p = b[t];
        if (p) {
          if (isW(p) === w) { const q = p.toLowerCase(); if (q === 'q' || (d < 4 ? q === 'r' : q === 'b')) return true; }
          break;
        }
      }
    }
    return false;
  }

  function kingSq(b, w) { const k = w ? 'K' : 'k'; for (let i = 0; i < 64; i++) if (b[i] === k) return i; return -1; }
  function inCheck(pos) { const w = pos.t === 'w'; return att(pos.b, kingSq(pos.b, w), !w); }

  /* fl: 1=en passant  2=تبييت قصير  3=تبييت طويل  4=دفعة بيدق مزدوجة */
  function gen(pos, caps) {
    const b = pos.b, w = pos.t === 'w', out = [];
    for (let s = 0; s < 64; s++) {
      const p = b[s];
      if (!p || isW(p) !== w) continue;
      const q = p.toLowerCase(), r = s >> 3, c = s & 7;
      if (q === 'p') {
        const dr = w ? -1 : 1, promoFrom = w ? 1 : 6, startRow = w ? 6 : 1, o = s + dr * 8;
        const push = (t, fl) => {
          if (r === promoFrom) { if (caps) out.push({ f: s, t, pr: 'q', fl }); else for (const x of 'qrbn') out.push({ f: s, t, pr: x, fl }); }
          else out.push({ f: s, t, fl });
        };
        if (b[o] === '') {
          if (r === promoFrom || !caps) push(o, 0);
          if (!caps && r === startRow && b[o + dr * 8] === '') out.push({ f: s, t: o + dr * 8, fl: 4 });
        }
        for (const dc of [-1, 1]) {
          const nc = c + dc; if (nc < 0 || nc > 7) continue;
          const t = o + dc, tp = b[t];
          if (tp && isW(tp) !== w) push(t, 0);
          else if (!tp && t === pos.ep) out.push({ f: s, t, fl: 1 });
        }
      } else if (q === 'n') {
        for (const t of KNT[s]) { const tp = b[t]; if (!tp) { if (!caps) out.push({ f: s, t, fl: 0 }); } else if (isW(tp) !== w) out.push({ f: s, t, fl: 0 }); }
      } else if (q === 'k') {
        for (const t of KGT[s]) { const tp = b[t]; if (!tp) { if (!caps) out.push({ f: s, t, fl: 0 }); } else if (isW(tp) !== w) out.push({ f: s, t, fl: 0 }); }
        if (!caps && s === (w ? 60 : 4)) {
          const rk = w ? 'R' : 'r';
          if (pos.c.includes(w ? 'K' : 'k') && !b[s + 1] && !b[s + 2] && b[s + 3] === rk && !att(b, s, !w) && !att(b, s + 1, !w) && !att(b, s + 2, !w)) out.push({ f: s, t: s + 2, fl: 2 });
          if (pos.c.includes(w ? 'Q' : 'q') && !b[s - 1] && !b[s - 2] && !b[s - 3] && b[s - 4] === rk && !att(b, s, !w) && !att(b, s - 1, !w) && !att(b, s - 2, !w)) out.push({ f: s, t: s - 2, fl: 3 });
        }
      } else {
        const d0 = q === 'b' ? 4 : 0, d1 = q === 'r' ? 4 : 8;
        for (let d = d0; d < d1; d++) {
          for (const t of RAY[s][d]) {
            const tp = b[t];
            if (!tp) { if (!caps) out.push({ f: s, t, fl: 0 }); continue; }
            if (isW(tp) !== w) out.push({ f: s, t, fl: 0 });
            break;
          }
        }
      }
    }
    return out;
  }

  function make(pos, m) {
    const b = pos.b.slice(), p = b[m.f], w = pos.t === 'w';
    let c = pos.c, ep = -1, cap = b[m.t] !== '';
    b[m.f] = '';
    b[m.t] = m.pr ? (w ? m.pr.toUpperCase() : m.pr) : p;
    if (m.fl === 1) { b[m.t + (w ? 8 : -8)] = ''; cap = true; }
    else if (m.fl === 2) { b[m.t - 1] = b[m.t + 1]; b[m.t + 1] = ''; }
    else if (m.fl === 3) { b[m.t + 1] = b[m.t - 2]; b[m.t - 2] = ''; }
    else if (m.fl === 4) ep = (m.f + m.t) >> 1;
    const q = p.toLowerCase();
    if (q === 'k') c = c.replace(w ? /[KQ]/g : /[kq]/g, '');
    for (const s of [m.f, m.t]) {
      if (s === 63) c = c.replace('K', ''); else if (s === 56) c = c.replace('Q', '');
      else if (s === 7) c = c.replace('k', ''); else if (s === 0) c = c.replace('q', '');
    }
    return { b, t: w ? 'b' : 'w', c, ep, hm: (q === 'p' || cap) ? 0 : pos.hm + 1, fm: pos.fm + (w ? 0 : 1) };
  }

  function legal(pos) {
    const w = pos.t === 'w', ks = kingSq(pos.b, w), out = [];
    for (const m of gen(pos)) {
      const n = make(pos, m);
      const k = pos.b[m.f].toLowerCase() === 'k' ? m.t : ks;
      if (!att(n.b, k, !w)) out.push(m);
    }
    return out;
  }

  function insuf(b) {
    const ps = [];
    for (let i = 0; i < 64; i++) { const p = b[i]; if (p && p.toLowerCase() !== 'k') ps.push([p.toLowerCase(), i]); }
    if (!ps.length) return true;
    if (ps.length === 1) return ps[0][0] === 'n' || ps[0][0] === 'b';
    if (ps.every(x => x[0] === 'b')) { const col = x => ((x[1] >> 3) + (x[1] & 7)) & 1; return ps.every(x => col(x) === col(ps[0])); }
    return false;
  }

  function status(pos, keys, lm) {
    lm = lm || legal(pos);
    const chk = inCheck(pos);
    if (!lm.length) return chk ? { over: true, res: pos.t === 'w' ? 'b' : 'w', why: 'checkmate', check: true } : { over: true, res: 'd', why: 'stalemate', check: false };
    if (insuf(pos.b)) return { over: true, res: 'd', why: 'insufficient', check: chk };
    if (pos.hm >= 100) return { over: true, res: 'd', why: 'fifty', check: chk };
    const k = keys[keys.length - 1]; let n = 0;
    for (const x of keys) if (x === k) n++;
    if (n >= 3) return { over: true, res: 'd', why: 'repetition', check: chk };
    return { over: false, check: chk };
  }

  const uci = m => sqName(m.f) + sqName(m.t) + (m.pr || '');
  function fromUci(pos, str, lm) {
    lm = lm || legal(pos);
    const f = sqIdx(str.slice(0, 2)), t = sqIdx(str.slice(2, 4)), pr = str[4] || '';
    return lm.find(m => m.f === f && m.t === t && (m.pr || '') === pr) || null;
  }

  function sanOf(pos, m, lm) {
    const p = pos.b[m.f], q = p.toLowerCase();
    if (m.fl === 2) return 'O-O';
    if (m.fl === 3) return 'O-O-O';
    const cap = pos.b[m.t] !== '' || m.fl === 1;
    if (q === 'p') return (cap ? FILES[m.f & 7] + 'x' : '') + sqName(m.t) + (m.pr ? '=' + m.pr.toUpperCase() : '');
    let s = q.toUpperCase();
    const amb = lm.filter(o => o !== m && pos.b[o.f] === p && o.t === m.t);
    if (amb.length) {
      if (!amb.some(o => (o.f & 7) === (m.f & 7))) s += FILES[m.f & 7];
      else if (!amb.some(o => (o.f >> 3) === (m.f >> 3))) s += (8 - (m.f >> 3));
      else s += sqName(m.f);
    }
    return s + (cap ? 'x' : '') + sqName(m.t);
  }

  function init() {
    const pos = parse(START), keys = [key(pos)], lm = legal(pos);
    return { pos, keys, lm, st: status(pos, keys, lm), sans: [], moves: [], last: null, cap: false };
  }
  function step(prev, u) {
    const m = fromUci(prev.pos, u, prev.lm);
    if (!m) return null;
    const np = make(prev.pos, m), keys = prev.keys.concat(key(np)), lm = legal(np), st = status(np, keys, lm);
    let san = sanOf(prev.pos, m, prev.lm);
    if (st.check) san += st.why === 'checkmate' ? '#' : '+';
    return { pos: np, keys, lm, st, sans: prev.sans.concat(san), moves: prev.moves.concat(u), last: { f: m.f, t: m.t }, cap: prev.pos.b[m.t] !== '' || m.fl === 1 };
  }
  const RC = new Map();
  function replay(mv) {
    mv = mv || '';
    let r = RC.get(mv);
    if (r) return r;
    if (RC.size > 1500) RC.clear();
    if (!mv) r = init();
    else {
      const i = mv.lastIndexOf(' ');
      const prev = replay(i < 0 ? '' : mv.slice(0, i)), u = i < 0 ? mv : mv.slice(i + 1);
      r = step(prev, u) || Object.assign({}, prev, { bad: true });
    }
    RC.set(mv, r);
    return r;
  }

  /* ---------------- البوت ---------------- */
  const VAL = { p: 100, n: 320, b: 330, r: 500, q: 900, k: 0 };
  const PST = {
    p: [0, 0, 0, 0, 0, 0, 0, 0, 50, 50, 50, 50, 50, 50, 50, 50, 10, 10, 20, 30, 30, 20, 10, 10, 5, 5, 10, 25, 25, 10, 5, 5, 0, 0, 0, 20, 20, 0, 0, 0, 5, -5, -10, 0, 0, -10, -5, 5, 5, 10, 10, -20, -20, 10, 10, 5, 0, 0, 0, 0, 0, 0, 0, 0],
    n: [-50, -40, -30, -30, -30, -30, -40, -50, -40, -20, 0, 0, 0, 0, -20, -40, -30, 0, 10, 15, 15, 10, 0, -30, -30, 5, 15, 20, 20, 15, 5, -30, -30, 0, 15, 20, 20, 15, 0, -30, -30, 5, 10, 15, 15, 10, 5, -30, -40, -20, 0, 5, 5, 0, -20, -40, -50, -40, -30, -30, -30, -30, -40, -50],
    b: [-20, -10, -10, -10, -10, -10, -10, -20, -10, 0, 0, 0, 0, 0, 0, -10, -10, 0, 5, 10, 10, 5, 0, -10, -10, 5, 5, 10, 10, 5, 5, -10, -10, 0, 10, 10, 10, 10, 0, -10, -10, 10, 10, 10, 10, 10, 10, -10, -10, 5, 0, 0, 0, 0, 5, -10, -20, -10, -10, -10, -10, -10, -10, -20],
    r: [0, 0, 0, 0, 0, 0, 0, 0, 5, 10, 10, 10, 10, 10, 10, 5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, -5, 0, 0, 0, 0, 0, 0, -5, 0, 0, 0, 5, 5, 0, 0, 0],
    q: [-20, -10, -10, -5, -5, -10, -10, -20, -10, 0, 0, 0, 0, 0, 0, -10, -10, 0, 5, 5, 5, 5, 0, -10, -5, 0, 5, 5, 5, 5, 0, -5, 0, 0, 5, 5, 5, 5, 0, -5, -10, 5, 5, 5, 5, 5, 0, -10, -10, 0, 5, 0, 0, 0, 0, -10, -20, -10, -10, -5, -5, -10, -10, -20],
    k: [-30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30, -30, -40, -40, -50, -50, -40, -40, -30, -20, -30, -30, -40, -40, -30, -30, -20, -10, -20, -20, -20, -20, -20, -20, -10, 20, 20, 0, 0, 0, 0, 20, 20, 20, 30, 10, 0, 0, 10, 30, 20],
    e: [-50, -40, -30, -20, -20, -30, -40, -50, -30, -20, -10, 0, 0, -10, -20, -30, -30, -10, 20, 30, 30, 20, -10, -30, -30, -10, 30, 40, 40, 30, -10, -30, -30, -10, 30, 40, 40, 30, -10, -30, -30, -10, 20, 30, 30, 20, -10, -30, -30, -30, 0, 0, 0, 0, -30, -30, -50, -30, -30, -30, -30, -30, -30, -50]
  };
  function evalPos(pos) {
    const b = pos.b; let mat = 0, sc = 0;
    for (let i = 0; i < 64; i++) { const p = b[i]; if (p) { const q = p.toLowerCase(); if (q !== 'p' && q !== 'k') mat += VAL[q]; } }
    const end = mat < 2400;
    for (let i = 0; i < 64; i++) {
      const p = b[i]; if (!p) continue;
      const q = p.toLowerCase(), w = isW(p), t = q === 'k' ? (end ? PST.e : PST.k) : PST[q];
      const v = VAL[q] + t[w ? i : i ^ 56];
      sc += w ? v : -v;
    }
    return pos.t === 'w' ? sc : -sc;
  }
  const OV = { p: 1, n: 3, b: 3, r: 5, q: 9, k: 10 };
  function order(pos, ms) {
    const b = pos.b;
    for (const m of ms) {
      const v = b[m.t];
      m.o = (v ? 100 + 10 * OV[v.toLowerCase()] - OV[b[m.f].toLowerCase()] : (m.fl === 1 ? 105 : 0)) + (m.pr === 'q' ? 90 : 0);
    }
    ms.sort((x, y) => y.o - x.o);
  }
  const MATE = 100000, INF = 1e9;
  let nodes = 0, tEnd = 0;
  const tick = () => { if ((++nodes & 2047) === 0 && performance.now() > tEnd) throw 1; };
  function qs(pos, a, b, d) {
    tick();
    const sp = evalPos(pos);
    if (sp >= b) return b;
    if (sp > a) a = sp;
    if (d <= 0) return a;
    const w = pos.t === 'w', ms = gen(pos, true);
    order(pos, ms);
    for (const m of ms) {
      const n = make(pos, m);
      if (att(n.b, kingSq(n.b, w), !w)) continue;
      const s = -qs(n, -b, -a, d - 1);
      if (s >= b) return b;
      if (s > a) a = s;
    }
    return a;
  }
  function ab(pos, d, a, b, ply) {
    tick();
    if (pos.hm >= 100) return 0;
    if (d <= 0) { if (!inCheck(pos)) return qs(pos, a, b, 4); d = 1; }
    const ms = legal(pos);
    if (!ms.length) return inCheck(pos) ? -MATE + ply : 0;
    order(pos, ms);
    let best = -INF;
    for (const m of ms) {
      const s = -ab(make(pos, m), d - 1, -b, -a, ply + 1);
      if (s > best) { best = s; if (s > a) a = s; }
      if (a >= b) break;
    }
    return best;
  }
  function best(pos, level) {
    const ms = legal(pos);
    if (!ms.length) return null;
    if (ms.length === 1) return uci(ms[0]);
    level = (level | 0) || 2;
    nodes = 0;
    if (level <= 2) {
      if (level === 1 && Math.random() < 0.2) return uci(ms[Math.random() * ms.length | 0]);
      tEnd = performance.now() + 2000;
      const d = level === 1 ? 1 : 2, jit = level === 1 ? 80 : 12;
      try {
        const sc = ms.map(m => [m, -ab(make(pos, m), d - 1, -INF, INF, 1) + (Math.random() - 0.5) * 2 * jit]);
        sc.sort((x, y) => y[1] - x[1]);
        return uci(sc[0][0]);
      } catch (e) { return uci(ms[Math.random() * ms.length | 0]); }
    }
    tEnd = performance.now() + 2000;
    let ord = ms.slice().sort(() => Math.random() - 0.5);
    order(pos, ord);
    let res = ord[0];
    for (let d = 1; d <= 7; d++) {
      try {
        let bm = null, bs = -INF, a = -INF; const sc = [];
        for (const m of ord) {
          const s = -ab(make(pos, m), d - 1, -INF, -a, 1);
          sc.push([m, s]);
          if (s > bs) { bs = s; bm = m; a = s; }
        }
        sc.sort((x, y) => y[1] - x[1]);
        ord = sc.map(x => x[0]); res = bm;
        if (bs > MATE - 100) break;
      } catch (e) { break; }
    }
    return uci(res);
  }
  function perft(pos, d) {
    if (d === 0) return 1;
    let n = 0;
    for (const m of legal(pos)) n += d === 1 ? 1 : perft(make(pos, m), d - 1);
    return n;
  }

  return { START, parse, key, gen, legal, make, status, inCheck, uci, fromUci, init, step, replay, best, perft, sqName, sqIdx };
}

/* ============================== الواجهة ============================== */
const E = ChessEngine();
let C = null;               /* ctx من index.html */
let CHK = null, CHP = null;  /* معالج الضغط على مربع / اختيار الترقية للشاشة الشغالة */
let CHC = null;              /* إعدادات اللعب الفردي */
const CHSET = { level: 2, color: 'w' };

const PCH = { k: '♚', q: '♛', r: '♜', b: '♝', n: '♞', p: '♟' };
const LVL = { 1: 'سهل', 2: 'متوسط', 3: 'صعب' };
const WHY = { checkmate: 'كش مات', stalemate: 'خنق الملك (Stalemate)', insufficient: 'مادة غير كافية', fifty: 'قاعدة الـ50 نقلة', repetition: 'تكرار الوضع 3 مرات', agree: 'اتفاق على التعادل', resign: 'استسلام', timeout: 'انتهى الوقت', abandon: 'الخصم انسحب' };
const sleep = ms => new Promise(r => setTimeout(r, ms));

const TUT = `<ul class="xtut">
<li><b>🎯 الهدف:</b> تعمل «كش مات» للملك التاني — يعني الملك متهدّد ومفيش أي حركة تنقذه.</li>
<li><b>👆 إزاي تلعب:</b> دوس على قطعتك فتظهرلك الحركات المسموحة (نقطة خضرا للحركة وحلقة للأكل)، وبعدين دوس على المربع اللي عايز تروحله.</li>
<li><b>✨ حركات خاصة:</b> <b>التبييت</b> (حرّك الملك مربعين ناحية الطابية)، و<b>أكل البيدق بالمرور</b>، و<b>ترقية البيدق</b> لما يوصل آخر اللوحة (هتختار وزير أو طابية أو فيل أو حصان).</li>
<li><b>🤝 التعادل:</b> خنق الملك، تكرار نفس الوضع 3 مرات، 50 نقلة من غير أكل أو تحريك بيدق، مادة غير كافية للكش مات، أو اتفاق اللاعبين.</li>
<li><b>🏆 النقاط (في الغرف):</b> فوز = 3 نقاط • تعادل = نقطة. والجلسة بتكمّل جولات لحد ما الهوست ينهيها.</li>
<li><b>👥 الغرفة:</b> اللاعبين بيتقسّموا أزواج عشوائي. لو العدد فردي واحد بيتفرج الجولة دي وبيلعب ضد الكسبان بعدها. واللي يدخل والجولة شغّالة بيتفرج لحد ما تخلص.</li>
<li><b>⏱ الوقت:</b> لو الهوست فعّل ساعة، اللي وقته يخلص بيخسر. تقدر تستسلم أو تعرض تعادل في أي وقت.</li>
</ul>`;

const CSS = `
.xbd{display:grid;grid-template-columns:repeat(8,1fr);direction:ltr;width:min(100%,500px);aspect-ratio:1;margin:8px auto;border-radius:14px;overflow:hidden;border:3px solid #3b2a8f;box-shadow:0 0 40px #8b3dff55;user-select:none;-webkit-user-select:none}
.xbd.mini{width:min(100%,220px);border-width:2px;border-radius:10px;margin:6px auto}
.xsq{position:relative;display:grid;place-items:center;border:0;padding:0;margin:0;aspect-ratio:1;font-size:clamp(24px,9vw,52px);line-height:1;background:var(--sq);overflow:hidden;color:inherit;font-family:inherit}
.xbd.mini .xsq{font-size:22px}
button.xsq{cursor:pointer}
.xsq.l{--sq:#c9d2ff}.xsq.d{--sq:#5568d6}
.xsq.lm{box-shadow:inset 0 0 0 100px #ffd24d66}
.xsq.sel{box-shadow:inset 0 0 0 100px #ffb400aa}
.xsq.chk{background:radial-gradient(circle,#ff4d6d 0,#ff4d6d88 50%,transparent 78%),var(--sq)}
.xsq.tg:after{content:"";position:absolute;width:30%;height:30%;border-radius:50%;background:#16a36bcc;pointer-events:none}
.xsq.cap:after{content:"";position:absolute;inset:5%;border-radius:50%;border:4px solid #16a36bcc;pointer-events:none}
.xpc{pointer-events:none;font-style:normal;font-family:"Segoe UI Symbol","Noto Sans Symbols 2","Apple Symbols","DejaVu Sans",serif;display:block;line-height:1}
.xpc.pw{color:#fff;text-shadow:-1px -1px 0 #1b1f4f,1px -1px 0 #1b1f4f,-1px 1px 0 #1b1f4f,1px 1px 0 #1b1f4f,0 3px 4px #0006}
.xpc.pb{color:#12163f;text-shadow:0 1px 1px #ffffff66}
.xco{position:absolute;font:700 10px Cairo,sans-serif;pointer-events:none;line-height:1}
.xco.r{top:2px;left:3px}.xco.f{bottom:2px;right:3px}
.xsq.l .xco{color:#5568d6}.xsq.d .xco{color:#c9d2ff}
.xbx{position:relative}
.xpr{position:absolute;inset:0;z-index:3;display:flex;flex-direction:column;gap:10px;align-items:center;justify-content:center;background:#050820e6;border-radius:14px;margin:8px auto;width:min(100%,500px);left:0;right:0;font-weight:700}
.xpr div{display:flex;gap:10px}
.xpr button{width:64px;height:64px;border-radius:14px;border:2px solid var(--gold);background:#1a2260;cursor:pointer;font-size:40px;display:grid;place-items:center;padding:0}
.xbar{display:flex;align-items:center;gap:8px;width:min(100%,500px);margin:4px auto;padding:6px 10px;border-radius:14px;background:#0a0f2a;border:1px solid var(--line)}
.xbar.turn{border-color:var(--gold);box-shadow:0 0 14px #ffb40055}
.xbar b{font:700 14px Changa,Cairo;flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap;text-align:right}
.xav{width:30px;height:30px;display:grid;place-items:center;font-size:22px;flex:none}
.xav .aimg{width:30px;height:30px}
.xcap{display:inline-flex;align-items:center;font-size:16px;direction:ltr}
.xcap .xpc{display:inline-block;font-size:16px;margin-inline-end:-3px}
.xcap em{font:700 12px Changa;color:var(--gold);margin-inline-start:6px;font-style:normal}
.xck{font:800 16px Changa;direction:ltr;min-width:58px;text-align:center;padding:2px 8px;border-radius:10px;background:#1a2260}
.xck.low{background:var(--bad);color:#fff}
.xst{font:700 16px Changa,Cairo;margin:8px 0;min-height:26px}
.xmv{display:flex;flex-wrap:wrap;gap:2px 8px;justify-content:center;max-height:96px;overflow:auto;direction:ltr;font:600 13px 'Courier New',monospace;padding:6px;border-radius:12px;background:#0a0f2a;border:1px solid var(--line);margin-top:8px}
.xmv em{font-style:normal;color:var(--mut)}
.xtut{list-style:none;padding:0;margin:8px 0;text-align:start;line-height:1.9;font-size:14px}
.xtut li{margin:6px 0;padding:8px 12px;border-radius:12px;background:#0a0f2a;border:1px solid var(--line)}
.xdet{margin:10px 0;text-align:start}.xdet summary{cursor:pointer;font-weight:700;color:var(--gold)}
.xm{display:grid;grid-template-columns:1fr 1fr;gap:10px;margin:12px 0}
.xmc{display:flex;flex-direction:column;align-items:center;gap:6px;padding:16px 10px;border-radius:18px;border:1px solid var(--line);background:#0a0f2a;color:var(--text);cursor:pointer;font-family:inherit;text-align:center}
.xmc .ms{font-size:40px;color:var(--gold)}
.xmc b{font:800 18px Changa}.xmc small{color:var(--mut);font-size:12px;line-height:1.5}
.xmc:hover,.xmc.on{border-color:var(--gold);box-shadow:0 0 16px #ffb40055}
.xmc.on{background:#ffb4001a}
.xmr{display:grid;grid-template-columns:repeat(3,1fr);gap:8px;margin:8px 0}
.xmr .xmc{padding:10px 6px}.xmr .xmc b{font-size:15px}
.xtabs{display:flex;gap:6px;overflow-x:auto;padding:4px 0;justify-content:center;flex-wrap:wrap}
.xres{display:flex;align-items:center;gap:8px;justify-content:space-between;padding:8px 12px;border-radius:12px;background:#0a0f2a;margin:6px 0;font-size:14px;text-align:right}
@media(prefers-reduced-motion:reduce){.xpc{transition:none}}
`;

/* ---------- أدوات العرض ---------- */
const kingOf = (b, w) => b.indexOf(w ? 'K' : 'k');
const isWh = p => p === p.toUpperCase();

function boardHTML(o) { /* o: {st, flip, sel, tg, inter, mini} */
  const st = o.st, pos = st.pos, last = st.last;
  const chk = st.st && st.st.check ? kingOf(pos.b, pos.t === 'w') : -1;
  let h = '';
  for (let i = 0; i < 64; i++) {
    const s = o.flip ? 63 - i : i, r = s >> 3, c = s & 7, p = pos.b[s], dr = i >> 3, dc = i & 7;
    let cls = 'xsq ' + (((r + c) & 1) ? 'd' : 'l');
    if (last && (last.f === s || last.t === s)) cls += ' lm';
    if (o.sel === s) cls += ' sel';
    if (chk === s) cls += ' chk';
    if (o.tg && o.tg.has(s)) cls += p ? ' cap' : ' tg';
    const pc = p ? `<i class="xpc ${isWh(p) ? 'pw' : 'pb'}">${PCH[p.toLowerCase()]}︎</i>` : '';
    const co = o.mini ? '' : (dc === 0 ? `<span class="xco r">${8 - r}</span>` : '') + (dr === 7 ? `<span class="xco f">${'abcdefgh'[c]}</span>` : '');
    h += o.inter ? `<button class="${cls}" data-a="cxsq" data-v="${s}" aria-label="${E.sqName(s)}">${pc}${co}</button>` : `<div class="${cls}">${pc}${co}</div>`;
  }
  return `<div class="xbd${o.mini ? ' mini' : ''}">${h}</div>`;
}

function capInfo(pos) {
  const cnt = { w: { p: 0, n: 0, b: 0, r: 0, q: 0 }, b: { p: 0, n: 0, b: 0, r: 0, q: 0 } };
  for (const p of pos.b) { if (!p) continue; const q = p.toLowerCase(); if (q === 'k') continue; cnt[isWh(p) ? 'w' : 'b'][q]++; }
  const start = { p: 8, n: 2, b: 2, r: 2, q: 1 }, V = { p: 1, n: 3, b: 3, r: 5, q: 9 };
  const miss = col => { const o = []; for (const q of 'qrbnp') for (let i = 0; i < start[q] - cnt[col][q]; i++) o.push(q); return o; };
  const sc = col => { let s = 0; for (const q in cnt[col]) s += cnt[col][q] * V[q]; return s; };
  return { byW: miss('b'), byB: miss('w'), diff: sc('w') - sc('b') };
}
function strip(pos, by) { /* القطع اللي أكلها اللون by */
  const ci = capInfo(pos), list = by === 'w' ? ci.byW : ci.byB, d = by === 'w' ? ci.diff : -ci.diff;
  return list.map(q => `<i class="xpc ${by === 'w' ? 'pb' : 'pw'}">${PCH[q]}︎</i>`).join('') + (d > 0 ? `<em>+${d}</em>` : '');
}
const movesHTML = sans => sans.map((x, i) => i % 2 ? `<span>${C.esc(x)}</span>` : `<em>${i / 2 + 1}.</em><span>${C.esc(x)}</span>`).join('');
const promoHTML = (pos) => `<div class="xpr"><span>ترقية البيدق لـ:</span><div>${['q', 'r', 'b', 'n'].map(q => `<button data-a="cxpro" data-v="${q}"><i class="xpc ${pos.t === 'w' ? 'pw' : 'pb'}">${PCH[q]}︎</i></button>`).join('')}</div></div>`;
const fmtClock = ms => { const s = Math.max(0, Math.ceil(ms / 1000)); return Math.floor(s / 60) + ':' + String(s % 60).padStart(2, '0'); };

/* ---------- البوت: Web Worker (ولو مش متاح بيشتغل عادي) ---------- */
let WK = null, WID = 0; const WP = new Map();
function getWorker() {
  if (WK !== null) return WK || null;
  try {
    const src = `const E=(${ChessEngine.toString()})();onmessage=e=>{const d=e.data;let m=null;try{m=E.best(d.pos,d.level)}catch(x){}postMessage({id:d.id,m})}`;
    WK = new Worker(URL.createObjectURL(new Blob([src], { type: 'text/javascript' })));
    WK.onmessage = e => { const f = WP.get(e.data.id); if (f) { WP.delete(e.data.id); f(e.data.m); } };
    WK.onerror = () => { try { WK.terminate(); } catch { } WK = false; WP.forEach(f => f(undefined)); WP.clear(); };
  } catch { WK = false; }
  return WK || null;
}
function botMove(pos, level) {
  return new Promise(res => {
    const fb = () => setTimeout(() => { try { res(E.best(pos, level)); } catch { res(null); } }, 30);
    const w = getWorker();
    if (!w) return fb();
    const id = ++WID;
    WP.set(id, m => m === undefined ? fb() : res(m));
    w.postMessage({ id, pos, level });
  });
}

const resWords = (res, mine) => {
  const why = WHY[res.why] || '';
  if (mine) return res.r === 'd' ? '🤝 تعادل — ' + why : res.r === mine ? '🎉 كسبت! — ' + why : '😔 خسرت — ' + why;
  return res.r === 'd' ? '🤝 تعادل — ' + why : (res.r === 'w' ? '⚪ الأبيض كسب' : '⚫ الأسود كسب') + ' — ' + why;
};

/* ============================== اللعب الفردي ============================== */
function playSolo(el) {
  const cfg = CHC || { mode: 'bot', level: 2, color: 'w' }, bot = cfg.mode === 'bot';
  const mine = bot ? (cfg.color === 'r' ? (Math.random() < 0.5 ? 'w' : 'b') : cfg.color) : 'w';
  const S1 = { mv: '', sel: -1, tg: null, promo: null, busy: false, flip: bot && mine === 'b', res: null, id: Date.now(), dead: false, paid: false };
  C.listen(() => { S1.dead = true; CHK = null; CHP = null; });
  const st = () => E.replay(S1.mv);

  function draw() {
    const s = st(), pos = s.pos, res = S1.res, over = !!res;
    const topC = S1.flip ? 'w' : 'b', botC = S1.flip ? 'b' : 'w';
    const nameOf = c => bot ? (c === mine ? (C.S.profile?.name || 'أنا') : '🤖 البوت — ' + LVL[cfg.level]) : (c === 'w' ? 'اللاعب 1 (أبيض)' : 'اللاعب 2 (أسود)');
    const avOf = c => bot ? (c === mine ? C.AVH(C.S.profile?.avatar || '😎') : '🤖') : (c === 'w' ? '⚪' : '⚫');
    const bar = c => `<div class="xbar ${!over && pos.t === c ? 'turn' : ''}"><span class="xav">${avOf(c)}</span><b>${C.esc(nameOf(c))}</b><span class="xcap">${strip(pos, c)}</span></div>`;
    let msg;
    if (res) msg = resWords(res, bot ? mine : null);
    else if (S1.busy) msg = '🤖 البوت بيفكر…';
    else msg = (bot ? (pos.t === mine ? '🔥 دورك' : 'دور البوت') : (pos.t === 'w' ? 'دور الأبيض' : 'دور الأسود')) + (s.st.check ? ' — ⚠️ كش!' : '');
    const canInter = !over && !S1.busy && (!bot || pos.t === mine);
    el.innerHTML = `<div class="card center nocopy">
      <div class="row" style="justify-content:space-between"><button class="btn ghost sm" data-a="cxback">⬅ خروج</button><span class="chip">♟️ ${bot ? 'ضد البوت • ' + LVL[cfg.level] : 'مع صديق (نفس الجهاز)'}</span><span class="row"><button class="btn ghost sm" data-a="cxtut">📖</button><button class="btn ghost sm" data-a="cxflip">🔄 اقلب</button></span></div>
      ${bar(topC)}<div class="xbx">${boardHTML({ st: s, flip: S1.flip, sel: S1.sel, tg: S1.tg, inter: canInter })}${S1.promo ? promoHTML(pos) : ''}</div>${bar(botC)}
      <div class="xst ${res ? (bot ? (res.r === mine ? 'ok' : res.r === 'd' ? 'gold' : 'bad') : 'gold') : ''}">${msg}</div>
      <div class="row">${over ? '<button class="btn gold" data-a="cxnew">🆕 لعبة جديدة</button>' : ''}<button class="btn ghost sm" data-a="cxundo" ${over || S1.busy || !s.moves.length ? 'disabled' : ''}>↩ تراجع</button><button class="btn ghost sm" data-a="cxresign" ${over ? 'disabled' : ''}>🏳 استسلام</button><button class="btn ghost sm" data-a="cxsetup">⚙️ إعدادات</button></div>
      <div class="xmv" id="xmv">${movesHTML(s.sans) || '<span class="muted">لسه ماحدش لعب</span>'}</div></div>`;
    const mv = document.getElementById('xmv'); if (mv) mv.scrollTop = mv.scrollHeight;
  }

  function snd(s) { if (s.st.over) return; C.sfx(s.st.check ? 'ok' : s.cap ? 'pop' : 'flip'); }

  function finish(res) {
    S1.res = res;
    const plies = st().moves.length;
    if (bot) {
      const win = res.r === mine, dr = res.r === 'd';
      C.sfx(win ? 'win' : dr ? 'tick' : 'bad'); if (win) C.confetti(60);
      if (plies >= 8 && !S1.paid) {
        S1.paid = true;
        const xp = win ? 30 + cfg.level * 15 : dr ? 20 : 8;
        Promise.resolve(C.finalize('chs' + S1.id, { xp, win, g: 'chess', sc: LVL[cfg.level] + ' • ' + (win ? 'فوز' : dr ? 'تعادل' : 'خسارة'), extra: win && cfg.level === 3 ? { 'scores.chessHard': C.increment(1) } : {} })).catch(e => console.error(e));
      }
    } else C.sfx('win');
  }

  function apply(u) {
    const before = S1.mv;
    S1.mv = S1.mv ? S1.mv + ' ' + u : u;
    S1.sel = -1; S1.tg = null; S1.promo = null;
    const s = st();
    if (s.bad) { S1.mv = before; draw(); return; }
    snd(s);
    if (s.st.over) finish({ r: s.st.res, why: s.st.why });
    draw();
    if (!S1.res) botGo();
  }

  async function botGo() {
    if (!bot || S1.busy || S1.res || S1.dead) return;
    const s = st();
    if (s.st.over || s.pos.t === mine) return;
    S1.busy = true; draw();
    const t0 = Date.now(), at = S1.mv;
    const u = await botMove(s.pos, cfg.level);
    const wait = 500 - (Date.now() - t0); if (wait > 0) await sleep(wait);
    S1.busy = false;
    if (S1.dead || S1.mv !== at || S1.res) { if (!S1.dead) draw(); return; }
    if (!u) { draw(); return; }
    apply(u);
  }

  function click(sq) {
    if (S1.res || S1.busy || S1.promo) return;
    const s = st(), pos = s.pos;
    if (bot && pos.t !== mine) return;
    const p = pos.b[sq], own = p && (isWh(p) === (pos.t === 'w'));
    if (S1.sel >= 0) {
      const ms = s.lm.filter(m => m.f === S1.sel && m.t === sq);
      if (ms.length) { if (ms.some(m => m.pr)) { S1.promo = ms; draw(); return; } apply(E.uci(ms[0])); return; }
    }
    if (own && sq !== S1.sel) { S1.sel = sq; S1.tg = new Set(s.lm.filter(m => m.f === sq).map(m => m.t)); } else { S1.sel = -1; S1.tg = null; }
    draw();
  }

  CHK = click;
  CHP = pr => { const m = S1.promo && S1.promo.find(x => x.pr === pr); if (m) apply(E.uci(m)); };
  S1.undo = () => {
    if (S1.res || S1.busy) return;
    const a = S1.mv ? S1.mv.split(' ') : [];
    if (!a.length) return;
    a.pop();
    if (bot && a.length && E.replay(a.join(' ')).pos.t !== mine) a.pop();
    S1.mv = a.join(' '); S1.sel = -1; S1.tg = null; S1.promo = null; draw(); botGo();
  };
  S1.flipNow = () => { S1.flip = !S1.flip; draw(); };
  S1.resign = async () => {
    if (S1.res || S1.busy) return;
    if (!await gzConfirm('تستسلم؟', { icon: '🏳️', danger: true, ok: 'استسلم', cancel: 'كمّل لعب' })) return;
    if (S1.res || S1.busy) return;
    const turn = st().pos.t, loser = bot ? mine : turn;
    finish({ r: loser === 'w' ? 'b' : 'w', why: 'resign' }); draw();
  };
  playSolo.cur = S1;
  draw();
  if (bot && mine === 'b') botGo();
}

/* ============================== الغرف الأونلاين ============================== */
let CHS = { rk: '', w: null, sel: -1, tg: null, promo: null, gid: null };
const SEEN = {}; let CHB = false;
const SND = { k: '', n: 0, res: false, dr: '' };
const plyN = g => g.mv ? g.mv.split(' ').length : 0;
function seenAt(r, gid, n) { /* وقت ما الجهاز ده شاف النقلة رقم n — بنقيس الوقت من ساعة الجهاز نفسه عشان ماحدش يتأثر بفرق الساعات */
  const k = r.id + '|' + r.state.v + '|' + r.state.round + '|' + gid, s = SEEN[k];
  if (!s || s.n !== n) SEEN[k] = { n, t: Date.now() };
  return SEEN[k].t;
}
function remain(r, gid, g, col) {
  const st = r.state; if (!st.clock) return null;
  const base = col === 'w' ? g.tw : g.tb, n = plyN(g), turn = n % 2 === 0 ? 'w' : 'b';
  if (g.res || st.phase !== 'play' || turn !== col) return base;
  return base - (Date.now() - seenAt(r, gid, n));
}

function resUpd(room, gid, g, res) {
  const o = { [`state.games.${gid}.res`]: res, [`state.games.${gid}.dr`]: C.deleteField() }, pl = room.players || {};
  if (res.r === 'w' && pl[g.w]) o[`players.${g.w}.score`] = C.increment(3);
  else if (res.r === 'b' && pl[g.b]) o[`players.${g.b}.score`] = C.increment(3);
  else if (res.r === 'd') [g.w, g.b].forEach(u => { if (pl[u]) o[`players.${u}.score`] = C.increment(1); });
  return o;
}
const rref = () => C.doc(C.db, 'rooms', C.getCR().id);
async function chResult(gid, res) {
  const ref = rref();
  return C.runTransaction(C.db, async tx => {
    const sn = await tx.get(ref); if (!sn.exists()) return false;
    const room = sn.data(), g = room.state?.games?.[gid];
    if (!g || g.res) return false;
    tx.update(ref, resUpd(room, gid, g, res)); return true;
  });
}
async function cmove(gid, u, expectN, used) {
  const ref = rref(), me = C.me();
  return C.runTransaction(C.db, async tx => {
    const sn = await tx.get(ref); if (!sn.exists()) return false;
    const room = sn.data(), st = room.state || {}, g = st.games?.[gid];
    if (!g || g.res || st.phase !== 'play') return false;
    if (plyN(g) !== expectN) return false;
    const rp = E.replay(g.mv || ''), turn = rp.pos.t;
    if ((turn === 'w' ? g.w : g.b) !== me) return false;
    const key = turn === 'w' ? 'tw' : 'tb';
    if (st.clock && g[key] - used <= 0) { tx.update(ref, resUpd(room, gid, g, { r: turn === 'w' ? 'b' : 'w', why: 'timeout' })); return 'time'; }
    if (!E.fromUci(rp.pos, u, rp.lm)) return false;
    const nmv = g.mv ? g.mv + ' ' + u : u, nr = E.replay(nmv);
    let o = { [`state.games.${gid}.mv`]: nmv, [`state.games.${gid}.dr`]: C.deleteField() };
    if (st.clock) o[`state.games.${gid}.${key}`] = Math.max(1, g[key] - used);
    if (nr.st.over) o = Object.assign(o, resUpd(room, gid, g, { r: nr.st.res, why: nr.st.why }));
    tx.update(ref, o); return true;
  });
}
async function sendMove(gid, g, m, r) {
  if (CHB) return; CHB = true;
  const n = plyN(g), used = Date.now() - seenAt(r, gid, n);
  CHS.sel = -1; CHS.tg = null; CHS.promo = null;
  try { await cmove(gid, E.uci(m), n, used); }
  catch (e) { console.error(e); C.toast('مقدرتش أبعت الحركة — جرّب تاني', 'bad'); }
  finally { CHB = false; redraw(); }
}
function redraw() { const z = document.getElementById('rzb'), r = C.getCR(); if (z && r && r.game === 'chess' && r.status === 'playing') z.innerHTML = G_chess.render(r); }

function roomClick(sq) {
  const r = C.getCR(); if (!r || r.game !== 'chess' || CHB) return;
  const st = r.state, gid = CHS.gid, g = st.games?.[gid], me = C.me();
  if (!g || g.res || st.phase !== 'play' || CHS.promo) return;
  const w = g.w === me; if (!w && g.b !== me) return;
  const rp = E.replay(g.mv || ''); if ((rp.pos.t === 'w') !== w) return;
  const p = rp.pos.b[sq], own = p && (isWh(p) === w);
  if (CHS.sel >= 0) {
    const ms = rp.lm.filter(m => m.f === CHS.sel && m.t === sq);
    if (ms.length) { if (ms.some(m => m.pr)) { CHS.promo = ms; redraw(); return; } sendMove(gid, g, ms[0], r); return; }
  }
  if (own && sq !== CHS.sel) { CHS.sel = sq; CHS.tg = new Set(rp.lm.filter(m => m.f === sq).map(m => m.t)); } else { CHS.sel = -1; CHS.tg = null; }
  redraw();
}
function roomPromo(pr) {
  const r = C.getCR(); if (!r || !CHS.promo) return;
  const m = CHS.promo.find(x => x.pr === pr), g = r.state.games?.[CHS.gid]; if (!m || !g) return;
  sendMove(CHS.gid, g, m, r);
}

/* ---------- الجولات ---------- */
function roundUpd(r) {
  const st = r.state, ids = r.playerIds.filter(u => r.players[u]);
  let pool = C.shuffle(ids), bye = null;
  if (pool.length % 2) {
    const prevBye = st.bye || null, lost = new Set(st.losers || []);
    let cand = pool.filter(u => u !== prevBye && lost.has(u));
    if (!cand.length) cand = pool.filter(u => u !== prevBye);
    if (!cand.length) cand = pool;
    bye = C.pick(cand); pool = pool.filter(u => u !== bye);
  }
  const col = Object.assign({}, st.col || {}), games = {}, ms = (+st.clock || 0) * 60000;
  for (let i = 0; i < pool.length; i += 2) {
    const a = pool[i], b = pool[i + 1], aw = col[a] === 'w', bw = col[b] === 'w';
    let wh; if (aw && !bw) wh = b; else if (bw && !aw) wh = a; else wh = Math.random() < 0.5 ? a : b;
    const bl = wh === a ? b : a;
    games['g' + (i / 2)] = { w: wh, b: bl, mv: '', res: null, tw: ms, tb: ms };
    col[wh] = 'w'; col[bl] = 'b';
  }
  const o = { 'state.phase': 'play', 'state.round': (st.round || 0) + 1, 'state.games': games, 'state.bye': bye, 'state.col': col, 'state.losers': [] };
  pool.forEach(u => { o[`state.part.${u}`] = true; });
  return o;
}

const resLine = (r, g) => {
  const wn = r.players[g.w]?.name || '؟', bn = r.players[g.b]?.name || '؟', why = WHY[g.res.why] || '';
  return g.res.r === 'd' ? `🤝 ${C.esc(wn)} × ${C.esc(bn)} — تعادل (${why})` : `🏆 ${C.esc(g.res.r === 'w' ? wn : bn)} كسب ضد ${C.esc(g.res.r === 'w' ? bn : wn)} (${why})`;
};

function introHTML(r) {
  const st = r.state, host = r.host === C.me();
  return `<div class="card center"><h2 class="ch">♟️ الشطرنج — الشرح</h2>${TUT}<div class="row"><span class="chip gold" id="cit">⏱ ${Math.max(0, Math.ceil((st.tEnd - Date.now()) / 1000))}ث</span>${host ? '<button class="btn gold" data-a="cxgo">▶ ابدأ دلوقتي</button>' : '<span class="muted">الجولة الأولى هتبدأ تلقائي…</span>'}</div></div>`;
}

function breakHTML(r) {
  const st = r.state, host = r.host === C.me(), ids = r.playerIds.filter(u => r.players[u]);
  const lines = Object.values(st.games || {}).filter(g => g.res).map(g => `<div class="xres">${resLine(r, g)}</div>`).join('');
  return `<div class="card center"><h3 class="ch">🏁 الجولة ${st.round} خلصت</h3>${lines}
  ${ids.length < 2 ? '<p class="muted">⏳ مستنيين لاعب تاني عشان الجولة الجاية…</p>' : `<p class="muted">الجولة الجاية بعد <b class="gold" id="cbt">${Math.max(0, Math.ceil((st.tEnd - Date.now()) / 1000))}</b> ث</p>`}
  ${host ? '<div class="row"><button class="btn gold" data-a="cxnext">▶ الجولة التالية</button><button class="btn ghost" data-a="cxend">⏹ إنهاء الجلسة</button></div>' : ''}</div>`;
}

function roomHTML(r) {
  const st = r.state, games = st.games || {}, gids = Object.keys(games).sort(), me = C.me(), host = r.host === me;
  const rk = r.id + '|' + st.v + '|' + st.round;
  if (CHS.rk !== rk) CHS = { rk, w: null, sel: -1, tg: null, promo: null, gid: null };
  const mineG = gids.find(k => games[k].w === me || games[k].b === me);
  const gid = CHS.w && games[CHS.w] ? CHS.w : (mineG || gids[0]);
  CHS.gid = gid || null;
  CHK = roomClick; CHP = roomPromo;
  const ids = r.playerIds.filter(u => r.players[u]), inG = new Set();
  gids.forEach(k => { inG.add(games[k].w); inG.add(games[k].b); });
  const idle = ids.filter(u => !inG.has(u));
  let h = '';
  if (st.phase === 'break') h += breakHTML(r);
  if (!gid) h += '<div class="card center"><p class="muted">⏳ مستنيين اللاعبين…</p></div>';
  else {
    const g = games[gid], rp = E.replay(g.mv || ''), w = g.w === me, b = g.b === me, player = w || b;
    const flip = b, n = rp.moves.length;
    const myTurn = player && !g.res && st.phase === 'play' && ((rp.pos.t === 'w') === w);
    const topC = flip ? 'w' : 'b', botC = flip ? 'b' : 'w';
    const bar = c => {
      const uid = g[c], p = r.players[uid], rem = remain(r, gid, g, c);
      return `<div class="xbar ${!g.res && rp.pos.t === c && st.phase === 'play' ? 'turn' : ''}"><span class="xav">${p ? C.AVH(p.avatar) : '❔'}</span><b>${C.esc(p ? p.name : 'خرج من الغرفة')}</b><span class="chip">${c === 'w' ? '⚪' : '⚫'}</span><span class="xcap">${strip(rp.pos, c)}</span>${rem == null ? '' : `<span class="xck ${rem < 20000 && !g.res ? 'low' : ''}" id="ck${c}">${fmtClock(rem)}</span>`}</div>`;
    };
    let msg;
    if (g.res) msg = (g.res.r === 'd' ? '🤝 تعادل' : '🏆 ' + C.esc(r.players[g.res.r === 'w' ? g.w : g.b]?.name || '؟') + ' كسب') + ' — ' + (WHY[g.res.why] || '');
    else if (myTurn) msg = '🔥 دورك' + (rp.st.check ? ' — ⚠️ كش!' : '');
    else msg = 'الدور على ' + C.esc(r.players[rp.pos.t === 'w' ? g.w : g.b]?.name || '؟') + (rp.st.check ? ' — ⚠️ كش!' : '');
    const active = player && !g.res && st.phase === 'play';
    let ctl = '';
    if (active) {
      ctl = '<button class="btn ghost sm" data-a="cxres">🏳 استسلام</button>';
      if (g.dr === me) ctl += '<span class="chip">⏳ عرض التعادل اتبعت</span>';
      else if (g.dr) ctl += '<span class="chip gold">🤝 الخصم بيعرض تعادل</span><button class="btn sm gold" data-a="cxdraw">قبول</button><button class="btn sm ghost" data-a="cxdrawno">رفض</button>';
      else ctl += '<button class="btn ghost sm" data-a="cxdraw">🤝 اعرض تعادل</button>';
    }
    const tabs = gids.length > 1 ? `<div class="xtabs">${gids.map((k, i) => { const x = games[k]; return `<button class="btn sm ${k === gid ? '' : 'ghost'}" data-a="cxwatch" data-v="${k}">♟ ${i + 1}: ${C.esc((r.players[x.w]?.name || '؟').slice(0, 8))} × ${C.esc((r.players[x.b]?.name || '؟').slice(0, 8))}${x.res ? ' ✔' : ''}</button>`; }).join('')}</div>` : '';
    h += `<div class="card center nocopy"><div class="row" style="justify-content:center"><span class="chip">الجولة ${st.round}</span>${st.bye && r.players[st.bye] ? `<span class="chip">👀 ${C.esc(r.players[st.bye].name)} بيتفرج</span>` : ''}${player ? '' : '<span class="chip gold">👀 إنت بتتفرج</span>'}${st.clock ? `<span class="chip">⏱ ${st.clock} د</span>` : ''}</div>${tabs}
      ${bar(topC)}<div class="xbx">${boardHTML({ st: rp, flip, sel: CHS.sel, tg: CHS.tg, inter: myTurn })}${CHS.promo ? promoHTML(rp.pos) : ''}</div>${bar(botC)}
      <div class="xst ${g.res ? 'gold' : ''}">${msg}</div><div class="row">${ctl}</div>
      <div class="xmv">${movesHTML(rp.sans.slice(-80)) || '<span class="muted">لسه ماحدش لعب</span>'}</div></div>`;
  }
  if (idle.length) h += `<div class="card center"><span class="muted">👀 بيتفرجوا (هيلعبوا في الجولة الجاية):</span><div>${idle.map(u => `<span class="chip">${C.AVH(r.players[u].avatar)} ${C.esc(r.players[u].name)}</span>`).join('')}</div></div>`;
  if (host && st.phase === 'play') h += '<div class="row"><button class="btn ghost sm" data-a="cxend">⏹ إنهاء الجلسة</button></div>';
  return h;
}

let G_chess = null;
function defineGame() {
  G_chess = {
    lobby: r => `<details class="xdet"><summary>📖 شرح اللعبة</summary>${TUT}</details>` + C.optRow(r, 'clock', '⏱ وقت كل لاعب', [['0', 'بدون'], ['5', '5 دقايق'], ['10', '10 دقايق']]) + '<p class="muted" style="font-size:12px">لو العدد فردي واحد بيتفرج كل جولة وبيلعب ضد الكسبان. واللي يدخل بعد البداية بيتفرج لحد ما الجولة تخلص.</p>',
    start(r) { return { phase: 'intro', round: 0, tEnd: Date.now() + 20000, games: {}, bye: null, col: {}, part: {}, losers: [], clock: +C.opt(r, 'clock', '0'), v: Date.now() }; },
    sig(r) {
      const st = r.state;
      return [st.phase, st.round, st.bye || '', r.playerIds.join(','), Object.entries(st.games || {}).map(([k, g]) => k + ':' + plyN(g) + (g.res ? 'r' : '') + (g.dr || '')).join(',')].join('|');
    },
    render(r) {
      const st = r.state;
      if (st.phase === 'end') return C.rankHTML(r, '🏁 انتهت جلسة الشطرنج!');
      if (st.phase === 'intro') return introHTML(r);
      return roomHTML(r);
    },
    patch() { },
    after(r) { sounds(r); },
    tick(r) { roomTick(r); }
  };
  return G_chess;
}

function sounds(r) {
  const st = r.state, gid = CHS.gid, g = st.games?.[gid]; if (!g) return;
  const k = r.id + '|' + st.v + '|' + st.round + '|' + gid, n = plyN(g), me = C.me();
  if (SND.k === k) {
    if (n > SND.n) { const rp = E.replay(g.mv || ''); C.sfx(rp.st.over ? 'tick' : rp.st.check ? 'ok' : rp.cap ? 'pop' : 'flip'); }
    if (g.res && !SND.res) {
      if (g.res.r !== 'd' && (g.w === me || g.b === me)) { const won = (g.res.r === 'w') === (g.w === me); C.sfx(won ? 'win' : 'bad'); if (won) C.confetti(40); }
      else C.sfx('tick');
    }
    if (g.dr && g.dr !== me && g.dr !== SND.dr && (g.w === me || g.b === me)) { C.toast('🤝 الخصم بيعرض تعادل'); C.sfx('pop'); }
  }
  SND.k = k; SND.n = n; SND.res = !!g.res; SND.dr = g.dr || '';
}

function roomTick(r) {
  const st = r.state, now = Date.now(), me = C.me(), host = r.host === me, lock = C.lock;
  const ids = r.playerIds.filter(u => r.players[u]);
  if (st.phase === 'end') {
    lock('cxf' + r.id + st.v, () => {
      if (!st.part?.[me]) return;
      C.celebrate(r);
      const sc = r.players[me]?.score || 0;
      return C.finalize('cx' + r.id + st.v, { xp: Math.min(150, 10 + sc * 10), win: C.isTop(r), g: 'chess', sc: sc + ' نقطة' });
    });
    return;
  }
  if (st.phase === 'intro') {
    const e = C.$('#cit'); if (e) e.textContent = '⏱ ' + Math.max(0, Math.ceil((st.tEnd - now) / 1000)) + 'ث';
    if (host && now > st.tEnd) lock('cxi' + st.v, () => C.upd(roundUpd(r)));
    return;
  }
  if (st.phase === 'break') {
    const e = C.$('#cbt'); if (e) e.textContent = Math.max(0, Math.ceil((st.tEnd - now) / 1000));
    if (host && now > st.tEnd && ids.length >= 2) lock('cxn' + st.v + '-' + st.round, () => C.upd(roundUpd(r)));
    return;
  }
  /* phase === 'play' */
  const games = st.games || {}, gids = Object.keys(games);
  const g0 = games[CHS.gid];
  if (g0 && st.clock) for (const c of ['w', 'b']) {
    const e = document.getElementById('ck' + c); if (!e) continue;
    const rem = remain(r, CHS.gid, g0, c); if (rem == null) continue;
    e.textContent = fmtClock(rem); e.classList.toggle('low', rem < 20000 && !g0.res);
  }
  for (const gid of gids) {
    const g = games[gid]; if (g.res) continue;
    const n = plyN(g);
    if (st.clock) {
      const turn = n % 2 === 0 ? 'w' : 'b', rem = remain(r, gid, g, turn);
      if (rem != null && rem <= -800 && (g.w === me || g.b === me || host))
        lock('cxt' + r.id + st.v + st.round + gid + n, () => chResult(gid, { r: turn === 'w' ? 'b' : 'w', why: 'timeout' }));
    }
    if (host && (!r.players[g.w] || !r.players[g.b]))
      lock('cxa' + r.id + st.v + st.round + gid, () => chResult(gid, { r: !r.players[g.w] && !r.players[g.b] ? 'd' : (!r.players[g.w] ? 'b' : 'w'), why: 'abandon' }));
  }
  if (host && gids.length && gids.every(k => games[k].res)) {
    lock('cxb' + st.v + '-' + st.round, () => {
      const lost = [];
      gids.forEach(k => { const g = games[k]; if (g.res.r === 'w') lost.push(g.b); else if (g.res.r === 'b') lost.push(g.w); else lost.push(g.w, g.b); });
      return C.upd({ 'state.phase': 'break', 'state.tEnd': Date.now() + 12000, 'state.losers': lost });
    });
  }
}

/* ============================== النوافذ والأوامر ============================== */
function modalMain() {
  C.amodal(`${C.gBanner('chess')}<h3 class="ch">♟️ الشطرنج</h3><p class="muted">اختار طريقة اللعب</p>
  <div class="xm"><button class="xmc" data-a="cxsolo"><span class="ms">smart_toy</span><b>فردي</b><small>ضد البوت أو مع صاحبك على نفس الجهاز</small></button>
  <button class="xmc" data-a="cxmulti"><span class="ms">groups</span><b>جماعي</b><small>غرفة أونلاين مع صحابك</small></button></div>
  <button class="btn ghost sm" data-a="cxtut">📖 شرح اللعبة</button>`);
}
function modalSolo() {
  C.amodal(`<h3 class="ch">🤖 فردي</h3><p class="muted">تلعب مع مين؟</p>
  <div class="xm"><button class="xmc" data-a="cxfriend"><span class="ms">people</span><b>مع صديق</b><small>على نفس الجهاز بالدور</small></button>
  <button class="xmc" data-a="cxbot"><span class="ms">smart_toy</span><b>ضد البوت</b><small>اختار مستوى الصعوبة</small></button></div>
  <button class="btn ghost sm" data-a="cxopen">→ رجوع</button>`);
}
function modalBot() {
  const on = (a, b) => a === b ? ' on' : '';
  C.amodal(`<h3 class="ch">🤖 ضد البوت</h3><div class="avt">المستوى</div>
  <div class="xmr">${[1, 2, 3].map(l => `<button class="xmc${on(CHSET.level, l)}" data-a="cxlvl" data-v="${l}"><b>${LVL[l]}</b></button>`).join('')}</div>
  <div class="avt">لونك</div>
  <div class="xmr">${[['w', '⚪ أبيض'], ['b', '⚫ أسود'], ['r', '🎲 عشوائي']].map(([k, n]) => `<button class="xmc${on(CHSET.color, k)}" data-a="cxcol" data-v="${k}"><b>${n}</b></button>`).join('')}</div>
  <div class="row"><button class="btn gold" data-a="cxplay">▶ ابدأ اللعب</button><button class="btn ghost" data-a="cxsolo">→ رجوع</button></div>`);
}

export function install(ctx) {
  C = ctx;
  if (!document.getElementById('gz-chess-css')) { const s = document.createElement('style'); s.id = 'gz-chess-css'; s.textContent = CSS; document.head.append(s); }
  Object.assign(C.G.chess, defineGame()); /* الاسم والوصف في سجل الألعاب في index.html */
  const A = C.ACT, close = () => { C.$('#modal').innerHTML = ''; };

  A.cxopen = () => modalMain();
  A.cxsolo = () => modalSolo();
  A.cxmulti = () => C.amodal(`<h3 class="ch">👥 جماعي</h3><p class="muted">اعمل غرفة وابعت كودها أو رابطها لصحابك. اللاعبين بيتقسّموا أزواج، واللي بيتفرج بياخد دوره في الجولة اللي بعدها.</p>
    <div class="row"><button class="btn gold" data-a="cxroom">🚪 إنشاء غرفة</button><button class="btn ghost" data-a="cxopen">→ رجوع</button></div>
    <p class="muted" style="font-size:12px;margin-top:10px">عايز تدخل غرفة موجودة؟ استخدم كود الغرفة من صفحة الألعاب.</p>`);
  A.cxroom = async () => { close(); await A.mk({ dataset: { v: 'chess' } }); };
  A.cxfriend = () => { CHC = { mode: 'local' }; close(); C.go('/play/chess'); };
  A.cxbot = () => modalBot();
  A.cxlvl = el => { CHSET.level = +el.dataset.v; modalBot(); };
  A.cxcol = el => { CHSET.color = el.dataset.v; modalBot(); };
  A.cxplay = () => { CHC = { mode: 'bot', level: CHSET.level, color: CHSET.color }; close(); C.go('/play/chess'); };
  A.cxsetup = () => modalSolo();
  A.cxtut = () => C.amodal(`<h3 class="ch">📖 شرح الشطرنج</h3>${TUT}`);
  A.cxback = () => C.go('/games');
  A.cxnew = () => C.go('/play/chess', true);
  A.cxsq = el => { if (CHK) CHK(+el.dataset.v); };
  A.cxpro = el => { if (CHP) CHP(el.dataset.v); };
  A.cxundo = () => playSolo.cur?.undo();
  A.cxflip = () => playSolo.cur?.flipNow();
  A.cxresign = () => playSolo.cur?.resign();

  /* غرف */
  A.cxwatch = el => { CHS.w = el.dataset.v; CHS.sel = -1; CHS.tg = null; CHS.promo = null; redraw(); };
  A.cxres = async () => {
    const r = C.getCR(), g = r?.state?.games?.[CHS.gid], me = C.me(); if (!g || g.res) return;
    if (g.w !== me && g.b !== me) return;
    if (!await gzConfirm('تستسلم؟', { icon: '🏳️', danger: true, ok: 'استسلم', cancel: 'كمّل لعب' })) return;
    await chResult(CHS.gid, { r: g.w === me ? 'b' : 'w', why: 'resign' });
  };
  A.cxdraw = async () => {
    const gid = CHS.gid, ref = rref(), me = C.me();
    await C.runTransaction(C.db, async tx => {
      const sn = await tx.get(ref); if (!sn.exists()) return;
      const room = sn.data(), g = room.state?.games?.[gid];
      if (!g || g.res || (g.w !== me && g.b !== me)) return;
      if (g.dr && g.dr !== me) tx.update(ref, resUpd(room, gid, g, { r: 'd', why: 'agree' }));
      else if (!g.dr) tx.update(ref, { [`state.games.${gid}.dr`]: me });
    });
  };
  A.cxdrawno = () => C.upd({ [`state.games.${CHS.gid}.dr`]: C.deleteField() });
  A.cxgo = () => C.upd({ 'state.tEnd': Date.now() - 1 });
  A.cxnext = () => C.upd({ 'state.tEnd': Date.now() - 1 });
  A.cxend = async () => { if (await gzConfirm('تنهي الجلسة وتعلن النتيجة؟', { icon: '🏁', ok: 'أنهي' })) return C.upd({ 'state.phase': 'end' }); };

  return { play: playSolo };
}
