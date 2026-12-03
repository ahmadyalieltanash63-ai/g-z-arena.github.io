/* GZ Arena — ثعبان
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {S,$,toast,finalize,best,listen}=ctx;

function playSnake(el){
  const N=18,T=20,W=N*T;
  el.innerHTML=`<div class="card center">${ctx.gBanner('snake')}<h2 class="ch">🐍 ثعبان</h2>
  <div class="hud"><span class="chip">⭐ النقاط: <b id="sc">0</b></span><span class="chip">🏆 الأفضل: <b>${S.profile.scores?.snake||0}</b></span><span class="chip">⚡ المستوى: <b id="sp">1</b></span></div>
  <canvas id="cv" class="sncv" width="${W}" height="${W}"></canvas>
  <div class="dpad" dir="ltr"><button data-d="U"><span class="ms">keyboard_arrow_up</span></button><div><button data-d="L"><span class="ms">keyboard_arrow_left</span></button><button data-d="D"><span class="ms">keyboard_arrow_down</span></button><button data-d="R"><span class="ms">keyboard_arrow_right</span></button></div></div>
  <p class="muted">الأسهم أو WASD أو اسحب على الشاشة • كل 4 تفاحات السرعة بتزيد</p></div>`;
  const cv=$('#cv'),c=cv.getContext('2d');
  const M={U:{x:0,y:-1},D:{x:0,y:1},L:{x:-1,y:0},R:{x:1,y:0}};
  let sn,prev,dir,nd,food,sc,alive=false,over=false,last=0,stepMs=130,raf,parts=[],shake=0,diedAt=0;
  const lerp=(a,b,t)=>a+(b-a)*t;
  function place(){do{food={x:Math.random()*N|0,y:Math.random()*N|0}}while(sn.some(s=>s.x===food.x&&s.y===food.y))}
  function reset(){sn=[{x:9,y:9},{x:8,y:9},{x:7,y:9}];prev=sn.map(s=>({...s}));dir=nd=M.R;sc=0;stepMs=130;parts=[];place();$('#sc').textContent=0;$('#sp').textContent=1}
  const setDir=d=>{const m=M[d];if(m&&!(m.x===-dir.x&&m.y===-dir.y))nd=m};
  function burst(f){for(let i=0;i<14;i++){const a=Math.random()*6.28,v=1+Math.random()*2.2;parts.push({x:f.x*T+T/2,y:f.y*T+T/2,vx:Math.cos(a)*v,vy:Math.sin(a)*v,l:1})}}
  function begin(){if(alive)return;if(over&&Date.now()-diedAt<450)return;reset();over=false;alive=true;last=performance.now()}
  async function die(){alive=false;over=true;diedAt=Date.now();shake=14;toast('خسرت! نقاطك '+sc,'bad');if(sc>0){await finalize('sn'+Date.now(),{xp:sc*3+5,win:false,g:'snake',sc:sc+' نقطة'});await best('snake',sc)}}
  function step(){prev=sn.map(s=>({...s}));dir=nd;const h={x:sn[0].x+dir.x,y:sn[0].y+dir.y};
    if(h.x<0||h.y<0||h.x>=N||h.y>=N||sn.slice(0,-1).some(s=>s.x===h.x&&s.y===h.y))return die();
    sn.unshift(h);
    if(h.x===food.x&&h.y===food.y){sc++;$('#sc').textContent=sc;burst(food);place();stepMs=Math.max(70,130-Math.floor(sc/4)*8);$('#sp').textContent=1+Math.floor(sc/4)}else sn.pop()}
  function draw(now){
    const t=alive?Math.min(1,(now-last)/stepMs):1;
    c.save();if(shake>0){c.translate((Math.random()-.5)*shake,(Math.random()-.5)*shake);shake--}
    c.fillStyle='#080c26';c.fillRect(-20,-20,W+40,W+40);
    for(let y=0;y<N;y++)for(let x=0;x<N;x++)if((x+y)%2===0){c.fillStyle='#0d1338';c.fillRect(x*T,y*T,T,T)}
    const pu=1+Math.sin(now/180)*.14,fx=food.x*T+T/2,fy=food.y*T+T/2;
    const g=c.createRadialGradient(fx,fy,1,fx,fy,T*.95);g.addColorStop(0,'#fff3b0');g.addColorStop(.35,'#ffb400');g.addColorStop(1,'rgba(255,180,0,0)');
    c.fillStyle=g;c.beginPath();c.arc(fx,fy,T*.95*pu,0,7);c.fill();
    c.fillStyle='#ffd24d';c.beginPath();c.arc(fx,fy,T*.3*pu,0,7);c.fill();
    const pts=sn.map((s,i)=>{const p=prev[i]||prev[prev.length-1];return{x:lerp(p.x,s.x,t)*T+T/2,y:lerp(p.y,s.y,t)*T+T/2}});
    const hd=pts[0],tl=pts[pts.length-1];
    const gr=c.createLinearGradient(hd.x,hd.y,tl.x+.01,tl.y+.01);gr.addColorStop(0,'#b46bff');gr.addColorStop(1,'#2f7bff');
    c.lineJoin='round';c.lineCap='round';
    const path=()=>{c.beginPath();pts.forEach((p,i)=>i?c.lineTo(p.x,p.y):c.moveTo(p.x,p.y));c.stroke()};
    c.shadowColor='#8b3dff';c.shadowBlur=16;c.strokeStyle=gr;c.lineWidth=T-3;path();
    c.shadowBlur=0;c.strokeStyle='rgba(255,255,255,.18)';c.lineWidth=4;path();
    const ex=dir.x,ey=dir.y,px=-ey,py=ex;
    [-1,1].forEach(k=>{const x=hd.x+ex*3.5+px*k*4,y=hd.y+ey*3.5+py*k*4;c.fillStyle='#fff';c.beginPath();c.arc(x,y,3.3,0,7);c.fill();c.fillStyle='#10143a';c.beginPath();c.arc(x+ex,y+ey,1.7,0,7);c.fill()});
    parts=parts.filter(q=>q.l>0);parts.forEach(q=>{q.x+=q.vx;q.y+=q.vy;q.l-=.04;c.globalAlpha=Math.max(0,q.l);c.fillStyle='#ffd24d';c.beginPath();c.arc(q.x,q.y,2.6,0,7);c.fill()});c.globalAlpha=1;
    c.restore();
    if(!alive){c.fillStyle='rgba(5,8,32,.78)';c.fillRect(0,0,W,W);c.textAlign='center';c.fillStyle='#fff';c.font='800 36px Changa';c.fillText(over?'خلصت اللعبة':'جاهز؟',W/2,W/2-20);
      c.fillStyle='#ffb400';c.font='700 18px Cairo';c.fillText(over?'نقاطك: '+sc:'اضغط هنا للبدء',W/2,W/2+14);c.fillStyle='#97a0d0';c.font='600 14px Cairo';c.fillText(over?'اضغط للعب تاني':'أو اضغط أي سهم',W/2,W/2+42)}
  }
  function loop(now){raf=requestAnimationFrame(loop);if(alive&&now-last>=stepMs){last=now;step()}draw(now)}
  el.querySelectorAll('[data-d]').forEach(b=>b.onclick=()=>{if(!alive)begin();setDir(b.dataset.d)});
  const kh=e=>{if(ctx.acOn('trusted')&&!e.isTrusted)return;const m={ArrowUp:'U',ArrowDown:'D',ArrowLeft:'L',ArrowRight:'R',w:'U',s:'D',a:'L',d:'R',W:'U',S:'D',A:'L',D:'R'}[e.key];if(m){e.preventDefault();if(!alive)begin();setDir(m)}};
  document.addEventListener('keydown',kh);cv.onclick=()=>{if(!alive)begin()};
  let sx,sy;cv.addEventListener('touchstart',e=>{sx=e.touches[0].clientX;sy=e.touches[0].clientY},{passive:true});
  cv.addEventListener('touchend',e=>{const dx=e.changedTouches[0].clientX-sx,dy=e.changedTouches[0].clientY-sy;if(Math.max(Math.abs(dx),Math.abs(dy))<20)return;if(!alive)begin();setDir(Math.abs(dx)>Math.abs(dy)?(dx>0?'R':'L'):(dy>0?'D':'U'))});
  listen(()=>{cancelAnimationFrame(raf);document.removeEventListener('keydown',kh)});
  reset();raf=requestAnimationFrame(loop);
}
return {play:playSnake};
}
