// SPDX-License-Identifier: GPL-3.0-only
import assert from 'node:assert/strict';
import {readFileSync, readdirSync} from 'node:fs';
import {join} from 'node:path';

// Regression guard for common direct logging calls. This cannot inspect Android or WebView internals.
const root = 'app/src/main';
for (const name of readdirSync(root,{recursive:true})) {
    if (!/\.(java|kt|js)$/.test(name)) continue;
    const code = readFileSync(join(root,name),'utf8');
    assert.doesNotMatch(code,/\b(?:Log|Timber|console)\s*\.|\bSystem\s*\.\s*(?:out|err)\b|\bprintStackTrace\s*\(/,
        'Explicit log in ' + name);
    if (name.endsWith('Cinema.java') || name.endsWith('SessionPlayer.java')) {
        assert.doesNotMatch(code,/AudioManager|adjustStreamVolume|setStreamVolume|setVolume\s*\(|Settings\.System/);
    }
    if (name.endsWith('PrivateKeys.java')) {
        assert.doesNotMatch(code,/ClipboardManager|SharedPreferences|java\.net\.|openFileOutput/);
        assert.match(code,/return local \? null : super\.onCreateInputConnection/);
    }
    if (name.endsWith('PrivateBrowser.java')) {
        assert.match(code,/if \(!userGesture \|\| from != web/);
        assert.match(code,/setJavaScriptCanOpenWindowsAutomatically\(false\)/);
        assert.deepEqual(code.match(/\.putString\([^\n]*?\)\.commit\(\)/g),
            ['.putString("blocking",choice.name()).commit()']);
        assert.match(code,/setWebContentsDebuggingEnabled\(false\)/);
        assert.match(code,/onConsoleMessage\(ConsoleMessage ignored\) \{ return true; \}/);
    }
}
console.log('Direct logging and browser preference checks passed');
