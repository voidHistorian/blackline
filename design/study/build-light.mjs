// SPDX-License-Identifier: GPL-3.0-only
// Run node build.mjs first to refresh the study's Android vector exports.
import {readFileSync,writeFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
process.chdir(fileURLToPath(new URL('.',import.meta.url)));
const read=file=>readFileSync(file,'utf8').replaceAll('\r\n','\n');
const {icons,wordmark}=JSON.parse(read('Blackline.html').match(/const assets=(.+);\n/)[1]);
const style=read('studio.css')+'\n'+read('light.css');
const script='const assets='+JSON.stringify({icons,wordmark})+';\n'+read('screens.js')+'\n'+read('light.js');
writeFileSync('Light.html','<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><meta name="color-scheme" content="light"><title>Blackline · Light</title><style>'+style+'</style></head><body><div id="lightStudy"></div><script>'+script+'</script></body></html>');
