/* GZ Arena — عناصر الواجهة بهوية الموقع بدل عناصر المتصفح الافتراضية:
   1) نوافذ التأكيد والإدخال:  gzConfirm(msg,{icon,ok,cancel,danger})  •  gzPrompt(msg,default,{icon})  •  gzCopy(msg,text)
   2) القوائم المنسدلة: أي <select> بيتحوّل تلقائيًا لقايمة بنفس الهوية (والـ<select> الأصلي بيفضل موجود ومتزامن، فالكود اللي بيقرا .value أو change مابيتأثرش).
   الملف مستقل (من غير أي اعتماد على index.html). */
(() => {
  const esc = s => String(s).replace(/[&<>"']/g, c => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));

  /* ---------- الستايل ---------- */
  const st = document.createElement('style');
  st.textContent = `
.dlg{position:fixed;inset:0;z-index:95;background:#020410c4;backdrop-filter:blur(8px);-webkit-backdrop-filter:blur(8px);display:flex;align-items:center;justify-content:center;padding:16px;animation:gzf .16s ease-out}
.dlg .dc{position:relative;width:min(400px,100%);padding:38px 20px 18px;margin-top:30px;text-align:center;color:#eef1ff;background:linear-gradient(160deg,#151d4d,#0d1230 70%);border:1px solid #3b4aa8;border-radius:22px;box-shadow:0 0 60px #8b3dff44,0 22px 50px #000b;animation:gzp .2s cubic-bezier(.2,.9,.3,1.2)}
.dlg .di{position:absolute;top:-30px;left:50%;transform:translateX(-50%);width:60px;height:60px;border-radius:19px;display:grid;place-items:center;font-size:30px;border:2px solid transparent;background:linear-gradient(160deg,#18235a,#090d26) padding-box,linear-gradient(135deg,#2f7bff,#8b3dff 55%,#ffb400) border-box;box-shadow:0 8px 20px #0009}
.dlg.dng .di{background:linear-gradient(160deg,#3a1030,#1a0714) padding-box,linear-gradient(135deg,#ff4d6d,#c01848) border-box}
.dlg .dm{margin:0;font:600 16px/1.9 Cairo,sans-serif;white-space:pre-line;overflow-wrap:anywhere}
.dlg .dinp{width:100%;margin:12px 0 0;font:600 15px Cairo,sans-serif;color:#eef1ff;background:#0a0f2a;border:1px solid #26307a;border-radius:12px;padding:10px 12px;outline:none;text-align:start}
.dlg .dinp:focus{border-color:#2f7bff;box-shadow:0 0 0 3px #2f7bff33}
.dlg .dr{display:flex;gap:10px;margin-top:18px}.dlg .dr button{flex:1;font:700 15px Changa,Cairo,sans-serif;border-radius:12px;padding:11px 14px;cursor:pointer;color:#fff;border:0;transition:.15s}
.dlg .dr button:active{transform:scale(.96)}
.dlg .dr .dok{background:linear-gradient(135deg,#ffb400,#ff7a00);color:#2a1700;box-shadow:0 0 16px #ffb40055}
.dlg.dng .dr .dok{background:linear-gradient(135deg,#ff4d6d,#c01848);color:#fff;box-shadow:0 0 16px #ff4d6d55}
.dlg .dr .dno{background:transparent;border:1px solid #26307a;color:#97a0d0}
.dlg .dr button:focus-visible{outline:2px solid #ffffff88;outline-offset:3px}
@keyframes gzf{from{opacity:0}}@keyframes gzp{from{opacity:0;transform:translateY(14px) scale(.94)}}

.gzs{position:relative;display:block}
.gzs>select{position:absolute!important;inset:0;width:100%!important;height:100%!important;opacity:0;pointer-events:none;margin:0!important}
.gzb{width:100%;margin:4px 0;display:flex;align-items:center;justify-content:space-between;gap:8px;text-align:start;font:600 15px Cairo,sans-serif;color:#eef1ff;background:#0a0f2a;border:1px solid #26307a;border-radius:12px;padding:10px 12px;cursor:pointer;transition:.15s}
.gzb span{flex:1;min-width:0;overflow:hidden;text-overflow:ellipsis;white-space:nowrap}
.gzb i{font-style:normal;font-size:12px;color:#8b3dff;transition:transform .2s}
.gzb:hover{border-color:#3b4aa8}
.gzb:focus-visible,.gzb.on{border-color:#2f7bff;box-shadow:0 0 0 3px #2f7bff33;outline:none}
.gzb.on i{transform:rotate(180deg);color:#ffb400}
.gzb:disabled{opacity:.45;cursor:not-allowed}
.cvopt .gzs{display:inline-block}.cvopt .gzb{width:auto;margin:0;padding:6px 8px;font-size:13px}

.gzp{position:fixed;z-index:97;max-height:300px;overflow:auto;padding:6px;background:linear-gradient(170deg,#151d4d,#0d1230);border:1px solid #3b4aa8;border-radius:14px;box-shadow:0 0 40px #8b3dff33,0 16px 36px #000b;animation:gzf .12s ease-out;overscroll-behavior:contain}
.gzp::-webkit-scrollbar{width:10px}
.gzo{display:flex;align-items:center;gap:8px;padding:9px 12px;border-radius:10px;font:600 14px Cairo,sans-serif;color:#eef1ff;cursor:pointer;user-select:none;-webkit-user-select:none}
.gzo.hv{background:#1f2a78}
.gzo.sel{color:#ffb400}.gzo.sel::after{content:"✓";margin-inline-start:auto;font-weight:800}
.gzo.dis{opacity:.4;cursor:not-allowed}
.gzg{padding:8px 12px 4px;font:700 12px Cairo,sans-serif;color:#97a0d0}
@media(prefers-reduced-motion:reduce){.dlg,.dlg .dc,.gzp{animation:none}}
`;
  document.head.appendChild(st);

  /* ---------- النوافذ ---------- */
  function dialog({ icon = '❓', msg = '', ok = 'تمام', cancel = 'إلغاء', danger = false, input = null, readonly = false, copy = false }) {
    return new Promise(res => {
      const prev = document.activeElement;
      const box = document.createElement('div');
      box.className = 'dlg' + (danger ? ' dng' : '');
      box.setAttribute('role', 'alertdialog'); box.setAttribute('aria-modal', 'true');
      box.innerHTML = `<div class="dc"><div class="di" aria-hidden="true">${icon}</div><p class="dm">${esc(msg)}</p>
        ${input !== null ? `<input class="dinp" dir="auto" autocomplete="off" ${readonly ? 'readonly' : ''}>` : ''}
        <div class="dr"><button type="button" class="dok">${esc(ok)}</button>${cancel ? `<button type="button" class="dno">${esc(cancel)}</button>` : ''}</div></div>`;
      const inp = box.querySelector('.dinp'), okb = box.querySelector('.dok');
      if (inp) { inp.value = input; inp.setAttribute('aria-label', msg); }
      box.setAttribute('aria-label', msg);
      let done = false;
      const end = v => {
        if (done) return; done = true;
        document.removeEventListener('keydown', key, true);
        box.remove();
        try { prev && prev.focus && prev.focus({ preventScroll: true }); } catch (e) { }
        res(v);
      };
      const key = e => {
        if (e.key === 'Escape') { e.preventDefault(); e.stopPropagation(); end(inp && !readonly ? null : false); }
        else if (e.key === 'Enter' && (e.target === inp || e.target === document.body || e.target === okb)) { e.preventDefault(); e.stopPropagation(); okb.click(); }
        else if (e.key === 'Tab') { /* الفوكس يلف جوه النافذة */
          const f = [...box.querySelectorAll('input,button')]; if (!f.length) return;
          const i = f.indexOf(document.activeElement), n = e.shiftKey ? (i <= 0 ? f.length - 1 : i - 1) : (i + 1) % f.length;
          e.preventDefault(); f[n].focus();
        }
        else if (e.target !== inp && !box.contains(e.target)) e.stopPropagation();
      };
      okb.onclick = copy ? async () => { /* نسخ الرابط: لو المتصفح منع النسخ الرابط يفضل متحدّد وتنسخه بإيدك */
        try { await navigator.clipboard.writeText(inp.value); okb.textContent = 'اتنسخ ✅'; setTimeout(() => end(true), 650); }
        catch (e) { inp.focus(); inp.select(); okb.textContent = 'انسخه من الخانة'; }
      } : () => end(inp && !readonly ? inp.value : true);
      const no = box.querySelector('.dno'); if (no) no.onclick = () => end(inp && !readonly ? null : false);
      box.addEventListener('pointerdown', e => { if (e.target === box) end(inp && !readonly ? null : false); });
      document.addEventListener('keydown', key, true);
      document.body.appendChild(box);
      if (inp) { inp.focus(); inp.select(); } else okb.focus();
    });
  }
  window.gzConfirm = (msg, o = {}) => dialog({ ...o, msg }).then(v => v === true);
  window.gzPrompt = (msg, def = '', o = {}) => dialog({ icon: '✏️', ok: 'حفظ', ...o, msg, input: def }).then(v => (typeof v === 'string' ? v : null));
  window.gzCopy = (msg, text) => dialog({ icon: '🔗', msg, ok: 'نسخ', cancel: 'إغلاق', input: text, readonly: true, copy: true });

  /* ---------- القوائم المنسدلة ---------- */
  let pop = null;
  const closePop = () => {
    if (!pop) return;
    pop.el.remove(); pop.btn.classList.remove('on'); pop.btn.setAttribute('aria-expanded', 'false');
    ['pointerdown', 'keydown', 'resize', 'scroll'].forEach(ev => document.removeEventListener(ev, pop[ev], true));
    pop = null;
  };
  const optsOf = sel => [...sel.querySelectorAll('option')].map((o, i) => ({ i, t: o.textContent, dis: o.disabled || o.parentElement.disabled, g: o.parentElement.tagName === 'OPTGROUP' ? o.parentElement.label : '' }));

  function openPop(sel, btn) {
    if (pop && pop.sel === sel) return closePop();
    closePop();
    const el = document.createElement('div'); el.className = 'gzp'; el.setAttribute('role', 'listbox');
    let lastG = '', items = [];
    for (const o of optsOf(sel)) {
      if (o.g && o.g !== lastG) { const h = document.createElement('div'); h.className = 'gzg'; h.textContent = o.g; el.appendChild(h); }
      lastG = o.g;
      const d = document.createElement('div');
      d.className = 'gzo' + (o.dis ? ' dis' : '') + (o.i === sel.selectedIndex ? ' sel' : '');
      d.setAttribute('role', 'option'); d.setAttribute('aria-selected', o.i === sel.selectedIndex);
      d.textContent = o.t; d.dataset.i = o.i;
      el.appendChild(d); items.push(d);
    }
    document.body.appendChild(el);
    const r = btn.getBoundingClientRect(), vh = innerHeight, below = vh - r.bottom - 10, above = r.top - 10;
    const up = below < 180 && above > below;
    el.style.minWidth = Math.max(r.width, 140) + 'px';
    el.style.maxHeight = Math.min(300, Math.max(120, up ? above : below)) + 'px';
    const w = el.offsetWidth; let left = Math.min(Math.max(8, r.left), innerWidth - w - 8);
    el.style.left = left + 'px';
    el.style[up ? 'bottom' : 'top'] = (up ? vh - r.top + 6 : r.bottom + 6) + 'px';
    let hv = items.findIndex(d => d.classList.contains('sel')); if (hv < 0) hv = items.findIndex(d => !d.classList.contains('dis'));
    const mark = (n, scroll = true) => {
      items.forEach(d => d.classList.remove('hv'));
      if (items[n]) { items[n].classList.add('hv'); if (scroll) items[n].scrollIntoView({ block: 'nearest' }); }
      hv = n;
    };
    const pick = d => {
      if (!d || d.classList.contains('dis')) return;
      const i = +d.dataset.i; closePop();
      if (sel.selectedIndex !== i) {
        sel.selectedIndex = i;
        sel.dispatchEvent(new Event('input', { bubbles: true }));
        sel.dispatchEvent(new Event('change', { bubbles: true }));
      }
      btn.focus({ preventScroll: true });
    };
    const move = dir => { let n = hv; do { n += dir } while (items[n] && items[n].classList.contains('dis')); if (items[n]) mark(n) };
    pop = {
      el, sel, btn,
      pointerdown: e => { if (!el.contains(e.target) && !btn.contains(e.target)) closePop(); },
      resize: () => closePop(),
      scroll: e => { if (!el.contains(e.target)) closePop(); },
      keydown: e => {
        const k = e.key;
        if (k !== 'Tab') e.stopPropagation(); /* مايوصلش لـ keydown بتاع الزرار (كان بيقفل القايمة) */
        if (k === 'Escape') { e.preventDefault(); e.stopPropagation(); closePop(); btn.focus({ preventScroll: true }); }
        else if (k === 'ArrowDown') { e.preventDefault(); move(1); }
        else if (k === 'ArrowUp') { e.preventDefault(); move(-1); }
        else if (k === 'Home') { e.preventDefault(); mark(items.findIndex(d => !d.classList.contains('dis'))); }
        else if (k === 'End') { e.preventDefault(); let n = items.length - 1; while (n > 0 && items[n].classList.contains('dis')) n--; mark(n); }
        else if (k === 'Enter' || k === ' ') { e.preventDefault(); e.stopPropagation(); pick(items[hv]); }
        else if (k === 'Tab') closePop();
        else if (k.length === 1) { const n = items.findIndex((d, i) => i > hv && d.textContent.trim().toLowerCase().startsWith(k.toLowerCase())); if (n >= 0) mark(n); }
      }
    };
    el.addEventListener('pointerover', e => { const d = e.target.closest('.gzo'); if (d && !d.classList.contains('dis')) mark(items.indexOf(d), false); });
    el.addEventListener('click', e => pick(e.target.closest('.gzo')));
    ['pointerdown', 'keydown', 'resize', 'scroll'].forEach(ev => document.addEventListener(ev, pop[ev], true));
    btn.classList.add('on'); btn.setAttribute('aria-expanded', 'true'); mark(hv);
  }

  function sync(sel) {
    const b = sel._gzb; if (!b) return;
    const o = sel.options[sel.selectedIndex];
    b.firstChild.textContent = o ? o.textContent : '';
    b.disabled = sel.disabled;
  }
  function build(sel) {
    if (sel._gzb || sel.multiple || sel.size > 1 || sel.dataset.native != null) return;
    const w = document.createElement('div'); w.className = 'gzs';
    if (sel.style.flex) w.style.flex = sel.style.flex;
    const b = document.createElement('button'); b.type = 'button'; b.className = 'gzb'; b.innerHTML = '<span></span><i aria-hidden="true">▾</i>';
    b.setAttribute('aria-haspopup', 'listbox'); b.setAttribute('aria-expanded', 'false');
    const lab = sel.id && document.querySelector(`label[for="${sel.id}"]`); if (lab) b.setAttribute('aria-label', lab.textContent.trim());
    sel.parentNode.insertBefore(w, sel); w.append(b, sel);
    sel.tabIndex = -1; sel.setAttribute('aria-hidden', 'true');
    sel._gzb = b;
    b.addEventListener('click', e => { e.preventDefault(); e.stopPropagation(); if (!sel.disabled) openPop(sel, b); });
    b.addEventListener('keydown', e => {
      if (sel.disabled) return;
      if (['ArrowDown', 'ArrowUp', 'Enter', ' '].includes(e.key)) { e.preventDefault(); e.stopPropagation(); openPop(sel, b); }
    });
    sel.addEventListener('change', () => sync(sel));
    sync(sel);
  }
  /* لو الكود غيّر .value أو selectedIndex برمجيًا، الزرار يتحدّث */
  for (const p of ['value', 'selectedIndex']) {
    const d = Object.getOwnPropertyDescriptor(HTMLSelectElement.prototype, p);
    if (d && d.set) Object.defineProperty(HTMLSelectElement.prototype, p, { ...d, set(v) { d.set.call(this, v); sync(this); } });
  }
  const scan = root => { if (root.nodeType !== 1) return; if (root.tagName === 'SELECT') build(root); else root.querySelectorAll && root.querySelectorAll('select').forEach(build); };
  new MutationObserver(ms => {
    for (const m of ms) {
      if (m.type === 'childList') {
        m.addedNodes.forEach(scan);
        const t = m.target; if (t.tagName === 'SELECT' || t.tagName === 'OPTGROUP') sync(t.closest('select'));
      } else if (m.type === 'attributes') sync(m.target);
    }
    if (pop && !pop.btn.isConnected) closePop();
  }).observe(document.documentElement, { childList: true, subtree: true, attributes: true, attributeFilter: ['disabled'] });
  scan(document.documentElement);
})();
