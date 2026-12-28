// SPDX-License-Identifier: GPL-3.0-only
// This prototype never loads a web page, stores a visit or contacts a device.
const marks={...assets.icons,
  sun:"M12 2v2m0 16v2M2 12h2m16 0h2M5 5l1.5 1.5m11 11L19 19M5 19l1.5-1.5m11-11L19 5M17 12a5 5 0 1 1-10 0a5 5 0 1 1 10 0",
  moon:"M20 15A9 9 0 0 1 9 4a9 9 0 1 0 11 11Z",
  more:"M5 12v.1M12 12v.1M19 12v.1",arrow:"M5 12h14m-6-6 6 6-6 6", diagonal:"M5 19 19 5M7 5h12v12",
  panel:"M5 3h14v18H5zM9 17h6", control:"M3 7h10m4 0h4M3 17h4m4 0h10M13 5v4h4V5zM7 15v4h4v-4z",
  gear:"M12 2l2 2 3-.2 1.3 2.7L21 8l-.5 3 1 2.8-2 2.2-.8 3-3 .4L12 22l-3-2-3-.6-1-3-2.4-2 .8-3L3 8l2.7-1.5L7 4l3 .1zM15.5 12a3.5 3.5 0 1 1-7 0 3.5 3.5 0 1 1 7 0",
  tick:"M4 12l5 5L20 6", pause:"M8 5v14M16 5v14", search:"M17 10a7 7 0 1 1-14 0 7 7 0 1 1 14 0M15 15l6 6",
  close:"M6 6l12 12M18 6 6 18", up:"M4 15l8-8 8 8",lock:"M5 10h14v11H5zM8 10V7a4 4 0 1 1 8 0v3m-4 4v3",
  full:"M9 4H4v5m11-5h5v5M4 15v5h5m11-5v5h-5", plus:"M4 12h16M12 4v16", minus:"M4 12h16",
  audio:"M3 9h4l5-5v16l-5-5H3zM16 8q4 4 0 8m3-11q7 7 0 14", home:"M3 11l9-8 9 8v10h-6v-7H9v7H3z",
  chip:"M5 5h14v14H5zM9 9h6v6H9zM9 2v3m6-3v3M9 19v3m6-3v3M2 9h3m-3 6h3m14-6h3m-3 6h3",
  check:"M4 12l5 5L20 6", hand:"M9 12V4a1.5 1.5 0 0 1 3 0v7-4a1.5 1.5 0 1 1 3 0v4-2a1.5 1.5 0 1 1 3 0v3a1.5 1.5 0 1 1 3 0v3q0 6-6 6h-3q-3 0-5-3l-4-6a2 2 0 0 1 3-2l3 3",
  ring:"M20 12a8 8 0 1 1-16 0 8 8 0 1 1 16 0"
};
const I=(id,size=22)=>`<svg aria-hidden="true" width="${size}" height="${size}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="${id==='more'?3:1.7}" stroke-linecap="round" stroke-linejoin="round"><path d="${marks[id]}"/></svg>`;
const logo=()=>`<svg class="mark" viewBox="0 0 236 24" role="img" aria-label="Blackline"><path fill-rule="evenodd" fill="currentColor" d="${assets.wordmark[0]}"/><path fill="var(--brand,currentColor)" d="${assets.wordmark[1]}"/></svg>`;
const places={display:['panel','Display','Profile and resolution'],dash:['dashboard','Dashboard','Battery, storage and RAM'],browser:['mask','Private browser','Start a fresh session'],net:['network','Network','Speed test and dual download'],sound:['sound','Audio','Outputs and formats'],util:['control','Shortcuts','Shutter Light and Shot Drop'],settings:['gear','Settings','Permissions and about']};
const levels=['Balanced','Strict','Maximum'];
const simDevices=[['Xperia',418,975],['S23',411,882],['Compact',393,851]];
function fresh(id,level=1){
 return {id,level,page:'home',stack:[],elapsed:42,duration:168,muted:false,playing:false,speed:1,cc:true,
   paused:false,file:'',saved:false,showBar:true,notice:'',test:0,net:true,delivery:'',connected:true,route:'Wi-Fi only',
   media:false,overlay:false,enabled:false,light:false,screen:'',full:false,read:0,rail:'bottom',wide:false};
}
const tag=(t,c='')=>`<span class="label ${c}">${t}</span>`;
const btn=(act,body,cls='',attr='')=>`<button type="button" class="${cls}" data-act="${act}" ${attr}>${body}</button>`;
const ib=(act,icon,label)=>btn(act,I(icon),'ic',`aria-label="${label}" title="${label}"`);
const cta=(act,name,secondary=false,attr='')=>btn(act,name,'cta '+(secondary?'quiet':''),attr);
const card=(...bits)=>`<div class="card">${bits.join('')}</div>`;
const hint=t=>`<p class="hint">${t}</p>`;
const row=(act,icon,name,detail='',value='',tail='next')=>btn(act,`${icon?I(icon,23):''}<span class="grow"><b>${name}</b>${detail?`<small>${detail}</small>`:''}</span>${value?`<span class="value">${value}</span>`:''}${tail?I(tail,20):''}`,'row');
const head=(title,back='back',extra='')=>`<div class="head">${ib(back,'back','Back')}<h2>${title}</h2>${extra}</div>`;
const line=(k,v)=>`<div class="pair"><span>${k}</span><strong>${v}</strong></div>`;
const meter=(k,v,n)=>`<div class="measure">${line(k,v)}<div class="meter"><i style="width:${n}%"></i></div></div>`;
const fmt=t=>Math.floor(t/60)+':'+String(Math.floor(t)%60).padStart(2,'0');
const stamp=()=>`<div class="status"><b>09:41</b>${device===1?'<span></span>':''}<svg width="65" height="16" viewBox="0 0 65 16" fill="currentColor"><path d="M0 13h3V9H0zm5 0h3V6H5zm5 0h3V3h-3zM17 5Q25-2 33 5l-8 9z"/><rect x="39" y="3" width="21" height="10" rx="2.5" stroke="currentColor" fill="none"/><rect x="41" y="5" width="13" height="6" rx="1"/><rect x="62" y="6" width="1.8" height="4" rx="1"/></svg></div>`;
const tinyTicks=(v,n=40)=>`<div class="tickset" aria-hidden="true">${Array.from({length:n},(_,i)=>`<i class="${i/n<v?'on':''}"></i>`).join('')}</div>`;
function dial(percent=78){
 let ticks='';
 for(let i=0;i<=100;i++){
   const angle=-142+i*2.84;
   ticks+=`<path transform="rotate(${angle},150,150)" d="M150 10v${i%10===0?23:i%5===0?17:11}" stroke="currentColor" opacity="${i<=percent?1:.21}" stroke-width="${i%10===0?3:1.6}"/>`;
 }
 return `<svg viewBox="0 0 300 278" class="dial" aria-hidden="true">${ticks}
 <circle cx="150" cy="150" r="109" stroke="currentColor" opacity=".12" fill="none"/>
 <circle transform="rotate(${-142+percent*2.84},150,150)" cx="150" cy="44" r="6" fill="currentColor"/>
 <circle transform="rotate(-142,150,150)" cx="150" cy="44" r="5" fill="none" stroke="currentColor" stroke-width="2"/>
 <g fill="currentColor" font-size="12" text-anchor="middle" font-family="monospace"><text x="90" y="255">0</text><text x="210" y="255">100</text></g></svg>`;
}
function profileGraphic(){
 // A scale drawing. The rectangles preserve both the display aspect and 1.5× linear ratio.
 let grid='';
 for(let i=1;i<12;i++)grid+=`<path d="M${10+14*i} 16v72" opacity=".22"/>`;
 for(let i=1;i<6;i++)grid+=`<path d="M10 ${16+12*i}h168" opacity=".22"/>`;
 return `<svg class="profileGraphic" viewBox="0 0 190 110" fill="none" stroke="currentColor" aria-hidden="true">
 <rect x="10" y="16" width="168" height="72" rx="4"/>${grid}<rect x="38" y="28" width="112" height="48" stroke-width="1.6" stroke-dasharray="3 3"/>
 <path d="M4 16h12m-6-6v12M172 88h12m-6-6v12M10 95v6h168v-6" stroke-width="1.3"/><circle cx="94" cy="52" r="4" fill="currentColor"/></svg>`;
}
function gauge(title,value,unit,pct){
 const dots=Array.from({length:50},(_,i)=>`<path d="M80 6v${i%5===0?12:8}" transform="rotate(${i*7.2} 80 80)" stroke="currentColor" opacity="${i<pct/2?1:.19}" stroke-width="3"/>`).join('');
 return `<span class="gauge"><svg viewBox="0 0 160 160" aria-hidden="true">${dots}<circle cx="80" cy="23" r="4.5" fill="currentColor" transform="rotate(${pct*3.6} 80 80)"/></svg><span><b>${value}<sup>${unit}</sup></b><small>${title}</small></span></span>`;
}
function home(s){
 const x=device===0, precision=s.id===0, essential=s.id===1;
 const profile=x?'4K':'60 Hz', px=x?'3840 × 1644':'2340 × 1080';
 const top=`<div class="homehead">${logo()}${ib('settings','gear','Settings')}</div>`;
 const browser=btn('browser',I('mask',24)+'<b>Private browser</b>'+I('arrow',24),'launch');
 const quick=(key,val='',desc=false)=>row(key,places[key][0],places[key][1],desc?places[key][2]:'',val);
 let main;
 if(precision)main=`
   ${btn('display',`<span>${tag(x?'Display profile':'Display mode')}<strong class="big">${profile}</strong><small>${px} px</small></span>${x?profileGraphic():I('panel',65)}`,'readout')}
   <div class="pmetrics">${btn('dash',tag('Battery')+'<strong>78%</strong>'+tinyTicks(.78),'pmetric') }${btn('dash',tag('Free space')+'<strong>45 GB</strong>'+tinyTicks(.45),'pmetric')}</div>
   ${tag('Device','caption')}${card(quick('dash','45 GB free'),quick('net',s.net?'Wi-Fi':'Offline'),quick('sound',s.connected?'Bluetooth':'Speaker'),x?quick('util',s.light||s.enabled?(Number(s.light)+Number(s.enabled))+' on':'Off'):'')}
   ${hint(x?'Display changes use the Quick Settings tile.':'Android reports this mode. Preview only.')}`;
 if(essential)main=`
   <div class="essentialHero">${tag('Battery')}${btn('dash',`<span class="huge">78<span>%</span></span><span class="batteryInfo"><i class="orb"></i>On battery<small>26 °C</small></span>`,'essCharge')}</div>
   ${card(quick('display',profile),quick('dash','45 GB free'),quick('net',s.net?'Wi-Fi':'Offline'),quick('sound',s.connected?'Bluetooth':'Speaker'),x?quick('util',(Number(s.light)+Number(s.enabled))+' on'):'')}
   ${hint(x?'Switch display profiles in Quick Settings.':'Display mode is read-only in this preview.')}`;
 if(s.id===2)main=`${btn('dash',dial()+`<span class="dialText">${tag('Battery')}<strong>78<sup>%</sup></strong><small>26 °C</small></span>`,'instrument','aria-label="Battery 78 percent, 26 degrees. Open Dashboard"')}
 <div class="pads">${[['display','panel',profile],['net','network',s.net?'Wi-Fi':'Offline'],['sound','sound',s.connected?'Bluetooth':'Speaker'],x?['util','control',(Number(s.light)+Number(s.enabled))+' on']:['settings','gear','Preview']].map(([k,ic,v])=>btn(k,I(ic,24)+`<span>${places[k][1]}</span><b>${v}</b>`,'pad')).join('')}</div>
 ${btn('dash','Device dashboard'+I('arrow'),'dashlink')}`;
 if(s.id===3)main=`
 ${btn('dash',`<span class="dashTitle"><b>Dashboard</b>${I('next',20)}</span><span class="gauges">${gauge('Battery',78,'%',78)}${gauge('Free space',45,'GB',45)}</span>`,'combined')}
 ${tag('Tools','caption')}
 ${card(row('display','panel','Display',x?'Switch in Quick Settings':'Current mode · Read-only',profile),
 quick('net',s.net?'Wi-Fi':'Offline'),row('dual','dual','Dual download','', 'Wi-Fi + mobile'),quick('sound',s.connected?'Bluetooth':'Speaker'),x?quick('util',s.enabled||s.light?(Number(s.light)+Number(s.enabled))+' on':'Off'):'')}`;
 return `<div class="scroll home">${top}${main}</div><div class="dock">${browser}</div>`;
}
function detail(s){
 const x=device===0;
 switch(s.page){
 case 'display':return head('Display')+`<div class="scroll content">${tag(x?'Active profile':'Example screen mode')}<h1>${x?'4K display':'60 Hz'}</h1>
 ${x?card(`<div class="gridCompare">${profileGraphic()}<div><b>4K · solid</b><small>3840 × 1644 · 630 dpi</small><b>Sony Auto · dashed</b><small>2560 × 1096 · 420 dpi</small></div></div>`):card(line('Resolution','2340 × 1080'),line('Refresh rate','60 Hz'))}
 ${hint(x?'This changes Android’s working resolution. Video quality still depends on the app and source.':'The S23 study uses sample values. There is no Xperia tile in Preview.')}
 ${x?card(row('guide','panel','How to switch','Use the 4K Quick Settings tile'),row('recovery','reload','Restore Sony Auto','Before removing Blackline')):''}
 ${x?hint('Only the tile changes your display. Nothing here writes settings.'):''}</div>`;
 case 'guide':case 'recovery':return head(s.page==='guide'?'Switch profile':'Restore Sony Auto')+`<div class="scroll content"><h1>Quick Settings</h1>${card(line('1','Swipe down twice'),line('2','Find the 4K display tile'),line('3','Tap it to change profile'))}
 ${hint('If the tile is missing, use Edit to add it after setup. Check the profile in Blackline. Restore Sony Auto before uninstalling.')}
 ${cta('back','Back to display')}</div>`;
 case 'dash':return head('Dashboard','back',ib('refresh','refresh','Refresh sample'))+`<div class="scroll content">
 ${tag('Battery · 26 °C')}<h1>78%</h1>${card(meter('Storage','45 of 100 GB free',55),meter('RAM','2 of 6 GB available',67))}
 ${hint('Bars show the share in use.')}${card(row('net','network','Network','',s.net?'Wi-Fi':'Offline'),row('display','panel','Display','',x?'4K':'60 Hz'),row('sound','sound','Audio','',s.connected?'Bluetooth':'Speaker'))}
 ${hint(s.read?'Sample refreshed. No history kept.':'Snapshot at 09:41. Tap refresh for a new reading.')}</div>`;
 case 'sound':return head('Audio')+`<div class="scroll content">${tag('Available output')}<h1>${s.connected?'Headphones':'Speaker'}</h1>
 ${card(line('Connection',s.connected?'Bluetooth':'Built in'),line('Supported rate',s.connected?'44.1 / 48 kHz':'48 kHz'),line('Supported format','16-bit PCM'))}
 ${hint('Capabilities only. The current codec and streaming quality may differ.')}${cta('connect',s.connected?'Simulate disconnect':'Simulate reconnect',true)}
 ${tag('System shortcuts','caption') }${card(row('audiohelp','sound','Sound settings','','','diagonal'),row('audiohelp','control','Bluetooth devices','','','diagonal'))}</div>`;
 case 'audiohelp':return head('System settings')+`<div class="scroll content"><h1>Android takes over</h1>${hint('On a phone, the selected shortcut opens Android settings. This study stays offline.')}${cta('back','Return to Audio')}</div>`;
 case 'net':return head('Network')+`<div class="scroll content">${tag(s.net?'Wi-Fi · Online':'Offline')}
 <h1>${!s.net?'No internet':s.test===0?'Speed test':s.test===1?'42.6 Mbps':'58.1 Mbps'}</h1>
 ${s.test&&s.net?card(meter('Desk','42.6 Mbps',s.test===1?100:73.32),s.test>1?meter('Window','58.1 Mbps',100):'')+hint(s.test>1?'15.5 Mbps faster in this pair. Repeat in reverse order before choosing a spot.':'Try a second location on the same connection.') :hint(s.net?'A real test sends your IP to Cloudflare and uses up to 2 MB plus overhead. This simulation uses no data.':'Connect to Wi-Fi or mobile data, then try again.')}
 ${cta('test',s.test===0?'Simulate desk test':s.test===1?'Simulate window test':'Clear comparison',false,s.net?'':'disabled')}
 ${cta('offline',s.net?'Simulate offline':'Reconnect sample Wi-Fi',true)}
 ${tag('Transfers','caption')}${card(row('dual','dual','Dual download','Compare Wi-Fi with both paths'))}</div>`;
 case 'dual':return head('Dual download')+`<div class="scroll content">${tag('Public sample · 10 MiB')}<h1>${s.delivery||'Choose a path'}</h1>
 ${card(...['Wi-Fi only','Wi-Fi + mobile'].map((v,i)=>row('route'+i,i?'dual':'wifi',v,i?'Up to 2 MiB mobile for this sample':'No cellular data','',s.route===v?'tick':'ring')))}
 ${hint(s.route==='Wi-Fi only'?'Start here for a baseline. The sample is discarded.':'The host sees both IPs. Data charges may apply. A slow mobile path can increase total time.')}
 ${s.delivery?card(line('Wi-Fi',s.route==='Wi-Fi only'?'10 MiB':'8 MiB'),line('Mobile',s.route==='Wi-Fi only'?'0 MiB':'2 MiB'),line('Total',s.route==='Wi-Fi only'?'2.1 s':'2.6 s')):''}
 ${s.net?cta('transfer','Simulate download'):cta('offline','Reconnect sample Wi-Fi')}
 ${hint('Real files need a public HTTPS link and space for two copies. Keep this screen open. No private browser link is transferred here.')}</div>`;
 case 'util':return head('Shortcuts')+`<div class="scroll content">${card(row('light','shutter','Shutter Light','Camera key flashlight',s.light?'On':'Off'),row('shots','shot','Shot Drop','Drag a screenshot',s.enabled?'On':'Off'))}${hint('Choose a shortcut to review access. Nothing turns on automatically.')}</div>`;
 case 'light':return head('Shutter Light')+`<div class="scroll content"><h1>${s.light?'On':'Off'}</h1>${hint('Two full camera clicks toggle the flashlight, including in a pocket. Android sends hardware key events. Blackline checks the camera button and passes keys through. It cannot read screen contents.')}${cta('togglelight',s.light?'Simulate disabling':'Simulate enabling in Accessibility')}</div>`;
 case 'shots':return head('Shot Drop')+`<div class="scroll content">${tag('Screenshot thumbnails')}<h1>${s.enabled?'On':'Off'}</h1>
 ${card(row('grant','folder','Media access','Includes other images',s.media?'Allowed':'Off'),row('overlay','shot','Display over apps','Allows floating thumbnails',s.overlay?'Allowed':'Off'))}
 ${hint(s.notice||(!s.media||!s.overlay?'Both permissions are needed. Either can be denied.':s.enabled?'Turn off to stop the watcher. Remove access separately.':'Access is ready. The watcher is still off.'))}
 ${cta('enable',s.enabled?'Turn off Shot Drop':'Turn on Shot Drop',false,s.media&&s.overlay?'':'disabled')}</div>`;
 case 'grant':case 'overlay':{let m=s.page==='grant';return head('Review access')+`<div class="scroll content">${tag('Simulation · No system request')}<h1>${m?'Media access':'Display over apps'}</h1>
 ${hint(m?'On Android 11 this grants image access beyond screenshots to the app. Shot Drop looks for recent screenshots.':'The thumbnail floats over other apps. Dismissing it keeps the original image.')}
 ${cta('allow','Allow in demo') }${cta('deny',(m?s.media:s.overlay)?'Revoke in demo':'Deny',true)}</div>`;}
 case 'settings':return head('Settings')+`<div class="scroll content">${tag('This prototype')}<h1>Blackline</h1>${card(line('Device',simDevices[device][0]),line('Theme',isDark(s)?'Dark':'Light'),line('Data','Fictional'))}
 ${x?card(row('util','control','Shortcut permissions'),row('recovery','panel','Display recovery')):hint('This preview omits Xperia shortcuts and display writes.')}
 ${hint('Project links and build details move here. The real app keeps its setup, findings and source links. This prototype keeps all selections in memory.') }${cta('reset','Reset this concept',true)}</div>`;
 }
}

function scene(id){
 let ridges='',waves='';
 for(let j=0;j<6;j++){
  let p=`M0 600`;
  for(let i=0;i<=960;i+=4){
   const h=235+40*j+Math.sin(i*.012+j*.8)*33+Math.cos(i*.049+j)*5 + Math.sin(i*.141+j)*1.8
     -Math.pow(Math.abs(400-i)/530,1.2)*(140-j*9)+Math.cos(i*.004+j*.6)*30;
   p+=`L${i} ${h.toFixed(1)}`;
  }
  ridges+=`<path fill="${['#d08a64','#986662','#795460','#4d4654','#303647','#1b2635'][j]}" d="${p}L960 600Z"/>`;
 }
 for(let i=0;i<18;i++)waves+=`<path stroke="#fed7ab" opacity="${(.55-i*.025).toFixed(2)}" stroke-width="2" d="M${447+Math.sin(i*9)*36-i} ${411+i*7}h${6+(i*37)%83}"/>`;
 return `<svg class="still" viewBox="0 0 960 540" preserveAspectRatio="xMidYMid slice" role="img" aria-label="Illustration of a sunset behind mountain ridges">
 <defs><linearGradient id="sky${id}" x2="0" y2="1"><stop stop-color="#596781"/><stop offset=".37" stop-color="#edaa7a"/><stop offset=".65" stop-color="#ffe49a"/></linearGradient></defs>
 <rect width="960" height="540" fill="url(#sky${id})"/><circle cx="470" cy="181" r="71" fill="#ffebbb"/>
 ${ridges}<path fill="#6d6170" d="M0 411H960V540H0Z"/>${waves}<path d="M0 330L230 392 393 435 251 446 415 454 300 467 390 500 560 540H0ZM960 314L852 339 807 376 603 422 797 444 567 460 707 470 490 528 544 540H960Z" fill="#17202a"/></svg>`;
}
function browser(s){
 const site=s.page==='viewer',full=site&&s.full;
 const end=btn('end',I('close',18)+'End','end','aria-label="End private session"');
 const address=`<div class="address">${ib(site?'back':'end',site?'back':'mask',site?'Back to browser':'Return home')}${btn('entry',I(site?'lock':'search',17)+`<span>${site?'ridge.example':'Search or address'}</span>`,'url') }${ib('block','shield','Ad and tracker blocking')}</div>`;
 const top=`<div class="head browserhead" role="group" aria-label="Private browser">${tag('Private session') }${end}</div>`;
 const shield=row('block','shield','Protection',s.paused?'Paused for ridge.example':'Checks stay on this phone',s.paused?'Paused':levels[s.level]);
 const start=`<div class="scroll bstart">
  <div class="introIcon">${I('mask',48)}</div><h1>Private browser</h1>
  ${hint('Leaving clears pages and temporary files. Anything you save to Downloads stays.')}
  ${card(shield,row('files','folder','Temporary file',s.file||'Nothing in memory'))}
  ${cta('viewer',I('play',20)+'Try a sample video')}
  ${hint('The app sends searches to DuckDuckGo. Sites and networks can see activity. This demo stays offline.')}
 </div>`;
 if(s.page==='entry')return `<div class="scroll">${head('Address','back',end)}${hint('This review accepts no personal input. Open the fictional page to try the player.')}${card(row('openpage','panel','ridge.example','Local video illustration'))}</div><div class="entry"><span>ridge.example</span>${ib('openpage','arrow','Go')}</div><div class="kbd" aria-label="Keyboard space illustration">${[10,9,8].map(n=>`<div>${'<i></i>'.repeat(n)}</div>`).join('')}<small>Keyboard area · simulation</small></div>`;
 if(s.page==='block')return head('Protection','back',end)+`<div class="scroll content">
 ${tag('Blocking level')}${card(...levels.map((l,i)=>row('level'+i,'',l,['Normal · Fewer site issues','Pro · Default','Ultimate · May break players'][i],'',s.level===i?'tick':'ring')))}
 ${hint('The app remembers this level. Rules are checked locally. A site pause clears at the end of the session.')}
 ${s.stack.includes('viewer')?card(row('pauseSite','shield',s.paused?'Resume on ridge.example':'Pause on ridge.example','Reload this site only')):''}
 ${cta('back','Done')}</div>`;
 if(s.page==='receipt')return head('Download saved','back',end)+`<div class="scroll content"><h1>Public copy</h1>${hint('The copy in Downloads would survive the end of this session. This was a simulation. No file was written.')}${cta('back','Return to page')}</div>`;
 if(s.page==='download'||s.page==='files')return head(s.page==='download'?'Download file':'Temporary file','back',end)+`<div class="scroll content">
 ${tag('Sample · 12 MiB')}<h1>Ridge.mp4</h1>
 ${s.page==='download'?hint('Choose where this file should live. Nothing is saved until you choose.'):hint(s.file?'One file in memory. Leaving this session removes it.':'No file in memory.')}
 ${s.page==='download'?card(row('temp','lock','Temporary',s.file?'Replace the file in memory · 32 MiB limit':'Memory only · up to 32 MiB'),row('save','download','Save to Downloads','Visible outside Blackline · stays after exit')):s.file?
 card(row('preview','play','Preview in memory'),row('save','download','Save a copy','Stays in Downloads after exit'),row('discard','close','Discard temporary file')):cta('viewer','Open sample page')}
 ${hint('In the app, permanent downloads depend on free space and the server. Keep the browser open until complete.')}${cta('back','Cancel',true)}</div>`;
 if(s.page==='confirm')return head('Save a public copy?','back',end)+`<div class="scroll content"><h1>Downloads</h1>${hint('Ridge.mp4 would remain on this phone after the private session ends. Other apps may see it. This simulation writes no files.')}${cta('publish','Simulate saving') }${cta('back','Cancel',true)}</div>`;
 let viewer='';
 if(site){
  if(!stills[s.id])stills[s.id]=scene(s.id);
  const tools=`<div class="player">
    <div class="art">${stills[s.id]}${s.cc?'<span class="subtitles">The light fades over the pass.</span>':''}
    ${ib('fullscreen',full?'close':'full',full?'Leave cinema view':'Cinema view')}</div>
    <div class="rail"><span class="time">${fmt(s.elapsed)}</span><input aria-label="Playback position" type="range" min="0" max="${s.duration}" value="${s.elapsed}" style="--pct:${100*s.elapsed/s.duration}%"><span>2:48</span></div>
    <div class="transport">${btn('rewind','−10 s','skip')}${btn('play',I(s.playing?'pause':'play',27),'play',`aria-label="${s.playing?'Pause':'Play'}"`)}${btn('forward','+10 s','skip')}</div>
    <div class="switches">${btn('rate',s.speed+'×','','aria-label="Change speed"')}${btn('cc','CC','',`aria-label="Closed captions" aria-pressed="${s.cc}"`)}${btn('mute',s.muted?'Unmute':'Mute') }${ib('download','download','Download sample')}</div></div>`;
  viewer=`<div class="scroll view ${full?'cinema':''}">${tools}${full?'':`<div class="captionArea">${tag('Ridge · Film 01')}<h2>Last light</h2>${hint('Local illustration with a simulated timeline. No audio or video is loaded.')}
  ${card(shield,row('files','folder','Temporary file',s.file||'Empty'))}</div>`}</div>`;
 }
 if(full)return `${viewer}<div class="rotator">${btn('rotate',I('panel',18)+(s.wide?'Portrait':'Landscape'))}${end}</div>`;
 return `${top}${s.rail==='top'&&(!site||s.showBar)?address:''}${site?viewer:start}
 ${site?btn('bar',I('up',16)+(s.showBar?'Hide address':'Show address'),'showbar'):''}
 ${s.rail==='bottom'&&(!site||s.showBar)?address:''}`;
}
const stills=[];
function page(s){
 const html=s.page==='home'?home(s):detail(s)??browser(s);
 return `${stamp()}${html}<div class="handle"><i></i></div>`;
}
function leave(s){
 const saved=s.saved, level=s.level, rail=s.rail;
 Object.assign(s,{stack:[],page:'home',elapsed:42,paused:false,file:'',playing:false,speed:1,cc:true,muted:false,full:false,wide:false,showBar:true,notice:'',saved,level,rail});
}
function act(s,a){
 const go=p=>{s.stack.push(s.page);s.page=p;s.playing=false;s.notice=''};
 const pop=()=>{s.page=s.stack.pop()||'home';s.playing=false;s.notice=''};
 switch(a){
 case 'back':if(s.full){s.full=false;s.wide=false;break}if(s.page==='browser')leave(s);else pop();break;
 case 'end':leave(s);break;
 case 'reset':Object.assign(s,fresh(s.id));break;
 case 'connect':s.connected=!s.connected;break;
 case 'refresh':s.read++;break;
 case 'offline':s.net=!s.net;s.test=0;s.delivery='';break;
 case 'test':s.test=(s.test+1)%3;break;
 case 'route0':case 'route1':s.route=a==='route0'?'Wi-Fi only':'Wi-Fi + mobile';s.delivery='';break;
 case 'transfer':s.delivery='Sample complete';break;
 case 'togglelight':s.light=!s.light;break;
 case 'allow':case 'deny':{
   const key=s.page==='grant'?'media':'overlay';
   s[key]=a==='allow'; if(!s[key])s.enabled=false;pop();
   if(!s[key])s.notice='Shot Drop is off. The other tools are still available.';
   break;}
 case 'enable':if(s.media&&s.overlay)s.enabled=!s.enabled;s.notice='';break;
 case 'level0':case 'level1':case 'level2':s.level=Number(a.at(-1));break;
 case 'pauseSite':s.paused=!s.paused;pop();break;
 case 'openpage':pop();if(s.page!=='viewer')go('viewer');break;
 case 'bar':s.showBar=!s.showBar;break;
 case 'fullscreen':s.full=!s.full;s.wide=false;break;
 case 'rotate':s.wide=!s.wide;break;
 case 'play':if(s.elapsed>=s.duration)s.elapsed=0;s.playing=!s.playing;break;
 case 'forward':case 'rewind':s.elapsed=Math.min(s.duration,Math.max(0,s.elapsed+(a==='forward'?10:-10)));break;
 case 'cc':s.cc=!s.cc;break;
 case 'mute':s.muted=!s.muted;break;
 case 'rate':{const rates=[.5,.75,1,1.25,1.5,1.75,2,2.5,3];s.speed=rates[(rates.indexOf(s.speed)+1)%rates.length];break;}
 case 'download':s.full=false;s.wide=false;go('download');break;
 case 'temp':s.file='Ridge.mp4 · 12 MiB';s.page='files';break;
 case 'discard':s.file='';break;
 case 'save':go('confirm');break;
 case 'publish':s.saved=true;pop();s.page='receipt';break;
 case 'preview':if(s.stack.at(-1)==='viewer')pop();else go('viewer');break;
 default:go(a);
 }
}
