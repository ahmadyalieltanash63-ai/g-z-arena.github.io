/* GZ Arena — سرعة الكتابة
   بيتحمّل وقت الحاجة بس من index.html وبيتوصّل بالموقع من خلال install(ctx). */
export function install(ctx){
const {ACT,S,$,esc,norm,pick,toast,sfx,finalize,best,listen,viewPlay,acOn,acVal}=ctx;

const TXT=['الصبر مفتاح الفرج واللي يجتهد يوصل لهدفه','لعبنا واتحمسنا وكسبنا الجولة في آخر ثانية','الفريق القوي بيتبني بالتعاون مش بالأسماء','كل لاعب محترف بدأ مرة من الصفر وكمل','سرعة الأصابع مع تركيز العقل بتصنع البطل'];
function playTyping(el){
  const t=pick(TXT);let st=0,done=false,prev=0,strikes=0;
  el.innerHTML=`<div class="card center">${ctx.gBanner('typing')}<h2 class="ch">⌨️ سرعة الكتابة</h2><p class="muted">اكتب الجملة بإيدك${acOn('paste')?' — اللصق والنسخ ممنوعين':''} • أفضل سرعة: ${S.profile.scores?.typing||0} كلمة/دقيقة</p><div class="ttxt nocopy" id="tt"></div><div class="bar"><i id="tp" style="width:0%"></i></div><textarea id="ti" rows="2" placeholder="ابدأ الكتابة هنا…" autocomplete="off" autocorrect="off" autocapitalize="off" spellcheck="false"></textarea><div id="tr" class="chip">⏱ 0.0ث</div><br><a class="btn ghost sm" href="/play/typing" data-a="again" style="margin-top:8px">🔄 جملة جديدة</a></div>`;
  const ti=$('#ti');
  const paintT=v=>{$('#tt').innerHTML=[...t].map((ch,i)=>`<span class="${i<v.length?(v[i]===ch?'tk':'tb'):''}">${esc(ch)}</span>`).join('');$('#tp').style.width=Math.min(100,v.length/t.length*100)+'%'};
  paintT('');
  const iv=setInterval(()=>{const tr=$('#tr');if(tr&&st&&!done)tr.textContent='⏱ '+((Date.now()-st)/1000).toFixed(1)+'ث'},100);listen(()=>clearInterval(iv));
  const cheat=m=>{strikes++;ti.value='';prev=0;st=0;paintT('');const tr=$('#tr');if(tr)tr.textContent='⏱ 0.0ث';sfx('bad');toast('🚫 '+m+(strikes>1?' (مرة '+strikes+')':'')+' — ابدأ من الأول','bad')};
  ['paste','drop','cut','copy','contextmenu','dragstart'].forEach(ev=>ti.addEventListener(ev,e=>{if(!acOn('paste'))return;e.preventDefault();if(ev==='paste'||ev==='drop')cheat('اللصق ممنوع')}));
  ti.addEventListener('beforeinput',e=>{if(acOn('paste')&&/^insertFrom(Paste|Drop|Yank)/.test(e.inputType||'')){e.preventDefault();cheat('اللصق ممنوع')}});
  ti.oninput=async e=>{if(done)return;
    if(acOn('trusted')&&e&&e.isTrusted===false)return cheat('الإدخال لازم يكون من الكيبورد');
    const v=ti.value;
    if(acOn('burst')&&v.length-prev>acVal('burst'))return cheat('اتكشف إدخال نص كامل مرة واحدة');
    prev=v.length;if(!st)st=Date.now();paintT(v);
    if(norm(v)===norm(t)){const s=Math.max(.001,(Date.now()-st)/1000),wpm=Math.round(t.split(' ').length/(s/60));
      if((acOn('wpm')&&wpm>acVal('wpm'))||(acOn('cps')&&t.length/s>acVal('cps')))return cheat('سرعة مش بشرية');
      done=true;ti.disabled=true;const w=Math.min(wpm,acOn('wpm')?acVal('wpm'):1000); /* سقف أمان: قواعد Firestore بترفض أكتر من كده */
      $('#tr').textContent=`✅ ${s.toFixed(1)}ث = ${w} كلمة/دقيقة`;await finalize('ty'+Date.now(),{xp:Math.round(w/3)+5,win:false,g:'typing',sc:w+' ك/د'});await best('typing',w)}};
}
ACT.again=()=>viewPlay('typing');
return {play:playTyping};
}
