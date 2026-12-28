// SPDX-License-Identifier: GPL-3.0-only
const root=document.getElementById('root');
let device=0, theme='mixed', selected=3, mode=innerWidth>=960?'compare':'try', task='free', zoom=false;
const variants=[
 ['Precision','Read the device','See the display profile, battery and free space together. Can you tell which numbers can change here?'],
 ['Essential','Find a tool','One list and a fixed browser action. See how easily you can find the first task without reading instructions.'],
 ['Instrument','Touch the reading','The battery dial opens the dashboard. Large controls trade explanation for easier tapping. Try it without a hint.'],
 ['Essential +','Our pick','Two readings open Dashboard. A short list keeps Dual download one tap away. The browser stays within reach.']
];
const tasks={
 free:['Explore freely','Choose a task or tap any control on the phone. Switch directions to compare the same screen.'],
 media:['Watch a clip','Play the illustration, seek to 1:20, then try cinema view. Use the visible exit or Back to return.'],
 block:['Repair playback','Pause blocking for ridge.example only. End the session and revisit the sample to check what cleared.'],
 file:['Keep a file private','Keep Ridge.mp4 in memory, preview it and end the session. Reopen the browser and inspect the folder.'],
 network:['Compare locations','Run the desk and window samples. Decide if one pair is enough. Then simulate losing connectivity.'],
 grant:['Recover from denial','Deny media access. Then allow both permissions and verify the watcher stays off until you turn it on.'],
 display:['Check display mode','Find the active mode. On Xperia, find where to restore Sony Auto before uninstalling.']
};
let models=[0,1,2,3].map(i=>fresh(i));
const one=()=>models[selected];
const isDark=s=>theme==='mixed'?s.id!==1:theme==='dark';
const keys=['A','B','C','+'];
const pick=(a,t,selected=false,cls='')=>`<button type="button" class="${cls}" data-ui="${a}" aria-pressed="${selected}">${t}</button>`;
function choice(title,action,items,index){
 return `<label class="select"><small>${title}</small><select aria-label="${title}" data-setting="${action}">${items.map((q,i)=>`<option value="${i}" ${index===i?'selected':''}>${q}</option>`).join('')}</select></label>`;
}
function header(){
 return `<header><div class="identity">${logo()}<i></i><span>Design study</span></div><nav>
 ${pick('try','Explore',mode==='try') }${pick('compare','Compare',mode==='compare') }${pick('report','Field notes',mode==='report')}</nav></header>`;
}
function options(){
 const [name,w,h]=simDevices[device];
 return `<div class="options">
 ${choice('Frame','device',simDevices.map(([n,x,y])=>n+' · '+x+' × '+y),device)}
 ${choice('Theme','theme',['As shown','Dark','Light'],['mixed','dark','light'].indexOf(theme))}
 ${choice('Address','rail',['Bottom','Top'],one().rail==='bottom'?0:1)}
 ${pick('reset',I('refresh',16)+'Reset',false,'reset')}</div>`;
}
function stage(s){
 const id=s.id;
 return `<div class="stage"><div class="housing"><section class="phone" data-id="${id}" aria-label="${variants[id][0]} phone"></section></div></div>`;
}
function sidebar(){
 const [v,name,desc]=variants[selected];
 return `<aside class="brief">
 <div class="index"><span class="live"></span> LIVE STUDY &nbsp; / &nbsp; ${selected===3?'OUR PICK':'0'+(selected+1)}</div>
 <div class="directions">${variants.map((d,i)=>pick('concept'+i,i===3?'Pick':d[0],i===selected)).join('')}</div>
 <h1>${v}</h1><p>${desc}</p>
 <div class="briefcase">
 <div class="casehead">${I('hand',17)}<span>Try a task</span></div>
 <select aria-label="Try a task" data-setting="task">${Object.entries(tasks).filter(([k])=>device===0||k!=='grant').map(([k,[title]])=>`<option value="${k}" ${task===k?'selected':''}>${title}</option>`).join('')}</select>
 <p>${tasks[task][1]}</p>
 <div class="result" aria-live="polite"></div></div>
 ${options()}
 <div class="mini"><span>Offline · Sample data only</span>${pick('zoom',I('full',16)+'Focus',false)}</div>
 </aside>`;
}
function render(){
 root.className=mode+(zoom?' focus':'');
 if(mode==='report'){
  root.innerHTML=header()+`<div class="article"><aside><div class="index">FIELD NOTES &nbsp; / &nbsp; 28 DEC 26</div>${assets.toc}${pick('try',I('back',17)+'Explore prototypes')}</aside><article>${assets.notes}</article></div>`;return;
 }
 if(mode==='compare'){
  root.innerHTML=header()+`<div class="comparebar"><div><div class="index"><span class="live"></span> INTERACTIVE STUDIES &nbsp; / &nbsp; 01–03</div><h1>Three directions</h1></div><div class="comparetools">${pick('concept3','Our pick '+I('arrow',16),false,'reset')}${options()}</div></div>
  <div class="studies">${models.slice(0,3).map(s=>`<div class="study">${pick('concept'+s.id,`<span class="ordinal">${keys[s.id]}</span><span><strong>${variants[s.id][0]}</strong><small>${variants[s.id][1]}</small></span>${I('diagonal',18)}`,false,'opendirection')}${stage(s)}</div>`).join('')}</div>
  <footer>Tap a phone to try it. Select its title for a guided task. <span>Offline · Fictional data</span></footer>`;
 }else{
  root.innerHTML=(zoom?'':header())+`<div class="explore">${zoom?pick('zoom',I('close',18)+'Exit focus',false,'exitfocus'):sidebar()}${stage(one())}</div>`;
 }
 for(const el of document.querySelectorAll('.phone'))paint(models[Number(el.dataset.id)]);
 layout();
}
function result(s){
 let msg='';
 if(s.saved)msg='A simulated public copy remains outside the session.';
 if(task==='file'&&!s.saved)msg=s.file?'One file is in memory.':'No temporary file in memory.';
 if(task==='grant')msg=s.enabled?'Watcher on':s.overlay&&s.media?'Both grants ready. Watcher off.':'Watcher off';
 if(task==='block')msg=levels[s.level]+(s.paused?' · Paused for this site':' · No site pause');
 if(task==='media')msg=fmt(s.elapsed)+' / 2:48 · '+s.speed+'×';
 if(task==='network')msg=(s.net?'Connected':'Offline')+' · '+s.test+' of 2 readings';
 const live=document.querySelector('.result');
 if(live&&live.textContent!==msg)live.textContent=msg;
}
function paint(s,preserve=false){
 const el=document.querySelector(`.phone[data-id="${s.id}"]`);
 if(!el)return;
 const offset=preserve?el.querySelector('.scroll')?.scrollTop:0;
 const old=el.contains(document.activeElement)?document.activeElement?.dataset.act:null;
 el.className='phone d'+s.id+(s.wide?' wide':'')+(isDark(s)?' dark':' light')+(s.full?' full':'');
 el.dataset.screen=s.page;
 el.innerHTML=page(s);
 const scroll=el.querySelector('.scroll');
 if(scroll)scroll.scrollTop=offset||0;
 if(old&&preserve)el.querySelector('[data-act="'+old+'"]')?.focus({preventScroll:true});
 if(s.page==='viewer')position(s,el);
 if(!preserve&&scroll&&document.readyState!=='loading'&&!matchMedia('(prefers-reduced-motion: reduce)').matches)
   scroll.animate([{opacity:.55,transform:'translateY(5px)'},{opacity:1,transform:'translateY(0)'}],{duration:150,easing:'ease-out'});
 if(s.id===selected)result(s);
}
function layout(){
 const [,width,height]=simDevices[device];
 for(const stage of document.querySelectorAll('.stage')){
   const el=stage.querySelector('.phone'),shell=el.parentElement;
   const [w,h]=el.classList.contains('wide')?[height,width]:[width,height];
   const cap=mode==='compare'?700:zoom?h+20:785;
   const screenH=window.innerHeight||820;
   const available=zoom?Math.max(510,screenH-68):mode==='compare'?Math.min(cap,Math.max(490,screenH-307)):Math.min(cap,Math.max(650,screenH-118));
   const scale=Math.min((stage.clientWidth-16)/w,available/h,1);
   el.style.cssText=`width:${w}px;height:${h}px;transform:scale(${scale})`;
   shell.style.width=w*scale+'px';shell.style.height=h*scale+'px';
 }
}
function startTask(k){
 task=k;
 let s=one();
 Object.assign(s,fresh(selected),{rail:s.rail});
 if(['media','file','block'].includes(k))act(s,'browser');
 if(k==='block'||k==='file')act(s,'viewer');
 if(k==='network')act(s,'net');
 if(k==='grant'){act(s,'util');act(s,'shots')}
 render();
}
function switchConcept(i){
 if(mode==='try'&&selected!==i){
  const old=one();
  models[i]={...old,id:i,stack:old.stack.slice(),playing:false};
 }
 models.forEach(s=>s.playing=false);
 selected=i;
 mode='try';
 render();
}
root.addEventListener('click',e=>{
 const b=e.target.closest('button');
 if(!b)return;
 if(b.dataset.act){
  const s=models[Number(b.closest('.phone').dataset.id)],before=s.page;
  if(b.dataset.act==='play')models.forEach(o=>{if(s!==o&&o.playing){o.playing=false;paint(o,true)}});
  act(s,b.dataset.act);
  paint(s,before===s.page&&b.dataset.act!=='fullscreen');layout();
  return;
 }
 const a=b.dataset.ui;
 if(!a)return;
 if(a.startsWith('concept'))switchConcept(+a.slice(-1));
 else if(a==='zoom'){zoom=!zoom;render()}
 else if(a==='reset'){models=[0,1,2,3].map(i=>fresh(i));task='free';render()}
 else{
  models.forEach(s=>s.playing=false);
  if(a==='compare'){
   if(selected===3)selected=1;
   task='free';
  }
  mode=a;zoom=false;render();
 }
 window.scrollTo(0,0);
});
root.addEventListener('change',e=>{
 const {setting}=e.target.dataset,v=e.target.value;
 if(!setting)return;
 if(setting==='device'){device=+v;models=[0,1,2,3].map(i=>fresh(i));task='free'}
 if(setting==='theme')theme=['mixed','dark','light'][+v];
 if(setting==='rail')models.forEach(s=>s.rail=v==='0'?'bottom':'top');
 if(setting==='task'){startTask(v);return}
 render();
});
function position(s,el){
 const slider=el.querySelector('input');
 if(!slider)return;
 slider.value=s.elapsed;
 slider.style.setProperty('--pct',100*s.elapsed/s.duration+'%');
 slider.setAttribute('aria-valuetext',fmt(s.elapsed)+' of 2:48');
 el.querySelector('.time').textContent=fmt(s.elapsed);
 const sub=el.querySelector('.subtitles');
 if(sub)sub.textContent=s.elapsed<56?'The light fades over the pass.':s.elapsed<112?'A ripple crosses the lake.':'The last ridge falls into shadow.';
 const still=el.querySelector('.still');
 if(still&&!matchMedia('(prefers-reduced-motion: reduce)').matches)still.style.transform='scale('+(1+s.elapsed/1400)+')';
}
root.addEventListener('input',e=>{
 if(e.target.type!=='range')return;
 const el=e.target.closest('.phone'),s=models[+el.dataset.id];
 s.elapsed=Number(e.target.value);position(s,el);result(s);
});
let press;
root.addEventListener('pointerdown',e=>{
 const el=e.target.closest('.art');
 if(el&&!e.target.closest('button'))press=[e.clientX,e.clientY,e.pointerId,el.closest('.phone')];
});
document.addEventListener('pointerup',e=>{
 if(!press||press[2]!==e.pointerId)return;
 const [x,y,,el]=press;press=null;
 const s=models[Number(el.dataset.id)];
 if(s.page!=='viewer'||Math.abs(e.clientY-y)>45||Math.abs(e.clientX-x)<42)return;
 act(s,e.clientX>x?'forward':'rewind');paint(s,true);
});
document.addEventListener('pointercancel',()=>press=null);
window.addEventListener('keydown',e=>{
 if(e.key!=='Escape'||mode==='report')return;
 if(zoom){zoom=false;render();return}
 const el=document.activeElement.closest('.phone');
 const s=el?models[+el.dataset.id]:one();
 if(s.page!=='home'){act(s,'back');paint(s);layout()}
});
function pauseAll(){models.forEach(s=>{if(s.playing){s.playing=false;paint(s,true)}})}
document.addEventListener('visibilitychange',()=>{if(document.hidden)pauseAll()});
window.addEventListener('pagehide',()=>{pauseAll();models.forEach(s=>leave(s))});
window.addEventListener('pageshow',e=>{if(e.persisted)render()});
setInterval(()=>{
 for(const s of models)if(s.playing&&s.page==='viewer'){
   const el=document.querySelector(`.phone[data-id="${s.id}"]`);
   if(!el)continue;
   s.elapsed=Math.min(s.elapsed+s.speed*.25,s.duration);
   if(s.elapsed>=s.duration){s.playing=false;paint(s,true)}else position(s,el);
   if(s.id===selected)result(s);
 }
},250);
window.addEventListener('resize',layout);
render();
