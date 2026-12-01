/* GZ Arena — كاش الأفاتارات واللوجو: الصورة بتتحمّل أول مرة بس وبعد كده بتظهر فورًا من الجهاز (حتى لو النت ضعيف) */
const CACHE = 'gz-assets-v1';

self.addEventListener('install', () => self.skipWaiting());
self.addEventListener('activate', e => e.waitUntil(
  caches.keys()
    .then(ks => Promise.all(ks.filter(k => k.startsWith('gz-') && k !== CACHE).map(k => caches.delete(k))))
    .then(() => self.clients.claim())
));

self.addEventListener('fetch', e => {
  const r = e.request, u = new URL(r.url);
  if (r.method !== 'GET' || u.origin !== location.origin || !(u.pathname.includes('/assets/avatars/') || u.pathname === '/Logo.png' || u.pathname === '/assets/verified.png')) return;
  e.respondWith(caches.open(CACHE).then(async c => {
    const hit = await c.match(r, { ignoreSearch: true });
    // بنحدّث النسخة في الخلفية (لو الأدمن بدّل صورة بنفس الاسم تظهر في الزيارة اللي بعدها)
    const net = fetch(r).then(res => { if (res && res.ok) c.put(r, res.clone()); return res; }).catch(() => null);
    if (hit) { e.waitUntil(net); return hit; }
    return (await net) || Response.error();
  }));
});
