// SPDX-License-Identifier: GPL-3.0-only
// Offline build. Requires a JDK, Node.js and the Android SDK.
import { execFileSync } from 'node:child_process';
import { createHash } from 'node:crypto';
import { mkdirSync, readFileSync, readdirSync, mkdtempSync, copyFileSync, writeFileSync } from 'node:fs';
import { join, resolve } from 'node:path';
import { fileURLToPath } from 'node:url';
process.chdir(fileURLToPath(new URL('..',import.meta.url)));
const env = process.env;
const run = (bin, ...args) => execFileSync(bin,args,{stdio:'inherit'});
const jdk = name => env.JAVA_HOME ? join(env.JAVA_HOME,'bin',name) : name;
const src = resolve('app/src/main');
const pkg = 'dev/xperia/displayswitch';
mkdirSync('build',{recursive:true});
const build = mkdtempSync(resolve('build/run-'));
for (const sub of ['test','classes','gen','dex','assets']) mkdirSync(join(build,sub));
run(jdk('javac'),'-encoding','UTF-8','--release','8','-d',join(build,'test'),
    join(src,'java',pkg,'Profile.java'),'tests/ProfileTest.java');
run(jdk('java'),'-cp',join(build,'test'),'dev.xperia.displayswitch.ProfileTest');
if (process.argv.includes('--test')) process.exit(0);
if (!env.ANDROID_HOME) throw Error('Set ANDROID_HOME to your Android SDK');
const tools = join(env.ANDROID_HOME,'build-tools','36.0.0');
const sdk = join(env.ANDROID_HOME,'platforms','android-36','android.jar');
const exe = name => join(tools,name+(process.platform==='win32'?'.exe':''));
const res = join(build,'res.zip'), raw = join(build,'raw.apk');
copyFileSync('LICENSE',join(build,'assets','GPL-3.0.txt'));
run(exe('aapt2'),'compile','--dir',join(src,'res'),'-o',res);
run(exe('aapt2'),'link','-I',sdk,'--manifest',join(src,'AndroidManifest.xml'),
    '-A',join(build,'assets'),'--java',join(build,'gen'),'-o',raw,res);
const files = path => readdirSync(path).filter(f=>f.endsWith('.java')).map(f=>join(path,f));
run(jdk('javac'),'-encoding','UTF-8','--release','8','-Xlint:-options','-classpath',sdk,
    '-d',join(build,'classes'),...files(join(src,'java',pkg)),...files(join(build,'gen',pkg)));
const jar = join(build,'app.jar');
run(jdk('jar'),'cf',jar,'-C',join(build,'classes'),'.');
run(jdk('java'),'-cp',join(tools,'lib','d8.jar'),'com.android.tools.r8.D8',
    '--release','--min-api','30','--lib',sdk,'--output',join(build,'dex'),jar);
run(jdk('jar'),'uf',raw,'-C',join(build,'dex'),'classes.dex');
const aligned = join(build,'aligned.apk');
run(exe('zipalign'),'4',raw,aligned);
const permissions = execFileSync(exe('aapt'),['dump','permissions',aligned],{encoding:'utf8'})
    .split(/\r?\n/).filter(line=>line.includes('uses-permission'));
if (permissions.length!==1 || permissions[0].trim()!=="uses-permission: name='android.permission.WRITE_SECURE_SETTINGS'")
    throw Error('Unexpected permissions');
mkdirSync('out',{recursive:true});
if (process.argv.includes('--unsigned')) {
    copyFileSync(aligned,'out/av-xperia-unsigned.apk');
    console.log('Built out/av-xperia-unsigned.apk');
} else {
    const key = join(build,'test.p12');
    run(jdk('keytool'),'-genkeypair','-keystore',key,'-storepass','android','-alias','test',
        '-storetype','PKCS12','-keyalg','RSA','-keysize','2048','-validity','365','-dname','CN=Local Test Only');
    const sign = (...args) => run(jdk('java'),'-jar',join(tools,'lib','apksigner.jar'),...args);
    const name = 'av-xperia-test.apk';
    const out = join('out',name);
    sign('sign','--ks',key,'--ks-pass','pass:android','--v4-signing-enabled','false','--out',out,aligned);
    sign('verify','--verbose',out);
    run(exe('zipalign'),'-c','4',out);
    writeFileSync(out+'.sha256',createHash('sha256').update(readFileSync(out)).digest('hex')+'  '+name+'\n');
    console.log('Built '+out+' with a disposable test key.');
}
