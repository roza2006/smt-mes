<template>
  <div ref="wrap" class="scene-wrap">
    <div ref="container" class="scene"></div>

    <div class="hud-top">
      <div class="hud-brand">
        <div class="hud-logo">S</div>
        <div>
          <div class="hud-title">SMT-1 数字化车间</div>
          <div class="hud-sub">PCBA 质量追溯 · 实时态势</div>
        </div>
      </div>
      <div class="hud-live">
        <span class="live-dot"></span> LIVE · {{ now }}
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
      >
        <span class="hud-dot" :style="{ background: statusColorCss(m.status) }"></span>
        <div class="hud-device-name">{{ m.name }}</div>
        <div class="hud-device-meta">{{ statusText(m.status) }} · {{ m.progress || 0 }}%</div>
      </div>
    </div>

    <div class="hud-right">
      <div class="hud-panel-title">核心运行指标</div>
      <div class="hud-kpi-grid">
        <div>
          <div class="hud-kpi-label">计划产量</div>
          <div class="hud-kpi-value">{{ kpis.planQty || 0 }}</div>
        </div>
        <div>
          <div class="hud-kpi-label">已完成</div>
          <div class="hud-kpi-value">{{ kpis.doneQty || 0 }}</div>
        </div>
        <div>
          <div class="hud-kpi-label">平均 FPY</div>
          <div class="hud-kpi-value">{{ kpis.avgFpy || 0 }}<small>%</small></div>
        </div>
        <div>
          <div class="hud-kpi-label">待处理异常</div>
          <div class="hud-kpi-value danger">{{ kpis.openDefects || 0 }}</div>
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
    </div>

    <div class="scene-legend">
      <span><i class="legend-dot" style="background:#22c55e"></i>运行</span>
      <span><i class="legend-dot" style="background:#f59e0b"></i>待机</span>
      <span><i class="legend-dot" style="background:#ef4444"></i>报警</span>
      <span><i class="legend-dot" style="background:#94a3b8"></i>维修</span>
      <span class="legend-route"><i class="legend-line"></i>AGV 路线</span>
    </div>

    <div v-if="selected" class="machine-card">
      <h4>{{ selected.name }}</h4>
      <div class="row"><span>设备编码</span><span>{{ selected.code }}</span></div>
      <div class="row"><span>状态</span><span>{{ statusText(selected.status) }}</span></div>
      <div class="row"><span>当前工单</span><span>{{ selected.currentWorkOrder || '-' }}</span></div>
      <div class="row"><span>工单进度</span><span>{{ selected.progress || 0 }}%</span></div>
      <div class="row"><span>质量报警</span><span>{{ selected.alertCount || 0 }} 条</span></div>
      <el-progress :percentage="Number(selected.progress || 0)" :stroke-width="6" :show-text="false" style="margin-top:8px" />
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

const props = defineProps({
  machines: { type: Array, default: () => [] },
  kpis: { type: Object, default: () => ({}) },
  workOrders: { type: Array, default: () => [] }
})
const emit = defineEmits(['select'])

const container = ref(null)
const wrap = ref(null)
const selected = ref(null)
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
let wipBoxes = []
let agvs = []
let robotJoints = []
let particles

const statusTextMap = { RUNNING: '运行', ALARM: '报警', IDLE: '待机', MAINTENANCE: '维修' }
const statusColorMap = { RUNNING: 0x22c55e, ALARM: 0xef4444, IDLE: 0xf59e0b, MAINTENANCE: 0x94a3b8 }
const statusCssMap = { RUNNING: '#22c55e', ALARM: '#ef4444', IDLE: '#f59e0b', MAINTENANCE: '#94a3b8' }

const activeWorkOrder = computed(() => (props.workOrders || []).find(o => o.status === '生产中') || (props.workOrders || [])[0])

function statusText(s) { return statusTextMap[s] || s || '-' }
function statusColorCss(s) { return statusCssMap[s] || '#94a3b8' }
function percent(row) {
  const plan = Number(row.planQty || 0)
  if (!plan) return 0
  return Math.min(100, Math.round((Number(row.doneQty || 0) / plan) * 100))
}

function selectMachine(m) {
  selected.value = m
  emit('select', m)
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

function initScene() {
  const el = container.value
  if (!el) return

  scene = new THREE.Scene()
  scene.background = new THREE.Color(0x040915)
  scene.fog = new THREE.FogExp2(0x040915, 0.008)

  const aspect = el.clientWidth / el.clientHeight
  const view = 14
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
  controls.enablePan = false
  controls.enableRotate = true
  controls.minAzimuthAngle = -Math.PI / 4
  controls.maxAzimuthAngle = Math.PI / 4
  controls.minPolarAngle = 0.62
  controls.maxPolarAngle = 1.18
  controls.minZoom = 0.72
  controls.maxZoom = 1.55
  controls.update()

  // 后处理：Bloom 是霓虹质感的关键
  composer = new EffectComposer(renderer)
  composer.setPixelRatio(Math.min(window.devicePixelRatio, 1.5))
  composer.setSize(el.clientWidth, el.clientHeight)
  composer.addPass(new RenderPass(scene, camera))
  bloomPass = new UnrealBloomPass(new THREE.Vector2(el.clientWidth, el.clientHeight), 0.72, 0.55, 0.18)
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
  buildRobots()
  buildMachines()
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
  const z = -1.35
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

  // 在制品：沿传送带循环
  const wipGeo = new RoundedBoxGeometry(0.42, 0.14, 0.34, 2, 0.03)
  const wipMat = new THREE.MeshStandardMaterial({ color: 0x38bdf8, metalness: 0.3, roughness: 0.35, emissive: 0x0e7490, emissiveIntensity: 0.5 })
  for (let i = 0; i < 9; i++) {
    const b = new THREE.Mesh(wipGeo, wipMat)
    b.position.set(-12.5 + i * 2.9, 0.58, z + 0.12)
    b.castShadow = true
    b.userData.offset = i * 2.9
    scene.add(b)
    wipBoxes.push(b)
  }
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

function buildMachines() {
  for (const old of machineGroups) scene.remove(old)
  machineGroups = []

  const list = props.machines || []
  list.forEach((m, index) => {
    const g = new THREE.Group()
    g.position.set(Number(m.x || 0), 0, Number(m.z || 0))
    g.userData.machine = m

    const statusColor = statusColorMap[m.status] || 0x64748b

    // 底座发光边
    const base = new THREE.Mesh(
      new RoundedBoxGeometry(2.65, 0.2, 2.0, 2, 0.06),
      new THREE.MeshStandardMaterial({ color: statusColor, metalness: 0.6, roughness: 0.3, emissive: statusColor, emissiveIntensity: 0.35 })
    )
    base.position.y = 0.1
    base.castShadow = true
    base.receiveShadow = true
    g.add(base)

    // 机身
    const body = new THREE.Mesh(
      new RoundedBoxGeometry(2.15, 1.35, 1.55, 2, 0.07),
      new THREE.MeshStandardMaterial({ color: 0x26384d, metalness: 0.65, roughness: 0.35 })
    )
    body.position.y = 0.9
    body.castShadow = true
    body.receiveShadow = true
    g.add(body)

    // 顶部机构
    const top = new THREE.Mesh(
      new RoundedBoxGeometry(1.55, 0.38, 1.1, 2, 0.06),
      new THREE.MeshStandardMaterial({ color: 0x3b526b, metalness: 0.7, roughness: 0.3 })
    )
    top.position.y = 1.78
    top.castShadow = true
    g.add(top)

    // 控制面板
    const screen = box(0.92, 0.45, 0.06, 0x06121f, 0, 1.16, 0.8, { metalness: 0.2, roughness: 0.2, emissive: 0x0e7490, emissiveIntensity: 0.9 })
    g.add(screen)

    // 状态灯
    const light = new THREE.Mesh(
      new THREE.SphereGeometry(0.12, 16, 16),
      new THREE.MeshStandardMaterial({ color: statusColor, emissive: statusColor, emissiveIntensity: 1.6 })
    )
    light.position.set(0.78, 2.08, 0.25)
    g.add(light)

    // 料斗 / 顶部机构
    const hopper = new THREE.Mesh(
      new THREE.CylinderGeometry(0.24, 0.38, 0.62, 20),
      new THREE.MeshStandardMaterial({ color: 0x94a3b8, metalness: 0.8, roughness: 0.25 })
    )
    hopper.position.set(-0.48, 2.17, 0)
    hopper.castShadow = true
    g.add(hopper)

    // 侧面管线
    for (const dz of [-0.5, 0.5]) {
      const pipe = new THREE.Mesh(
        new THREE.CylinderGeometry(0.045, 0.045, 1.5, 8),
        new THREE.MeshStandardMaterial({ color: 0x64748b, metalness: 0.9, roughness: 0.2 })
      )
      pipe.rotation.z = Math.PI / 2
      pipe.position.set(0.9, 0.5, dz)
      g.add(pipe)
    }

    // 机台前二维码牌
    const qr = box(0.36, 0.36, 0.04, 0xe2e8f0, -0.72, 0.42, 0.83, { metalness: 0.1, roughness: 0.3 })
    g.add(qr)

    // 设备顶部发光条
    const strip = new THREE.Mesh(
      new THREE.BoxGeometry(1.8, 0.03, 0.03),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee })
    )
    strip.position.set(0, 2.02, 0.82)
    g.add(strip)

    // 扩展底座：带状态色的安全框
    const ring = new THREE.Mesh(
      new THREE.RingGeometry(1.5, 1.58, 40),
      new THREE.MeshBasicMaterial({ color: statusColor, side: THREE.DoubleSide, transparent: true, opacity: 0.8 })
    )
    ring.rotation.x = -Math.PI / 2
    ring.position.y = 0.03
    g.add(ring)

    const div = document.createElement('div')
    div.className = 'equip-label'
    div.innerHTML = labelHtml(m)
    const label = new CSS2DObject(div)
    label.position.set(0, 3.02 + (index % 2) * 0.28, 0)
    g.add(label)

    g.userData.body = body
    g.userData.base = base
    g.userData.light = light
    g.userData.strip = strip
    g.userData.ring = ring
    g.userData.labelEl = div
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
}

function buildAgvs() {
  const curve = scene.userData.routeCurve
  if (!curve) return
  for (let i = 0; i < 2; i++) {
    const g = new THREE.Group()
    const body = box(1.15, 0.28, 0.78, 0x0f172a, 0, 0.28, 0, { rounded: true, radius: 0.05, metalness: 0.7, roughness: 0.25 })
    g.add(body)
    const top = box(0.75, 0.14, 0.52, 0x0e7490, 0, 0.49, 0, { rounded: true, radius: 0.04, emissive: 0x22d3ee, emissiveIntensity: 0.7 })
    g.add(top)
    for (const wx of [-0.35, 0.35]) {
      for (const wz of [-0.42, 0.42]) {
        const wheel = new THREE.Mesh(
          new THREE.CylinderGeometry(0.12, 0.12, 0.12, 12),
          new THREE.MeshStandardMaterial({ color: 0x111827, metalness: 0.6, roughness: 0.4 })
        )
        wheel.rotation.x = Math.PI / 2
        wheel.position.set(wx, 0.12, wz)
        g.add(wheel)
      }
    }
    const beacon = new THREE.Mesh(
      new THREE.SphereGeometry(0.08, 12, 12),
      new THREE.MeshBasicMaterial({ color: i === 0 ? 0x22d3ee : 0xf59e0b })
    )
    beacon.position.set(0, 0.62, 0)
    g.add(beacon)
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
  const rect = renderer.domElement.getBoundingClientRect()
  pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  raycaster.setFromCamera(pointer, camera)
  const hits = raycaster.intersectObjects(machineGroups, true)
  if (hits.length > 0) {
    let obj = hits[0].object
    while (obj && !obj.userData.machine) obj = obj.parent
    if (obj && obj.userData.machine) {
      selectMachine(obj.userData.machine)
    }
  }
}

function onResize() {
  const el = container.value
  if (!el || !renderer || !labelRenderer || !camera) return
  const w = el.clientWidth
  const h = el.clientHeight
  const aspect = w / h
  const view = 14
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

  if (controls) controls.update()

  // 传送带在制品
  for (const b of wipBoxes) {
    b.position.x += dt * 0.55
    if (b.position.x > 13.5) b.position.x = -13.5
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
.hud-top {
  position: absolute; left: 18px; right: 18px; top: 14px;
  display: flex; justify-content: space-between; align-items: flex-start;
  pointer-events: none; z-index: 5;
}
.hud-brand { display: flex; gap: 10px; align-items: center; }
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
.scene-legend { z-index: 6; }
.legend-route { margin-left: 4px; }
.legend-line { display: inline-block; width: 18px; height: 2px; background: #22d3ee; box-shadow: 0 0 8px #22d3ee; margin-right: 5px; vertical-align: middle; }
.machine-card { z-index: 8; top: auto; bottom: 52px; left: 50%; right: auto; transform: translateX(-50%); width: 270px; }
@media (max-width: 1100px) {
  .hud-left, .hud-right { display: none; }
  .scene-wrap { height: 520px; }
}
</style>
