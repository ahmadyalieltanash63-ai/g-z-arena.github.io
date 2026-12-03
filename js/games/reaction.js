/* GZ Arena — رد الفعل
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {S,$,finalize,best,listen,acOn,acVal}=ctx;

function playReaction(el){
  let n=0,times=[],t0,to,state='idle';
  el.innerHTML=`<div class="card center">${ctx.gBanner('reaction')}<h2 class="ch">⚡ رد الفعل</h2><p class="muted">اضغط أول ما اللون يبقى أخضر — 5 محاولات • أفضل متوسط: ${S.profile.scores?.reaction?S.profile.scores.reaction+'ms':'—'}</p><div id="rb" class="react"></div><div id="rr" class="row"></div></div>`;
  const rb=$('#rb');
  const set=(cls,ic,tx)=>{rb.className='react '+cls;rb.innerHTML=`<div><div class="big">${ic}</div><div>${tx}</div></div>`};
  set('','⚡','اضغط للبدء');
  function start(){state='wait';set('wait','⏳','استنى… لسه');to=setTimeout(()=>{state='go';set('go','⚡','دوس!!');t0=Date.now()},1500+Math.random()*2500)}
  async function end(){state='done';const avg=Math.round(times.reduce((a,b)=>a+b)/times.length);set('','🏆',`متوسطك ${avg}ms — اضغط للإعادة`);await finalize('re'+Date.now(),{xp:Math.max(5,Math.round((600-avg)/10)),win:false,g:'reaction',sc:avg+'ms'});await best('reaction',avg,false)}
  rb.onclick=e=>{if(acOn('trusted')&&e&&e.isTrusted===false)return;
    if(state==='idle'||state==='done'){if(state==='done'){n=0;times=[];$('#rr').innerHTML=''}start()}
    else if(state==='wait'){clearTimeout(to);state='idle';set('bad','❌','بدري! اضغط تاني')}
    else if(state==='go'){const t=Date.now()-t0;if(acOn('react')&&t<acVal('react')){state='idle';set('bad','🚫','وقت مش بشري — اضغط تاني');return}times.push(t);n++;$('#rr').innerHTML=times.map(x=>`<span class="chip">${x}ms</span>`).join('');if(n>=5)end();else{state='idle';set('','⏱',`${t}ms — اضغط للمحاولة ${n+1}`)}}};
  listen(()=>clearTimeout(to));
}
return {play:playReaction};
}
