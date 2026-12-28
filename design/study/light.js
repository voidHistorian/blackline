// SPDX-License-Identifier: GPL-3.0-only
// All readings, links and playback in this offline review are illustrative.
const root=document.querySelector('#lightStudy'), device=0, isDark=()=>false;
const s=fresh(0);
const sections=[
 ['home','Home','dashboard','Two quick readings and a fixed browser button. Tap Battery for the dial, or Display for the scale drawing.'],
 ['dash','Dashboard','refresh','The dial gets space here. All three readings show what remains.'],
 ['display','Display','panel','Compare the working resolutions. The Quick Settings tile still controls the Xperia.'],
 ['browser','Private browser','mask','Tap the sample link to open a private tab. Back closes it. Try the optional keyboard in the address field.'],
 ['cinema','Cinema','full','Pinch the scene or toggle Fit and Fill. Max simulates a brighter player. The phone’s actual brightness stays unchanged.'],
 ['entry','Keyboard','control','Try the optional in-app layout for the address field. This is a visual sample only. No typed text is accepted.']
];
const navigate=(to)=>{
 Object.assign(s,fresh(0,s.level),{boost:false,fill:false,localKeys:false});
 if(to==='home')return;
 if(['cinema','entry'].includes(to))act(s,'browser');
 if(to==='cinema'){act(s,'viewer');act(s,'fullscreen');return}
 act(s,to);
 if(to==='entry')s.localKeys=true;
};
function front(){
 const guide=btn('display','<span class="grow">'+tag('Active display')+'<strong>4K</strong><small>3840 × 1644 px</small></span>'+profileGraphic(),'panelLink');
 const tile=(title,value,pct)=>btn('dash',tag(title)+'<strong>'+value+'</strong>'+tinyTicks(pct),'pmetric');
 const tools=card(row('net','network','Network','',s.net?'Wi-Fi':'Offline'),
  row('dual','dual','Dual download','','Wi-Fi + mobile'),row('sound','sound','Audio','',s.connected?'Bluetooth':'Speaker'),
  row('util','control','Shortcuts','',s.enabled||s.light?(Number(s.light)+Number(s.enabled))+' on':'Off'));
 return '<div class="scroll home"><div class="homehead">'+logo()+ib('settings','gear','Settings')+'</div>'+guide+
 '<div class="pmetrics">'+tile('Battery','78%',.78)+tile('Free space','45 GB',.45)+'</div>'+
 tag('Tools','caption')+tools+'</div><div class="dock">'+btn('browser',I('mask',24)+'<b>Private browser</b>'+I('arrow',24),'launch')+'</div>';
}
function dashboard(){
 return head('Dashboard','back',ib('refresh','refresh','Refresh sample'))+'<div class="scroll content">'+
 '<div class="instrument">'+dial()+'<span class="dialText">'+tag('Battery')+'<strong>78<sup>%</sup></strong><small>26 °C</small></span></div>'+
 card(meter('Free space','45 of 100 GB',45),meter('Available RAM','2 of 6 GB',33))+
 tag('Device','caption')+card(row('display','panel','Display','','4K'),row('net','network','Network','',s.net?'Wi-Fi':'Offline'),row('sound','sound','Audio','',s.connected?'Bluetooth':'Speaker'))+
 hint(s.read?'Sample refreshed.':'Sample readings · 09:41')+'</div>';
}
function keyboard(){
 const keys=['qwertyuiop','asdfghjkl','↑zxcvbnm⌫'].map(r=>'<div>'+[...r].map(k=>'<span>'+k+'</span>').join('')+'</div>').join('');
 return head('Address','back',btn('end','End','end'))+'<div class="scroll content">'+
 card(row('keys','lock','In-app keyboard','Address and Find only',s.localKeys?'On':'Off',s.localKeys?'tick':'ring'))+
 hint(s.localKeys?'No suggestions, learning or clipboard. Website fields still use your system keyboard.':'The system keyboard can see what you type. The app requests that it skip learning.')+
 hint('Layout preview only. Use the arrow to open the sample.')+'</div><div class="entry"><span>ridge.example</span>'+ib('openpage','arrow','Open sample')+'</div>'+
 (s.localKeys?'<div class="keySample" aria-label="Illustrated keyboard">'+keys+'<div><span>123</span><span>/</span><span style="flex:5">space</span><span>.</span><span>.com</span></div></div>':'<div class="kbd">System keyboard area</div>');
}
function content(){
 if(s.page==='home')return front();
 if(s.page==='dash')return dashboard();
 if(s.page==='entry')return keyboard();
 const native=detail(s);
 if(native)return native;
 return browser(s).replace('Try a sample video','Open video in private tab')
 .replace('>Private session<','>'+(s.page==='viewer'?'Private tab 2 of 2':'Private session')+'<')
 .replace('Local illustration with a simulated timeline. No audio or video is loaded.','Tap the expand icon to try 21:9. Back closes this sample tab.');
}
function film(){
 const control=(a,title,on)=>btn(a,title,'movieAction','aria-pressed="'+on+'"');
 return '<div class="film"><div class="filmHead">'+btn('back',I('back',20)+'Back')+'<span>Last light</span>'+btn('end','End session')+'</div>'+
 '<div class="glass"><div class="frame16">'+scene('full')+'</div>'+(s.cc?'<span class="words">The light fades over the pass.</span>':'')+'</div>'+
 '<div class="filmRail">'+btn('play',I(s.playing?'pause':'play',23),'','aria-label="'+(s.playing?'Pause':'Play')+'"')+'<span class="time">'+fmt(s.elapsed)+'</span><input type="range" min="0" max="168" value="'+s.elapsed+'" aria-label="Position"><span>2:48</span></div>'+
 '<div class="filmTools"><div>'+control('fit','Fit',!s.fill)+control('fill','Fill',!!s.fill)+'</div>'+control('cc','CC',s.cc)+control('max',I('sun',18)+'Max',!!s.boost)+'</div>'+
 '<div class="filmInfo" aria-live="polite">'+(s.fill?'21:9 · Crops top and bottom':'16:9 · Full picture')+' &nbsp; / &nbsp; '+(s.boost?'Max brightness':'Default brightness')+' &nbsp; / &nbsp; SDR</div></div>';
}
function draw(keep=false){
 const selected=s.full?'cinema':s.page==='entry'?'entry':s.page==='dash'?'dash':['display','guide','recovery'].includes(s.page)?'display':s.page==='browser'||s.stack.includes('browser')?'browser':'home';
 const index=sections.findIndex(t=>t[0]===selected);
 const scroll=keep?document.querySelector('.scroll')?.scrollTop:0;
 const links=sections.map(([id,name,icon],i)=>'<button data-go="'+id+'" aria-pressed="'+(i===index)+'">'+I(icon,19)+'<span>'+name+'</span>'+I('next',15)+'</button>').join('');
 root.className=s.full?'landscape':'portrait';
 const phone=s.full?'':'<div class="stage"><div class="housing"><div class="phone d0 light">'+stamp()+content()+'<div class="handle"><i></i></div></div></div></div>';
 root.innerHTML='<div class="guide"><div class="kicker">BLΛCKLINE &nbsp; / &nbsp; 02</div><h1>Light edition</h1><div class="links">'+links+'</div><p>'+sections[index][3]+'</p><small>Offline prototype · Sample data</small></div>'+(s.full?film():phone);
 fitPhone();syncArt();
 if(scroll)document.querySelector('.scroll').scrollTop=scroll;
}
function fitPhone(){
 const frame=root.querySelector('.housing');
 if(!frame)return;
 const scale=Math.min(1,(frame.parentElement.clientWidth-16)/418,780/975);
 frame.style.width=418*scale+'px';frame.style.height=975*scale+'px';
 frame.firstElementChild.style.transform='scale('+scale+')';
}
function syncArt(){
 const glass=root.querySelector('.glass');
 if(!glass)return;
 glass.classList.toggle('filled',!!s.fill);glass.classList.toggle('boost',!!s.boost);
}
function updateTime(){
 const input=root.querySelector('input[type=range]');
 if(!input)return;
 input.value=s.elapsed;
 input.style.setProperty('--pct',100*s.elapsed/s.duration+'%');
 root.querySelector('.time').textContent=fmt(s.elapsed);
 const words=root.querySelector('.words,.subtitles');
 if(words)words.textContent=s.elapsed<56?'The light fades over the pass.':s.elapsed<112?'A ripple crosses the lake.':'The last ridge falls into shadow.';
}
root.addEventListener('click',e=>{
 const b=e.target.closest('button');
 if(!b)return;
 const a=b.dataset.act,was=s.page,wasFull=s.full;
 if(b.dataset.go)navigate(b.dataset.go);
 else if(a==='max')s.boost=!s.boost;
 else if(a==='fill'||a==='fit')s.fill=a==='fill';
 else if(a==='keys')s.localKeys=!s.localKeys;
 else act(s,a);
 if(!s.full){s.boost=false;s.fill=false}
 if(s.page==='home')s.localKeys=false;
 draw(was===s.page&&!b.dataset.go);updateTime();
 if(wasFull!==s.full)window.scrollTo(0,0);
});
root.addEventListener('input',e=>{if(e.target.type==='range'){s.elapsed=+e.target.value;updateTime()}});
const pointers=new Map();
let initialDistance=0;
function span(){
 const [a,b]=pointers.values();
 return Math.hypot(a.x-b.x,a.y-b.y);
}
root.addEventListener('pointerdown',e=>{
 const glass=e.target.closest('.glass');if(!glass)return;
 glass.setPointerCapture(e.pointerId);pointers.set(e.pointerId,e);
 if(pointers.size===2)initialDistance=span();
});
root.addEventListener('pointermove',e=>{
 if(!pointers.has(e.pointerId))return;
 pointers.set(e.pointerId,e);
 if(pointers.size!==2)return;
 const delta=span()-initialDistance;
 if(Math.abs(delta)>18){s.fill=delta>0;syncArt();initialDistance=span()}
});
function stopPinch(e){
 if(!pointers.delete(e.pointerId))return;
 if(!pointers.size&&s.full){draw();updateTime()}
}
for(const event of ['pointerup','pointercancel','lostpointercapture'])root.addEventListener(event,stopPinch);
document.addEventListener('visibilitychange',()=>{if(document.hidden){s.boost=false;s.playing=false;draw();updateTime()}});
window.addEventListener('resize',fitPhone);
setInterval(()=>{if(s.playing&&s.page==='viewer'){
 s.elapsed=Math.min(s.duration,s.elapsed+s.speed);
 if(s.elapsed===s.duration){s.playing=false;draw()}
 updateTime();
}},1000);
draw();
