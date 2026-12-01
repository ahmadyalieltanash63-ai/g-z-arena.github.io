/* GZ Arena — خمّن اللعبة
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {ACT,G,db,collection,getDocs,increment,$,esc,norm,shuffle,toast,sfx,lock,celebrate,finalize,isTop,me,upd,opt,optRow,rankHTML,FL}=ctx;

const BUILTIN_PUZZLES=[
{emoji:'🍄',answer:'سوبر ماريو',aliases:['ماريو','mario','super mario'],level:1},
{emoji:'👻',answer:'باك مان',aliases:['pacman','pac man','باكمان'],level:1},
{emoji:'🧱',answer:'ماينكرافت',aliases:['minecraft','ماين كرافت'],level:1},
{emoji:'⚽',answer:'فيفا',aliases:['fifa','efootball','بيس','pes'],level:2},
{emoji:'🐦',answer:'فلابي بيرد',aliases:['flappy bird','flappybird'],level:2},
{emoji:'🦔',answer:'سونيك',aliases:['sonic'],level:2},
{emoji:'🌻🧟',answer:'نباتات ضد زومبي',aliases:['plants vs zombies','pvz'],level:3},
{emoji:'🐔🛣️',answer:'كروسي رود',aliases:['crossy road'],level:3},
{emoji:'🔫🍗',answer:'ببجي',aliases:['pubg','بابجي'],level:4},
{emoji:'🪲🗡️',answer:'هولو نايت',aliases:['hollow knight'],level:5},
{emoji:'🔴🚀',answer:'أمونج أس',aliases:['among us','امونج اس','among'],level:2},
{emoji:'⚡🐭',answer:'بوكيمون',aliases:['pokemon','pokémon','بيكاتشو'],level:2},
{emoji:'🧱🟦',answer:'تتريس',aliases:['tetris','تيتريس'],level:2},
{emoji:'🚗🔫',answer:'جراند ثفت أوتو',aliases:['gta','جي تي اي','gta v','جراند ثيفت اوتو'],level:3},
{emoji:'🏗️🪂',answer:'فورتنايت',aliases:['fortnite','فورت نايت'],level:3},
{emoji:'🐦😡',answer:'أنجري بيردز',aliases:['angry birds','انجري بيردز'],level:3},
{emoji:'🍬💥',answer:'كاندي كراش',aliases:['candy crush'],level:3},
{emoji:'🗡️🛡️',answer:'زيلدا',aliases:['zelda','the legend of zelda','ليجند اوف زيلدا'],level:4},
{emoji:'🚇🏄',answer:'صب واي سيرفرز',aliases:['subway surfers','subway'],level:4},
{emoji:'🐈🌃',answer:'ستراي',aliases:['stray'],level:5}];
/* ===== لعبة 1: خمّن اللعبة ===== */
const ROUND=45000,INTRO=2800;
const imgs={};const getImg=u=>{if(!imgs[u]){const i=new Image();i.src=u;imgs[u]=i}return imgs[u]};
function rng(s){return()=>{s|=0;s=s+0x6D2B79F5|0;let t=Math.imul(s^s>>>15,1|s);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
function order16(seed){const r=rng(seed),a=[...Array(16).keys()];for(let i=15;i>0;i--){const j=Math.floor(r()*(i+1));[a[i],a[j]]=[a[j],a[i]]}return a}
const off=document.createElement('canvas');off.width=off.height=320;const sm=document.createElement('canvas');
function drawBase(p){
  const c=off.getContext('2d'),W=320;const g=c.createLinearGradient(0,0,W,W);g.addColorStop(0,'#1b2a7a');g.addColorStop(1,'#5a22b8');c.fillStyle=g;c.fillRect(0,0,W,W);
  c.textAlign='center';c.textBaseline='middle';
  if(p.img){const i=getImg(p.img);if(i.complete&&i.naturalWidth){const s=Math.max(W/i.naturalWidth,W/i.naturalHeight),w=i.naturalWidth*s,h=i.naturalHeight*s;c.drawImage(i,(W-w)/2,(W-h)/2,w,h)}else{c.fillStyle='#fff';c.font='20px Cairo';c.fillText('تحميل الصورة…',W/2,W/2)}}
  else{c.fillStyle='#fff';c.font=((p.emoji||'').length>3?W*.3:W*.55)+'px serif';c.fillText(p.emoji||'❓',W/2,W/2+W*.03)}
}
function drawPuzzle(cv,p,mode,a){
  const c=cv.getContext('2d'),W=cv.width;drawBase(p);
  if(mode==='pixel'&&!a.full){const n=Math.max(4,Math.round(5+a.prog*52));sm.width=sm.height=n;const s2=sm.getContext('2d');s2.imageSmoothingEnabled=true;s2.drawImage(off,0,0,n,n);c.imageSmoothingEnabled=false;c.drawImage(sm,0,0,n,n,0,0,W,W)}
  else{c.imageSmoothingEnabled=true;c.drawImage(off,0,0,W,W);
    if(mode==='tiles'&&!a.full){const T=W/4,full=Math.floor(a.hf);
      for(let k=0;k<=Math.min(full,15);k++){const al=k<full?1:a.hf-full;if(al<=.01)continue;const i=a.ord[k],x=(i%4)*T,y=Math.floor(i/4)*T;
        c.globalAlpha=al;c.fillStyle='#0b1030';c.fillRect(x,y,T,T);c.strokeStyle='#2f7bff';c.globalAlpha=al*.5;c.strokeRect(x+.5,y+.5,T-1,T-1);c.globalAlpha=al;c.fillStyle='#8b3dff';c.font='bold '+T*.45+'px Changa';c.textAlign='center';c.textBaseline='middle';c.fillText('?',x+T/2,y+T/2)}
      c.globalAlpha=1}}
  if(a.intro>0){c.fillStyle='rgba(5,8,32,.84)';c.fillRect(0,0,W,W);c.fillStyle='#fff';c.textAlign='center';c.textBaseline='middle';c.font='800 96px Changa';c.fillText(Math.ceil(a.intro/1000),W/2,W/2-8);c.font='700 20px Cairo';c.fillStyle='#ffb400';c.fillText(a.label,W/2,W/2+66)}
}
function gInfo(r){const st=r.state,p=st.seq[st.round],m=Math.min(14,4+(p.level||1)*2),mode=st.round%2?'pixel':'tiles';
  const raw=Date.now()-st.rStart,el=Math.max(0,raw),intro=Math.max(0,-raw),play=st.phase==='play';
  return{p,m,mode,el,intro,full:!play,prog:play?Math.min(1,el/ROUND):1,hf:play?Math.max(0,m-el/(ROUND/(m+1))):0}}
function hintText(ans,prog){const lv=prog>.75?2:prog>.5?1:0;return [...ans].map((ch,k)=>{if(ch===' ')return '  ';return (lv>=1&&k===0)||(lv>=2&&k%3===0)?ch:'_'}).join(' ')+'   ('+ans.replace(/ /g,'').length+' حروف)'}
Object.assign(G.guess,{
  lobby:r=>optRow(r,'rounds','عدد الجولات',[['5','5'],['8','8'],['12','12']]),
  async start(r){let ps=[];try{ps=(await getDocs(collection(db,'puzzles'))).docs.map(d=>d.data())}catch{}
    const n=+opt(r,'rounds','5'),seq=shuffle([...BUILTIN_PUZZLES,...ps]).slice(0,n).sort((a,b)=>(a.level||1)-(b.level||1));
    return{phase:'play',round:0,total:seq.length,seq,rStart:Date.now()+INTRO,solved:{},streak:{},v:Date.now()}},
  render(r){const st=r.state;if(st.phase==='end')return rankHTML(r,'🏁 خلصت اللعبة!');
    const a=gInfo(r),rev=st.phase==='reveal',mine=st.solved[me()],stk=st.streak?.[me()]||0;
    const sv=Object.entries(st.solved).sort((x,y)=>x[1].t-y[1].t).map(([u,x],i)=>`<span class="chip ok">${i===0?'⚡ ':''}${esc(r.players[u]?.name)} +${x.p}</span>`).join('');
    return `<div class="card center nocopy"><div class="row"><span class="chip">الجولة ${st.round+1}/${st.total}</span><span class="chip">مستوى ${a.p.level||1}</span><span class="chip c-purple">${a.mode==='pixel'?'بكسلة':'بازل'}</span>${stk?`<span class="chip c-orange">🔥 ${stk}</span>`:''}<span id="gt" class="chip"></span></div>
    <canvas id="gc" width="320" height="320"></canvas><div class="bar" style="margin:4px auto 8px;max-width:360px"><i id="gtb" style="width:100%"></i></div>
    ${rev?`<h2 class="ok">${esc(a.p.answer)}</h2>`:`<div class="hintp" id="gh"></div>${mine?`<h3 class="ok">جبتها! +${mine.p} ✅</h3>`:`<div class="row"><input id="gi" placeholder="اكتب اسم اللعبة" autocomplete="off" data-enter="gguess"><button class="btn" data-a="gguess">خمّن</button></div>`}`}
    <div style="margin-top:8px">${sv}</div></div>`},
  after(r){this.draw(r)},
  draw(r){const st=r.state;if(st.phase==='end')return;const cv=$('#gc');if(!cv)return;const a=gInfo(r);
    drawPuzzle(cv,a.p,a.mode,{hf:a.hf,prog:a.prog,intro:a.intro,full:a.full,ord:order16(st.v+st.round*77),label:'الجولة '+(st.round+1)+' • مستوى '+(a.p.level||1)});
    const t=$('#gt');if(t)t.textContent=st.phase==='play'?(a.intro>0?'استعد':'⏱ '+Math.max(0,Math.ceil((ROUND-a.el)/1000))+'ث'):'⏸';
    const tb=$('#gtb');if(tb)tb.style.width=(st.phase==='play'&&a.intro<=0?Math.max(0,100-a.el/ROUND*100):st.phase==='play'?100:0)+'%';
    const h=$('#gh');if(h)h.textContent=st.phase==='play'&&a.intro<=0?hintText(a.p.answer,a.prog):''},
  tick(r){this.draw(r);const st=r.state,now=Date.now();
    if(st.phase==='end'){lock('gf'+r.id+st.v,()=>{celebrate(r);return finalize('g'+r.id+st.v,{xp:Math.round((r.players[me()]?.score||0)/2)+20,win:isTop(r),g:'guess',sc:(r.players[me()]?.score||0)+' نقطة'})});return}
    if(r.host!==me())return;
    if(st.phase==='play'){if(now>=st.rStart&&(r.playerIds.every(u=>st.solved[u])||now-st.rStart>ROUND+800))lock('gr'+st.round+st.v,()=>{const o={'state.phase':'reveal','state.rEnd':now};r.playerIds.forEach(u=>{if(!st.solved[u])o[`state.streak.${u}`]=0});return upd(o)})}
    else if(st.phase==='reveal'&&now-st.rEnd>4200)lock('gn'+st.round+st.v,()=>st.round+1>=st.total?upd({'state.phase':'end'}):upd({'state.phase':'play','state.round':st.round+1,'state.rStart':Date.now()+INTRO,'state.solved':{}}))}});
ACT.gguess=async()=>{const inp=$('#gi');if(!inp)return;const v=norm(inp.value);if(!v)return;const st=ctx.CR.state;if(st.phase!=='play'||st.solved[me()]||Date.now()<st.rStart)return;
  if(ctx.acOn('gfocus')&&FL.t>st.rStart-INTRO){inp.value='';sfx('bad');return toast('⚠️ خرجت من الصفحة أثناء الجولة دي — مينفعش تجاوب فيها','bad')}
  const a=gInfo(ctx.CR),ok=[a.p.answer,...(a.p.aliases||[])].some(x=>norm(x)===v);
  if(!ok){inp.value='';inp.classList.add('shake');setTimeout(()=>inp.classList.remove('shake'),400);sfx('bad');toast('غلط… جرّب تاني','bad');return}
  const stk=st.streak?.[me()]||0,base=a.mode==='pixel'?Math.round(20+80*(1-a.prog)):Math.round(20+80*a.hf/a.m),pts=base+Math.min(stk,5)*10;
  sfx('ok');await upd({[`state.solved.${me()}`]:{p:pts,t:Date.now()},[`state.streak.${me()}`]:stk+1,[`players.${me()}.score`]:increment(pts)});toast('صح! +'+pts,'ok')};
}
