// SPDX-License-Identifier: GPL-3.0-only
// Local read-only summary. Never list devices, save output, or print ADB diagnostics.
import {execFileSync} from 'node:child_process';
import {pathToFileURL} from 'node:url';
import {resolve} from 'node:path';

export function report(read) {
    const field = key => {
        const value = read('getprop '+key).trim();
        return /^[a-zA-Z0-9][a-zA-Z0-9. ()+_/-]{0,78}$/.test(value) ? value : 'Unknown';
    };
    const size = read('wm size'), dpi = read('wm density');
    const modes = (raw,pattern) => [...raw.matchAll(pattern)].map(m=>m[1]+' '+m[2]).join(', ') || 'Unknown';
    const pkg = read('dumpsys package dev.xperia.displayswitch | grep -m 1 versionName= || true');
    const version = pkg.match(/^\s*versionName=([0-9]+\.[0-9]+\.[0-9]+(?:-dev)?)\s*$/)?.[1] || 'Unknown';
    return [
        '## Local baseline', '',
        '- Device — '+field('ro.product.manufacturer')+' '+field('ro.product.model'),
        '- Android — '+field('ro.build.version.release')+' (API '+field('ro.build.version.sdk')+')',
        '- Build — '+field('ro.build.display.id'),
        '- Blackline — '+version,
        '- Display size — '+modes(size,/^(Physical|Override) size:\s*(\d{2,5}x\d{2,5})\s*$/gm),
        '- Density — '+modes(dpi,/^(Physical|Override) density:\s*(\d{2,4})\s*$/gm),
        '', 'WindowManager readings alone do not confirm panel output or video resolution.'
    ].join('\n');
}

if (process.argv[1] && pathToFileURL(resolve(process.argv[1])).href===import.meta.url) {
    const serial=process.env.ANDROID_SERIAL;
    if (!serial || serial.startsWith('-') || /[\s\x00-\x1f]/.test(serial)) {
        console.error('Set ANDROID_SERIAL locally to the intended authorized phone. No queries sent.');
        process.exitCode=1;
    } else {
        try {
            const read=command=>execFileSync('adb',['-s',serial,'shell',command],{
                encoding:'utf8',timeout:10000,stdio:['ignore','pipe','pipe']
            });
            process.stdout.write(report(read)+'\n');
        } catch {
            console.error('Could not read the selected Android device. Check authorization and USB connection.');
            process.exitCode=1;
        }
    }
}
