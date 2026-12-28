// SPDX-License-Identifier: GPL-3.0-only
// Optional PDF export after build.mjs. Use the local Playwright setup described in Handoff.md.
const {chromium}=require('playwright-core');
const path=require('node:path');
const {pathToFileURL}=require('node:url');
(async()=>{
 const b=await chromium.launch({channel:process.env.CHANNEL||'msedge',headless:true});
 try{
  const p=await b.newPage({viewport:{width:1260,height:1000},reducedMotion:'reduce'});
  await p.goto(pathToFileURL(path.resolve(__dirname,'Blackline.html')).href);
  await p.addStyleTag({content:`
  @page{size:1260px 1000px;margin:0}
  *{-webkit-print-color-adjust:exact!important;print-color-adjust:exact!important}
  body{margin:0;background:#f3f3ef;color:#191918;font:18px/1.4 Arial,sans-serif}
  #root{max-width:none;padding:0}.sheet{position:relative;width:1260px;height:1000px;break-after:page;overflow:hidden;padding:42px 64px;background:#f3f3ef}
  .sheet:last-child{break-after:auto}
  .folio,.sheetTitle,.trio,.spread,.minihead{display:flex;justify-content:space-between;align-items:center}
  .folio{border-bottom:1px solid #babbba;padding-bottom:19px;font-size:14px}
  .folio .mark{width:164px;--brand:#6755ed}
  .folio .index{font-size:14px}
  .sheetTitle{margin:27px 0 25px;align-items:flex-end;gap:30px}
  .sheetTitle h1{font-size:52px;letter-spacing:-2.9px;font-weight:500;line-height:1}
  .sheetTitle p{width:404px;color:#545553;font-size:17px}
  .trio{align-items:flex-start;justify-content:space-evenly;gap:54px}
  .trio>div{width:315px}
  .minihead{font-size:21px;font-weight:600;letter-spacing:-.7px;margin:0 auto 18px;width:300px}
  .minihead span{font:13px Consolas,monospace;letter-spacing:.8px;color:#676761}
  .housing{margin:auto;border-radius:30px;box-shadow:0 0 0 1px #757572,0 0 0 2px #272727,0 12px 23px -13px #1114}
  .sheet .phone{pointer-events:none}
  .sheetFoot{position:absolute;bottom:25px;left:65px;right:65px;display:flex;justify-content:space-between;color:#60605c;font:14px Arial,sans-serif}
  .spread{align-items:center;gap:94px;padding:18px 65px 0}
  .spread .text{flex:1}
  .noteBlock{border-top:1px solid #b4b5b0;padding:22px 0}
  .noteBlock h3{font-size:27px;line-height:1.12;font-weight:550;letter-spacing:-.8px;margin:0 0 10px}
  .noteBlock p{font-size:20px;line-height:1.43;color:#484944}
  .tagline{font-size:36px;letter-spacing:-1.4px;line-height:1.14;margin:5px 0 32px}
  .sheetEnd{background:#161616;color:#fafafa}
  .sheetEnd .sheetTitle p,.sheetEnd .index,.sheetEnd .noteBlock p,.sheetEnd .sheetFoot{color:#c5c5bd}
  .sheetEnd .noteBlock,.sheetEnd .folio{border-color:#4c4c49}
  .sheetEnd .folio .mark{--brand:#a39dff}
  .closeout{display:grid;grid-template-columns:1fr 1fr;gap:72px;margin-top:65px}
  .closeout .tagline{font-size:34px}.closeout .noteBlock{padding:24px 0}.closeout b{font-weight:500;color:#bfb5ff}
  .closeout .noteBlock p{font-size:19px}
  `});
  const checks=await p.evaluate(()=>{
   const model=(i,steps=[])=>{const s=fresh(i);steps.forEach(step=>act(s,step));return s};
   const phone=(s,light=false,scale=.7)=>{
     device=0;theme=light?'light':'dark';
     return `<div class="housing" style="width:${418*scale}px;height:${975*scale}px"><div class="phone d${s.id} ${light?'light':'dark'}" style="width:418px;height:975px;transform:scale(${scale})">${page(s)}</div></div>`;
   };
   const block=(name,p)=>`<div class="noteBlock"><h3>${name}</h3><p>${p}</p></div>`;
   const trio=arr=>`<div class="trio">${arr.map(([title,tip,s,light])=>`<div><div class="minihead">${title}<span>${tip}</span></div>${phone(s,light)}</div>`).join('')}</div>`;
   const sheet=(num,title,side,body,caption)=>`<section class="sheet ${num===5?'sheetEnd':''}"><div class="folio">${logo()}<div class="index">SHWR &nbsp; / &nbsp; PRODUCT DESIGN &nbsp; / &nbsp; 28 DEC 2026</div></div>
   <div class="sheetTitle"><h1>${title}</h1><p>${side}</p></div>${body}<div class="sheetFoot"><span>${caption}</span><span>0${num} &nbsp; / &nbsp; 05</span></div></section>`;
   const film=['browser','viewer'];
   root.className='';
   root.innerHTML=
    sheet(1,'Three ways into Blackline','Which reading earns the first glance? Which action belongs closest to your thumb?',
     trio([['Precision','01 / READ',model(0)],['Essential','02 / FIND',model(1),true],['Instrument','03 / TOUCH',model(2)]]),
     'Xperia proportions · Fictional readings · Open Blackline.html to try each path')+
    sheet(2,'Our pick  /  Essential +','One place to check the phone. One tap to open the tool you came for.',
     `<div class="spread">${phone(model(3),false,.72)}<div class="text"><div class="tagline">Give the readings a job.<br>Keep the actions direct.</div>
     ${block('Two readings, one destination','Battery and free space both answer whether to start a large download. Tap anywhere in the pair to inspect the dashboard.')}
     ${block('Keep the switch familiar','The 4K row explains the profile. Quick Settings still owns the switch. The S23 preview shows a read-only mode.')}
     ${block('Restore the fast path','Keep Dual download on Home. Move project links into Settings. Keep Private browser anchored above the gesture area.')}
     ${block('What could change this pick?','If people mistake free space for storage used, simplify the second ring to a text value. If shortcuts get lost, restore the two named rows.')}</div></div>`,
     'Tradeoff · Opening an individual shortcut now takes two taps instead of one')+
    sheet(3,'A private session','Keep the host visible when it matters. Let the user leave without looking for a hidden gesture.',
     trio([['Start','01 / STRICT',model(3,['browser']),true],['Playback','02 / SEEK',model(3,film)],['File choice','03 / KEEP',model(3,[...film,'download']),true]]),
     'Layout simulation · No sites contacted, files saved or real media played')+
    sheet(4,'Design for mistakes','A blocked player, a denied permission and a faster reading are all easy to misinterpret.',
     trio([['Pause one site','01 / RESUME',model(3,[...film,'block','pauseSite','block'])],['Deny access','02 / RETRY',model(3,['util','shots','grant','deny']),true],['Compare results','03 / REPEAT',model(3,['net','test','test'])]]),
     'These are fictional states. The speed example is separate from the Xperia field measurements.')+
    sheet(5,'Three decisions for morning','Choose on the same theme, then repeat in the other theme. Try both hands on the actual phone.',
     `<div class="closeout"><div><div class="tagline">Choose a direction</div>
     ${block('01 &nbsp; Home','Try <b>Pick</b> against the plain Essential list. Which one tells you more before you tap anything?')}
     ${block('02 &nbsp; Address field','Start at the <b>bottom</b>. Try the top while the keyboard is visible. Keep the host and exit easy to recover.')}
     ${block('03 &nbsp; Shortcuts','Start with <b>one group</b>. If seeing the two individual states matters more, put both names back on Home.')}</div>
     <div><div class="tagline">What happens next</div>
     ${block('Prototype checks','Edge and WebKit exercised three sizes, four layouts and both themes. The frame checks do not establish native performance.')}
     ${block('First native test','Try Home in Preview. Check gesture insets and type size on S23. Check display recovery on Xperia at both resolutions.')}
     ${block('Keep the boundary clear','Keep the installed app and SHWR masters unchanged during review. Preserve the permission gates and the private browser exit contract.')}</div></div>`,
     'Blackline.html → Field notes · Research, full audit, limitations and rollout plan');
    return [...document.querySelectorAll('.sheet')].map(el=>Math.round(el.querySelector('.sheetFoot').getBoundingClientRect().top-el.children[2].getBoundingClientRect().bottom));
  });
  if(checks.some(x=>x<0))throw Error('PDF overlap '+checks);
  console.log('Footer clearance',checks);
  if(process.env.BOARD_PROOF)await p.screenshot({path:process.env.BOARD_PROOF,fullPage:true});
  await p.pdf({path:path.resolve(__dirname,'Blackline.pdf'),printBackground:true,preferCSSPageSize:true});
 }finally{await b.close()}
})().catch(e=>{console.error(e.message);process.exitCode=1});
