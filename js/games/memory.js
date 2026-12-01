/* GZ Arena — دبل الذاكرة
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {ACT,G,$,shuffle,sfx,lock,celebrate,finalize,isTop,me,upd,opt,optRow,rankHTML,arrayUnion,increment}=ctx;

/* ===== لعبة 3: دبل الذاكرة ===== */
const MI=['sports_esports','joystick','rocket_launch','local_fire_department','bolt','emoji_events','adjust','diamond','shield','star','favorite','music_note','cake','pets','flight','anchor','key','lightbulb','umbrella','headphones'];
const MCOL=['#4aa0ff','#ff6ad5','#ffb400','#2ee59d','#ff8a2b','#b07bff','#5ee7ff','#ff4d6d'];
const MSIZE={s:8,m:10,l:15},TURN=15000;
Object.assign(G.memory,{
  turn:r=>r.state?.order?.[r.state.turn],
  sig:r=>r.state.v+'|'+r.state.done,
  lobby:r=>optRow(r,'size','حجم اللوحة',[['s','سهل 16'],['m','عادي 20'],['l','صعب 30']])+optRow(r,'peek','معاينة البداية',[['1','نعم'],['0','لا']]),
  start(r){const pairs=MSIZE[opt(r,'size','m')]||10,ic=shuffle(MI).slice(0,pairs),peek=opt(r,'peek','1')==='1';
    return{cards:shuffle([...ic,...ic]),flipped:[],matched:[],turn:0,order:shuffle(r.playerIds),combo:0,moves:0,done:false,phase:peek?'peek':'play',peekEnd:Date.now()+3500,tTurn:Date.now()+(peek?3500:0)+TURN,cols:pairs===15?6:pairs===8?4:5,v:Date.now()}},
  render(r){const st=r.state;
    const grid=`<div class="mem3" style="grid-template-columns:repeat(${st.cols},1fr)">${st.cards.map((c,i)=>`<button class="mcard ${st.done||st.matched.includes(i)?'flip done':st.flipped.includes(i)||st.phase==='peek'?'flip':''}" data-a="mflip" data-v="${i}" data-i="${i}"><div class="mi"><div class="mf mb"><span class="ms">sports_esports</span></div><div class="mf mfr" style="--c:${MCOL[MI.indexOf(c)%8]}"><span class="ms">${c}</span></div></div></button>`).join('')}</div>`;
    return `<div class="card center"><div class="row"><span id="mt" class="chip"></span><span id="mm" class="chip"></span><span id="mc2" class="chip"></span></div><div class="bar" style="max-width:420px;margin:8px auto"><i id="mtb" style="width:100%"></i></div>${grid}<div id="mhost"></div></div>${st.done?rankHTML(r,'🏁 خلصت اللعبة!',`<p class="muted">عدد المحاولات: ${st.moves}</p>`):''}`},
  after(r){this.info(r)},
  patch(r){const st=r.state;document.querySelectorAll('.mcard').forEach(b=>{const i=+b.dataset.i,m=st.matched.includes(i),f=m||st.flipped.includes(i)||st.phase==='peek';b.classList.toggle('flip',f);b.classList.toggle('done',m)});this.info(r)},
  info(r){const st=r.state;if(st.done)return;const t=st.order[st.turn],p=r.players[t],e=$('#mt');if(!e)return;
    e.textContent=st.phase==='peek'?'👀 احفظ الأماكن!':t===me()?'🔥 دورك!':'الدور على '+(p?p.name:'؟');
    $('#mm').textContent='المحاولات: '+st.moves;$('#mc2').textContent=st.combo>1?'⚡ كومبو x'+st.combo:'';
    const w=st.phase==='peek'?Math.max(0,(st.peekEnd-Date.now())/3500*100):Math.max(0,(st.tTurn-Date.now())/TURN*100);$('#mtb').style.width=Math.min(100,w)+'%';
    const h=$('#mhost');if(h)h.innerHTML=r.host===me()&&st.phase==='play'?'<button class="btn ghost sm" data-a="mskip">⏭ تخطي الدور</button>':''},
  tick(r){const st=r.state,now=Date.now();this.info(r);
    if(st.done){lock('mf'+r.id+st.v,()=>{celebrate(r);return finalize('m'+r.id+st.v,{xp:Math.round((r.players[me()]?.score||0)/2)+15,win:isTop(r),g:'memory',sc:(r.players[me()]?.score||0)+' نقطة'})});return}
    if(st.phase==='peek'){if(r.host===me()&&now>st.peekEnd)lock('mp'+st.v,()=>upd({'state.phase':'play','state.tTurn':Date.now()+TURN}));return}
    if(st.flipped.length>=2&&st.order[st.turn]===me()){const [a,b]=st.flipped;
      lock('mr'+st.v+'-'+st.moves,()=>new Promise(res=>setTimeout(res,950)).then(()=>{
        if(st.cards[a]===st.cards[b]){const cb=st.combo+1,pts=10+Math.min(cb-1,4)*5,o={'state.matched':arrayUnion(a,b),'state.flipped':[],'state.combo':cb,'state.moves':st.moves+1,'state.tTurn':Date.now()+TURN,[`players.${me()}.score`]:increment(pts)};
          if(st.matched.length+2>=st.cards.length)o['state.done']=true;sfx('ok');return upd(o)}
        sfx('bad');return upd({'state.flipped':[],'state.turn':(st.turn+1)%st.order.length,'state.combo':0,'state.moves':st.moves+1,'state.tTurn':Date.now()+TURN})}));return}
    if(r.host===me()&&now>st.tTurn+1500&&st.flipped.length<2)lock('mt'+st.v+'-'+st.moves+'-'+st.turn+'-'+st.tTurn,()=>upd({'state.flipped':[],'state.turn':(st.turn+1)%st.order.length,'state.combo':0,'state.tTurn':Date.now()+TURN}))}});
ACT.mflip=el=>{const i=+el.dataset.v,st=ctx.CR.state;if(st.phase!=='play'||st.order[st.turn]!==me()||st.matched.includes(i)||st.flipped.includes(i)||st.flipped.length>=2)return;sfx('flip');return upd({'state.flipped':arrayUnion(i),'state.tTurn':Date.now()+TURN})};
ACT.mskip=()=>upd({'state.flipped':[],'state.turn':(ctx.CR.state.turn+1)%ctx.CR.state.order.length,'state.combo':0,'state.tTurn':Date.now()+TURN});
}
