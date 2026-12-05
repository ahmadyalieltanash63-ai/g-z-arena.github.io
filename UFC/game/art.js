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

  function drawArena(ctx, t, hype) {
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
    for (var m = 0; m < motes.length; m++) {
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

  function drawFighter(ctx, f) {
    var L = (f.data && f.data.look) || {};
    var P = f.pose || {};
    var build = L.build || 1;
    var S = 1.08 * build;

    var ink = '#05060c';
    var body = shade(L.skin || '#b98a63', -84);
    var bodyMid = shade(L.skin || '#b98a63', -74);
    var rimCol = 'rgba(190,218,255,.62)';
    var maskBase = shade(L.skin || '#b98a63', 58);
    var mask = shade(maskBase, -6);
    var eyeCol = L.accent || '#cfe4ff';

    ctx.save();
    ctx.translate(f.x, GROUND + (P.yOff || 0));
    ctx.scale((f.face || 1) * S, S);
    if (P.rot) { ctx.translate(0, -150); ctx.rotate(P.rot); ctx.translate(0, 150); }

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
    bone(ctx, 0, hipY, legB.ex, legB.ey, legB.hx, legB.hy, 26 * build, shade(body, -8), null);
    ctx.fillStyle = ink;
    ctx.beginPath(); ctx.ellipse(legB.hx + 6, legB.hy + 3, 17, 8, 0, 0, 6.3); ctx.fill();

    // دراع خلفية
    var armB = ik(shX, shY, handB.x, handB.y, UA, FA, 1);
    bone(ctx, shX, shY, armB.ex, armB.ey, armB.hx, armB.hy, 19 * build, shade(body, -12), null);
    ctx.fillStyle = ink;
    ctx.beginPath(); ctx.arc(armB.hx, armB.hy, 10 * build, 0, 6.3); ctx.fill();

    // الجذع: سيلويت بخصر
    ctx.fillStyle = bodyMid;
    ctx.beginPath();
    ctx.moveTo(shX - 30 * build, shY - 6);
    ctx.quadraticCurveTo(shX - 46 * build, shY + 46, shX - 34 * build, hipY - 30);
    ctx.quadraticCurveTo(-40 * build, hipY + 4, -34 * build, hipY + 30);
    ctx.lineTo(34 * build, hipY + 30);
    ctx.quadraticCurveTo(40 * build, hipY + 4, shX + 34 * build, hipY - 30);
    ctx.quadraticCurveTo(shX + 46 * build, shY + 46, shX + 30 * build, shY - 6);
    ctx.closePath();
    ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 3; ctx.stroke();
    // إضاءة حافة على الجذع
    ctx.strokeStyle = rimCol; ctx.lineWidth = 2;
    ctx.beginPath();
    ctx.moveTo(shX - 28 * build, shY);
    ctx.quadraticCurveTo(shX - 42 * build, shY + 50, shX - 32 * build, hipY - 26);
    ctx.stroke();

    // عباية فوق الجذع (هدب متدرج)
    ctx.fillStyle = shade(bodyMid, -8);
    ctx.beginPath();
    ctx.moveTo(shX - 34 * build, shY - 2);
    ctx.quadraticCurveTo(shX - 50 * build, hipY - 40, -40 * build, hipY + 34);
    ctx.quadraticCurveTo(0, hipY + 46, 40 * build, hipY + 34);
    ctx.quadraticCurveTo(shX + 50 * build, hipY - 40, shX + 34 * build, shY - 2);
    ctx.closePath();
    ctx.fill();
    ctx.strokeStyle = '#03040a'; ctx.lineWidth = 3; ctx.stroke();
    ctx.strokeStyle = rimCol; ctx.lineWidth = 1.6;
    ctx.beginPath();
    ctx.moveTo(shX - 32 * build, shY + 2);
    ctx.quadraticCurveTo(shX - 46 * build, hipY - 40, -36 * build, hipY + 30);
    ctx.stroke();

    // الشورت
    ctx.fillStyle = L.trunks || '#111';
    ctx.beginPath();
    ctx.moveTo(-30 * build, hipY - 16);
    ctx.lineTo(30 * build, hipY - 16);
    ctx.lineTo(26 * build, hipY + 26);
    ctx.lineTo(6, hipY + 22);
    ctx.lineTo(0, hipY + 8);
    ctx.lineTo(-6, hipY + 22);
    ctx.lineTo(-26 * build, hipY + 26);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = rgba(L.accent || '#ffffff', 0.75); ctx.lineWidth = 2; ctx.stroke();

    // رجل أمامية
    bone(ctx, 0, hipY, legF.ex, legF.ey, legF.hx, legF.hy, 28 * build, bodyMid, rimCol);
    ctx.fillStyle = ink;
    ctx.beginPath(); ctx.ellipse(legF.hx + 6, legF.hy + 3, 18, 8.5, 0, 0, 6.3); ctx.fill();

    // دراع أمامية
    var armF = ik(shX, shY, handF.x, handF.y, UA, FA, 1);
    bone(ctx, shX, shY, armF.ex, armF.ey, armF.hx, armF.hy, 21 * build, body, rimCol);
    // قفاز
    ctx.fillStyle = shade(L.trunks || '#111', -18);
    ctx.beginPath(); ctx.arc(armF.hx, armF.hy, 12 * build, 0, 6.3); ctx.fill();
    ctx.strokeStyle = rgba(L.accent || '#fff', 0.6); ctx.lineWidth = 2; ctx.stroke();

    // الراس: قناع
    var hx = headX, hy = headY;
    if (P.headTilt) { ctx.save(); ctx.translate(hx, hy); ctx.rotate(P.headTilt); ctx.translate(-hx, -hy); }

    // شعر/قبعة على شكل هالة سوداء
    if (L.hair) {
      ctx.fillStyle = ink;
      ctx.beginPath();
      ctx.ellipse(hx - 2, hy - 20, 30, 26, -0.15, 0, 6.3);
      ctx.fill();
    }

    // القناع
    ctx.fillStyle = mask;
    ctx.beginPath();
    ctx.moveTo(hx - 22, hy + 2);
    ctx.quadraticCurveTo(hx - 26, hy - 30, hx, hy - 34);
    ctx.quadraticCurveTo(hx + 26, hy - 30, hx + 22, hy + 2);
    ctx.quadraticCurveTo(hx + 16, hy + 26, hx, hy + 30);
    ctx.quadraticCurveTo(hx - 16, hy + 26, hx - 22, hy + 2);
    ctx.closePath();
    ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 2.6; ctx.stroke();

    // لحية / خط الفك
    if (L.beard) {
      ctx.fillStyle = ink;
      ctx.beginPath();
      ctx.moveTo(hx - 20, hy + 6);
      ctx.quadraticCurveTo(hx, hy + 40, hx + 20, hy + 6);
      ctx.quadraticCurveTo(hx + 10, hy + 22, hx, hy + 24);
      ctx.quadraticCurveTo(hx - 10, hy + 22, hx - 20, hy + 6);
      ctx.closePath(); ctx.fill();
    }

    // عيون مولعة (الشكل المميز للستايل)
    var blink = 1;
    if (P.eyes !== undefined) blink = P.eyes;
    var eyeH = 8 * blink, eyeW = 9;
    ctx.save();
    ctx.shadowColor = eyeCol; ctx.shadowBlur = 16;
    ctx.fillStyle = eyeCol;
    for (var s = -1; s <= 1; s += 2) {
      ctx.beginPath();
      ctx.ellipse(hx + s * 10, hy - 4, eyeW * 0.62, eyeH * 0.62, s * 0.18, 0, 6.3);
      ctx.fill();
    }
    ctx.restore();
    // قلب العين
    ctx.fillStyle = '#ffffff';
    for (var s2 = -1; s2 <= 1; s2 += 2) {
      ctx.beginPath(); ctx.arc(hx + s2 * 10, hy - 5, 2.2, 0, 6.3); ctx.fill();
    }

    // إضاءة حافة على القناع
    ctx.strokeStyle = 'rgba(220,238,255,.35)'; ctx.lineWidth = 1.4;
    ctx.beginPath();
    ctx.moveTo(hx - 20, hy - 18);
    ctx.quadraticCurveTo(hx - 24, hy + 2, hx - 14, hy + 22);
    ctx.stroke();

    if (P.headTilt) ctx.restore();

    // وميض ضربة قوية
    if (P.flash) {
      ctx.fillStyle = 'rgba(255,255,255,' + P.flash.toFixed(2) + ')';
      ctx.beginPath(); ctx.arc(hx, hy, 46, 0, 6.3); ctx.fill();
    }

    ctx.restore();
  }

  function shadow(ctx, x, y, w) {
    ctx.fillStyle = 'rgba(0,0,0,.42)';
    ctx.beginPath(); ctx.ellipse(x, y, w, w * 0.26, 0, 0, 6.3); ctx.fill();
  }

  /* ============ بورتريه للكروت والمتجر ============ */
  function portraitBg(ctx, w, h, L) {
    var g = ctx.createLinearGradient(0, 0, 0, h);
    g.addColorStop(0, '#0a0f22');
    g.addColorStop(0.6, '#070a17');
    g.addColorStop(1, '#04050c');
    ctx.fillStyle = g; ctx.fillRect(0, 0, w, h);

    // هالة خلف الراس
    var glow = ctx.createRadialGradient(w * 0.5, h * 0.36, 4, w * 0.5, h * 0.42, w * 0.62);
    glow.addColorStop(0, rgba(L.accent || '#cfe4ff', 0.30));
    glow.addColorStop(0.5, rgba(L.trunks || '#3355ff', 0.10));
    glow.addColorStop(1, 'rgba(0,0,0,0)');
    ctx.fillStyle = glow; ctx.fillRect(0, 0, w, h);

    // أبراج بعيدة
    spireLayer(ctx, h * 0.72, h * 0.30, w / 7, '#080c1a', 0.9, 5);
    spireLayer(ctx, h * 0.80, h * 0.20, w / 9, '#05070f', 0.95, 17);
    fogBand(ctx, h * 0.72, h * 0.12, '#9dc0ff', 0.10);
    var vg = ctx.createRadialGradient(w / 2, h * 0.45, h * 0.25, w / 2, h * 0.5, h * 0.95);
    vg.addColorStop(0, 'rgba(0,0,0,0)'); vg.addColorStop(1, 'rgba(0,0,0,.7)');
    ctx.fillStyle = vg; ctx.fillRect(0, 0, w, h);
  }

  function headGeom(shape, r) {
    if (shape === 'round') return { w: r * 0.96, h: r * 1.00, jaw: 1.0 };
    if (shape === 'square') return { w: r * 0.92, h: r * 1.06, jaw: 0.9 };
    if (shape === 'long') return { w: r * 0.74, h: r * 1.24, jaw: 0.84 };
    return { w: r * 0.82, h: r * 1.12, jaw: 0.95 };
  }

  function headPath(ctx, cx, cy, g) {
    var w = g.w, h = g.h;
    ctx.beginPath();
    ctx.moveTo(cx - w, cy - h * 0.02);
    ctx.bezierCurveTo(cx - w * 1.02, cy - h * 1.02, cx + w * 1.02, cy - h * 1.02, cx + w, cy - h * 0.02);
    ctx.bezierCurveTo(cx + w * 0.96, cy + h * 0.52 * g.jaw, cx + w * 0.44, cy + h * 0.96, cx, cy + h);
    ctx.bezierCurveTo(cx - w * 0.44, cy + h * 0.96, cx - w * 0.96, cy + h * 0.52 * g.jaw, cx - w, cy - h * 0.02);
    ctx.closePath();
  }

  function drawHairBack(ctx, L, cx, cy, g, ink) {
    var hs = L.hairStyle || 'short', col = L.hair || '#141414';
    if (hs === 'long' || hs === 'afro') {
      ctx.fillStyle = col;
      ctx.beginPath();
      ctx.ellipse(cx, cy - g.h * 0.10, g.w * 1.12, g.h * 1.02, 0, 0, 6.3);
      ctx.fill();
      ctx.beginPath();
      ctx.ellipse(cx, cy + g.h * 0.55, g.w * 1.05, g.h * 0.55, 0, 0, 6.3);
      ctx.fill();
      if (hs === 'afro') {
        for (var i = 0; i < 14; i++) {
          var a = (i / 14) * 6.283;
          ctx.beginPath();
          ctx.arc(cx + Math.cos(a) * g.w * 1.0, cy - g.h * 0.12 + Math.sin(a) * g.h * 0.95, g.w * 0.34, 0, 6.3);
          ctx.fill();
        }
      }
    } else if (hs === 'ponytail') {
      ctx.fillStyle = col;
      ctx.beginPath();
      ctx.ellipse(cx + g.w * 0.95, cy + g.h * 0.15, g.w * 0.30, g.h * 0.62, 0.4, 0, 6.3);
      ctx.fill();
    } else if (hs === 'braids') {
      ctx.strokeStyle = col; ctx.lineCap = 'round';
      for (var b = -1; b <= 1; b++) {
        ctx.lineWidth = g.w * 0.16;
        ctx.beginPath();
        ctx.moveTo(cx + b * g.w * 0.42, cy - g.h * 0.7);
        ctx.quadraticCurveTo(cx + b * g.w * 0.9, cy + g.h * 0.1, cx + b * g.w * 0.72, cy + g.h * 0.9);
        ctx.stroke();
        ctx.fillStyle = L.accent || '#ffd400';
        ctx.beginPath(); ctx.arc(cx + b * g.w * 0.72, cy + g.h * 0.92, g.w * 0.09, 0, 6.3); ctx.fill();
        ctx.fillStyle = col;
      }
    }
  }

  function drawHairTop(ctx, L, cx, cy, g, ink) {
    var hs = L.hairStyle || 'short', col = L.hair || '#141414';
    if (hs === 'bald') {
      ctx.strokeStyle = 'rgba(255,255,255,.10)'; ctx.lineWidth = g.w * 0.09;
      ctx.beginPath(); ctx.arc(cx, cy - g.h * 0.25, g.w * 0.55, 3.5, 5.1); ctx.stroke();
      return;
    }
    if (hs === 'mohawk') {
      ctx.fillStyle = col;
      ctx.beginPath();
      ctx.moveTo(cx - g.w * 0.14, cy - g.h * 0.92);
      ctx.quadraticCurveTo(cx, cy - g.h * 1.22, cx + g.w * 0.14, cy - g.h * 0.92);
      ctx.closePath(); ctx.fill();
      return;
    }
    var hairline = hs === 'buzz' ? -0.40 : hs === 'fade' ? -0.34 : hs === 'curly' ? -0.30 : -0.34;
    ctx.fillStyle = col;
    ctx.beginPath();
    ctx.moveTo(cx - g.w * 0.99, cy - g.h * 0.10);
    ctx.bezierCurveTo(cx - g.w * 1.02, cy - g.h * 0.95, cx + g.w * 1.02, cy - g.h * 0.95, cx + g.w * 0.99, cy - g.h * 0.10);
    ctx.lineTo(cx + g.w * 0.96, cy - g.h * 0.10);
    ctx.bezierCurveTo(cx + g.w * 0.94, cy + g.h * hairline * 0.9, cx - g.w * 0.94, cy + g.h * hairline * 0.9, cx - g.w * 0.96, cy - g.h * 0.10);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 1.6;
    ctx.beginPath();
    ctx.moveTo(cx - g.w * 0.96, cy + g.h * hairline * 0.9);
    ctx.quadraticCurveTo(cx, cy + g.h * (hairline + 0.08), cx + g.w * 0.96, cy + g.h * hairline * 0.9);
    ctx.stroke();
    if (hs === 'curly' || hs === 'afro') {
      for (var i = -2; i <= 2; i++) {
        ctx.beginPath();
        ctx.arc(cx + i * g.w * 0.34, cy - g.h * 0.78 + Math.abs(i) * g.h * 0.05, g.w * 0.22, 0, 6.3);
        ctx.fill();
      }
    }
    if (hs === 'bun') {
      ctx.beginPath();
      ctx.arc(cx, cy - g.h * 1.02, g.w * 0.24, 0, 6.3); ctx.fill();
    }
    if (hs === 'short') {
      ctx.beginPath();
      ctx.moveTo(cx - g.w * 0.9, cy - g.h * 0.45);
      ctx.quadraticCurveTo(cx - g.w * 0.35, cy - g.h * 0.72, cx + g.w * 0.1, cy - g.h * 0.62);
      ctx.quadraticCurveTo(cx - g.w * 0.3, cy - g.h * 0.5, cx - g.w * 0.9, cy - g.h * 0.45);
      ctx.closePath(); ctx.fill();
    }
  }

  function drawBeard(ctx, L, cx, cy, g, ink) {
    var bs = L.beardStyle || 'none';
    if (bs === 'none') return;
    var col = L.hair || '#141414';
    if (bs === 'stubble') {
      ctx.fillStyle = 'rgba(20,20,20,.30)';
      ctx.beginPath();
      ctx.ellipse(cx, cy + g.h * 0.52, g.w * 0.86, g.h * 0.52, 0, 0, 6.3);
      ctx.fill();
      return;
    }
    ctx.fillStyle = col;
    if (bs === 'mustache') {
      ctx.beginPath();
      ctx.ellipse(cx, cy + g.h * 0.34, g.w * 0.44, g.h * 0.10, 0, 0, 6.3);
      ctx.fill();
      return;
    }
    if (bs === 'goatee') {
      ctx.beginPath();
      ctx.ellipse(cx, cy + g.h * 0.72, g.w * 0.30, g.h * 0.26, 0, 0, 6.3);
      ctx.fill();
      ctx.beginPath();
      ctx.ellipse(cx, cy + g.h * 0.34, g.w * 0.40, g.h * 0.09, 0, 0, 6.3);
      ctx.fill();
      return;
    }
    // full / long: على الفك فقط
    var drop = bs === 'long' ? g.h * 1.08 : g.h * 0.94;
    var top = cy + g.h * 0.38;
    ctx.beginPath();
    ctx.moveTo(cx - g.w * 0.88, cy + g.h * 0.16);
    ctx.quadraticCurveTo(cx - g.w * 0.98, cy + g.h * 0.72, cx - g.w * 0.40, drop);
    ctx.quadraticCurveTo(cx, drop + g.h * 0.12, cx + g.w * 0.40, drop);
    ctx.quadraticCurveTo(cx + g.w * 0.92, cy + g.h * 0.72, cx + g.w * 0.88, cy + g.h * 0.16);
    ctx.quadraticCurveTo(cx + g.w * 0.62, top, cx, top);
    ctx.quadraticCurveTo(cx - g.w * 0.62, top, cx - g.w * 0.94, cy + g.h * 0.12);
    ctx.closePath();
    ctx.globalAlpha = 0.88; ctx.fill(); ctx.globalAlpha = 1;
    ctx.beginPath();
    ctx.ellipse(cx, cy + g.h * 0.24, g.w * 0.40, g.h * 0.08, 0, 0, 6.3);
    ctx.fill();
  }

  function headShot(ctx, data, cx, cy, r) {
    var L = data.look || {};
    var ink = '#05060c';
    var skin = L.skin || '#b98a63';
    var g = headGeom(L.headShape || 'oval', r);
    var eyeCol = L.accent || '#cfe4ff';

    // كتفين + شورت بلون الفريق
    ctx.fillStyle = shade(skin, -72);
    ctx.beginPath();
    ctx.moveTo(cx - g.w * 1.85, cy + g.h * 2.6);
    ctx.quadraticCurveTo(cx - g.w * 1.25, cy + g.h * 1.05, cx, cy + g.h * 0.94);
    ctx.quadraticCurveTo(cx + g.w * 1.25, cy + g.h * 1.05, cx + g.w * 1.85, cy + g.h * 2.6);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 2.4; ctx.stroke();

    ctx.fillStyle = L.trunks || '#111';
    ctx.beginPath();
    ctx.moveTo(cx - g.w * 1.5, cy + g.h * 2.6);
    ctx.quadraticCurveTo(cx - g.w * 1.1, cy + g.h * 1.55, cx, cy + g.h * 1.45);
    ctx.quadraticCurveTo(cx + g.w * 1.1, cy + g.h * 1.55, cx + g.w * 1.5, cy + g.h * 2.6);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = rgba(L.accent || '#fff', 0.6); ctx.lineWidth = 2; ctx.stroke();

    // شعر خلفي (طويل / ضفاير / ديل)
    drawHairBack(ctx, L, cx, cy, g, ink);

    // الرقبة
    ctx.fillStyle = shade(skin, -34);
    ctx.fillRect(cx - g.w * 0.30, cy + g.h * 0.72, g.w * 0.60, g.h * 0.5);

    // الوجه
    var grad = ctx.createLinearGradient(cx - g.w, cy - g.h, cx + g.w, cy + g.h);
    grad.addColorStop(0, shade(skin, 34));
    grad.addColorStop(0.5, shade(skin, 10));
    grad.addColorStop(1, shade(skin, -18));
    ctx.fillStyle = grad;
    headPath(ctx, cx, cy, g);
    ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 2.6; ctx.stroke();

    // ظل الفك
    ctx.save();
    headPath(ctx, cx, cy, g); ctx.clip();
    ctx.fillStyle = 'rgba(0,0,0,.10)';
    ctx.beginPath(); ctx.ellipse(cx, cy + g.h * 0.95, g.w * 0.95, g.h * 0.30, 0, 0, 6.3); ctx.fill();
    ctx.restore();

    // شعر فوق
    drawHairTop(ctx, L, cx, cy, g, ink);

    // لمعة الجبهة
    ctx.save(); headPath(ctx, cx, cy, g); ctx.clip();
    var hl = ctx.createRadialGradient(cx - g.w * 0.35, cy - g.h * 0.45, 2, cx - g.w * 0.35, cy - g.h * 0.45, g.w * 1.3);
    hl.addColorStop(0, 'rgba(255,245,225,.22)'); hl.addColorStop(1, 'rgba(255,245,225,0)');
    ctx.fillStyle = hl; ctx.fillRect(cx - g.w * 1.4, cy - g.h * 1.4, g.w * 2.8, g.h * 2.8);
    ctx.restore();

    // حواجب
    ctx.strokeStyle = 'rgba(10,10,14,.85)'; ctx.lineWidth = Math.max(2, g.w * 0.10); ctx.lineCap = 'round';
    for (var s = -1; s <= 1; s += 2) {
      ctx.beginPath();
      ctx.moveTo(cx + s * g.w * 0.60, cy - g.h * 0.30);
      ctx.lineTo(cx + s * g.w * 0.24, cy - g.h * 0.34);
      ctx.stroke();
    }

    // عيون مولعة (لغة الستايل)
    ctx.save();
    ctx.shadowColor = eyeCol; ctx.shadowBlur = 26;
    ctx.fillStyle = eyeCol;
    for (var s2 = -1; s2 <= 1; s2 += 2) {
      ctx.beginPath();
      ctx.ellipse(cx + s2 * g.w * 0.40, cy - g.h * 0.06, g.w * 0.26, g.h * 0.17, s2 * 0.14, 0, 6.3);
      ctx.fill();
    }
    ctx.restore();
    ctx.fillStyle = '#fff';
    for (var s3 = -1; s3 <= 1; s3 += 2) {
      ctx.beginPath(); ctx.arc(cx + s3 * g.w * 0.40, cy - g.h * 0.08, g.w * 0.06, 0, 6.3); ctx.fill();
    }

    // لحية
    drawBeard(ctx, L, cx, cy, g, ink);

    // إضاءة حافة شمال
    ctx.strokeStyle = 'rgba(220,238,255,.42)'; ctx.lineWidth = 1.8;
    ctx.beginPath();
    ctx.moveTo(cx - g.w * 0.92, cy - g.h * 0.55);
    ctx.quadraticCurveTo(cx - g.w * 1.02, cy + g.h * 0.10, cx - g.w * 0.62, cy + g.h * 0.82);
    ctx.stroke();
  }

  function drawPortrait(canvas, data) {
    var ctx = canvas.getContext('2d');
    var w = canvas.width, h = canvas.height;
    var L = data.look || {};
    ctx.clearRect(0, 0, w, h);
    portraitBg(ctx, w, h, L);
    headShot(ctx, data, w / 2, h * 0.42, Math.min(w, h) * 0.245);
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

  return {
    W: 1280, H: 720, GROUND: GROUND,
    drawArena: drawArena, drawFighter: drawFighter, shadow: shadow,
    drawPortrait: drawPortrait, drawHero: drawHero, shade: shade
  };
})();
