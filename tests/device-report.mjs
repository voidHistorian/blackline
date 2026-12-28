// SPDX-License-Identifier: GPL-3.0-only
import assert from 'node:assert/strict';
import {report} from '../tools/device-report.mjs';

const answers = new Map([
    ['getprop ro.product.manufacturer','Example'],
    ['getprop ro.product.model','Test model'],
    ['getprop ro.build.version.release','15'],
    ['getprop ro.build.version.sdk','35'],
    ['getprop ro.build.display.id','Public.build-1'],
    ['wm size','Physical size: 1080x2340\nOverride size: 720x1560\nPRIVATE-NOISE'],
    ['wm density','Physical density: 420\nPRIVATE-NOISE'],
    ['dumpsys package dev.xperia.displayswitch | grep -m 1 versionName= || true','  versionName=1.8.0-dev']
]);
const result=report(key=>{
    assert(answers.has(key));
    return answers.get(key);
});
assert.match(result,/Physical 1080x2340, Override 720x1560/);
assert.match(result,/Physical 420/);
assert.match(result,/1\.8\.0-dev/);
assert.doesNotMatch(result,/PRIVATE-NOISE/);
assert.doesNotMatch(report(()=>'<invalid>\nPRIVATE-NOISE'),/PRIVATE-NOISE/);
console.log('Read-only device report checks passed');
