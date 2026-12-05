/* GZ Arena — UFC
   الرسم كله هنا: الأرينا، الجمهور، المقاتلين، البورتريهات.
   ستايل مستوحى من عوالم الظل والحبر: خلفيات طبقات، ضباب، غبار، ومقاتلين سيلويت بعيون مولعة.
   مفيش صور حقيقية ولا لوجوهات — كل حاجة مرسومة بالكود. */
window.UFC_Art = (function () {
  var GROUND = 588;

  function shade(hex, p) {
    if (!hex || hex[0] !== '#') return hex || '#888';
    var n = parseInt(hex.slice(1), 16);
    var r = (n >> 16) & 255, g = (n >> 8) & 255, b = n & 255;
    function f(v) { v = Math.round(v + (p > 0 ? (255 - v) * p / 100 : v * p / 100)); return Math.max(0, Math.min(255, v)); }
    return '#' + ((1 << 24) + (f(r) << 16) + (f(g) << 8) + f(b)).toString(16).slice(1);
  }
  function rgba(hex, a) {
    var n = parseInt(hex.slice(1), 16);
    return 'rgba(' + ((n >> 16) & 255) + ',' + ((n >> 8) & 255) + ',' + (n & 255) + ',' + a + ')';
  }

  // رندر عشوائي ثابت عشان الطبقات متترعشش كل فريم
  function rnd(i) { var x = Math.sin(i * 127.1 + 311.7) * 43758.5453; return x - Math.floor(x); }

  /* ============ الخلفية ============ */
  var motes = null;
  function initMotes() {
    motes = [];
    for (var i = 0; i < 90; i++) {
      motes.push({ x: rnd(i) * 1.0, y: rnd(i + 50), r: 0.6 + rnd(i + 90) * 1.9, s: 0.15 + rnd(i + 130) * 0.55, p: rnd(i + 170) * 6.28 });
    }
  }

  function fogBand(ctx, y, h, color, a) {
    var g = ctx.createLinearGradient(0, y - h, 0, y + h);
    g.addColorStop(0, rgba(color, 0));
    g.addColorStop(0.5, rgba(color, a));
    g.addColorStop(1, rgba(color, 0));
    ctx.fillStyle = g;
    ctx.fillRect(0, y - h, ctx.canvas.width, h * 2);
  }

  function spireLayer(ctx, y, amp, step, color, alpha, seed) {
    var w = ctx.canvas.width;
    ctx.fillStyle = rgba(color, alpha);
    ctx.beginPath();
    ctx.moveTo(-20, y + 400);
    for (var x = -20, i = 0; x < w + 40; x += step, i++) {
      var hh = amp * (0.35 + rnd(i + seed) * 0.9);
      ctx.lineTo(x, y - hh);
      ctx.lineTo(x + step * 0.5, y - hh * (0.35 + rnd(i + seed + 7) * 0.4));
    }
    ctx.lineTo(w + 40, y + 400);
    ctx.closePath();
    ctx.fill();
  }

  var arenaCache = null, arenaHype = -1, baking = false;

  function drawArenaFull(ctx, t, hype) {
    var w = ctx.canvas.width, h = ctx.canvas.height;
    var hz = GROUND - h * 0.46;
    if (!motes) initMotes();

    // سماء ليلية عميقة
    var sky = ctx.createLinearGradient(0, 0, 0, h);
    sky.addColorStop(0, '#04050d');
    sky.addColorStop(0.42, '#0a1024');
    sky.addColorStop(0.66, '#111a36');
    sky.addColorStop(1, '#05070f');
    ctx.fillStyle = sky; ctx.fillRect(0, 0, w, h);

    // هالة القمر/الضوء الباهت
    var moon = ctx.createRadialGradient(w * 0.5, hz * 0.72, 8, w * 0.5, hz * 0.72, w * 0.55);
    moon.addColorStop(0, 'rgba(200,226,255,.16)');
    moon.addColorStop(0.35, 'rgba(140,180,255,.06)');
    moon.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = moon; ctx.fillRect(0, 0, w, hz * 2);

    // طبقات بارالاكس: أبراج بعيدة
    spireLayer(ctx, hz + 10, h * 0.16, w / 16, '#0d1530', 0.95, 3);
    spireLayer(ctx, hz + 26, h * 0.11, w / 22, '#0a1024', 0.95, 11);
    spireLayer(ctx, hz + 44, h * 0.07, w / 30, '#070c1c', 1, 23);

    // ضباب منخفض
    fogBand(ctx, hz + 40, h * 0.10, '#8fb6ff', 0.10);
    fogBand(ctx, hz + 74, h * 0.08, '#a8c8ff', 0.06);

    // الجمهور: صفوف سيلويت بعيون مولعة
    drawCrowd(ctx, t, hype, hz + 30, h);

    // حواجز الأرينا وخطوط ضوء
    ctx.strokeStyle = 'rgba(150,190,255,.18)';
    ctx.lineWidth = 1.5;
    for (var i = 0; i < 3; i++) {
      var yy = hz + 96 + i * 20;
      ctx.beginPath(); ctx.moveTo(0, yy); ctx.lineTo(w, yy); ctx.stroke();
    }

    // أرضية
    var floorY = GROUND - h * 0.05;
    var fl = ctx.createLinearGradient(0, floorY, 0, h);
    fl.addColorStop(0, '#0b1022');
    fl.addColorStop(0.5, '#080b18');
    fl.addColorStop(1, '#04050c');
    ctx.fillStyle = fl; ctx.fillRect(0, floorY, w, h - floorY);

    // الأوكتاجون: بقع ضوء + سلك
    var cx = w / 2, cy = GROUND + h * 0.02, rx = w * 0.44, ry = h * 0.085;
    var pool = ctx.createRadialGradient(cx, cy - ry * 0.4, 10, cx, cy, rx);
    pool.addColorStop(0, 'rgba(120,160,255,.13)');
    pool.addColorStop(0.6, 'rgba(60,90,180,.06)');
    pool.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = pool;
    ctx.beginPath(); ctx.ellipse(cx, cy, rx, ry, 0, 0, 6.3); ctx.fill();

    ctx.save();
    ctx.beginPath(); ctx.ellipse(cx, cy, rx * 0.94, ry * 0.92, 0, 0, 6.3);
    var mat = ctx.createLinearGradient(0, cy - ry, 0, cy + ry);
    mat.addColorStop(0, 'rgba(28,38,72,.85)');
    mat.addColorStop(1, 'rgba(12,18,36,.95)');
    ctx.fillStyle = mat; ctx.fill();
    ctx.strokeStyle = 'rgba(178,205,255,.35)'; ctx.lineWidth = 2; ctx.stroke();
    ctx.restore();

    // أعمدة السلك
    var posts = 8;
    for (var p = 0; p < posts; p++) {
      var ang = (p / posts) * 6.283 + 0.39;
      var px = cx + Math.cos(ang) * rx * 0.99, py = cy + Math.sin(ang) * ry * 0.97;
      var pg = ctx.createLinearGradient(px, py, px, py - h * 0.42);
      pg.addColorStop(0, 'rgba(150,180,255,.30)');
      pg.addColorStop(1, 'rgba(150,180,255,.02)');
      ctx.strokeStyle = pg; ctx.lineWidth = 2;
      ctx.beginPath(); ctx.moveTo(px, py); ctx.lineTo(px + (px - cx) * 0.06, py - h * 0.42); ctx.stroke();
    }
    // سلك الشبك
    ctx.strokeStyle = 'rgba(140,170,255,.10)';
    ctx.lineWidth = 1;
    for (var k = 1; k <= 7; k++) {
      var f2 = k / 8;
      ctx.beginPath();
      ctx.ellipse(cx, cy - h * 0.42 * f2, rx * (0.99 + 0.06 * f2), ry * (0.97 + 0.05 * f2), 0, 0, 6.3);
      ctx.stroke();
    }
    for (var q = 0; q < 18; q++) {
      var a2 = (q / 18) * 6.283;
      ctx.beginPath();
      ctx.moveTo(cx + Math.cos(a2) * rx * 0.99, cy + Math.sin(a2) * ry * 0.97);
      ctx.lineTo(cx + Math.cos(a2) * rx * 1.05, cy - h * 0.42);
      ctx.stroke();
    }

    // غبار طاير
    if (!baking) for (var m = 0; m < motes.length; m++) {
      var mo = motes[m];
      var mx = ((mo.x + t * 0.004 * mo.s) % 1) * w;
      var my = (mo.y + Math.sin(t * 0.6 + mo.p) * 0.01) * h * 0.8;
      var al = 0.10 + 0.22 * (0.5 + 0.5 * Math.sin(t * 1.3 + mo.p));
      ctx.fillStyle = 'rgba(200,224,255,' + al.toFixed(3) + ')';
      ctx.beginPath(); ctx.arc(mx, my, mo.r, 0, 6.3); ctx.fill();
    }

    // فينييت
    var vg = ctx.createRadialGradient(w / 2, h * 0.55, h * 0.28, w / 2, h * 0.55, h * 0.95);
    vg.addColorStop(0, 'rgba(0,0,0,0)');
    vg.addColorStop(1, 'rgba(0,0,0,.82)');
    ctx.fillStyle = vg; ctx.fillRect(0, 0, w, h);

    // وميض الحماس
    if (hype > 0.45) {
      ctx.fillStyle = 'rgba(190,215,255,' + ((hype - 0.45) * 0.10).toFixed(3) + ')';
      ctx.fillRect(0, 0, w, h);
    }
  }

  /* الأرينا ثابتة: نرسمها مرة واحدة على كانفاس خارجي، وكل فريم نلصقها + حركة خفيفة فوقها */
  function drawArena(ctx, t, hype) {
    var w = ctx.canvas.width, h = ctx.canvas.height;
    var bucket = Math.round(hype * 4) / 4;
    if (!arenaCache || arenaCache.width !== w || arenaCache.height !== h || arenaHype !== bucket) {
      var c = arenaCache || document.createElement('canvas');
      c.width = w; c.height = h;
      var x2 = c.getContext('2d');
      baking = true;
      drawArenaFull(x2, 0, bucket);
      baking = false;
      arenaCache = c; arenaHype = bucket;
    }
    ctx.drawImage(arenaCache, 0, 0);
    if (!motes) initMotes();
    for (var m = 0; m < motes.length; m++) {
      var mo = motes[m];
      var mx = ((mo.x + t * 0.004 * mo.s) % 1) * w;
      var my = (mo.y + Math.sin(t * 0.6 + mo.p) * 0.01) * h * 0.8;
      var al = 0.10 + 0.22 * (0.5 + 0.5 * Math.sin(t * 1.3 + mo.p));
      ctx.fillStyle = 'rgba(200,224,255,' + al.toFixed(3) + ')';
      ctx.beginPath(); ctx.arc(mx, my, mo.r, 0, 6.3); ctx.fill();
    }
    if (hype > 0.45) {
      ctx.fillStyle = 'rgba(190,215,255,' + ((hype - 0.45) * 0.10).toFixed(3) + ')';
      ctx.fillRect(0, 0, w, h);
    }
  }

  function drawCrowd(ctx, t, hype, top, h) {
    var w = ctx.canvas.width;
    var rows = 5, per = 26;
    for (var r = 0; r < rows; r++) {
      var y = top + r * (h * 0.052);
      var scale = 1 - r * 0.13;
      var dark = shade('#0a1024', r * 6 - 10);
      for (var i = 0; i < per; i++) {
        var seed = r * 31 + i;
        var x = (i + 0.5) * (w / per) + (rnd(seed) - 0.5) * 14;
        var bob = Math.sin(t * (1.2 + rnd(seed + 3)) + seed) * (2 + hype * 6);
        var hh = (16 + rnd(seed + 9) * 10) * scale;
        // جسم
        ctx.fillStyle = dark;
        ctx.beginPath();
        ctx.ellipse(x, y + bob, hh * 0.62, hh * 0.95, 0, 0, 6.3);
        ctx.fill();
        // راس
        ctx.beginPath();
        ctx.arc(x, y + bob - hh * 0.95, hh * 0.34, 0, 6.3);
        ctx.fill();
        // عيون مولعة
        var glow = 0.25 + hype * 0.6 + 0.15 * Math.sin(t * 3 + seed);
        ctx.fillStyle = 'rgba(190,225,255,' + Math.min(0.95, glow).toFixed(2) + ')';
        ctx.beginPath(); ctx.arc(x - hh * 0.12, y + bob - hh * 1.0, 1.5 * scale, 0, 6.3); ctx.fill();
        ctx.beginPath(); ctx.arc(x + hh * 0.12, y + bob - hh * 1.0, 1.5 * scale, 0, 6.3); ctx.fill();
      }
    }
  }

  /* ============ المقاتل ============ */
  function ik(x0, y0, tx, ty, l1, l2, bend) {
    var dx = tx - x0, dy = ty - y0;
    var d = Math.sqrt(dx * dx + dy * dy) || 0.001;
    var max = l1 + l2 - 0.5;
    if (d > max) { tx = x0 + dx / d * max; ty = y0 + dy / d * max; dx = tx - x0; dy = ty - y0; d = max; }
    var a = Math.acos(Math.max(-1, Math.min(1, (l1 * l1 + d * d - l2 * l2) / (2 * l1 * d))));
    var base = Math.atan2(dy, dx);
    var ang = base + a * (bend || 1);
    var ex = x0 + Math.cos(ang) * l1, ey = y0 + Math.sin(ang) * l1;
    var fx = ex + Math.cos(base - a * (bend || 1)) * l2, fy = ey + Math.sin(base - a * (bend || 1)) * l2;
    return { ex: ex, ey: ey, hx: tx, hy: ty };
  }

  // عظمة بشكل فرشاة حبر: خط تقيل بحواف مدورة + خط إضاءة رفيع على الحافة
  function bone(ctx, x0, y0, x1, y1, x2, y2, wide, color, rim) {
    ctx.lineCap = 'round'; ctx.lineJoin = 'round';
    // اوت لاين حبر
    ctx.strokeStyle = '#03040a';
    ctx.lineWidth = wide + 5;
    ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.lineTo(x2, y2); ctx.stroke();
    // الجسم
    ctx.strokeStyle = color;
    ctx.lineWidth = wide;
    ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.lineTo(x2, y2); ctx.stroke();
    // مفصل
    ctx.fillStyle = color;
    ctx.beginPath(); ctx.arc(x1, y1, wide * 0.52, 0, 6.3); ctx.fill();
    // ريم لايت رفيع على الحافة الخارجية
    if (rim) {
      ctx.strokeStyle = rim;
      ctx.lineWidth = Math.max(1.1, wide * 0.10);
      ctx.beginPath();
      ctx.moveTo(x0 - wide * 0.56, y0 - wide * 0.06);
      ctx.lineTo(x1 - wide * 0.56, y1 - wide * 0.06);
      ctx.lineTo(x2 - wide * 0.56, y2 - wide * 0.06);
      ctx.stroke();
    }
  }

  /* صورة الراس مقصوصة بقناع ناعم عشان مفيش مستطيل غامق حوالين الراس */
  var HEAD_SPR = {};
  function headSprite(id) {
    if (!id) return null;
    if (HEAD_SPR[id] !== undefined) return HEAD_SPR[id];
    var pim = portImg(id);
    if (!portReady(pim)) return null;
    var W = 220, H = Math.round(220 * HEAD_BOX.h / HEAD_BOX.w);
    var c = document.createElement('canvas');
    c.width = W; c.height = H;
    var x = c.getContext('2d');
    var pk = pim.naturalWidth / PW;
    x.drawImage(pim, HEAD_BOX.x * pk, HEAD_BOX.y * pk, HEAD_BOX.w * pk, HEAD_BOX.h * pk, 0, 0, W, H);
    x.globalCompositeOperation = 'destination-in';
    var g = x.createRadialGradient(W * 0.5, H * 0.44, Math.min(W, H) * 0.28, W * 0.5, H * 0.44, Math.max(W, H) * 0.62);
    g.addColorStop(0, 'rgba(0,0,0,1)');
    g.addColorStop(0.70, 'rgba(0,0,0,1)');
    g.addColorStop(1, 'rgba(0,0,0,0)');
    x.fillStyle = g;
    x.beginPath(); x.ellipse(W * 0.5, H * 0.44, W * 0.53, H * 0.55, 0, 0, 6.3); x.fill();
    HEAD_SPR[id] = c;
    return c;
  }

  /* ملف الجسم: عرض الكتف والصدر والخصر وسمك الدراع والرجل من بنية المصارع وقوته */
  function bodyProfile(data) {
    var st = (data && data.stats) || {};
    var lk = (data && data.look) || {};
    var heft = Math.max(0.80, Math.min(1.20,
      ((st.pow || 80) * 0.45 + (st.str || 80) * 0.30 + (st.gra || 80) * 0.25) / 88));
    var build = lk.build || 1;
    var m = build * (0.80 + heft * 0.20);
    return {
      heft: heft, build: build, m: m,
      shoulder: 45 * m, chest: 37 * m, waist: 25 * m * (1.10 - heft * 0.14),
      armU: (12.4 + heft * 4.2) * build, armF: (9.4 + heft * 3.0) * build,
      legT: (17.2 + heft * 5.2) * build, legC: (11.6 + heft * 3.0) * build,
      neck: 12.5 * m, stance: 1 + (1.06 - heft) * 0.30
    };
  }

  /* طرف بملء العضلة: شكل مخروطي + بروز عضلة + إضاءة حافة، بدل العصاية المستوية */
  function limb(ctx, x0, y0, x1, y1, x2, y2, w0, w1, w2, color, rim, muscle) {
    ctx.lineCap = 'round'; ctx.lineJoin = 'round';
    // اوت لاين
    ctx.strokeStyle = '#03040a';
    ctx.lineWidth = w0 * 2 + 5;
    ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.stroke();
    ctx.lineWidth = w1 * 2 + 5;
    ctx.beginPath(); ctx.moveTo(x1, y1); ctx.lineTo(x2, y2); ctx.stroke();
    // الجسم: القطعة العلوية أعرض (عضلة) والسفلية أرفع (مرفق/ركبة)
    ctx.strokeStyle = color;
    ctx.lineWidth = w0 * 2;
    ctx.beginPath(); ctx.moveTo(x0, y0); ctx.lineTo(x1, y1); ctx.stroke();
    ctx.lineWidth = w1 * 2;
    ctx.beginPath(); ctx.moveTo(x1, y1); ctx.lineTo(x2, y2); ctx.stroke();
    ctx.fillStyle = color;
    ctx.beginPath(); ctx.arc(x1, y1, w1, 0, 6.3); ctx.fill();
    ctx.beginPath(); ctx.arc(x2, y2, w2, 0, 6.3); ctx.fill();
    // بروز العضلة (باي/فخذ) بظل وإضاءة
    if (muscle) {
      var mx = (x0 + x1) / 2, my = (y0 + y1) / 2;
      var g = ctx.createRadialGradient(mx - w0 * 0.45, my - w0 * 0.55, 1, mx, my, w0 * 1.9);
      g.addColorStop(0, shade(color, 26));
      g.addColorStop(0.55, shade(color, 8));
      g.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = g;
      ctx.beginPath(); ctx.ellipse(mx, my, w0 * 1.25, w0 * 1.55, Math.atan2(y1 - y0, x1 - x0) - 1.5708, 0, 6.3); ctx.fill();
    }
    // ريم لايت على الحافة
    if (rim) {
      ctx.strokeStyle = rim;
      ctx.lineWidth = Math.max(1.1, w0 * 0.16);
      ctx.beginPath();
      ctx.moveTo(x0 - w0 * 0.72, y0 - w0 * 0.12);
      ctx.lineTo(x1 - w1 * 0.72, y1 - w1 * 0.12);
      ctx.lineTo(x2 - w2 * 0.72, y2 - w2 * 0.12);
      ctx.stroke();
    }
  }

  function drawFighter(ctx, f) {
    var L = (f.data && f.data.look) || {};
    var P = f.pose || {};
    var BP = bodyProfile(f.data || {});
    var build = BP.build || 1;
    var S = 1.08 * build;

    var ink = '#05060c';
    var body = shade(L.skin || '#b98a63', -54);
    var bodyMid = shade(L.skin || '#b98a63', -40);
    var rimCol = 'rgba(190,218,255,.62)';
    var maskBase = shade(L.skin || '#b98a63', 58);
    var mask = shade(maskBase, -6);
    var eyeCol = L.accent || '#cfe4ff';

    ctx.save();
    var yOff = P.yOff || 0;
    var rot = P.rot || 0;
    // وقت السقوط الجسم بيتلف حوالين الوسط، فلو نزلناه بنفس المسافة بيخرج من الكادر
    if (Math.abs(rot) > 0.5) yOff = Math.min(yOff, 34);
    ctx.translate(f.x, GROUND + yOff);
    ctx.scale((f.face || 1) * S, S);
    if (rot) { ctx.translate(0, -150); ctx.rotate(rot); ctx.translate(0, 150); }

    var hipY = -168, lean = P.lean || 0;
    var shX = Math.sin(lean) * -96, shY = hipY - Math.cos(lean) * 96;
    var headX = shX + Math.sin(lean) * -50, headY = shY - Math.cos(lean) * 50;

    var UA = 66, FA = 62, TH = 88, SH = 84;
    var footB = P.footB || { x: -30, y: 0 }, footF = P.footF || { x: 30, y: 0 };
    var handB = P.handB || { x: 20, y: -120 }, handF = P.handF || { x: 40, y: -130 };

    var legB = ik(0, hipY, footB.x, footB.y, TH, SH, -1);
    var legF = ik(0, hipY, footF.x, footF.y, TH, SH, -1);

    // هالة خلف المقاتل
    var aura = ctx.createRadialGradient(0, hipY - 60, 8, 0, hipY - 60, 170);
    aura.addColorStop(0, rgba(eyeCol, 0.13));
    aura.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = aura;
    ctx.beginPath(); ctx.arc(0, hipY - 60, 170, 0, 6.3); ctx.fill();

    // ظل
    ctx.fillStyle = 'rgba(0,0,0,.45)';
    ctx.beginPath(); ctx.ellipse(0, 2, 52, 12, 0, 0, 6.3); ctx.fill();

    // رجل خلفية
    limb(ctx, 0, hipY, legB.ex, legB.ey, legB.hx, legB.hy, BP.legT, BP.legC, BP.legC * 0.82, shade(body, -8), null, true);
    ctx.fillStyle = ink;
    ctx.beginPath(); ctx.ellipse(legB.hx + 6, legB.hy + 3, 17, 8, 0, 0, 6.3); ctx.fill();

    // دراع خلفية
    var armB = ik(shX, shY, handB.x, handB.y, UA, FA, 1);
    limb(ctx, shX, shY, armB.ex, armB.ey, armB.hx, armB.hy, BP.armU, BP.armF, BP.armF * 0.86, shade(body, -12), null, true);
    ctx.fillStyle = ink;
    ctx.beginPath(); ctx.arc(armB.hx, armB.hy, 10 * build, 0, 6.3); ctx.fill();

    // الجذع: كتف عريض، صدر، خصر ضيق، مع تظليل عضلي حقيقي
    var shW = BP.shoulder, chW = BP.chest, waW = BP.waist, hipW = waW * 1.30;
    ctx.beginPath();
    ctx.moveTo(shX - shW, shY - 4);
    ctx.quadraticCurveTo(shX - shW * 1.08, shY + 46, -chW, hipY - 58);
    ctx.quadraticCurveTo(-waW, hipY - 22, -hipW, hipY + 24);
    ctx.lineTo(hipW, hipY + 24);
    ctx.quadraticCurveTo(waW, hipY - 22, chW, hipY - 58);
    ctx.quadraticCurveTo(shX + shW * 1.08, shY + 46, shX + shW, shY - 4);
    ctx.closePath();
    var tg = ctx.createLinearGradient(shX - shW, shY - 10, shX + shW * 0.9, hipY + 20);
    tg.addColorStop(0, shade(L.skin || '#b98a63', -10));
    tg.addColorStop(0.38, shade(L.skin || '#b98a63', -30));
    tg.addColorStop(0.78, shade(L.skin || '#b98a63', -48));
    tg.addColorStop(1, shade(L.skin || '#b98a63', -64));
    ctx.fillStyle = tg; ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 3; ctx.stroke();

    // قص التظليل على شكل الجسم نفسه
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(shX - shW, shY - 4);
    ctx.quadraticCurveTo(shX - shW * 1.08, shY + 46, -chW, hipY - 58);
    ctx.quadraticCurveTo(-waW, hipY - 22, -hipW, hipY + 24);
    ctx.lineTo(hipW, hipY + 24);
    ctx.quadraticCurveTo(waW, hipY - 22, chW, hipY - 58);
    ctx.quadraticCurveTo(shX + shW * 1.08, shY + 46, shX + shW, shY - 4);
    ctx.closePath(); ctx.clip();

    // دالية الكتف (ديلتويد) على الجانبين
    for (var sd = -1; sd <= 1; sd += 2) {
      var dx = shX + sd * (shW - BP.armU * 0.55), dy = shY + 6;
      var dg = ctx.createRadialGradient(dx - sd * BP.armU * 0.3, dy - BP.armU * 0.5, 1, dx, dy, BP.armU * 2.1);
      dg.addColorStop(0, shade(bodyMid, 34));
      dg.addColorStop(0.6, shade(bodyMid, 4));
      dg.addColorStop(1, 'rgba(0,0,0,0)');
      ctx.fillStyle = dg;
      ctx.beginPath(); ctx.arc(dx, dy, BP.armU * 2.1, 0, 6.3); ctx.fill();
    }

    // عضلة الصدر: شكلين مستديرين مع خط فرق في النص وظل تحته
    var pecY = shY + 34, pecW = chW * 0.92, pecH = 30 * BP.m;
    for (var ps = -1; ps <= 1; ps += 2) {
      var pg = ctx.createLinearGradient(0, pecY - pecH, 0, pecY + pecH);
      pg.addColorStop(0, shade(L.skin || '#b98a63', -18));
      pg.addColorStop(0.55, shade(L.skin || '#b98a63', -34));
      pg.addColorStop(1, shade(L.skin || '#b98a63', -66));
      ctx.fillStyle = pg;
      ctx.beginPath();
      ctx.moveTo(ps * 2, pecY - pecH * 0.85);
      ctx.quadraticCurveTo(ps * pecW * 0.62, pecY - pecH * 1.15, ps * pecW, pecY - pecH * 0.25);
      ctx.quadraticCurveTo(ps * pecW * 0.96, pecY + pecH * 0.75, ps * 2, pecY + pecH * 0.55);
      ctx.closePath(); ctx.fill();
      ctx.strokeStyle = 'rgba(0,0,0,.45)'; ctx.lineWidth = 2; ctx.stroke();
    }
    // خط تحت الصدر
    ctx.strokeStyle = 'rgba(0,0,0,.62)'; ctx.lineWidth = 4;
    ctx.beginPath();
    ctx.moveTo(-chW * 0.86, pecY + pecH * 0.62);
    ctx.quadraticCurveTo(0, pecY + pecH * 1.05, chW * 0.86, pecY + pecH * 0.62);
    ctx.stroke();

    // عضلات البطن: خطوط أفقية خفيفة + خط ناصف
    ctx.strokeStyle = 'rgba(0,0,0,.50)'; ctx.lineWidth = 2.6;
    var abTop = pecY + pecH * 1.15, abBot = hipY - 22;
    for (var ab = 0; ab < 3; ab++) {
      var ay = abTop + (abBot - abTop) * (ab / 3) + 6;
      var aw = waW * (0.60 - ab * 0.05);
      ctx.beginPath();
      ctx.moveTo(-aw, ay);
      ctx.quadraticCurveTo(0, ay + 4, aw, ay);
      ctx.stroke();
    }
    ctx.strokeStyle = 'rgba(0,0,0,.30)'; ctx.lineWidth = 2;
    ctx.beginPath(); ctx.moveTo(0, abTop + 2); ctx.lineTo(0, abBot + 4); ctx.stroke();

    // ظل اللاتس على الجانبين (بدل الطبقة المسطحة)
    ctx.fillStyle = 'rgba(0,0,0,.22)';
    for (var ls = -1; ls <= 1; ls += 2) {
      ctx.beginPath();
      ctx.moveTo(shX + ls * (shW - 2), shY + 10);
      ctx.quadraticCurveTo(shX + ls * (chW + 2), shY + 62, ls * (waW + 4), hipY - 26);
      ctx.quadraticCurveTo(ls * (waW + 16), hipY - 40, shX + ls * (shW - 10), shY + 6);
      ctx.closePath(); ctx.fill();
    }

    ctx.restore();

    // رقبة وترابيس
    ctx.fillStyle = shade(bodyMid, -6);
    ctx.beginPath();
    ctx.moveTo(shX - BP.neck * 1.5, shY + 2);
    ctx.quadraticCurveTo(shX - BP.neck * 0.9, shY - 26, headX - BP.neck * 0.78, headY + 26);
    ctx.lineTo(headX + BP.neck * 0.78, headY + 26);
    ctx.quadraticCurveTo(shX + BP.neck * 0.9, shY - 26, shX + BP.neck * 1.5, shY + 2);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 2.6; ctx.stroke();

    // إضاءة حافة على الجذع
    ctx.strokeStyle = rimCol; ctx.lineWidth = 2.2;
    ctx.beginPath();
    ctx.moveTo(shX - shW * 0.94, shY + 4);
    ctx.quadraticCurveTo(shX - chW * 1.02, shY + 52, -waW * 0.98, hipY - 26);
    ctx.stroke();

    // الشورت
    ctx.fillStyle = L.trunks || '#111';
    var sw0 = hipW * 1.12;
    ctx.beginPath();
    ctx.moveTo(-sw0, hipY - 22);
    ctx.lineTo(sw0, hipY - 22);
    ctx.quadraticCurveTo(sw0 * 1.06, hipY + 14, sw0 * 0.94, hipY + 46);
    ctx.lineTo(7 * build, hipY + 42);
    ctx.lineTo(0, hipY + 12);
    ctx.lineTo(-7 * build, hipY + 42);
    ctx.lineTo(-sw0 * 0.94, hipY + 46);
    ctx.quadraticCurveTo(-sw0 * 1.06, hipY + 14, -sw0, hipY - 22);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = rgba(L.accent || '#ffffff', 0.75); ctx.lineWidth = 2; ctx.stroke();

    // رجل أمامية
    limb(ctx, 0, hipY, legF.ex, legF.ey, legF.hx, legF.hy, BP.legT * 1.06, BP.legC * 1.06, BP.legC * 0.88, bodyMid, rimCol, true);
    ctx.fillStyle = ink;
    ctx.beginPath(); ctx.ellipse(legF.hx + 6, legF.hy + 3, 18, 8.5, 0, 0, 6.3); ctx.fill();

    // دراع أمامية
    var armF = ik(shX, shY, handF.x, handF.y, UA, FA, 1);
    limb(ctx, shX, shY, armF.ex, armF.ey, armF.hx, armF.hy, BP.armU * 1.08, BP.armF * 1.06, BP.armF * 0.9, body, 'rgba(190,218,255,.30)', true);
    // قفاز
    ctx.fillStyle = shade(L.trunks || '#111', -18);
    ctx.beginPath(); ctx.arc(armF.hx, armF.hy, 12 * build, 0, 6.3); ctx.fill();
    ctx.strokeStyle = rgba(L.accent || '#fff', 0.6); ctx.lineWidth = 2; ctx.stroke();

    // الراس: نفس صورة البورتريه
    var hx = headX, hy = headY;
    var tiltSaved = false;
    if (P.headTilt) { ctx.save(); ctx.translate(hx, hy); ctx.rotate(P.headTilt); ctx.translate(-hx, -hy); tiltSaved = true; }

    var pim = portImg(f.data && f.data.id);
    var hb = HEAD_BOX;
    var headW = 100, headH = headW * hb.h / hb.w;
    var ox = hx - headW / 2, oy = hy - headH * 0.495;
    if (portReady(pim)) {
      var spr = headSprite(f.data && f.data.id);
      ctx.save();
      ctx.shadowColor = 'rgba(4,7,16,.6)';
      ctx.shadowBlur = 7;
      if (spr) ctx.drawImage(spr, ox, oy, headW, headH);
      ctx.restore();
      // رمشة: جفن بلون الجلد يغطي العين
      if (P.eyes !== undefined && P.eyes < 0.97) {
        var lid = 1 - Math.max(0, Math.min(1, P.eyes));
        var eyeY = oy + headH * ((100 + EYE_GEO.dy - hb.y) / hb.h);
        var eyeX = headW * (EYE_GEO.dx / hb.w);
        var eyeRx = headW * (EYE_GEO.w / hb.w) * 1.2;
        var eyeRy = Math.max(0.7, headH * (EYE_GEO.h / hb.h) * 1.6 * lid);
        ctx.save();
        ctx.fillStyle = shade(L.skin || '#b98a63', 0);
        for (var s3 = -1; s3 <= 1; s3 += 2) {
          ctx.beginPath();
          ctx.ellipse(hx + s3 * eyeX, eyeY, eyeRx, eyeRy, 0, 0, 6.3);
          ctx.fill();
        }
        ctx.strokeStyle = 'rgba(30,18,12,.5)';
        ctx.lineWidth = 1.1;
        for (var s4 = -1; s4 <= 1; s4 += 2) {
          ctx.beginPath();
          ctx.ellipse(hx + s4 * eyeX, eyeY + eyeRy * 0.25, eyeRx * 0.85, eyeRy * 0.5, 0, 0, 3.15);
          ctx.stroke();
        }
        ctx.restore();
      }
    } else {
      // قبل ما الصورة تحمّل: راس مؤقت بنفس الستايل
      ctx.fillStyle = ink;
      ctx.beginPath(); ctx.ellipse(hx - 2, hy - 18, 28, 24, -0.15, 0, 6.3); ctx.fill();
      ctx.fillStyle = mask;
      ctx.beginPath();
      ctx.moveTo(hx - 22, hy + 2);
      ctx.quadraticCurveTo(hx - 26, hy - 30, hx, hy - 34);
      ctx.quadraticCurveTo(hx + 26, hy - 30, hx + 22, hy + 2);
      ctx.quadraticCurveTo(hx + 16, hy + 26, hx, hy + 30);
      ctx.quadraticCurveTo(hx - 16, hy + 26, hx - 22, hy + 2);
      ctx.closePath(); ctx.fill();
      ctx.save();
      ctx.shadowColor = eyeCol; ctx.shadowBlur = 14; ctx.fillStyle = eyeCol;
      for (var s5 = -1; s5 <= 1; s5 += 2) {
        ctx.beginPath(); ctx.ellipse(hx + s5 * 10, hy - 4, 5.5, 5, 0, 0, 6.3); ctx.fill();
      }
      ctx.restore();
    }

    if (tiltSaved) ctx.restore();
    ctx.restore();
  }

  function shadow(ctx, x, y, w) {
    ctx.fillStyle = 'rgba(0,0,0,.42)';
    ctx.beginPath(); ctx.ellipse(x, y, w, w * 0.26, 0, 0, 6.3); ctx.fill();
  }

  /* ============ بورتريه للكروت والمتجر ============ */
  /* ============ بورتريه: وش نص واقعي مرسوم بالكود ============
     الضوء من الشمال فوق. الجلد بيتظلل بالـmultiply وبيتلمع بالـscreen،
     والعضم والشعر واللحية كلهم طبقات. مفيش صور حقيقية. */
  var PW = 320, PH = 260;
  var HEAD_BOX = { x: 40, y: 0, w: 240, h: 200 };
  var EYE_GEO = { dx: 24, dy: 1, w: 13.5, h: 7.2 };
  var FACE_CY = 100;

  function mixHex(a, b, t) {
    if (!a || a.charAt(0) !== '#') a = '#b98a63';
    if (!b || b.charAt(0) !== '#') b = '#000000';
    var na = parseInt(a.slice(1), 16), nb = parseInt(b.slice(1), 16);
    var r = Math.round(((na >> 16) & 255) * (1 - t) + ((nb >> 16) & 255) * t);
    var g2 = Math.round(((na >> 8) & 255) * (1 - t) + ((nb >> 8) & 255) * t);
    var b2 = Math.round((na & 255) * (1 - t) + (nb & 255) * t);
    return '#' + ((1 << 24) + (r << 16) + (g2 << 8) + b2).toString(16).slice(1);
  }

  function hashRng(str) {
    var h = 2166136261;
    str = String(str || 'x');
    for (var i = 0; i < str.length; i++) { h ^= str.charCodeAt(i); h = Math.imul(h, 16777619); }
    return function () {
      h = Math.imul(h ^ (h >>> 15), 2246822507); h ^= h >>> 13;
      return ((h >>> 0) % 100000) / 100000;
    };
  }

  function sEll(ctx, x, y, rx, ry, color, blur, rot) {
    ctx.save();
    if (blur) ctx.filter = 'blur(' + blur + 'px)';
    ctx.fillStyle = color;
    ctx.beginPath();
    ctx.ellipse(x, y, Math.max(0.2, rx), Math.max(0.2, ry), rot || 0, 0, 6.2832);
    ctx.fill();
    ctx.restore();
  }
  function mult(ctx, x, y, rx, ry, a, blur, rot) {
    ctx.save();
    ctx.globalCompositeOperation = 'multiply';
    sEll(ctx, x, y, rx, ry, 'rgba(126,72,52,' + a + ')', blur, rot);
    ctx.restore();
  }
  function glow(ctx, x, y, rx, ry, a, blur, rot) {
    ctx.save();
    ctx.globalCompositeOperation = 'screen';
    sEll(ctx, x, y, rx, ry, 'rgba(255,222,182,' + a + ')', blur, rot);
    ctx.restore();
  }

  // صفات الوش: فيه جدول للأسماء المعروفة، والباقي مشتق من الهاش
  var FACE_TRAITS = {
    khabib:      { w: 1.16, h: 0.94, jaw: 1.22, chin: 1.30, brow: 1.20, nose: 1.26, noseL: 1.06, eye: 0.90, gap: 0.94, ear: 1.26, lip: 1.06, beard: 1.25 , eyeY: -0.03 },
    islam:       { w: 0.88, h: 1.08, jaw: 0.88, chin: 0.82, brow: 0.92, nose: 0.86, noseL: 1.10, eye: 1.08, gap: 1.06, ear: 0.84, lip: 0.88, beard: 0.80 , eyeY: 0.04 },
    gaethje:     { w: 1.02, h: 1.02, jaw: 0.92, chin: 0.98, brow: 1.35, nose: 0.98, noseL: 0.92, eye: 0.96, gap: 1.02, ear: 1.12, lip: 1.16, beard: 0.70 , eyeY: 0.06 },
    volkanovski: { w: 1.14, h: 0.90, jaw: 0.86, chin: 0.80, brow: 0.88, nose: 1.14, noseL: 0.90, eye: 1.12, gap: 0.94, ear: 1.04, lip: 1.10, beard: 1.10 , eyeY: -0.04 },
    yan:         { w: 0.94, h: 1.04, jaw: 1.18, chin: 1.10, brow: 1.16, nose: 0.92, noseL: 1.02, eye: 0.90, gap: 1.10, ear: 0.90, lip: 0.92, beard: 1.15 , eyeY: -0.05 },
    oliveira:    { w: 0.92, h: 1.08, jaw: 0.88, chin: 0.82, brow: 0.86, nose: 1.18, noseL: 1.06, eye: 1.10, gap: 0.92, ear: 1.16, lip: 1.02, beard: 0.90 , eyeY: 0.03 },
    adesanya:    { w: 0.88, h: 1.10, jaw: 0.82, chin: 0.74, brow: 0.86, nose: 1.06, noseL: 1.12, eye: 1.14, gap: 1.04, ear: 0.86, lip: 1.12, beard: 0.50 , eyeY: 0.07 },
    jones:       { w: 1.10, h: 1.02, jaw: 0.96, chin: 0.92, brow: 1.30, nose: 1.18, noseL: 1.06, eye: 0.88, gap: 1.12, ear: 1.20, lip: 1.04, beard: 0.30 , eyeY: -0.06 },
    mcgregor:    { w: 0.98, h: 1.00, jaw: 1.10, chin: 1.06, brow: 1.08, nose: 0.88, noseL: 0.92, eye: 0.94, gap: 0.96, ear: 0.90, lip: 1.20, beard: 1.15 , eyeY: 0.02 },
    pereira:     { w: 1.08, h: 1.02, jaw: 1.10, chin: 1.16, brow: 1.24, nose: 1.16, noseL: 0.98, eye: 0.86, gap: 1.08, ear: 1.04, lip: 1.02, beard: 0.50 , eyeY: -0.02 },
    aspinall:    { w: 1.10, h: 0.96, jaw: 0.96, chin: 1.02, brow: 0.96, nose: 1.08, noseL: 0.94, eye: 1.04, gap: 1.00, ear: 1.14, lip: 1.08, beard: 1.15 },
    strickland:  { w: 0.96, h: 1.04, jaw: 1.02, chin: 0.94, brow: 0.88, nose: 0.94, noseL: 1.04, eye: 0.96, gap: 1.00, ear: 0.96, lip: 0.96, beard: 1.00 },
    topuria:     { w: 1.04, h: 0.98, jaw: 1.14, chin: 1.12, brow: 1.10, nose: 1.00, noseL: 0.96, eye: 0.92, gap: 1.02, ear: 1.08, lip: 1.04, beard: 1.20 , eyeY: 0.05 },
    omalley:     { w: 0.90, h: 1.08, jaw: 0.86, chin: 0.86, brow: 0.90, nose: 1.02, noseL: 1.08, eye: 1.10, gap: 1.02, ear: 0.90, lip: 1.06, beard: 0.50 , eyeY: 0.06 },
    holloway:    { w: 1.06, h: 1.00, jaw: 1.06, chin: 1.04, brow: 1.12, nose: 1.04, noseL: 1.00, eye: 0.98, gap: 1.00, ear: 1.06, lip: 1.04, beard: 1.05 },
    duplessis:   { w: 1.02, h: 1.06, jaw: 1.10, chin: 1.08, brow: 1.06, nose: 1.10, noseL: 1.04, eye: 0.96, gap: 1.02, ear: 1.08, lip: 1.06, beard: 1.10 },
    poirier:     { w: 0.94, h: 1.04, jaw: 0.94, chin: 0.90, brow: 0.94, nose: 1.00, noseL: 1.06, eye: 1.04, gap: 0.96, ear: 1.00, lip: 1.02, beard: 1.00 },
    whittaker:   { w: 1.04, h: 1.00, jaw: 1.08, chin: 1.06, brow: 1.08, nose: 1.06, noseL: 1.00, eye: 0.94, gap: 1.04, ear: 1.10, lip: 1.00, beard: 1.05 },
    gane:        { w: 0.90, h: 1.12, jaw: 0.86, chin: 0.80, brow: 0.92, nose: 1.02, noseL: 1.14, eye: 1.10, gap: 0.94, ear: 0.88, lip: 1.08, beard: 0.90 },
    jiri:        { w: 1.02, h: 1.06, jaw: 1.12, chin: 1.10, brow: 1.18, nose: 1.12, noseL: 1.02, eye: 0.92, gap: 1.06, ear: 1.04, lip: 1.00, beard: 0.60 }
  };
  function faceTraits(id, r) {
    var t = FACE_TRAITS[id] || {};
    return {
      w: t.w || (0.86 + r() * 0.28),
      h: t.h || (0.90 + r() * 0.20),
      jaw: t.jaw || (0.80 + r() * 0.45),
      chin: t.chin || (0.74 + r() * 0.52),
      brow: t.brow || (0.76 + r() * 0.55),
      nose: t.nose || (0.80 + r() * 0.46),
      noseL: t.noseL || (0.90 + r() * 0.22),
      eye: t.eye || (0.86 + r() * 0.28),
      gap: t.gap || (0.90 + r() * 0.18),
      ear: t.ear || (0.80 + r() * 0.46),
      lip: t.lip || (0.85 + r() * 0.32),
      beard: t.beard || (0.70 + r() * 0.55),
      eyeY: t.eyeY === undefined ? (r() - 0.5) * 0.16 : t.eyeY
    };
  }

  function pgeom(shape, T) {
    T = T || { w: 1, h: 1, jaw: 1, chin: 1 };
    var jaw = 0.88, chin = 0.30, chinY = 1.0, hw = 55, hh = 80;
    if (shape === 'square') { jaw = 0.98; chin = 0.44; chinY = 0.94; hw = 62; hh = 79; }
    else if (shape === 'round') { jaw = 0.92; chin = 0.32; chinY = 0.90; hw = 60; hh = 74; }
    else if (shape === 'long') { jaw = 0.78; chin = 0.26; chinY = 1.08; hw = 50; hh = 88; }
    return { cx: 160, cy: FACE_CY, hw: hw * T.w, hh: hh * T.h, jaw: jaw * T.jaw, chin: chin * T.chin, chinY: chinY, T: T };
  }

  function facePath(ctx, g) {
    var cx = g.cx, cy = g.cy, hw = g.hw, hh = g.hh, jaw = g.jaw, chin = g.chin, by = cy + hh * g.chinY;
    ctx.beginPath();
    ctx.moveTo(cx, cy - hh * 1.02);
    ctx.bezierCurveTo(cx + hw * 0.50, cy - hh * 1.03, cx + hw * 0.98, cy - hh * 0.72, cx + hw * 1.00, cy - hh * 0.26);
    ctx.bezierCurveTo(cx + hw * 1.02, cy - hh * 0.02, cx + hw * 0.94, cy + hh * 0.16, cx + hw * jaw, cy + hh * 0.44);
    ctx.bezierCurveTo(cx + hw * (jaw - 0.08), cy + hh * 0.72, cx + hw * (chin + 0.24), by - hh * 0.16, cx + hw * chin, by);
    ctx.quadraticCurveTo(cx, by + hh * 0.06, cx - hw * chin, by);
    ctx.bezierCurveTo(cx - hw * (chin + 0.24), by - hh * 0.16, cx - hw * (jaw - 0.08), cy + hh * 0.72, cx - hw * jaw, cy + hh * 0.44);
    ctx.bezierCurveTo(cx - hw * 0.94, cy + hh * 0.16, cx - hw * 1.02, cy - hh * 0.02, cx - hw * 1.00, cy - hh * 0.26);
    ctx.bezierCurveTo(cx - hw * 0.98, cy - hh * 0.72, cx - hw * 0.50, cy - hh * 1.03, cx, cy - hh * 1.02);
    ctx.closePath();
  }

  function irisFor(data) {
    var id = String(data.id || data.name || ''), h = 0;
    for (var i = 0; i < id.length; i++) h = (h * 31 + id.charCodeAt(i)) & 0xffff;
    var browns = ['#3a2416', '#452a18', '#2f2318', '#4a2c17', '#4a3324'];
    if (h % 17 === 0) return '#4d5a34';
    if (h % 23 === 0) return '#3f5568';
    return browns[h % browns.length];
  }

  /* --- شعر خلفي --- */
  function hairBack(ctx, L, g, hair, hairD, hairL) {
    var st = L.hairStyle || 'short';
    var cx = g.cx, cy = g.cy, hw = g.hw, hh = g.hh;
    if (st === 'afro') {
      sEll(ctx, cx, cy - hh * 0.50, hw * 1.50, hh * 0.84, hairD, 2.5);
      sEll(ctx, cx, cy - hh * 0.50, hw * 1.40, hh * 0.78, hair, 2);
      sEll(ctx, cx - hw * 0.40, cy - hh * 0.82, hw * 0.55, hh * 0.28, hairL, 10);
      return;
    }
    if (st === 'long' || st === 'ponytail' || st === 'braids' || st === 'bun' || st === 'curly') {
      var drop = st === 'long' ? 1.55 : (st === 'ponytail' ? 1.2 : 1.02);
      ctx.save();
      var g2 = ctx.createLinearGradient(cx - hw, 0, cx + hw, 0);
      g2.addColorStop(0, shade(hair, 8));
      g2.addColorStop(0.45, hairD);
      g2.addColorStop(1, shade(hairD, -26));
      ctx.fillStyle = g2;
      ctx.beginPath();
      ctx.moveTo(cx - hw * 1.06, cy - hh * 0.50);
      ctx.bezierCurveTo(cx - hw * 1.30, cy + hh * 0.22, cx - hw * 1.16, cy + hh * drop * 0.55, cx - hw * 0.86, cy + hh * drop);
      ctx.lineTo(cx + hw * 0.86, cy + hh * drop);
      ctx.bezierCurveTo(cx + hw * 1.16, cy + hh * drop * 0.55, cx + hw * 1.30, cy + hh * 0.22, cx + hw * 1.06, cy - hh * 0.50);
      ctx.closePath();
      ctx.fill();
      ctx.restore();
      if (st === 'bun') {
        sEll(ctx, cx, cy - hh * 1.18, hw * 0.40, hh * 0.26, hairD, 2);
        sEll(ctx, cx - hw * 0.08, cy - hh * 1.22, hw * 0.26, hh * 0.15, hairL, 9);
      }
      if (st === 'ponytail') sEll(ctx, cx + hw * 1.02, cy + hh * 0.58, hw * 0.26, hh * 0.68, hairD, 3, 0.22);
      return;
    }
    sEll(ctx, cx, cy - hh * 0.20, hw * 1.08, hh * 0.90, hairD, 3);
  }

  /* --- الكتفين والرقبة --- */
  function bust(ctx, L, g, sk) {
    var cx = g.cx, jawY = g.cy + g.hh * 0.78, neckW = g.hw * 0.42;
    var ng = ctx.createLinearGradient(cx - neckW * 1.5, 0, cx + neckW * 1.5, 0);
    ng.addColorStop(0, shade(sk, -18));
    ng.addColorStop(0.30, shade(sk, 4));
    ng.addColorStop(0.72, shade(sk, -14));
    ng.addColorStop(1, shade(sk, -40));
    ctx.fillStyle = ng;
    ctx.beginPath();
    ctx.moveTo(cx - neckW * 0.95, jawY - 24);
    ctx.bezierCurveTo(cx - neckW * 1.02, jawY + 22, cx - neckW * 1.8, jawY + 40, cx - neckW * 2.5, PH + 6);
    ctx.lineTo(cx + neckW * 2.5, PH + 6);
    ctx.bezierCurveTo(cx + neckW * 1.8, jawY + 40, cx + neckW * 1.02, jawY + 22, cx + neckW * 0.95, jawY - 24);
    ctx.closePath();
    ctx.fill();
    // ظل الدقن على الرقبة
    mult(ctx, cx, jawY - 6, neckW * 1.4, 16, 0.55, 7);
    // وتر الرقبة
    glow(ctx, cx - neckW * 0.55, jawY + 30, neckW * 0.28, 16, 0.10, 6, 0.2);
    // قميص داكن
    var sy = PH - 32;
    var jg = ctx.createLinearGradient(0, sy - 34, 0, PH);
    jg.addColorStop(0, shade(L.trunks || '#111111', -64));
    jg.addColorStop(1, '#05070e');
    ctx.beginPath();
    ctx.moveTo(cx - 152, PH + 4);
    ctx.bezierCurveTo(cx - 122, sy - 14, cx - 64, sy - 26, cx - 18, sy - 30);
    ctx.quadraticCurveTo(cx, sy - 34, cx + 18, sy - 30);
    ctx.bezierCurveTo(cx + 64, sy - 26, cx + 122, sy - 14, cx + 152, PH + 4);
    ctx.closePath();
    ctx.fillStyle = jg;
    ctx.fill();
    ctx.save();
    ctx.strokeStyle = rgba(L.accent || '#ffffff', 0.42);
    ctx.lineWidth = 2.6;
    ctx.beginPath();
    ctx.moveTo(cx - 120, PH + 2);
    ctx.bezierCurveTo(cx - 98, sy - 8, cx - 54, sy - 20, cx - 16, sy - 24);
    ctx.stroke();
    ctx.restore();
  }

  /* --- عين --- */
  function drawEye(ctx, x, y, w, h, iris, dir) {
    // تجويف
    mult(ctx, x, y - h * 0.45, w * 1.35, h * 1.15, 0.34, 6);
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(x - w, y + h * 0.10);
    ctx.bezierCurveTo(x - w * 0.58, y - h * 0.82, x + w * 0.58, y - h * 0.82, x + w, y + h * 0.06);
    ctx.bezierCurveTo(x + w * 0.52, y + h * 0.68, x - w * 0.52, y + h * 0.68, x - w, y + h * 0.10);
    ctx.closePath();
    ctx.fillStyle = '#cdc3b6';
    ctx.fill();
    ctx.clip();
    // كرة العين: تظليل كروي
    var sg = ctx.createRadialGradient(x - w * 0.1, y - h * 0.5, h * 0.2, x, y, w * 1.1);
    sg.addColorStop(0, 'rgba(255,250,242,.95)');
    sg.addColorStop(0.55, 'rgba(214,204,192,.65)');
    sg.addColorStop(1, 'rgba(120,92,74,.75)');
    ctx.fillStyle = sg;
    ctx.fillRect(x - w, y - h, w * 2, h * 2);
    // ظل الجفن العلوي على البياض
    var tg = ctx.createLinearGradient(0, y - h, 0, y + h * 0.4);
    tg.addColorStop(0, 'rgba(48,26,18,.85)');
    tg.addColorStop(0.55, 'rgba(48,26,18,.18)');
    tg.addColorStop(1, 'rgba(48,26,18,0)');
    ctx.fillStyle = tg;
    ctx.fillRect(x - w, y - h, w * 2, h * 2);
    // القزحية
    var ir = h * 1.22;
    var ig = ctx.createRadialGradient(x - ir * 0.3, y - ir * 0.3, ir * 0.10, x, y, ir);
    ig.addColorStop(0, shade(iris, 46));
    ig.addColorStop(0.45, iris);
    ig.addColorStop(0.82, shade(iris, -34));
    ig.addColorStop(0.95, shade(iris, -68));
    ig.addColorStop(1, 'rgba(20,12,8,.9)');
    ctx.fillStyle = ig;
    ctx.beginPath(); ctx.arc(x, y, ir, 0, 6.3); ctx.fill();
    for (var i = 0; i < 30; i++) {
      var a = i / 30 * 6.2832 + 0.3;
      ctx.strokeStyle = 'rgba(255,244,228,' + (0.03 + (i % 4) * 0.022) + ')';
      ctx.lineWidth = 0.6;
      ctx.beginPath();
      ctx.moveTo(x + Math.cos(a) * ir * 0.40, y + Math.sin(a) * ir * 0.40);
      ctx.lineTo(x + Math.cos(a) * ir * 0.88, y + Math.sin(a) * ir * 0.88);
      ctx.stroke();
    }
    ctx.fillStyle = '#08080a';
    ctx.beginPath(); ctx.arc(x, y, ir * 0.42, 0, 6.3); ctx.fill();
    ctx.fillStyle = 'rgba(255,255,255,.95)';
    ctx.beginPath(); ctx.arc(x - ir * 0.33, y - ir * 0.33, ir * 0.24, 0, 6.3); ctx.fill();
    ctx.fillStyle = 'rgba(255,255,255,.28)';
    ctx.beginPath(); ctx.arc(x + ir * 0.32, y + ir * 0.30, ir * 0.12, 0, 6.3); ctx.fill();
    ctx.restore();
    // الجفن العلوي
    ctx.save();
    ctx.strokeStyle = 'rgba(34,20,14,.92)';
    ctx.lineWidth = h * 0.42;
    ctx.lineCap = 'round';
    ctx.beginPath();
    ctx.moveTo(x - w * 0.96, y + h * 0.06);
    ctx.bezierCurveTo(x - w * 0.58, y - h * 0.90, x + w * 0.58, y - h * 0.90, x + w * 0.96, y + h * 0.0);
    ctx.stroke();
    // رموش عند الطرف
    for (var k = 0; k < 4; k++) {
      ctx.strokeStyle = 'rgba(28,16,12,' + (0.5 - k * 0.09) + ')';
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.moveTo(x + dir * w * (0.80 + k * 0.05), y - h * (0.32 - k * 0.06));
      ctx.lineTo(x + dir * w * (1.02 + k * 0.06), y - h * (0.62 - k * 0.10));
      ctx.stroke();
    }
    ctx.restore();
    // ثنية الجفن
    sEll(ctx, x, y - h * 1.22, w * 0.95, h * 0.38, 'rgba(64,30,18,.26)', 4);
    // الجفن السفلي
    ctx.strokeStyle = 'rgba(132,84,64,.5)';
    ctx.lineWidth = h * 0.14;
    ctx.beginPath();
    ctx.moveTo(x - w * 0.86, y + h * 0.22);
    ctx.bezierCurveTo(x - w * 0.42, y + h * 0.74, x + w * 0.42, y + h * 0.74, x + w * 0.86, y + h * 0.16);
    ctx.stroke();
    // كيس تحت العين
    sEll(ctx, x, y + h * 1.55, w * 0.8, h * 0.4, 'rgba(78,42,28,.20)', 4);
    // ملتحمة داخلية
    sEll(ctx, x - dir * w * 0.9, y + h * 0.12, w * 0.09, h * 0.2, 'rgba(190,124,106,.5)', 1.4);
  }

  function drawBrow(ctx, x, y, w, h, col, dir) {
    ctx.save();
    ctx.beginPath();
    ctx.moveTo(x - dir * w, y + h * 0.45);
    ctx.bezierCurveTo(x - dir * w * 0.55, y - h * 0.75, x + dir * w * 0.45, y - h * 0.95, x + dir * w, y + h * 0.05);
    ctx.bezierCurveTo(x + dir * w * 0.40, y + h * 0.22, x - dir * w * 0.42, y + h * 0.18, x - dir * w, y + h * 0.45);
    ctx.closePath();
    var bg = ctx.createLinearGradient(x - dir * w, y - h, x + dir * w, y + h);
    bg.addColorStop(0, shade(col, 10));
    bg.addColorStop(1, shade(col, -40));
    ctx.fillStyle = bg;
    ctx.fill();
    ctx.clip();
    for (var i = 0; i < 34; i++) {
      var t = i / 34;
      ctx.strokeStyle = 'rgba(255,250,240,' + (0.02 + (i % 4) * 0.012) + ')';
      ctx.lineWidth = 0.8;
      ctx.beginPath();
      ctx.moveTo(x - dir * w + dir * w * 2 * t, y + h * 0.3);
      ctx.lineTo(x - dir * w + dir * w * 2 * t + dir * 5, y - h * 0.55);
      ctx.stroke();
    }
    ctx.restore();
    sEll(ctx, x + dir * w * 0.15, y + h * 0.85, w * 0.8, h * 0.35, 'rgba(58,28,16,.18)', 4);
  }

  function drawNose(ctx, g, sk) {
    var nx = g.cx, hw = g.hw, hh = g.hh;
    var TT = g.T || { nose: 1, noseL: 1 };
    var top = g.cy - hh * 0.30, tipY = g.cy + hh * 0.32 * TT.noseL, nW = hw * 0.26 * TT.nose;
    // ظل جانب الأنف اليمين
    ctx.save();
    ctx.globalCompositeOperation = 'multiply';
    ctx.filter = 'blur(3px)';
    var bg = ctx.createLinearGradient(nx + nW * 0.15, 0, nx + nW * 1.5, 0);
    bg.addColorStop(0, 'rgba(132,74,50,0)');
    bg.addColorStop(0.5, 'rgba(126,66,44,.58)');
    bg.addColorStop(1, 'rgba(132,74,50,0)');
    ctx.fillStyle = bg;
    ctx.beginPath();
    ctx.moveTo(nx + nW * 0.15, top);
    ctx.bezierCurveTo(nx + nW * 0.55, g.cy - hh * 0.02, nx + nW * 0.95, tipY - hh * 0.07, nx + nW * 1.25, tipY);
    ctx.lineTo(nx + nW * 1.25, tipY + hh * 0.03);
    ctx.bezierCurveTo(nx + nW * 0.95, tipY + hh * 0.02, nx + nW * 0.4, tipY + hh * 0.03, nx + nW * 0.1, tipY + hh * 0.02);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
    // إسفين ظل على يمين الجسر (تحت العضم)
    ctx.save();
    ctx.globalCompositeOperation = 'multiply';
    ctx.filter = 'blur(2px)';
    ctx.fillStyle = 'rgba(126,66,44,.30)';
    ctx.beginPath();
    ctx.moveTo(nx + nW * 0.20, top + hh * 0.04);
    ctx.bezierCurveTo(nx + nW * 0.75, g.cy + hh * 0.02, nx + nW * 0.95, tipY - hh * 0.06, nx + nW * 0.55, tipY - hh * 0.005);
    ctx.bezierCurveTo(nx + nW * 0.70, tipY + hh * 0.03, nx + nW * 0.45, tipY + hh * 0.045, nx + nW * 0.20, tipY + hh * 0.01);
    ctx.closePath();
    ctx.fill();
    ctx.restore();
    // لمعة جسر الأنف
    glow(ctx, nx - nW * 0.40, g.cy - hh * 0.02, nW * 0.26, hh * 0.20, 0.34, 4);
    // طرف الأنف
    sEll(ctx, nx - nW * 0.08, tipY - hh * 0.01, nW * 0.88, hh * 0.05, shade(sk, 12), 2);
    glow(ctx, nx - nW * 0.34, tipY - hh * 0.035, nW * 0.34, hh * 0.022, 0.35, 3);
    // جناحي الأنف وفتحتيه
    for (var s = -1; s <= 1; s += 2) {
      sEll(ctx, nx + s * nW * 0.72, tipY - hh * 0.005, nW * 0.34, hh * 0.030, shade(sk, -8), 2.2);
      sEll(ctx, nx + s * nW * 0.48, tipY + hh * 0.014, nW * 0.19, hh * 0.017, 'rgba(30,12,6,.88)', 1.1, s * 0.3);
    }
    // ظل تحت الأنف
    mult(ctx, nx, tipY + hh * 0.052, nW * 0.86, hh * 0.030, 0.62, 3);
    // خطوط الخدين (نازولبيال)
    ctx.save();
    ctx.globalCompositeOperation = 'multiply';
    ctx.filter = 'blur(4px)';
    ctx.strokeStyle = 'rgba(132,70,44,.30)';
    ctx.lineWidth = 3;
    for (var s2 = -1; s2 <= 1; s2 += 2) {
      ctx.beginPath();
      ctx.moveTo(nx + s2 * nW * 0.95, tipY + hh * 0.01);
      ctx.quadraticCurveTo(nx + s2 * nW * 1.55, g.cy + hh * 0.44, nx + s2 * nW * 1.3, g.cy + hh * 0.54);
      ctx.stroke();
    }
    ctx.restore();
  }

  function drawMouth(ctx, g, sk) {
    var nx = g.cx, hh = g.hh, hw = g.hw;
    var TL = g.T || { lip: 1 };
    var my = g.cy + hh * 0.655, mw = hw * 0.42 * TL.lip, mh = hh * 0.048;
    var lipD = mixHex(sk, '#6a2c2a', 0.62), lipL = mixHex(sk, '#a9584f', 0.55);
    // ظل تجويف الفم
    mult(ctx, nx, my + mh * 2.4, mw * 0.9, mh * 1.3, 0.42, 4);
    // الشفة العليا
    ctx.beginPath();
    ctx.moveTo(nx - mw, my);
    ctx.bezierCurveTo(nx - mw * 0.62, my - mh * 1.5, nx - mw * 0.22, my - mh * 1.6, nx - mw * 0.02, my - mh * 0.7);
    ctx.bezierCurveTo(nx + mw * 0.22, my - mh * 1.6, nx + mw * 0.62, my - mh * 1.5, nx + mw, my);
    ctx.bezierCurveTo(nx + mw * 0.5, my + mh * 0.55, nx - mw * 0.5, my + mh * 0.55, nx - mw, my);
    ctx.closePath();
    var ug = ctx.createLinearGradient(0, my - mh * 1.4, 0, my);
    ug.addColorStop(0, shade(lipD, -14));
    ug.addColorStop(1, lipD);
    ctx.fillStyle = ug;
    ctx.fill();
    // الشفة السفلى
    ctx.beginPath();
    ctx.moveTo(nx - mw * 0.98, my + mh * 0.1);
    ctx.bezierCurveTo(nx - mw * 0.55, my + mh * 2.1, nx + mw * 0.55, my + mh * 2.1, nx + mw * 0.98, my + mh * 0.1);
    ctx.bezierCurveTo(nx + mw * 0.5, my + mh * 0.75, nx - mw * 0.5, my + mh * 0.75, nx - mw * 0.98, my + mh * 0.1);
    ctx.closePath();
    var lg = ctx.createLinearGradient(0, my, 0, my + mh * 2);
    lg.addColorStop(0, shade(lipL, -10));
    lg.addColorStop(0.55, lipL);
    lg.addColorStop(1, shade(lipL, -18));
    ctx.fillStyle = lg;
    ctx.fill();
    sEll(ctx, nx - mw * 0.12, my + mh * 0.95, mw * 0.30, mh * 0.45, 'rgba(255,238,226,.26)', 2.2);
    // خط الفم
    ctx.strokeStyle = 'rgba(40,16,12,.8)';
    ctx.lineWidth = 1.5;
    ctx.beginPath();
    ctx.moveTo(nx - mw * 0.97, my + mh * 0.08);
    ctx.quadraticCurveTo(nx, my + mh * 0.42, nx + mw * 0.97, my + mh * 0.08);
    ctx.stroke();
    for (var s = -1; s <= 1; s += 2) sEll(ctx, nx + s * mw * 0.99, my + mh * 0.15, mw * 0.09, mh * 0.45, 'rgba(46,18,12,.5)', 1.4);
    // ظل تحت الشفة
    mult(ctx, nx, my + mh * 3.0, mw * 0.6, mh * 0.7, 0.36, 3);
    // نقرة فوق الشفة
    sEll(ctx, nx, my - mh * 1.9, mw * 0.16, mh * 0.5, 'rgba(120,64,44,.16)', 3);
  }

  function beardPath(ctx, g, style) {
    var cx = g.cx, cy = g.cy, hw = g.hw, hh = g.hh, by = cy + hh * g.chinY;
    var top = cy + hh * 0.16;
    var drop = style === 'long' ? hh * 0.26 : hh * 0.06;
    ctx.beginPath();
    ctx.moveTo(cx - hw * 1.02, top);
    ctx.bezierCurveTo(cx - hw * 1.02, cy + hh * 0.58, cx - hw * 0.76, by + drop * 0.6, cx - hw * 0.32, by + drop);
    ctx.quadraticCurveTo(cx, by + drop + hh * 0.08, cx + hw * 0.32, by + drop);
    ctx.bezierCurveTo(cx + hw * 0.76, by + drop * 0.6, cx + hw * 1.02, cy + hh * 0.58, cx + hw * 1.02, top);
    // خط اللحية فوق: من عند الأذن نازل حوالين الفم
    ctx.bezierCurveTo(cx + hw * 0.74, cy + hh * 0.34, cx + hw * 0.54, cy + hh * 0.50, cx + hw * 0.42, cy + hh * 0.575);
    ctx.lineTo(cx - hw * 0.42, cy + hh * 0.575);
    ctx.bezierCurveTo(cx - hw * 0.54, cy + hh * 0.50, cx - hw * 0.74, cy + hh * 0.34, cx - hw * 1.02, top);
    ctx.closePath();
  }

  function drawBeard(ctx, L, g, hair, hairD, hairL, rnd2) {
    var st = L.beardStyle || (L.beard ? 'full' : 'none');
    var cx = g.cx, cy = g.cy, hw = g.hw, hh = g.hh, by = cy + hh * g.chinY;
    if (st === 'none') return;
    if (st === 'goatee') {
      sEll(ctx, cx, by - hh * 0.08, hw * 0.28, hh * 0.15, rgba(hair, 0.85), 3);
      sEll(ctx, cx, by - hh * 0.12, hw * 0.20, hh * 0.09, rgba(hairD, 0.9), 4);
    } else {
      ctx.save();
      facePath(ctx, g); ctx.clip();
      beardPath(ctx, g, st);
      ctx.clip();
      var TB = g.T || { beard: 1 };
      var dens = (st === 'stubble' ? 0.24 : st === 'long' ? 1.0 : 0.92) * TB.beard;
      ctx.save();
      ctx.filter = 'blur(3px)';
      var bgg = ctx.createLinearGradient(0, cy + hh * 0.14, 0, by + hh * 0.24);
      bgg.addColorStop(0, rgba(hair, 0.06 * dens / 0.8));
      bgg.addColorStop(0.35, rgba(hair, 0.55 * dens / 0.8));
      bgg.addColorStop(1, rgba(hair, 1.0 * dens / 0.8));
      ctx.fillStyle = bgg;
      ctx.fillRect(cx - hw * 1.2, cy, hw * 2.4, hh * 2.2);
      ctx.restore();
      var n = st === 'stubble' ? 320 : 1200;
      for (var i = 0; i < n; i++) {
        var bx = cx - hw * 1.1 + rnd2() * hw * 2.2;
        var byy = cy + hh * 0.10 + rnd2() * (hh * 0.92 + (st === 'long' ? hh * 0.26 : 0));
        var edge = Math.min(1, Math.abs(bx - cx) / (hw * 1.1));
        var len = st === 'stubble' ? 1.4 : 2.4 + rnd2() * 3.6;
        var a = (0.06 + rnd2() * (st === 'stubble' ? 0.24 : 0.36)) * (0.45 + 0.55 * edge);
        ctx.strokeStyle = rnd2() > 0.78 ? rgba(hairL, a) : rgba(hairD, a);
        ctx.lineWidth = st === 'stubble' ? 0.75 : 1.0 + rnd2() * 0.5;
        ctx.beginPath();
        ctx.moveTo(bx, byy);
        ctx.lineTo(bx + (rnd2() - 0.5) * 2.4, byy + len);
        ctx.stroke();
      }
      ctx.restore();
      // تخفيف حافة اللحية على الخد
      mult(ctx, cx, cy + hh * 0.30, hw * 0.9, hh * 0.05, 0.10, 6);
    }
    if (st === 'mustache' || st === 'goatee' || st === 'full' || st === 'long') {
      var my = cy + hh * 0.575, mw = hw * 0.44;
      ctx.save();
      ctx.beginPath();
      ctx.moveTo(cx - mw, my - hh * 0.005);
      ctx.bezierCurveTo(cx - mw * 0.5, my - hh * 0.052, cx + mw * 0.5, my - hh * 0.052, cx + mw, my - hh * 0.005);
      ctx.bezierCurveTo(cx + mw * 0.5, my + hh * 0.040, cx - mw * 0.5, my + hh * 0.040, cx - mw, my - hh * 0.005);
      ctx.closePath();
      var mg = ctx.createLinearGradient(0, my - hh * 0.05, 0, my + hh * 0.04);
      mg.addColorStop(0, rgba(hair, 0.95));
      mg.addColorStop(1, rgba(hairD, 0.85));
      ctx.fillStyle = mg;
      ctx.fill();
      ctx.clip();
      for (var k = 0; k < 90; k++) {
        var mx = cx - mw + rnd2() * mw * 2;
        var mY = my - hh * 0.03 + rnd2() * hh * 0.05;
        ctx.strokeStyle = rgba(rnd2() > 0.72 ? hairL : hairD, 0.08 + rnd2() * 0.26);
        ctx.lineWidth = 0.85;
        ctx.beginPath();
        ctx.moveTo(mx, mY);
        ctx.lineTo(mx + (rnd2() - 0.5) * 3, mY + 1.6 + rnd2() * 2);
        ctx.stroke();
      }
      ctx.restore();
    }
  }

  function drawHairTop(ctx, L, g, hair, hairD, hairL, rnd2) {
    var st = L.hairStyle || 'short';
    var cx = g.cx, cy = g.cy, hw = g.hw, hh = g.hh;
    if (st === 'bald') {
      glow(ctx, cx - hw * 0.25, cy - hh * 0.70, hw * 0.5, hh * 0.16, 0.14, 9);
      mult(ctx, cx + hw * 0.85, cy - hh * 0.30, hw * 0.2, hh * 0.2, 0.20, 7);
      return;
    }
    var lift = st === 'buzz' ? 0.015 : st === 'fade' ? 0.05 : st === 'afro' ? 0.22 : 0.12;
    var base = cy - hh * (st === 'buzz' ? 0.64 : 0.66);
    var amp = st === 'buzz' ? 1.6 : st === 'afro' ? 5 : 3.2;
    ctx.save();
    facePath(ctx, g);
    ctx.clip();
    // كتلة الشعر بخط شعر مموج
    ctx.beginPath();
    ctx.moveTo(cx - hw * 1.05, cy - hh * 0.04);
    ctx.bezierCurveTo(cx - hw * 1.12, cy - hh * (0.62 + lift), cx - hw * 0.50, cy - hh * (1.18 + lift), cx, cy - hh * (1.20 + lift));
    ctx.bezierCurveTo(cx + hw * 0.50, cy - hh * (1.18 + lift), cx + hw * 1.12, cy - hh * (0.62 + lift), cx + hw * 1.05, cy - hh * 0.04);
    ctx.lineTo(cx + hw * 0.98, cy - hh * 0.06);
    // خط الشعر من اليمين للشمال
    var steps = 26;
    for (var i = steps; i >= 0; i--) {
      var t = i / steps, x = cx - hw * 0.98 + hw * 1.96 * t;
      var wob = Math.sin(t * 7.5 + 0.6) * amp + (rnd2() - 0.5) * amp * 0.7;
      var dip = Math.abs(t - 0.5) * hh * 0.16;
      ctx.lineTo(x, base + wob - dip);
    }
    ctx.closePath();
    var hg = ctx.createLinearGradient(cx - hw * 0.8, cy - hh * 1.1, cx + hw * 0.9, cy + hh * 0.1);
    hg.addColorStop(0, shade(hair, st === 'buzz' ? 4 : 10));
    hg.addColorStop(0.38, hair);
    hg.addColorStop(1, shade(hairD, -34));
    ctx.globalAlpha = st === 'buzz' ? 0.88 : 1;
    ctx.fillStyle = hg;
    ctx.fill();
    ctx.globalAlpha = 1;
    ctx.clip();
    // شعيرات
    var n = st === 'buzz' ? 700 : 1000;
    for (var k = 0; k < n; k++) {
      var sx = cx - hw * 1.1 + rnd2() * hw * 2.2;
      var sy = cy - hh * 1.18 + rnd2() * hh * 1.05;
      var bright = rnd2() > 0.68;
      ctx.strokeStyle = bright ? rgba(hairL, 0.04 + rnd2() * 0.22) : rgba(hairD, 0.06 + rnd2() * 0.44);
      ctx.lineWidth = 0.6 + rnd2() * 0.9;
      ctx.beginPath();
      ctx.moveTo(sx, sy);
      ctx.quadraticCurveTo(sx + (rnd2() - 0.5) * 8, sy + 7, sx + (rnd2() - 0.5) * 15, sy + 15 + rnd2() * 13);
      ctx.stroke();
    }
    // لمعة على أعلى الراس
    glow(ctx, cx - hw * 0.34, cy - hh * 1.00, hw * 0.40, hh * 0.10, st === 'buzz' ? 0.07 : 0.13, 6);
    ctx.restore();
    if (st === 'curly' || st === 'afro') {
      for (var c = 0; c < 30; c++) {
        var ang = -2.85 + c / 30 * 2.7;
        sEll(ctx, cx + Math.cos(ang) * hw * 1.0, cy - hh * 0.52 + Math.sin(ang) * hh * 0.52, hw * 0.15, hw * 0.15, rgba(hair, 0.85), 1);
      }
    }
    // صدغ متدرج + حافة شعر ناعمة (بلا خط حاد)
    ctx.save();
    facePath(ctx, g); ctx.clip();
    ctx.filter = 'blur(3px)';
    ctx.strokeStyle = rgba(hair, 0.5);
    ctx.lineWidth = 3;
    ctx.beginPath();
    for (var q = 0; q <= 20; q++) {
      var tq = q / 20, xq = cx - hw * 0.98 + hw * 1.96 * tq;
      var wobq = Math.sin(tq * 7.5 + 0.6) * amp + (rnd2() - 0.5) * amp * 0.7;
      var dipq = Math.abs(tq - 0.5) * hh * 0.16;
      if (q === 0) ctx.moveTo(xq, base + wobq - dipq + 2);
      else ctx.lineTo(xq, base + wobq - dipq + 2);
    }
    ctx.stroke();
    ctx.restore();
    if (st === 'fade' || st === 'buzz') mult(ctx, cx, cy - hh * 0.02, hw * 1.02, hh * 0.30, 0.12, 8);
  }

  function rimLight(ctx, g) {
    ctx.save();
    ctx.globalCompositeOperation = 'screen';
    ctx.filter = 'blur(2.5px)';
    ctx.strokeStyle = 'rgba(190,220,255,.30)';
    ctx.lineWidth = 3;
    ctx.beginPath();
    ctx.moveTo(g.cx - g.hw * 0.92, g.cy - g.hh * 0.60);
    ctx.bezierCurveTo(g.cx - g.hw * 1.06, g.cy - g.hh * 0.10, g.cx - g.hw * 1.02, g.cy + g.hh * 0.30, g.cx - g.hw * 0.66, g.cy + g.hh * 0.76);
    ctx.stroke();
    ctx.restore();
  }

  var _hi = null;
  function drawPortrait(canvas, data) {
    var SS = 2;
    if (!_hi) { _hi = document.createElement('canvas'); _hi.width = PW * SS; _hi.height = PH * SS; }
    var ctx = _hi.getContext('2d');
    ctx.setTransform(1, 0, 0, 1, 0, 0);
    ctx.clearRect(0, 0, _hi.width, _hi.height);
    ctx.setTransform(SS, 0, 0, SS, 0, 0);
    var L = data.look || {};
    var rnd2 = hashRng(data.id || data.name);
    var T = faceTraits(data.id || data.name, rnd2);
    var g = pgeom(L.headShape || 'oval', T);
    // اختلاف طبيعي بسيط بين الوشوش
    var wob = (rnd2() - 0.5) * 3;
    g.cx += wob;
    var sk = L.skin || '#b98a63';
    var hair = L.hair || '#1a1208';
    var hairD = shade(hair, -38), hairL = shade(hair, 18);
    var iris = irisFor(data);
    var cHi = shade(sk, 16), cLight = shade(sk, 2), cMid = shade(sk, -10), cSh = shade(sk, -34), cDeep = shade(sk, -52);

    hairBack(ctx, L, g, hair, hairD, hairL);
    bust(ctx, L, g, sk);

    var base = ctx.createRadialGradient(g.cx - g.hw * 0.50, g.cy - g.hh * 0.34, g.hw * 0.06, g.cx + g.hw * 0.16, g.cy + g.hh * 0.22, g.hw * 2.1);
    base.addColorStop(0, cHi);
    base.addColorStop(0.22, cLight);
    base.addColorStop(0.50, cMid);
    base.addColorStop(0.80, cSh);
    base.addColorStop(1, cDeep);
    facePath(ctx, g);
    ctx.fillStyle = base;
    ctx.fill();

    ctx.save();
    facePath(ctx, g);
    ctx.clip();
    ctx.save();
    ctx.globalCompositeOperation = 'multiply';
    var sg = ctx.createLinearGradient(g.cx + g.hw * 0.02, 0, g.cx + g.hw * 1.06, 0);
    sg.addColorStop(0, 'rgba(150,96,72,0)');
    sg.addColorStop(0.55, 'rgba(140,86,64,.22)');
    sg.addColorStop(1, 'rgba(120,64,44,.62)');
    ctx.fillStyle = sg;
    ctx.fillRect(g.cx, g.cy - g.hh * 1.1, g.hw * 1.2, g.hh * 2.3);
    ctx.globalCompositeOperation = 'screen';
    var lg = ctx.createLinearGradient(g.cx - g.hw * 1.06, 0, g.cx - g.hw * 0.30, 0);
    lg.addColorStop(0, 'rgba(255,226,186,.18)');
    lg.addColorStop(1, 'rgba(255,226,186,0)');
    ctx.fillStyle = lg;
    ctx.fillRect(g.cx - g.hw * 1.2, g.cy - g.hh * 1.1, g.hw * 1.0, g.hh * 2.3);
    ctx.restore();
    // ملمس الجلد
    for (var mi = 0; mi < 46; mi++) {
      var mxs = g.cx + (rnd2() - 0.5) * g.hw * 1.9;
      var mys = g.cy - g.hh * 0.8 + rnd2() * g.hh * 1.7;
      sEll(ctx, mxs, mys, g.hw * (0.08 + rnd2() * 0.16), g.hh * (0.05 + rnd2() * 0.12),
        rnd2() > 0.5 ? 'rgba(206,112,86,.05)' : 'rgba(96,72,60,.045)', 7);
    }
    // عضم الوجنة
    for (var s = -1; s <= 1; s += 2) {
      glow(ctx, g.cx + s * g.hw * 0.54, g.cy + g.hh * 0.02, g.hw * 0.26, g.hh * 0.07, 0.34, 5, s * 0.25);
      mult(ctx, g.cx + s * g.hw * 0.58, g.cy + g.hh * 0.22, g.hw * 0.26, g.hh * 0.11, 0.34, 6, s * 0.35);
      mult(ctx, g.cx + s * g.hw * 0.44, g.cy + g.hh * 0.40, g.hw * 0.16, g.hh * 0.10, 0.20, 7);
      mult(ctx, g.cx + s * g.hw * 0.92, g.cy - g.hh * 0.30, g.hw * 0.16, g.hh * 0.22, 0.34, 6);
      sEll(ctx, g.cx + s * g.hw * 0.50, g.cy + g.hh * 0.12, g.hw * 0.20, g.hh * 0.07, 'rgba(196,98,76,.12)', 7);
    }
    mult(ctx, g.cx, g.cy - g.hh * 0.17, g.hw * 0.16, g.hh * 0.08, 0.22, 5);
    // جبهة
    glow(ctx, g.cx - g.hw * 0.24, g.cy - g.hh * 0.62, g.hw * 0.42, g.hh * 0.14, 0.16, 9);
    mult(ctx, g.cx, g.cy - g.hh * 0.94, g.hw * 0.92, g.hh * 0.14, 0.24, 9);
    // فك
    mult(ctx, g.cx, g.cy + g.hh * 0.80, g.hw * 0.80, g.hh * 0.18, 0.22, 9);
    glow(ctx, g.cx - g.hw * 0.55, g.cy + g.hh * 0.42, g.hw * 0.30, g.hh * 0.16, 0.10, 9);
    ctx.restore();

    // أذنين
    for (var e = -1; e <= 1; e += 2) {
      var ex = g.cx + e * g.hw * 0.99, ey = g.cy + g.hh * 0.02;
      var TE = g.T || { ear: 1 };
      sEll(ctx, ex, ey, g.hw * 0.125 * TE.ear, g.hh * 0.175 * TE.ear, shade(sk, -4), 0.6);
      sEll(ctx, ex + e * g.hw * 0.02, ey + g.hh * 0.012, g.hw * 0.055, g.hh * 0.10, 'rgba(60,26,14,.35)', 1.5);
      glow(ctx, ex - e * g.hw * 0.01, ey - g.hh * 0.10, g.hw * 0.09, g.hh * 0.05, 0.18, 2);
    }

    mult(ctx, g.cx, g.cy - g.hh * 0.20, g.hw * 0.72, g.hh * 0.09, 0.18, 8);
    for (var s4 = -1; s4 <= 1; s4 += 2) {
      drawBrow(ctx, g.cx + s4 * EYE_GEO.dx * T.gap, g.cy - g.hh * 0.155 + g.hh * (T.eyeY || 0), EYE_GEO.w * 1.34 * T.eye, g.hh * 0.062 * T.brow, shade(hair, -10), s4);
    }
    for (var s5 = -1; s5 <= 1; s5 += 2) {
      var eyeShift = g.hh * (T.eyeY || 0);
      drawEye(ctx, g.cx + s5 * EYE_GEO.dx * T.gap, g.cy + EYE_GEO.dy + eyeShift, EYE_GEO.w * T.eye, EYE_GEO.h * T.eye, iris, s5);
    }

    drawNose(ctx, g, sk);
    drawBeard(ctx, L, g, hair, hairD, hairL, rnd2);
    drawMouth(ctx, g, sk);
    drawHairTop(ctx, L, g, hair, hairD, hairL, rnd2);
    rimLight(ctx, g);

    // نزّل الصورة على المقاس النهائي ببلور خفيف
    var octx = canvas.getContext('2d');
    octx.setTransform(1, 0, 0, 1, 0, 0);
    octx.clearRect(0, 0, canvas.width, canvas.height);
    octx.save();
    octx.imageSmoothingEnabled = true;
    octx.imageSmoothingQuality = 'high';
    octx.filter = 'blur(' + (0.30 * canvas.width / PW).toFixed(2) + 'px)';
    octx.drawImage(_hi, 0, 0, _hi.width, _hi.height, 0, 0, canvas.width, canvas.height);
    octx.restore();
    // حبيبات على المقاس النهائي
    octx.save();
    for (var i = 0; i < 1400; i++) {
      var px = rnd2() * canvas.width, py = rnd2() * canvas.height;
      octx.fillStyle = 'rgba(255,255,255,' + (0.012 + rnd2() * 0.022) + ')';
      octx.fillRect(px, py, 1, 1);
    }
    octx.restore();
  }

  function drawHero(canvas, data) {
    var ctx = canvas.getContext('2d');
    var w = canvas.width, h = canvas.height;
    ctx.clearRect(0, 0, w, h);
    var L = data.look || {};
    var g = ctx.createRadialGradient(w * 0.5, h * 0.4, 10, w * 0.5, h * 0.55, w * 0.75);
    g.addColorStop(0, rgba(L.accent || '#cfe4ff', 0.20));
    g.addColorStop(0.55, 'rgba(60,90,180,.10)');
    g.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);

    var f = {
      x: 0, face: 1, data: data,
      pose: {
        lean: 0.16, headTilt: 0, rot: 0, scale: 1, yOff: 0,
        handF: { x: 40, y: -46 }, handB: { x: 22, y: -54 },
        footF: { x: 42, y: 0 }, footB: { x: -42, y: 0 }
      }
    };
    var k = h / 520;
    ctx.save();
    ctx.translate(w * 0.52, h - GROUND * k);
    ctx.scale(k, k);
    drawFighter(ctx, f);
    ctx.restore();
  }

  /* كاش صور البورتريه — نفس الوش في الكارت وجوه الحلبة */
  var portImgs = {};
  function portImg(id) {
    if (!id) return null;
    var im = portImgs[id];
    if (!im) {
      im = new Image();
      im.decoding = 'async';
      im.src = 'assets/' + id + '.webp';
      portImgs[id] = im;
    }
    return im;
  }
  function preloadPortraits(list) {
    (list || []).forEach(function (d) { if (d && d.id) portImg(d.id); });
  }
  function portReady(im) { return !!(im && im.complete && im.naturalWidth > 0); }

  return {
    W: 1280, H: 720, GROUND: GROUND,
    HEAD_BOX: HEAD_BOX, EYE_GEO: EYE_GEO, PW: PW, PH: PH,
    portImg: portImg, portReady: portReady, preloadPortraits: preloadPortraits,
    drawArena: drawArena, drawFighter: drawFighter, shadow: shadow,
    drawPortrait: drawPortrait, drawHero: drawHero, shade: shade
  };
})();
