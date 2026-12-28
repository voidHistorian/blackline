// SPDX-License-Identifier: GPL-3.0-only
// Optional design tests. Put playwright-core on NODE_PATH and select the browser with CHANNEL.
const {chromium,webkit} = require('playwright-core');
const {pathToFileURL} = require('node:url');
const path = require('node:path');
const assert = require('node:assert/strict');
(async()=>{
 const channel=process.env.CHANNEL||'msedge';
 const browser=channel==='webkit'?await webkit.launch():await chromium.launch({channel,headless:true});
 const errors=[],requests=[];
 try{
 const p=await browser.newPage({viewport:{width:1280,height:960},reducedMotion:'reduce'});
 p.on('pageerror',e=>errors.push(e.message));
 p.on('request',r=>{if(/^https?:/.test(r.url()))requests.push(r.url())});
 await p.goto(pathToFileURL(path.resolve(__dirname,'Blackline.html')).href);
 await p.locator('[data-ui="concept3"]').click({timeout:4000});
 await p.locator('[data-act=browser]').click();
 await p.locator('[data-act=viewer]').click();
 await p.locator('[data-act=forward]').click();
 assert.equal(await p.locator('.time').textContent(),'0:52');
 await p.locator('[data-act=fullscreen]').click();
 await p.locator('[data-act=rotate]').click();
 assert.equal(await p.locator('.phone.wide').count(),1);
 await p.locator('[data-act=end]').click();
 await p.selectOption('[data-setting=task]','grant');
 await p.locator('[data-act=grant]').click();
 await p.locator('[data-act=deny]').click();
 assert(await p.locator('[data-act=enable]').isDisabled());
 const report=await p.evaluate(()=>{
   const issues=new Set(),metrics=[],check=(cond,label)=>{if(!cond)issues.add(label)};
   let count=0, homeCount=0;
   for(device=0;device<3;device++)for(theme of ['light','dark'])for(selected=0;selected<=3;selected++){
    const s=fresh(selected);
    models[selected]=s;mode='try';task='free';render();
    const name=device+' / '+selected+' / '+theme;
    const el=document.querySelector('.phone');
    const inspect=()=>{
      count++;
      for(const node of el.querySelectorAll('button,input,.scroll,.row,.head,.card,.player,.address,.grow,.value,.pair,.pads,.art,.introIcon')){
        const k=name+' '+s.page+' '+(node.dataset.act||node.className);
        if(node.matches('button,input'))check(node.offsetWidth>=48&&node.offsetHeight>=48,k+' target '+node.offsetWidth+' × '+node.offsetHeight);
        check(node.scrollWidth<=node.clientWidth+2,k+' overflow '+(node.scrollWidth-node.clientWidth));
      }
      if(s.page==='home'){
        homeCount++;
        const scroll=el.querySelector('.scroll');
        if(theme==='dark'&&!metrics.some(m=>m.device===device&&m.selected===selected))metrics.push({device,selected,browserY:el.querySelector('[data-act=browser]').offsetTop+29,scroll:scroll.scrollHeight-scroll.clientHeight});
        check(scroll.scrollHeight<=scroll.clientHeight+1,name+' home scroll');
      }
    };
    const hit=a=>{
      const b=el.querySelector('[data-act="'+a+'"]');
      if(!b||b.disabled)throw Error(name+' '+s.page+' missing '+a);
      b.click();inspect();
    };
    const go=(...args)=>args.forEach(hit);
    inspect();
    go('browser','entry','openpage','block','level2','pauseSite');
    check(s.paused&&s.level===2,name+' exception');
    go('bar','bar','forward','rewind','mute','cc','rate','download','temp','preview','fullscreen','rotate','rotate','fullscreen','end');
    check(!s.file&&!s.paused&&s.level===2&&s.page==='home',name+' cleanup');
    go('browser','viewer','download','save','back','save','publish','back','end');
    check(s.saved&&s.page==='home',name+' save');
    go('display');if(device===0)go('guide','back','recovery','back');
    go('back','dash','refresh','back','sound','connect','audiohelp','back','back','net','test','test','offline');
    check(el.querySelector('[data-act=test]').disabled&&s.test===0,name+' offline');
    go('offline','dual','transfer','route1','transfer','back','back');
    if(device===0){
      go('util','light','togglelight','back','shots','grant','deny','grant','allow','overlay','allow');
      check(!s.enabled&&s.overlay&&s.media,name+' independent grants');
      go('enable','grant','deny');
      check(!s.enabled&&!s.media&&s.overlay,name+' revoked');
      go('back','back');
    }else check(!el.querySelector('[data-act=util]'),name+' device guard');
    go('settings','reset');
   }
   device=0;selected=1;render();
   return {count,homeCount,metrics,issues:[...issues]};
 });
 const over=[];
 for(const width of [320,360,390,411,670,671,728,960,1280,1512]){
    await p.setViewportSize({width,height:860});
    for(const tab of ['try','compare','report']){
      await p.evaluate(tab=>{mode=tab;render()},tab);
      const diff=await p.evaluate(()=>document.documentElement.scrollWidth-innerWidth);
      if(diff>1)over.push({width,tab,diff});
    }
 }
 console.log(JSON.stringify({channel,...report,over,errors,requests}));
 assert.deepEqual(report.issues,[]);assert.deepEqual(over,[]);assert.deepEqual(errors,[]);assert.deepEqual(requests,[]);
 }finally{await browser.close()}
})().catch(e=>{console.error(e.message.slice(0,700));process.exitCode=1});
