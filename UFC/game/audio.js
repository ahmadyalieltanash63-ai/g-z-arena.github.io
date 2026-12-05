/* GZ Arena — UFC: كل الأصوات مولّدة بـ WebAudio، مفيش أي ملف صوتي.
   جمهور (ضوضاء مفلترة)، ضربات، صد، رمية أرضية، جرس، استسلام، وضربة قاضية. */
window.UFC_Audio = (function () {
  var ctx = null, master = null, crowdGain = null, crowdFilter = null, crowdSrc = null;
  var hype = 0.25, muted = false, noiseBuf = null, started = false;

  function makeNoise(seconds) {
    var len = Math.floor(ctx.sampleRate * seconds);
    var buf = ctx.createBuffer(1, len, ctx.sampleRate);
    var d = buf.getChannelData(0), last = 0;
    for (var i = 0; i < len; i++) {
      var w = Math.random() * 2 - 1;
      last = (last + 0.02 * w) / 1.02;           // ضوضاء مائلة للأحمر، شكلها قريب من هدير الجمهور
      d[i] = last * 3.2 + w * 0.25;
    }
    return buf;
  }

  function init() {
    if (ctx) { if (ctx.state === 'suspended') ctx.resume(); return ctx; }
    var AC = window.AudioContext || window.webkitAudioContext;
    if (!AC) return null;
    ctx = new AC();
    master = ctx.createGain(); master.gain.value = 0.9; master.connect(ctx.destination);
    noiseBuf = makeNoise(2.4);

    // هدير الجمهور: حلقة ضوضاء منخفضة + فلتر + موديلاسيون بطيئة
    crowdSrc = ctx.createBufferSource(); crowdSrc.buffer = noiseBuf; crowdSrc.loop = true;
    crowdFilter = ctx.createBiquadFilter(); crowdFilter.type = 'lowpass'; crowdFilter.frequency.value = 780; crowdFilter.Q.value = 0.6;
    crowdGain = ctx.createGain(); crowdGain.gain.value = 0.0;
    crowdSrc.connect(crowdFilter); crowdFilter.connect(crowdGain); crowdGain.connect(master);
    crowdSrc.start();
    var lfo = ctx.createOscillator(), lfoGain = ctx.createGain();
    lfo.frequency.value = 0.11; lfoGain.gain.value = 0.012;
    lfo.connect(lfoGain); lfoGain.connect(crowdGain.gain); lfo.start();
    started = true;
    setHype(0.25);
    return ctx;
  }

  function setHype(v) {
    hype = Math.max(0, Math.min(1, v));
    if (!ctx || !crowdGain) return;
    var g = 0.035 + hype * 0.075;
    crowdGain.gain.setTargetAtTime(muted ? 0 : g, ctx.currentTime, 0.5);
    if (crowdFilter) crowdFilter.frequency.setTargetAtTime(600 + hype * 900, ctx.currentTime, 0.5);
  }

  function now() { return ctx.currentTime; }

  function burst(o) {
    // نبضة ضوضاء مفلترة: الأساس لأغلب الأصوات
    if (!ctx) return;
    var dur = o.dur || 0.12;
    var src = ctx.createBufferSource(); src.buffer = noiseBuf;
    src.playbackRate.value = o.rate || 1;
    var f = ctx.createBiquadFilter(); f.type = o.type || 'lowpass';
    f.frequency.setValueAtTime(o.f0 || 1800, now());
    f.frequency.exponentialRampToValueAtTime(Math.max(80, o.f1 || 220), now() + dur);
    f.Q.value = o.q || 0.9;
    var g = ctx.createGain();
    g.gain.setValueAtTime(0.0001, now());
    g.gain.exponentialRampToValueAtTime(o.vol || 0.35, now() + 0.006);
    g.gain.exponentialRampToValueAtTime(0.0001, now() + dur);
    src.connect(f); f.connect(g); g.connect(master);
    src.start(); src.stop(now() + dur + 0.02);
  }

  function tone(o) {
    if (!ctx) return;
    var osc = ctx.createOscillator(), g = ctx.createGain();
    osc.type = o.type || 'sine';
    osc.frequency.setValueAtTime(o.f0, now());
    if (o.f1) osc.frequency.exponentialRampToValueAtTime(Math.max(20, o.f1), now() + (o.dur || 0.2));
    g.gain.setValueAtTime(0.0001, now());
    g.gain.exponentialRampToValueAtTime(o.vol || 0.2, now() + 0.008);
    g.gain.exponentialRampToValueAtTime(0.0001, now() + (o.dur || 0.2));
    osc.connect(g); g.connect(master);
    osc.start(); osc.stop(now() + (o.dur || 0.2) + 0.02);
  }

  var api = {
    init: init,
    unlock: function () { init(); },
    isMuted: function () { return muted; },
    toggle: function () {
      muted = !muted;
      if (master) master.gain.setTargetAtTime(muted ? 0 : 0.9, ctx.currentTime, 0.05);
      return muted;
    },
    setHype: setHype,
    hype: function () { return hype; },

    punch: function (power) {
      if (!ctx) return;
      var p = power || 1;
      burst({ dur: 0.1, f0: 2200 * p, f1: 220, vol: 0.22 * p, rate: 1.1 });
      tone({ type: 'sine', f0: 170 * p, f1: 60, dur: 0.16, vol: 0.28 * p });
    },
    kick: function (power) {
      if (!ctx) return;
      var p = power || 1;
      burst({ dur: 0.16, f0: 1500 * p, f1: 120, vol: 0.3 * p, rate: 0.85 });
      tone({ type: 'sine', f0: 120 * p, f1: 42, dur: 0.22, vol: 0.34 * p });
    },
    block: function () {
      if (!ctx) return;
      burst({ dur: 0.05, f0: 3200, f1: 900, vol: 0.14, type: 'bandpass', q: 1.4 });
    },
    whiff: function () {
      if (!ctx) return;
      burst({ dur: 0.16, f0: 900, f1: 2400, vol: 0.07, type: 'bandpass', q: 0.7, rate: 1.4 });
    },
    thud: function () {
      if (!ctx) return;
      burst({ dur: 0.24, f0: 700, f1: 70, vol: 0.4, rate: 0.7 });
      tone({ type: 'sine', f0: 90, f1: 30, dur: 0.34, vol: 0.4 });
    },
    bell: function (n) {
      if (!ctx) return;
      var reps = n || 1;
      for (var k = 0; k < reps; k++) {
        (function (delay) {
          setTimeout(function () {
            [740, 1180, 1620].forEach(function (f, i) {
              tone({ type: 'sine', f0: f, dur: 1.1 - i * 0.2, vol: 0.16 - i * 0.03 });
            });
          }, delay);
        })(k * 340);
      }
    },
    cheer: function (amount) {
      if (!ctx) return;
      var a = amount == null ? 0.6 : amount;
      burst({ dur: 1.3, f0: 500, f1: 1500, vol: 0.1 + a * 0.16, type: 'bandpass', q: 0.5, rate: 0.6 });
      setHype(Math.min(1, hype + a * 0.5));
      setTimeout(function () { setHype(Math.max(0.22, hype - a * 0.35)); }, 1600);
    },
    boo: function () {
      if (!ctx) return;
      burst({ dur: 0.9, f0: 260, f1: 160, vol: 0.12, type: 'bandpass', q: 0.8, rate: 0.5 });
    },
    ko: function () {
      if (!ctx) return;
      burst({ dur: 0.5, f0: 1200, f1: 60, vol: 0.5, rate: 0.55 });
      tone({ type: 'sine', f0: 80, f1: 24, dur: 0.9, vol: 0.45 });
      setTimeout(function () { api.cheer(1); }, 120);
    },
    sub: function () {
      if (!ctx) return;
      burst({ dur: 0.7, f0: 900, f1: 300, vol: 0.18, type: 'bandpass', q: 1.1, rate: 0.8 });
      api.cheer(0.8);
    },
    tap: function () {
      if (!ctx) return;
      burst({ dur: 0.07, f0: 2600, f1: 1200, vol: 0.2, type: 'bandpass', q: 1.6 });
    },
    coin: function () {
      if (!ctx) return;
      tone({ type: 'triangle', f0: 980, dur: 0.1, vol: 0.12 });
      setTimeout(function () { tone({ type: 'triangle', f0: 1460, dur: 0.14, vol: 0.1 }); }, 70);
    },
    click: function () {
      if (!ctx) return;
      burst({ dur: 0.04, f0: 2000, f1: 1400, vol: 0.06, type: 'bandpass', q: 2 });
    }
  };
  return api;
})();
