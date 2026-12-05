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

  function headShot(ctx, data, cx, cy, r) {
    var L = data.look || {};
    var ink = '#05060c';
    var mask = shade(shade(L.skin || '#b98a63', 56), -6);
    var eyeCol = L.accent || '#cfe4ff';

    // كتفين
    ctx.fillStyle = shade(L.skin || '#b98a63', -70);
    ctx.beginPath();
    ctx.moveTo(cx - r * 1.5, cy + r * 2.4);
    ctx.quadraticCurveTo(cx - r * 1.1, cy + r * 0.85, cx, cy + r * 0.75);
    ctx.quadraticCurveTo(cx + r * 1.1, cy + r * 0.85, cx + r * 1.5, cy + r * 2.4);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 2.4; ctx.stroke();

    // كتف بلون الشورت
    ctx.fillStyle = L.trunks || '#111';
    ctx.beginPath();
    ctx.moveTo(cx - r * 1.45, cy + r * 2.4);
    ctx.quadraticCurveTo(cx - r * 1.0, cy + r * 1.25, cx, cy + r * 1.18);
    ctx.quadraticCurveTo(cx + r * 1.0, cy + r * 1.25, cx + r * 1.45, cy + r * 2.4);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = rgba(L.accent || '#fff', 0.55); ctx.lineWidth = 2; ctx.stroke();

    // شعر فوق القناع
    if (L.hair) {
      ctx.fillStyle = ink;
      ctx.beginPath();
      ctx.ellipse(cx, cy - r * 0.72, r * 0.92, r * 0.55, 0, Math.PI, 0);
      ctx.fill();
      ctx.beginPath();
      ctx.moveTo(cx - r * 0.9, cy - r * 0.6);
      ctx.quadraticCurveTo(cx - r * 1.02, cy - r * 0.1, cx - r * 0.86, cy + r * 0.2);
      ctx.lineTo(cx - r * 0.74, cy + r * 0.05);
      ctx.quadraticCurveTo(cx - r * 0.8, cy - r * 0.35, cx - r * 0.7, cy - r * 0.6);
      ctx.closePath(); ctx.fill();
    }
    // قناع الراس
    ctx.fillStyle = mask;
    ctx.beginPath();
    ctx.moveTo(cx - r * 0.78, cy);
    ctx.quadraticCurveTo(cx - r * 0.92, cy - r * 1.05, cx, cy - r * 1.18);
    ctx.quadraticCurveTo(cx + r * 0.92, cy - r * 1.05, cx + r * 0.78, cy);
    ctx.quadraticCurveTo(cx + r * 0.56, cy + r * 0.95, cx, cy + r * 1.05);
    ctx.quadraticCurveTo(cx - r * 0.56, cy + r * 0.95, cx - r * 0.78, cy);
    ctx.closePath(); ctx.fill();
    ctx.strokeStyle = ink; ctx.lineWidth = 2.6; ctx.stroke();

    if (L.beard) {
      ctx.fillStyle = ink;
      ctx.beginPath();
      ctx.moveTo(cx - r * 0.72, cy + r * 0.14);
      ctx.quadraticCurveTo(cx, cy + r * 1.35, cx + r * 0.72, cy + r * 0.14);
      ctx.quadraticCurveTo(cx + r * 0.3, cy + r * 0.8, cx, cy + r * 0.86);
      ctx.quadraticCurveTo(cx - r * 0.3, cy + r * 0.8, cx - r * 0.72, cy + r * 0.14);
      ctx.closePath(); ctx.fill();
    }

    // عيون مولعة
    ctx.save();
    ctx.shadowColor = eyeCol; ctx.shadowBlur = 22;
    ctx.fillStyle = eyeCol;
    for (var s = -1; s <= 1; s += 2) {
      ctx.beginPath();
      ctx.ellipse(cx + s * r * 0.38, cy - r * 0.18, r * 0.24, r * 0.30, s * 0.16, 0, 6.3);
      ctx.fill();
    }
    ctx.restore();
    ctx.fillStyle = '#fff';
    for (var s2 = -1; s2 <= 1; s2 += 2) {
      ctx.beginPath(); ctx.arc(cx + s2 * r * 0.38, cy - r * 0.20, r * 0.07, 0, 6.3); ctx.fill();
    }

    // شنب
    if (L.beard) {
      ctx.fillStyle = ink;
      ctx.beginPath();
      ctx.ellipse(cx, cy + r * 0.30, r * 0.30, r * 0.11, 0, 0, 6.3); ctx.fill();
    }
    // إضاءة حافة
    ctx.strokeStyle = 'rgba(220,238,255,.4)'; ctx.lineWidth = 1.6;
    ctx.beginPath();
    ctx.moveTo(cx - r * 0.70, cy - r * 0.62);
    ctx.quadraticCurveTo(cx - r * 0.86, cy + r * 0.05, cx - r * 0.5, cy + r * 0.8);
    ctx.stroke();
  }

  function drawPortrait(canvas, data) {
    var ctx = canvas.getContext('2d');
    var w = canvas.width, h = canvas.height;
    var L = data.look || {};
    ctx.clearRect(0, 0, w, h);
    portraitBg(ctx, w, h, L);
    headShot(ctx, data, w / 2, h * 0.44, Math.min(w, h) * 0.26);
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
