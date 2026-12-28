// The build embeds the same vector paths used in Android and the repository.
declare const art: Record<string, string>
const key = 'blacklineStarter'
const palette = {
  'Surface/Canvas':'000000', 'Surface/Panel':'121216', 'Surface/Divider':'29282F',
  'Surface/Track':'302D38', 'Surface/Action':'271E3B',
  'Content/Primary':'EDF0F6', 'Content/Secondary':'AFB1BD', 'Content/Quiet':'9897A4',
  'Accent/Link':'BE9FFF', 'Accent/Icon':'B695FF', 'Accent/Active':'AC80FF',
  'Accent/Wordmark':'A57AFF', 'Accent/Low battery':'FFC98D',
  'Profile/Start':'271944', 'Profile/End':'14121D', 'Profile/Border':'443063'
}
type Tone = keyof typeof palette
const ink = 'Content/Primary', muted = 'Content/Secondary', violet = 'Accent/Link'
const canvas = 'Surface/Canvas', panel = 'Surface/Panel'
const ramp = {
  'Screen':[30,38,'Bold',0], 'Profile':[26,34,'Bold',0], 'Heading':[19,26,'Bold',0],
  'Row':[17,24,'Medium',0], 'Body':[16,23,'Regular',0], 'Action':[16,22,'Medium',0],
  'Detail':[14,20,'Regular',0], 'State':[13,18,'Medium',0],
  'Section':[12,16,'Medium',12], 'Signature':[11,16,'Regular',15]
} as const
type Role = keyof typeof ramp
type Box = FrameNode | ComponentNode
const vars: Record<string, Variable> = {}
const styles: Record<string, TextStyle> = {}
const masters: Record<string, ComponentNode> = {}
const created: SceneNode[] = []
let collection: VariableCollection | undefined
let family = ''
function own<T extends SceneNode>(node: T): T { created.push(node); return node }
function rgb(tone: Tone): RGB {
  const n = parseInt(palette[tone], 16)
  return {r: (n >> 16)/255, g: ((n >> 8)&255)/255, b: (n&255)/255}
}
function fill(tone: Tone): SolidPaint {
  return figma.variables.setBoundVariableForPaint({type:'SOLID', color:rgb(tone)},'color',vars[tone])
}
function define(name: string, value: number | RGB) {
  const v = figma.variables.createVariable(name, collection!, typeof value === 'number' ? 'FLOAT' : 'COLOR')
  vars[name] = v
  v.setValueForMode(collection!.defaultModeId, value)
}
async function foundations() {
  const fonts = await figma.listAvailableFontsAsync()
  family = ['Roboto','Inter'].find(f => ['Regular','Medium','Bold'].every(s =>
    fonts.some(v => v.fontName.family === f && v.fontName.style === s))) || ''
  if (!family) throw Error('Install Roboto Regular, Medium and Bold, then try again.')
  for (const style of ['Regular','Medium','Bold']) await figma.loadFontAsync({family,style})
  collection = figma.variables.createVariableCollection('Blackline')
  collection.renameMode(collection.defaultModeId, 'OLED')
  for (const tone of Object.keys(palette) as Tone[]) define(tone, rgb(tone))
  for (const size of [2,4,8,10,12,16,20,24,28,32,48]) define('Space/' + size, size)
  for (const size of [16,22,24]) define('Radius/' + size, size)
  for (const role of Object.keys(ramp) as Role[]) {
    const [fontSize,height,style,tracking] = ramp[role]
    const ts = styles[role] = figma.createTextStyle()
    ts.name = 'Blackline/' + role
    ts.fontName = {family,style}
    ts.fontSize = fontSize
    ts.lineHeight = {unit:'PIXELS',value:height}
    ts.letterSpacing = {unit:'PERCENT',value:tracking}
  }
}
function layout(n: Box | ComponentSetNode, width: number, gap: number, pad: number, row = false) {
  n.layoutMode = row ? 'HORIZONTAL' : 'VERTICAL'
  n.resize(width, 48)
  n.primaryAxisSizingMode = row ? 'FIXED' : 'AUTO'
  n.counterAxisSizingMode = row ? 'AUTO' : 'FIXED'
  n.counterAxisAlignItems = row ? 'CENTER' : 'MIN'
  n.itemSpacing = gap
  if (gap) n.setBoundVariable('itemSpacing', vars['Space/' + gap])
  for (const field of ['paddingLeft','paddingRight','paddingTop','paddingBottom'] as const) {
    n[field] = pad
    if (pad) n.setBoundVariable(field, vars['Space/' + pad])
  }
  n.fills = []
  n.clipsContent = false
}
function round(n: Box | ComponentSetNode, size = 16) {
  n.cornerRadius = size
  for (const field of ['topLeftRadius','topRightRadius','bottomLeftRadius','bottomRightRadius'] as const)
    n.setBoundVariable(field, vars['Radius/' + size])
}
function box(parent: Box | null, name: string, width: number, gap = 0, pad = 0, tone?: Tone, row = false) {
  const n = own(figma.createFrame())
  n.name = name
  layout(n,width,gap,pad,row)
  if (tone) n.fills = [fill(tone)]
  if (parent) parent.appendChild(n)
  return n
}
async function label(parent: Box, copy: string, role: Role = 'Body', tone: Tone = ink, hug = false) {
  const t = own(figma.createText())
  parent.appendChild(t)
  t.name = role + ' / ' + copy.slice(0,36)
  t.fontName = styles[role].fontName
  await t.setTextStyleIdAsync(styles[role].id)
  t.characters = copy
  t.fills = [fill(tone)]
  t.textAutoResize = hug ? 'WIDTH_AND_HEIGHT' : 'HEIGHT'
  if (!hug) t.layoutSizingHorizontal = 'FILL'
  return t
}
function swatch(parent: Box, name: string, tone: Tone, w: number, h: number, radius = 0) {
  const r = own(figma.createRectangle())
  r.name = name
  r.resize(w,h)
  r.cornerRadius = radius
  r.fills = [fill(tone)]
  parent.appendChild(r)
  return r
}
function component(parent: Box, name: string, width: number, gap = 0, pad = 0, row = false) {
  const c = masters[name] = own(figma.createComponent())
  c.name = name
  layout(c,width,gap,pad,row)
  parent.appendChild(c)
  return c
}
function use(parent: Box, name: string, stretch = false) {
  const instance = own(masters[name].createInstance())
  parent.appendChild(instance)
  if (stretch) instance.layoutSizingHorizontal = 'FILL'
  return instance
}
function variants(parent: Box, title: string, items: ComponentNode[]) {
  const set = own(figma.combineAsVariants(items, parent))
  set.name = title
  layout(set,410,12,20)
  set.strokes = [fill('Profile/Border')]
  round(set)
  return set
}
const W = 370
const profiles = [
  ['4K display','3840 × 1644   ·   630 dpi'],
  ['Sony Auto','2560 × 1096   ·   420 dpi'],
  ['Setup needed','Review the setup guide before granting secure settings access over USB. The tile uses it to change display size and density.'],
  ['Reset available','Size and density are out of sync. Tap the tile to restore Sony Auto.'],
  ['Custom size','Your settings are outside the tested profiles. Switching is disabled.'],
  ['Unavailable','The 4K tile requires a Sony J8110 running Android 11 build 55.2.A.4.332 in the owner profile.']
]
const tools = [
  ['dashboard','Device dashboard','Battery, storage, RAM and network'],
  ['sound','Audio','Outputs and sound settings'],
  ['shutter','Shutter Light','Double-click for flashlight'],
  ['shot','Shot Drop','Drag or share screenshots']
]
async function library(a: Box, b: Box) {
  await label(a,'02   /   COMPONENTS','Section',violet)
  await label(a,'Display profile','Screen')
  const cards = []
  for (const [title,detail] of profiles) {
    const c = component(a,'Profile=' + title,W,8,20)
    round(c)
    c.strokes = [fill('Profile/Border')]
    const stop = (tone: Tone, position: number) => ({
      position, color: {...rgb(tone),a:1}, boundVariables:{color:figma.variables.createVariableAlias(vars[tone])}
    })
    c.fills = [{type:'GRADIENT_LINEAR',gradientTransform:[[0.5,0.5,0],[-0.5,0.5,0.5]],
      gradientStops:[stop('Profile/Start',0),stop('Profile/End',1)]}]
    await label(c,'DISPLAY PROFILE','Section',violet)
    await label(c,title,'Profile')
    await label(c,detail)
    if (title === '4K display' || title === 'Sony Auto')
      await label(c,'Switch in Quick Settings. Select Sony Auto before uninstalling.','Detail',muted)
    cards.push(c)
  }
  variants(a,'Display profile',cards)
  await label(b,'03   /   COMPONENTS','Section',violet)
  await label(b,'Identity & controls','Screen')
  const marks = box(b,'Identity',410,16,16,canvas,true)
  const icons = box(b,'Tool icons',410,24,16,panel,true)
  for (const name of Object.keys(art)) {
    const svg = own(figma.createNodeFromSvg(art[name]))
    const c = component(['mark','wordmark'].includes(name) ? marks : icons,'Artwork/' + name,svg.width)
    c.appendChild(svg)
    svg.name = name + ' paths'
    if (name !== 'mark' && name !== 'wordmark') {
      for (const path of svg.findAllWithCriteria({types:['VECTOR']}))
        path.strokes = [fill(name === 'chevron' ? 'Content/Quiet' : 'Accent/Icon')]
    }
  }
  const states = []
  for (const s of ['Off','On','Access needed','Standalone active','Unsupported']) {
    const c = component(b,'Status=' + s,120)
    await label(c,s,'State',s === 'On' ? violet : muted,true)
    c.counterAxisSizingMode = 'AUTO'
    states.push(c)
  }
  variants(b,'Feature status',states)
  const rows = []
  for (const [icon,title,copy] of tools) {
    const c = component(b,'Tool=' + title,W,12,16,true)
    c.fills = [fill(panel)]
    use(c,'Artwork/' + icon)
    const text = box(c,'Description',200,4)
    text.layoutSizingHorizontal = 'FILL'
    await label(text,title,'Row')
    await label(text,copy,'Detail',muted)
    if (icon === 'shutter' || icon === 'shot') use(c,'Status=Off')
    use(c,'Artwork/chevron')
    rows.push(c)
  }
  variants(b,'Tool row',rows)
  const toggles = []
  for (const on of [false,true]) {
    const c = component(b,'Thumbnails=' + (on ? 'On' : 'Off'),W,12,12,true)
    await label(c,'Show screenshot thumbnails','Row')
    const track = box(c,'Switch',48,0,4,on ? 'Accent/Active' : 'Surface/Track',true)
    track.primaryAxisAlignItems = on ? 'MAX' : 'MIN'
    round(track)
    swatch(track,'Thumb',ink,20,20,10)
    toggles.push(c)
  }
  variants(b,'Shot Drop switch',toggles)
  const link = component(b,'Action link',W,0,0,true)
  link.minHeight = 48
  await label(link,'Open settings  ↗','Action',violet)
}
async function guide(board: Box) {
  await label(board,'01   /   FOUNDATIONS','Section',violet)
  use(board,'Artwork/wordmark')
  await label(board,'Beyond stock.','Screen')
  await label(board,'Xperia Performance Toolkit  /  1.3.0-dev','Body',muted)
  await label(board,'Duplicate a screen to explore a change. Use Profile, Tool and Status to switch states on instances. Edit shared values in the Blackline collection.','Body')
  await label(board,'OLED palette','Heading')
  for (const tone of Object.keys(palette) as Tone[]) {
    const row = box(board,tone,410,12,0,undefined,true)
    const chip = swatch(row,tone,tone,28,28,8)
    chip.strokes = [fill('Surface/Track')]
    await label(row,tone,'Detail')
    await label(row,'#' + palette[tone],'Detail',muted,true)
  }
  await label(board,'Typography  /  ' + family,'Heading')
  for (const role of Object.keys(ramp) as Role[]) {
    const [size,leading] = ramp[role]
    await label(board,role + '   ' + size + ' / ' + leading,role)
  }
  await label(board,'Layout','Heading')
  await label(board,'418 × 976 logical viewport   /   24 dp gutters\n16 dp card radius   /   48 dp minimum action height\nOne canvas unit represents one Android dp at default text size. Screens expand for scrolling content.','Detail',muted)
  await label(board,'Feature access','Heading')
  await label(board,'Show the access request inside its feature. Shutter Light uses Android Accessibility. Shot Drop needs media and overlay access, then a separate opt-in. Dashboard readings are examples.','Detail',muted)
}
function screen(name: string, index: number) {
  const page = box(null,name,418,24,24,canvas)
  page.x = 1560 + index * 474
  page.y = 0
  page.minHeight = 976
  return page
}
function panelGroup(page: Box, name: string, gap = 8, pad = 16) {
  const n = box(page,name,W,gap,pad,panel)
  round(n)
  n.clipsContent = true
  n.layoutSizingHorizontal = 'FILL'
  return n
}
async function action(parent: Box, copy: string) {
  const n = use(parent,'Action link',true)
  const t = n.findOne(child => child.type === 'TEXT') as TextNode
  t.characters = copy
  n.name = copy
}
async function section(page: Box, title: string, detail?: string) {
  const body = box(page,title,W,8)
  body.layoutSizingHorizontal = 'FILL'
  await label(body,title,'Heading')
  if (detail) await label(body,detail,'Body',muted)
  return body
}
async function intro(page: Box, title: string, copy: string) {
  const h = box(page,'Header',W,8)
  await action(h,'←  Blackline')
  await label(h,title,'Screen')
  await label(h,copy,'Body',muted)
}
async function overview() {
  const page = screen('01   Overview',0)
  const head = box(page,'Brand',W,10)
  use(head,'Artwork/wordmark')
  await label(head,'XPERIA PERFORMANCE TOOLKIT','Signature',muted)
  use(page,'Profile=4K display',true)
  for (const [i,title] of ['ON DEMAND','OPTIONAL FEATURES'].entries()) {
    const group = box(page,title,W,10)
    group.layoutSizingHorizontal = 'FILL'
    await label(group,title,'Section',muted)
    const list = panelGroup(group,'Tools',0,0)
    use(list,'Tool=' + tools[2*i][1],true)
    swatch(list,'Divider','Surface/Divider',W,1).layoutSizingHorizontal = 'FILL'
    use(list,'Tool=' + tools[2*i+1][1],true)
  }
  const project = box(page,'Project',W)
  await label(project,'Project','Heading')
  for (const text of ['Setup and recovery','Display findings','Source and contributions'])
    await action(project,text + '  ↗')
  await label(project,'J8110   /   Android 11   /   55.2.A.4.332','Detail',muted)
  await label(page,'Beyond stock.','Heading')
  await label(page,'Blackline 1.3.0-dev   ·   by voidHistorian\nGPLv3   ·   No warranty','State',muted)
  return page
}
async function dashboard() {
  const page = screen('02   Dashboard  /  Sample data',1)
  const head = box(page,'Header',W,12,0,undefined,true)
  await label(head,'Dashboard','Screen')
  const refresh = box(head,'Refresh',108,0,12,'Surface/Action',true)
  refresh.primaryAxisAlignItems = 'CENTER'
  refresh.minHeight = 48
  round(refresh,24)
  await label(refresh,'Refresh','Action',ink,true)
  await label(page,'Updated 09:41:00','Detail',muted)
  const battery = panelGroup(page,'Battery',12,20)
  battery.layoutMode = 'HORIZONTAL'
  battery.primaryAxisSizingMode = 'FIXED'
  battery.counterAxisSizingMode = 'AUTO'
  battery.counterAxisAlignItems = 'CENTER'
  battery.fills = [fill('Surface/Action')]
  round(battery,22)
  const ring = own(figma.createEllipse())
  battery.appendChild(ring)
  ring.name = 'Battery / 82 percent'
  ring.resize(80,80)
  ring.arcData = { startingAngle:-Math.PI/2, endingAngle:1.14*Math.PI, innerRadius:0.84 }
  ring.fills = [fill(violet)]
  const data = box(battery,'Status',210,4)
  await label(data,'Battery','Detail',muted)
  await label(data,'82%   Charging','Heading')
  await label(data,'USB   ·   30 °C','Body')
  const usage = panelGroup(page,'Capacity',12)
  for (const [title,remaining,percent] of [['Storage','22 GB free',66],['RAM','2.4 GB available',60]] as const) {
    const line = box(usage,title,338,12,0,undefined,true)
    await label(line,title,'Row')
    await label(line,remaining,'Detail',muted,true)
    const track = box(usage,'Usage',338,0,0,'Surface/Track',true)
    track.cornerRadius = 4
    swatch(track,'Used',title === 'Storage' ? ink : violet,338*percent/100,8,4)
  }
  const network = panelGroup(page,'Network')
  await label(network,'Wi-Fi','Row')
  await label(network,'Validated','Body',violet)
  await label(network,'Last LTE signal','Row')
  await label(network,'No SIM','Detail',muted)
  const cameras = await section(page,'Camera shortcuts')
  for (const name of ['Sony','Open Camera','GCam']) await action(cameras,name + '  ↗')
}
async function audioScreen() {
  const page = screen('03   Audio',2)
  await intro(page,'Audio','Android lists available outputs and their capabilities. Playback can use a different rate or format.')
  const settings = await section(page,'Sound settings')
  for (const item of ['Sony audio settings','Dolby Atmos','System sound','Bluetooth devices'])
    await action(settings,item + '  ↗')
  const outputs = await section(page,'Available outputs')
  for (const title of ['Built-in speaker','Earpiece']) {
    await label(outputs,title,'Row')
    await label(outputs,title === 'Earpiece' ? '48 kHz   ·   16-bit PCM' : '48 kHz   ·   16-bit PCM, Float PCM','Detail',muted)
  }
  await section(page,'Bluetooth codecs','The tested J8110 firmware lists SBC, AAC, aptX, aptX HD and LDAC. Blackline can’t read the active codec.')
}
async function optional() {
  const light = screen('04   Shutter Light  /  Off',3)
  await intro(light,'Shutter Light','With Camera closed, press the camera button fully twice to toggle the flashlight. Two clicks can also turn it on in a pocket.')
  use(light,'Status=Off')
  const service = await section(light,'Blackline · Shutter Light','Android sends hardware key events to the Accessibility service. It checks only the full camera press, saves no keys and passes all presses through. It cannot read screen contents or perform gestures.')
  await label(service,'Use the switch for Blackline · Shutter Light in Accessibility to turn it on or off. No camera, storage or display setup is needed.','Body',muted)
  await action(service,'Open Accessibility  ↗')
  const shot = screen('05   Shot Drop  /  First run',4)
  await intro(shot,'Shot Drop','Hold a new screenshot thumbnail to drag it into an app. Tap to share or swipe left to dismiss. Screenshots stay saved.')
  use(shot,'Thumbnails=Off',true)
  await label(shot,'Allow the missing access below, then turn on the switch. Granting access alone does not start the watcher.','Body',muted)
  const files = await section(shot,'Files and media  ·  Needed','Android grants read access beyond screenshots. Shot Drop looks for recent images in screenshot folders. Only an app you drop or share with receives the selected image.')
  await action(files,'Allow media access')
  await action(files,'Manage app permissions  ↗')
  const overlay = await section(shot,'Display over other apps  ·  Needed','The floating thumbnail appears above other apps. Select Blackline on the next screen.')
  await action(overlay,'Manage overlay access  ↗')
  await section(shot,'While enabled','Android watches for new images and restores the watch after restart. Turning this off stops the jobs. Android retains permissions until you revoke them using the links above.')
}
function focus(n: SceneNode) {
  figma.currentPage.selection = [n]
  figma.viewport.scrollAndZoomIntoView([n])
}
async function run() {
  const id = figma.root.getPluginData(key)
  if (id) {
    const prior = await figma.getNodeByIdAsync(id)
    if (prior && prior.type === 'FRAME' && prior.parent && prior.parent.type === 'PAGE') {
      await figma.setCurrentPageAsync(prior.parent)
      focus(prior)
    }
    return 'Blackline already exists in this file. Existing edits were preserved.'
  }
  if (figma.root.children.length !== 1 || figma.currentPage.children.length)
    return 'Use a new, empty Figma Design file for the standalone reference. Keep SHWR unchanged.'
  await foundations()
  const boards = ['01   Foundations','02   Display','03   Library'].map((name,i) => {
    const b = box(null,name,474,20,32,canvas)
    b.x = i*520
    b.y = 0
    return b
  })
  await library(boards[1],boards[2])
  await guide(boards[0])
  const home = await overview()
  await dashboard()
  await audioScreen()
  await optional()
  focus(home)
  figma.root.setPluginData(key,home.id)
  return 'Blackline is ready. Zoom out for foundations, components and five screens.'
}
run().then(message => figma.closePlugin(message)).catch(error => {
  // Only remove objects allocated by this invocation.
  for (const n of created.reverse())
    if (!n.removed && n.parent && n.parent.id === figma.currentPage.id) n.remove()
  for (const style of Object.values(styles)) style.remove()
  if (collection) collection.remove()
  figma.closePlugin('Blackline could not finish. ' + String(error))
})
