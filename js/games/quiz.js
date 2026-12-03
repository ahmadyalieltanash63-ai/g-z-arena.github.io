/* GZ Arena — جيمر كويز
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {gBanner,ACT,S,QG,db,collection,query,where,getDocs,increment,$,esc,shuffle,toast,sfx,confetti,amodal,gIco,warmGames,view,LD,listen,finalize,best,FL,acOn,acVal}=ctx;

const BUILTIN_Q=[
{game:'hollow',q:'إيه اسم المملكة اللي بتدور فيها أحداث Hollow Knight؟',o:['هالونست (Hallownest)','دورتماوث','جرايف باث','كينغدوم هارت'],c:0},
{game:'hollow',q:'إيه العملة اللي بتجمعها في اللعبة؟',o:['جيو (Geo)','روبوكس','كوينز','جيمز'],c:0},
{game:'hollow',q:'مين الشركة المطورة للعبة؟',o:['Team Cherry','Nintendo','Ubisoft','Mojang'],c:0},
{game:'hollow',q:'إيه السلاح الأساسي للبطل؟',o:['المسمار (Nail)','القوس','الفأس','السحر فقط'],c:0},
{game:'hollow',q:'إيه اسم الجزء التاني من اللعبة؟',o:['Silksong','Hollow Night','Shadow Knight','Void Heart'],c:0},
{game:'pubg',q:'إيه الاسم الكامل للعبة؟',o:["PlayerUnknown's Battlegrounds",'Player United Battle Ground','Pro Unknown Battle Game','Public Battle Ground'],c:0},
{game:'pubg',q:'كام لاعب في الماتش الكلاسيك على الـPC؟',o:['100','50','200','25'],c:0},
{game:'pubg',q:'إيه اسم أول خريطة في اللعبة؟',o:['Erangel','Miramar','Sanhok','Vikendi'],c:0},
{game:'pubg',q:'جملة الفوز المشهورة في اللعبة؟',o:['Winner Winner Chicken Dinner','Victory Royale','Game Over','You Are The Champion'],c:0},
{game:'pubg',q:'إيه اللي بيضيق على اللاعبين خلال الماتش؟',o:['البلو زون (الدايرة)','النيران بس','الفيضان','الزومبي'],c:0},
{game:'roblox',q:'إيه العملة داخل Roblox؟',o:['Robux','Geo','V-Bucks','Gems'],c:0},
{game:'roblox',q:'إيه الأداة اللي بتصمم بيها الألعاب في Roblox؟',o:['Roblox Studio','Unity Hub','Game Maker','Blender'],c:0},
{game:'roblox',q:'لغة البرمجة المستخدمة في Roblox (نسخة معدّلة منها)؟',o:['Lua / Luau','Python','Java','C#'],c:0},
{game:'roblox',q:'إيه اللعبة المشهورة في Roblox اللي بتتبنى فيها حيوانات أليفة؟',o:['Adopt Me!','Minecraft','Among Us','Fall Guys'],c:0},
{game:'roblox',q:'شكل الشخصيات (الأفاتار) الافتراضي في Roblox قريب من؟',o:['مكعبات (بلوكي)','واقعي','رسوم 2D','بكسل صغير'],c:0}];
const QGP=['linear-gradient(135deg,#8b3dff,#2f7bff)','linear-gradient(135deg,#0a9a9a,#2f7bff)','linear-gradient(135deg,#ff7a00,#c0267a)','linear-gradient(135deg,#16a36b,#6fb800)','linear-gradient(135deg,#c0267a,#7a2cff)'];
const QGR={hollow:'linear-gradient(135deg,#3a4a8a,#0f1b4d)',bomb:'linear-gradient(135deg,#ff4d6d,#ff7a00)',pubg:'linear-gradient(135deg,#ffb400,#b85c00)',roblox:'linear-gradient(135deg,#2f7bff,#00b2ff)'};
async function viewQuiz(){
  view().innerHTML=ctx.QGW?'':LD('بنجهّز الألعاب…');await warmGames();if(!view()||!location.pathname.startsWith('/quiz'))return;
  const qg=k=>QGR[k]||QGP[[...k].reduce((a,c)=>a+c.charCodeAt(0),0)%QGP.length];
  view().innerHTML=`${gBanner('quiz')}<div class="sec"><h2>🧠 جيمر كويز</h2></div><p class="muted">اختار لعبتك وبعدها المستوى (🟢 سهل • 🟡 متوسط • 🔴 صعب) — 10 أسئلة في كل جولة. معاك 3 مساعدات: 50/50 وتخطي و+10 ثواني. كل ما تجاوب صح ورا بعض نقاطك بتتضاعف، وكل ما المستوى أصعب الـXP أكتر!</p>
  <div class="gg" style="margin-top:12px">${Object.entries(QG).map(([k,g])=>`<button class="gc ql" style="--g:${qg(k)}" data-a="qlevel" data-v="${k}">${g.logo?`<span class="ic gl"><img src="${esc(g.logo)}" alt="${esc(g.name)}"></span>`:`<span class="ic">${g.icon}</span>`}<b>${esc(g.name)}</b><span>أفضل نتيجة: ${S.profile.scores?.['quiz_'+k]||0}</span><em class="go">ابدأ التحدي ←</em></button>`).join('')}</div>`;
}
let Q=null;
const mult=s=>s>=5?2:s>=3?1.5:1;
const LVQ={1:{n:'سهل',ic:'🟢',T:25,xp:1,d:'25 ثانية للسؤال • أسئلة بسيطة'},2:{n:'متوسط',ic:'🟡',T:20,xp:1.2,d:'20 ثانية للسؤال • XP ×1.2'},3:{n:'صعب',ic:'🔴',T:15,xp:1.5,d:'15 ثانية للسؤال • XP ×1.5'}};
let QDW=null;const qdata=()=>QDW||(QDW=import('/quizdata.js').then(m=>m.QDATA).catch(e=>{console.error('quizdata',e);return[]}));
ACT.qlevel=el=>{const k=el.dataset.v,g=QG[k];if(!g)return;
  amodal(`<h3 class="ch">${gIco(g,30)} ${esc(g.name)}</h3><p class="muted">اختار مستوى الصعوبة</p><div class="xm" style="grid-template-columns:1fr">${[1,2,3].map(l=>`<button class="btn lg ${l===2?'gold':'ghost'}" data-a="qstart" data-v="${k}" data-l="${l}" style="justify-content:space-between"><span>${LVQ[l].ic} ${LVQ[l].n}</span><small>${LVQ[l].d}</small></button>`).join('')}</div>`)};
ACT.qstart=async el=>{const k=el.dataset.v,lv=+el.dataset.l;if(!lv)return ACT.qlevel(el);$('#modal').innerHTML='';
  let fire=[];try{fire=(await getDocs(query(collection(db,'quizQuestions'),where('game','==',k)))).docs.map(d=>d.data())}catch{}
  const all=fire.map(x=>({...x,l:x.l||2})).concat((await qdata()).filter(x=>x.game===k));
  if(!all.length)all.push(...BUILTIN_Q.filter(x=>x.game===k).map(x=>({...x,l:2})));
  if(!all.length)return toast('لسه مفيش أسئلة للعبة دي — الأدمن هيضيفها قريب','bad');
  const seen=new Set();let pool=[];
  for(const l of [lv,...[1,2,3].filter(x=>x!==lv).sort((a,b)=>Math.abs(a-lv)-Math.abs(b-lv))]){
    shuffle(all.filter(x=>x.l===l&&!seen.has(x.q))).forEach(x=>{if(pool.length<10&&!seen.has(x.q)){seen.add(x.q);pool.push(x)}});if(pool.length>=10)break}
  const qs=shuffle(pool).map(x=>{const cor=x.o[x.c],o=shuffle(x.o);return{q:x.q,o,c:o.indexOf(cor)}}),T=LVQ[lv].T;
  Q={k,lv,T,qs,i:0,score:0,right:0,streak:0,best:0,t:T,tmax:T,locked:false,life:{f:1,s:1,t:1},log:[]};showQ();
  const iv=setInterval(()=>{if(!Q||Q.locked)return;Q.t--;qTick();if(Q.t<=5&&Q.t>0)sfx('tick');if(Q.t<=0)answer(-1)},1000);listen(()=>{clearInterval(iv);Q=null})};
function qTick(){const t=$('#qt');if(t)t.textContent='⏱ '+Q.t;const b=$('#qb');if(b){b.style.width=Math.max(0,Q.t/Q.tmax*100)+'%';b.style.background=Q.t<=5?'var(--bad)':'linear-gradient(90deg,var(--gold),var(--ok))'}}
function showQ(){const q=Q.qs[Q.i];Q.t=Q.T;Q.tmax=Q.T;Q.locked=false;Q.t0=Date.now();Q.cheat=0;
  view().innerHTML=`<div class="card nocopy"><div class="row" style="justify-content:space-between"><span class="chip">${gIco(QG[Q.k])} ${esc(QG[Q.k].name)} ${LVQ[Q.lv].ic}</span><span class="chip">السؤال ${Q.i+1}/${Q.qs.length}</span><span class="chip gold" id="qt">⏱ ${Q.T}</span></div>
  <div class="row" style="justify-content:space-between;margin-top:6px"><span class="chip ok">⭐ ${Q.score}</span><span class="chip c-orange">🔥 سلسلة ${Q.streak}${mult(Q.streak)>1?' • x'+mult(Q.streak):''}</span></div>
  <div class="bar" style="margin-top:8px"><i style="width:${Q.i/Q.qs.length*100}%"></i></div><div class="bar" style="height:8px;margin-top:6px"><i id="qb" style="width:100%;background:linear-gradient(90deg,var(--gold),var(--ok))"></i></div>
  <h3 style="margin:16px 0;line-height:1.7">${esc(q.q)}</h3>${q.o.map((o,i)=>`<button class="opt" id="qo${i}" data-a="qans" data-v="${i}"><b class="lt">${'أبجد'[i]}</b>${esc(o)}</button>`).join('')}
  <div class="row" style="margin-top:10px">${[['f','50/50','content_cut'],['s','تخطي','skip_next'],['t','+10 ثواني','more_time']].map(([k,n,ic])=>`<button class="btn sm ghost" data-a="qlife" data-v="${k}" ${Q.life[k]?'':'disabled'}><span class="ms">${ic}</span> ${n}</button>`).join('')}</div></div>`;
}
ACT.qans=el=>answer(+el.dataset.v);
ACT.qlife=el=>{if(!Q||Q.locked)return;const k=el.dataset.v;if(!Q.life[k])return;Q.life[k]=0;el.disabled=true;const q=Q.qs[Q.i];
  if(k==='f'){shuffle(q.o.map((_,i)=>i).filter(i=>i!==q.c)).slice(0,2).forEach(i=>{const b=$('#qo'+i);if(b){b.disabled=true;b.style.opacity=.25}})}
  else if(k==='t'){Q.t+=10;Q.tmax=Q.T+10;qTick()}
  else{Q.locked=true;Q.log.push({q:q.q,sk:1,c:q.o[q.c]});setTimeout(()=>{if(!Q)return;Q.i++;if(Q.i>=Q.qs.length)endQuiz();else showQ()},300)}};
function answer(i){if(!Q||Q.locked)return;if(i>=0&&acOn('qread')&&Date.now()-Q.t0<acVal('qread'))return toast('اقرا السؤال الأول 😉','bad');Q.locked=true;const q=Q.qs[Q.i],ok=i===q.c&&!Q.cheat;
  document.querySelectorAll('.opt').forEach((b,j)=>{if(j===q.c)b.classList.add('good');else if(j===i)b.classList.add('wrong')});
  if(ok){Q.right++;Q.streak++;Q.best=Math.max(Q.best,Q.streak);const pts=Math.round((10+Math.ceil(Q.t/2))*mult(Q.streak));Q.score+=pts;sfx('ok');toast('صح! +'+pts,'ok')}
  else{Q.streak=0;sfx('bad');toast(Q.cheat?'⚠️ السؤال اتلغى لأنك خرجت من الصفحة':i<0?'الوقت خلص':'غلط','bad')}
  Q.log.push({q:q.q,ok,c:q.o[q.c],a:i>=0?q.o[i]:null});
  setTimeout(()=>{if(!Q)return;Q.i++;if(Q.i>=Q.qs.length)endQuiz();else showQ()},1100)}
async function endQuiz(){const {k,score,right,qs,log}=Q,tot=qs.length;Q.locked=true;
  const stars=right>=tot?3:right>=tot*.7?2:right>=tot*.4?1:0,prev=S.profile.scores?.['quiz_'+k]||0;
  view().innerHTML=`<div class="card center"><div class="stars">${[1,2,3].map(n=>`<span class="ms star ${n<=stars?'on':''}" style="animation-delay:${n*.25}s">star</span>`).join('')}</div><h2 class="ch">خلصت! ${right}/${tot} صح</h2><h1 class="gold">${score} نقطة</h1>
  <p class="muted">${score>prev?'🏆 رقم قياسي جديد!':'أفضل نتيجة: '+prev} • أطول سلسلة: ${Q.best}</p><div class="row"><button class="btn" data-a="qstart" data-v="${k}" data-l="${Q.lv}">🔄 تاني (${LVQ[Q.lv].n})</button><button class="btn ghost" data-a="qlevel" data-v="${k}">⚙️ غيّر المستوى</button><a class="btn ghost" href="/quiz">لعبة تانية</a></div></div>
  <div class="card"><b>مراجعة الإجابات</b>${log.map(x=>`<div class="qa">${esc(x.q)}<br>${x.sk?'⏭':x.ok?'✅':'❌'} الإجابة الصح: <b>${esc(x.c)}</b>${!x.ok&&!x.sk&&x.a?` <span class="muted">— إجابتك: ${esc(x.a)}</span>`:''}</div>`).join('')}</div>`;
  if(right>=tot*.7){confetti();sfx('win')}
  await finalize('q'+Date.now(),{xp:Math.round(score*LVQ[Q.lv].xp),win:right>=tot*.7,g:'quiz',sc:(QG[k]?.name||'')+' '+LVQ[Q.lv].ic+' • '+right+'/'+tot,extra:right===tot?{'scores.quizPerfect':increment(1)}:{}});await best('quiz',Math.min(400,score));await best('quiz_'+k,Math.min(400,score))}
/* منع الغش: لو اللاعب خرج من الصفحة السؤال الحالي مايتحسبش */
FL.q=()=>{if(acOn('qfocus')&&Q&&!Q.locked&&!Q.cheat){Q.cheat=1;toast('⚠️ خرجت من الصفحة — السؤال ده مش هيتحسب','bad');return true}return false};
return {play:viewQuiz};
}
