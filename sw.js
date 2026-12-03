/* GZ Arena — كاش الأفاتارات واللوجو والبانرات: الصورة بتتحمّل أول مرة بس وبعد كده بتظهر فورًا من الجهاز (حتى لو النت ضعيف) */
const CACHE = 'gz-assets-v1';
/* بانرات الألعاب: ثابتة، فبتتحمّل مقدّمًا وقت تسطيب الـ service worker وبتتقدّم من الكاش دايمًا (لو غيّرت صورة، غيّر رقم BANNER_CACHE) */
const BANNER_CACHE = 'gz-banners-v1';
const BANNERS = ['guess', 'spy', 'memory', 'who', 'quiz', 'snake', 'reaction', 'typing', 'chess', 'zero'].map(k => '/assets/banners/' + k + '.webp');

self.addEventListener('install', e => {
  e.waitUntil(caches.open(BANNER_CACHE).then(c => Promise.all(BANNERS.map(u => c.match(u).then(h => h || c.add(u)).catch(() => {})))));
  self.skipWaiting();
});
self.addEventListener('activate', e => e.waitUntil(
  caches.keys()
    .then(ks => Promise.all(ks.filter(k => k.startsWith('gz-') && k !== CACHE && k !== BANNER_CACHE).map(k => caches.delete(k))))
    .then(() => self.clients.claim())
));

self.addEventListener('fetch', e => {
  const r = e.request, u = new URL(r.url);
  if (r.method !== 'GET' || u.origin !== location.origin) return;
  if (u.pathname.startsWith('/assets/banners/')) {
    // cache-first: البانر مابيتغيّرش، فمفيش طلب شبكة لو موجود
    e.respondWith(caches.open(BANNER_CACHE).then(async c => {
      const hit = await c.match(r, { ignoreSearch: true });
      if (hit) return hit;
      try { const res = await fetch(r); if (res && res.ok) c.put(r, res.clone()); return res; } catch { return Response.error(); }
    }));
    return;
  }
  if (!(u.pathname.includes('/assets/avatars/') || u.pathname === '/Logo.png')) return;
  e.respondWith(caches.open(CACHE).then(async c => {
    const hit = await c.match(r, { ignoreSearch: true });
    // بنحدّث النسخة في الخلفية (لو الأدمن بدّل صورة بنفس الاسم تظهر في الزيارة اللي بعدها)
    const net = fetch(r).then(res => { if (res && res.ok) c.put(r, res.clone()); return res; }).catch(() => null);
    if (hit) { e.waitUntil(net); return hit; }
    return (await net) || Response.error();
  }));
});
