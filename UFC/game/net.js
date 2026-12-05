/* GZ UFC online rooms: a room code, a free public MQTT relay over WebSocket, host-authoritative.
   No account, no server of ours, works from static hosting, and no WebRTC/TURN to fall over. */
(function () {
  var ALPHA = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  var BROKERS = [
    'wss://broker.emqx.io:8084/mqtt',
    'wss://broker.hivemq.com:8884/mqtt',
    'wss://test.mosquitto.org:8081/mqtt'
  ];
  var NET = {
    role: null, code: '', mq: null, broker: 0, connected: false,
    remote: { l: false, r: false, b: false }, acts: [],
    myPick: null, oppPick: null, status: 'idle',
    snap: null, snapAt: 0, lastSend: 0, lastFlag: '', lastIn: 0,
    hooks: {}, timer: 0, pingT: 0
  };
  window.NET = NET;

  function $(s) { return document.querySelector(s); }
  function mkCode() { var s = ''; for (var i = 0; i < 5; i++) s += ALPHA[Math.floor(Math.random() * ALPHA.length)]; return s; }
  function setStatus(txt, cls) {
    NET.status = txt;
    var el = $('#onStatus');
    if (el) { el.textContent = txt; el.className = 'onStatus ' + (cls || ''); }
  }
  function hint(which, txt) { var el = $(which); if (el) el.textContent = txt || ''; }
  function setBtns(state) {
    var c = $('#onCreate'), j = $('#onJoin'), r = $('#onRetry');
    if (c) c.disabled = state !== 'idle';
    if (j) j.disabled = state !== 'idle';
    if (r) r.hidden = state === 'idle';
  }
  function inbox() { return 'gzufc/' + NET.code + (NET.role === 'host' ? '/h' : '/g'); }
  function outbox() { return 'gzufc/' + NET.code + (NET.role === 'host' ? '/g' : '/h'); }

  function cleanup(keepStatus) {
    if (NET.mq) { try { NET.mq.close(); } catch (e) {} }
    NET.mq = null; NET.connected = false;
    NET.remote = { l: false, r: false, b: false }; NET.acts = [];
    NET.myPick = null; NET.oppPick = null; NET.snap = null; NET.lastFlag = '';
    if (NET.timer) { clearTimeout(NET.timer); NET.timer = 0; }
    if (NET.pingT) { clearInterval(NET.pingT); NET.pingT = 0; }
    var g = $('#onGrid'); if (g) g.innerHTML = '';
    var w = $('#onWait'); if (w) w.hidden = true;
    var st = $('#onStart'); if (st) st.hidden = true;
    var cd = $('#onCode'); if (cd) cd.hidden = true;
    if (!keepStatus) { setStatus('Not connected'); setBtns('idle'); hint('#onHostHint', ''); hint('#onJoinHint', ''); }
    if (NET.hooks.onClose) NET.hooks.onClose();
  }

  function fail(msg, hintTxt) {
    setStatus(msg, 'bad');
    setBtns('idle');
    if (hintTxt) hint('#onHostHint', hintTxt);
    cleanup(true);
  }

  function connectBroker(onOpen) {
    var i = NET.broker || 0;
    function attempt() {
      if (i >= BROKERS.length) { return fail('Could not reach a free relay server.', 'Check the connection and press Retry.'); }
      var url = BROKERS[i];
      var mq = new window.MQ(url, 'gz' + Math.random().toString(36).slice(2, 10));
      NET.mq = mq;
      mq.onclose = function () {
        if (NET.connected) { NET.connected = false; setBtns('idle'); setStatus('Relay connection lost. Press Retry.', 'bad'); }
      };
      mq.connect(function () {
        NET.broker = i;
        if (NET.pingT) clearInterval(NET.pingT);
        NET.pingT = setInterval(function () { if (NET.mq) NET.mq.ping(); }, 25000);
        onOpen(mq);
      }, function () {
        i++; NET.broker = i;
        try { mq.close(); } catch (e) {}
        attempt();
      });
    }
    attempt();
  }

  function send(msg) {
    if (!NET.mq) return;
    try { NET.mq.pub(outbox(), JSON.stringify(msg)); } catch (e) {}
  }

  function onData(raw) {
    var d;
    try { d = JSON.parse(raw); } catch (e) { return; }
    if (!d || !d.t) return;
    NET.lastIn = Date.now();
    if (d.t === 'hello') {
      if (NET.role === 'host' && !NET.connected) {
        NET.connected = true;
        setBtns('run');
        setStatus('Opponent joined. Pick your fighter.', 'ok');
        hint('#onHostHint', ''); hint('#onJoinHint', '');
        send({ t: 'room' });
        if (NET.hooks.onReady) NET.hooks.onReady();
      }
      return;
    }
    if (d.t === 'room') {
      if (NET.role === 'guest' && !NET.connected) {
        NET.connected = true;
        if (NET.timer) { clearTimeout(NET.timer); NET.timer = 0; }
        setBtns('run');
        setStatus('Connected. Pick your fighter.', 'ok');
        hint('#onJoinHint', '');
        if (NET.hooks.onReady) NET.hooks.onReady();
      }
      return;
    }
    if (d.t === 'in') { NET.remote = { l: !!d.l, r: !!d.r, b: !!d.b }; return; }
    if (d.t === 'act') { NET.acts.push(d.n); if (NET.acts.length > 12) NET.acts.shift(); return; }
    if (d.t === 'pick') { NET.oppPick = d.id; renderPicks(); if (NET.hooks.onPick) NET.hooks.onPick(d.id); return; }
    if (d.t === 'start') { if (NET.hooks.onStart) NET.hooks.onStart(d.hostId, d.guestId); return; }
    if (d.t === 's') { NET.snap = d; NET.snapAt = Date.now(); return; }
    if (d.t === 'end') { if (NET.hooks.onEnd) NET.hooks.onEnd(d.m, d.w); return; }
    if (d.t === 'rematch') { if (NET.hooks.onRematch) NET.hooks.onRematch(); return; }
    if (d.t === 'bye') { NET.connected = false; setBtns('idle'); setStatus('Opponent left the room.', 'bad'); return; }
  }

  NET.host = function () {
    cleanup();
    NET.role = 'host'; NET.code = mkCode();
    setStatus('Opening a room…'); setBtns('run');
    connectBroker(function (mq) {
      mq.on(inbox(), onData);
      mq.sub(inbox());
      var cv = $('#onCode'); if (cv) cv.hidden = false;
      var v = $('#onCodeVal'); if (v) v.textContent = NET.code;
      setStatus('Waiting for your opponent…', 'wait');
      setBtns('run');
      if (NET.timer) clearTimeout(NET.timer);
      NET.timer = setTimeout(function () {
        if (!NET.connected) setStatus('Still waiting. Send the code, or start a new room.', 'wait');
      }, 120000);
    });
  };

  NET.join = function (raw) {
    var c = String(raw || '').toUpperCase().replace(/[^A-Z0-9]/g, '');
    if (c.length !== 5) { setStatus('A room code is 5 letters and numbers.', 'bad'); return; }
    cleanup();
    NET.role = 'guest'; NET.code = c;
    setStatus('Joining room ' + c + '…'); setBtns('run'); hint('#onJoinHint', '');
    connectBroker(function (mq) {
      mq.on(inbox(), onData);
      mq.sub(inbox());
      send({ t: 'hello' });
      NET.timer = setTimeout(function () {
        if (!NET.connected) fail('Room ' + c + ' did not answer.', 'Check the code, and keep your friend\'s game open.');
      }, 10000);
    });
  };

  NET.reset = function () { cleanup(); };
  NET.sendPick = function (id) { NET.myPick = id; send({ t: 'pick', id: id }); renderPicks(); };
  NET.sendStart = function (hostId, guestId) { send({ t: 'start', hostId: hostId, guestId: guestId }); };
  NET.sendEnd = function (method, winnerSide) { send({ t: 'end', m: method, w: winnerSide }); };
  NET.sendRematch = function () { send({ t: 'rematch' }); };
  NET.sendState = function (o) { send(o); };

  NET.input = function (name, down) {
    if (NET.role !== 'guest' || !NET.connected) return;
    if (name === 'left' || name === 'right' || name === 'block') return;
    if (down) send({ t: 'act', n: name });
  };

  NET.pump = function (ctrl) {
    if (NET.role !== 'guest' || !NET.connected) return;
    var now = Date.now();
    var key = (ctrl.left ? 1 : 0) + '' + (ctrl.right ? 1 : 0) + (ctrl.block ? 1 : 0);
    if (key === NET.lastFlag && now - NET.lastSend < 400) return;
    if (now - NET.lastSend < 40) return;
    NET.lastFlag = key; NET.lastSend = now;
    send({ t: 'in', l: !!ctrl.left, r: !!ctrl.right, b: !!ctrl.block });
  };

  NET.takeActs = function () { var a = NET.acts; NET.acts = []; return a; };

  function renderPicks() {
    var a = $('#onPickMe'), b = $('#onPickOpp');
    if (a) a.textContent = NET.myPick ? label(NET.myPick) : '—';
    if (b) b.textContent = NET.oppPick ? label(NET.oppPick) : '—';
    var st = $('#onStart');
    if (st) st.hidden = !(NET.role === 'host' && NET.myPick && NET.oppPick && NET.connected);
    var w = $('#onWait');
    if (w) {
      w.hidden = !(NET.role === 'guest' && NET.myPick && NET.oppPick);
      w.textContent = 'Waiting for the host to start the fight…';
    }
  }
  function label(id) {
    var r = window.ROSTER || [];
    for (var i = 0; i < r.length; i++) if (r[i].id === id) return r[i].name;
    return id;
  }
  NET.renderPicks = renderPicks;

  function bindUi() {
    var c = $('#onCreate'); if (c) c.addEventListener('click', function () { NET.host(); });
    var j = $('#onJoin'); if (j) j.addEventListener('click', function () { NET.join($('#onJoinCode') ? $('#onJoinCode').value : ''); });
    var r = $('#onRetry'); if (r) r.addEventListener('click', function () { cleanup(); });
    var inp = $('#onJoinCode');
    if (inp) {
      inp.addEventListener('input', function () { this.value = this.value.toUpperCase().replace(/[^A-Z0-9]/g, '').slice(0, 5); });
      inp.addEventListener('keydown', function (e) { if (e.key === 'Enter') NET.join(this.value); });
    }
    var cp = $('#onCopy');
    if (cp) cp.addEventListener('click', function () {
      var t = NET.code;
      if (navigator.clipboard) navigator.clipboard.writeText(t).then(function () { cp.textContent = 'Copied'; }, function () {});
      setTimeout(function () { cp.textContent = 'Copy code'; }, 1400);
    });
  }
  if (document.readyState === 'loading') document.addEventListener('DOMContentLoaded', bindUi); else bindUi();

  NET.debug = function () {
    return { role: NET.role, code: NET.code, connected: NET.connected, status: NET.status,
      myPick: NET.myPick, oppPick: NET.oppPick, snaps: !!NET.snap,
      broker: NET.mq ? NET.mq.url : '', mqOpen: !!(NET.mq && NET.mq.ok) };
  };
})();
