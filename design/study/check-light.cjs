// SPDX-License-Identifier: GPL-3.0-only
// Same optional Playwright dependency as check.cjs.
const {chromium,webkit}=require('playwright-core');
const {pathToFileURL}=require('node:url');
const path=require('node:path');
const assert=require('node:assert/strict');
(async()=>{
 for(const engine of ['msedge','webkit']){
  const browser=await (engine==='msedge'?chromium.launch({channel:engine}):webkit.launch());
  try{
   const p=await browser.newPage({reducedMotion:'reduce'});
   const errors=[];
   p.on('pageerror',e=>errors.push(e.message));
   p.on('request',r=>{if(!r.url().startsWith('file:'))errors.push(r.url())});
   await p.goto(pathToFileURL(path.resolve(__dirname,'Light.html')).href);
   const click=async(a,attr='act')=>p.locator('[data-'+attr+'="'+a+'"]').first().click({timeout:2500});
   const fit=()=>p.evaluate(()=>document.documentElement.scrollWidth<=innerWidth&&[...document.querySelectorAll('.scroll,.phone,.film,.keySample')].every(el=>el.scrollWidth<=el.clientWidth+1));
   for(const width of [320,390,728,1250]){
    await p.setViewportSize({width,height:950});
    for(const section of ['dash','display','entry','browser','cinema','home']){
     await click(section,'go');
     assert(await fit(),engine+' '+width+' '+section);
    }
    await click('dash');assert(await p.locator('.dial').isVisible());await click('back');
    await click('display');assert(await p.locator('.gridCompare').isVisible());await click('back');
    await click('browser');await click('entry');await click('keys');
    assert(await p.locator('.keySample').isVisible());await click('back');
    await click('viewer');await click('fullscreen');
    await click('max');await click('fill');
    assert(await p.locator('.glass.filled.boost').isVisible());
    assert(await p.evaluate(()=>{
     const box=document.querySelector('.glass').getBoundingClientRect();
     const sub=document.querySelector('.words').getBoundingClientRect();
     const img=document.querySelector('.frame16').getBoundingClientRect();
     return sub.bottom<box.bottom&&sub.left>=box.left&&sub.right<=box.right&&Math.abs(img.width-box.width)<1&&img.height>box.height;
    }));
    await click('fit');assert(await p.evaluate(()=>document.querySelector('.frame16').clientWidth<document.querySelector('.glass').clientWidth));
    await click('back');await click('fullscreen');
    assert.equal(await p.locator('.boost,.filled').count(),0);
    await click('back');await click('back');await click('entry');assert.equal(await p.locator('.keySample').count(),1);
    await click('end');await click('browser');await click('entry');assert.equal(await p.locator('.keySample').count(),0);
   }
   if(engine==='msedge'){
    await click('cinema','go');
    const cdp=await p.context().newCDPSession(p);
    await cdp.send('Emulation.setTouchEmulationEnabled',{enabled:true,maxTouchPoints:2});
    const box=await p.locator('.glass').boundingBox();
    const dispatch=(type,dx)=>cdp.send('Input.dispatchTouchEvent',{type,touchPoints:dx?[-1,1].map((sign,id)=>({x:box.x+box.width/2+sign*dx,y:box.y+box.height/2,id})):[]});
    for(const [a,b] of [[42,115],[115,42]]){
     await dispatch('touchStart',a);await dispatch('touchMove',b);await dispatch('touchEnd',0);
     await p.waitForFunction(expected=>document.querySelector('.glass').classList.contains('filled')===expected,b>a,{timeout:1800});
    }
   }
   assert.deepEqual(errors,[]);
   console.log(engine+' passed · four widths, six screens, tab return, crop, captions, Max reset, keyboard reset'+(engine==='msedge'?', two-finger pinch':''));
  }finally{await browser.close()}
 }
})().catch(e=>{console.error(e);process.exitCode=1});
