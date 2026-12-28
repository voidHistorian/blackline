import { readFileSync, mkdirSync, copyFileSync, writeFileSync } from 'node:fs'
import { execFileSync } from 'node:child_process'
import { fileURLToPath } from 'node:url'
import { createRequire } from 'node:module'
import { join } from 'node:path'

process.chdir(fileURLToPath(new URL('.', import.meta.url)))
const out = '../../out/Blackline-Figma'
const read = path => readFileSync(path, 'utf8')
const drawable = name => read('../../app/src/main/res/drawable/' + name + '.xml')
const wordmark = read('../../docs/wordmark.svg')
const art = {
  wordmark: '<svg xmlns="http://www.w3.org/2000/svg" width="236" height="24" viewBox="0 0 236 24">' +
    wordmark.match(/<defs>[^]*?<\/defs>/)[0] +
    wordmark.match(/<g [^]*?<\/g>/)[0].replace(' transform="translate(20 20)"', '') + '</svg>'
}
// Only the simple paths used by these assets are supported.
for (const name of ['dashboard', 'sound', 'shutter', 'shot', 'chevron', 'mark']) {
  const xml = drawable(name === 'mark' ? 'blackline_mark' : 'ic_' + name)
  const size = xml.match(/android:viewportWidth="(\d+)"/)[1]
  const paths = [...xml.matchAll(/<path ([^]*?)\/>/g)].map(([, path]) => {
    const attr = key => path.match(new RegExp('android:' + key + '="([^"]+)"'))?.[1]
    const fill = attr('fillColor') ?? 'none'
    const stroke = attr('strokeColor') ?? 'none'
    if (!attr('pathData') || (stroke === 'none' && fill === 'none')) throw Error(name)
    return '<path d="' + attr('pathData') + '" fill="' + fill + '" stroke="' + stroke +
      '" stroke-width="' + (attr('strokeWidth') ?? 0) + '" stroke-linecap="round" stroke-linejoin="round"/>'
  })
  if (!paths.length) throw Error('Missing artwork for ' + name)
  art[name] = '<svg xmlns="http://www.w3.org/2000/svg" width="' + size + '" height="' +
    size + '" viewBox="0 0 ' + size + ' ' + size + '">' + paths.join('') + '</svg>'
}
const require = createRequire(import.meta.url)
mkdirSync(out, { recursive: true })
const target = join(out, 'code.js')
execFileSync(process.execPath, [require.resolve('typescript/bin/tsc'), 'plugin.ts',
  '--target', 'es2017', '--lib', 'es2017', '--types', '@figma/plugin-typings',
  '--strict', '--noEmitOnError', '--outFile', target], { stdio: 'inherit' })
writeFileSync(target, 'const art = ' + JSON.stringify(art) + '\n' + read(target))
for (const file of ['manifest.json', 'README.md']) copyFileSync(file, join(out, file))
