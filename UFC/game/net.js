/* GZ UFC online rooms: code-join, host-authoritative, WebRTC data channel over the free public PeerJS broker.
   No account, no server of ours, works from static hosting. */
(function () {
  var PREFIX = 'gzufc-';
  var ALPHA = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';
  var NET = {
    role: null, code: '', peer: null, conn: null, connected: false,
    remote: { l: false, r: false, b: false }, acts: [],
    myPick: null, oppPick: null, status: 'idle',
    snap: null, snapAt: 0, lastSend: 0, lastIn: 0, lastFlag: '',
    hooks: {}, tries: 0, timer: 0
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

  /* STUN finds a direct path; the free public TURN relay is the fallback that makes two phones
     on mobile networks (or two strict NATs) actually connect. No account needed. */
  function iceConfig() {
    return {
      iceServers: [
        { urls: 'stun:stun.l.google.com:19302' },
        { urls: 'stun:stun1.l.google.com:19302' },
        { urls: 'turn:openrelay.metered.ca:80', username: 'openrelayproject', credential: 'openrelayproject' },
        { urls: 'turn:openrelay.metered.ca:443', username: 'openrelayproject', credential: 'openrelayproject' },
        { urls: 'turn:openrelay.metered.ca:443?transport=tcp', username: 'openrelayproject', credential: 'openrelayproject' }
      ]
    };
  }

  function freshPeer(id) {
    if (!window.Peer) throw new Error('no peerjs');
    /* PeerJS's own cloud ships STUN and TURN; passing a custom config would drop its TURN
       and two devices behind strict NATs then never connect. Keep their defaults. */
    return new window.Peer(id || null, { debug: 0, config: iceConfig() });
  }

  function fail(msg, hintTxt) {
    setStatus(msg, 'bad');
    setBtns('idle');
    if (hintTxt) hint('#onHostHint', hintTxt);
    cleanup(true);
  }

  function cleanup(keepStatus) {
    try { if (NET.conn) NET.conn.close(); } catch (e) {}
    try { if (NET.peer) NET.peer.destroy(); } catch (e) {}
    NET.conn = null; NET.peer = null; NET.connected = false;
    NET.remote = { l: false, r: false, b: false }; NET.acts = [];
    NET.myPick = null; NET.oppPick = null; NET.snap = null;
    NET.lastFlag = '';
    if (NET.timer) { clearTimeout(NET.timer); NET.timer = 0; }
    var g = $('#onGrid'); if (g) { g.innerHTML = ''; }
    var w = $('#onWait'); if (w) w.hidden = true;
    var st = $('#onStart'); if (st) st.hidden = true;
    if (!keepStatus) { setStatus('Not connected'); setBtns('idle'); hint('#onHostHint', ''); hint('#onJoinHint', ''); }
    if (NET.hooks.onClose) NET.hooks.onClose();
  }

  function wire(conn) {
    NET.conn = conn;
    try {
      conn.on('iceStateChanged', function (st) { NET.ice = st; });
    } catch (e) {}
    var pc0 = null;
    try { pc0 = conn.peerConnection; } catch (e) {}
    if (pc0 && pc0.addEventListener) pc0.addEventListener('iceconnectionstatechange', function () { NET.ice = pc0.iceConnectionState; });
    conn.on('open', function () {
      NET.connected = true;
      setBtns('run');
      setStatus(NET.role === 'host' ? 'Opponent joined. Pick your fighter.' : 'Connected. Pick your fighter.', 'ok');
      hint('#onHostHint', ''); hint('#onJoinHint', '');
      send(NET.role === 'host' ? { t: 'room', mode: '1v1' } : { t: 'hello' });
      if (NET.hooks.onReady) NET.hooks.onReady();
    });
    conn.on('data', function (d) { onData(d); });
    conn.on('close', function () {
      if (NET.connected) { setStatus('Opponent left the room.', 'bad'); }
      NET.connected = false;
      setBtns('idle');
      if (NET.hooks.onClose) NET.hooks.onClose();
    });
    conn.on('error', function (e) { fail('Connection error: ' + (e && e.type ? e.type : 'unknown'), 'Try a new room.'); });
  }

  function send(msg) {
    try { if (NET.conn && NET.conn.open) NET.conn.send(msg); } catch (e) {}
  }

  function onData(d) {
    if (!d || !d.t) return;
    NET.lastIn = Date.now();
    if (d.t === 'in') { NET.remote = { l: !!d.l, r: !!d.r, b: !!d.b }; return; }
    if (d.t === 'act') { NET.acts.push(d.n); if (NET.acts.length > 12) NET.acts.shift(); return; }
    if (d.t === 'pick') {
      NET.oppPick = d.id;
      renderPicks();
      if (NET.hooks.onPick) NET.hooks.onPick(d.id);
      return;
    }
    if (d.t === 'start') {
      if (NET.hooks.onStart) NET.hooks.onStart(d.hostId, d.guestId);
      return;
    }
    if (d.t === 's') { NET.snap = d; NET.snapAt = Date.now(); return; }
    if (d.t === 'end') { if (NET.hooks.onEnd) NET.hooks.onEnd(d.m, d.w); return; }
    if (d.t === 'rematch') { if (NET.hooks.onRematch) NET.hooks.onRematch(); return; }
    if (d.t === 'bye') { setStatus('Opponent left the room.', 'bad'); NET.connected = false; setBtns('idle'); return; }
  }

  /* ---------- room creation ---------- */
  NET.host = function () {
    cleanup();
    NET.role = 'host'; NET.tries = 0;
    setStatus('Opening a room…'); setBtns('run');
    openHost();
  };

  function openHost() {
    NET.code = mkCode();
    var id = PREFIX + NET.code;
    var p;
    try { p = freshPeer(id); } catch (e) { return fail('This browser cannot open rooms.', 'Try a different browser.'); }
    NET.peer = p;
    p.on('open', function () {
      var cv = $('#onCode'); if (cv) cv.hidden = false;
      var v = $('#onCodeVal'); if (v) v.textContent = NET.code;
      setStatus('Waiting for your opponent…'); setBtns('run');
      $('#onStatus').classList.add('wait');
      NET.timer = setTimeout(function () {
        if (!NET.connected) setStatus('Still waiting. Send the code, or start a new room.', 'wait');
      }, 120000);
    });
    p.on('connection', function (c) { wire(c); });
    p.on('error', function (e) {
      var t = e && e.type;
      if (t === 'unavailable-id' && NET.tries < 3) { NET.tries++; try { p.destroy(); } catch (_) {} return openHost(); }
      if (t === 'network' || t === 'server-error' || t === 'socket-error') {
        return fail('Could not reach the free signalling server.', 'Check the connection and press Retry.');
      }
      fail('Room error: ' + (t || 'unknown'), 'Press Retry.');
    });
    p.on('disconnected', function () { if (!NET.connected) setStatus('Signalling dropped. Reconnecting…', 'wait'); try { p.reconnect(); } catch (_) {} });
  }

  /* ---------- join ---------- */
  NET.join = function (raw) {
    var c = String(raw || '').toUpperCase().replace(/[^A-Z0-9]/g, '');
    if (c.length !== 5) { setStatus('A room code is 5 letters and numbers.', 'bad'); return; }
    cleanup();
    NET.role = 'guest'; NET.code = c;
    setStatus('Joining room ' + c + '…'); setBtns('run'); hint('#onJoinHint', '');
    var p;
    try { p = freshPeer(null); } catch (e) { return fail('This browser cannot join rooms.', ''); }
    NET.peer = p;
    var opened = false;
    NET.timer = setTimeout(function () {
      if (!NET.connected) fail('No answer from room ' + c + '.', 'Check the code, and keep your friend\'s game open.');
    }, 28000);
    p.on('open', function () {
      var conn = p.connect(PREFIX + c, { reliable: true });
      opened = true;
      wire(conn);
    });
    p.on('error', function (e) {
      var t = e && e.type;
      if (t === 'peer-unavailable') { clearTimeout(NET.timer); NET.timer = 0; return fail('Room ' + c + ' was not found.', 'Check the code with your friend.'); }
      if (t === 'network' || t === 'server-error' || t === 'socket-error') {
        clearTimeout(NET.timer); NET.timer = 0;
        return fail('Could not reach the free signalling server.', 'Check the connection and press Retry.');
      }
      if (!opened) fail('Could not join: ' + (t || 'unknown'), 'Press Retry.');
    });
  };

  NET.reset = function () { cleanup(); };

  NET.sendPick = function (id) { NET.myPick = id; send({ t: 'pick', id: id }); renderPicks(); };
  NET.sendStart = function (hostId, guestId) { send({ t: 'start', hostId: hostId, guestId: guestId }); };
  NET.sendEnd = function (method, winnerSide) { send({ t: 'end', m: method, w: winnerSide }); };
  NET.sendRematch = function () { send({ t: 'rematch' }); };

  NET.input = function (name, down) {
    if (NET.role !== 'guest' || !NET.connected) return;
    if (name === 'left' || name === 'right' || name === 'block') return; // sent as flags
    if (down) send({ t: 'act', n: name });
  };

  /* guest pushes its control flags a few times a second */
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

  /* ---------- room screen UI ---------- */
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

  /* test hooks */
  NET.debug = function () {
    return { role: NET.role, code: NET.code, connected: NET.connected, status: NET.status, myPick: NET.myPick, oppPick: NET.oppPick, snaps: !!NET.snap, ice: NET.ice || '' };
  };
})();
