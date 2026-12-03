/* GZ Arena — العملية صفر
   لعبة تعاونية: فريق بيفكّ شفرة قنبلة قبل ما تنفجر. كل لاعب ليه وظيفة (مفكّك / خبير / مراقب).
   القنبلة والدليل بيتولّدوا من نفس البذرة (seed) عند كل لاعب، فالـ state في الغرفة صغير (تقدّم الموديولات بس).
   بيتحمّل وقت الحاجة من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {ACT,G,AVH,$,esc,clk,toast,sfx,confetti,lock,finalize,me,upd,opt,optRow,paint,view}=ctx;

/* ---------- ثوابت ---------- */
const W_COLORS=[{n:'أحمر',h:'#e53935'},{n:'أزرق',h:'#1e88e5'},{n:'أصفر',h:'#fdd835'},{n:'أبيض',h:'#f5f5f5'},{n:'أسود',h:'#2b2b2b'}];
const L_COLORS=[{n:'أحمر',h:'#e53935'},{n:'أزرق',h:'#1e88e5'},{n:'أخضر',h:'#43a047'},{n:'أصفر',h:'#fdd835'}];
const SYMS=['★','☾','♞','☀','✿','⚡','♥','☂','✈','⚓','♪','☘','✂','☠'];
const LETTERS='بتجحدرسشعفقكمن'.split('');
const ALL=['wires','symbols','dial','wheels','rhythm'];
const LEVELS={
  training:{name:'تدريب',time:300,types:['wires','symbols'],xp:20},
  normal:{name:'عادي',time:240,pick:3,xp:40},
  hard:{name:'صعب',time:240,types:ALL,xp:70}};
const MODNAME={wires:'الأسلاك',symbols:'الرموز',dial:'قرص الأرقام',wheels:'عجلات الحروف',rhythm:'الزرار الحساس'};
const ROLENAME={def:'المفكّك',exp:'الخبير',obs:'المراقب'},RI={def:'🔧',exp:'📖',obs:'📡'};
const ROLETIP={def:'قدامك القنبلة: وصّف للفريق اللي شايفه ونفّذ اللي يقولوه.',exp:'معاك الدليل: دوّر فيه وقول للمفكّك يعمل إيه.',obs:'عندك السيريال وإشارة الراديو: بلّغهم للفريق لما يحتاجوهم.'};
const BRIEF=3500;

/* ---------- عشوائي ثابت (من البذرة) ---------- */
function hash(s){let h=1779033703^s.length;for(let i=0;i<s.length;i++){h=Math.imul(h^s.charCodeAt(i),3432918353);h=h<<13|h>>>19}h=Math.imul(h^h>>>16,2246822507);h=Math.imul(h^h>>>13,3266489909);return(h^h>>>16)>>>0}
function rng(seed){let a=hash(seed);return()=>{a|=0;a=a+0x6D2B79F5|0;let t=Math.imul(a^a>>>15,1|a);t=t+Math.imul(t^t>>>7,61|t)^t;return((t^t>>>14)>>>0)/4294967296}}
const shuf=(arr,r)=>{const a=arr.slice();for(let i=a.length-1;i>0;i--){const j=Math.floor(r()*(i+1));[a[i],a[j]]=[a[j],a[i]]}return a};
const ri=(r,n)=>Math.floor(r()*n);
const secs=ms=>Math.max(0,Math.ceil(ms/1000));
const fmt=ms=>{const s=secs(ms),m=Math.floor(s/60),x=s%60;return(m<10?'0':'')+m+':'+(x<10?'0':'')+x};

function genManual(seed){
  const r=rng('manual|'+seed),m={wires:{}};
  [3,4,5].forEach(n=>['odd','even'].forEach(p=>{m.wires[n+p]={color:ri(r,5),fb:ri(r,n)}}));
  m.cols=[0,1,2].map(()=>shuf(SYMS,r).slice(0,7));
  m.mult=shuf([1,2,3,4,5,6,7,8,9],r).slice(0,4);
  const codes=[],seen={};
  while(codes.length<8){let s='';for(let i=0;i<3;i++)s+=LETTERS[ri(r,LETTERS.length)];if(!seen[s]){seen[s]=1;codes.push(s)}}
  m.codes=codes;m.rdig=shuf([0,1,2,3,4,5,6,7,8,9],r).slice(0,4);
  return m;
}
function genBomb(seed,level){
  const M=genManual(seed),r=rng('bomb|'+seed),cfg=LEVELS[level]||LEVELS.training,A='ABCDEFGHJKLMNPRSTUVWXYZ';
  const serial=A[ri(r,A.length)]+A[ri(r,A.length)]+(1000+ri(r,9000)),radio=ri(r,10);
  const types=cfg.types||shuf(ALL,r).slice(0,cfg.pick);
  const mods=types.map(t=>{
    const d={type:t};
    if(t==='wires'){
      const n=3+ri(r,3);d.w=[];for(let i=0;i<n;i++)d.w.push(ri(r,5));
      const rule=M.wires[n+((+serial.slice(-1))%2?'odd':'even')],k=d.w.indexOf(rule.color);
      d.ans=k>=0?k:Math.min(rule.fb,n-1);
    }else if(t==='symbols'){
      for(let tries=0;tries<200;tries++){
        const c=ri(r,3),pick=shuf(M.cols[c],r).slice(0,4);
        const amb=M.cols.some((col,ci)=>ci!==c&&pick.every(s=>col.includes(s)));
        if(!amb){d.col=c;d.order=pick.slice().sort((a,b)=>M.cols[c].indexOf(a)-M.cols[c].indexOf(b));d.show=shuf(pick,r);break}
      }
      if(!d.order){d.order=M.cols[0].slice(0,4);d.show=shuf(d.order,r)}
    }else if(t==='dial'){
      d.lamp=ri(r,4);d.num=1+ri(r,9);d.ans=(d.num*M.mult[d.lamp]+radio)%10;
    }else if(t==='wheels'){
      for(let tr=0;tr<300;tr++){
        const tg=M.codes[ri(r,8)],wh=[];
        for(let w=0;w<3;w++){const set=[tg[w]];while(set.length<5){const l=LETTERS[ri(r,LETTERS.length)];if(!set.includes(l))set.push(l)}wh.push(shuf(set,r))}
        if(M.codes.filter(cd=>wh.every((ws,i)=>ws.includes(cd[i]))).length===1){d.target=tg;d.wh=wh;break}
      }
    }else if(t==='rhythm'){d.lamp=ri(r,4);d.ans=M.rdig[d.lamp]}
    return d;
  });
  return{serial,radio,mods,M};
}
const initMod=d=>d.type==='wires'?{done:false,cut:d.w.map(()=>false)}:d.type==='symbols'?{done:false,p:0}:d.type==='wheels'?{done:false,pos:[0,0,0]}:d.type==='rhythm'?{done:false,hold:false}:{done:false};
let BK='',BB=null;
const bomb=st=>{const k=st.seed+'|'+st.lvl;if(BK!==k){BK=k;BB=genBomb(st.seed,st.lvl)}return BB};

/* ---------- الأدوار ---------- */
function assignRoles(ids,rd){
  const n=ids.length,roles={};ids.forEach(u=>roles[u]=[]);
  if(n===1){roles[ids[0]]=['def','exp','obs'];return roles}
  const o=(rd-1)%n;
  roles[ids[o%n]].push('def');roles[ids[(o+1)%n]].push('exp');
  if(n>=3){roles[ids[(o+2)%n]].push('obs');for(let i=3;i<n;i++)roles[ids[(o+i)%n]].push('exp')}
  else roles[ids[(o+1)%n]].push('obs');
  return roles;
}

/* ---------- حساب النقاط ---------- */
const xpFor=(r,st)=>{
  if(st.res!=='win')return 8;
  const cfg=LEVELS[st.lvl]||LEVELS.training,frac=Math.min(1,st.left/(cfg.time*1000));
  let x=cfg.xp+Math.round(frac*20)-st.strikes*5;
  x=Math.max(10,Math.min(120,x));
  return r.playerIds.length<2?Math.max(5,Math.round(x/2)):x; /* فردي: نص الـ XP */
};
const scoreFor=(st,mods)=>st.res==='win'?100*mods+secs(st.left)*2-st.strikes*50:20*mods;

/* ---------- ستايل اللعبة (بيتحقن مرة واحدة) ---------- */
if(!document.getElementById('zr-css')){const s=document.createElement('style');s.id='zr-css';s.textContent=`
.zr{--zc:#ffb400}
.zr .hud{display:flex;align-items:center;justify-content:space-between;gap:10px;background:linear-gradient(135deg,#0d1230,#150a33);border:1px solid var(--line);border-radius:18px;padding:10px 14px;margin:6px 0}
.zr .stk{display:flex;gap:6px;align-items:center}.zr .stk small{color:var(--mut);font-size:11px;margin-inline-start:4px}
.zr .sl{width:18px;height:18px;border-radius:50%;background:#1a2260;border:2px solid #26307a;transition:all .3s}
.zr .sl.on{background:var(--bad);border-color:#ff9aae;box-shadow:0 0 12px var(--bad)}
.zr .lcd{font:800 38px Changa,monospace;letter-spacing:3px;color:var(--zc);background:#120a00;border:2px solid #3a2600;border-radius:12px;padding:0 14px;text-shadow:0 0 12px #ffb400aa;direction:ltr;min-width:140px;text-align:center}
.zr.danger .lcd,.zr .lcd.low{color:#ff4d6d;text-shadow:0 0 14px #ff4d6d;animation:zrpulse .6s ease-in-out infinite}
@keyframes zrpulse{50%{opacity:.55}}
.zr .rd{font-size:12px;text-align:center;line-height:1.5}
.zr .role{margin:8px 0;text-align:center}
.zr .rtabs,.zr .mtabs{display:flex;gap:6px;overflow-x:auto;padding:4px 0;justify-content:center;flex-wrap:wrap}
.zr .rtabs button,.zr .mtabs button{font:700 13px Cairo;color:var(--mut);background:#0d1230;border:1px solid var(--line);border-radius:12px;padding:6px 12px;cursor:pointer;display:inline-flex;flex-direction:column;align-items:center;gap:0}
.zr .rtabs button.on,.zr .mtabs button.on{color:#fff;border-color:transparent;background:linear-gradient(135deg,var(--blue),var(--purple))}
.zr .mtabs small{font-size:10px}
.zr .bomb{background:repeating-linear-gradient(45deg,#14193f 0 12px,#101536 12px 24px);border:2px solid #2a3480;border-radius:20px;padding:10px;margin:10px 0;box-shadow:inset 0 0 30px #0008}
.zr .hz{height:10px;border-radius:6px;background:repeating-linear-gradient(45deg,#ffb400 0 12px,#1a1200 12px 24px);margin:4px 0}
.zr .mods{display:grid;grid-template-columns:repeat(auto-fit,minmax(230px,1fr));gap:10px;margin:8px 0}
.zr .mod{position:relative;background:linear-gradient(160deg,#1a2160,#0d1230);border:1px solid #3a46a8;border-radius:14px;padding:12px;transition:border-color .3s,box-shadow .3s,opacity .3s}
.zr .mod.done{border-color:var(--ok);box-shadow:0 0 18px #2ee59d44;opacity:.85}
.zr .mod h4{margin:0 0 8px;display:flex;align-items:center;gap:8px;font-size:15px}
.zr .mod .mn{background:var(--gold);color:#2a1700;border-radius:50%;width:22px;height:22px;display:grid;place-items:center;font:800 13px Changa}
.zr .led{position:absolute;top:12px;inset-inline-end:12px;width:12px;height:12px;border-radius:50%;background:#3a1a22;border:1px solid #00000066;transition:all .3s}
.zr .mod.done .led{background:var(--ok);box-shadow:0 0 10px var(--ok)}
.zr .screw{position:absolute;width:7px;height:7px;border-radius:50%;background:#59647a}.zr .s1{top:4px;left:4px}.zr .s2{top:4px;right:4px}.zr .s3{bottom:4px;left:4px}.zr .s4{bottom:4px;right:4px}
.zr .hint{font-size:11px;color:var(--mut);margin-top:6px;text-align:center}
.zr .wrow{display:flex;align-items:center;gap:6px;margin:4px 0}.zr .wn{width:16px;color:var(--mut);font-size:12px;text-align:center}
.zr .wire{flex:1;background:none;border:0;padding:0;cursor:pointer;transition:transform .15s}.zr .wire:not(:disabled):hover{transform:scaleY(1.25)}.zr .wire svg{width:100%;height:30px;display:block}
.zr .wire:disabled{cursor:default}
.zr .syms{display:grid;grid-template-columns:1fr 1fr;gap:8px}
.zr .key{font:700 28px Cairo;padding:12px 0;border-radius:12px;border:2px solid #3a46a8;background:#0a0f2a;color:var(--text);cursor:pointer;transition:all .15s}
.zr .key:not(:disabled):hover{border-color:var(--gold);transform:translateY(-2px)}.zr .key.ok{background:#12402f;border-color:var(--ok);color:var(--ok)}.zr .key:disabled{cursor:default}
.zr .prog{display:flex;gap:6px;justify-content:center;margin-top:8px}.zr .prog i{width:26px;height:6px;border-radius:4px;background:#26307a}.zr .prog i.on{background:var(--ok);box-shadow:0 0 8px var(--ok)}
.zr .lcdrow{display:flex;align-items:center;justify-content:center;gap:12px;direction:ltr;margin-bottom:8px}
.zr .lampg{width:26px;height:26px;border-radius:50%;background:var(--c);box-shadow:0 0 14px var(--c);border:2px solid #fff3}
.zr .lcdbig{font:800 34px Changa;color:var(--zc);background:#120a00;border:2px solid #3a2600;border-radius:10px;min-width:48px;text-align:center;padding:0 8px}.zr .lcdbig.sel{color:var(--ok)}
.zr .pad{display:grid;grid-template-columns:repeat(5,1fr);gap:6px}
.zr .pad button,.zr .main{font:700 16px Cairo;padding:9px 0;border-radius:10px;border:1px solid #3a46a8;background:#0a0f2a;color:var(--text);cursor:pointer}
.zr .pad button.sel{background:var(--gold);color:#2a1700;border-color:var(--gold)}
.zr .main{width:100%;margin-top:8px;background:linear-gradient(135deg,var(--blue),var(--purple));border:0;color:#fff}.zr button:disabled{opacity:.5;cursor:default}
.zr .wheels{display:flex;gap:8px;justify-content:center}
.zr .wheel{display:flex;flex-direction:column;gap:6px;align-items:center}
.zr .reel{display:flex;flex-direction:column;align-items:center;background:#120a00;border:2px solid #3a2600;border-radius:10px;padding:4px 14px;font:800 24px Changa}
.zr .reel .l{color:var(--zc);font-size:34px}.zr .reel .ghostl{color:#4a3a20;font-size:16px;line-height:1.2}
.zr .wheel button{width:100%;font:700 18px Cairo;border-radius:8px;border:1px solid #3a46a8;background:#0a0f2a;color:var(--text);cursor:pointer;padding:2px 0}
.zr .rwrap{display:grid;place-items:center;padding:6px}
.zr .rbtn{width:110px;height:110px;border-radius:50%;border:5px solid #fff3;background:radial-gradient(circle at 35% 30%,#fff6,var(--c) 55%,#0006);color:#fff;font:800 14px Cairo;cursor:pointer;box-shadow:0 6px 0 #0008,0 0 24px var(--c);transition:transform .1s,box-shadow .1s;text-shadow:0 1px 3px #000}
.zr .rbtn.hold{transform:translateY(5px);box-shadow:0 1px 0 #0008,0 0 36px var(--c)}
.zr .plate{display:inline-block;font:800 30px Changa;letter-spacing:4px;background:#e9e1c2;color:#2a2a2a;border-radius:8px;padding:2px 18px;margin:4px 0 10px;border:3px solid #8a7f55;direction:ltr}
.zr .plate.rad{background:#0d2a1b;color:#3dff9a;border-color:#1e6b46;text-shadow:0 0 10px #3dff9a}
.zr .pl{display:flex;justify-content:space-between;padding:4px 0;border-bottom:1px solid #26307a55}
.zr .page{background:#e9e1c2;color:#2a2a2a;border-radius:14px;padding:14px;border:3px solid #8a7f55;box-shadow:0 8px 24px #0006}
.zr .page h2{margin:0 0 4px;font:800 20px Changa}.zr .page h3{margin:12px 0 4px;font:800 17px Changa;border-bottom:2px solid #8a7f55}
.zr .page .small{font-size:12px;color:#555}.zr .page p{margin:4px 0 8px;line-height:1.7}
.zr .page table{width:100%;border-collapse:collapse;text-align:center;font-size:14px}.zr .page th,.zr .page td{border:1px solid #8a7f55;padding:6px 4px}.zr .page th{background:#d8cfa9}
.zr .page .sym{font-size:22px;letter-spacing:4px;direction:ltr}
.zr .cd{display:inline-block;width:12px;height:12px;border-radius:50%;border:1px solid #0006;vertical-align:-1px;margin-inline-end:4px}
.zr .brief{position:fixed;inset:0;z-index:60;display:grid;place-items:center;background:#070a1cf2;backdrop-filter:blur(6px);animation:zrfade .3s}
@keyframes zrfade{from{opacity:0}}
.zr .bcard{text-align:center;padding:26px;max-width:340px;border:2px solid var(--gold);border-radius:22px;background:linear-gradient(135deg,#0b1140,#2a1170)}
.zr .bt{font:800 28px Changa;color:var(--gold);margin:8px 0}.zr .bn{font:800 56px Changa;color:#fff;margin-top:8px}
.zr.shake .bomb{animation:zrshake .4s}
@keyframes zrshake{20%,60%{transform:translateX(-8px)}40%,80%{transform:translateX(8px)}}
.zr .endhero{text-align:center;padding:10px}.zr .endhero .big{font-size:72px;animation:zrpop .6s cubic-bezier(.3,1.6,.5,1)}
@keyframes zrpop{from{transform:scale(0) rotate(-20deg)}}
.zr .stats{display:flex;gap:10px;justify-content:center;margin:10px 0}.zr .stats>div{background:#0d1230;border:1px solid var(--line);border-radius:14px;padding:8px 18px;text-align:center}.zr .stats b{display:block;font:800 24px Changa;color:var(--gold)}.zr .stats span{font-size:12px;color:var(--mut)}
@media(prefers-reduced-motion:reduce){.zr *{animation:none!important}}`;document.head.appendChild(s)}

/* ---------- حالة محلية للواجهة ---------- */
let TAB='',MSEC='wires',DSEL={},LSTK=0,LV='',BRIEFV='';
const myRoles=st=>st.roles?.[me()]||[];

/* ---------- رسم الأسلاك ---------- */
function wireSvg(c,cut){
  const col=W_COLORS[c].h,full='M22 17 C60 2,100 32,140 17 S190 17,198 17',a='M22 17 C42 8,60 24,86 17',b='M134 17 C158 12,180 24,198 17';
  let s='<svg viewBox="0 0 220 34" preserveAspectRatio="none"><rect x="0" y="9" width="24" height="16" rx="4" fill="#59647a"/><rect x="196" y="9" width="24" height="16" rx="4" fill="#59647a"/>';
  if(!cut)s+=`<path d="${full}" stroke="#000" stroke-opacity=".55" stroke-width="13" fill="none" stroke-linecap="round"/><path d="${full}" stroke="${col}" stroke-width="9" fill="none" stroke-linecap="round"/><path d="${full}" stroke="#fff" stroke-opacity=".4" stroke-width="2" fill="none" transform="translate(0,-2)"/>`;
  else s+=`<path d="${a}" stroke="${col}" stroke-width="9" fill="none" stroke-linecap="round"/><path d="${b}" stroke="${col}" stroke-width="9" fill="none" stroke-linecap="round"/><circle cx="88" cy="17" r="5" fill="#d9822b"/><circle cx="132" cy="17" r="5" fill="#d9822b"/>`;
  return s+'</svg>';
}
function modHtml(d,m,i,ro){
  const dis=(m.done||ro)?' disabled':'';
  let h=`<div class="mod${m.done?' done':''}"><i class="screw s1"></i><i class="screw s2"></i><i class="screw s3"></i><i class="screw s4"></i><div class="led"></div><h4><span class="mn">${i+1}</span>${MODNAME[d.type]}</h4>`;
  if(d.type==='wires'){
    h+='<div class="wires">'+d.w.map((c,k)=>`<div class="wrow"><span class="wn">${k+1}</span><button class="wire" data-a="zact" data-m="${i}" data-k="cut" data-i="${k}" ${(m.done||m.cut[k]||ro)?'disabled':''} aria-label="سلك ${k+1} ${W_COLORS[c].n}">${wireSvg(c,m.cut[k])}</button></div>`).join('')+'</div><div class="hint">اقطع السلك الصح (مرقّمين من فوق)</div>';
  }else if(d.type==='symbols'){
    h+='<div class="syms">'+d.show.map(s=>`<button class="key${d.order.indexOf(s)<m.p?' ok':''}" data-a="zact" data-m="${i}" data-k="press" data-s="${s}"${dis}>${s}</button>`).join('')+'</div><div class="prog">'+[0,1,2,3].map(n=>`<i class="${n<m.p?'on':''}"></i>`).join('')+'</div><div class="hint">دوس الرموز بالترتيب الصح</div>';
  }else if(d.type==='dial'){
    const sel=DSEL[i];
    h+=`<div class="lcdrow"><span class="lampg" style="--c:${L_COLORS[d.lamp].h}"></span><span class="lcdbig">${d.num}</span><span class="lcdbig sel">${sel===undefined?'_':sel}</span></div><div class="pad">`+
      [0,1,2,3,4,5,6,7,8,9].map(v=>`<button class="${sel===v?'sel':''}" data-a="zdsel" data-m="${i}" data-v="${v}"${dis}>${v}</button>`).join('')+
      `</div><button class="main" data-a="zact" data-m="${i}" data-k="submit" ${(m.done||sel===undefined||ro)?'disabled':''}>تأكيد${sel!==undefined?' ('+sel+')':''}</button>`;
  }else if(d.type==='wheels'){
    h+='<div class="wheels">'+d.wh.map((w,j)=>`<div class="wheel"><div class="reel"><span class="ghostl">${w[(m.pos[j]+4)%5]}</span><span class="l">${w[m.pos[j]]}</span><span class="ghostl">${w[(m.pos[j]+1)%5]}</span></div><button data-a="zact" data-m="${i}" data-k="spin" data-w="${j}"${dis}>↻</button></div>`).join('')+`</div><button class="main" data-a="zact" data-m="${i}" data-k="submit"${dis}>تأكيد</button>`;
  }else if(d.type==='rhythm'){
    h+=`<div class="rwrap"><button class="rbtn${m.hold?' hold':''}" style="--c:${L_COLORS[d.lamp].h}" data-a="zact" data-m="${i}" data-k="toggle"${dis}><span>${m.hold?'سيّب دلوقتي':'دوس وامسك'}</span></button></div><div class="hint">دوس، وبعدين دوس تاني في اللحظة الصح</div>`;
  }
  return h+'</div>';
}

/* ---------- الدليل (للخبير) ---------- */
const MSEC_T=[['wires','🔌','الأسلاك'],['symbols','★','الرموز'],['dial','🔢','القرص'],['wheels','🔤','العجلات'],['rhythm','🔴','الزرار']];
const wdot=i=>`<i class="cd" style="background:${W_COLORS[i].h}"></i>${W_COLORS[i].n}`;
function manualHtml(B,types){
  const M=B.M,tabs=MSEC_T.filter(x=>ALL.includes(x[0])),sec=tabs.some(x=>x[0]===MSEC)?MSEC:'wires';
  let h='<div class="mtabs">'+tabs.map(x=>`<button class="${sec===x[0]?'on':''}" data-a="zmsec" data-t="${x[0]}">${x[1]}<small>${x[2]}</small></button>`).join('')+'</div><div class="page"><h2>دليل التفكيك</h2><div class="small">الدليل بيتغيّر كل جولة. الخبير بس يقراه، والمفكّك يوصف اللي قدامه.</div>';
  if(sec==='wires'){
    h+='<h3>الأسلاك</h3><p>بص على آخر رقم في السيريال (من المراقب): فردي ولا زوجي، وعدد الأسلاك.</p><table><tr><th>العدد</th><th>سيريال فردي</th><th>سيريال زوجي</th></tr>'+
      [3,4,5].map(n=>{const c=p=>{const x=M.wires[n+p];return `اقطع أول سلك ${wdot(x.color)}<br><small>ولو مفيش: رقم ${x.fb+1}</small>`};return `<tr><td>${n}</td><td>${c('odd')}</td><td>${c('even')}</td></tr>`}).join('')+'</table>';
  }else if(sec==='symbols'){
    h+='<h3>الرموز</h3><p>لاقي العمود اللي فيه الرموز الأربعة، ودوسهم بنفس ترتيبهم في العمود (من أول الصف).</p><table>'+M.cols.map((c,i)=>`<tr><th>${i+1}</th><td class="sym">${c.join(' ')}</td></tr>`).join('')+'</table>';
  }else if(sec==='dial'){
    h+='<h3>قرص الأرقام</h3><p>الرقم المعروض × معامل لون اللمبة + رقم الراديو (من المراقب). المفكّك يدخل آخر خانة من الناتج.</p><table><tr>'+L_COLORS.map(c=>`<th><i class="cd" style="background:${c.h}"></i>${c.n}</th>`).join('')+'</tr><tr>'+M.mult.map(x=>`<td>×${x}</td>`).join('')+'</tr></table>';
  }else if(sec==='wheels'){
    h+='<h3>عجلات الحروف</h3><p>لاقي الكلمة الوحيدة اللي كل حرف فيها موجود في العجلة بتاعته، وظبطها.</p><table>'+[0,4].map(i=>'<tr>'+M.codes.slice(i,i+4).map(c=>`<td class="sym">${c}</td>`).join('')+'</tr>').join('')+'</table>';
  }else{
    h+='<h3>الزرار الحساس</h3><p>دوس وامسك، وسيّب لما آخر خانة في عدّاد الثواني تساوي الرقم حسب لون الزرار (بيسامحك ثانية تقريبًا).</p><table><tr>'+L_COLORS.map(c=>`<th><i class="cd" style="background:${c.h}"></i>${c.n}</th>`).join('')+'</tr><tr>'+M.rdig.map(x=>`<td>${x}</td>`).join('')+'</tr></table>';
  }
  return h+'</div>';
}

/* ---------- الواجهة ---------- */
function render(r){
  const st=r.state;
  if(st.phase==='end')return endHtml(r,st);
  const B=bomb(st),now=Date.now(),inBrief=now<st.t0,left=Math.max(0,st.tEnd-now);
  let roles=myRoles(st);const spectating=!roles.length;
  if(spectating)roles=['def'];
  if(LV!==String(st.v)){LV=String(st.v);TAB='';MSEC='wires';DSEL={};LSTK=0;BRIEFV=''}
  if(!TAB||!roles.includes(TAB))TAB=roles[0];
  const ro=spectating||inBrief;
  let h=`<div class="zr${left<30000?' danger':''}"><div class="hud"><div class="stk">${[0,1,2].map(n=>`<i class="sl${n<st.strikes?' on':''}"></i>`).join('')}<small>إنذارات</small></div><div class="lcd${left<30000?' low':''}" id="zt">${fmt(left)}</div><div class="rd muted">جولة ${st.rd}<br><b>${LEVELS[st.lvl].name}</b></div></div>`;
  h+=`<div class="role">${spectating?'👀 بتتفرج':'دورك: <b class="gold">'+roles.map(x=>RI[x]+' '+ROLENAME[x]).join(' + ')+'</b>'}</div>`;
  if(roles.length>1)h+='<div class="rtabs">'+roles.map(x=>`<button class="${TAB===x?'on':''}" data-a="ztab" data-t="${x}">${RI[x]} ${ROLENAME[x]}</button>`).join('')+'</div>';
  if(TAB==='def')h+=`<div class="bomb"><div class="hz"></div><div class="mods">${B.mods.map((d,i)=>modHtml(d,st.mods[i],i,ro)).join('')}</div><div class="hz"></div></div>`;
  else if(TAB==='exp')h+=manualHtml(B);
  else h+=`<div class="card center"><div class="muted">السيريال نمبر</div><div class="plate">${B.serial}</div><div class="muted">إشارة الراديو</div><div class="plate rad">${B.radio}</div><div class="muted small">بلّغ الخبير والمفكّك بالمعلومات دي لما يحتاجوها.</div></div>
    <div class="card"><b>حالة الموديولات</b>${B.mods.map((d,i)=>`<div class="pl"><span>${i+1}. ${MODNAME[d.type]}</span><span>${st.mods[i].done?'✅':'⏳'}</span></div>`).join('')}</div>`;
  if(inBrief&&!spectating)h+=`<div class="brief"><div class="bcard"><div class="muted">دورك في الجولة</div><div class="bt">${roles.map(x=>RI[x]+' '+ROLENAME[x]).join(' + ')}</div><div class="muted">${ROLETIP[roles[0]]}</div><div class="bn" id="zb">${Math.max(1,Math.ceil((st.t0-now)/1000))}</div></div></div>`;
  return h+'</div>';
}
function endHtml(r,st){
  const win=st.res==='win',host=r.host===me(),mods=st.mods.length,xp=xpFor(r,st);
  const ids=r.playerIds.filter(u=>r.players[u]);
  return `<div class="zr"><div class="card center"><div class="endhero"><div class="big">${win?'✅':'💥'}</div><h2 class="ch">${win?'القنبلة اتفككت!':'القنبلة انفجرت'}</h2></div>
  ${win?`<div class="stats"><div><b>${fmt(st.left)}</b><span>الوقت المتبقي</span></div><div><b>${st.strikes}</b><span>الإنذارات</span></div><div><b>${mods}</b><span>موديولات</span></div></div>`:`<p class="bad">${st.why==='time'?'⏱ الوقت خلص':'🚨 3 إنذارات غلط'}</p><p class="muted">اتفككوا ${st.mods.filter(m=>m.done).length} من ${mods} موديولات</p>`}
  <p>مكافأتك: <b class="gold">+${xp} XP</b>${ids.length<2?' <span class="muted">(لعب فردي = نص الـ XP)</span>':''}</p>
  <div class="plg">${ids.map(u=>`<div class="pcard"><span class="pav">${AVH(r.players[u].avatar,r.players[u].fr)}</span><b>${esc(r.players[u].name)}</b><span class="chip">${(st.roles[u]||[]).map(x=>RI[x]).join('')||'👀'}</span></div>`).join('')}</div>
  ${host?'<div class="row"><button class="btn gold" data-a="znew">🔄 جولة جديدة (الأدوار بتتبدّل)</button><button class="btn ghost" data-a="tolobby">↩ لوبي</button></div>':'<p class="muted">⏳ مستني الهوست…</p>'}</div></div>`;
}

/* ---------- منطق الجولة ---------- */
function endO(o,r,res,why){
  const st=r.state,left=Math.max(0,st.tEnd-Date.now()),tmp={...st,res,left,strikes:o['state.strikes']??st.strikes};
  o['state.phase']='end';o['state.res']=res;o['state.why']=why;o['state.left']=left;
  const sc=Math.max(0,scoreFor(tmp,st.mods.length));
  r.playerIds.forEach(u=>{if(r.players[u])o[`players.${u}.score`]=ctx.increment(sc)});
  return o;
}
function endRound(res,why){const r=ctx.CR;if(!r||r.state.phase!=='play')return;lock('ze'+r.id+r.state.v,()=>upd(endO({},r,res,why)))}
function doAct(el){
  const r=ctx.CR,st=r.state;if(!r||st.phase!=='play'||Date.now()<st.t0)return;
  if(!myRoles(st).includes('def'))return;
  const a=el.dataset,i=+a.m,B=bomb(st),d=B.mods[i];if(!d)return;
  const mods=JSON.parse(JSON.stringify(st.mods)),m=mods[i];if(m.done)return;
  let strike=false;
  if(d.type==='wires'){const k=+a.i;if(a.k==='cut'&&!m.cut[k]){m.cut[k]=true;if(k===d.ans)m.done=true;else strike=true}else return}
  else if(d.type==='symbols'){if(a.k!=='press')return;if(d.order[m.p]===a.s){m.p++;if(m.p>=4)m.done=true}else{m.p=0;strike=true}}
  else if(d.type==='dial'){if(a.k!=='submit'||DSEL[i]===undefined)return;if(DSEL[i]===d.ans)m.done=true;else strike=true}
  else if(d.type==='wheels'){
    if(a.k==='spin')m.pos[+a.w]=(m.pos[+a.w]+1)%5;
    else if(a.k==='submit'){const cur=d.wh.map((w,j)=>w[m.pos[j]]).join('');if(cur===d.target)m.done=true;else strike=true}
  }else if(d.type==='rhythm'){
    if(a.k!=='toggle')return;
    if(!m.hold)m.hold=true;
    else{m.hold=false;const left=st.tEnd-Date.now();let ok=false;for(let s=secs(left-1100);s<=secs(left+1100);s++)if(s%10===d.ans)ok=true;if(ok)m.done=true;else strike=true}
  }
  const strikes=st.strikes+(strike?1:0),o={'state.mods':mods,'state.strikes':strikes};
  if(m.done)sfx('ok');else sfx(strike?'bad':'pop');
  if(mods.every(x=>x.done))endO(o,r,'win','');
  else if(strikes>=3)endO(o,r,'lose','strikes');
  return upd(o);
}
ACT.zact=el=>doAct(el);
ACT.zdsel=el=>{DSEL[+el.dataset.m]=+el.dataset.v;sfx('pop');paint(view())};
ACT.ztab=el=>{TAB=el.dataset.t;paint(view())};
ACT.zmsec=el=>{MSEC=el.dataset.t;paint(view())};
ACT.znew=()=>{const r=ctx.CR,o=ctx.promoteSpecs(r,{}),r2=o.playerIds?{...r,playerIds:o.playerIds}:r;
  const st=G.zero.start({...r2,state:r.state});return upd({...o,state:st})};

Object.assign(G.zero,{
  lobby:r=>optRow(r,'lvl','المستوى',[['training','🎓 تدريب'],['normal','⚔️ عادي'],['hard','🔥 صعب']])+
    `<div class="card inner" style="text-align:start"><b>الأدوار</b><div class="muted" style="line-height:1.9">🔧 <b>المفكّك</b>: قدامه القنبلة وبينفّذ • 📖 <b>الخبير</b>: معاه الدليل • 📡 <b>المراقب</b>: عنده السيريال والراديو<br>الأدوار بتلف كل جولة. ${r.playerIds.length<2?'<span class="gold">لعب فردي: هتعمل كل الأدوار وXP بيبقى النص.</span>':''}</div></div>`,
  start(r){
    const lvl=LEVELS[opt(r,'lvl','training')]?opt(r,'lvl','training'):'training',cfg=LEVELS[lvl],rd=(r.state?.rd||0)+1,
      seed=Math.random().toString(36).slice(2,10),B=genBomb(seed,lvl),now=Date.now();
    return{phase:'play',lvl,seed,rd,v:now,t0:now+BRIEF,tEnd:now+BRIEF+cfg.time*1000,strikes:0,res:'',why:'',left:0,
      roles:assignRoles(r.playerIds,rd),mods:B.mods.map(initMod)};
  },
  render,
  tick(r){
    const st=r.state,now=Date.now();
    if(st.phase==='play'){
      const left=Math.max(0,st.tEnd-now),t=$('#zt');
      if(t){t.textContent=fmt(left);t.classList.toggle('low',left<30000);const z=t.closest('.zr');if(z)z.classList.toggle('danger',left<30000)}
      const bn=$('#zb');
      if(now<st.t0){if(bn)bn.textContent=Math.max(1,Math.ceil((st.t0-now)/1000))}
      else if(BRIEFV!==String(st.v)){BRIEFV=String(st.v);paint(view());sfx('go')}
      if(st.strikes>LSTK){LSTK=st.strikes;const z=document.querySelector('.zr');if(z){z.classList.remove('shake');void z.offsetWidth;z.classList.add('shake')}}
      if(now>=st.t0){const s=secs(left);if(left<=10000&&ctx._zs!==s){ctx._zs=s;if(left>0)sfx('tick')}}
      if(left<=0&&r.host===me())endRound('lose','time');
      else if(left<=-4000)endRound('lose','time'); /* احتياطي لو الهوست مش متصل */
    }else if(st.phase==='end'){
      lock('zf'+r.id+st.v,()=>{const win=st.res==='win';if(win){confetti(50);sfx('win')}else sfx('bad');
        return finalize('z'+r.id+st.v,{xp:xpFor(r,st),win,g:'zero',sc:(LEVELS[st.lvl]||{}).name+(r.playerIds.length<2?' (فردي)':'')})});
    }
  },
  sig:r=>r.state.v+'|'+r.state.phase
});
}
