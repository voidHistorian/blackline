// SPDX-License-Identifier: GPL-3.0-only
// Run from the checkout root. Inputs are pinned, unmodified upstream files in build/.
import { readFileSync, writeFileSync } from 'node:fs';
import { createHash } from 'node:crypto';

const revision = 'e3ecf06ea1f0fb55d552796dcfc1ac38c73a4bef';
const inputs = [
    ['multi',    '27042f0caf419c3525f83b8ee09a0212a52a348acaf19308199d3e60f8a1efb3'],
    ['pro',      '07255689fe03eac5b5207976b7133d525dd8729069bf5193e8ded1f7fa65eefb'],
    ['ultimate', '9fe4686b82980d3670ac7a77475aa20280a03ed5a57f78d75e8638710d13e199']
];
const masks = new Map();
const header = [
    '# HaGeZi Multi domain lists, combined and sorted for Blackline on 2026-12-28.',
    '# https://github.com/hagezi/dns-blocklists/tree/' + revision + '/wildcard',
    '# License: https://github.com/hagezi/dns-blocklists/blob/main/LICENSE (GPL v3)',
    '# First digit is a membership mask: 1 Normal, 2 Pro, 4 Ultimate.'
];
for (const [index,[name,expected]] of inputs.entries()) {
    const bytes = readFileSync('build/bl-' + name + '.txt');
    if (createHash('sha256').update(bytes).digest('hex') !== expected) throw Error('Check ' + name);
    const text = bytes.toString('utf8');
    const domains = text.split(/\r?\n/).filter(line => line && !line.startsWith('#'));
    if (domains.length !== Number(text.match(/^# Number of entries: (\d+)/m)[1])) throw Error(name);
    header.push('# ' + name + '-onlydomains.txt ' + text.match(/^# Version: ([\d.]+)/m)[1] + ' (' + domains.length + ')');
    for (const domain of domains) {
        if (!/^[-._a-z0-9]+$/.test(domain)) throw Error('Invalid domain');
        masks.set(domain,(masks.get(domain) || 0) | (1 << index));
    }
}
const rows = [...masks.keys()].sort().map(domain => masks.get(domain) + domain);
writeFileSync('app/src/main/res/raw/ad_domains.txt',header.concat(rows,'').join('\n'));
console.log('Packed ' + rows.length + ' rules');
