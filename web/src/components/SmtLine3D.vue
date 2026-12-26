<template>
  <div class="scene-wrap">
    <div ref="container" class="scene"></div>
    <div class="scene-legend">
      <span><i class="legend-dot" style="background:#22c55e"></i>运行</span>
      <span><i class="legend-dot" style="background:#f59e0b"></i>待机</span>
      <span><i class="legend-dot" style="background:#ef4444"></i>报警</span>
      <span><i class="legend-dot" style="background:#94a3b8"></i>维修</span>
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
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/addons/controls/OrbitControls.js'
import { CSS2DRenderer, CSS2DObject } from 'three/addons/renderers/CSS2DRenderer.js'

const props = defineProps({
  machines: { type: Array, default: () => [] }
})
const emit = defineEmits(['select'])

const container = ref(null)
const selected = ref(null)

let scene
let camera
let renderer
let labelRenderer
let controls
let raycaster
let pointer
let animationId
let machineGroups = []
let wipBoxes = []

const statusTextMap = {
  RUNNING: '运行',
  ALARM: '报警',
  IDLE: '待机',
  MAINTENANCE: '维修'
}

const statusColor = {
  RUNNING: 0x22c55e,
  ALARM: 0xef4444,
  IDLE: 0xf59e0b,
  MAINTENANCE: 0x94a3b8
}

function statusText(s) {
  return statusTextMap[s] || s || '-'
}

function initScene() {
  const el = container.value
  if (!el) return

  scene = new THREE.Scene()
  scene.background = new THREE.Color(0x0b1220)

  camera = new THREE.PerspectiveCamera(42, el.clientWidth / el.clientHeight, 0.1, 200)
  camera.position.set(0, 11, 19)
  camera.lookAt(0, 1.2, 0)

  renderer = new THREE.WebGLRenderer({ antialias: true })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.setSize(el.clientWidth, el.clientHeight)
  renderer.shadowMap.enabled = true
  renderer.shadowMap.type = THREE.PCFSoftShadowMap
  renderer.domElement.style.display = 'block'
  el.appendChild(renderer.domElement)

  labelRenderer = new CSS2DRenderer()
  labelRenderer.setSize(el.clientWidth, el.clientHeight)
  labelRenderer.domElement.style.position = 'absolute'
  labelRenderer.domElement.style.top = '0'
  labelRenderer.domElement.style.left = '0'
  labelRenderer.domElement.style.pointerEvents = 'none'
  el.appendChild(labelRenderer.domElement)

  controls = new OrbitControls(camera, renderer.domElement)
  controls.target.set(0, 1.2, 0)
  controls.enableDamping = true
  controls.dampingFactor = 0.08
  controls.enablePan = false
  controls.minDistance = 10
  controls.maxDistance = 32
  controls.minPolarAngle = 0.55
  controls.maxPolarAngle = 1.45
  controls.update()

  const hemi = new THREE.HemisphereLight(0xdbeafe, 0x0f172a, 1.4)
  scene.add(hemi)
  const ambient = new THREE.AmbientLight(0xffffff, 0.35)
  scene.add(ambient)
  const dir = new THREE.DirectionalLight(0xffffff, 1.4)
  dir.position.set(-8, 16, 10)
  dir.castShadow = true
  dir.shadow.mapSize.width = 1024
  dir.shadow.mapSize.height = 1024
  dir.shadow.camera.left = -16
  dir.shadow.camera.right = 16
  dir.shadow.camera.top = 12
  dir.shadow.camera.bottom = -12
  scene.add(dir)

  // 地面
  const floor = new THREE.Mesh(
    new THREE.PlaneGeometry(30, 14),
    new THREE.MeshStandardMaterial({ color: 0x0f172a, roughness: 0.95, metalness: 0.05 })
  )
  floor.rotation.x = -Math.PI / 2
  floor.position.y = -0.02
  floor.receiveShadow = true
  scene.add(floor)

  const grid = new THREE.GridHelper(30, 30, 0x1e293b, 0x1e293b)
  grid.position.y = 0.01
  scene.add(grid)

  // 传送带
  const belt = new THREE.Mesh(
    new THREE.BoxGeometry(23, 0.14, 1.15),
    new THREE.MeshStandardMaterial({ color: 0x334155, roughness: 0.7, metalness: 0.3 })
  )
  belt.position.set(0, 0.38, 0)
  belt.castShadow = true
  belt.receiveShadow = true
  scene.add(belt)

  for (const z of [-0.65, 0.65]) {
    const rail = new THREE.Mesh(
      new THREE.BoxGeometry(23, 0.22, 0.08),
      new THREE.MeshStandardMaterial({ color: 0x475569, roughness: 0.5, metalness: 0.5 })
    )
    rail.position.set(0, 0.48, z)
    rail.castShadow = true
    scene.add(rail)
  }

  // 在制品小盒
  const wipGeo = new THREE.BoxGeometry(0.34, 0.12, 0.34)
  const wipMat = new THREE.MeshStandardMaterial({ color: 0x38bdf8, roughness: 0.4, metalness: 0.2 })
  for (let i = 0; i < 7; i++) {
    const b = new THREE.Mesh(wipGeo, wipMat)
    b.position.set(-10 + i * 3.2, 0.53, 0.22)
    b.castShadow = true
    scene.add(b)
    wipBoxes.push(b)
  }

  // 设备由数据驱动创建
  buildMachines()

  raycaster = new THREE.Raycaster()
  pointer = new THREE.Vector2()
  renderer.domElement.addEventListener('pointerdown', onPointerDown)
  window.addEventListener('resize', onResize)
}

function makeLabel(machine, index) {
  const div = document.createElement('div')
  div.className = 'equip-label'
  div.innerHTML = labelHtml(machine)
  const label = new CSS2DObject(div)
  label.position.set(0, 3.0 + (index % 2) * 0.35, 0)
  return { label, el: div }
}

function labelHtml(m) {
  const color = m.status === 'RUNNING' ? '#4ade80' : m.status === 'ALARM' ? '#f87171' : m.status === 'IDLE' ? '#fbbf24' : '#94a3b8'
  return `<div class="equip-name">${m.name || ''}</div>
    <div class="equip-status" style="color:${color}">${statusText(m.status)} · ${Number(m.progress || 0)}%</div>`
}

function buildMachines() {
  for (const old of machineGroups) {
    scene.remove(old)
  }
  machineGroups = []

  for (const m of props.machines || []) {
    const group = new THREE.Group()
    group.position.set(Number(m.x || 0), 0, Number(m.z || 0))
    group.userData.machine = m

    const baseColor = statusColor[m.status] || 0x64748b
    const base = new THREE.Mesh(
      new THREE.BoxGeometry(2.45, 0.16, 1.9),
      new THREE.MeshStandardMaterial({ color: baseColor, roughness: 0.45, metalness: 0.35 })
    )
    base.position.y = 0.09
    base.castShadow = true
    base.receiveShadow = true
    group.add(base)

    const body = new THREE.Mesh(
      new THREE.BoxGeometry(2.0, 1.25, 1.45),
      new THREE.MeshStandardMaterial({ color: 0x475569, roughness: 0.5, metalness: 0.45 })
    )
    body.position.y = 0.82
    body.castShadow = true
    body.receiveShadow = true
    group.add(body)

    const top = new THREE.Mesh(
      new THREE.BoxGeometry(1.5, 0.35, 1.0),
      new THREE.MeshStandardMaterial({ color: 0x64748b, roughness: 0.45, metalness: 0.5 })
    )
    top.position.y = 1.62
    top.castShadow = true
    group.add(top)

    // 控制面板
    const screen = new THREE.Mesh(
      new THREE.BoxGeometry(0.85, 0.42, 0.05),
      new THREE.MeshStandardMaterial({ color: 0x0f172a, emissive: 0x0f766e, emissiveIntensity: 0.8 })
    )
    screen.position.set(0, 1.0, 0.75)
    group.add(screen)

    // 状态灯
    const light = new THREE.Mesh(
      new THREE.SphereGeometry(0.11, 16, 16),
      new THREE.MeshStandardMaterial({ color: baseColor, emissive: baseColor, emissiveIntensity: 0.9 })
    )
    light.position.set(0.72, 1.95, 0.25)
    group.add(light)

    // 料斗 / 顶部机构
    const hopper = new THREE.Mesh(
      new THREE.CylinderGeometry(0.24, 0.36, 0.55, 20),
      new THREE.MeshStandardMaterial({ color: 0x94a3b8, roughness: 0.35, metalness: 0.7 })
    )
    hopper.position.set(-0.45, 2.0, 0)
    hopper.castShadow = true
    group.add(hopper)

    // 机台前的二维码牌
    const qr = new THREE.Mesh(
      new THREE.BoxGeometry(0.36, 0.36, 0.03),
      new THREE.MeshStandardMaterial({ color: 0xe2e8f0 })
    )
    qr.position.set(-0.72, 0.35, 0.78)
    group.add(qr)

    const { label, el } = makeLabel(m, machineGroups.length)
    group.add(label)
    group.userData.labelEl = el
    group.userData.body = body
    group.userData.base = base
    group.userData.light = light

    group.userData.bounding = new THREE.Box3().setFromObject(group)
    scene.add(group)
    machineGroups.push(group)
  }
  updateMachines()
}

function updateMachines() {
  if (!scene) return
  for (const group of machineGroups) {
    const m = props.machines.find(x => x.code === group.userData.machine?.code)
    if (!m) continue
    const color = statusColor[m.status] || 0x64748b
    group.userData.body.material.color.set(0x475569)
    group.userData.base.material.color.set(color)
    group.userData.light.material.color.set(color)
    group.userData.light.material.emissive.set(color)
    group.userData.labelEl.innerHTML = labelHtml(m)
    group.userData.machine = m
  }
  if (selected.value) {
    selected.value = props.machines.find(x => x.code === selected.value.code) || null
  }
}

function onPointerDown(event) {
  const rect = renderer.domElement.getBoundingClientRect()
  pointer.x = ((event.clientX - rect.left) / rect.width) * 2 - 1
  pointer.y = -((event.clientY - rect.top) / rect.height) * 2 + 1
  raycaster.setFromCamera(pointer, camera)
  const hits = raycaster.intersectObjects(machineGroups, true)
  if (hits.length > 0) {
    let obj = hits[0].object
    while (obj && !obj.userData.machine) {
      obj = obj.parent
    }
    if (obj && obj.userData.machine) {
      selected.value = obj.userData.machine
      emit('select', selected.value)
    }
  }
}

function onResize() {
  const el = container.value
  if (!el || !renderer || !labelRenderer) return
  const w = el.clientWidth
  const h = el.clientHeight
  camera.aspect = w / h
  camera.updateProjectionMatrix()
  renderer.setSize(w, h)
  labelRenderer.setSize(w, h)
}

function animate() {
  animationId = requestAnimationFrame(animate)
  if (controls) controls.update()
  // 在制品沿产线缓慢移动
  for (const b of wipBoxes) {
    b.position.x += 0.012
    if (b.position.x > 11) b.position.x = -11
  }
  if (renderer && scene && camera) {
    renderer.render(scene, camera)
    labelRenderer.render(scene, camera)
  }
}

onMounted(() => {
  initScene()
  animate()
})

watch(
  () => props.machines,
  () => {
    if (!scene) return
    buildMachines()
  },
  { deep: true }
)

onBeforeUnmount(() => {
  cancelAnimationFrame(animationId)
  window.removeEventListener('resize', onResize)
  if (renderer) {
    renderer.domElement.removeEventListener('pointerdown', onPointerDown)
    renderer.dispose()
    renderer.domElement.remove()
  }
  if (labelRenderer) {
    labelRenderer.domElement.remove()
  }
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
