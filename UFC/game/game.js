/* GZ Arena — UFC
 محرك النزال: وقوف، CLINCH، GROUND، خنق، جولات، سقوط، STRIKE, knockout، متجر وcoinsز. */
(function () {
 'use strict';

 var ROSTER = window.UFC_ROSTER || [];
 var AU = window.UFC_Audio;
 var ART = window.UFC_Art;

 /* ================= الحركات المميزة ================= */
 var SIGS = {
 chain: { name: 'GRAPPLE CHAIN', kind: 'takedown', stam: 15, chain: true },
 rnc: { name: 'Rear naked choke', kind: 'sub', stam: 14, bonus: 0.20 },
 smash: { name: 'Ground and pound', kind: 'gnp', stam: 11, dmg: 11 },
 money: { name: 'Money bag', kind: 'strike', stam: 18, dmg: 15, range: 200, startup: 0.30, rec: 0.55, stun: 1.0 },
 promo: { name: 'Promo speech', kind: 'buff', stam: 0, heal: 22 },
 legkick: { name: 'Leg kick', kind: 'kick', stam: 12, dmg: 13, range: 190, knock: 0.14 },
 uppercut: { name: 'Uppercut', kind: 'strike', stam: 12, dmg: 14, range: 150, startup: 0.16, rec: 0.34, knock: 0.16 },
 lefthook: { name: 'Left hook', kind: 'strike', stam: 14, dmg: 17, range: 165, startup: 0.20, rec: 0.44, knock: 0.22 },
 headkick: { name: 'Head kick', kind: 'kick', stam: 15, dmg: 16, range: 195, knock: 0.26 },
 bodykick: { name: 'Body shot', kind: 'kick', stam: 11, dmg: 11, range: 185, stamDmg: 18 },
 jab: { name: 'Quick jab', kind: 'strike', stam: 5, dmg: 8, range: 165, startup: 0.08, rec: 0.14 },
 elbow: { name: 'Elbow', kind: 'strike', stam: 10, dmg: 12, range: 120, startup: 0.12, rec: 0.28, knock: 0.10 },
 question: { name: 'Question mark kick', kind: 'kick', stam: 13, dmg: 13, range: 190 },
 flyingknee:{ name: 'Flying knee', kind: 'strike', stam: 16, dmg: 15, range: 200, knock: 0.20 },
 superman: { name: 'Superman punch', kind: 'strike', stam: 14, dmg: 14, range: 180, knock: 0.16 },
 doubleleg: { name: 'Double leg', kind: 'takedown', stam: 14 },
 slam: { name: 'Slam', kind: 'takedown', stam: 17, dmg: 6 },
 guillotine:{ name: 'Guillotine', kind: 'sub', stam: 15, bonus: 0.12 },
 armbar: { name: 'Armbar', kind: 'sub', stam: 14, bonus: 0.10 },
 triangle: { name: 'Triangle', kind: 'sub', stam: 14, bonus: 0.08 }
 };

 /* ================= أدوات ================= */
 function $(s, r) { return (r || document).querySelector(s); }
 function $$(s, r) { return Array.prototype.slice.call((r || document).querySelectorAll(s)); }
 function clamp(v, a, b) { return v < a ? a : v >b ? b : v; }
 function lerp(a, b, k) { return a + (b - a) * k; }
 function byId(id) { for (var i = 0; i < ROSTER.length; i++) if (ROSTER[i].id === id) return ROSTER[i]; return null; }
 function overall(d) { return Math.round((d.stats.str + d.stats.gra + d.stats.car + d.stats.chi) / 4); }
 function esc(s) { return String(s).replace(/[&<>"]/g, function (c) { return ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;' })[c]; }); }

 /* ================= الحفظ ================= */
 var DIFF = {
  normal: { react: 0.34, block: 0.26, dodge: 0.06, aggr: 0.8, tdDef: 0.45, dmg: 0.85, speed: 0.88 },
  medium: { react: 0.22, block: 0.44, dodge: 0.16, aggr: 1.0, tdDef: 0.7, dmg: 1.0, speed: 1.0 },
  hard: { react: 0.11, block: 0.66, dodge: 0.34, aggr: 1.3, tdDef: 0.9, dmg: 1.28, speed: 1.12 }
};
function diff() { return DIFF[S.diff] || DIFF.normal; }

var K = { coins: 'gz_ufc_coins', owned: 'gz_ufc_owned', wins: 'gz_ufc_wins', losses: 'gz_ufc_losses', seen: 'gz_ufc_seen', me: 'gz_ufc_me', opp: 'gz_ufc_opp', diff: 'gz_ufc_diff' };
 function rd(k, def) {
 try { var v = localStorage.getItem(k); return v === null ? def : JSON.parse(v); } catch (e) { return def; }
 }
 function wr(k, v) { try { localStorage.setItem(k, JSON.stringify(v)); } catch (e) {} }

 var S = {
 coins: rd(K.coins, 300),
 owned: rd(K.owned, ['islam', 'nickal', 'pimblett']),
 wins: rd(K.wins, 0),
 losses: rd(K.losses, 0),
 seen: rd(K.seen, 0),
 me: rd(K.me, 'islam'),
 diff: rd(K.diff, 'normal'),
 opp: rd(K.opp, 'gaethje')
 };
 if (!Array.isArray(S.owned)) S.owned = ['islam', 'nickal', 'pimblett'];

 function owns(id) {
 var d = byId(id);
 if (!d) return false;
 if (d.free) return true;
 if (d.secret && S.wins >= d.secret) return true;
 return S.owned.indexOf(id) >= 0;
 }
 function saveAll() {
 wr(K.coins, S.coins); wr(K.owned, S.owned); wr(K.wins, S.wins);
 wr(K.losses, S.losses); wr(K.seen, S.seen); wr(K.me, S.me); wr(K.opp, S.opp); wr(K.diff, S.diff);
 }

 var toastT = 0;
 function toast(msg) {
 var el = $('#toast');
 el.textContent = msg; el.classList.add('show');
 clearTimeout(toastT);
 toastT = setTimeout(function () { el.classList.remove('show'); }, 2200);
 }

 /* ================= الشاشات ================= */
 var cur = 'menu';
 function show(name) {
 if (typeof stickReset === 'function') stickReset();
 cur = name;
 $$('.screen').forEach(function (s) { s.classList.remove('show'); });
 var el = $('#scr-' + name);
 if (el) el.classList.add('show');
 window.scrollTo(0, 0);
 if (name === 'roster') renderRoster();
 if (name === 'store') renderStore();
 if (name === 'online') renderOnline();
 if (name === 'menu') renderMenu();
 if (name === 'fight') { /* canvas مدار من اللوب */ }
 }

 function statRow(label, v, cls) {
 return '<div class="stat ' + (cls || '') + '"><span>' + label + '</span><i><em style="width:' + clamp(v, 3, 100) + '%"></em></i></div>';
 }

 function cardHTML(d, mode) {
 var ov = overall(d), own = owns(d.id);
 var locked = !own;
 var sel = (mode === 'me' ? S.me === d.id : S.opp === d.id);
 var lockIc = '';
 if (locked) lockIc = '<div class="lockIc">LOCKED</div>';
 var foot = '';
 if (mode === 'store') {
 if (own) foot = '<span class="owned">OWNED</span>';
 else if (d.secret) foot = '<span class="lockTag">Unlocks after ' + d.secret + ' wins</span>';
 else foot = '<span class="price">' + d.price + ' </span>' +
 '<button class="buyBtn ' + (S.coins < d.price ? 'off' : '') + '" data-buy="' + d.id + '">' +
 (S.coins < d.price ? 'Not enough' : 'BUY') + '</button>';
 } else {
 foot = own ? '<span class="owned">OWNED</span>' : '<span class="lockTag">Locked in the store</span>';
 }
 return '<div class="card ' + (sel ? 'sel' : '') + ' ' + (locked ? 'locked' : '') + '" data-pick="' + d.id + '" data-mode="' + mode + '" role="button" tabindex="0">' +
 '<div class="port"><img class="pimg" width="320" height="260" loading="lazy" decoding="async" alt="' + esc(d.name) + '" src="assets/' + d.id + '.webp" data-port="' + d.id + '"><div class="ov">' + ov + '</div>' + lockIc + '</div>' +
 '<div class="body">' +
 '<div class="nm">' + esc(d.name) + '</div>' +
 '<div class="nk">' + esc(d.nick) + '</div>' +
 '<div class="tagline">' + esc(d.tag) + '</div>' +
 statRow('STRIKE', d.stats.str) + statRow('GRAPPLE', d.stats.gra) +
 statRow('CARDIO', d.stats.car) + statRow('CHIN', d.stats.chi) + statRow('POWER', d.stats.pow, 'pw') +
 '<div class="foot">' + foot + '</div>' +
 '</div></div>';
 }

 function paintPortraits(root) {
 $$('[data-port]', root).forEach(function (el) {
 var d = byId(el.getAttribute('data-port'));
 if (!d) return;
 if (el.tagName === 'CANVAS') { ART.drawPortrait(el, d); return; }
 if (!el._pf) {
 el._pf = 1;
 el.addEventListener('error', function () {
 var cv = document.createElement('canvas');
 cv.width = 160; cv.height = 130;
 cv.className = el.className;
 cv.setAttribute('data-port', d.id);
 if (el.parentNode) el.parentNode.replaceChild(cv, el);
 ART.drawPortrait(cv, d);
 });
 }
 });
 }

 function renderMenu() {
 $('#coins').textContent = S.coins;
 $('#record').innerHTML = 'Record: <b>' + S.wins + '</b>W · <b>' + S.losses + '</b>L · ' +
 'Your fighter: <b>' + esc((byId(S.me) || ROSTER[0]).name) + '</b>';
 var d = byId(S.me) || ROSTER[0];
 var feats = [d, byId('islam'), byId('khabib'), byId('dana')].filter(Boolean);
 var seen = {};
 var html = feats.filter(function (x) { if (seen[x.id]) return false; seen[x.id] = 1; return true; })
 .map(function (x) { return cardHTML(x, 'menu'); }).join('');
 $('#featured').innerHTML = html;
 paintPortraits($('#featured'));
 var hero = $('#heroArt');
 if (hero && ART.drawHero) ART.drawHero(hero, d);
 }

 var rosterTab = 'me';
 function paintDiff() {
  $$('#diffBtns .dbtn').forEach(function (b) {
    b.classList.toggle('on', b.getAttribute('data-diff') === (S.diff || 'normal'));
  });
 }

 function renderRoster() {
  paintDiff();
 var list = rosterTab === 'me'
 ? ROSTER.filter(function (d) { return owns(d.id); })
 : ROSTER.slice();
 $('#rosterGrid').innerHTML = list.map(function (d) { return cardHTML(d, rosterTab); }).join('');
 paintPortraits($('#rosterGrid'));
 var me = byId(S.me), op = byId(S.opp);
 $('#pickMe').textContent = me ? me.name : '—';
 $('#pickOpp').textContent = op ? op.name : 'Random';
 $('#coins').textContent = S.coins;
 }

 function renderStore() {
 $('#storeCoins').textContent = S.coins;
 $('#coins').textContent = S.coins;
 $('#storeGrid').innerHTML = ROSTER.map(function (d) { return cardHTML(d, 'store'); }).join('');
 paintPortraits($('#storeGrid'));
 }

 function renderHelp() {
 var rows = [
 [' ', 'Move left and right'], ['A / D', 'Same moves on the keyboard'], ['S / ', 'Dodge back (brief invulnerability)'],
 ['J', 'Punch (jab, cross, hook, uppercut)'], ['K', 'Kick'], ['L / Space', 'Block (hold)'],
 ['U', 'Takedown / ground'], ['I', 'Clinch / grapple / choke'], ['O', 'Signature move'],
 ['Touch', 'Buttons under the octagon: left side moves and blocks, right side strikes and grapples']
 ];
 $('#keyGrid').innerHTML = rows.map(function (r) {
 return '<div class="keyRow"><kbd>' + esc(r[0]) + '</kbd><span>' + esc(r[1]) + '</span></div>';
 }).join('');
 }

 /* ================= أزرار الشاشات ================= */
 document.addEventListener('click', function (e) {
 var go = e.target.closest ? e.target.closest('[data-go]') : null;
 if (go) {
 var v = go.getAttribute('data-go');
 AU.click();
 if (v === 'quick') return quickFight();
 if (v === 'rematch') {
 if (window.NET && NET.connected) {
 if (NET.role === 'host') { NET.sendRematch(); NET.sendStart(NET.myPick, NET.oppPick); startOnline(NET.myPick, NET.oppPick); }
 else toast('Waiting for the host to start the next fight');
 return;
 }
 return quickFight();
 }
 return show(v);
 }
 var tab = e.target.closest ? e.target.closest('[data-tab]') : null;
 if (tab) {
 rosterTab = tab.getAttribute('data-tab');
 $$('.tab').forEach(function (t) { t.classList.toggle('on', t.getAttribute('data-tab') === rosterTab); });
 return renderRoster();
 }
 var buy = e.target.closest ? e.target.closest('[data-buy]') : null;
 if (buy) {
 e.stopPropagation();
 return buyFighter(buy.getAttribute('data-buy'));
 }
 var pick = e.target.closest ? e.target.closest('[data-pick]') : null;
 if (pick && !pick.classList.contains('locked')) {
 var id = pick.getAttribute('data-pick'), mode = pick.getAttribute('data-mode');
 if (mode === 'netpick') { if (window.NET) NET.sendPick(id); renderOnline(); return; }
 if (mode === 'me') { if (!owns(id)) return toast('That fighter is locked. Buy him in the store.'); S.me = id; }
 else if (mode === 'opp') { S.opp = id; }
 else if (mode === 'menu') { if (owns(id)) { S.me = id; } quickFight(); return; }
 saveAll(); AU.click();
 if (mode === 'me') renderRoster(); else renderRoster();
 return;
 }
 });

 function buyFighter(id) {
 var d = byId(id);
 if (!d) return;
 if (owns(id)) return toast('You already own that fighter');
 if (d.secret && S.wins < d.secret) return toast('That is the secret boss, you need ' + d.secret + ' wins');
 if (S.coins < d.price) return toast('Not enough coins. Fight and earn more.');
 S.coins -= d.price;
 S.owned.push(id);
 saveAll();
 AU.coin();
 toast('Bought ' + d.name + ' ');
 renderStore();
 }

 /* ================= بدء النزال ================= */
 function quickFight() {
 AU.init();
 var me = byId(S.me) || ROSTER[0];
 if (!owns(me.id)) me = ROSTER[0];
 var pool = ROSTER.filter(function (d) { return d.id !== me.id; });
 var opp = S.opp ? byId(S.opp) : null;
 if (!opp || opp.id === me.id) opp = pool[Math.floor(Math.random() * pool.length)];
 startFight(me, opp);
 }

 /* ====== من هنا محرك النزال (الجزء التاني) ====== */
 /* ================= حالة النزال ================= */
 var ROUNDS = 3, ROUND_TIME = 90;
 var G = null, cv = null, ctx2d = null;

 function basePose() {
 return {
 lean: 0.14, headTilt: 0, rot: 0, scale: 1, yOff: 0,
 handF: { x: 30, y: -16 }, handB: { x: 14, y: -22 },
 footF: { x: 36, y: 0 }, footB: { x: -36, y: 0 }
 };
 }

 function mkFighter(d, side) {
 return {
 d: d, data: d, side: side, face: side === 0 ? 1 : -1, x: side === 0 ? 470 : 810,
 hp: 140, hpMax: 140, stam: 100, stamMax: 100,
 state: 'idle', st: 0, move: null, hitDone: false,
 combo: 0, comboT: 0, kd: 0, dealt: 0, taken: 0, landed: 0,
 pose: basePose(), flash: 0, ctrl: { l: false, r: false, block: false },
 aiT: 0.4, aiMove: '', aiBlockT: 0, aiSubT: 0.2,
 cdSpecial: 0, atkCd: 0, walk: 0, stunned: 0, fat: 1, subTaps: 0
 };
 }

 var MOVES = {
 jab: { name: 'Jab', dmg: 5.5, stam: 3, range: 155, su: 0.09, ac: 0.06, rc: 0.17, knock: 0.02, sfx: 'punch', pose: 'punch' },
 cross: { name: 'Cross', dmg: 8.0, stam: 4.5, range: 165, su: 0.13, ac: 0.07, rc: 0.23, knock: 0.06, sfx: 'punch', pose: 'punch' },
 kick: { name: 'Kick', dmg: 11.0, stam: 7, range: 195, su: 0.18, ac: 0.09, rc: 0.33, knock: 0.12, sfx: 'kick', pose: 'kick' },
 knee: { name: 'Knee', dmg: 9.0, stam: 6, range: 130, su: 0.12, ac: 0.07, rc: 0.24, knock: 0.05, sfx: 'punch', pose: 'knee' },
 gnp: { name: 'Ground strike', dmg: 6.5, stam: 4, range: 210, su: 0.10, ac: 0.05, rc: 0.20, knock: 0.01, sfx: 'punch', pose: 'gnp' },
 hook: { name: 'Hook', dmg: 9.0, stam: 5, range: 150, su: 0.14, ac: 0.08, rc: 0.26, knock: 0.08, sfx: 'punch', pose: 'punch' },
 upper: { name: 'Uppercut', dmg: 10.5, stam: 6, range: 135, su: 0.15, ac: 0.09, rc: 0.30, knock: 0.14, sfx: 'punch', pose: 'punch' },
 elbow: { name: 'Elbow', dmg: 12.0, stam: 7, range: 120, su: 0.17, ac: 0.10, rc: 0.34, knock: 0.18, sfx: 'punch', pose: 'punch' },
 bodykick: { name: 'Body kick', dmg: 10.0, stam: 7, range: 190, su: 0.16, ac: 0.08, rc: 0.31, knock: 0.06, sfx: 'kick', pose: 'kick' },
 lowkick: { name: 'Leg kick', dmg: 7.0, stam: 5, range: 185, su: 0.13, ac: 0.07, rc: 0.27, knock: 0.04, sfx: 'kick', pose: 'kick' },
 headkick: { name: 'Head kick', dmg: 15.0, stam: 10, range: 200, su: 0.22, ac: 0.13, rc: 0.42, knock: 0.30, sfx: 'kick', pose: 'kick' },
 flyknee: { name: 'Flying knee', dmg: 14.0, stam: 9, range: 170, su: 0.20, ac: 0.12, rc: 0.40, knock: 0.26, sfx: 'kick', pose: 'knee' },
 superman: { name: 'Superman punch', dmg: 13.0, stam: 9, range: 175, su: 0.19, ac: 0.11, rc: 0.38, knock: 0.22, sfx: 'punch', pose: 'punch' },
 spinback: { name: 'Back fist', dmg: 12.5, stam: 8, range: 165, su: 0.18, ac: 0.10, rc: 0.36, knock: 0.20, sfx: 'punch', pose: 'punch' }
 };

 function setState(f, s, dur) {
 f.state = s; f.st = dur || 0; f.hitDone = false;
 }

 function showMsg(txt, dur, big) {
 var el = $('#announce');
 if (!el) return;
 el.innerHTML = '<b>' + esc(txt) + '</b>';
 el.classList.toggle('big', !!big);
 el.classList.add('show');
 G.msgT = dur || 1.2;
 }

 function announce(txt, dur, big) {
 if (!G) return;
 showMsg(txt, dur, big);
 if (window.NET && NET.role === 'host' && NET.connected) {
 netMsgSeq++;
 NET.msg = { txt: txt, dur: dur || 1.2, big: !!big, seq: netMsgSeq };
 }
 }

 // صوت المعلق: صوت صناعي من المتصفح (مش تسجيل ولا تقليد لصوت حد)
 var voiceOn = true, vVoice = null;
 function pickVoice() {
  try {
   var vs = window.speechSynthesis ? window.speechSynthesis.getVoices() : [];
   for (var i = 0; i < vs.length; i++) { if (/en[-_]/i.test(vs[i].lang)) { vVoice = vs[i]; if (/male|daniel|alex|fred|google uk english male/i.test(vs[i].name)) break; } }
  } catch (e) {}
 }
 function speak(t) {
  if (!voiceOn || !window.speechSynthesis) return;
  try {
   if (!vVoice) pickVoice();
   var u = new SpeechSynthesisUtterance(String(t).replace(/^Dana White: /, ''));
   u.lang = 'en-US'; u.rate = 0.94; u.pitch = 0.72; u.volume = 0.95;
   if (vVoice) u.voice = vVoice;
   window.speechSynthesis.cancel();
   window.speechSynthesis.speak(u);
  } catch (e) {}
 }
 if (window.speechSynthesis) { pickVoice(); window.speechSynthesis.onvoiceschanged = pickVoice; }

 // جمل مشهورة للمقاتلين (نص على الشاشة، مش صوت متسجل)
 var CATCH = {
  islam: 'This is my division. I am the champion.',
  khabib: 'I am going to smash your brother.',
  mcgregor: 'We are not here to take part. We are here to take over.',
  jones: 'I am the greatest of all time.',
  silva: 'I am the spider. You are in my web.',
  gsp: 'I am not impressed by your performance.',
  poirier: 'It is a fight. Anything can happen.',
  masvidal: 'Three piece and a soda.',
  diaz: 'I am not surprised, motherf---ers.',
  adesanya: 'I am the last stylebender.',
  pereira: 'Stone hands. I finish fights.',
  strickland: 'I am here to hurt you.',
  usman: 'The Nigerian nightmare never stops.',
  nunes: 'I am the lioness. This is my cage.',
  volkanovski: 'I am the great. I never stop coming.',
  makhachev: 'Wrestling wins fights.'
 };
 function showQuote(f, txt) {
  if (!txt) return;
  announce(f.d.name.split(' ').pop() + ': "' + txt + '"', 2.2, true);
  speak(txt);
 }

 function danaSay(t) { announce('Dana White: ' + t, 1.7); speak('Dana White: ' + t); }

 var DANA = {
  open: ['Let us see who is still standing tonight!', 'This crowd will not sit down all night.', 'Big fight, and nobody came here to lose.'],
  round: ['New round. Tighten the belt.', 'This round decides a lot.', 'Cardio is everything from here.'],
  kd: ['Knockdown! The crowd is on its feet.', 'That changes the whole fight!', 'A shot like that ends fights!'],
  ko: ['That is it! The fight is over.', 'No joke, that is a knockout!', 'The crowd cannot believe it!'],
  sub: ['Tight choke! He tapped!', 'The ground game settles it!']
 };
 function danaPick(k) { var a = DANA[k] || []; return a[Math.floor(Math.random() * a.length)] || ''; }

 function spark(f, kind) {
 var n = kind === 'block' ? 5 : 9;
 for (var i = 0; i < n; i++) {
 G.particles.push({
 x: f.x + (Math.random() * 40 - 10), y: ART.GROUND - 210 + Math.random() * 60,
 vx: (Math.random() - 0.5) * 320, vy: (Math.random() - 0.6) * 260,
 life: 0.32 + Math.random() * 0.2, max: 0.5,
 c: kind === 'block' ? '#8fb4ff' : (Math.random() < 0.5 ? '#ffd24a' : '#ff6a4a')
 });
 }
 }

 /* ================= بدء النزال ================= */
 function startFight(me, opp) {
 cv = $('#cv'); ctx2d = cv.getContext('2d');
 if (ART.preloadPortraits) ART.preloadPortraits([me, opp]);
 G = {
 a: mkFighter(me, 0), b: mkFighter(opp, 1),
 round: 1, clock: ROUND_TIME, t: 0, over: false, phase: 'intro',
 introT: 2.4, timeScale: 1, slowT: 0, shake: 0, hype: 0.3, msgT: 0,
 breakT: 0, result: null, sub: null, particles: [], pending: [],
 last: 0, raf: 0, ended: false
 };
 $('#hudA .hudName b').textContent = me.name;
 $('#hudB .hudName b').textContent = opp.name;
 $('#hudA .hudName i').textContent = overall(me);
 $('#hudB .hudName i').textContent = overall(opp);
 $('#roundNum').textContent = '1';
 $('#subWrap').classList.remove('show');
 show('fight');
 sizeCanvas();
 AU.init(); AU.setHype(0.3);
 announce('ROUND 1', 1.4); danaSay(danaPick('open'));
 setTimeout(function () { var me = G && G.a; if (me) showQuote(me, CATCH[me.d.id]); }, 1800);
 AU.bell(1);
 updateHUD();
 if (!G.raf) G.raf = requestAnimationFrame(loop);
 }

 function sizeCanvas() {
 if (!cv) return;
 cv.width = 1280; cv.height = 720;
 }

 /* ================= الأوامر ================= */
 function act(f, name) {
 if (!G || G.over) return;
 var opp = f === G.a ? G.b : G.a;
 if (f.state === 'ko' || f.state === 'win' || G.phase !== 'fight') return;

 if (G.sub) {
 if (G.sub.att === f && (name === 'grapple' || name === 'punch')) subTap(f);
 else if (G.sub.def === f && (name === 'block' || name === 'dodge')) subEscapeTap(f);
 return;
 }
 if (f.state === 'kd') { if (name === 'dodge') f.st = Math.max(0.7, f.st - 0.4); return; }
 if (f.state === 'attack' || f.state === 'hurt' || f.state === 'dodge' || f.state === 'getup') return;
 if (f.stunned >0) return;

 if (f.state === 'clinch') return actClinch(f, opp, name);
 if (f.state === 'groundTop') return actTop(f, opp, name);
 if (f.state === 'groundBot') return actBot(f, opp, name);
 return actStand(f, opp, name);
 }

 function canThrow(f, cost) { return f.stam >= cost; }

 function actStand(f, opp, name) {
 var dist = Math.abs(f.x - opp.x);

 if (name === 'block') { if (f.state !== 'block') setState(f, 'block'); return; }

 if (name === 'punch' && opp.state === 'kd' && dist < 280) {
 setState(f, 'groundTop'); setState(opp, 'groundBot');
 alignGround(f, opp);
 G.shake = 8; AU.thud(); AU.cheer(0.3);
 return;
 }

 switch (name) {
 case 'punch': {
 var PUN = [MOVES.jab, MOVES.cross, MOVES.hook, MOVES.upper, MOVES.elbow, MOVES.superman];
    var m = PUN[(f.combo || 0) % PUN.length];
 f.combo = (f.combo + 1) % 3; f.comboT = 1.2;
 return startMove(f, m);
 }
 case 'kick': f.kickN = (f.kickN || 0) + 1; return startMove(f, [MOVES.kick, MOVES.bodykick, MOVES.lowkick, MOVES.headkick, MOVES.flyknee, MOVES.spinback][f.kickN % 6]);
 case 'dodge': {
 if (!canThrow(f, 6)) return;
 f.stam -= 6;
 setState(f, 'dodge', 0.42);
 var away = f.x < opp.x ? -1 : 1;
 f.x = clamp(f.x + away * 46, 130, 1150);
 AU.whiff();
 return;
 }
 case 'takedown': return attemptTakedown(f, opp, 0);
 case 'grapple': {
 if (dist < 175) {
 if (f.stam < 6) return;
 f.stam -= 6;
 setState(f, 'clinch'); setState(opp, 'clinch');
 alignClinch(f, opp);
 AU.thud();
 announce('CLINCH', 0.8);
 } else {
 if (f.stam < 4) return;
 f.stam -= 4;
 var toward = opp.x >f.x ? 1 : -1;
 f.x = clamp(f.x + toward * 34, 130, 1150);
 }
 return;
 }
 case 'special': return useSpecial(f, opp);
 }
 }

 function startMove(f, m) {
 if (f.atkCd >0) return;
 if (f.stam < m.stam) { return; }
 f.atkCd = 0.30;
 f.stam = Math.max(0, f.stam - m.stam);
 f.move = m; f.hitDone = false;
 setState(f, 'attack', m.su + m.ac + m.rc);
 AU.whiff();
 }

 function actClinch(f, opp, name) {
 switch (name) {
 case 'punch': return startMove(f, MOVES.knee);
 case 'takedown': return attemptTakedown(f, opp, 0.16);
 case 'grapple': return attemptTakedown(f, opp, 0.10);
 case 'dodge': {
 setState(f, 'idle'); setState(opp, 'idle');
 f.x = clamp(f.x + (f.x < opp.x ? -70 : 70), 130, 1150);
 AU.whiff();
 return;
 }
 case 'special': return useSpecial(f, opp);
 case 'block': return startMove(f, MOVES.knee);
 }
 }

 function actTop(f, opp, name) {
 switch (name) {
 case 'punch': return startMove(f, MOVES.gnp);
 case 'grapple': return startSub(f, opp, 0);
 case 'special': return useSpecial(f, opp);
 case 'block': return;
 case 'dodge': case 'takedown': {
 setState(f, 'idle'); setState(opp, 'idle');
 f.x = clamp(f.x + (f.x < opp.x ? -110 : 110), 130, 1150);
 opp.x = clamp(opp.x + (opp.x < f.x ? -110 : 110), 130, 1150);
 AU.whiff();
 return;
 }
 }
 }

 function actBot(f, opp, name) {
 if (name === 'block') { setState(f, 'groundBot'); f.guard = 1; return; }
 if (name === 'dodge' || name === 'takedown') {
 if (f.stam < 7) return;
 f.stam -= 7;
 var ch = clamp(0.28 + (f.d.stats.gra - opp.d.stats.gra) / 240 + f.stam / 260, 0.12, 0.75);
 if (Math.random() < ch) {
 setState(f, 'idle'); setState(opp, 'idle');
 f.x = clamp(f.x + (f.x < opp.x ? -120 : 120), 130, 1150);
 AU.whiff(); announce('He got back up!', 0.9);
 } else {
 announce('Cannot escape', 0.8);
 }
 return;
 }
 if (name === 'punch' || name === 'grapple') {
 startMove(f, { name: 'Up kick', dmg: 6, stam: 8, range: 200, su: 0.16, ac: 0.08, rc: 0.3, knock: 0.05, sfx: 'kick', pose: 'kick' });
 return;
 }
 if (name === 'special') return useSpecial(f, opp);
 }

 function alignClinch(f, opp) {
 var mid = (f.x + opp.x) / 2;
 f.x = mid + (f.side === 0 ? -52 : 52);
 opp.x = mid + (opp.side === 0 ? -52 : 52);
 }
 function alignGround(f, opp) {
 var mid = (f.x + opp.x) / 2;
 f.x = mid + (f.side === 0 ? -42 : 42);
 opp.x = mid + (opp.side === 0 ? -42 : 42);
 }

 function attemptTakedown(f, opp, bonus) {
 var cost = 12;
 if (f.atkCd >0) return;
 if (f.stam < cost) return;
 f.atkCd = 0.45;
 f.stam -= cost;
 var chance = 0.34 + (f.d.stats.gra - opp.d.stats.gra) / 190
 + (opp.stam < 30 ? 0.16 : 0) - (opp.state === 'block' ? 0.10 : 0)
 + (opp.state === 'dodge' ? -0.22 : 0) + bonus - (opp === G.b ? diff().tdDef * 0.30 : 0);
 chance = clamp(chance, 0.12, 0.88);
 setState(f, 'attack', 0.5);
 f.move = { name: 'Takedown', dmg: 0, stam: 0, range: 260, su: 0.18, ac: 0.08, rc: 0.24, knock: 0, sfx: 'punch', pose: 'shoot' };
 G.pending.push({ t: 0.18, fn: function () {
 if (G.over) return;
 if (Math.random() < chance) {
 setState(f, 'groundTop'); setState(opp, 'groundBot');
 alignGround(f, opp);
 G.shake = 12; AU.thud(); AU.cheer(0.35);
 announce('TAKEDOWN!', 0.9);
 opp.stam = Math.max(0, opp.stam - 5);
 } else {
 setState(f, 'hurt', 0.45);
 f.stam = Math.max(0, f.stam - 6);
 announce('Takedown stuffed!', 0.9);
 AU.boo();
 }
 } });
 }

 /* ================= الحركات المميزة ================= */
 function pickSig(f) {
 var list = (f.d.sig || []).map(function (id) { return { id: id, s: SIGS[id] }; }).filter(function (x) { return x.s; });
 if (!list.length) return null;
 var onGround = (f.state === 'groundTop');
 if (onGround) {
 return list.filter(function (x) { return x.s.kind === 'sub'; })[0] ||
 list.filter(function (x) { return x.s.kind === 'gnp'; })[0] || list[0];
 }
 return list.filter(function (x) { return ['strike', 'kick', 'buff', 'takedown'].indexOf(x.s.kind) >= 0; })[0] || list[0];
 }

 function useSpecial(f, opp) {
 if (f.cdSpecial >0) return;
 var pick = pickSig(f);
 if (!pick) return;
 var s = pick.s;
 if (f.stam < s.stam) return;
 f.cdSpecial = 7;

 if (s.kind === 'buff') {
 f.stam = clamp(f.stam + s.heal, 0, f.stamMax);
 announce(s.name + '!', 1.2, true);
 AU.cheer(0.5);
 return;
 }
 if (s.kind === 'takedown') {
 f.stam -= s.stam;
 attemptTakedown(f, opp, 0.22);
 announce(s.name + '!', 1.1, true);
 return;
 }
 if (s.kind === 'sub') {
 if (f.state === 'groundTop') {
 f.stam -= s.stam;
 startSub(f, opp, s.bonus || 0);
 announce(s.name + '!', 1.1, true);
 } else {
 f.stam -= Math.max(0, s.stam - 4);
 attemptTakedown(f, opp, 0.30);
 announce(s.name + ' (after the ground)', 1.1, true);
 }
 return;
 }
 if (s.kind === 'gnp') {
 if (f.state === 'groundTop') {
 f.stam -= s.stam;
 startMove(f, { name: s.name, dmg: s.dmg, stam: 0, range: 220, su: 0.12, ac: 0.06, rc: 0.24, knock: 0.03, sfx: 'punch', pose: 'gnp' });
 announce(s.name + '!', 1.0, true);
 } else {
 f.stam -= Math.max(0, s.stam - 3);
 attemptTakedown(f, opp, 0.26);
 announce(s.name + ' (after the ground)', 1.0, true);
 }
 return;
 }
 f.stam -= s.stam;
 var m = {
 name: s.name, dmg: s.dmg || 12, stam: 0, range: s.range || 170,
 su: s.startup || 0.16, ac: 0.08, rc: s.rec || 0.34,
 knock: s.knock || 0.10, sfx: s.kind === 'kick' ? 'kick' : 'punch', pose: s.kind === 'kick' ? 'kick' : 'punch',
 stun: s.stun, stamDmg: s.stamDmg
 };
 startMove(f, m);
 announce(s.name + '!', 1.0, true);
 }

 /* ================= الاستSlam ================= */
 function startSub(att, def, bonus) {
 if (att.stam < 8) return;
 att.stam -= 8;
 G.sub = { att: att, def: def, meter: 20, t: 5.4, bonus: bonus || 0 };
 setState(att, 'sub'); setState(def, 'subbed');
 AU.sub(); announce('CHOKE!', 1.0, true);
 $('#subWrap').classList.add('show');
 $('#subTitle').textContent = 'CHOKE! ' + (att === G.a ? 'Tap GRAPPLE fast' : 'Tap BLOCK to escape');
 $('#subHint').textContent = att === G.a ? 'GRAPPLE = tighten the choke' : 'BLOCK = fight it';
 }

 function subTap(f) {
 var s = G.sub; if (!s || s.att !== f) return;
 s.meter += 6.5 + f.d.stats.gra / 10 + s.bonus * 22;
 AU.tap();
 if (s.meter >= 100) finish('SUB', f);
 }
 function subEscapeTap(f) {
 var s = G.sub; if (!s || s.def !== f) return;
 s.meter -= 6 + f.d.stats.gra / 12;
 if (s.meter <= 0) endSub();
 }
 function endSub() {
 if (!G.sub) return;
 var s = G.sub; G.sub = null;
 $('#subWrap').classList.remove('show');
 if (s.att.state === 'sub') setState(s.att, 'groundTop');
 if (s.def.state === 'subbed') setState(s.def, 'groundBot');
 announce('He escaped the choke!', 1.0);
 AU.cheer(0.4);
 }

 /* ================= الSTRIKEات ================= */
 function resolveHit(f, opp, m) {
 var dist = Math.abs(f.x - opp.x);
 if (dist >m.range) { AU.whiff(); return; }
 if (opp.state === 'dodge' && opp.st >0.06) { AU.whiff(); announce('DODGED!', 0.7); return; }

 var st = f.d.stats, ost = opp.d.stats;
 var stamK = 0.55 + 0.45 * clamp(f.stam / 55, 0, 1);
 var dmg = (m.dmg || 0) * (0.72 + st.pow / 190 + st.str / 380) * (1 - ost.chi / 300) * stamK;
 if (f === G.b) dmg *= diff().dmg;

 var guarding = (opp.state === 'block') || (opp.state === 'groundBot' && opp.guard);
 if (guarding) {
 dmg *= opp.state === 'block' ? 0.30 : 0.45;
 opp.stam = Math.max(0, opp.stam - (5 + (m.dmg || 0) * 0.5));
 AU.block(); spark(opp, 'block'); announce('BLOCKED!', 0.6);
 } else {
 if (m.sfx === 'kick') AU.kick(1 + dmg / 14); else AU.punch(1 + dmg / 12);
 spark(opp, 'hit');
 opp.flash = 1;
 if (m.stun) { opp.stunned = m.stun; setState(opp, 'hurt', m.stun); }
 else setState(opp, 'hurt', 0.18 + Math.min(0.25, dmg / 60));
 }

 if (m.stamDmg) opp.stam = Math.max(0, opp.stam - m.stamDmg);

 opp.hp = Math.max(0, opp.hp - dmg);
 opp.taken += dmg; f.dealt += dmg; f.landed++;
 if (dmg >0) G.shake = Math.min(22, 4 + dmg * 1.1);
 if (dmg >9) { AU.cheer(0.25 + dmg / 40); G.hype = Math.min(1, G.hype + 0.08); }

 if (opp.hp <= 0) { finish('KO', f); return; }

 var kchance = (m.knock || 0) * (1 - ost.chi / 170) * (opp.stam < 30 ? 1.6 : 1) + (dmg >13 ? 0.12 : 0);
 if (!guarding && Math.random() < kchance) knockdown(opp, f);
 }

 function knockdown(opp, att) {
 opp.kd++;
 setState(opp, 'kd', 2.8);
 opp.stam = Math.max(0, opp.stam - 14);
 G.shake = 20; G.slowT = 0.55;
 AU.thud(); AU.cheer(0.65);
 announce('KNOCKDOWN!', 1.2, true); danaSay(danaPick('kd'));
 if (opp.kd >= 3) finish('TKO', att);
 }

 /* ================= إنهاء النزال ================= */
 function finish(method, winner) {
 if (G.over) return;
 if (window.NET && NET.role === 'guest' && !NET.applying) return;
 G.over = true; G.phase = 'over';
 if (window.NET && NET.role === 'host' && NET.connected) NET.sendEnd(method, winner.side);
 G.result = { method: method, winner: winner.side, round: G.round, time: ROUND_TIME - G.clock };
 var loser = winner === G.a ? G.b : G.a;
 setState(loser, 'ko');
 setState(winner, 'win');
 if (G.sub) { G.sub = null; $('#subWrap').classList.remove('show'); }
 G.timeScale = 0.32; G.slowT = 1.6; G.shake = 26;
 if (method === 'SUB') { AU.sub(); announce('TAPPED! ' + winner.d.name, 2.2, true); danaSay(danaPick('sub')); }
 else if (method === 'KO') { AU.ko(); announce('KNOCKOUT!', 2.2, true); danaSay(danaPick('ko')); }
 else if (method === 'TKO') { AU.ko(); announce('TKO!', 2.2, true); }
 else { AU.bell(1); announce('DECISION', 2.0, true); }
 setTimeout(showResult, 2400);
 }

 function decision() {
 var a = G.a, b = G.b;
 var sa = a.dealt + a.kd * 12 - a.taken * 0.35;
 var sb = b.dealt + b.kd * 12 - b.taken * 0.35;
 finish('DEC', sa >= sb ? a : b);
 }
 /* ================= التحديث ================= */
 function update(dt) {
 G.t += dt;

 if (G.msgT >0) { G.msgT -= dt; if (G.msgT <= 0) $('#announce').classList.remove('show'); }
 G.shake *= Math.pow(0.0015, dt);
 if (G.shake < 0.4) G.shake = 0;
 if (G.slowT >0) { G.slowT -= dt; if (G.slowT <= 0) G.timeScale = 1; }

 for (var i = G.pending.length - 1; i >= 0; i--) {
 G.pending[i].t -= dt;
 if (G.pending[i].t <= 0) { var fn = G.pending[i].fn; G.pending.splice(i, 1); fn(); }
 }
 for (var p = G.particles.length - 1; p >= 0; p--) {
 var q = G.particles[p];
 q.life -= dt; q.x += q.vx * dt; q.y += q.vy * dt; q.vy += 900 * dt;
 if (q.life <= 0) G.particles.splice(p, 1);
 }

 if (G.phase === 'intro') {
 G.introT -= dt;
 if (G.introT <= 0) { G.phase = 'fight'; announce('FIGHT!', 0.9, true); AU.bell(1); }
 poseFighter(G.a, G.b, dt); poseFighter(G.b, G.a, dt);
 updateHUD();
 return;
 }
 if (G.phase === 'break') {
 G.breakT -= dt;
 if (G.breakT <= 0) nextRound();
 poseFighter(G.a, G.b, dt); poseFighter(G.b, G.a, dt);
 return;
 }

 if (G.phase === 'fight') {
 G.clock -= dt;
 if (G.clock <= 0) { G.clock = 0; endRound(); }
 else {
 if (window.NET && NET.role === 'host') netDrive(G.b, G.a, dt); else aiUpdate(G.b, G.a, dt);
 updateFighter(G.a, G.b, dt);
 updateFighter(G.b, G.a, dt);
 updateSub(dt);
 separate();
 if (G.clinchT >0) {
 G.clinchT -= dt;
 if (G.clinchT <= 0 && G.a.state === 'clinch') {
 setState(G.a, 'idle'); setState(G.b, 'idle');
 G.a.x = clamp(G.a.x + (G.a.x < G.b.x ? -80 : 80), 130, 1150);
 announce('BREAK', 0.8);
 }
 }
 }
 }

 poseFighter(G.a, G.b, dt);
 poseFighter(G.b, G.a, dt);
 updateHUD();
 }

 function updateFighter(f, opp, dt) {
 f.st -= dt;
 f.flash = Math.max(0, f.flash - dt * 3.5);
 f.cdSpecial = Math.max(0, f.cdSpecial - dt);
 f.atkCd = Math.max(0, f.atkCd - dt);
 f.stunned = Math.max(0, f.stunned - dt);
 f.comboT -= dt; if (f.comboT <= 0) f.combo = 0;

 // CARDIO
 var car = f.d.stats.car / 80;
 var regen = 0;
 if (f.state === 'idle') regen = 19 * f.fat * car;
 else if (f.state === 'walk') regen = 12 * f.fat * car;
 else if (f.state === 'block') regen = 8 * f.fat * car;
 else if (f.state === 'clinch') regen = 2.5 * f.fat * car;
 else if (f.state === 'groundTop') regen = 3.4 * f.fat * car;
 else if (f.state === 'groundBot') regen = 4.4 * f.fat * car;
 else if (f.state === 'kd') regen = 5 * f.fat * car;
 f.stam = clamp(f.stam + regen * dt, 0, f.stamMax);

 switch (f.state) {
 case 'idle':
 case 'walk':
 case 'block': {
 // الBLOCK
 if (f.ctrl.block) { if (f.state !== 'block') f.state = 'block'; }
 else if (f.state === 'block') f.state = 'idle';
 var dir = ((f.ctrl.r || f.ctrl.right) ? 1 : 0) - ((f.ctrl.l || f.ctrl.left) ? 1 : 0);
 var speed = 300 * (f.stam >25 ? 1 : 0.72) * (f.state === 'block' ? 0.34 : 1);
 if (dir) {
 f.x += dir * speed * dt;
 f.walk += dt * 9;
 if (f.state === 'idle') f.state = 'walk';
 } else if (f.state === 'walk') f.state = 'idle';
 break;
 }
 case 'attack': {
 var m = f.move || MOVES.jab;
 var total = m.su + m.ac + m.rc;
 var el = total - f.st;
 if (!f.hitDone && el >= m.su) {
 f.hitDone = true;
 if (m.name !== 'Takedown') resolveHit(f, opp, m);
 }
 if (f.st <= 0) { f.state = 'idle'; f.st = 0; f.move = null; }
 break;
 }
 case 'hurt': if (f.st <= 0) f.state = 'idle'; break;
 case 'dodge': if (f.st <= 0) f.state = 'idle'; break;
 case 'getup': if (f.st <= 0) f.state = 'idle'; break;
 case 'kd': if (f.st <= 0) { f.state = 'idle'; f.stam = Math.max(0, f.stam - 6); } break;
 case 'groundBot': f.guard = f.ctrl.block ? 1 : 0; break;
 }

 if (f.state === 'ko') f.hp = 0;
 }

 function separate() {
 var a = G.a, b = G.b;
 var min = 96;
 if (a.state === 'clinch' || b.state === 'clinch') min = 104;
 if (a.state === 'groundTop' || b.state === 'groundTop' || a.state === 'sub' || b.state === 'sub' || a.state === 'subbed' || b.state === 'subbed') min = 84;
 if (a.state === 'kd' || b.state === 'kd') min = 78;
 var d = b.x - a.x;
 if (Math.abs(d) < min) {
 var sgn = d < 0 ? -1 : 1;
 var push = (min - Math.abs(d)) / 2 * sgn;
 a.x -= push; b.x += push;
 }
 a.x = clamp(a.x, 130, 1150); b.x = clamp(b.x, 130, 1150);
 a.face = a.x <= b.x ? 1 : -1;
 b.face = b.x >= a.x ? 1 : -1;
 }

 function updateSub(dt) {
 if (!G.sub) return;
 var s = G.sub;
 s.t -= dt;
 $('#subFill').style.width = clamp(s.meter, 0, 100) + '%';
 if (s.meter >= 100) return finish('SUB', s.att);
 if (s.t <= 0) return endSub();
 }

 function endRound() {
 AU.bell(2);
 if (G.round >= ROUNDS) return decision();
 G.phase = 'break'; G.breakT = 4.2;
 announce('End of round ' + G.round, 2.2, true);
 if (G.sub) { G.sub = null; $('#subWrap').classList.remove('show'); }
 [G.a, G.b].forEach(function (f) {
 if (f.state === 'ko') return;
 setState(f, 'idle');
 f.stam = clamp(f.stam + 26, 0, f.stamMax);
 f.hp = clamp(f.hp + 3, 1, f.hpMax);
 f.ctrl.l = f.ctrl.r = f.ctrl.block = false;
 });
 }

 function nextRound() {
 G.round++;
 G.clock = ROUND_TIME;
 G.phase = 'intro'; G.introT = 2.0;
 G.a.x = 470; G.b.x = 810;
 G.a.fat = Math.max(0.70, 1 - 0.09 * (G.round - 1));
 G.b.fat = Math.max(0.70, 1 - 0.09 * (G.round - 1));
 announce('Round ' + G.round, 1.4); danaSay(danaPick('round'));
 AU.bell(1);
 }

 /* ================= الذكاء الاصطناعي ================= */
 function aiUpdate(f, opp, dt) {
 f.ctrl.l = f.ctrl.r = false;
 f.aiT -= dt;
 if (f.aiBlockT >0) { f.aiBlockT -= dt; f.ctrl.block = true; } else f.ctrl.block = false;

 if (G.sub) {
 f.aiSubT -= dt;
 if (f.aiSubT <= 0) {
 f.aiSubT = 0.15 + Math.random() * 0.13;
 if (G.sub.att === f) subTap(f);
 else if (G.sub.def === f) subEscapeTap(f);
 }
 return;
 }
 if (f.state === 'kd') { if (Math.random() < 0.35) act(f, 'dodge'); return; }
 if (f.state === 'groundBot') {
 if (f.aiT >0) { f.ctrl.block = Math.random() < 0.5; return; }
 f.aiT = 0.45 + Math.random() * 0.4;
 if (f.stam >25 && Math.random() < 0.5) return act(f, 'dodge');
 f.ctrl.block = true; f.aiBlockT = 0.5;
 return;
 }
 if (f.state === 'groundTop') {
 if (f.aiT >0) return;
 f.aiT = 0.5 + Math.random() * 0.4;
 if (f.stam >30 && Math.random() < 0.34) return act(f, 'grapple');
 if (f.cdSpecial <= 0 && Math.random() < 0.3) return act(f, 'special');
 return act(f, 'punch');
 }
 if (f.state === 'clinch') {
 if (f.aiT >0) return;
 f.aiT = 0.5 + Math.random() * 0.35;
 if (Math.random() < 0.45) return act(f, 'takedown');
 return act(f, 'punch');
 }
 if (f.state !== 'idle' && f.state !== 'walk' && f.state !== 'block') return;

 var dist = Math.abs(f.x - opp.x);
 var toward = opp.x >f.x ? 'r' : 'l';

 var D = diff();
 if (f.aiT >0) {
 if (f.aiMove === 'approach' && dist >150) f.ctrl[toward] = true;
 return;
 }
 f.aiT = (0.20 + Math.random() * 0.22) * (0.6 / D.speed);
 f.aiMove = '';
 var st = f.d.stats;

 // دفاع لما Opponent بيرمي
 if (opp.state === 'attack' && dist < 230 && Math.random() < D.block + st.chi / 900) {
 f.aiBlockT = 0.26; return;
 }
 if (opp.state === 'attack' && dist < 210 && f.stam > 20 && Math.random() < D.dodge) { return act(f, 'dodge'); }
 if (dist >240) { f.aiMove = 'approach'; return; }
 if (dist >165) {
 if (Math.random() < 0.32 && f.stam >25) return act(f, 'kick');
 f.aiMove = 'approach'; return;
 }
 var r = Math.random();
 if (f.stam < 28 && st.gra >74 && r < 0.45) return act(f, 'takedown');
 if (r < 0.42 * D.aggr) return act(f, 'punch');
 if (r < 0.66) return act(f, 'kick');
 if (r < 0.78 && st.gra >72) return act(f, 'grapple');
 if (r < 0.90 && st.gra >70) return act(f, 'takedown');
 if (f.cdSpecial <= 0) return act(f, 'special');
 act(f, 'punch');
 }

 /* ================= أوضاع الجسم ================= */
 function mixPose(P, T, k) {
 P.lean = lerp(P.lean, T.lean, k);
 P.headTilt = lerp(P.headTilt, T.headTilt || 0, k);
 P.rot = lerp(P.rot, T.rot || 0, k);
 P.yOff = lerp(P.yOff, T.yOff || 0, k);
 P.handF.x = lerp(P.handF.x, T.handF.x, k); P.handF.y = lerp(P.handF.y, T.handF.y, k);
 P.handB.x = lerp(P.handB.x, T.handB.x, k); P.handB.y = lerp(P.handB.y, T.handB.y, k);
 P.footF.x = lerp(P.footF.x, T.footF.x, k); P.footF.y = lerp(P.footF.y, T.footF.y, k);
 P.footB.x = lerp(P.footB.x, T.footB.x, k); P.footB.y = lerp(P.footB.y, T.footB.y, k);
 }

 function poseFighter(f, opp, dt) {
 var T = basePose();
 var t = G.t, w = Math.sin(t * 4.2 + f.side);
 T.lean = 0.13; T.headTilt = 0;
 T.handF = { x: 30, y: -16 + w * 2.5 };
 T.handB = { x: 15, y: -22 + w * 2 };
 T.footF = { x: 36, y: 0 };
 T.footB = { x: -36, y: 0 };

 if (f.state === 'walk') {
 var sw = Math.sin(f.walk) * 20;
 T.footF.x = 36 + sw; T.footB.x = -36 - sw;
 T.yOff = -Math.abs(Math.cos(f.walk)) * 3;
 } else if (f.state === 'block') {
 T.lean = 0.22; T.yOff = 5;
 T.handF = { x: 46, y: -44 }; T.handB = { x: 34, y: -30 };
 T.footF = { x: 30, y: 0 }; T.footB = { x: -40, y: 0 };
 } else if (f.state === 'attack') {
 var m = f.move || MOVES.jab;
 var total = m.su + m.ac + m.rc;
 var el = total - f.st;
 var s1 = m.su / total, s2 = (m.su + m.ac) / total;
 var k = el <= m.su ? (el / Math.max(0.001, m.su)) * 0.35
 : el <= m.su + m.ac ? 1
 : Math.max(0, 1 - (el - m.su - m.ac) / Math.max(0.001, m.rc));
 if (m.pose === 'kick') {
 T.lean = -0.12 - k * 0.1;
 T.footF = { x: 36 + k * 96, y: -k * 118 };
 T.handF = { x: 18, y: -30 }; T.handB = { x: -8, y: -46 };
 T.footB = { x: -30, y: 0 };
 } else if (m.pose === 'knee') {
 T.lean = 0.28;
 T.footF = { x: 34 + k * 30, y: -k * 74 };
 T.handF = { x: 56 + k * 16, y: -40 };
 T.handB = { x: 40, y: -34 };
 } else if (m.pose === 'gnp') {
 T.lean = 0.5 + k * 0.35; T.yOff = 34;
 T.handF = { x: 40 + k * 40, y: -6 + k * 54 };
 T.handB = { x: 20, y: -20 };
 T.footF = { x: 60, y: 10 }; T.footB = { x: -70, y: 6 };
 } else if (m.pose === 'shoot') {
 T.lean = 0.45 + k * 0.3; T.yOff = 18 + k * 16;
 T.handF = { x: 60 + k * 40, y: -10 + k * 30 };
 T.handB = { x: 40, y: 0 };
 T.footF = { x: 20 + k * 40, y: 0 }; T.footB = { x: -60, y: 0 };
 } else {
 T.lean = 0.13 + k * 0.16;
 T.handF = { x: 30 + k * 116, y: -16 + k * 6 };
 T.handB = { x: 12, y: -24 };
 T.footF = { x: 36 + k * 12, y: 0 };
 T.footB = { x: -38, y: 0 };
 }
 } else if (f.state === 'hurt') {
 T.lean = -0.30; T.headTilt = -0.35;
 T.handF = { x: 16, y: 6 }; T.handB = { x: 2, y: 0 };
 T.yOff = 4;
 } else if (f.state === 'dodge') {
 T.lean = -0.34; T.yOff = 8;
 T.handF = { x: 20, y: -8 }; T.handB = { x: 6, y: -14 };
 T.footF = { x: 26, y: 0 }; T.footB = { x: -50, y: 0 };
 } else if (f.state === 'kd') {
 T.rot = -1.35; T.yOff = 118; T.lean = 0.2;
 T.handF = { x: 40, y: -10 }; T.handB = { x: 20, y: 10 };
 T.footF = { x: 30, y: -20 }; T.footB = { x: -10, y: -40 };
 } else if (f.state === 'clinch') {
 T.lean = 0.34; T.yOff = 4;
 T.handF = { x: 96, y: -34 }; T.handB = { x: 86, y: -14 };
 T.footF = { x: 44, y: 0 }; T.footB = { x: -44, y: 0 };
 } else if (f.state === 'groundTop') {
 T.yOff = 96; T.lean = 0.85;
 T.handF = { x: 70, y: -10 }; T.handB = { x: 46, y: 6 };
 T.footF = { x: 84, y: 26 }; T.footB = { x: -30, y: 20 };
 } else if (f.state === 'groundBot' || f.state === 'subbed') {
 T.rot = -1.30; T.yOff = 150; T.lean = 0.1;
 T.handF = { x: 30, y: -30 }; T.handB = { x: 10, y: -10 };
 T.footF = { x: 50, y: -10 }; T.footB = { x: 10, y: -40 };
 } else if (f.state === 'sub') {
 T.rot = 0.15; T.yOff = 110; T.lean = 0.95;
 T.handF = { x: 54, y: -46 }; T.handB = { x: 40, y: -30 };
 T.footF = { x: 70, y: 20 }; T.footB = { x: -30, y: 16 };
 } else if (f.state === 'ko') {
 T.rot = -1.55; T.yOff = 168; T.lean = 0.05;
 T.handF = { x: 60, y: 10 }; T.handB = { x: 30, y: 20 };
 T.footF = { x: 40, y: 0 }; T.footB = { x: 10, y: -20 };
 } else if (f.state === 'win') {
 T.lean = -0.06;
 T.handF = { x: 34, y: -128 + w * 5 }; T.handB = { x: 14, y: -120 - w * 5 };
 T.footF = { x: 40, y: 0 }; T.footB = { x: -40, y: 0 };
 }

 var k2 = 1 - Math.exp(-dt * 16);
 mixPose(f.pose, T, k2);
 }

 /* ================= الرسم ================= */
 function drawFrame() {
 var ctx = ctx2d;
 if (!ctx) return;
 var cssW = cv.clientWidth || 1280;
 var zoom = clamp(1.9 - (cssW - 380) / 900, 1, 1.9);
 var mid = (G.a.x + G.b.x) / 2;
 var vw = 1280 / zoom, vh = 720 / zoom;
 var camX = clamp(mid - vw / 2, 0, 1280 - vw);
 var camY = clamp(380 - vh / 2, 0, 720 - vh);
 var sx = (Math.random() - 0.5) * G.shake, sy = (Math.random() - 0.5) * G.shake;

 ctx.setTransform(1, 0, 0, 1, 0, 0);
 ctx.clearRect(0, 0, 1280, 720);
 ctx.setTransform(zoom, 0, 0, zoom, -camX * zoom + sx, -camY * zoom + sy);

 ART.drawArena(ctx, G.t, G.hype);
 ART.shadow(ctx, G.a.x, ART.GROUND + 6, 74, 0.42);
 ART.shadow(ctx, G.b.x, ART.GROUND + 6, 74, 0.42);

 // اللي على الأرض بيتـرسم الأول
 var order = [G.a, G.b].sort(function (x, y) { return (y.pose.yOff || 0) - (x.pose.yOff || 0); });
 order.forEach(function (f) { ART.drawFighter(ctx, f); });

 for (var i = 0; i < G.particles.length; i++) {
 var q = G.particles[i];
 ctx.globalAlpha = clamp(q.life / q.max, 0, 1);
 ctx.fillStyle = q.c;
 ctx.beginPath(); ctx.arc(q.x, q.y, 3.4, 0, 6.3); ctx.fill();
 }
 ctx.globalAlpha = 1;

 // وميض الSTRIKEة
 [G.a, G.b].forEach(function (f) {
 if (f.flash >0.05) {
 ctx.globalAlpha = f.flash * 0.25;
 ctx.fillStyle = '#fff';
 ctx.beginPath(); ctx.arc(f.x + 10, ART.GROUND - 250, 46, 0, 6.3); ctx.fill();
 ctx.globalAlpha = 1;
 }
 });
 }

 function mmss(s) {
 s = Math.max(0, Math.ceil(s));
 var m = Math.floor(s / 60), r = s % 60;
 return m + ':' + (r < 10 ? '0' : '') + r;
 }

 function updateHUD() {
 var a = G.a, b = G.b;
 $('#hudA .bar.hp i').style.width = clamp(a.hp / a.hpMax * 100, 0, 100) + '%';
 $('#hudA .bar.st i').style.width = clamp(a.stam, 0, 100) + '%';
 $('#hudB .bar.hp i').style.width = clamp(b.hp / b.hpMax * 100, 0, 100) + '%';
 $('#hudB .bar.st i').style.width = clamp(b.stam, 0, 100) + '%';
 $('#clock').textContent = mmss(G.clock);
 $('#clock').classList.toggle('low', G.clock <= 15);
 $('#roundNum').textContent = G.round;
 }

 /* ================= اللوب ================= */
 function loop(ts) {
 if (!G) return;
 var now = ts / 1000;
 if (!G.last) G.last = now;
 var raw = Math.min(0.05, Math.max(0, now - G.last));
 G.last = now;
 if (window.NET && NET.role === 'guest') netGuestTick(raw);
 else update(raw * G.timeScale);
 drawFrame();
 if (window.NET && NET.role === 'host') netPublish();
 if (window.NET && NET.role === 'guest' && G.a) NET.pump(G.a.ctrl);
 G.raf = requestAnimationFrame(loop);
 }

 /* ================= شاشة النتيجة ================= */
 var METHOD = { KO: 'STRIKE, knockout', TKO: 'TKO after knockdowns', SUB: 'Submission by choke', DEC: 'DECISION' };

 function showResult() {
 if (!G || !G.result) return;
 if (G.raf) { cancelAnimationFrame(G.raf); G.raf = 0; }
 var r = G.result, win = r.winner === 0;
 var me = G.a.d, opp = G.b.d;
 var earn = win
 ? 120 + (r.method !== 'DEC' ? 70 : 0) + Math.round(overall(opp) * 0.9) + (overall(opp) >overall(me) ? 60 : 0)
 : 45;
 S.coins += earn;
 if (win) S.wins++; else S.losses++;
 saveAll();

 var winName = r.winner === 0 ? me.name : opp.name;
 $('#resBadge').textContent = win ? 'WIN' : 'LOSS';
 $('#resTitle').textContent = win ? 'YOU WIN!' : 'You lost';
 $('#resName').textContent = winName;
 $('#resMeta').textContent = METHOD[r.method] + ' · Round ' + r.round + ' · ' + mmss(r.time) + ' Round';
 $('#resCoins').textContent = '+' + earn + ' ';
 $('#coins').textContent = S.coins;
 var note = 'Record: ' + S.wins + ' W · ' + S.losses + ' Loss.';
 if (win && S.wins === 3) note += ' You unlocked the secret boss in the roster.';
 $('#resNote').textContent = note;
 show('result');
 AU.cheer(win ? 0.8 : 0.2);
 }

 /* ================= الإدخال ================= */
 var KEYMAP = {
 ArrowLeft: 'left', KeyA: 'left', ArrowRight: 'right', KeyD: 'right',
 ArrowDown: 'dodge', KeyS: 'dodge', Space: 'block', KeyL: 'block',
 KeyJ: 'punch', KeyX: 'punch', KeyK: 'kick', KeyC: 'kick',
 KeyU: 'takedown', KeyZ: 'takedown', KeyI: 'grapple', KeyV: 'grapple',
 KeyO: 'special', KeyB: 'special'
 };

 function press(name, down) {
 if (!G || cur !== 'fight' || G.over) return;
 var f = G.a;
 if (name === 'left' || name === 'right') { f.ctrl[name] = down; return; }
 if (name === 'block') {
 f.ctrl.block = down;
 if (window.NET && NET.role === 'guest') return;
 if (down) act(f, 'block');
 return;
 }
 if (window.NET && NET.role === 'guest') { NET.input(name, down); return; }
 if (down) act(f, name);
 }

 window.addEventListener('keydown', function (e) {
 var name = KEYMAP[e.code] || KEYMAP[e.key];
 if (!name) return;
 if (cur === 'fight') { e.preventDefault(); AU.init(); }
 if (e.repeat) return;
 press(name, true);
 }, { passive: false });

 window.addEventListener('keyup', function (e) {
 var name = KEYMAP[e.code] || KEYMAP[e.key];
 if (!name) return;
 if (cur === 'fight') e.preventDefault();
 press(name, false);
 }, { passive: false });

 function bindPad() {
 $$('#pad .pbtn').forEach(function (b) {
 var name = b.getAttribute('data-act');
 var down = function (e) {
 e.preventDefault(); AU.init();
 try { b.setPointerCapture(e.pointerId); } catch (_) {}
 b.classList.add('on');
 press(name, true);
 };
 var up = function (e) {
 if (e) e.preventDefault();
 b.classList.remove('on');
 if (name === 'block') press(name, false);
 };
 b.addEventListener('pointerdown', down);
 b.addEventListener('pointerup', up);
 b.addEventListener('pointercancel', up);
 b.addEventListener('lostpointercapture', up);
 b.addEventListener('contextmenu', function (e) { e.preventDefault(); });
 });
 }

 /* جويستيك الحركة: اسحب شمال/يمين وامشي، سيب ترجع تقف */
 var stickReset = function () {};
 function bindStick() {
 var stick = $('#stick'), knob = $('#stickKnob');
 if (!stick || !knob) return;
 var pid = null, R = 44, dead = 8;
 function place(dx, dy) { knob.style.transform = 'translate(' + dx + 'px,' + dy + 'px)'; }
 function track(e) {
 var r = stick.getBoundingClientRect();
 var dx = e.clientX - (r.left + r.width / 2), dy = e.clientY - (r.top + r.height / 2);
 var len = Math.sqrt(dx * dx + dy * dy) || 1, k = len > R ? R / len : 1;
 place(Math.round(dx * k), Math.round(dy * k));
 var f = G && G.a;
 if (!f) return;
 f.ctrl.left = dx < -dead;
 f.ctrl.right = dx > dead;
 }
 stickReset = function () {
 pid = null; place(0, 0); stick.classList.remove('on');
 if (G && G.a) { G.a.ctrl.left = false; G.a.ctrl.right = false; }
 };
 stick.addEventListener('pointerdown', function (e) {
 e.preventDefault(); AU.init(); pid = e.pointerId;
 try { stick.setPointerCapture(e.pointerId); } catch (_) {}
 stick.classList.add('on'); track(e);
 });
 stick.addEventListener('pointermove', function (e) {
 if (pid === null || e.pointerId !== pid) return;
 e.preventDefault(); track(e);
 });
 ['pointerup', 'pointercancel', 'lostpointercapture'].forEach(function (t) {
 stick.addEventListener(t, function (e) {
 if (pid !== null && e.pointerId !== pid) return;
 stickReset();
 });
 });
 stick.addEventListener('contextmenu', function (e) { e.preventDefault(); });
 }

 /* ================= أونلاين ================= */
 var netMsgSeq = 0, netLastMsg = 0;

 function packF(f) {
 var p = f.pose;
 return [Math.round(f.x), Math.round(f.hp * 10) / 10, Math.round(f.stam * 10) / 10, f.state,
 Math.round(f.st * 100) / 100, Math.round(f.flash * 100) / 100, Math.round(f.walk * 100) / 100,
 f.kd, Math.round(f.fat * 100) / 100,
 Math.round(p.lean * 1000) / 1000, Math.round(p.headTilt * 1000) / 1000, Math.round(p.rot * 1000) / 1000,
 Math.round(p.scale * 1000) / 1000, Math.round(p.yOff),
 Math.round(p.handF.x), Math.round(p.handF.y), Math.round(p.handB.x), Math.round(p.handB.y),
 Math.round(p.footF.x), Math.round(p.footF.y), Math.round(p.footB.x), Math.round(p.footB.y)];
 }

 function netPublish() {
 var N = window.NET;
 if (!N || !G || !N.connected) return;
 var now = performance.now();
 if (now - (N.lastPub || 0) < 62) return;
 N.lastPub = now;
 var sub = null;
 if (G.sub) sub = { att: G.sub.att === G.a ? 0 : 1, m: Math.round(G.sub.meter), t: Math.round(G.sub.t * 10) / 10 };
 var msg = null;
 if (N.msg && N.msg.seq !== N.lastSentMsg) { N.lastSentMsg = N.msg.seq; msg = N.msg; }
 N.conn.send({ t: 's', a: packF(G.a), b: packF(G.b), c: Math.round(G.clock * 10) / 10, r: G.round,
 p: G.phase, o: G.over ? 1 : 0, s: sub, m: msg });
 }

 function lerpTo(cur, target, k) { return cur + (target - cur) * k; }

 function netApplyF(f, d, k) {
 f.hp = d[1]; f.stam = d[2];
 if (f.state !== d[3]) { f.state = d[3]; f.st = d[4]; }
 f.flash = d[5]; f.walk = d[6]; f.kd = d[7]; f.fat = d[8];
 f.x = lerpTo(f.x, d[0], k);
 var p = f.pose;
 p.lean = lerpTo(p.lean, d[9], k); p.headTilt = lerpTo(p.headTilt, d[10], k);
 p.rot = lerpTo(p.rot, d[11], k); p.scale = lerpTo(p.scale, d[12], k); p.yOff = lerpTo(p.yOff, d[13], k);
 p.handF.x = lerpTo(p.handF.x, d[14], k); p.handF.y = lerpTo(p.handF.y, d[15], k);
 p.handB.x = lerpTo(p.handB.x, d[16], k); p.handB.y = lerpTo(p.handB.y, d[17], k);
 p.footF.x = lerpTo(p.footF.x, d[18], k); p.footF.y = lerpTo(p.footF.y, d[19], k);
 p.footB.x = lerpTo(p.footB.x, d[20], k); p.footB.y = lerpTo(p.footB.y, d[21], k);
 }

 function netGuestTick(dt) {
 var N = window.NET;
 if (!G) return;
 if (!N || !N.snap) { updateHUD(); return; }
 var s = N.snap, k = Math.min(1, dt * 18);
 netApplyF(G.a, s.b, k);
 netApplyF(G.b, s.a, k);
 G.clock = s.c; G.round = s.r; G.phase = s.p;
 if (s.m && s.m.seq !== netLastMsg) { netLastMsg = s.m.seq; showMsg(s.m.txt, s.m.dur, s.m.big); }
 if (G.msgT > 0) { G.msgT -= dt; if (G.msgT <= 0) { var el = $('#announce'); if (el) el.classList.remove('show'); } }
 if (s.s) {
 $('#subWrap').classList.add('show');
 $('#subFill').style.width = clamp(s.s.m, 0, 100) + '%';
 var mine = s.s.att === 1;
 $('#subTitle').textContent = 'CHOKE! ' + (mine ? 'Tap GRAPPLE fast' : 'Tap BLOCK to escape');
 $('#subHint').textContent = mine ? 'GRAPPLE = tighten the choke' : 'BLOCK = fight it';
 } else {
 $('#subWrap').classList.remove('show');
 }
 updateHUD();
 }

 function netDrive(f, opp, dt) {
 var N = window.NET;
 var r = N.remote || {};
 f.ctrl.l = !!r.l; f.ctrl.r = !!r.r;
 if (r.b && f.state !== 'block') act(f, 'block');
 f.ctrl.block = !!r.b;
 var q = N.takeActs ? N.takeActs() : [];
 for (var i = 0; i < q.length; i++) act(f, q[i]);
 f.st -= dt;
 f.flash = Math.max(0, f.flash - dt * 3.5);
 f.cdSpecial = Math.max(0, f.cdSpecial - dt);
 f.comboT = Math.max(0, (f.comboT || 0) - dt);
 }

 function renderOnline() {
 var grid = $('#onGrid');
 if (!grid) return;
 if (window.NET && NET.renderPicks) NET.renderPicks();
 var list = ROSTER.filter(function (d) { return owns(d.id); });
 grid.innerHTML = list.map(function (d) {
 var on = window.NET && NET.myPick === d.id;
 return cardHTML(d, on ? 'me' : 'netpick');
 }).join('');
 paintPortraits(grid);
 }

 function startOnline(hostId, guestId) {
 var host = byId(hostId), guest = byId(guestId);
 if (!host || !guest) { toast('That fighter is not in the roster'); return; }
 if (window.NET && NET.role === 'guest') startFight(guest, host);
 else startFight(host, guest);
 }

 function bindOnline() {
 var N = window.NET;
 if (!N) return;
 N.hooks.onStart = function (hostId, guestId) { startOnline(hostId, guestId); };
 N.hooks.onEnd = function (method, side) {
 if (!G) return;
 N.applying = true;
 finish(method, side === 0 ? G.b : G.a);
 N.applying = false;
 };
 N.hooks.onClose = function () {
 if (G && cur === 'fight') {
 if (G.raf) { cancelAnimationFrame(G.raf); G.raf = 0; }
 G = null;
 toast('Opponent left the room');
 show('online');
 }
 };
 N.hooks.onRematch = function () { if (cur === 'result') toast('Host is starting the next fight'); };
 N.hooks.onPick = function () { renderOnline(); };
 N.hooks.onReady = function () { renderOnline(); };
 var st = $('#onStart');
 if (st) st.addEventListener('click', function () {
 if (!N.myPick || !N.oppPick) return;
 N.sendStart(N.myPick, N.oppPick);
 startOnline(N.myPick, N.oppPick);
 });
 N.renderPicks();
 }

 /* ================= التهيئة ================= */
 function init() {
 renderMenu(); renderHelp();
 bindPad();
 bindStick();
 bindOnline();
 $('#coins').textContent = S.coins;
 $('#soundBtn').addEventListener('click', function () {
 AU.init();
 var m = AU.toggle();
 this.textContent = m ? 'Muted' : 'Sound';
 });
 $$('#diffBtns .dbtn').forEach(function (b) {
  b.addEventListener('click', function () {
    S.diff = b.getAttribute('data-diff') || 'normal';
    saveAll(); paintDiff();
  });
 });
 $('#startBtn').addEventListener('click', function () {
 AU.init();
 var me = byId(S.me);
 if (!me || !owns(me.id)) { toast('Pick a fighter you own first'); return; }
 var opp = S.opp ? byId(S.opp) : null;
 if (!opp || opp.id === me.id) {
 var pool = ROSTER.filter(function (d) { return d.id !== me.id; });
 opp = pool[Math.floor(Math.random() * pool.length)];
 }
 startFight(me, opp);
 });
 $('#exitFight').addEventListener('click', function () {
 if (G && G.raf) { cancelAnimationFrame(G.raf); G.raf = 0; }
 G = null;
 if (window.NET && NET.role) { NET.reset(); show('online'); return; }
 show('menu');
 });
 // أول مرة: نعرض CONTROLS
 if (!S.seen) {
 S.seen = 1; saveAll();
 setTimeout(function () {
 if (cur === 'menu') { show('help'); toast('These are the controls. You can come back to them any time'); }
 }, 900);
 }
 show('menu');
 AU.init();
 }

 // للاختبار من بره (بيستخدمه المطوّر، مش بيأثر على اللعب)
 window.__UFC = {
 state: function () { return G; },
 start: function (meId, oppId) { startFight(byId(meId), byId(oppId)); },
 act: function (n) { press(n, true); setTimeout(function () { press(n, false); }, 60); },
 hold: press,
 show: show,
 store: S
 };

 if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', init);
 else init();
})();
