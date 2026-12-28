// Exercise the built plugin in a minimal scene graph. This does not render Figma layouts.
import assert from 'node:assert/strict'
import { readFileSync } from 'node:fs'
import { runInNewContext } from 'node:vm'

const read = file => readFileSync('../../out/Blackline-Figma/' + file,'utf8')
const manifest = JSON.parse(read('manifest.json'))
assert.deepEqual(manifest.networkAccess.allowedDomains,['none'])
const code = read(manifest.main)
let seq = 0
class Node {
  constructor(type) {
    this.type = type
    this.id = String(++seq)
    this.children = []
    this.removed = false
  }
  appendChild(n) {
    if (n.parent) n.parent.children.splice(n.parent.children.indexOf(n),1)
    n.parent = this
    this.children.push(n)
  }
  remove() {
    this.removed = true
    this.parent.children.splice(this.parent.children.indexOf(this),1)
    for (const child of [...this.children]) child.remove()
  }
  resize(w,h) { this.width = w; this.height = h }
  setBoundVariable(field,v) { assert.equal(v.type,'FLOAT'); this[field] = v.value }
  async setTextStyleIdAsync(id) { assert.ok(id); this.textStyleId = id }
  all() { return [this,...this.children.flatMap(n => n.all())] }
  findOne(test) { return this.all().find(test) }
  findAllWithCriteria({types}) { return this.all().filter(n => types.includes(n.type)) }
  createInstance() {
    const clone = n => {
      const copy = new Node(n.type)
      for (const k of ['name','characters','textStyleId','fills']) copy[k] = n[k]
      for (const child of n.children) copy.appendChild(clone(child))
      return copy
    }
    const copy = clone(this)
    copy.type = 'INSTANCE'
    copy.master = this
    return copy
  }
}
function fixture(fail = false) {
  const page = new Node('PAGE')
  const vars = [], styles = [], data = {}
  const add = type => {
    const n = new Node(type)
    page.appendChild(n)
    return n
  }
  const api = {
    currentPage:page, root:{children:[page],getPluginData:k=>data[k],setPluginData:(k,v)=>data[k]=v},
    getNodeByIdAsync:async id=>page.findOne(n=>n.id===id),
    setCurrentPageAsync:async p=>assert.equal(p,page),
    viewport:{scrollAndZoomIntoView:([n])=>assert.ok(page.children.includes(n))},
    listAvailableFontsAsync:async ()=>['Regular','Medium','Bold'].map(style=>({fontName:{family:'Inter',style}})),
    loadFontAsync:async ({family})=>assert.equal(family,'Inter'),
    createFrame:()=>add('FRAME'), createText:()=>add('TEXT'), createComponent:()=>add('COMPONENT'),
    createEllipse:()=>add('ELLIPSE'), createRectangle:()=>add('RECTANGLE'),
    createNodeFromSvg(svg) {
      if (fail) throw Error('simulated failure')
      assert.match(svg,/<path d="M/)
      const n = add('FRAME')
      n.resize(Number(svg.match(/width="(\d+)"/)[1]),Number(svg.match(/height="(\d+)"/)[1]))
      n.appendChild(new Node('VECTOR'))
      return n
    },
    combineAsVariants(nodes,parent) {
      const n = new Node('COMPONENT_SET')
      parent.appendChild(n)
      nodes.forEach(item=>n.appendChild(item))
      return n
    },
    createTextStyle() {
      const s = {id:String(++seq),remove:()=>styles.splice(styles.indexOf(s),1)}
      styles.push(s)
      return s
    },
    variables:{
      createVariableCollection:()=>({defaultModeId:'oled',renameMode(){},remove:()=>vars.length=0}),
      createVariable(name,collection,type) {
        const v = {name,type,setValueForMode:(mode,value)=>v.value=value}
        vars.push(v)
        return v
      },
      setBoundVariableForPaint(p,field,v) { assert.equal(v.type,'COLOR'); return {...p,variable:v.name} },
      createVariableAlias:v=>({type:'VARIABLE_ALIAS',id:v.name})
    }
  }
  return {page,vars,styles,root:api.root,run:async ()=>{
    let result
    api.closePlugin = msg=>result=msg
    await runInNewContext(code,{figma:api})
    return result
  }}
}

const f = fixture()
assert.match(await f.run(),/ready/)
assert.equal(f.page.children.length,8)
assert.equal(f.page.children.filter(n=>n.width===418).length,5)
const nodes = f.page.all()
const sets = nodes.filter(n=>n.type==='COMPONENT_SET')
assert.deepEqual(sets.map(n=>[n.name,n.children.length]),[
  ['Display profile',6],['Feature status',5],['Tool row',4],['Shot Drop switch',2]])
assert.equal(f.vars.length,30)
assert.equal(f.styles.length,10)
assert.ok(nodes.filter(n=>n.type==='TEXT').every(t=>t.textStyleId))
const home = f.page.children[3]
assert.equal(home.all().filter(n=>n.name==='Status=Off').length,2)
assert.ok(home.findOne(n=>n.name==='Profile=4K display'))
assert.ok(f.page.children[7].findOne(n=>n.name==='Thumbnails=Off'))
home.name = 'Edited by designer'
assert.match(await f.run(),/preserved/)
assert.equal(home.name,'Edited by designer')
assert.deepEqual([f.page.all().length,f.vars.length,f.styles.length],[nodes.length,30,10])
const busy = fixture()
busy.page.appendChild(new Node('FRAME'))
assert.match(await busy.run(),/empty Figma Design file/)
assert.deepEqual([busy.page.children.length,busy.vars.length,busy.styles.length],[1,0,0])
const shared = fixture()
shared.root.children.push(new Node('PAGE'))
assert.match(await shared.run(),/Keep SHWR unchanged/)
assert.deepEqual([shared.page.children.length,shared.vars.length,shared.styles.length],[0,0,0])
const broken = fixture(true)
assert.match(await broken.run(),/simulated failure/)
assert.deepEqual([broken.page.children.length,broken.vars.length,broken.styles.length],[0,0,0])
console.log('Scene graph passed. 5 screens, 4 variant sets, 30 variables and 10 text styles. Rerun, occupied page, fallback font and cleanup passed.')
