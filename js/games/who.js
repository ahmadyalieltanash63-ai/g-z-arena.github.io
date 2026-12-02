/* GZ Arena — خمّن الشخصية
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {ACT,G,S,db,doc,runTransaction,serverTimestamp,increment,deleteField,$,AVH,esc,pick,clk,sleep,RETRY,toast,sfx,confetti,lock,finalize,me,upd,opt,optRow}=ctx;

/* ===== لعبة 4: خمّن الشخصية ===== */
const WHO={'لاعبين كورة':['محمد صلاح','ميسي','رونالدو','نيمار','مبابي','هالاند','زيدان','أبو تريكة'],'شخصيات ألعاب':['ماريو','سونيك','لينك','كراتوس','ستيف (ماينكرافت)','باك مان','لارا كروفت','بيكاتشو'],'أفلام وكرتون':['سبونج بوب','توم وجيري','باتمان','سبايدرمان','شريك','إلسا','ميكي ماوس','هاري بوتر'],'حيوانات':['أسد','فيل','زرافة','بطريق','دلفين','نمر','قرد','جمل'],'أشياء':['موبايل','كرسي','بلايستيشن','ساعة','مظلة','مفتاح','تلاجة','نظارة'],'أماكن':['الأهرامات','برج إيفل','الكعبة','برج خليفة','تمثال الحرية','الأقصر','المطار','الملعب']};
const QQ=['هل هو شخص حقيقي؟','هل هو من لعبة؟','هل هو حيوان؟','هل هو ذكر؟','هل هو مشهور عالميًا؟','هل هو موجود في مصر؟','هل ممكن تمسكه بإيدك؟','هل هو حي؟','هل هو أكبر من الإنسان؟','هل بيتاكل؟','هل هو رياضي؟','هل بيظهر في فيلم أو كرتون؟'];
const AQ={'نعم':'y','لا':'n','ممكن':'m','مش مهم':'m','صح':'y','غلط':'n'};
Object.assign(G.who,{
  turn:r=>r.state?.thinker,
  lobby:r=>optRow(r,'qmax','عدد الأسئلة',[['15','15'],['20','20'],['30','30']])+optRow(r,'mins','مدة الجولة',[['4','4 دقايق'],['6','6 دقايق'],['10','10 دقايق']]),
  start(r){return{phase:'pick',thinker:pick(r.playerIds),secret:'',qa:{},wrong:{},hint:'',qmax:+opt(r,'qmax','20'),mins:+opt(r,'mins','6'),v:Date.now()}},
  render(r){const st=r.state,th=st.thinker,isTh=me()===th,tp=r.players[th];
    const qa=Object.entries(st.qa).sort((a,b)=>(b[1].s||0)-(a[1].s||0)||b[0].localeCompare(a[0])),nq=qa.filter(([,x])=>x.t==='q').length;
    if(st.phase==='pick')return `<div class="card center"><h2 class="ch">🎭 اللي بيفكر: ${tp?esc(tp.name):'؟'}</h2>${isTh?`<p class="muted">اكتب حاجة في دماغك أو اختار فئة واضغط عشان نقترح لك (محدش هيشوفها)</p><div>${Object.keys(WHO).map(c=>`<button class="chipb" data-a="wsug" data-v="${esc(c)}">${c}</button>`).join('')}</div><input id="wi" placeholder="مثال: ميسي" autocomplete="off" data-enter="wpick"><button class="btn gold" data-a="wpick">تمام</button>`:'<p class="muted">⏳ مستنيينه يختار…</p>'}</div>`;
    if(st.phase==='ask'){const used=new Set(qa.map(([,x])=>x.q)),left=3-(st.wrong?.[me()]||0);
      const feed=qa.map(([k,x])=>`<div class="fq"><div class="fqh"><span class="pav sm">${AVH(r.players[x.u]?.avatar||'')}</span><b>${esc(x.n)}</b>${x.t==='g'?'<span class="tag">تخمين</span>':''}${x.s?`<span class="sq">#${x.s}</span>`:''}</div><div class="fqt">${esc(x.q)}</div>${x.a?`<div class="ans a-${AQ[x.a]}">${x.a}</div>`:isTh?`<div class="row" style="margin-top:6px">${(x.t==='g'?['صح','غلط']:['نعم','لا','ممكن','مش مهم']).map(a=>`<button class="btn sm ${a==='لا'||a==='غلط'?'ghost':''}" data-a="wans" data-k="${k}" data-v="${a}">${a}</button>`).join('')}</div>`:'<span class="muted">⏳ مستني الإجابة</span>'}</div>`).join('');
      return `<div class="card center"><div class="row"><span class="chip">اللي بيفكر: ${tp?esc(tp.name):'؟'}</span><span class="chip gold" id="wt">⏱ ${clk(st.tEnd-Date.now())}</span><span class="chip">الأسئلة ${nq}/${st.qmax}</span></div><div class="bar" style="margin:8px 0"><i style="width:${nq/st.qmax*100}%"></i></div>
      ${isTh?`<div class="secret ok" style="font-size:20px">إنت بتفكر في: ${esc(st.secret)}</div><div class="row">${nq>=8&&!st.hint?'<button class="btn ghost sm" data-a="whint">💡 اديهم تلميح</button>':''}<button class="btn ghost sm" data-a="wdraw">🎨 ${st.draw?'عدّل':'ارسم'} الشخصية</button>${st.draw?'<button class="btn ghost sm" data-a="wdrawdel">🗑 شيل الرسمة</button>':''}<button class="btn ghost sm" data-a="wreveal">🏳 اكشف الإجابة</button></div>`
      :`${left>0?`<div class="row"><input id="wq" placeholder="اكتب سؤالك أو تخمينك" autocomplete="off" data-enter="wask"><button class="btn sm" data-a="wask" data-v="q" ${nq>=st.qmax?'disabled':''}>❓ اسأل</button><button class="btn sm gold" data-a="wask" data-v="g">🎯 خمّن</button></div><p class="muted">محاولات التخمين: ${Array.from({length:3},(_,i)=>`<span class="ms ${i<left?'c-red':'c-mut'}">favorite</span>`).join('')}</p><div>${QQ.map((q,i)=>`<button class="chipb" data-a="wquick" data-v="${i}" ${used.has(q)||nq>=st.qmax?'disabled':''}>${q}</button>`).join('')}</div>`:'<p class="bad">خلصت محاولات التخمين بتاعتك</p>'}`}
      ${st.hint?`<div class="card inner"><span class="ms c-gold">lightbulb</span> تلميح: <b>${esc(st.hint)}</b></div>`:''}
      ${wdv(st)}<div style="margin-top:10px">${feed||'<p class="muted">لسه مفيش أسئلة — ابدأوا!</p>'}</div></div>`}
    const w=st.winner?r.players[st.winner]:null;
    return `<div class="card center"><h2 class="ch">${w?'🎉 '+esc(w.name)+' خمّنها!':st.noPts?'🏳 اتكشفت الإجابة':'🧠 اللي بيفكر كسب!'}</h2><p>الإجابة: <b class="gold" style="font-size:22px">${esc(st.secret)}</b></p><p class="muted">عدد الأسئلة: ${Object.values(st.qa).filter(x=>x.t==='q').length}</p>${wdv(st)}
      ${r.host===me()?'<div class="row"><button class="btn gold" data-a="wnew">🔄 جولة جديدة</button><button class="btn ghost" data-a="tolobby">↩ لوبي</button></div>':'<p class="muted">مستني الهوست…</p>'}</div>`},
  tick(r){const st=r.state;
    const ov=document.getElementById('drw');if(ov&&(st.phase!=='ask'||me()!==st.thinker))ov.remove();
    if(st.phase==='ask'&&st.draw&&me()!==st.thinker){const k=r.id+'|'+st.v+'|'+st.draw.t;if(k!==WDK){WDK=k;toast('🎨 اللي بيفكر نشر رسمة!');sfx('pop')}}
    if(st.phase==='ask'){const t=$('#wt');if(t)t.textContent='⏱ '+clk(st.tEnd-Date.now());if(r.host===me()&&Date.now()>st.tEnd+500)lock('wt'+st.v,()=>wend(r,null,false))}
    if(st.phase==='result'){const win=st.winner?me()===st.winner:(me()===st.thinker&&!st.noPts);lock('wf'+r.id+st.v,()=>{if(win){confetti(40);sfx('win')}return finalize('w'+r.id+st.v,{xp:win?45:15,win,g:'who'})})}}});
/* ---------- خمّن الشخصية: الرسم (اختياري) ---------- */
let WDK='';
const okImg=u=>typeof u==='string'&&u.length<260000&&/^data:image\/(jpeg|png|webp);base64,[A-Za-z0-9+\/=]+$/.test(u);
const wdv=st=>okImg(st.draw?.img)?`<div class="wdv" data-a="wdzoom"><div class="muted" style="margin-bottom:6px">🎨 رسمة من اللي بيفكر — اضغط للتكبير</div><img src="${st.draw.img}" alt="رسمة الشخصية"></div>`:'';
ACT.wdzoom=()=>{const u=ctx.CR?.state?.draw?.img;if(!okImg(u))return;$('#modal').innerHTML=`<div class="modal" data-a="closeauth"><button class="x" data-a="closeauth" style="position:fixed;top:14px;inset-inline-end:14px;z-index:2">✕</button><img src="${u}" alt="" style="max-width:100%;max-height:86vh;border-radius:16px;background:#fffdf7"></div>`};
ACT.wdrawdel=()=>upd({'state.draw':deleteField()});

const PAPER='#fffdf7',DCOL=['#111111','#e11d48','#f97316','#eab308','#16a34a','#2563eb','#7c3aed','#92400e','#ec4899'];
const DRW={v:null,strokes:[],color:'#111111',size:6,tool:'pen',cur:null,base:null};
function dwStroke(x,s){x.strokeStyle=s.c;x.fillStyle=s.c;x.lineWidth=s.w;x.lineCap=x.lineJoin='round';const p=s.p;
  if(p.length===1){x.beginPath();x.arc(p[0][0],p[0][1],s.w/2,0,7);x.fill();return}
  x.beginPath();x.moveTo(p[0][0],p[0][1]);for(let i=1;i<p.length-1;i++){x.quadraticCurveTo(p[i][0],p[i][1],(p[i][0]+p[i+1][0])/2,(p[i][1]+p[i+1][1])/2)}
  x.lineTo(p[p.length-1][0],p[p.length-1][1]);x.stroke()}
function dwRedraw(){const c=document.getElementById('dwc');if(!c)return;const x=c.getContext('2d');x.fillStyle=PAPER;x.fillRect(0,0,c.width,c.height);
  if(DRW.base)x.drawImage(DRW.base,0,0,c.width,c.height);DRW.strokes.forEach(st=>dwStroke(x,st))}
function dwUI(){document.querySelectorAll('#drw .dw-c').forEach(b=>b.classList.toggle('on',DRW.tool==='pen'&&b.dataset.v===DRW.color));
  document.querySelectorAll('#drw [data-a="dwsz"]').forEach(b=>b.classList.toggle('on',+b.dataset.v===DRW.size));
  document.querySelectorAll('#drw [data-a="dwtool"]').forEach(b=>b.classList.toggle('on',b.dataset.v===DRW.tool))}
function dwInit(){const c=document.getElementById('dwc'),x=c.getContext('2d');
  const pos=e=>{const r=c.getBoundingClientRect();return[(e.clientX-r.left)*c.width/r.width,(e.clientY-r.top)*c.height/r.height]};
  c.addEventListener('pointerdown',e=>{e.preventDefault();if(DRW.strokes.length>=300)return toast('الرسمة كبرت — امسح أو انشر','bad');
    try{c.setPointerCapture(e.pointerId)}catch{}
    DRW.cur={c:DRW.tool==='eraser'?PAPER:DRW.color,w:DRW.tool==='eraser'?DRW.size*2.4:DRW.size,p:[pos(e)]};DRW.strokes.push(DRW.cur);dwStroke(x,DRW.cur)});
  c.addEventListener('pointermove',e=>{if(!DRW.cur)return;e.preventDefault();const p=pos(e),a=DRW.cur.p[DRW.cur.p.length-1];if(Math.hypot(p[0]-a[0],p[1]-a[1])<1.5)return;
    DRW.cur.p.push(p);x.strokeStyle=DRW.cur.c;x.lineWidth=DRW.cur.w;x.lineCap=x.lineJoin='round';x.beginPath();x.moveTo(a[0],a[1]);x.lineTo(p[0],p[1]);x.stroke()});
  const end=()=>{if(DRW.cur){DRW.cur=null;dwRedraw()}};c.addEventListener('pointerup',end);c.addEventListener('pointercancel',end);
  dwRedraw();dwUI()}
ACT.wdraw=()=>{const st=ctx.CR?.state;if(!st||st.phase!=='ask'||me()!==st.thinker||document.getElementById('drw'))return;
  const key=ctx.CR.id+'|'+st.v;if(DRW.v!==key)Object.assign(DRW,{v:key,strokes:[],base:null,color:'#111111',size:6,tool:'pen',cur:null});
  const d=document.createElement('div');d.id='drw';
  d.innerHTML=`<div class="dw-box"><div class="dw-h"><div><b>🎨 ارسم الشخصية</b><div class="muted" style="font-size:12px">اختياري — اللاعبين هيشوفوا الرسمة اللي تنشرها</div></div><button data-a="drwclose" aria-label="إغلاق">✕</button></div>
  <canvas id="dwc" width="480" height="360"></canvas>
  <div class="dw-tools">${DCOL.map(c=>`<button class="dw-c" style="background:${c}" data-a="dwcol" data-v="${c}" aria-label="لون"></button>`).join('')}</div>
  <div class="dw-tools"><button class="btn ghost sm" data-a="dwtool" data-v="pen">✏️ قلم</button><button class="btn ghost sm" data-a="dwtool" data-v="eraser">🧽 ممحاة</button>${[3,6,12].map(n=>`<button class="dw-s" data-a="dwsz" data-v="${n}" aria-label="حجم"><i style="width:${n+4}px;height:${n+4}px"></i></button>`).join('')}<button class="btn ghost sm" data-a="dwundo">↩ تراجع</button><button class="btn ghost sm" data-a="dwclear">🗑 مسح</button></div>
  <div class="row" style="justify-content:center;gap:8px"><button class="btn gold" data-a="dwpub">📤 انشر للاعبين</button><button class="btn ghost" data-a="drwclose">إغلاق</button></div></div>`;
  document.body.append(d);dwInit();
  if(!DRW.strokes.length&&okImg(st.draw?.img)){const im=new Image();im.onload=()=>{if(!DRW.strokes.length){DRW.base=im;dwRedraw()}};im.src=st.draw.img}};
ACT.drwclose=()=>{const d=document.getElementById('drw');if(d)d.remove()};
ACT.dwcol=el=>{DRW.color=el.dataset.v;DRW.tool='pen';dwUI()};
ACT.dwsz=el=>{DRW.size=+el.dataset.v;dwUI()};
ACT.dwtool=el=>{DRW.tool=el.dataset.v;dwUI()};
ACT.dwundo=()=>{DRW.strokes.pop();dwRedraw()};
ACT.dwclear=()=>{DRW.strokes=[];DRW.base=null;dwRedraw()};
ACT.dwpub=async()=>{const st=ctx.CR?.state;if(!st||st.phase!=='ask'||me()!==st.thinker)return;
  if(!DRW.strokes.length&&!DRW.base)return toast('ارسم حاجة الأول 🙂','bad');
  const c=document.getElementById('dwc');let q=.72,img=c.toDataURL('image/jpeg',q);while(img.length>150000&&q>.3){q-=.12;img=c.toDataURL('image/jpeg',q)}
  if(img.length>150000)return toast('الرسمة تقيلة — بسّطها شوية','bad');
  await upd({'state.draw':{img,t:Date.now()}});ACT.drwclose();toast('اتنشرت الرسمة ✅','ok')};
ACT.wsug=el=>{const l=WHO[el.dataset.v],i=$('#wi');if(l&&i)i.value=pick(l)};
ACT.wpick=()=>{const v=$('#wi').value.trim();if(!v)return;return upd({'state.secret':v,'state.phase':'ask','state.tEnd':Date.now()+ctx.CR.state.mins*60000})};
/* إرسال سؤال/تخمين: Transaction بيدّي كل رسالة رقم تسلسلي (#1, #2…) من السيرفر، والقواعد بتمنع رسالتين في نفس الثانية في الغرفة —
   لو حد سبقك بنفس اللحظة رسالتك بتتبعت أوتوماتيك في الثانية اللي بعدها بدل ما تضيع */
let WBUSY=false;
async function wpush(t,txt){
  if(WBUSY||!ctx.CR)return false;WBUSY=true;const rid=ctx.CR.id;
  try{
    for(let i=0;i<5;i++){
      let res;
      try{
        res=await runTransaction(db,async tx=>{
          const ref=doc(db,'rooms',rid),sn=await tx.get(ref);if(!sn.exists())return 'gone';
          const st=sn.data().state||{};
          if(st.phase!=='ask'||st.thinker===me())return 'closed';
          const qa=Object.values(st.qa||{});
          if(qa.some(x=>x.q===txt))return 'dup';
          if(t==='q'&&qa.filter(x=>x.t==='q').length>=(st.qmax||20))return 'full';
          if(t==='g'&&(st.wrong?.[me()]||0)>=3)return 'nog';
          const seq=(st.seq||0)+1;
          tx.update(ref,{[`state.qa.${String(seq).padStart(5,'0')}`]:{u:me(),n:S.profile.name,t,q:txt,a:null,s:seq},'state.seq':seq,'state.lastT':serverTimestamp()});
          return 'ok'});
      }catch(e){
        if(RETRY.includes(e.code)&&i<4){await sleep(1100+Math.random()*500);continue}
        console.error(e);toast('مقدرتش أبعت — جرّب تاني','bad');return false}
      if(res==='ok'){sfx('pop');return true}
      toast({dup:'السؤال ده اتسأل قبل كده',full:'الأسئلة خلصت',nog:'خلصت تخميناتك',closed:'الجولة مش شغالة دلوقتي',gone:'الغرفة اتقفلت'}[res]||'مقدرتش أبعت','bad');return false}
    return false
  }finally{WBUSY=false}}
ACT.wask=el=>{const i=$('#wq');if(!i)return;const t=el.dataset?.v==='g'?'g':'q',txt=i.value.trim();if(!txt)return;i.value='';return wpush(t,txt).then(ok=>{const j=$('#wq');if(!ok&&j&&!j.value)j.value=txt})};
ACT.wquick=el=>wpush('q',QQ[+el.dataset.v]);
function wend(r,winner,noPts){const st=r.state,nq=Object.values(st.qa).filter(x=>x.t==='q').length,o={'state.phase':'result','state.winner':winner||null,'state.noPts':!!noPts};
  if(!noPts){if(winner){o[`players.${winner}.score`]=increment(Math.max(30,100-nq*4));o[`players.${st.thinker}.score`]=increment(30)}else o[`players.${st.thinker}.score`]=increment(60)}return upd(o)}
ACT.wans=async el=>{const k=el.dataset.k,a=el.dataset.v,it=ctx.CR.state.qa[k];if(!it||it.a)return;sfx(AQ[a]==='y'?'ok':'pop');
  const o={[`state.qa.${k}.a`]:a};if(it.t==='g'&&a==='غلط')o[`state.wrong.${it.u}`]=(ctx.CR.state.wrong?.[it.u]||0)+1;await upd(o);
  if(it.t==='g'&&a==='صح')return wend(ctx.CR,it.u,false);
  const nq=Object.values(ctx.CR.state.qa).filter(x=>x.t==='q').length;if(it.t==='q'&&nq>=ctx.CR.state.qmax)return wend(ctx.CR,null,false)};
ACT.wreveal=()=>wend(ctx.CR,null,true);
ACT.whint=async()=>{const h=await gzPrompt('اكتب التلميح (من غير ما تقول الإجابة):','',{icon:'💡'});if(h&&h.trim())return upd({'state.hint':h.trim()})};
ACT.wnew=()=>{const st=ctx.CR.state,po=ctx.promoteSpecs(ctx.CR,{}),ids=po.playerIds||ctx.CR.playerIds,n=ids[(ids.indexOf(st.thinker)+1)%ids.length];return upd({...po,state:{phase:'pick',thinker:n,secret:'',qa:{},wrong:{},hint:'',qmax:st.qmax,mins:st.mins,v:Date.now()}})};
}
