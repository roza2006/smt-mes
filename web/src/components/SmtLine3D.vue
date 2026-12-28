<template>
  <div ref="wrap" class="scene-wrap" :class="{ standalone }">
    <div ref="container" class="scene"></div>

    <div class="hud-top">
      <div class="hud-brand">
        <div class="hud-logo">S</div>
        <div>
          <div class="hud-title">SMT-1 数字化车间</div>
          <div class="hud-sub">PCBA 质量追溯 · 实时态势</div>
        </div>
      </div>
      <div class="hud-presets">
        <button @click="focusPreset('overview')">总览</button>
        <button @click="focusPreset('mount')">贴装</button>
        <button @click="focusPreset('aoi')">检测</button>
        <button @click="focusPreset('reflow')">回流焊</button>
        <button @click="focusPreset('anomaly')">异常</button>
        <button @click="toggleTour">{{ tourOn ? '停止巡检' : '巡检' }}</button>
        <button @click="togglePause">{{ paused ? '继续' : '暂停' }}</button>
      </div>
      <div class="hud-live">
        <span class="live-dot"></span> LIVE · {{ now }}
        <button v-if="standalone" class="hud-fullscreen" @click="$emit('back')">返回管理端</button>
        <button class="hud-fullscreen" @click="resetView">复位</button>
        <button class="hud-fullscreen" @click="toggleFullscreen">全屏</button>
      </div>
    </div>

    <div class="hud-left">
      <div class="hud-panel-title">设备状态 <span>{{ machines.length }}</span></div>
      <div
        v-for="m in machines"
        :key="m.code"
        class="hud-device"
        :class="{ active: selected && selected.code === m.code }"
        @click="selectMachine(m)"
        @dblclick="focusMachine(m)"
      >
        <span class="hud-dot" :style="{ background: statusColorCss(m.status) }"></span>
        <div class="hud-device-name">{{ m.name }}</div>
        <div class="hud-device-meta">{{ statusText(m.status) }} · {{ m.progress || 0 }}% · 节拍 {{ cycleTime(m) }}s · 报警 {{ m.alertCount || 0 }}</div>
      </div>
    </div>

    <div class="hud-right">
      <div class="hud-panel-title">核心运行指标</div>
      <div class="hud-kpi-grid">
        <div>
          <div class="hud-kpi-label" title="全部工单计划数量合计">计划产量</div>
          <div class="hud-kpi-value">{{ kpis.planQty || 0 }}</div>
        </div>
        <div>
          <div class="hud-kpi-label" title="全部工单完成数量合计">已完成</div>
          <div class="hud-kpi-value">{{ kpis.doneQty || 0 }}</div>
        </div>
        <div>
          <div class="hud-kpi-label" title="有产出工单 FPY 的简单平均，非产量加权">平均 FPY</div>
          <div class="hud-kpi-value">{{ kpis.avgFpy || 0 }}<small>%</small></div>
        </div>
        <div>
          <div class="hud-kpi-label" title="未关闭、未返修、未报废的缺陷">未闭环异常</div>
          <div class="hud-kpi-value danger">{{ kpis.openDefects || 0 }}</div>
        </div>
        <div>
          <div class="hud-kpi-label" title="演示口径：运行设备占比 × 完成率 × 平均 FPY">OEE</div>
          <div class="hud-kpi-value">{{ kpis.oee || 0 }}<small>%</small></div>
        </div>
        <div>
          <div class="hud-kpi-label" title="演示口径：计划量 - 完成量">剩余计划量</div>
          <div class="hud-kpi-value">{{ kpis.wip || 0 }}</div>
        </div>
        <div>
          <div class="hud-kpi-label" title="全部缺陷记录数（含已关闭）">缺陷记录</div>
          <div class="hud-kpi-value danger">{{ (defects || []).length }}</div>
        </div>
      </div>

      <div v-if="activeWorkOrder" class="hud-wo">
        <div class="hud-wo-top">
          <span>{{ activeWorkOrder.orderNo }}</span>
          <span>{{ activeWorkOrder.currentStep }}</span>
        </div>
        <div class="hud-wo-bar"><span :style="{ width: percent(activeWorkOrder) + '%' }"></span></div>
        <div class="hud-wo-sub">{{ activeWorkOrder.doneQty }}/{{ activeWorkOrder.planQty }} · FPY {{ activeWorkOrder.fpy }}%</div>
      </div>

      <div class="hud-sub-section">
        <div class="hud-sub-title">FPY 趋势</div>
        <svg class="hud-trend" viewBox="0 0 210 46" preserveAspectRatio="none">
          <polyline :points="fpyPoints" fill="none" stroke="#22d3ee" stroke-width="2" />
          <polyline :points="fpyPoints" fill="none" stroke="#22d3ee" stroke-width="6" stroke-opacity="0.18" />
        </svg>
      </div>

      <div class="hud-sub-section">
        <div class="hud-sub-title">不良分类</div>
        <div v-for="d in defectStats" :key="d.name" class="hud-defect-row">
          <span>{{ d.name }}</span>
          <div class="hud-bar"><i :style="{ width: (d.value / maxDefect * 100) + '%' }"></i></div>
          <b>{{ d.value }}</b>
        </div>
      </div>

      <div v-if="alertDefects.length" class="hud-sub-section">
        <div class="hud-sub-title">质量告警 · 点击定位</div>
        <div v-for="d in alertDefects" :key="d.id || (d.boardSn + d.defectType)" class="hud-alert" @click="focusDefect(d)">
          <i></i>
          <span>{{ d.defectType }} · {{ d.boardSn }}</span>
        </div>
      </div>
    </div>

    <div class="scene-legend">
      <span><i class="legend-dot" style="background:#22c55e"></i>运行</span>
      <span><i class="legend-dot" style="background:#f59e0b"></i>待机</span>
      <span><i class="legend-dot" style="background:#ef4444"></i>报警</span>
      <span><i class="legend-dot" style="background:#94a3b8"></i>维修</span>
      <span class="legend-route"><i class="legend-line"></i>AGV 路线</span>
      <span class="legend-hint">滚轮缩放 · 右键平移 · 双击聚焦</span>
    </div>

    <div v-if="!selected && alertDefects.length" class="hud-bottom-alerts">
      <span class="hud-alert-title">告警</span>
      <span
        v-for="d in alertDefects.slice(0, 2)"
        :key="d.id || (d.boardSn + d.defectType)"
        class="hud-bottom-alert"
        :class="d.status === '待处理' ? 'danger' : 'warn'"
      >
        <i></i>{{ d.defectType }} · {{ d.boardSn }} · {{ d.status }}
      </span>
    </div>

    <div v-if="selected" class="machine-card">
      <h4>{{ selected.name }}</h4>
      <div class="row"><span>设备编码</span><span>{{ selected.code }}</span></div>
      <div class="row"><span>状态</span><span>{{ statusText(selected.status) }}</span></div>
      <div class="row"><span>当前工单</span><span>{{ selected.currentWorkOrder || '-' }}</span></div>
      <div class="row"><span>工单进度</span><span>{{ selected.progress || 0 }}%</span></div>
      <div class="row"><span>质量报警</span><span>{{ selected.alertCount || 0 }} 条</span></div>
      <el-progress :percentage="Number(selected.progress || 0)" :stroke-width="6" :show-text="false" style="margin-top:8px" />
      <el-button size="small" type="primary" plain style="margin-top:8px;width:100%" @click="focusMachine(selected)">聚焦查看</el-button>
    </div>

    <div v-if="selectedBoard" class="board-card">
      <div class="board-head">
        <span>PCBA 追溯</span>
        <button @click="closeBoard">×</button>
      </div>
      <div v-if="boardLoading" class="muted">加载追溯数据...</div>
      <template v-else-if="boardTrace && boardTrace.found">
        <div class="board-sn">{{ boardTrace.board.boardSn }}</div>
        <div class="board-meta">状态：{{ boardTrace.board.status }} · 当前：{{ selectedBoardStation || '产线中' }}</div>
        <div class="board-meta">产品：{{ boardTrace.board.productName }}</div>
        <div class="board-label">物料批次</div>
        <div v-for="m in boardTrace.materials.slice(0, 3)" :key="m.batchNo + m.position" class="board-row">
          <span>{{ m.position }} · {{ m.materialName }}</span>
          <span>{{ m.batchNo }}</span>
        </div>
        <div class="board-label">最近工序</div>
        <div v-for="e in boardTrace.events.slice(-3)" :key="e.id" class="board-row">
          <span>{{ e.eventName }}</span>
          <span :class="e.result === '不合格' ? 'bad' : ''">{{ e.result }}</span>
        </div>
      </template>
      <div v-else class="muted">未查到该板码</div>
    </div>
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/addons/controls/OrbitControls.js'
import { CSS2DRenderer, CSS2DObject } from 'three/addons/renderers/CSS2DRenderer.js'
import { EffectComposer } from 'three/addons/postprocessing/EffectComposer.js'
import { RenderPass } from 'three/addons/postprocessing/RenderPass.js'
import { UnrealBloomPass } from 'three/addons/postprocessing/UnrealBloomPass.js'
import { OutputPass } from 'three/addons/postprocessing/OutputPass.js'
import { SMAAPass } from 'three/addons/postprocessing/SMAAPass.js'
import { RoundedBoxGeometry } from 'three/addons/geometries/RoundedBoxGeometry.js'
import { RoomEnvironment } from 'three/addons/environments/RoomEnvironment.js'
import { getTrace } from '../api'

const props = defineProps({
  machines: { type: Array, default: () => [] },
  kpis: { type: Object, default: () => ({}) },
  workOrders: { type: Array, default: () => [] },
  defects: { type: Array, default: () => [] },
  standalone: { type: Boolean, default: false }
})
const emit = defineEmits(['select', 'back'])

const container = ref(null)
const wrap = ref(null)
const selected = ref(null)
const paused = ref(false)
const selectedBoard = ref(null)
const selectedBoardStation = ref('')
const boardTrace = ref(null)
const boardLoading = ref(false)
const tourOn = ref(false)
const now = ref(new Date().toLocaleTimeString('zh-CN', { hour12: false }))

let scene
let camera
let renderer
let labelRenderer
let composer
let bloomPass
let controls
let raycaster
let pointer
let animationId
let clock
let nowTimer
let machineGroups = []
let trays = []
const stationActive = {}
let flowLights = []
let agvs = []
let robotJoints = []
let particles
let cameraTarget
let cameraZoomTarget = 1
let cameraAnimating = false
let tourIndex = 0
let lastTour = 0

const statusTextMap = { RUNNING: '运行', ALARM: '报警', IDLE: '待机', MAINTENANCE: '维修' }
const statusColorMap = { RUNNING: 0x22c55e, ALARM: 0xef4444, IDLE: 0xf59e0b, MAINTENANCE: 0x94a3b8 }
const statusCssMap = { RUNNING: '#22c55e', ALARM: '#ef4444', IDLE: '#f59e0b', MAINTENANCE: '#94a3b8' }

const activeWorkOrder = computed(() => (props.workOrders || []).find(o => o.status === '生产中') || (props.workOrders || [])[0])
const defectStats = computed(() => {
  const map = {}
  for (const d of props.defects || []) {
    map[d.defectType] = (map[d.defectType] || 0) + 1
  }
  return Object.entries(map).sort((a, b) => b[1] - a[1]).slice(0, 5).map(([name, value]) => ({ name, value }))
})
const maxDefect = computed(() => Math.max(1, ...defectStats.value.map(x => x.value)))
const alertDefects = computed(() => (props.defects || []).filter(d => d.status !== '已关闭' && d.status !== '已返修' && d.status !== '已报废').slice(0, 3))
const fpyPoints = computed(() => {
  const rows = (props.workOrders || []).filter(o => Number(o.fpy) > 0).slice().reverse()
  if (rows.length === 0) return ''
  const values = rows.map(o => Number(o.fpy))
  const min = Math.min(...values) - 1
  const max = Math.max(...values) + 1
  return values.map((v, i) => {
    const x = rows.length === 1 ? 105 : 6 + i * (198 / (rows.length - 1))
    const y = 40 - ((v - min) / Math.max(1, max - min)) * 32
    return `${x.toFixed(1)},${y.toFixed(1)}`
  }).join(' ')
})

function statusText(s) { return statusTextMap[s] || s || '-' }
function statusColorCss(s) { return statusCssMap[s] || '#94a3b8' }
function percent(row) {
  const plan = Number(row.planQty || 0)
  if (!plan) return 0
  return Math.min(100, Math.round((Number(row.doneQty || 0) / plan) * 100))
}
function cycleTime(m) {
  const kind = String(m.name || '')
  if (kind.includes('印刷')) return 12
  if (kind.includes('SPI')) return 8
  if (kind.includes('贴片')) return 6
  if (kind.includes('回流')) return 20
  if (kind.includes('AOI')) return 9
  if (kind.includes('功能')) return 15
  return 10
}

function selectMachine(m) {
  selected.value = m
  emit('select', m)
  tourOn.value = false
  updateSelection()
}

function toggleFullscreen() {
  if (!document.fullscreenElement) {
    wrap.value?.requestFullscreen?.()
    setTimeout(() => onResize(), 200)
  } else {
    document.exitFullscreen?.()
    setTimeout(() => onResize(), 200)
  }
}

function focusMachine(m) {
  if (!controls || !m) return
  selected.value = m
  tourOn.value = false
  cameraTarget.set(Number(m.x || 0), 1.0, Number(m.z || 0))
  cameraZoomTarget = Math.max(camera.zoom, 2.6)
  cameraAnimating = true
  updateSelection()
}

function resetView() {
  if (!controls || !camera) return
  camera.position.set(26, 23, 26)
  camera.zoom = 1
  camera.updateProjectionMatrix()
  controls.target.set(0, 0.4, 0)
  controls.update()
  selected.value = null
  cameraTarget.set(0, 0.4, 0)
  cameraZoomTarget = 1
  cameraAnimating = false
  tourOn.value = false
  updateSelection()
}

function focusPreset(name) {
  if (!controls || !camera) return
  const presets = {
    overview: { target: [0, 0.4, 0], zoom: 1 },
    smt: { target: [0, 1, 0], zoom: 1.7 },
    mount: { target: [-1.5, 1, 0], zoom: 2.8 },
    reflow: { target: [3, 1, 0], zoom: 2.6 },
    aoi: { target: [6.2, 1, 0], zoom: 2.8 },
    rework: { target: [9.4, 1, 3.2], zoom: 2.6 },
    anomaly: { target: [7.6, 1, 2.2], zoom: 2.8 }
  }
  const p = presets[name] || presets.overview
  cameraTarget.set(p.target[0], p.target[1], p.target[2])
  cameraZoomTarget = p.zoom
  cameraAnimating = true
  selected.value = null
  updateSelection()
}

function togglePause() {
  paused.value = !paused.value
}

function focusDefect(d) {
  const type = String(d?.defectType || '')
  const preferred = type.includes('少锡') ? 'EQ-SPI-01'
    : type.includes('偏移') ? 'EQ-MOUNT-01'
    : 'EQ-AOI-01'
  const machine = (props.machines || []).find(m => m.code === preferred)
    || (props.machines || []).find(m => m.code === 'EQ-AOI-01')
  if (machine) focusMachine(machine)
}

function toggleTour() {
  if (tourOn.value) {
    tourOn.value = false
    return
  }
  tourOn.value = true
  tourIndex = 0
  lastTour = clock ? clock.elapsedTime : 0
  focusPreset('overview')
}

async function loadBoardTrace(sn, station) {
  selectedBoard.value = sn
  selectedBoardStation.value = station || ''
  boardTrace.value = null
  boardLoading.value = true
  try {
    const { data } = await getTrace(sn)
    boardTrace.value = data
  } catch (e) {
    boardTrace.value = { found: false }
  } finally {
    boardLoading.value = false
  }
}

function closeBoard() {
  selectedBoard.value = null
  boardTrace.value = null
  selectedBoardStation.value = ''
}

function initScene() {
  const el = container.value
  if (!el) return

  scene = new THREE.Scene()
  scene.background = new THREE.Color(0x040915)
  scene.fog = new THREE.FogExp2(0x040915, 0.008)

  const aspect = el.clientWidth / el.clientHeight
  const view = props.standalone ? 12.5 : 14
  camera = new THREE.OrthographicCamera(-view * aspect, view * aspect, view, -view, 0.1, 200)
  camera.position.set(26, 23, 26)
  camera.lookAt(0, 0.5, 0)

  renderer = new THREE.WebGLRenderer({ antialias: true, powerPreference: 'high-performance' })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 1.5))
  renderer.setSize(el.clientWidth, el.clientHeight)
  renderer.shadowMap.enabled = true
  renderer.shadowMap.type = THREE.PCFSoftShadowMap
  renderer.toneMapping = THREE.ACESFilmicToneMapping
  renderer.toneMappingExposure = 1.1
  renderer.outputColorSpace = THREE.SRGBColorSpace
  renderer.domElement.style.display = 'block'
  el.appendChild(renderer.domElement)

  labelRenderer = new CSS2DRenderer()
  labelRenderer.setSize(el.clientWidth, el.clientHeight)
  labelRenderer.domElement.style.position = 'absolute'
  labelRenderer.domElement.style.top = '0'
  labelRenderer.domElement.style.left = '0'
  labelRenderer.domElement.style.pointerEvents = 'none'
  el.appendChild(labelRenderer.domElement)

  // 环境反射，让金属设备有质感
  const pmrem = new THREE.PMREMGenerator(renderer)
  scene.environment = pmrem.fromScene(new RoomEnvironment(), 0.04).texture
  pmrem.dispose()

  controls = new OrbitControls(camera, renderer.domElement)
  controls.target.set(0, 0.4, 0)
  controls.enableDamping = true
  controls.dampingFactor = 0.08
  controls.enablePan = true
  controls.screenSpacePanning = true
  controls.enableRotate = true
  controls.minAzimuthAngle = -Math.PI / 4
  controls.maxAzimuthAngle = Math.PI / 4
  controls.minPolarAngle = 0.62
  controls.maxPolarAngle = 1.18
  controls.minZoom = 0.55
  controls.maxZoom = 7
  controls.update()
  cameraTarget = new THREE.Vector3(0, 0.4, 0)

  // 后处理：Bloom 是霓虹质感的关键
  composer = new EffectComposer(renderer)
  composer.setPixelRatio(Math.min(window.devicePixelRatio, 1.5))
  composer.setSize(el.clientWidth, el.clientHeight)
  composer.addPass(new RenderPass(scene, camera))
  bloomPass = new UnrealBloomPass(new THREE.Vector2(el.clientWidth, el.clientHeight), 0.34, 0.45, 0.2)
  composer.addPass(bloomPass)
  composer.addPass(new SMAAPass(el.clientWidth, el.clientHeight))
  composer.addPass(new OutputPass())

  // 灯光
  scene.add(new THREE.HemisphereLight(0x8ec5ff, 0x050b18, 1.0))
  scene.add(new THREE.AmbientLight(0x1e3a5f, 0.7))
  const dir = new THREE.DirectionalLight(0x9bd7ff, 2.5)
  dir.position.set(-10, 22, 12)
  dir.castShadow = true
  dir.shadow.mapSize.width = 1536
  dir.shadow.mapSize.height = 1536
  dir.shadow.camera.left = -22
  dir.shadow.camera.right = 22
  dir.shadow.camera.top = 16
  dir.shadow.camera.bottom = -16
  scene.add(dir)
  const cyanLight = new THREE.PointLight(0x22d3ee, 40, 28, 2)
  cyanLight.position.set(-11, 7, 5)
  scene.add(cyanLight)
  const amberLight = new THREE.PointLight(0xf59e0b, 28, 22, 2)
  amberLight.position.set(11, 5, -4)
  scene.add(amberLight)
  const rackLightL = new THREE.PointLight(0x22d3ee, 30, 20, 2)
  rackLightL.position.set(-16, 6, -6)
  scene.add(rackLightL)
  const rackLightR = new THREE.PointLight(0x38bdf8, 30, 20, 2)
  rackLightR.position.set(16, 6, -6)
  scene.add(rackLightR)

  buildFloor()
  buildWarehouse()
  buildConveyor()
  buildReworkArea()
  buildRobots()
  buildMachines()
  buildTrays()
  buildAgvs()
  buildParticles()

  raycaster = new THREE.Raycaster()
  pointer = new THREE.Vector2()
  renderer.domElement.addEventListener('pointerdown', onPointerDown)
  window.addEventListener('resize', onResize)
  clock = new THREE.Clock()
}

function buildFloor() {
  const floor = new THREE.Mesh(
    new THREE.PlaneGeometry(46, 24),
    new THREE.MeshStandardMaterial({ color: 0x07111f, metalness: 0.65, roughness: 0.38 })
  )
  floor.rotation.x = -Math.PI / 2
  floor.position.y = -0.02
  floor.receiveShadow = true
  scene.add(floor)

  const grid = new THREE.GridHelper(46, 46, 0x0e3a5c, 0x0a2238)
  grid.position.y = 0.01
  grid.material.opacity = 0.38
  grid.material.transparent = true
  scene.add(grid)

  // 地面辅助线 / 产线边界
  const boundary = new THREE.LineSegments(
    new THREE.EdgesGeometry(new THREE.BoxGeometry(28, 0.02, 10)),
    new THREE.LineBasicMaterial({ color: 0x0e7490, transparent: true, opacity: 0.55 })
  )
  boundary.position.set(0, 0.02, 0)
  scene.add(boundary)

  const routePoints = [
    new THREE.Vector3(-16, 0.05, 6.2),
    new THREE.Vector3(-8, 0.05, 6.2),
    new THREE.Vector3(0, 0.05, 6.2),
    new THREE.Vector3(8, 0.05, 6.2),
    new THREE.Vector3(16, 0.05, 4.8),
    new THREE.Vector3(17, 0.05, 0),
    new THREE.Vector3(16, 0.05, -4.8),
    new THREE.Vector3(8, 0.05, -6.2),
    new THREE.Vector3(0, 0.05, -6.2),
    new THREE.Vector3(-8, 0.05, -6.2),
    new THREE.Vector3(-16, 0.05, -4.8),
    new THREE.Vector3(-17, 0.05, 0)
  ]
  const routeCurve = new THREE.CatmullRomCurve3(routePoints, true, 'catmullrom', 0.35)
  const route = new THREE.Mesh(
    new THREE.TubeGeometry(routeCurve, 180, 0.025, 5, true),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee })
  )
  scene.add(route)
  scene.userData.routeCurve = routeCurve
}

function box(w, h, d, color, x, y, z, opts = {}) {
  const geo = opts.rounded ? new RoundedBoxGeometry(w, h, d, 2, opts.radius || 0.05) : new THREE.BoxGeometry(w, h, d)
  const mat = new THREE.MeshStandardMaterial({
    color,
    metalness: opts.metalness ?? 0.45,
    roughness: opts.roughness ?? 0.45,
    emissive: opts.emissive ?? 0x000000,
    emissiveIntensity: opts.emissiveIntensity ?? 0.4
  })
  const mesh = new THREE.Mesh(geo, mat)
  mesh.position.set(x, y, z)
  mesh.castShadow = opts.shadow !== false
  mesh.receiveShadow = opts.receive !== false
  if (opts.rotation) mesh.rotation.set(opts.rotation.x || 0, opts.rotation.y || 0, opts.rotation.z || 0)
  return mesh
}

function createRack(x, z) {
  const g = new THREE.Group()
  g.position.set(x, 0, z)
  const frameColor = 0x1e3a5f
  for (const px of [-2.2, 2.2]) {
    for (const pz of [-0.8, 0.8]) {
      g.add(box(0.12, 5.0, 0.12, frameColor, px, 2.5, pz, { metalness: 0.8, roughness: 0.35 }))
    }
  }
  for (let level = 0; level < 4; level++) {
    const y = 0.8 + level * 1.15
    g.add(box(4.5, 0.08, 1.7, 0x274766, 0, y, 0, { metalness: 0.7, roughness: 0.4 }))
    for (let i = 0; i < 5; i++) {
      const c = i % 2 === 0 ? 0x0e7490 : 0x334155
      g.add(box(0.55, 0.62, 0.65, c, -1.7 + i * 0.85, y + 0.36, 0.1 + (level % 2) * 0.08, {
        metalness: 0.3, roughness: 0.55, shadow: false, emissive: c, emissiveIntensity: 0.12
      }))
    }
    const strip = new THREE.Mesh(
      new THREE.BoxGeometry(4.4, 0.025, 0.03),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee })
    )
    strip.position.set(0, y + 0.06, 0.86)
    g.add(strip)
  }
  scene.add(g)
}

function buildWarehouse() {
  // 原料仓 / 成品仓：让车间更像“数字化工厂”，而不是只有一排机器
  createRack(-16, -4)
  createRack(-16, -9)
  createRack(16, -4)
  createRack(16, -9)

  const label1 = document.createElement('div')
  label1.className = 'area-label'
  label1.textContent = '原料仓 / 料盘区'
  const l1 = new CSS2DObject(label1)
  l1.position.set(-16, 5.8, -6.5)
  scene.add(l1)

  const label2 = document.createElement('div')
  label2.className = 'area-label'
  label2.textContent = '成品仓 / 包装区'
  const l2 = new CSS2DObject(label2)
  l2.position.set(16, 5.8, -6.5)
  scene.add(l2)

  // 少量托盘，增加仓储层次
  for (let i = 0; i < 6; i++) {
    const x = -7 + i * 2.8
    const z = -5.4
    scene.add(box(1.0, 0.12, 0.8, 0x4b5563, x, 0.07, z, { shadow: false }))
    scene.add(box(0.8, 0.45, 0.65, i % 2 === 0 ? 0x0e7490 : 0x475569, x, 0.36, z, { shadow: false }))
  }
}

function buildConveyor() {
  const z = 1.35
  const belt = box(27, 0.14, 1.2, 0x0f172a, 0, 0.42, z, { metalness: 0.6, roughness: 0.4 })
  scene.add(belt)
  for (const dz of [-0.66, 0.66]) {
    const rail = box(27, 0.22, 0.06, 0x1e3a5f, 0, 0.55, z + dz, { metalness: 0.8, roughness: 0.3 })
    scene.add(rail)
    const glow = new THREE.Mesh(
      new THREE.BoxGeometry(27, 0.025, 0.02),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee })
    )
    glow.position.set(0, 0.68, z + dz * 1.05)
    scene.add(glow)
  }
  for (let i = 0; i < 28; i++) {
    const roller = new THREE.Mesh(
      new THREE.CylinderGeometry(0.08, 0.08, 1.0, 10),
      new THREE.MeshStandardMaterial({ color: 0x64748b, metalness: 0.8, roughness: 0.3 })
    )
    roller.rotation.z = Math.PI / 2
    roller.position.set(-13 + i * 0.96, 0.53, z)
    scene.add(roller)
  }

  // 工位之间的流向箭头
  for (const x of [-7.5, -4.5, -1.5, 1.5, 4.5, 7.5]) {
    const arrow = new THREE.Mesh(
      new THREE.ConeGeometry(0.13, 0.32, 3),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee })
    )
    arrow.rotation.z = -Math.PI / 2
    arrow.position.set(x, 0.78, z)
    scene.add(arrow)
  }

  // 传送带边缘流动光带
  for (let i = 0; i < 6; i++) {
    for (const dz of [-0.7, 0.7]) {
      const dash = new THREE.Mesh(
        new THREE.BoxGeometry(0.55, 0.018, 0.025),
        new THREE.MeshBasicMaterial({ color: 0x22d3ee, transparent: true, opacity: 0.8 })
      )
      dash.position.set(-12 + i * 4.5, 0.7, z + dz)
      scene.add(dash)
      flowLights.push(dash)
    }
  }
}

function createPcb() {
  const g = new THREE.Group()
  const board = box(0.56, 0.028, 0.4, 0x0b3b2e, 0, 0, 0, { metalness: 0.15, roughness: 0.65, shadow: false })
  g.add(board)
  // 芯片
  const chip1 = box(0.16, 0.035, 0.16, 0x111827, -0.14, 0.032, -0.06, { metalness: 0.2, roughness: 0.5, shadow: false })
  const chip2 = box(0.12, 0.03, 0.1, 0x1f2937, 0.12, 0.03, 0.08, { metalness: 0.2, roughness: 0.5, shadow: false })
  const chip3 = box(0.1, 0.028, 0.07, 0x1f2937, 0.15, 0.028, -0.12, { metalness: 0.2, roughness: 0.5, shadow: false })
  g.add(chip1, chip2, chip3)
  // 金手指 / 连接器
  const edge = box(0.06, 0.02, 0.32, 0xd4a72c, -0.28, 0.024, 0, { metalness: 0.9, roughness: 0.25, shadow: false })
  g.add(edge)
  // 小灯
  const led = new THREE.Mesh(
    new THREE.SphereGeometry(0.018, 8, 8),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee })
  )
  led.position.set(0.18, 0.045, -0.04)
  g.add(led)
  return g
}

function buildReworkArea() {
  // 返修支路：主线 → 返修工位
  const start = new THREE.Vector3(7.8, 0.42, 1.35)
  const end = new THREE.Vector3(9.2, 0.42, 3.2)
  const mid = start.clone().add(end).multiplyScalar(0.5)
  const len = start.distanceTo(end)
  const angle = Math.atan2(end.x - start.x, end.z - start.z)

  const belt = box(0.95, 0.1, len, 0x0f172a, mid.x, 0.4, mid.z, {
    metalness: 0.6, roughness: 0.4, rotation: { y: angle }
  })
  scene.add(belt)
  const glow = new THREE.Mesh(
    new THREE.BoxGeometry(0.05, 0.02, len - 0.25),
    new THREE.MeshBasicMaterial({ color: 0xf59e0b })
  )
  glow.position.set(mid.x, 0.48, mid.z)
  glow.rotation.y = angle
  scene.add(glow)

  // 支路滚筒
  for (let i = 0; i < 5; i++) {
    const p = start.clone().lerp(end, (i + 0.5) / 5)
    const roller = new THREE.Mesh(
      new THREE.CylinderGeometry(0.05, 0.05, 0.82, 8),
      new THREE.MeshStandardMaterial({ color: 0x64748b, metalness: 0.8, roughness: 0.3 })
    )
    roller.rotation.z = Math.PI / 2
    roller.rotation.y = angle
    roller.position.set(p.x, 0.44, p.z)
    scene.add(roller)
  }

  // 返修工位
  const x = 9.4
  const z = 3.25
  scene.add(box(2.25, 0.18, 1.45, 0x3b1f1f, x, 0.12, z, {
    metalness: 0.5, roughness: 0.35, emissive: 0xef4444, emissiveIntensity: 0.25
  }))
  scene.add(box(2.0, 0.75, 1.25, 0x1f2937, x, 0.55, z, { rounded: true, radius: 0.06, metalness: 0.6, roughness: 0.35 }))
  for (const dx of [-0.55, 0.55]) {
    scene.add(box(0.65, 0.4, 0.06, 0x06121f, x + dx, 1.22, z + 0.25, {
      metalness: 0.2, roughness: 0.2, emissive: 0x7f1d1d, emissiveIntensity: 0.9
    }))
    scene.add(box(0.55, 0.3, 0.02, 0x2a1111, x + dx, 1.22, z + 0.29, { metalness: 0.1, roughness: 0.3 }))
  }
  scene.add(box(0.85, 0.16, 0.5, 0x7f1d1d, x + 0.45, 0.98, z - 0.1, {
    rounded: true, radius: 0.03, metalness: 0.35, roughness: 0.4, emissive: 0xef4444, emissiveIntensity: 0.25
  }))
  const beacon = new THREE.Mesh(
    new THREE.SphereGeometry(0.12, 16, 16),
    new THREE.MeshStandardMaterial({ color: 0xef4444, emissive: 0xef4444, emissiveIntensity: 1.6 })
  )
  beacon.position.set(x - 0.95, 1.65, z - 0.35)
  scene.add(beacon)

  const reworkFrame = new THREE.Group()
  const frameMat = new THREE.MeshStandardMaterial({ color: 0xef4444, emissive: 0xef4444, emissiveIntensity: 0.8, metalness: 0.4, roughness: 0.4 })
  for (const dx of [-1.12, 1.12]) {
    for (const dz of [-0.76, 0.76]) {
      const post = new THREE.Mesh(new THREE.BoxGeometry(0.06, 1.55, 0.06), frameMat.clone())
      post.position.set(x + dx, 0.78, z + dz)
      reworkFrame.add(post)
    }
  }
  const topBar = new THREE.Mesh(new THREE.BoxGeometry(2.3, 0.06, 0.6), frameMat.clone())
  topBar.position.set(x, 1.58, z)
  reworkFrame.add(topBar)
  scene.add(reworkFrame)
  scene.userData.reworkFx = { frame: reworkFrame, beacon }

  const labelDiv = document.createElement('div')
  labelDiv.className = 'area-label rework-label'
  labelDiv.textContent = '返修区 / REWORK'
  const label = new CSS2DObject(labelDiv)
  label.position.set(x, 2.3, z)
  scene.add(label)

}

function buildRoute(fail) {
  const stations = [...(props.machines || [])].sort((a, b) => Number(a.x) - Number(b.x))
  const aoi = stations.find(m => String(m.name || '').includes('AOI'))
  const nodes = [{ x: -13, z: 1.47, wait: 0, action: null, station: '上料', result: null }]

  if (!fail) {
    stations.forEach(m => nodes.push({
      x: Number(m.x), z: 1.47, wait: 0.75, action: m.code,
      station: m.name,
      result: String(m.name || '').includes('AOI') ? 'pass' : null
    }))
  } else {
    for (const m of stations) {
      nodes.push({
        x: Number(m.x), z: 1.47, wait: 0.75, action: m.code,
        station: m.name,
        result: String(m.name || '').includes('AOI') ? 'fail' : null
      })
      if (String(m.name || '').includes('AOI')) break
    }
    if (aoi) {
      nodes.push({ x: 7.8, z: 1.47, wait: 0.2, action: null, station: '返修支线', result: null })
      nodes.push({ x: 8.1, z: 2.0, wait: 0, action: null, station: '返修支线', result: null })
      nodes.push({ x: 8.7, z: 2.7, wait: 0, action: null, station: '返修支线', result: null })
      nodes.push({ x: 9.2, z: 3.2, wait: 2.2, action: 'REWORK', station: '返修工位', result: 'rework' })
      nodes.push({ x: 8.1, z: 2.0, wait: 0, action: null, station: '返修回线', result: null })
      nodes.push({ x: 7.8, z: 1.47, wait: 0.2, action: null, station: '返修回线', result: null })
      nodes.push({ x: Number(aoi.x), z: 1.47, wait: 0.9, action: aoi.code, station: 'AOI 复检', result: 'pass' })
      stations.filter(m => Number(m.x) > Number(aoi.x)).forEach(m => nodes.push({
        x: Number(m.x), z: 1.47, wait: 0.7, action: m.code, station: m.name, result: null
      }))
    }
  }
  nodes.push({ x: 13.5, z: 1.47, wait: 0.4, action: null, station: '成品区', result: 'finish' })
  return nodes
}

function createTray(sn, fail, delay) {
  const g = new THREE.Group()
  g.position.set(-13, 0.52, 1.47)
  g.add(box(0.9, 0.08, 0.62, 0x1e293b, 0, 0, 0, {
    rounded: true, radius: 0.04, metalness: 0.7, roughness: 0.3
  }))
  const pcb = createPcb()
  pcb.position.y = 0.1
  g.add(pcb)
  const frame = new THREE.Mesh(
    new THREE.BoxGeometry(0.7, 0.02, 0.52),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee, transparent: true, opacity: 0.55 })
  )
  frame.position.y = 0.055
  g.add(frame)

  const trail = new THREE.Mesh(
    new THREE.BoxGeometry(0.58, 0.012, 0.48),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee, transparent: true, opacity: 0.12, depthWrite: false })
  )
  trail.position.set(-0.58, 0.03, 0)
  g.add(trail)

  let div = null
  if (fail) {
    div = document.createElement('div')
    div.className = 'tray-label'
    div.textContent = `${sn} · 待检`
    const label = new CSS2DObject(div)
    label.position.set(0, 0.78, 0)
    g.add(label)
  }

  g.userData = {
    sn,
    fail,
    route: buildRoute(fail),
    index: 0,
    wait: 0,
    delay,
    finished: false,
    finishTimer: 0,
    speed: fail ? 1.25 : 1.45,
    frame,
    pcb,
    currentStation: '上料',
    labelEl: div
  }
  if (div) {
    div.style.pointerEvents = 'auto'
    div.style.cursor = 'pointer'
    div.addEventListener('click', (e) => {
      e.stopPropagation()
      tourOn.value = false
      loadBoardTrace(sn, g.userData.currentStation)
    })
  }
  g.visible = delay <= 0
  scene.add(g)
  trays.push(g)
}

function buildTrays() {
  for (const old of trays) scene.remove(old)
  trays = []
  if (!(props.machines || []).length) return
  const pending = (props.defects || []).find(d => ['待处理', '返修中'].includes(d.status) && d.boardSn)
  const failSn = pending?.boardSn || 'SN-20261226-0012'
  const goodCandidates = ['SN-20261226-0001', 'SN-20261226-0004', 'SN-20261226-0006', 'SN-20261226-0008']
    .filter(sn => sn !== failSn)
  createTray(goodCandidates[0], false, 0)
  createTray(failSn, true, 6)
  createTray(goodCandidates[1], false, 12)
}

function setTrayColor(tray, color) {
  if (!tray) return
  const d = tray.userData
  d.frame.material.color.set(color)
  const board = d.pcb?.children?.[0]
  if (board?.material) {
    if (color === 0xef4444) {
      board.material.color.set(0x5b1717)
      board.material.emissive.set(0xef4444)
      board.material.emissiveIntensity = 0.25
    } else {
      board.material.color.set(0x0b3b2e)
      board.material.emissive.set(0x000000)
      board.material.emissiveIntensity = 0
    }
  }
}

function triggerStation(code, tray, result) {
  if (code === 'REWORK') {
    stationActive.REWORK = { time: 2.0, result }
    setTrayColor(tray, 0xef4444)
    return
  }
  stationActive[code] = { time: 0.9, result }
  if (String(code || '').includes('AOI')) {
    if (result === 'fail') setTrayColor(tray, 0xef4444)
    else if (result === 'pass') setTrayColor(tray, 0x22c55e)
  }
}

function updateTrays(dt) {
  for (const tray of trays) {
    const d = tray.userData
    if (d.delay > 0) {
      d.delay -= dt
      tray.visible = false
      continue
    }
    tray.visible = true
    if (d.finished) {
      d.finishTimer -= dt
      if (d.finishTimer <= 0) {
        d.index = 0
        d.wait = 0
        d.finished = false
        d.delay = 5
        d.currentStation = '上料'
        if (d.labelEl) d.labelEl.textContent = `${d.sn} · 待检`
        tray.position.set(-13, 0.52, 1.47)
        setTrayColor(tray, 0x22d3ee)
        tray.visible = false
      }
      continue
    }
    if (d.wait > 0) {
      d.wait -= dt
      if (d.wait <= 0) {
        const current = d.route[d.index]
        if (current?.action === 'REWORK') setTrayColor(tray, 0x22d3ee)
      }
      continue
    }
    const next = d.route[d.index + 1]
    if (!next) {
      d.finished = true
      d.finishTimer = 2.0
      tray.visible = false
      continue
    }
    const target = new THREE.Vector3(next.x, 0.52, next.z)
    const delta = target.clone().sub(tray.position)
    const dist = delta.length()
    if (dist < 0.06) {
      tray.position.copy(target)
      d.index++
      d.wait = next.wait || 0
      if (next.station) d.currentStation = next.station
      if (selectedBoard.value === d.sn) selectedBoardStation.value = d.currentStation
      if (d.labelEl) d.labelEl.textContent = `${d.sn} · ${d.currentStation}`
      if (next.action) triggerStation(next.action, tray, next.result)
      if (next.result === 'finish') setTrayColor(tray, 0x22c55e)
      continue
    }
    const step = Math.min(dist, d.speed * dt)
    tray.position.add(delta.normalize().multiplyScalar(step))
  }
}

function animateStationEffects(dt, t) {
  for (const group of machineGroups) {
    const code = group.userData.machine?.code
    const fx = group.userData.fx || {}
    const active = stationActive[code]
    if (active) active.time -= dt
    const on = !!active && active.time > 0

    if (fx.squeegee) {
      fx.squeegee.position.z = on ? 0.36 + Math.sin(t * 18) * 0.2 : 0.36
      fx.squeegee.position.y = on ? 1.42 - Math.abs(Math.sin(t * 18)) * 0.06 : 1.42
    }
    if (fx.printHead) {
      fx.printHead.position.y = on ? 1.6 - Math.abs(Math.sin(t * 18)) * 0.08 : 1.6
    }
    if (fx.laserLine) {
      fx.laserLine.visible = on
      if (on) {
        fx.laserLine.position.x = Math.sin(t * 13) * 0.62
        fx.laserLine.material.opacity = 0.55 + Math.abs(Math.sin(t * 16)) * 0.45
      }
    }
    if (fx.nozzle) {
      fx.nozzle.position.y = on ? 1.58 - Math.abs(Math.sin(t * 12)) * 0.18 : 1.58
    }
    if (fx.scanLine) {
      fx.scanLine.visible = on
      if (on) {
        fx.scanLine.position.x = Math.sin(t * 10) * 0.58
        fx.scanLine.material.color.set(active.result === 'fail' ? 0xef4444 : 0x22c55e)
      }
    }
    if (fx.zoneLights) {
      fx.zoneLights.forEach((zone, i) => {
        if (on) zone.material.opacity = 0.55 + Math.abs(Math.sin(t * 3 + i * 0.8)) * 0.4
        else zone.material.opacity = 0.72
      })
    }
    if (group.userData.light) {
      const alarm = group.userData.machine?.status === 'ALARM'
      group.userData.light.material.emissiveIntensity = alarm ? 1.0 + Math.abs(Math.sin(t * 6)) * 0.9 : 1.6
    }
    if (group.userData.ring) {
      const alarm = group.userData.machine?.status === 'ALARM'
      group.userData.ring.material.opacity = alarm ? 0.45 + Math.abs(Math.sin(t * 6)) * 0.45 : 0.8
    }
    if (active && active.time <= 0) delete stationActive[code]
  }

  const rework = scene.userData.reworkFx
  const reworkActive = stationActive.REWORK
  if (reworkActive) reworkActive.time -= dt
  const reworkOn = !!reworkActive && reworkActive.time > 0
  if (rework) {
    rework.beacon.material.emissiveIntensity = reworkOn ? 1.2 + Math.abs(Math.sin(t * 8)) * 1.4 : 0.8
    rework.frame.children.forEach(child => {
      if (child.material) child.material.emissiveIntensity = reworkOn ? 0.35 + Math.abs(Math.sin(t * 8)) * 1.2 : 0.35
    })
  }
  if (reworkActive && reworkActive.time <= 0) delete stationActive.REWORK
}

function createRobot(x, z, color = 0x38bdf8) {
  const g = new THREE.Group()
  g.position.set(x, 0, z)
  const base = new THREE.Mesh(
    new THREE.CylinderGeometry(0.55, 0.7, 0.3, 20),
    new THREE.MeshStandardMaterial({ color: 0x1e293b, metalness: 0.8, roughness: 0.3 })
  )
  base.position.y = 0.15
  base.castShadow = true
  g.add(base)

  const joint1 = new THREE.Group()
  joint1.position.y = 0.35
  joint1.add(box(0.42, 0.5, 0.42, 0x334155, 0, 0.25, 0, { rounded: true, radius: 0.08 }))
  const arm1 = box(0.18, 1.6, 0.18, 0x475569, 0, 1.05, 0, { rounded: true, radius: 0.04 })
  joint1.add(arm1)
  g.add(joint1)

  const joint2 = new THREE.Group()
  joint2.position.y = 1.85
  joint2.add(box(0.16, 1.25, 0.16, 0x64748b, 0, 0.5, 0, { rounded: true, radius: 0.04 }))
  const gripper = box(0.34, 0.12, 0.34, 0x0f766e, 0, 1.15, 0, { rounded: true, radius: 0.03, emissive: color, emissiveIntensity: 0.5 })
  joint2.add(gripper)
  joint1.add(joint2)

  // 把第二关节放在第一臂的末端
  joint2.position.set(0, 1.85, 0)

  g.userData.joint1 = joint1
  g.userData.joint2 = joint2
  g.userData.phase = Math.random() * Math.PI * 2
  scene.add(g)
  robotJoints.push(g)
  return g
}

function buildRobots() {
  createRobot(-11.5, 2.4, 0x22d3ee)
  createRobot(11.5, 2.4, 0xf59e0b)
}

function machineKind(m) {
  const s = `${m.name || ''} ${m.code || ''}`
  if (s.includes('印刷')) return 'printer'
  if (s.includes('SPI')) return 'spi'
  if (s.includes('贴片')) return 'mounter'
  if (s.includes('回流')) return 'reflow'
  if (s.includes('AOI')) return 'aoi'
  if (s.includes('功能')) return 'fct'
  return 'generic'
}

function addBase(g, color) {
  const base = new THREE.Mesh(
    new RoundedBoxGeometry(2.72, 0.2, 2.0, 2, 0.06),
    new THREE.MeshStandardMaterial({ color, metalness: 0.6, roughness: 0.3, emissive: color, emissiveIntensity: 0.35 })
  )
  base.position.y = 0.1
  base.castShadow = true
  base.receiveShadow = true
  g.add(base)
  const ring = new THREE.Mesh(
    new THREE.RingGeometry(1.52, 1.6, 40),
    new THREE.MeshBasicMaterial({ color, side: THREE.DoubleSide, transparent: true, opacity: 0.8 })
  )
  ring.rotation.x = -Math.PI / 2
  ring.position.y = 0.03
  g.add(ring)
  return { base, ring }
}

function addBeacon(g, color, x, y, z) {
  const light = new THREE.Mesh(
    new THREE.SphereGeometry(0.12, 16, 16),
    new THREE.MeshStandardMaterial({ color, emissive: color, emissiveIntensity: 1.6 })
  )
  light.position.set(x, y, z)
  g.add(light)
  return light
}

function addStrip(g, y, z, width = 1.8) {
  const strip = new THREE.Mesh(
    new THREE.BoxGeometry(width, 0.025, 0.025),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee })
  )
  strip.position.set(0, y, z)
  g.add(strip)
  return strip
}

function addScreen(g, x, y, z, w = 0.75, h = 0.4) {
  const screen = box(w, h, 0.055, 0x06121f, x, y, z, {
    metalness: 0.2, roughness: 0.2, emissive: 0x0e7490, emissiveIntensity: 0.9
  })
  g.add(screen)
  return screen
}

function addTransparentHood(g, w, h, d, x, y, z) {
  const hood = new THREE.Mesh(
    new RoundedBoxGeometry(w, h, d, 2, 0.05),
    new THREE.MeshStandardMaterial({
      color: 0x0e7490, transparent: true, opacity: 0.12, metalness: 0.1, roughness: 0.1, depthWrite: false
    })
  )
  hood.position.set(x, y, z)
  g.add(hood)
}

function addBranch(g) {
  // 机台到主传送带的上/下料短接驳
  const belt = box(1.0, 0.08, 0.72, 0x0f172a, 0, 0.38, 1.02, { metalness: 0.6, roughness: 0.4, shadow: false })
  g.add(belt)
  const glow = new THREE.Mesh(
    new THREE.BoxGeometry(0.86, 0.02, 0.025),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee })
  )
  glow.position.set(0, 0.45, 0.67)
  g.add(glow)
  for (const dx of [-0.32, 0, 0.32]) {
    const roller = new THREE.Mesh(
      new THREE.CylinderGeometry(0.055, 0.055, 0.66, 8),
      new THREE.MeshStandardMaterial({ color: 0x64748b, metalness: 0.8, roughness: 0.3 })
    )
    roller.rotation.z = Math.PI / 2
    roller.position.set(dx, 0.44, 1.02)
    g.add(roller)
  }
}

function buildPrinterModel(g, color) {
  // 锡膏印刷机：印刷框架 + 钢网 + 刮刀 + 透明罩
  g.add(box(2.2, 0.72, 1.5, 0x26384d, 0, 0.62, 0, { rounded: true, radius: 0.06, metalness: 0.65, roughness: 0.32 }))
  for (const x of [-0.9, 0.9]) {
    for (const z of [-0.52, 0.52]) {
      g.add(box(0.1, 0.95, 0.1, 0x64748b, x, 1.42, z, { metalness: 0.8, roughness: 0.25 }))
    }
  }
  g.add(box(2.0, 0.12, 1.18, 0x3b526b, 0, 1.9, 0, { rounded: true, radius: 0.03, metalness: 0.7, roughness: 0.3 }))
  g.add(box(1.75, 0.045, 0.95, 0x94a3b8, 0, 1.28, 0.05, { metalness: 0.95, roughness: 0.18 }))
  const squeegee = box(1.5, 0.1, 0.16, 0x0f766e, 0, 1.42, 0.36, { metalness: 0.3, roughness: 0.3, emissive: 0x22d3ee, emissiveIntensity: 0.35 })
  g.add(squeegee)
  const printHead = box(0.38, 0.32, 0.38, 0x334155, 0.62, 1.6, 0.24, { rounded: true, radius: 0.04, metalness: 0.8, roughness: 0.25 })
  g.add(printHead)
  g.userData.fx = { squeegee, printHead }
  addScreen(g, 0, 1.05, 0.79, 0.8, 0.4)
  addTransparentHood(g, 1.95, 0.9, 1.25, 0, 1.48, 0)
  for (const dz of [-0.6, 0.6]) {
    const pipe = new THREE.Mesh(
      new THREE.CylinderGeometry(0.04, 0.04, 1.3, 8),
      new THREE.MeshStandardMaterial({ color: 0x64748b, metalness: 0.9, roughness: 0.2 })
    )
    pipe.rotation.z = Math.PI / 2
    pipe.position.set(0, 0.52, dz)
    g.add(pipe)
  }
  return 3.0
}

function buildSpiModel(g, color) {
  // SPI 检测：检测台 + 龙门相机 + 环形光源
  g.add(box(2.05, 0.68, 1.35, 0x1f3347, 0, 0.56, 0, { rounded: true, radius: 0.06, metalness: 0.6, roughness: 0.35 }))
  for (const x of [-0.78, 0.78]) {
    for (const z of [-0.46, 0.46]) {
      g.add(box(0.1, 1.1, 0.1, 0x64748b, x, 1.45, z, { metalness: 0.8, roughness: 0.25 }))
    }
  }
  g.add(box(1.85, 0.12, 1.1, 0x334155, 0, 2.02, 0, { rounded: true, radius: 0.03, metalness: 0.8, roughness: 0.28 }))
  const camera = new THREE.Mesh(
    new THREE.CylinderGeometry(0.17, 0.2, 0.36, 16),
    new THREE.MeshStandardMaterial({ color: 0x94a3b8, metalness: 0.9, roughness: 0.2 })
  )
  camera.position.set(0, 1.75, 0)
  g.add(camera)
  const ringLight = new THREE.Mesh(
    new THREE.TorusGeometry(0.34, 0.035, 8, 32),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee })
  )
  ringLight.rotation.x = Math.PI / 2
  ringLight.position.set(0, 1.48, 0)
  g.add(ringLight)
  const laserLine = new THREE.Mesh(
    new THREE.BoxGeometry(1.8, 0.025, 0.025),
    new THREE.MeshBasicMaterial({ color: 0x38bdf8, transparent: true, opacity: 0.9 })
  )
  laserLine.position.set(0, 1.32, 0.08)
  laserLine.visible = false
  g.add(laserLine)
  g.userData.fx = { laserLine, ringLight }
  addScreen(g, 0.68, 1.05, 0.7, 0.6, 0.38)
  return 2.85
}

function buildMounterModel(g, m, color) {
  // 贴片机：机身 + 两侧料盘 + 龙门贴装头 + 三色塔灯
  const second = String(m.code || '').endsWith('02')
  g.add(box(2.25, 0.85, 1.5, 0x26384d, 0, 0.65, 0, { rounded: true, radius: 0.06, metalness: 0.65, roughness: 0.32 }))
  g.add(box(2.05, 0.68, 1.3, 0x3b526b, 0, 1.45, 0, { rounded: true, radius: 0.06, metalness: 0.7, roughness: 0.3 }))
  // 后侧供料器
  g.add(box(2.15, 0.58, 0.34, 0x0f172a, 0, 0.98, -0.95, { metalness: 0.6, roughness: 0.35 }))
  const reelColors = [0x0e7490, 0x334155, 0x0e7490, 0x475569, 0x0e7490, 0x334155, 0x475569]
  for (let i = 0; i < (second ? 7 : 6); i++) {
    const reel = new THREE.Mesh(
      new THREE.CylinderGeometry(0.14, 0.14, 0.08, 14),
      new THREE.MeshStandardMaterial({ color: reelColors[i % reelColors.length], metalness: 0.35, roughness: 0.45, emissive: reelColors[i % reelColors.length], emissiveIntensity: 0.12 })
    )
    reel.rotation.x = Math.PI / 2
    reel.position.set(-0.82 + i * 0.28, 1.26, -1.0)
    g.add(reel)
  }
  // 龙门
  for (const z of [-0.38, 0.38]) {
    g.add(box(1.95, 0.08, 0.1, 0x64748b, 0, 1.95, z, { metalness: 0.8, roughness: 0.25 }))
  }
  g.add(box(0.42, 0.28, 0.42, 0x334155, second ? 0.45 : -0.35, 1.88, 0, { rounded: true, radius: 0.04, metalness: 0.8, roughness: 0.25 }))
  g.add(box(0.05, 0.32, 0.05, 0x94a3b8, second ? 0.45 : -0.35, 1.62, 0, { metalness: 0.9, roughness: 0.2 }))
  const nozzle = new THREE.Mesh(
    new THREE.CylinderGeometry(0.055, 0.09, 0.28, 12),
    new THREE.MeshStandardMaterial({ color: 0x94a3b8, metalness: 0.9, roughness: 0.2 })
  )
  nozzle.position.set(second ? 0.45 : -0.35, 1.58, 0)
  g.add(nozzle)
  g.userData.fx = { nozzle }
  // 塔灯
  for (let i = 0; i < 3; i++) {
    const lamp = new THREE.Mesh(
      new THREE.CylinderGeometry(0.055, 0.055, 0.13, 10),
      new THREE.MeshBasicMaterial({ color: i === 0 ? 0x22c55e : i === 1 ? 0xf59e0b : 0xef4444 })
    )
    lamp.position.set(-0.92, 2.02 + i * 0.14, 0.1)
    g.add(lamp)
  }
  addScreen(g, 0.62, 1.05, 0.78, 0.6, 0.38)
  return 3.1
}

function buildReflowModel(g, color) {
  // 回流焊：长隧道炉 + 多温区 + 排风 + 观察窗
  g.add(box(2.75, 1.18, 1.55, 0x26384d, 0, 1.05, 0, { rounded: true, radius: 0.07, metalness: 0.65, roughness: 0.32 }))
  for (const x of [-0.92, -0.31, 0.31, 0.92]) {
    g.add(box(0.06, 1.18, 1.58, 0x0f172a, x, 1.05, 0, { metalness: 0.5, roughness: 0.4 }))
    g.add(box(0.02, 1.05, 0.02, 0x22d3ee, x + 0.04, 1.1, 0.8, { metalness: 0, roughness: 1, shadow: false, emissive: 0x22d3ee, emissiveIntensity: 0.8 }))
  }
  const zoneColors = [0x38bdf8, 0x0ea5e9, 0xfb923c, 0xef4444]
  const zoneLights = []
  zoneColors.forEach((c, i) => {
    const zone = new THREE.Mesh(
      new THREE.BoxGeometry(0.06, 0.85, 0.04),
      new THREE.MeshBasicMaterial({ color: c, transparent: true, opacity: 0.75 })
    )
    zone.position.set([-0.7, -0.23, 0.23, 0.7][i], 1.1, 0.81)
    g.add(zone)
    zoneLights.push(zone)
  })
  g.userData.fx = { zoneLights }
  for (const x of [-0.65, 0, 0.65]) {
    const vent = new THREE.Mesh(
      new THREE.CylinderGeometry(0.16, 0.2, 0.35, 12),
      new THREE.MeshStandardMaterial({ color: 0x64748b, metalness: 0.8, roughness: 0.25 })
    )
    vent.position.set(x, 1.78, -0.1)
    g.add(vent)
  }
  g.add(box(2.55, 0.32, 0.08, 0x06121f, 0, 0.7, 0.8, { metalness: 0.2, roughness: 0.3, emissive: 0xff6b35, emissiveIntensity: 0.6 }))
  addScreen(g, 0.95, 1.0, 0.8, 0.45, 0.35)
  addTransparentHood(g, 1.2, 0.5, 0.02, 0, 1.25, 0.805)
  return 2.95
}

function buildAoiModel(g, color) {
  // AOI：检测台 + 相机 + 环形光 + 透明防护罩
  g.add(box(1.9, 0.72, 1.3, 0x1f3347, 0, 0.58, 0, { rounded: true, radius: 0.06, metalness: 0.6, roughness: 0.35 }))
  for (const x of [-0.7, 0.7]) {
    for (const z of [-0.44, 0.44]) {
      g.add(box(0.09, 1.05, 0.09, 0x64748b, x, 1.4, z, { metalness: 0.8, roughness: 0.25 }))
    }
  }
  g.add(box(1.65, 0.1, 1.02, 0x334155, 0, 1.95, 0, { rounded: true, radius: 0.03, metalness: 0.8, roughness: 0.28 }))
  const camera = new THREE.Mesh(
    new THREE.CylinderGeometry(0.14, 0.16, 0.32, 14),
    new THREE.MeshStandardMaterial({ color: 0x94a3b8, metalness: 0.9, roughness: 0.2 })
  )
  camera.position.set(0, 1.72, 0)
  g.add(camera)
  const ringLight = new THREE.Mesh(
    new THREE.TorusGeometry(0.28, 0.03, 8, 28),
    new THREE.MeshBasicMaterial({ color: 0x22d3ee })
  )
  ringLight.rotation.x = Math.PI / 2
  ringLight.position.set(0, 1.48, 0)
  g.add(ringLight)
  const scanLine = new THREE.Mesh(
    new THREE.BoxGeometry(1.45, 0.022, 0.022),
    new THREE.MeshBasicMaterial({ color: 0x22c55e })
  )
  scanLine.position.set(0, 1.35, 0.12)
  scanLine.visible = false
  g.add(scanLine)
  g.userData.fx = { scanLine, ringLight }
  addTransparentHood(g, 1.75, 0.78, 1.14, 0, 1.42, 0)
  addScreen(g, -0.72, 1.05, 0.68, 0.55, 0.36)
  return 2.75
}

function buildFctModel(g, color) {
  // 功能测试：测试台 + 双屏 + 治具 + 探针
  g.add(box(2.0, 0.78, 1.35, 0x1f3347, 0, 0.58, 0, { rounded: true, radius: 0.06, metalness: 0.6, roughness: 0.35 }))
  for (const x of [-0.45, 0.45]) {
    g.add(box(0.7, 0.42, 0.06, 0x06121f, x, 1.25, 0.25, { metalness: 0.2, roughness: 0.2, emissive: 0x0e7490, emissiveIntensity: 0.9 }))
    g.add(box(0.62, 0.34, 0.02, 0x0b2a44, x, 1.25, 0.29, { metalness: 0.1, roughness: 0.2 }))
  }
  g.add(box(0.7, 0.16, 0.48, 0x0f766e, 0.55, 0.95, -0.15, { rounded: true, radius: 0.03, metalness: 0.4, roughness: 0.3 }))
  for (const x of [0.35, 0.55, 0.75]) {
    const probe = new THREE.Mesh(
      new THREE.CylinderGeometry(0.025, 0.025, 0.32, 8),
      new THREE.MeshStandardMaterial({ color: 0xf59e0b, metalness: 0.9, roughness: 0.2 })
    )
    probe.position.set(x, 1.16, -0.15)
    g.add(probe)
  }
  addScreen(g, -0.78, 1.0, 0.68, 0.45, 0.34)
  return 2.55
}

function buildGenericModel(g, color) {
  g.add(box(2.15, 1.2, 1.5, 0x26384d, 0, 0.8, 0, { rounded: true, radius: 0.06, metalness: 0.65, roughness: 0.32 }))
  g.add(box(1.55, 0.35, 1.0, 0x3b526b, 0, 1.65, 0, { rounded: true, radius: 0.05, metalness: 0.7, roughness: 0.3 }))
  addScreen(g, 0, 1.15, 0.79, 0.8, 0.4)
  return 2.8
}

function buildMachines() {
  for (const old of machineGroups) scene.remove(old)
  machineGroups = []

  const list = props.machines || []
  list.forEach((m, index) => {
    const g = new THREE.Group()
    g.position.set(Number(m.x || 0), 0, Number(m.z || 0))
    g.userData.machine = m

    const statusColor = statusColorMap[m.status] || 0x64748b
    const { base, ring } = addBase(g, statusColor)

    const kind = machineKind(m)
    let labelY
    if (kind === 'printer') labelY = buildPrinterModel(g, statusColor)
    else if (kind === 'spi') labelY = buildSpiModel(g, statusColor)
    else if (kind === 'mounter') labelY = buildMounterModel(g, m, statusColor)
    else if (kind === 'reflow') labelY = buildReflowModel(g, statusColor)
    else if (kind === 'aoi') labelY = buildAoiModel(g, statusColor)
    else if (kind === 'fct') labelY = buildFctModel(g, statusColor)
    else labelY = buildGenericModel(g, statusColor)

    addBranch(g)
    const stripY = kind === 'printer' ? 2.02
      : kind === 'spi' ? 2.14
      : kind === 'mounter' ? 2.18
      : kind === 'reflow' ? 1.74
      : kind === 'aoi' ? 2.06
      : kind === 'fct' ? 1.56 : 1.9
    const light = addBeacon(g, statusColor, 0.88, stripY + 0.14, 0.2)
    const strip = addStrip(g, stripY, 0.82, 1.9)

    // 机台前二维码牌
    const qr = box(0.34, 0.34, 0.04, 0xe2e8f0, -0.82, 0.42, 0.83, { metalness: 0.1, roughness: 0.3 })
    g.add(qr)

    const div = document.createElement('div')
    div.className = 'equip-label'
    div.innerHTML = labelHtml(m)
    const label = new CSS2DObject(div)
    label.position.set(0, labelY + (index % 2) * 0.22, 0)
    g.add(label)

    g.userData.base = base
    g.userData.light = light
    g.userData.strip = strip
    g.userData.ring = ring
    g.userData.labelEl = div
    g.userData.kind = kind
    scene.add(g)
    machineGroups.push(g)
  })
  updateMachines()
}

function labelHtml(m) {
  const color = statusColorCss(m.status)
  return `<div class="equip-name">${m.name || ''}</div>
    <div class="equip-status" style="color:${color}">${statusText(m.status)} · ${Number(m.progress || 0)}%</div>`
}

function updateMachines() {
  if (!scene) return
  for (const group of machineGroups) {
    const m = (props.machines || []).find(x => x.code === group.userData.machine?.code)
    if (!m) continue
    const color = statusColorMap[m.status] || 0x64748b
    group.userData.base.material.color.set(color)
    group.userData.base.material.emissive.set(color)
    group.userData.light.material.color.set(color)
    group.userData.light.material.emissive.set(color)
    group.userData.strip.material.color.set(statusColorCss(m.status))
    group.userData.ring.material.color.set(color)
    group.userData.labelEl.innerHTML = labelHtml(m)
    group.userData.machine = m
  }
  if (selected.value) {
    selected.value = (props.machines || []).find(x => x.code === selected.value.code) || null
  }
  updateSelection()
}

function updateSelection() {
  for (const group of machineGroups) {
    const ring = group.userData.ring
    const m = group.userData.machine
    if (!ring || !m) continue
    const isSelected = selected.value && selected.value.code === m.code
    const statusColor = statusColorMap[m.status] || 0x64748b
    ring.material.color.set(isSelected ? 0xffffff : statusColor)
    ring.material.opacity = isSelected ? 1 : 0.8
    ring.scale.setScalar(isSelected ? 1.1 : 1)
  }
}

function buildAgvs() {
  const curve = scene.userData.routeCurve
  if (!curve) return
  for (let i = 0; i < 2; i++) {
    const g = new THREE.Group()
    // 底盘
    const body = box(1.25, 0.3, 0.86, 0x172033, 0, 0.3, 0, { rounded: true, radius: 0.06, metalness: 0.75, roughness: 0.28 })
    g.add(body)
    g.add(box(1.12, 0.08, 0.76, 0x0e7490, 0, 0.49, 0, { rounded: true, radius: 0.04, emissive: 0x22d3ee, emissiveIntensity: 0.25 }))
    // 轮子
    for (const wx of [-0.42, 0.42]) {
      for (const wz of [-0.36, 0.36]) {
        const wheel = new THREE.Mesh(
          new THREE.CylinderGeometry(0.15, 0.15, 0.1, 14),
          new THREE.MeshStandardMaterial({ color: 0x111827, metalness: 0.6, roughness: 0.4 })
        )
        wheel.rotation.z = Math.PI / 2
        wheel.position.set(wx, 0.16, wz)
        g.add(wheel)
      }
    }
    // 顶部滚筒 / 载货平台
    for (const z of [-0.22, 0, 0.22]) {
      const roller = new THREE.Mesh(
        new THREE.CylinderGeometry(0.04, 0.04, 0.82, 8),
        new THREE.MeshStandardMaterial({ color: 0x94a3b8, metalness: 0.85, roughness: 0.25 })
      )
      roller.rotation.x = Math.PI / 2
      roller.position.set(0, 0.57, z)
      g.add(roller)
    }
    // 载具：一台 AGV 带料箱，一台带空托盘
    if (i === 0) {
      g.add(box(0.68, 0.32, 0.56, 0x0e7490, 0, 0.76, 0, { rounded: true, radius: 0.04, metalness: 0.35, roughness: 0.45, emissive: 0x0e7490, emissiveIntensity: 0.12 }))
      g.add(box(0.5, 0.1, 0.42, 0x22445c, 0, 0.95, 0, { metalness: 0.3, roughness: 0.45 }))
    } else {
      g.add(box(0.78, 0.1, 0.62, 0x334155, 0, 0.66, 0, { metalness: 0.6, roughness: 0.4 }))
      g.add(box(0.58, 0.22, 0.46, 0x475569, 0, 0.82, 0, { metalness: 0.35, roughness: 0.5 }))
    }
    // 激光雷达 / 避障传感器
    const lidar = new THREE.Mesh(
      new THREE.CylinderGeometry(0.08, 0.09, 0.12, 14),
      new THREE.MeshStandardMaterial({ color: 0x0f172a, metalness: 0.8, roughness: 0.2, emissive: 0x22d3ee, emissiveIntensity: 0.4 })
    )
    lidar.position.set(0, 0.68, 0.36)
    g.add(lidar)
    g.add(box(0.02, 0.04, 0.6, 0x22d3ee, 0.67, 0.32, 0, { metalness: 0.1, roughness: 0.5, emissive: 0x22d3ee, emissiveIntensity: 0.9, shadow: false }))
    g.add(box(0.02, 0.04, 0.6, 0x22d3ee, -0.67, 0.32, 0, { metalness: 0.1, roughness: 0.5, emissive: 0x22d3ee, emissiveIntensity: 0.9, shadow: false }))
    const beacon = new THREE.Mesh(
      new THREE.SphereGeometry(0.07, 12, 12),
      new THREE.MeshBasicMaterial({ color: i === 0 ? 0x22d3ee : 0xf59e0b })
    )
    beacon.position.set(0, 0.78, -0.34)
    g.add(beacon)

    const div = document.createElement('div')
    div.className = 'agv-label'
    div.textContent = i === 0 ? 'AGV-01 · 送料' : 'AGV-02 · 空托盘'
    const label = new CSS2DObject(div)
    label.position.set(0, 1.35, 0)
    g.add(label)

    g.userData.t = i * 0.42
    g.userData.speed = i === 0 ? 0.0009 : 0.0007
    scene.add(g)
    agvs.push(g)
  }
}

function buildParticles() {
  const count = 320
  const positions = new Float32Array(count * 3)
  for (let i = 0; i < count; i++) {
    positions[i * 3] = (Math.random() - 0.5) * 44
    positions[i * 3 + 1] = 0.4 + Math.random() * 8
    positions[i * 3 + 2] = (Math.random() - 0.5) * 22
  }
  const geo = new THREE.BufferGeometry()
  geo.setAttribute('position', new THREE.BufferAttribute(positions, 3))
  const mat = new THREE.PointsMaterial({ color: 0x38bdf8, size: 0.035, transparent: true, opacity: 0.55, depthWrite: false })
  particles = new THREE.Points(geo, mat)
  scene.add(particles)
}

function onPointerDown(event) {
  cameraAnimating = false
  const rect = renderer.domElement.getBoundingClientRect()
  pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  raycaster.setFromCamera(pointer, camera)
  const hits = raycaster.intersectObjects(machineGroups, true)
  const trayHits = raycaster.intersectObjects(trays, true)
  if (trayHits.length > 0 && (!hits.length || trayHits[0].distance < hits[0].distance)) {
    let obj = trayHits[0].object
    while (obj && !obj.userData.sn) obj = obj.parent
    if (obj && obj.userData.sn) {
      tourOn.value = false
      loadBoardTrace(obj.userData.sn, obj.userData.currentStation)
      return
    }
  }
  if (hits.length > 0) {
    let obj = hits[0].object
    while (obj && !obj.userData.machine) obj = obj.parent
    if (obj && obj.userData.machine) {
      selectMachine(obj.userData.machine)
    }
    return
  }
}

function onResize() {
  const el = container.value
  if (!el || !renderer || !labelRenderer || !camera) return
  const w = el.clientWidth
  const h = el.clientHeight
  const aspect = w / h
  const view = props.standalone ? 12.5 : 14
  camera.left = -view * aspect
  camera.right = view * aspect
  camera.top = view
  camera.bottom = -view
  camera.updateProjectionMatrix()
  renderer.setSize(w, h)
  labelRenderer.setSize(w, h)
  if (composer) composer.setSize(w, h)
  if (bloomPass) bloomPass.resolution.set(w, h)
}

function animate() {
  animationId = requestAnimationFrame(animate)
  const dt = clock ? clock.getDelta() : 0.016
  const t = clock ? clock.elapsedTime : 0

  if (controls && camera) {
    if (cameraAnimating) {
      controls.target.lerp(cameraTarget, 0.08)
      camera.zoom += (cameraZoomTarget - camera.zoom) * 0.08
      camera.updateProjectionMatrix()
      if (controls.target.distanceTo(cameraTarget) < 0.02 && Math.abs(camera.zoom - cameraZoomTarget) < 0.01) {
        cameraAnimating = false
      }
    }
    controls.update()
  }

  if (tourOn.value && !paused.value && t - lastTour > 5) {
    const tour = ['overview', 'mount', 'aoi', 'anomaly']
    tourIndex = (tourIndex + 1) % tour.length
    focusPreset(tour[tourIndex])
    lastTour = t
  }

  if (!paused.value) {
    // 托盘式 PCBA 流动 + 工位停留 + 不良分流
    updateTrays(dt)
    animateStationEffects(dt, t)

    // 输送带边缘流动光带
    for (const light of flowLights) {
      light.position.x += dt * 1.8
      if (light.position.x > 13.5) light.position.x = -13.5
    }

    // AGV 沿路线移动
    const curve = scene.userData.routeCurve
    if (curve) {
      for (const agv of agvs) {
        agv.userData.t = (agv.userData.t + agv.userData.speed) % 1
        const p = curve.getPointAt(agv.userData.t)
        const tan = curve.getTangentAt(agv.userData.t)
        agv.position.copy(p)
        agv.position.y = 0.06
        agv.rotation.y = Math.atan2(tan.x, tan.z)
      }
    }

    // 机械臂缓慢摆动
    for (const robot of robotJoints) {
      const j1 = robot.userData.joint1
      const j2 = robot.userData.joint2
      if (j1) j1.rotation.y = Math.sin(t * 0.35 + robot.userData.phase) * 0.35
      if (j2) j2.rotation.z = Math.sin(t * 0.5 + robot.userData.phase) * 0.28
    }

    // 粒子轻微漂浮
    if (particles) particles.rotation.y = t * 0.005
  }

  if (composer) composer.render()
  if (labelRenderer) labelRenderer.render(scene, camera)
}

onMounted(() => {
  initScene()
  animate()
  nowTimer = setInterval(() => {
    now.value = new Date().toLocaleTimeString('zh-CN', { hour12: false })
  }, 1000)
})

watch(() => props.machines, () => {
  if (!scene) return
  buildMachines()
  buildTrays()
}, { deep: true })

watch(() => props.defects, () => {
  if (!scene) return
  buildTrays()
}, { deep: true })

onBeforeUnmount(() => {
  if (nowTimer) clearInterval(nowTimer)
  cancelAnimationFrame(animationId)
  window.removeEventListener('resize', onResize)
  if (renderer) {
    renderer.domElement.removeEventListener('pointerdown', onPointerDown)
    renderer.dispose()
    renderer.domElement.remove()
  }
  if (labelRenderer) labelRenderer.domElement.remove()
  if (composer) composer.dispose()
  if (scene) {
    scene.traverse(obj => {
      if (obj.geometry) obj.geometry.dispose()
      if (obj.material) {
        if (Array.isArray(obj.material)) obj.material.forEach(m => m.dispose())
        else obj.material.dispose()
      }
    })
  }
})
</script>

<style scoped>
.scene-wrap { height: 640px; }
.scene-wrap.standalone { height: 100vh; }
.hud-top {
  position: absolute; left: 18px; right: 18px; top: 14px;
  display: flex; justify-content: space-between; align-items: flex-start;
  pointer-events: none; z-index: 5;
}
.hud-brand { display: flex; gap: 10px; align-items: center; }
.hud-presets {
  display: flex; gap: 6px; align-items: center; pointer-events: none;
  background: rgba(2, 6, 23, .55); border: 1px solid rgba(34, 211, 238, .18);
  border-radius: 999px; padding: 5px 7px; backdrop-filter: blur(6px);
}
.hud-presets button {
  pointer-events: auto; cursor: pointer; border: 1px solid rgba(34, 211, 238, .22);
  background: rgba(8, 47, 73, .55); color: #a5f3fc; border-radius: 999px;
  padding: 4px 9px; font-size: 10px; white-space: nowrap;
}
.hud-presets button:hover { background: rgba(34, 211, 238, .18); }
.hud-logo {
  width: 34px; height: 34px; border-radius: 10px; display: grid; place-items: center;
  background: linear-gradient(135deg, #22d3ee, #0e7490); color: #04111f; font-weight: 900; font-size: 18px;
  box-shadow: 0 0 18px rgba(34, 211, 238, .45);
}
.hud-title { color: #e6fbff; font-weight: 800; font-size: 15px; letter-spacing: .5px; }
.hud-sub { color: #7dd3fc; font-size: 10px; margin-top: 3px; letter-spacing: .5px; }
.hud-live {
  color: #a5f3fc; font-size: 11px; font-weight: 700; letter-spacing: 1px;
  background: rgba(2, 6, 23, .55); border: 1px solid rgba(34, 211, 238, .28);
  border-radius: 999px; padding: 6px 10px; backdrop-filter: blur(6px);
}
.hud-fullscreen {
  margin-left: 8px; border: 1px solid rgba(34, 211, 238, .35); background: rgba(8, 47, 73, .7);
  color: #a5f3fc; border-radius: 6px; padding: 2px 8px; font-size: 10px; cursor: pointer; pointer-events: auto;
}
.scene-wrap:fullscreen { height: 100vh; width: 100vw; border-radius: 0; }
.scene-wrap::backdrop { background: #020617; }
.live-dot {
  display: inline-block; width: 7px; height: 7px; border-radius: 50%;
  background: #22c55e; margin-right: 6px; box-shadow: 0 0 10px #22c55e;
  animation: pulse 1.5s infinite;
}
@keyframes pulse { 0%, 100% { opacity: 1; } 50% { opacity: .35; } }
.hud-left, .hud-right {
  position: absolute; top: 64px; z-index: 5; pointer-events: none;
  max-height: calc(100% - 78px); overflow-y: auto;
  background: linear-gradient(180deg, rgba(2, 12, 27, .86), rgba(2, 8, 18, .7));
  border: 1px solid rgba(34, 211, 238, .22);
  border-radius: 10px; padding: 10px 12px;
  box-shadow: 0 0 30px rgba(2, 6, 23, .55), inset 0 0 22px rgba(14, 116, 144, .08);
  backdrop-filter: blur(8px);
}
.hud-left { left: 14px; width: 184px; }
.hud-right { right: 14px; width: 236px; }
.hud-panel-title {
  color: #67e8f9; font-size: 11px; font-weight: 800; letter-spacing: 1px;
  padding-bottom: 8px; border-bottom: 1px solid rgba(34, 211, 238, .18);
  display: flex; justify-content: space-between;
}
.hud-panel-title span { color: #94a3b8; font-weight: 400; }
.hud-device {
  display: grid; grid-template-columns: 8px 1fr; column-gap: 8px;
  padding: 7px 4px; border-bottom: 1px solid rgba(148, 163, 184, .1);
  pointer-events: auto; cursor: pointer; border-radius: 6px;
}
.hud-device:hover, .hud-device.active { background: rgba(34, 211, 238, .08); }
.hud-dot { width: 8px; height: 8px; border-radius: 50%; margin-top: 4px; box-shadow: 0 0 8px currentColor; }
.hud-device-name { color: #dbeafe; font-size: 11px; font-weight: 600; }
.hud-device-meta { color: #8193aa; font-size: 10px; grid-column: 2; margin-top: 2px; }
.hud-kpi-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 8px 12px; margin-top: 10px; }
.hud-kpi-label { color: #7c93ad; font-size: 10px; }
.hud-kpi-value { color: #e0faff; font-size: 18px; font-weight: 800; margin-top: 2px; letter-spacing: .5px; }
.hud-kpi-value small { font-size: 10px; color: #67e8f9; margin-left: 2px; }
.hud-kpi-value.danger { color: #fb7185; }
.hud-wo {
  margin-top: 12px; padding-top: 10px; border-top: 1px solid rgba(34, 211, 238, .16);
}
.hud-wo-top { display: flex; justify-content: space-between; color: #cbd5e1; font-size: 10px; gap: 8px; }
.hud-wo-bar { height: 5px; background: rgba(148, 163, 184, .18); border-radius: 99px; overflow: hidden; margin: 7px 0 5px; }
.hud-wo-bar span { display: block; height: 100%; background: linear-gradient(90deg, #22d3ee, #0ea5e9); box-shadow: 0 0 12px #22d3ee; }
.hud-wo-sub { color: #94a3b8; font-size: 10px; }
.hud-sub-section { margin-top: 12px; padding-top: 10px; border-top: 1px solid rgba(34, 211, 238, .16); }
.hud-sub-title { color: #67e8f9; font-size: 10px; font-weight: 700; letter-spacing: .8px; margin-bottom: 7px; }
.hud-trend { width: 100%; height: 46px; display: block; }
.hud-defect-row { display: grid; grid-template-columns: 46px 1fr 16px; gap: 6px; align-items: center; color: #94a3b8; font-size: 10px; margin-top: 5px; }
.hud-defect-row b { color: #e2e8f0; font-size: 10px; text-align: right; }
.hud-bar { height: 4px; background: rgba(148, 163, 184, .16); border-radius: 99px; overflow: hidden; }
.hud-bar i { display: block; height: 100%; background: linear-gradient(90deg, #0ea5e9, #22d3ee); box-shadow: 0 0 8px #22d3ee; }
.hud-alert {
  display: flex; align-items: center; gap: 6px; margin-top: 5px;
  color: #fda4af; font-size: 10px; cursor: pointer; pointer-events: auto;
}
.hud-alert i { width: 6px; height: 6px; border-radius: 50%; background: #ef4444; box-shadow: 0 0 8px #ef4444; }
.hud-alert:hover { color: #fecdd3; }
.hud-bottom-alerts {
  position: absolute; left: 50%; bottom: 12px; transform: translateX(-50%);
  display: flex; align-items: center; gap: 8px; z-index: 6;
  max-width: 66%; overflow: hidden; pointer-events: none;
  background: rgba(2, 6, 23, .72); border: 1px solid rgba(248, 113, 113, .2);
  border-radius: 999px; padding: 5px 10px; backdrop-filter: blur(6px);
  font-size: 10px; white-space: nowrap;
}
.hud-alert-title { color: #94a3b8; font-weight: 700; }
.hud-bottom-alert { display: inline-flex; align-items: center; gap: 4px; }
.hud-bottom-alert i { width: 6px; height: 6px; border-radius: 50%; background: currentColor; box-shadow: 0 0 8px currentColor; }
.hud-bottom-alert.danger { color: #fca5a5; }
.hud-bottom-alert.warn { color: #fcd34d; }
.scene-legend { z-index: 6; }
.legend-route { margin-left: 4px; }
.legend-hint { color: #64748b; margin-left: 8px; }
.legend-line { display: inline-block; width: 18px; height: 2px; background: #22d3ee; box-shadow: 0 0 8px #22d3ee; margin-right: 5px; vertical-align: middle; }
.machine-card { z-index: 8; top: auto; bottom: 52px; left: 50%; right: auto; transform: translateX(-50%); width: 270px; }
.board-card {
  position: absolute; left: 14px; bottom: 54px; z-index: 9;
  width: 292px; padding: 11px 12px; border-radius: 10px;
  background: rgba(2, 6, 23, .91); border: 1px solid rgba(34, 211, 238, .3);
  color: #e2e8f0; font-size: 11px; backdrop-filter: blur(8px);
  box-shadow: 0 8px 30px rgba(0, 0, 0, .35);
}
.board-head { display: flex; justify-content: space-between; align-items: center; color: #67e8f9; font-weight: 700; margin-bottom: 6px; }
.board-head button { background: none; border: none; color: #94a3b8; font-size: 16px; cursor: pointer; pointer-events: auto; }
.board-sn { font-size: 14px; font-weight: 800; color: #e0faff; margin-bottom: 4px; }
.board-meta { color: #94a3b8; margin-top: 3px; }
.board-label { color: #67e8f9; font-size: 10px; font-weight: 700; margin-top: 9px; margin-bottom: 3px; }
.board-row { display: flex; justify-content: space-between; gap: 8px; padding: 3px 0; border-bottom: 1px solid rgba(148, 163, 184, .1); color: #cbd5e1; }
.board-row span:last-child { color: #7dd3fc; text-align: right; }
.board-row .bad { color: #fca5a5; }
@media (max-width: 1100px) {
  .hud-left, .hud-right, .hud-presets { display: none; }
  .scene-wrap { height: 520px; }
}
</style>
