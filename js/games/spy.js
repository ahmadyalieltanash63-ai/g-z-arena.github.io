/* GZ Arena — برا السالفة
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {ACT,G,AVH,$,esc,norm,pick,shuffle,clk,toast,sfx,confetti,lock,finalize,me,upd,opt,optRow,paint,view,increment,deleteField}=ctx;

const SPY={'أماكن':['مطار','مستشفى','سينما','مدرسة','شاطئ','مطعم','سوبر ماركت','ملاهي','مسجد','مول','ملعب كورة','محطة قطار'],
'أكلات':['كشري','بيتزا','شاورما','فلافل','ملوخية','برجر','كنافة','فول','مكرونة','سمك','حواوشي','محشي'],
'ألعاب':['ببجي','ماينكرافت','روبلوكس','فيفا','هولو نايت','فورتنايت','كلاش رويال','GTA','أمونج أس','بوكيمون','تتريس','ماريو'],
'حيوانات':['أسد','جمل','قطة','فيل','دلفين','نمر','صقر','حصان','زرافة','بطريق','تمساح','نحلة'],
'مهن':['دكتور','مهندس','طيار','شرطي','طباخ','مدرس','مصمم','سباك','ممثل','لاعب كورة','مبرمج','نجار'],
'أجهزة':['موبايل','لاب توب','تلاجة','غسالة','تليفزيون','راوتر','سماعات','بلايستيشن','كاميرا','مروحة','مكنسة','ساعة ذكية'],
'دول ومدن':['القاهرة','الإسكندرية','دبي','باريس','لندن','طوكيو','نيويورك','مكة','الأقصر','مدريد','روما','إسطنبول'],
'رياضات':['كورة','سباحة','تنس','جمباز','ملاكمة','كرة سلة','جري','ركوب خيل','غوص','كاراتيه','بينج بونج','شطرنج']};
/* ===== لعبة 2: برا السالفة ===== */
const QS=['بتحبه حار ولا بارد؟','ممكن تلاقيه في بيتك؟','بيتاكل ولا بيتلبس ولا بيتلعب بيه؟','بتستخدمه كل يوم؟','سعره غالي ولا رخيص؟','لونه إيه غالبًا؟','تقدر تشيله في شنطتك؟','بتحب تشوفه مع صحابك ولا لوحدك؟','ممكن يخوّف حد؟','موجود في مصر ولا برّه؟','بيتعمل بإيد ولا بماكينة؟','أكتر في الصيف ولا الشتا؟'];
let spyShowUntil=0;
function spyTurn(r){const st=r.state,order=st.order.filter(u=>r.players[u]);if(order.length<2)return '';const idx=Math.floor((Date.now()-st.v)/40000),a=order[idx%order.length],b=order[(idx+1)%order.length];
  return `<b>🎤 الدور دلوقتي</b><p style="margin:6px 0"><span class="chip">${AVH(r.players[a].avatar)} ${esc(r.players[a].name)}</span> يسأل <span class="chip">${AVH(r.players[b].avatar)} ${esc(r.players[b].name)}</span></p><p class="muted">اقتراح سؤال: ${QS[(st.v%97+idx)%QS.length]}</p>`}
Object.assign(G.spy,{
  lobby:r=>optRow(r,'mins','وقت النقاش',[['2','دقيقتين'],['3','3 دقايق'],['5','5 دقايق']]),
  start(r){const cat=pick(Object.keys(SPY)),words=SPY[cat];return{phase:'talk',cat,words,word:pick(words),spy:pick(r.playerIds),order:shuffle(r.playerIds),votes:{},callVote:{},tEnd:Date.now()+(+opt(r,'mins','3'))*60000,v:Date.now()}},
  render(r){const st=r.state,isSpy=me()===st.spy,host=r.host===me(),n=r.playerIds.length;
    if(st.phase==='talk'){const show=Date.now()<spyShowUntil,cv=Object.keys(st.callVote||{}).length,need=Math.ceil(n/2);
      return `<div class="card center"><div class="row"><span class="chip">الفئة: <b>${esc(st.cat)}</b></span><span class="chip gold" id="st">⏱ ${clk(st.tEnd-Date.now())}</span></div>
      ${show?(isSpy?`<div class="secret bad">🕵️ أنت برا السالفة!<br><small>اكتشف الكلمة من كلامهم من غير ما حد يكشفك</small></div>`:`<div class="secret ok">الكلمة: ${esc(st.word)}</div>`):`<button class="secretbtn" data-a="sreveal"><span class="ms">visibility</span> اضغط عشان تشوف دورك (بيختفي بعد 4 ثواني)</button>`}
      <div class="card inner" id="sk">${spyTurn(r)}</div>
      <button class="btn ${st.callVote?.[me()]?'ghost':'gold'}" data-a="scall">🗳 اطلب التصويت (${cv}/${need})</button></div>`}
    if(st.phase==='vote'){const mv=st.votes[me()];
      return `<div class="card center"><h2 class="ch">🗳 مين برا السالفة؟</h2><p class="muted">صوّتوا (${Object.keys(st.votes).length}/${n}) • <span id="sv">${Math.max(0,Math.ceil((st.vEnd-Date.now())/1000))}</span> ث</p><div class="plg">${r.playerIds.filter(u=>r.players[u]&&u!==me()).map(u=>`<button class="pcard ${mv===u?'sel':''}" data-a="scast" data-v="${u}" ${mv?'disabled':''}><span class="pav">${AVH(r.players[u].avatar)}</span><b>${esc(r.players[u].name)}</b></button>`).join('')}</div></div>`}
    if(st.phase==='spyguess')return `<div class="card center"><h2 class="ch">🎯 الجاسوس اتكشف!</h2>${isSpy?`<p>فرصتك الأخيرة… الكلمة إيه؟ <span class="chip gold" id="sg">${Math.max(0,Math.ceil((st.gEnd-Date.now())/1000))}</span></p><div class="plg">${st.words.map(w=>`<button class="chipb" data-a="sguess" data-v="${esc(w)}">${esc(w)}</button>`).join('')}</div>`:'<p class="muted">⏳ الجاسوس بيحاول يخمّن الكلمة…</p>'}</div>`;
    const sp=r.players[st.spy],cnt={};Object.values(st.votes).forEach(x=>cnt[x]=(cnt[x]||0)+1);const mx=Math.max(1,...Object.values(cnt));
    const bars=r.playerIds.filter(u=>r.players[u]).map(u=>`<div class="vb"><span class="nm">${AVH(r.players[u].avatar)} ${esc(r.players[u].name)}</span><div class="vbar"><i style="width:${(cnt[u]||0)/mx*100}%"></i></div><b>${cnt[u]||0}</b></div>`).join('');
    const msg=st.outcome==='spyWin'?(st.guess?'اتكشف بس خمّن الكلمة صح!':'ما حدش كشفه!'):(st.guess?'اتكشف وخمّن غلط!':'اتكشف ومخمنش في الوقت');
    return `<div class="card center"><h2 class="ch">${st.outcome==='spyWin'?'🕵️ الجاسوس كسب!':'🎉 الفريق كسب!'}</h2><p class="muted">${msg}</p><p>الجاسوس كان: <b class="gold">${sp?AVH(sp.avatar)+' '+esc(sp.name):'؟'}</b></p><p>الكلمة: <b class="ok">${esc(st.word)}</b>${st.guess?` <span class="muted">• تخمين الجاسوس: ${esc(st.guess)}</span>`:''}</p>
      <div style="margin:10px 0"><b>نتيجة التصويت</b>${bars}</div>
      ${host?'<div class="row"><button class="btn gold" data-a="snew">🔄 جولة جديدة</button><button class="btn ghost" data-a="tolobby">↩ لوبي</button></div>':'<p class="muted">مستني الهوست…</p>'}</div>`},
  tick(r){const st=r.state,now=Date.now();
    if(st.phase==='talk'){const t=$('#st');if(t)t.textContent='⏱ '+clk(st.tEnd-now);const k=$('#sk');if(k)k.innerHTML=spyTurn(r)}
    if(st.phase==='vote'){const t=$('#sv');if(t)t.textContent=Math.max(0,Math.ceil((st.vEnd-now)/1000))}
    if(st.phase==='spyguess'){const t=$('#sg');if(t)t.textContent=Math.max(0,Math.ceil((st.gEnd-now)/1000))}
    if(st.phase==='result'){const win=(st.outcome==='spyWin')===(me()===st.spy);lock('sf'+r.id+st.v,()=>{if(win){confetti(40);sfx('win')}else sfx('bad');return finalize('s'+r.id+st.v,{xp:win?(me()===st.spy?60:40):15,win,g:'spy',sc:me()===st.spy?'كجاسوس':'كلاعب',extra:win&&me()===st.spy?{spyWins:increment(1)}:{}})});return}
    if(r.host!==me())return;
    if(st.phase==='talk'){const need=Math.ceil(r.playerIds.length/2);if(Object.keys(st.callVote||{}).length>=need||now>st.tEnd)lock('sv'+st.v,()=>upd({'state.phase':'vote','state.vEnd':now+60000}))}
    else if(st.phase==='vote'){if(Object.keys(st.votes).length>=r.playerIds.length||now>st.vEnd)lock('sc'+st.v,()=>spyTally(r))}
    else if(st.phase==='spyguess'&&now>st.gEnd)lock('sg'+st.v,()=>spyEnd(r,'crewWin','',false))}});
function spyTally(r){const st=r.state,t={};Object.values(st.votes).forEach(x=>t[x]=(t[x]||0)+1);const a=Object.entries(t).sort((x,y)=>y[1]-x[1]);const tie=a[1]&&a[1][1]===a[0][1];
  if(a.length&&!tie&&a[0][0]===st.spy)return upd({'state.phase':'spyguess','state.gEnd':Date.now()+25000});
  return spyEnd(r,'spyWin','',true)}
function spyEnd(r,outcome,guess,escaped){const st=r.state,o={'state.phase':'result','state.outcome':outcome,'state.guess':guess||'','state.escaped':!!escaped};
  if(outcome==='crewWin')r.playerIds.filter(u=>u!==st.spy).forEach(u=>o[`players.${u}.score`]=increment(50+(st.votes[u]===st.spy?25:0)));
  else o[`players.${st.spy}.score`]=increment(escaped?100:80);
  return upd(o)}
ACT.sreveal=()=>{spyShowUntil=Date.now()+4000;if(ctx.CR)paint(view());setTimeout(()=>{if(ctx.CR&&ctx.CR.game==='spy'&&ctx.CR.state.phase==='talk')paint(view())},4100)};
ACT.scall=()=>{const k=`state.callVote.${me()}`;return upd({[k]:ctx.CR.state.callVote?.[me()]?deleteField():true})};
ACT.scast=el=>{sfx('pop');return upd({[`state.votes.${me()}`]:el.dataset.v})};
ACT.sguess=el=>{const w=el.dataset.v;return spyEnd(ctx.CR,norm(w)===norm(ctx.CR.state.word)?'spyWin':'crewWin',w,false)};
ACT.snew=()=>{const r=ctx.CR,o=ctx.promoteSpecs(r,{});return upd({...o,state:G.spy.start(o.playerIds?{...r,playerIds:o.playerIds}:r)})};
}
