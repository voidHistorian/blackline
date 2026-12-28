// SPDX-License-Identifier: GPL-3.0-only
import {readFileSync as read,writeFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
process.chdir(fileURLToPath(new URL('.',import.meta.url)));
const get = path => read(path,'utf8').replaceAll('\r\n','\n');
const drawable = name => get('../../app/src/main/res/drawable/'+name+'.xml');
const paths = name => [...drawable(name).matchAll(/android:pathData="([^"]+)"/g)].map(m=>m[1].replace(/\s+/g,' '));
const icons = {};
for(const id of 'dashboard dual mobile network next refresh shot shutter sound wifi close'.split(' '))icons[id]=paths('ic_'+id).at(-1);
for(const id of 'mask folder shield play download back reload'.split(' '))icons[id]=paths('browser_'+id).at(-1);
icons.wifi=paths('ic_wifi')[0]+' M12 18.5v.6';
const escape = s => s.replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;');
const inline = s => escape(s).replace(/\*\*(.+?)\*\*/g,'<strong>$1</strong>').replace(/`(.+?)`/g,'<code>$1</code>').replace(/\[([^\]]+)\]\((https:\/\/[^)]+)\)/g,'<a href="$2" target="_blank" rel="noreferrer">$1 ↗</a>');
let toc='',part=0;
const notes=get('Review.md').split('\n').map(line=>{
 if(line.startsWith('## ')){
    const key='chapter'+(++part);
    toc+='<a href="#'+key+'">'+line.slice(3)+'</a>';
    return '<h2 id="'+key+'">'+line.slice(3)+'</h2>';
 }
 if(line.startsWith('# '))return '<h1>'+line.slice(2)+'</h1>';
 if(line.startsWith('### '))return '<h3>'+inline(line.slice(4))+'</h3>';
 if(line.startsWith('- '))return '<p class="bullet">'+inline(line.slice(2))+'</p>';
 if(line.startsWith('> '))return '<blockquote>'+inline(line.slice(2))+'</blockquote>';
 return line?'<p>'+inline(line)+'</p>':'';
}).join('\n');
const data={icons,wordmark:paths('wordmark'),toc,notes};
const html='<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width, initial-scale=1"><meta name="color-scheme" content="light"><title>Blackline · Design review</title><style>'+get('studio.css')+'</style></head><body><div id="root"></div><script>const assets='+JSON.stringify(data).replaceAll('<','\\u003c')+';\n'+get('screens.js')+'\n'+get('studio.js')+'</script></body></html>';
writeFileSync('Blackline.html',html);
console.log('Built Blackline.html · '+Math.round(Buffer.byteLength(html)/1024)+' KiB');
