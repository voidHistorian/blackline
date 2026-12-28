// SPDX-License-Identifier: GPL-3.0-only
import { readFileSync } from 'node:fs';
import { runInNewContext } from 'node:vm';
import assert from 'node:assert/strict';

const code = readFileSync('app/src/main/res/raw/player.js','utf8');
const items = [];
const document = {querySelectorAll:() => items};
const control = runInNewContext('(' + code + ')', {document});
assert.equal(control('state'),null);
const movie = {currentTime:0, duration:120, paused:true, muted:false, loop:false, playbackRate:1,
    readyState:4, clientWidth:540, clientHeight:240, textTracks:[], style:{}, tagName:'VIDEO',
    play(){ this.paused=false; return Promise.resolve(); }, pause(){ this.paused=true; }};
const audio = {...movie,tagName:'AUDIO', paused:false,clientWidth:0,clientHeight:0,duration:Infinity};
items.push(movie,audio);
assert.equal(control('seek',500)[1],0);
assert.equal(audio.currentTime,0);
assert.equal(control('play')[2],true);
assert.equal(control('play')[8],true);
assert.equal(control('seek',500)[0],60);
assert.equal(control('skip',-10)[0],50);
assert.equal(control('skip',100)[0],120);
assert.equal(control('skip',-200)[0],0);
assert.equal(control('rate',1.75)[4],1.75);
assert.equal(control('loop')[5],true);
assert.equal(control('mute')[3],true);
assert.equal(control('fit')[9],true);
assert.equal(control('fit')[9],false);
movie.textTracks = [{kind:'metadata',mode:'hidden'},{kind:'captions'},{kind:'subtitles'}];
assert.equal(control('state')[6],2);
assert.equal(control('captions')[7],1);
assert.equal(control('captions')[7],2);
assert.equal(control('captions')[7],0);
assert.equal(movie.textTracks[0].mode,'hidden');
control('controls');
assert.equal(movie.controls,true);
// Fullscreen must never seek an unrelated player when the site embeds a different frame.
document.fullscreenElement = {tagName:'IFRAME',querySelectorAll:() => []};
assert.equal(control('skip',10),null);
assert.equal(movie.currentTime,0);
movie.videoWidth=1920;
movie.videoHeight=1080;
document.fullscreenElement = movie;
assert.deepEqual(Array.from(control('state').slice(10)),[1920,1080]);
document.fullscreenElement = {tagName:'DIV',querySelectorAll:() => [movie]};
assert.equal(control('skip',10)[0],10);
console.log('Page media selection, live stream, seeking, speed, captions and display checks passed');
