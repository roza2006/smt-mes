<template>
  <div class="landing" :class="{ 'reveal-ready': revealReady }">
    <!-- 悬浮胶囊导航 -->
    <header class="site-header" :class="{ 'is-scrolled': scrolled }">
      <div class="nav-wrap">
        <a href="#top" class="nav-brand" aria-label="SMT MES 首页" @click.prevent="go('top')">
          <span class="brand-glyph">S</span>
          <span class="brand-word">SMT MES</span>
        </a>

        <nav ref="navPillRef" class="nav-pill" aria-label="主导航" @mouseleave="onNavLeave">
          <span class="nav-indicator" :style="navIndicatorStyle" aria-hidden="true"></span>
          <a
            v-for="item in navItems"
            :key="item.id"
            :href="'#' + item.id"
            :data-id="item.id"
            class="nav-link"
            :class="{ active: activeSection === item.id }"
            @mouseenter="onNavHover(item.id)"
            @click.prevent="go(item.id)"
          >{{ item.label }}</a>
        </nav>

        <div class="nav-actions">
          <button type="button" class="nav-btn nav-btn-ghost" @click="openLogin">登录</button>
          <button type="button" class="nav-btn nav-btn-solid" @click="openLogin">立即体验</button>
        </div>
      </div>
    </header>

    <main>
      <!-- Hero -->
      <section
        id="top"
        ref="heroRef"
        class="hero"
        @pointermove="onHeroPointerMove"
        @pointerleave="onHeroPointerLeave"
      >
        <div class="hero-grid"></div>
        <div class="hero-aurora"></div>
        <div ref="heroSpotRef" class="hero-spot" aria-hidden="true"></div>

        <div class="hero-inner">
          <div class="hero-copy">
            <div class="hero-kicker"><span class="kicker-line"></span>SMT / PCBA 数字化车间</div>
            <h1>让每一块板<br /><span class="accent">都有迹可循</span></h1>
            <p class="hero-desc">
              一物一码追溯、首件锁定、缺陷闭环与 3D 数字孪生，
              把车间质量数据放在同一张图上。
            </p>

            <div class="hero-actions">
              <button type="button" class="hero-cta hero-cta-primary" @click="openLogin">
                立即体验 <span class="cta-arrow">→</span>
              </button>
              <a href="#capabilities" class="hero-cta hero-cta-ghost" @click.prevent="go('capabilities')">
                了解核心能力 <span class="cta-arrow">↓</span>
              </a>
            </div>

            <div class="hero-meta">
              <span>7 台 SMT 设备</span>
              <span>6 道核心工序</span>
              <span>1 物 1 码全链路追溯</span>
            </div>
          </div>

          <div ref="heroVisualRef" class="hero-visual">
            <div class="visual-shell">
              <div class="visual-inner">
                <img :src="twinImg" alt="SMT 车间 3D 数字孪生实时态势" />
              </div>
            </div>

            <div class="float-chip chip-live">
              <span class="pulse"></span>
              <span>SMT-1 · LIVE</span>
            </div>
            <div class="float-chip chip-fpy">
              <span class="chip-kicker">平均 FPY</span>
              <span class="chip-value">97.35<span>%</span></span>
              <span class="chip-note">实时联动</span>
            </div>
          </div>
        </div>

        <button type="button" class="hero-scroll" aria-label="向下滚动" @click="go('capabilities')">
          <span>SCROLL</span>
          <i></i>
        </button>
      </section>

      <!-- 核心能力 -->
      <section id="capabilities" class="section capabilities">
        <div class="section-inner">
          <div class="section-head center reveal">
            <div class="section-label">
              <span class="label-idx">01</span><i></i><span>CAPABILITIES</span>
            </div>
            <h2 class="section-title">核心能力</h2>
            <p class="section-sub">
              从锡膏印刷到功能测试，六道工序 × 一个平台，把生产执行与质量闭环连成一张图。
            </p>
          </div>

          <div class="cap-tabs-wrap reveal">
            <div ref="capTabsRef" class="cap-tabs" role="tablist" aria-label="核心能力">
              <span class="cap-indicator" :style="capIndicatorStyle" aria-hidden="true"></span>
              <button
                v-for="cap in capabilities"
                :key="cap.id"
                type="button"
                role="tab"
                :data-id="cap.id"
                class="cap-tab"
                :class="{ active: activeCap === cap.id }"
                :aria-selected="activeCap === cap.id"
                @click="selectCap(cap.id)"
              >{{ cap.label }}</button>
            </div>
          </div>

          <transition name="cap-swap" mode="out-in">
            <div class="cap-panel" :key="activeCapData.id">
              <div class="cap-copy">
                <div class="cap-index">CAPABILITY {{ activeCapData.index }} / 04</div>
                <h3>{{ activeCapData.title }}</h3>
                <p>{{ activeCapData.desc }}</p>
                <ul class="cap-list">
                  <li v-for="point in activeCapData.points" :key="point">{{ point }}</li>
                </ul>
                <button type="button" class="text-link" @click="openLogin">
                  进入系统体验 <span>→</span>
                </button>
              </div>

              <div class="cap-visual">
                <img
                  v-if="failedCap !== activeCapData.id"
                  :src="activeCapData.image"
                  :alt="activeCapData.label"
                  @error="onCapImageError"
                />
                <div v-else class="cap-fallback">
                  <span class="cap-fallback-icon">◈</span>
                  <strong>{{ activeCapData.label }}</strong>
                  <p>界面预览加载失败，点击“进入系统体验”查看实时页面</p>
                </div>
              </div>
            </div>
          </transition>
        </div>
      </section>

      <!-- 工艺流程 -->
      <section id="line" class="section process">
        <div class="section-inner">
          <div class="split-head reveal">
            <div>
              <div class="section-label">
                <span class="label-idx">02</span><i></i><span>PROCESS</span>
              </div>
              <h2 class="section-title">六道工序，一物一码</h2>
            </div>
            <p class="split-desc">
              每块 PCBA 都有唯一板码，过站、物料、设备、人员与检验记录自动沉淀。
            </p>
          </div>

          <ol class="steps">
            <li
              v-for="(step, index) in steps"
              :key="step.name"
              class="step reveal"
              :style="{ transitionDelay: (index * 60) + 'ms' }"
            >
              <span class="step-no">{{ String(index + 1).padStart(2, '0') }}</span>
              <h3 class="step-name">{{ step.name }}</h3>
              <p class="step-desc">{{ step.desc }}</p>
            </li>
          </ol>
        </div>
      </section>

      <!-- 3D 数字孪生 -->
      <section id="twin" class="section twin-section">
        <div class="section-inner">
          <div class="section-head center reveal">
            <div class="section-label">
              <span class="label-idx">03</span><i></i><span>DIGITAL TWIN</span>
            </div>
            <h2 class="section-title">3D 数字孪生，不止于好看</h2>
            <p class="section-sub">
              点击托盘或不良板 SN 标签，就能直接看到这块板的状态、物料批次与最近工序。
            </p>
          </div>

          <div class="twin-frame reveal">
            <img :src="twinBoardImg" alt="点击托盘查看 PCBA 全链路追溯" />
          </div>

          <div class="twin-points">
            <div
              v-for="(item, index) in twinPoints"
              :key="item.title"
              class="twin-point reveal"
              :style="{ transitionDelay: (index * 70) + 'ms' }"
            >
              <span class="twin-point-no">{{ item.no }}</span>
              <strong>{{ item.title }}</strong>
              <p>{{ item.desc }}</p>
            </div>
          </div>
        </div>
      </section>

      <!-- 关于项目 -->
      <section id="about" class="section about">
        <div class="section-inner">
          <div class="about-grid">
            <div class="about-copy reveal">
              <div class="section-label">
                <span class="label-idx">04</span><i></i><span>ABOUT</span>
              </div>
              <h2 class="section-title">关于项目</h2>
              <p class="about-lead">
                以质量追溯为交付形态，<br />以 MES 生产执行为数据内核，<br />以 3D 车间总览为视觉亮点。
              </p>
              <p class="about-text">
                242 班物联网应用系统实践 2 课程项目。面向 SMT / PCBA 电子装配车间，
                覆盖工单执行、工艺路线、质量追溯、批次召回、防错执行、质量管理与工人绩效。
              </p>
            </div>

            <div class="about-stats">
              <div
                v-for="(stat, index) in stats"
                :key="stat.label"
                class="stat reveal"
                :style="{ transitionDelay: (index * 60) + 'ms' }"
              >
                <span class="stat-kicker">{{ stat.en }}</span>
                <div class="stat-value">{{ stat.value }}<span>{{ stat.unit }}</span></div>
                <div class="stat-label">{{ stat.label }}</div>
              </div>
            </div>
          </div>

          <div class="stack-row reveal">
            <span class="stack-label">STACK · 技术架构</span>
            <div class="stack-chips">
              <span v-for="tech in techStack" :key="tech" class="stack-chip">{{ tech }}</span>
            </div>
          </div>
        </div>
      </section>

      <!-- CTA -->
      <section class="cta-section">
        <div class="cta-inner reveal">
          <div class="section-label center">
            <span class="label-idx">05</span><i></i><span>GET STARTED</span>
          </div>
          <h2>把车间质量数据<br />放在同一张图上</h2>
          <p>登录即可进入完整演示环境，体验质量追溯、防错执行、质量分析与 3D 数字孪生。</p>
          <div class="cta-actions">
            <button type="button" class="hero-cta hero-cta-primary" @click="openLogin">
              登录管理端 <span class="cta-arrow">→</span>
            </button>
            <button type="button" class="hero-cta hero-cta-ghost" @click="openLogin">
              查看演示账号 <span class="cta-arrow">→</span>
            </button>
          </div>
        </div>
      </section>
    </main>

    <footer class="site-footer">
      <div class="footer-inner">
        <div class="footer-brand">
          <span class="brand-glyph">S</span>
          <div class="footer-brand-text">
            <strong>SMT MES</strong>
            <span>质量追溯平台</span>
          </div>
        </div>
        <nav class="footer-links" aria-label="页脚导航">
          <a
            v-for="item in navItems"
            :key="'footer-' + item.id"
            :href="'#' + item.id"
            @click.prevent="go(item.id)"
          >{{ item.label }}</a>
        </nav>
        <div class="footer-meta">
          本地演示环境 · MySQL 3309 / API 8090 / Web 5180<br />
          © 2026 SMT MES · 课程项目演示
        </div>
      </div>
    </footer>

    <!-- 登录弹窗 -->
    <transition name="modal">
      <div v-if="showLogin" class="login-overlay" @click.self="closeLogin">
        <section class="login-modal" role="dialog" aria-modal="true" aria-label="登录管理端">
          <aside class="modal-aside">
            <div class="aside-brand">
              <span class="brand-glyph">S</span>
              <span class="aside-brand-text">
                <strong>SMT MES</strong>
                <span>QUALITY TRACEABILITY</span>
              </span>
            </div>

            <div class="aside-body">
              <div class="aside-eyebrow">SMT / PCBA 数字化车间</div>
              <h3>让每一块板<br /><span>都有迹可循</span></h3>
              <p>一物一码追溯、首件锁定、缺陷闭环与 3D 数字孪生，把车间质量数据放在同一张图上。</p>
            </div>

            <ul class="aside-points">
              <li v-for="(item, index) in asidePoints" :key="item">
                <span class="aside-no">{{ String(index + 1).padStart(2, '0') }}</span>
                <span>{{ item }}</span>
              </li>
            </ul>

            <div class="aside-foot">
              <span class="aside-dot"></span>
              本地演示环境 · MySQL 3309 / API 8090 / Web 5180
            </div>
          </aside>

          <div class="modal-main">
            <button type="button" class="modal-close" aria-label="关闭登录弹窗" @click="closeLogin">×</button>

            <div class="mobile-brand">
              <span class="brand-glyph">S</span>
              <span class="mobile-brand-text">
                <strong>SMT MES</strong>
                <span>质量追溯平台</span>
              </span>
            </div>

            <div class="modal-head">
              <span class="modal-eyebrow">MES WORKSPACE</span>
              <h2>登录管理端</h2>
              <p>使用账号或员工工号进入系统</p>
            </div>

            <el-form label-position="top" @submit.prevent="submit">
              <el-form-item label="账号 / 工号">
                <el-input
                  v-model="username"
                  size="large"
                  placeholder="如 admin、W001"
                  autocomplete="username"
                  @keyup.enter="submit"
                />
              </el-form-item>
              <el-form-item label="密码">
                <el-input
                  v-model="password"
                  type="password"
                  show-password
                  size="large"
                  placeholder="请输入密码"
                  autocomplete="current-password"
                  @keyup.enter="submit"
                />
              </el-form-item>

              <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" class="login-error" />

              <div class="agree" :class="{ 'has-error': agreeError }">
                <label class="agree-check" aria-label="同意用户协议与隐私政策">
                  <input v-model="agreed" type="checkbox" class="agree-input" @change="agreeError = ''" />
                  <span class="agree-box" aria-hidden="true"></span>
                </label>
                <span class="agree-text">
                  我已阅读并同意
                  <button type="button" class="doc-link" @click="openDoc('user')">《用户协议》</button>
                  与
                  <button type="button" class="doc-link" @click="openDoc('privacy')">《隐私政策》</button>
                </span>
              </div>
              <div v-if="agreeError" class="agree-error">{{ agreeError }}</div>

              <button type="button" class="login-submit" :disabled="loading" @click="submit">
                {{ loading ? '登录中...' : '进入系统' }}
              </button>
            </el-form>

            <div class="demo-box">
              <div class="demo-head">
                <span>演示账号</span>
                <span class="demo-tip">点击可填入</span>
              </div>
              <button v-for="a in accounts" :key="a.username" type="button" class="demo-row" @click="fill(a)">
                <span class="demo-role">{{ a.role }}</span>
                <code>{{ a.username }} / {{ a.password }}</code>
              </button>
            </div>

            <div class="login-foot">
              登录状态保存在当前浏览器；重置演示数据不会清空登录账号。
            </div>
          </div>
        </section>

        <transition name="doc">
          <div v-if="docType" class="doc-overlay" @click.self="closeDoc">
            <section class="doc-panel" role="dialog" aria-modal="true" :aria-label="docData.title">
              <div class="doc-head">
                <div>
                  <span class="doc-eyebrow">LEGAL DOCUMENT</span>
                  <h3 class="doc-title">{{ docData.title }}</h3>
                  <div class="doc-sub">{{ docData.subtitle }}</div>
                </div>
                <button type="button" class="doc-close" aria-label="关闭协议" @click="closeDoc">×</button>
              </div>
              <div class="doc-body">
                <section v-for="section in docData.sections" :key="section.title" class="doc-section">
                  <h4>{{ section.title }}</h4>
                  <p v-for="(paragraph, index) in section.paragraphs" :key="index">{{ paragraph }}</p>
                </section>
              </div>
              <div class="doc-foot">
                <button type="button" class="doc-btn doc-btn-ghost" @click="closeDoc">关闭</button>
                <button type="button" class="doc-btn doc-btn-primary" @click="agreeDoc">我已阅读并同意</button>
              </div>
            </section>
          </div>
        </transition>
      </div>
    </transition>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import api from '../api'
import { setAuth } from '../auth'
import twinImg from '../assets/images/twin.png'
import twinBoardImg from '../assets/images/twin_board.png'
import traceImg from '../assets/images/trace.png'
import processImg from '../assets/images/page_process.png'
import qualityImg from '../assets/images/quality.png'
import dashboardImg from '../assets/images/dashboard.png'

const navItems = [
  { id: 'top', label: '首页' },
  { id: 'capabilities', label: '核心能力' },
  { id: 'line', label: '工艺流程' },
  { id: 'twin', label: '3D 数字孪生' },
  { id: 'about', label: '关于项目' }
]

const capabilities = [
  {
    id: 'trace',
    index: '01',
    label: '质量追溯',
    title: '一物一码，正反向全链路追溯',
    desc: '从一块板码出发，正查工艺、物料、设备、人员与检验记录；从一批料盘反向召回全部受影响 PCBA，质量责任清晰到站、到人、到料。',
    points: [
      '单板码正反向追溯，工艺、物料、设备、人员、检验记录完整留痕',
      '批次召回：给定料盘批次，反查所有受影响 PCBA',
      '缺陷上报、返修、复检与放行自动写入追溯事件'
    ],
    image: traceImg
  },
  {
    id: 'process',
    index: '02',
    label: '防错执行',
    title: '上料防错与首件锁定，把问题拦在批量生产之前',
    desc: 'BOM 应配料盘与实际料盘逐一核对，不通过自动留痕；首件检验合格才允许进入批量生产，不合格直接锁定工单。',
    points: [
      '应配料盘 vs 实际料盘核对，防止错料、漏料',
      '首件合格才允许批量生产，不合格锁定工单',
      '工单报工、上料核对、首件检验全过程可追溯'
    ],
    image: processImg
  },
  {
    id: 'quality',
    index: '03',
    label: '质量分析',
    title: '缺陷帕累托与 FPY 趋势，质量波动看得见',
    desc: '缺陷分类、工单 FPY、检验合格率与回流焊峰值温度趋势集中分析，并支持工艺参数 Cp/Cpk，让改进有数据依据。',
    points: [
      '缺陷帕累托、工单 FPY、检验合格率趋势分析',
      '回流焊峰值温度趋势与规格上下限',
      '炉温工艺参数 SPC 与 Cp/Cpk 过程能力评估'
    ],
    image: qualityImg
  },
  {
    id: 'twin',
    index: '04',
    label: '数字孪生',
    title: '3D 车间总览，实时态势一屏掌握',
    desc: '7 台 SMT 设备按类型分型建模，AGV、传送带、托盘与返修支路动态运行；点击托盘即可查看该板的全链路追溯。',
    points: [
      '7 台 SMT 设备按类型分型建模，状态实时呈现',
      'AOI 不合格自动分流返修支路，返修后回主线复检',
      '点击托盘或 SN 标签，直接查看单板追溯信息'
    ],
    image: dashboardImg
  }
]

const steps = [
  { name: '锡膏印刷', desc: '钢网、锡膏批次绑定，记录印刷参数与首件结果' },
  { name: 'SPI 检测', desc: '锡膏厚度与偏移检测，异常自动拦截' },
  { name: '贴片', desc: 'BOM 应配料盘与实际料盘核对，上料防错' },
  { name: '回流焊', desc: '炉温曲线与峰值温度采集，SPC 过程能力分析' },
  { name: 'AOI 检测', desc: '自动光学检测，不良自动进入返修支路' },
  { name: '功能测试', desc: 'FCT 功能验证，合格放行并计入完成数量' }
]

const twinPoints = [
  {
    no: '01',
    title: '7 台设备 · 分型建模',
    desc: '印刷机、SPI、贴片机、回流焊、AOI、FCT 按类型建模，设备状态与告警实时呈现。'
  },
  {
    no: '02',
    title: '返修闭环',
    desc: 'AOI 不合格自动分流到返修支路，返修后恢复并回到主线复检。'
  },
  {
    no: '03',
    title: '点击追溯',
    desc: '点击托盘或不良板 SN 标签，直接弹出状态、物料批次与最近工序记录。'
  }
]

const stats = [
  { en: 'EQUIPMENT', value: '7', unit: '台', label: 'SMT 设备' },
  { en: 'PROCESSES', value: '6', unit: '道', label: '核心工序' },
  { en: 'DEMO PCBA', value: '20', unit: '块', label: '演示 PCBA' },
  { en: 'PARAMETERS', value: '60', unit: '条', label: '回流焊工艺参数' }
]

const techStack = [
  'Vue 3', 'Vite', 'Element Plus', 'ECharts', 'Three.js',
  'Spring Boot 3.5', 'MyBatis', 'MySQL 8', '微信小程序', 'SSE 实时刷新'
]

const activeCap = ref('trace')
const activeCapData = computed(() => capabilities.find((cap) => cap.id === activeCap.value) || capabilities[0])

const scrolled = ref(false)
const activeSection = ref('top')
const showLogin = ref(false)
const revealReady = ref(false)
const failedCap = ref('')

const navPillRef = ref(null)
const capTabsRef = ref(null)
const heroRef = ref(null)
const heroSpotRef = ref(null)
const heroVisualRef = ref(null)
const navHoverId = ref('')

const navIndicator = reactive({ x: 0, width: 0, opacity: 0 })
const capIndicator = reactive({ x: 0, y: 0, width: 0, opacity: 0 })

const navIndicatorStyle = computed(() => ({
  transform: `translate3d(${navIndicator.x}px, 0, 0)`,
  width: `${navIndicator.width}px`,
  opacity: navIndicator.opacity
}))

const capIndicatorStyle = computed(() => ({
  transform: `translate3d(${capIndicator.x}px, ${capIndicator.y}px, 0)`,
  width: `${capIndicator.width}px`,
  opacity: capIndicator.opacity
}))

const username = ref('')
const password = ref('')
const loading = ref(false)
const error = ref('')
const agreed = ref(false)
const agreeError = ref('')
const docType = ref('')

const accounts = [
  { role: '管理员', username: 'admin', password: 'admin123' },
  { role: '操作工', username: 'W001', password: '123456' },
  { role: '质检员', username: 'W004', password: '123456' }
]

const asidePoints = [
  '质量追溯 · 正反向全链路',
  '防错执行 · 上料 / 首件锁定',
  '质量分析 · FPY / 帕累托 / SPC',
  '数字孪生 · 实时车间态势'
]

const docs = {
  user: {
    title: '用户协议',
    subtitle: 'SMT MES 质量追溯与质量分析平台 · 最后更新：2026 年 12 月',
    sections: [
      {
        title: '一、服务说明',
        paragraphs: [
          '本系统是面向 SMT / PCBA 电子装配车间的 MES 质量追溯与质量分析演示平台，用于课程实践与功能演示。系统内的工单、设备、物料、板码、缺陷及人员数据均为演示数据，不构成任何生产或质量决策依据。'
        ]
      },
      {
        title: '二、账号与安全',
        paragraphs: [
          '您应使用管理员分配的账号或员工工号登录，并妥善保管密码。请勿将账号借给他人使用；因个人保管不善造成的操作记录或数据变更，由账号使用人承担相应责任。'
        ]
      },
      {
        title: '三、使用规范',
        paragraphs: [
          '使用本系统时应遵守课堂纪律与实验室管理规定，不得恶意删除、篡改演示数据，不得尝试绕过权限控制或影响系统正常运行。'
        ]
      },
      {
        title: '四、权限说明',
        paragraphs: [
          '系统按管理员、质检员、操作工设置角色与菜单权限，不同角色可执行的操作以系统实际授权为准。管理员可新增、停用账号并重置密码。'
        ]
      },
      {
        title: '五、变更与终止',
        paragraphs: [
          '本系统为课程项目，功能与条款可能随开发进度更新；如需停止演示，管理员可停用账号或重置演示数据。',
          '登录即表示您已阅读并理解本协议；如不同意，请不要登录使用。'
        ]
      }
    ]
  },
  privacy: {
    title: '隐私政策',
    subtitle: 'SMT MES 质量追溯与质量分析平台 · 最后更新：2026 年 12 月',
    sections: [
      {
        title: '一、我们收集的信息',
        paragraphs: [
          '为完成登录与现场业务记录，系统会保存账号、员工工号、角色、登录令牌，以及您在使用过程中提交的操作记录（如报工、检验、缺陷、返修、上料核对等）和上传的缺陷照片。'
        ]
      },
      {
        title: '二、信息使用目的',
        paragraphs: [
          '上述信息仅用于身份识别、权限校验、生产执行与质量追溯展示，以及课程项目的功能演示。'
        ]
      },
      {
        title: '三、存储与保护',
        paragraphs: [
          '本系统采用本地部署，数据保存在本地 MySQL 数据库与 uploads 目录中；密码使用 PBKDF2 哈希保存，登录令牌使用 JWT 并设置有效期。'
        ]
      },
      {
        title: '四、共享与披露',
        paragraphs: [
          '除课程演示与指导教师验收需要外，本系统不会向第三方提供、出售或公开您的信息。'
        ]
      },
      {
        title: '五、用户权利',
        paragraphs: [
          '您可以在“用户管理”中由管理员修改账号信息、重置密码或停用账号；登录后可退出并清除当前浏览器中的登录状态。'
        ]
      },
      {
        title: '六、联系我们',
        paragraphs: [
          '本系统为课程项目，如对数据处理有疑问，请联系项目小组成员或指导教师。'
        ]
      }
    ]
  }
}

const docData = computed(() => docs[docType.value] || null)

let observer = null

function onScroll() {
  scrolled.value = window.scrollY > 16
  let current = 'top'
  for (const item of navItems) {
    const el = document.getElementById(item.id)
    if (el && el.getBoundingClientRect().top <= 170) current = item.id
  }
  activeSection.value = current
}

function go(id) {
  if (id === 'top') {
    window.scrollTo({ top: 0, behavior: 'smooth' })
    return
  }
  const el = document.getElementById(id)
  if (!el) return
  const top = el.getBoundingClientRect().top + window.scrollY - 88
  window.scrollTo({ top: Math.max(top, 0), behavior: 'smooth' })
}

/* ---------- 导航 / Tab 的滑动高亮 ---------- */
function syncNavIndicator(id) {
  const pill = navPillRef.value
  if (!pill) return
  const link = pill.querySelector(`.nav-link[data-id="${id}"]`)
  if (!link) {
    navIndicator.opacity = 0
    return
  }
  navIndicator.x = link.offsetLeft
  navIndicator.width = link.offsetWidth
  navIndicator.opacity = 1
}

function onNavHover(id) {
  navHoverId.value = id
  syncNavIndicator(id)
}

function onNavLeave() {
  navHoverId.value = ''
  syncNavIndicator(activeSection.value)
}

function syncCapIndicator(id) {
  const wrap = capTabsRef.value
  if (!wrap) return
  const btn = wrap.querySelector(`.cap-tab[data-id="${id}"]`)
  if (!btn) {
    capIndicator.opacity = 0
    return
  }
  capIndicator.x = btn.offsetLeft
  capIndicator.y = btn.offsetTop
  capIndicator.width = btn.offsetWidth
  capIndicator.opacity = 1
}

function selectCap(id) {
  if (activeCap.value === id) {
    failedCap.value = ''
    return
  }
  activeCap.value = id
  failedCap.value = ''
}

function onCapImageError() {
  failedCap.value = activeCap.value
}

function onResize() {
  syncNavIndicator(navHoverId.value || activeSection.value)
  syncCapIndicator(activeCap.value)
}

watch(activeSection, (id) => {
  if (!navHoverId.value) nextTick(() => syncNavIndicator(id))
})

watch(activeCap, (id) => {
  nextTick(() => syncCapIndicator(id))
})

/* ---------- Hero 跟随鼠标的光斑与视差 ---------- */
let pointerRaf = 0
const pointerNow = { x: 0.5, y: 0.5 }
const pointerTo = { x: 0.5, y: 0.5 }
const spotNow = { x: 0, y: 0 }
const spotTo = { x: 0, y: 0 }

function canPointerFlow() {
  if (typeof window === 'undefined') return false
  if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) return false
  if (window.matchMedia('(pointer: coarse)').matches) return false
  return window.innerWidth > 1040
}

function onHeroPointerMove(event) {
  if (!canPointerFlow() || !heroRef.value) return
  const rect = heroRef.value.getBoundingClientRect()
  const x = event.clientX - rect.left
  const y = event.clientY - rect.top
  pointerTo.x = x / rect.width
  pointerTo.y = y / rect.height
  spotTo.x = x
  spotTo.y = y
  if (heroSpotRef.value) heroSpotRef.value.classList.add('is-on')
  runPointerFlow()
}

function onHeroPointerLeave() {
  pointerTo.x = 0.5
  pointerTo.y = 0.5
  if (heroSpotRef.value) heroSpotRef.value.classList.remove('is-on')
  runPointerFlow()
}

function runPointerFlow() {
  if (pointerRaf) return
  const step = () => {
    const ease = 0.1
    pointerNow.x += (pointerTo.x - pointerNow.x) * ease
    pointerNow.y += (pointerTo.y - pointerNow.y) * ease
    spotNow.x += (spotTo.x - spotNow.x) * ease
    spotNow.y += (spotTo.y - spotNow.y) * ease

    if (heroVisualRef.value) {
      const nx = pointerNow.x - 0.5
      const ny = pointerNow.y - 0.5
      heroVisualRef.value.style.setProperty('--ry', (-5 + nx * 6).toFixed(3))
      heroVisualRef.value.style.setProperty('--rx', (1.4 - ny * 4).toFixed(3))
      heroVisualRef.value.style.setProperty('--tx', (nx * 14).toFixed(3))
      heroVisualRef.value.style.setProperty('--ty', (ny * 10).toFixed(3))
    }

    if (heroSpotRef.value) {
      heroSpotRef.value.style.transform = `translate3d(${(spotNow.x - 260).toFixed(1)}px, ${(spotNow.y - 260).toFixed(1)}px, 0)`
    }

    const done =
      Math.abs(pointerTo.x - pointerNow.x) < 0.0004 &&
      Math.abs(pointerTo.y - pointerNow.y) < 0.0004 &&
      Math.abs(spotTo.x - spotNow.x) < 0.4 &&
      Math.abs(spotTo.y - spotNow.y) < 0.4

    if (done) {
      pointerRaf = 0
      return
    }
    pointerRaf = requestAnimationFrame(step)
  }
  pointerRaf = requestAnimationFrame(step)
}

function openLogin() {
  error.value = ''
  agreeError.value = ''
  agreed.value = false
  docType.value = ''
  showLogin.value = true
  document.body.style.overflow = 'hidden'
}

function closeLogin() {
  showLogin.value = false
  docType.value = ''
  document.body.style.overflow = ''
  error.value = ''
}

function onKeydown(event) {
  if (event.key !== 'Escape' || !showLogin.value) return
  if (docType.value) {
    closeDoc()
    return
  }
  closeLogin()
}

function openDoc(type) {
  docType.value = type
}

function closeDoc() {
  docType.value = ''
}

function agreeDoc() {
  agreed.value = true
  agreeError.value = ''
  docType.value = ''
}

function fill(account) {
  username.value = account.username
  password.value = account.password
  error.value = ''
}

async function submit() {
  if (!username.value.trim() || !password.value) {
    error.value = '请输入账号和密码'
    return
  }
  if (!agreed.value) {
    agreeError.value = '请先阅读并同意《用户协议》与《隐私政策》'
    return
  }
  loading.value = true
  error.value = ''
  agreeError.value = ''
  try {
    const { data } = await api.post('/auth/login', {
      username: username.value.trim(),
      password: password.value
    })
    if (data.success) {
      setAuth(data.token, data.user)
    } else {
      error.value = data.message || '登录失败'
    }
  } catch (e) {
    error.value = e.response?.data?.message || '账号或密码错误'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
  window.addEventListener('keydown', onKeydown)
  window.addEventListener('resize', onResize)

  nextTick(() => {
    syncNavIndicator(activeSection.value)
    syncCapIndicator(activeCap.value)
  })

  // 预加载核心能力预览图，切换 Tab 时不再等待图片请求
  ;[traceImg, processImg, qualityImg, dashboardImg].forEach((src) => {
    const img = new Image()
    img.src = src
  })

  revealReady.value = true
  const targets = document.querySelectorAll('.landing .reveal')
  if ('IntersectionObserver' in window) {
    observer = new IntersectionObserver((entries) => {
      for (const entry of entries) {
        if (entry.isIntersecting) {
          entry.target.classList.add('is-visible')
          observer?.unobserve(entry.target)
        }
      }
    }, { threshold: 0.1, rootMargin: '0px 0px -6% 0px' })
    targets.forEach((el) => observer.observe(el))
  } else {
    targets.forEach((el) => el.classList.add('is-visible'))
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
  window.removeEventListener('keydown', onKeydown)
  window.removeEventListener('resize', onResize)
  if (observer) observer.disconnect()
  if (pointerRaf) cancelAnimationFrame(pointerRaf)
  if (showLogin.value) document.body.style.overflow = ''
})
</script>

<style scoped>
.landing {
  --ink: #0b0c0e;
  --ink-soft: #15171c;
  --ivory: #f4f1ea;
  --paper: #f4f1ea;
  --paper-2: #ede8de;
  --muted: #6e6a60;
  --muted-2: #8c877c;
  --line: rgba(11, 12, 14, 0.1);
  --line-dark: rgba(244, 241, 234, 0.12);
  --accent: #0e7c6b;
  --accent-bright: #a8e7da;
  --display: "Noto Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif;
  --mark: "Bahnschrift", "Segoe UI Variable", "Noto Sans SC", sans-serif;
  --sans: "Noto Sans SC", "PingFang SC", "Microsoft YaHei", sans-serif;
  --mono: "Cascadia Mono", "Cascadia Code", "SFMono-Regular", Consolas, monospace;
  --numeric: "Bahnschrift", "Segoe UI Variable", "Noto Sans SC", sans-serif;

  background: var(--ink);
  color: var(--ink);
  font-family: var(--sans);
  overflow-x: clip;
  -webkit-font-smoothing: antialiased;
  text-rendering: optimizeLegibility;
}

.hero-inner > *,
.cap-panel > *,
.about-grid > *,
.split-head > * {
  min-width: 0;
}

/* ---------- 悬浮胶囊导航 ---------- */
.site-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  padding: 20px 36px;
  transition: padding 0.4s cubic-bezier(0.2, 0.7, 0.2, 1);
}

.site-header::before {
  content: '';
  position: absolute;
  inset: 0;
  background: rgba(5, 7, 11, 0.74);
  -webkit-backdrop-filter: blur(24px) saturate(140%);
  backdrop-filter: blur(24px) saturate(140%);
  border-bottom: 1px solid rgba(244, 241, 234, 0.07);
  opacity: 0;
  transition: opacity 0.4s ease;
  pointer-events: none;
}

.site-header.is-scrolled::before {
  opacity: 1;
}

.site-header.is-scrolled {
  padding-top: 11px;
  padding-bottom: 11px;
}

.nav-wrap {
  position: relative;
  z-index: 1;
  max-width: 1320px;
  margin: 0 auto;
  height: 56px;
  display: flex;
  align-items: center;
  gap: 22px;
}

.nav-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ivory);
  text-decoration: none;
  flex: none;
}

.brand-glyph {
  width: 32px;
  height: 32px;
  border-radius: 9px;
  display: grid;
  place-items: center;
  background: var(--ivory);
  color: var(--ink);
  font-family: var(--mark);
  font-size: 18px;
  font-weight: 700;
  line-height: 1;
  flex: none;
}

.brand-word {
  font-family: var(--sans);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.16em;
  color: var(--ivory);
  white-space: nowrap;
}

.nav-pill {
  position: relative;
  display: flex;
  align-items: center;
  height: 52px;
  padding: 0 8px;
  border-radius: 999px;
  background: rgba(247, 244, 238, 0.96);
  border: 1px solid rgba(255, 255, 255, 0.5);
  box-shadow: 0 18px 40px -18px rgba(0, 0, 0, 0.75), inset 0 1px 0 rgba(255, 255, 255, 0.7);
}

.nav-indicator {
  position: absolute;
  left: 0;
  top: 6px;
  z-index: 0;
  height: 40px;
  border-radius: 999px;
  background: rgba(11, 12, 14, 0.07);
  box-shadow: inset 0 0 0 1px rgba(11, 12, 14, 0.04);
  pointer-events: none;
  will-change: transform, width;
  transition:
    transform 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    width 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.25s ease;
}

.nav-link {
  position: relative;
  z-index: 1;
  display: inline-flex;
  align-items: center;
  height: 40px;
  padding: 0 16px;
  border-radius: 999px;
  color: #57534e;
  font-size: 13px;
  font-weight: 500;
  letter-spacing: 0.01em;
  text-decoration: none;
  white-space: nowrap;
  transition: color 0.3s ease;
}

.nav-link:hover {
  color: var(--ink);
}

.nav-link.active {
  color: var(--ink);
  font-weight: 600;
}

.nav-actions {
  margin-left: auto;
  display: flex;
  align-items: center;
  gap: 10px;
  flex: none;
}

.nav-btn {
  height: 44px;
  padding: 0 22px;
  border: 1px solid transparent;
  border-radius: 999px;
  font-family: var(--sans);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.02em;
  cursor: pointer;
  transition: transform 0.25s ease, background 0.25s ease, border-color 0.25s ease, color 0.25s ease;
}

.nav-btn:hover {
  transform: translateY(-1px);
}

.nav-btn-ghost {
  color: var(--ivory);
  background: rgba(244, 241, 234, 0.04);
  border-color: rgba(244, 241, 234, 0.24);
  -webkit-backdrop-filter: blur(8px);
  backdrop-filter: blur(8px);
}

.nav-btn-ghost:hover {
  background: rgba(244, 241, 234, 0.1);
  border-color: rgba(244, 241, 234, 0.4);
}

.nav-btn-solid {
  color: var(--ink);
  background: var(--ivory);
  box-shadow: 0 14px 30px -14px rgba(0, 0, 0, 0.85);
}

.nav-btn-solid:hover {
  background: #ffffff;
}

/* ---------- Hero ---------- */
.hero {
  position: relative;
  min-height: 100vh;
  padding: 164px 36px 128px;
  display: flex;
  align-items: center;
  overflow: hidden;
  color: var(--ivory);
  background: linear-gradient(165deg, #05070b 0%, #070a10 48%, #04060a 100%);
}

.hero::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 1;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160' viewBox='0 0 160 160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='160' height='160' filter='url(%23n)' opacity='0.5'/%3E%3C/svg%3E");
  opacity: 0.07;
  mix-blend-mode: overlay;
  pointer-events: none;
}

.hero-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(244, 241, 234, 0.045) 1px, transparent 1px),
    linear-gradient(90deg, rgba(244, 241, 234, 0.045) 1px, transparent 1px);
  background-size: 88px 88px;
  -webkit-mask-image: radial-gradient(85% 70% at 60% 40%, #000 20%, transparent 100%);
  mask-image: radial-gradient(85% 70% at 60% 40%, #000 20%, transparent 100%);
  pointer-events: none;
}

.hero-aurora {
  position: absolute;
  right: -8%;
  top: -22%;
  width: 74vw;
  height: 88vh;
  background:
    radial-gradient(closest-side at 62% 42%, rgba(46, 118, 108, 0.3), transparent 70%),
    radial-gradient(closest-side at 78% 30%, rgba(50, 62, 120, 0.22), transparent 72%);
  filter: blur(30px);
  pointer-events: none;
}

.hero-spot {
  position: absolute;
  left: 0;
  top: 0;
  z-index: 1;
  width: 520px;
  height: 520px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(168, 231, 218, 0.1) 0%, rgba(168, 231, 218, 0.035) 38%, transparent 68%);
  opacity: 0;
  filter: blur(2px);
  mix-blend-mode: screen;
  pointer-events: none;
  will-change: transform, opacity;
  transition: opacity 0.8s ease;
}

.hero-spot.is-on {
  opacity: 1;
}

.hero-inner {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 1320px;
  margin: 0 auto;
  display: grid;
  grid-template-columns: minmax(0, 1.02fr) minmax(0, 1fr);
  align-items: center;
  gap: 56px;
}

.hero-copy > * {
  animation: heroRise 0.95s cubic-bezier(0.2, 0.7, 0.2, 1) both;
}

.hero-copy > :nth-child(1) {
  animation-delay: 0.05s;
}

.hero-copy > :nth-child(2) {
  animation-delay: 0.14s;
}

.hero-copy > :nth-child(3) {
  animation-delay: 0.24s;
}

.hero-copy > :nth-child(4) {
  animation-delay: 0.34s;
}

.hero-copy > :nth-child(5) {
  animation-delay: 0.44s;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 14px;
  color: rgba(244, 241, 234, 0.58);
  font-family: var(--mono);
  font-size: 10.5px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
}

.kicker-line {
  width: 34px;
  height: 1px;
  background: rgba(244, 241, 234, 0.35);
}

.hero h1 {
  margin: 28px 0 24px;
  font-family: var(--display);
  font-size: clamp(44px, 5.1vw, 80px);
  font-weight: 700;
  line-height: 1.12;
  letter-spacing: -0.025em;
  color: var(--ivory);
}

.hero h1 .accent {
  background: linear-gradient(100deg, #f4f1ea 0%, #e7efe9 44%, #a8e7da 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.hero-desc {
  margin: 0;
  max-width: 500px;
  color: rgba(244, 241, 234, 0.58);
  font-size: 15.5px;
  line-height: 2;
}

.hero-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 40px;
}

.hero-cta {
  height: 54px;
  padding: 0 9px 0 26px;
  display: inline-flex;
  align-items: center;
  gap: 14px;
  border: 1px solid transparent;
  border-radius: 999px;
  font-family: var(--sans);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.02em;
  text-decoration: none;
  cursor: pointer;
  transition: transform 0.25s ease, box-shadow 0.25s ease, background 0.25s ease, border-color 0.25s ease;
}

.hero-cta:hover {
  transform: translateY(-2px);
}

.cta-arrow {
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: var(--accent-bright);
  color: var(--ink);
  font-size: 15px;
  transition: transform 0.3s ease;
}

.hero-cta:hover .cta-arrow {
  transform: translateX(3px);
}

.hero-cta-primary {
  background: var(--ivory);
  color: var(--ink);
  box-shadow: 0 24px 56px -22px rgba(0, 0, 0, 0.9);
}

.hero-cta-ghost {
  padding-right: 24px;
  background: transparent;
  border-color: rgba(244, 241, 234, 0.24);
  color: var(--ivory);
}

.hero-cta-ghost:hover {
  background: rgba(244, 241, 234, 0.06);
  border-color: rgba(244, 241, 234, 0.42);
}

.hero-cta-ghost .cta-arrow {
  width: 30px;
  height: 30px;
  font-size: 12px;
  background: rgba(168, 231, 218, 0.12);
  color: var(--accent-bright);
  border: 1px solid rgba(168, 231, 218, 0.35);
}

.hero-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 0 16px;
  margin-top: 52px;
  color: rgba(244, 241, 234, 0.4);
  font-family: var(--mono);
  font-size: 10px;
  letter-spacing: 0.12em;
  text-transform: uppercase;
}

.hero-meta span {
  display: inline-flex;
  align-items: center;
  gap: 16px;
}

.hero-meta span + span::before {
  content: '';
  width: 1px;
  height: 10px;
  background: rgba(244, 241, 234, 0.18);
}

.hero-visual {
  position: relative;
  animation: heroFade 1.3s ease both 0.25s;
}

.hero-visual::before {
  content: '';
  position: absolute;
  inset: 12% -8% 4% -10%;
  background: radial-gradient(closest-side, rgba(64, 150, 138, 0.4), transparent 72%);
  filter: blur(46px);
  opacity: 0.8;
  pointer-events: none;
}

.visual-shell {
  position: relative;
  padding: 8px;
  border-radius: 28px;
  background: linear-gradient(150deg, rgba(244, 241, 234, 0.24), rgba(244, 241, 234, 0.05) 42%, rgba(168, 231, 218, 0.14));
  border: 1px solid rgba(244, 241, 234, 0.16);
  box-shadow: 0 70px 130px -50px rgba(0, 0, 0, 0.95);
  transform:
    perspective(1700px)
    rotateY(calc(var(--ry, -5) * 1deg))
    rotateX(calc(var(--rx, 1.4) * 1deg))
    translate3d(calc(var(--tx, 0) * 1px), calc(var(--ty, 0) * 1px), 0);
  will-change: transform;
}

.visual-inner {
  border-radius: 21px;
  overflow: hidden;
  background: #04080e;
  border: 1px solid rgba(255, 255, 255, 0.07);
}

.visual-inner img {
  display: block;
  width: 100%;
  height: auto;
}

.float-chip {
  position: absolute;
  border-radius: 14px;
  border: 1px solid rgba(244, 241, 234, 0.14);
  background: rgba(8, 11, 17, 0.76);
  -webkit-backdrop-filter: blur(18px) saturate(140%);
  backdrop-filter: blur(18px) saturate(140%);
  box-shadow: 0 26px 60px -24px rgba(0, 0, 0, 0.9);
  will-change: transform;
  animation: floaty 8s ease-in-out infinite;
}

.chip-live {
  top: -16px;
  left: 30px;
  display: inline-flex;
  align-items: center;
  gap: 9px;
  padding: 9px 15px;
  border-radius: 999px;
  color: rgba(244, 241, 234, 0.78);
  font-family: var(--mono);
  font-size: 9.5px;
  letter-spacing: 0.18em;
}

.pulse {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--accent-bright);
  box-shadow: 0 0 0 4px rgba(168, 231, 218, 0.14);
}

.chip-fpy {
  left: -30px;
  bottom: 42px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 14px 18px 15px;
  animation-delay: -3.2s;
}

.chip-kicker {
  color: rgba(244, 241, 234, 0.46);
  font-family: var(--mono);
  font-size: 9px;
  letter-spacing: 0.18em;
  text-transform: uppercase;
}

.chip-value {
  font-family: var(--numeric);
  font-size: 30px;
  font-weight: 400;
  line-height: 1.15;
  letter-spacing: 0.01em;
  color: var(--ivory);
}

.chip-value span {
  margin-left: 2px;
  font-size: 13px;
  color: var(--accent-bright);
}

.chip-note {
  color: rgba(168, 231, 218, 0.8);
  font-size: 10px;
  letter-spacing: 0.06em;
}

.hero-scroll {
  position: absolute;
  left: 50%;
  bottom: 30px;
  z-index: 3;
  transform: translateX(-50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
  padding: 0;
  border: none;
  background: none;
  color: rgba(244, 241, 234, 0.4);
  font-family: var(--mono);
  font-size: 9px;
  letter-spacing: 0.3em;
  cursor: pointer;
}

.hero-scroll i {
  width: 1px;
  height: 36px;
  background: linear-gradient(180deg, rgba(244, 241, 234, 0.5), transparent);
  animation: scrollLine 2.4s ease-in-out infinite;
}

/* ---------- 通用 section ---------- */
.section {
  position: relative;
  padding: 124px 36px;
}

.section-inner {
  max-width: 1320px;
  margin: 0 auto;
}

.section-head.center {
  max-width: 760px;
  margin: 0 auto 54px;
  text-align: center;
}

.section-label {
  display: inline-flex;
  align-items: center;
  gap: 12px;
  color: var(--muted-2);
  font-family: var(--mono);
  font-size: 10px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
}

.section-label i {
  display: block;
  width: 26px;
  height: 1px;
  background: currentColor;
  opacity: 0.45;
}

.section-label .label-idx {
  color: var(--accent);
}

.section-title {
  margin: 18px 0 16px;
  color: var(--ink);
  font-family: var(--display);
  font-size: clamp(30px, 3.2vw, 44px);
  font-weight: 600;
  line-height: 1.22;
  letter-spacing: -0.02em;
}

.section-sub {
  margin: 0;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.95;
}

/* ---------- 核心能力 ---------- */
.capabilities {
  background: var(--paper);
}

.cap-tabs-wrap {
  display: flex;
  justify-content: center;
  margin: 40px 0 56px;
}

.cap-tabs {
  position: relative;
  display: inline-flex;
  flex-wrap: wrap;
  justify-content: center;
  padding: 5px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.55);
  border: 1px solid rgba(11, 12, 14, 0.09);
  box-shadow: inset 0 1px 0 rgba(255, 255, 255, 0.65);
}

.cap-indicator {
  position: absolute;
  left: 0;
  top: 0;
  z-index: 0;
  height: 40px;
  border-radius: 999px;
  background: var(--ink);
  box-shadow: 0 12px 24px -12px rgba(11, 12, 14, 0.65);
  pointer-events: none;
  will-change: transform, width;
  transition:
    transform 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    width 0.45s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.25s ease;
}

.cap-tab {
  position: relative;
  z-index: 1;
  height: 40px;
  padding: 0 24px;
  border: none;
  border-radius: 999px;
  background: transparent;
  color: #6b665c;
  font-family: var(--sans);
  font-size: 13px;
  font-weight: 500;
  cursor: pointer;
  transition: color 0.3s ease;
}

.cap-tab:hover {
  color: var(--ink);
}

.cap-tab.active {
  color: var(--ivory);
  font-weight: 600;
}

.cap-tab.active:hover {
  color: var(--ivory);
}

.cap-panel {
  display: grid;
  grid-template-columns: minmax(0, 0.82fr) minmax(0, 1.18fr);
  align-items: center;
  gap: 64px;
}

.cap-index {
  color: var(--muted-2);
  font-family: var(--mono);
  font-size: 10px;
  letter-spacing: 0.22em;
}

.cap-copy h3 {
  margin: 18px 0 16px;
  color: var(--ink);
  font-family: var(--sans);
  font-size: clamp(22px, 2.2vw, 30px);
  font-weight: 600;
  line-height: 1.5;
  letter-spacing: -0.01em;
}

.cap-copy p {
  margin: 0 0 24px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.95;
}

.cap-list {
  display: grid;
  gap: 11px;
  margin: 0 0 30px;
  padding: 0;
  list-style: none;
}

.cap-list li {
  position: relative;
  padding-left: 16px;
  color: #4f4b43;
  font-size: 13.5px;
  line-height: 1.8;
}

.cap-list li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 10px;
  width: 4px;
  height: 4px;
  border-radius: 50%;
  background: var(--accent);
  opacity: 0.85;
}

.text-link {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 0 0 4px;
  border: none;
  border-bottom: 1px solid rgba(11, 12, 14, 0.26);
  background: none;
  color: var(--ink);
  font-family: var(--sans);
  font-size: 13px;
  font-weight: 600;
  letter-spacing: 0.02em;
  cursor: pointer;
  transition: border-color 0.25s ease;
}

.text-link:hover {
  border-color: var(--ink);
}

.text-link span {
  transition: transform 0.25s ease;
}

.text-link:hover span {
  transform: translateX(4px);
}

.cap-visual {
  position: relative;
}

.cap-visual::before {
  content: '';
  position: absolute;
  inset: 14% -2% -12% 8%;
  z-index: 0;
  background: radial-gradient(closest-side, rgba(14, 124, 107, 0.16), transparent 74%);
  filter: blur(16px);
}

.cap-visual img {
  position: relative;
  z-index: 1;
  display: block;
  width: 100%;
  padding: 7px;
  border-radius: 22px;
  background: #fbf9f5;
  border: 1px solid rgba(11, 12, 14, 0.09);
  box-shadow: 0 44px 90px -48px rgba(11, 12, 14, 0.55);
  transition: transform 0.6s cubic-bezier(0.22, 1, 0.36, 1), box-shadow 0.6s ease;
}

.cap-visual:hover img {
  transform: translateY(-6px);
  box-shadow: 0 56px 100px -48px rgba(11, 12, 14, 0.62);
}

.cap-fallback {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 10px;
  width: 100%;
  aspect-ratio: 1570 / 1005;
  padding: 30px;
  border-radius: 22px;
  border: 1px solid rgba(11, 12, 14, 0.09);
  background: linear-gradient(160deg, #fffdf9, #f1ece2);
  text-align: center;
  box-shadow: 0 44px 90px -48px rgba(11, 12, 14, 0.55);
}

.cap-fallback-icon {
  width: 44px;
  height: 44px;
  border-radius: 14px;
  display: grid;
  place-items: center;
  background: var(--ink);
  color: var(--ivory);
  font-size: 18px;
}

.cap-fallback strong {
  color: var(--ink);
  font-family: var(--display);
  font-size: 20px;
  font-weight: 600;
}

.cap-fallback p {
  margin: 0;
  color: var(--muted-2);
  font-size: 12px;
  line-height: 1.7;
}

.cap-swap-enter-active,
.cap-swap-leave-active {
  transition: opacity 0.24s ease, transform 0.24s ease;
}

.cap-swap-enter-from {
  opacity: 0;
  transform: translateY(10px);
}

.cap-swap-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}

/* ---------- 工艺流程 ---------- */
.process {
  color: var(--ivory);
  overflow: hidden;
  background:
    radial-gradient(760px 420px at 82% 115%, rgba(46, 118, 108, 0.24), transparent 70%),
    linear-gradient(180deg, #06080c 0%, #05070a 100%);
}

.process::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 1;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160' viewBox='0 0 160 160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='160' height='160' filter='url(%23n)' opacity='0.5'/%3E%3C/svg%3E");
  opacity: 0.06;
  mix-blend-mode: overlay;
  pointer-events: none;
}

.process .section-inner {
  position: relative;
  z-index: 2;
}

.process .section-label {
  color: rgba(244, 241, 234, 0.42);
}

.process .section-label .label-idx {
  color: var(--accent-bright);
}

.process .section-title {
  color: var(--ivory);
}

.split-head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 48px;
}

.split-desc {
  max-width: 380px;
  margin: 0 0 6px;
  color: rgba(244, 241, 234, 0.52);
  font-size: 13.5px;
  line-height: 1.95;
}

.steps {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 28px;
  margin: 68px 0 0;
  padding: 0;
  list-style: none;
}

.step {
  position: relative;
  padding-top: 24px;
  border-top: 1px solid rgba(244, 241, 234, 0.14);
  transition: border-color 0.35s ease;
}

.step::before {
  content: '';
  position: absolute;
  top: -2.5px;
  left: 0;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: rgba(244, 241, 234, 0.25);
  transition: background 0.35s ease, box-shadow 0.35s ease;
}

.step:hover {
  border-top-color: rgba(168, 231, 218, 0.55);
}

.step:hover::before {
  background: var(--accent-bright);
  box-shadow: 0 0 0 4px rgba(168, 231, 218, 0.12);
}

.step-no {
  color: rgba(168, 231, 218, 0.75);
  font-family: var(--mono);
  font-size: 10px;
  letter-spacing: 0.18em;
}

.step-name {
  margin: 16px 0 10px;
  color: var(--ivory);
  font-family: var(--sans);
  font-size: 16px;
  font-weight: 600;
  letter-spacing: 0.01em;
}

.step-desc {
  margin: 0;
  color: rgba(244, 241, 234, 0.42);
  font-size: 12px;
  line-height: 1.85;
}

/* ---------- 3D 数字孪生 ---------- */
.twin-section {
  background: var(--paper);
}

.twin-frame {
  padding: 9px;
  border-radius: 30px;
  background: #0b0d11;
  border: 1px solid rgba(11, 12, 14, 0.12);
  box-shadow: 0 70px 130px -70px rgba(11, 12, 14, 0.75);
}

.twin-frame img {
  display: block;
  width: 100%;
  border-radius: 22px;
}

.twin-points {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 32px;
  margin-top: 44px;
}

.twin-point {
  padding-top: 20px;
  border-top: 1px solid var(--line);
  transition: border-color 0.35s ease;
}

.twin-point:hover {
  border-top-color: rgba(14, 124, 107, 0.5);
}

.twin-point-no {
  display: block;
  margin-bottom: 12px;
  color: var(--accent);
  font-family: var(--mono);
  font-size: 10px;
  letter-spacing: 0.18em;
}

.twin-point strong {
  display: block;
  color: var(--ink);
  font-family: var(--sans);
  font-size: 15px;
  font-weight: 600;
}

.twin-point p {
  margin: 8px 0 0;
  color: var(--muted);
  font-size: 12.5px;
  line-height: 1.85;
}

/* ---------- 关于项目 ---------- */
.about {
  background: #f8f5ef;
  border-top: 1px solid rgba(11, 12, 14, 0.06);
}

.about-grid {
  display: grid;
  grid-template-columns: minmax(0, 1.02fr) minmax(0, 0.98fr);
  align-items: start;
  gap: 88px;
}

.about-lead {
  margin: 24px 0 18px;
  color: var(--ink);
  font-family: var(--display);
  font-size: clamp(20px, 2vw, 27px);
  font-weight: 600;
  line-height: 1.65;
  letter-spacing: -0.015em;
}

.about-text {
  max-width: 520px;
  margin: 0;
  color: var(--muted);
  font-size: 13.5px;
  line-height: 1.95;
}

.about-stats {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  column-gap: 34px;
}

.stat {
  padding: 22px 0 26px;
  border-top: 1px solid var(--line);
}

.stat-kicker {
  color: var(--muted-2);
  font-family: var(--mono);
  font-size: 9px;
  letter-spacing: 0.2em;
}

.stat-value {
  margin: 14px 0 6px;
  color: var(--ink);
  font-family: var(--numeric);
  font-size: clamp(38px, 3.6vw, 50px);
  font-weight: 400;
  line-height: 1;
  letter-spacing: 0.01em;
}

.stat-value span {
  margin-left: 6px;
  color: var(--muted-2);
  font-family: var(--sans);
  font-size: 12px;
  font-weight: 400;
}

.stat-label {
  color: var(--muted);
  font-size: 12px;
}

.stack-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px 20px;
  margin-top: 58px;
  padding-top: 26px;
  border-top: 1px solid var(--line);
}

.stack-label {
  color: var(--muted-2);
  font-family: var(--mono);
  font-size: 9.5px;
  letter-spacing: 0.2em;
  text-transform: uppercase;
}

.stack-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.stack-chip {
  padding: 6px 14px;
  border-radius: 999px;
  border: 1px solid rgba(11, 12, 14, 0.13);
  color: #55514a;
  font-size: 11.5px;
  letter-spacing: 0.02em;
  background: transparent;
  transition: border-color 0.25s ease, color 0.25s ease, background 0.25s ease;
}

.stack-chip:hover {
  border-color: rgba(11, 12, 14, 0.4);
  color: var(--ink);
  background: rgba(255, 255, 255, 0.6);
}

/* ---------- CTA ---------- */
.cta-section {
  position: relative;
  overflow: hidden;
  padding: 140px 36px 132px;
  text-align: center;
  color: var(--ivory);
  background:
    radial-gradient(820px 480px at 50% 118%, rgba(46, 118, 108, 0.4), transparent 70%),
    linear-gradient(180deg, #06080c 0%, #04060a 100%);
}

.cta-section::after {
  content: '';
  position: absolute;
  inset: 0;
  z-index: 1;
  background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' width='160' height='160' viewBox='0 0 160 160'%3E%3Cfilter id='n'%3E%3CfeTurbulence type='fractalNoise' baseFrequency='0.85' numOctaves='2' stitchTiles='stitch'/%3E%3C/filter%3E%3Crect width='160' height='160' filter='url(%23n)' opacity='0.5'/%3E%3C/svg%3E");
  opacity: 0.06;
  mix-blend-mode: overlay;
  pointer-events: none;
}

.cta-inner {
  position: relative;
  z-index: 2;
  max-width: 800px;
  margin: 0 auto;
}

.cta-section .section-label {
  color: rgba(244, 241, 234, 0.42);
}

.cta-section .section-label .label-idx {
  color: var(--accent-bright);
}

.cta-inner h2 {
  margin: 22px 0 20px;
  font-family: var(--display);
  font-size: clamp(32px, 4vw, 54px);
  font-weight: 700;
  line-height: 1.22;
  letter-spacing: -0.02em;
}

.cta-inner p {
  max-width: 540px;
  margin: 0 auto 38px;
  color: rgba(244, 241, 234, 0.52);
  font-size: 14px;
  line-height: 1.95;
}

.cta-actions {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 14px;
}

/* ---------- 页脚 ---------- */
.site-footer {
  padding: 42px 36px;
  background: #030408;
  color: rgba(244, 241, 234, 0.52);
  border-top: 1px solid rgba(244, 241, 234, 0.07);
}

.footer-inner {
  max-width: 1320px;
  margin: 0 auto;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 24px;
}

.footer-brand {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ivory);
}

.footer-brand .brand-glyph {
  width: 28px;
  height: 28px;
  font-size: 14px;
  border-radius: 8px;
}

.footer-brand-text strong {
  display: block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.14em;
}

.footer-brand-text span {
  display: block;
  margin-top: 2px;
  color: rgba(244, 241, 234, 0.36);
  font-size: 10px;
  letter-spacing: 0.06em;
}

.footer-links {
  display: flex;
  flex-wrap: wrap;
  gap: 22px;
  margin-left: 24px;
}

.footer-links a {
  color: rgba(244, 241, 234, 0.55);
  font-size: 12px;
  letter-spacing: 0.02em;
  text-decoration: none;
  transition: color 0.25s ease;
}

.footer-links a:hover {
  color: var(--ivory);
}

.footer-meta {
  margin-left: auto;
  color: rgba(244, 241, 234, 0.3);
  font-family: var(--mono);
  font-size: 9px;
  line-height: 2;
  letter-spacing: 0.08em;
  text-align: right;
}

/* ---------- 登录弹窗 ---------- */
.login-overlay {
  position: fixed;
  inset: 0;
  z-index: 1000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  overflow-y: auto;
  background: rgba(3, 5, 8, 0.78);
  -webkit-backdrop-filter: blur(14px);
  backdrop-filter: blur(14px);
}

.login-modal {
  position: relative;
  display: grid;
  grid-template-columns: 0.9fr 1.1fr;
  width: min(900px, 100%);
  max-height: calc(100vh - 48px);
  overflow: hidden;
  border-radius: 28px;
  background: #f9f6f0;
  border: 1px solid rgba(255, 255, 255, 0.35);
  box-shadow: 0 60px 140px rgba(0, 0, 0, 0.7);
}

.modal-aside {
  position: relative;
  display: flex;
  flex-direction: column;
  overflow: hidden;
  padding: 34px 32px 28px;
  color: var(--ivory);
  background:
    radial-gradient(520px 360px at 82% 10%, rgba(46, 118, 108, 0.42), transparent 70%),
    radial-gradient(420px 360px at 4% 100%, rgba(50, 62, 120, 0.28), transparent 72%),
    linear-gradient(165deg, #070a0f 0%, #0b0e14 52%, #06080c 100%);
}

.modal-aside::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(rgba(244, 241, 234, 0.05) 1px, transparent 1px),
    linear-gradient(90deg, rgba(244, 241, 234, 0.05) 1px, transparent 1px);
  background-size: 64px 64px;
  -webkit-mask-image: radial-gradient(80% 70% at 60% 40%, #000 20%, transparent 100%);
  mask-image: radial-gradient(80% 70% at 60% 40%, #000 20%, transparent 100%);
  pointer-events: none;
}

.modal-aside > * {
  position: relative;
  z-index: 1;
}

.aside-brand {
  display: flex;
  align-items: center;
  gap: 10px;
}

.aside-brand-text strong {
  display: block;
  color: var(--ivory);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.14em;
}

.aside-brand-text span {
  display: block;
  margin-top: 2px;
  color: rgba(244, 241, 234, 0.4);
  font-family: var(--mono);
  font-size: 8px;
  letter-spacing: 0.18em;
}

.aside-body {
  margin-top: 64px;
}

.aside-eyebrow {
  color: var(--accent-bright);
  font-family: var(--mono);
  font-size: 9px;
  letter-spacing: 0.22em;
  text-transform: uppercase;
}

.aside-body h3 {
  margin: 18px 0 16px;
  color: var(--ivory);
  font-family: var(--display);
  font-size: 32px;
  font-weight: 700;
  line-height: 1.22;
  letter-spacing: -0.015em;
}

.aside-body h3 span {
  background: linear-gradient(100deg, #f4f1ea 0%, #e7efe9 44%, #a8e7da 100%);
  -webkit-background-clip: text;
  background-clip: text;
  color: transparent;
}

.aside-body p {
  max-width: 300px;
  margin: 0;
  color: rgba(244, 241, 234, 0.5);
  font-size: 12.5px;
  line-height: 1.95;
}

.aside-points {
  margin: auto 0 0;
  padding: 0;
  list-style: none;
}

.aside-points li {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 0;
  border-top: 1px solid rgba(244, 241, 234, 0.1);
  color: rgba(244, 241, 234, 0.62);
  font-size: 11.5px;
  letter-spacing: 0.02em;
}

.aside-points li:last-child {
  border-bottom: 1px solid rgba(244, 241, 234, 0.1);
}

.aside-no {
  color: rgba(168, 231, 218, 0.8);
  font-family: var(--mono);
  font-size: 8.5px;
  letter-spacing: 0.16em;
}

.aside-foot {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 20px;
  color: rgba(244, 241, 234, 0.32);
  font-family: var(--mono);
  font-size: 8.5px;
  letter-spacing: 0.06em;
}

.aside-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--accent-bright);
}

.modal-main {
  position: relative;
  overflow-y: auto;
  padding: 34px 36px 28px;
  background: #f9f6f0;
}

.modal-close {
  position: absolute;
  top: 18px;
  right: 18px;
  z-index: 2;
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 50%;
  background: #ede8de;
  color: #57534e;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.25s ease;
}

.modal-close:hover {
  background: #e2dcd0;
}

.mobile-brand {
  display: none;
  align-items: center;
  gap: 10px;
  margin-bottom: 24px;
}

.mobile-brand .brand-glyph {
  background: var(--ink);
  color: var(--ivory);
}

.mobile-brand-text strong {
  display: block;
  color: var(--ink);
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.14em;
}

.mobile-brand-text span {
  display: block;
  margin-top: 2px;
  color: var(--muted-2);
  font-size: 10px;
  letter-spacing: 0.04em;
}

.modal-eyebrow {
  display: inline-block;
  color: var(--accent);
  font-family: var(--mono);
  font-size: 9px;
  letter-spacing: 0.22em;
}

.modal-head h2 {
  margin: 9px 0 6px;
  color: var(--ink);
  font-family: var(--display);
  font-size: 28px;
  font-weight: 700;
  letter-spacing: -0.015em;
}

.modal-head p {
  margin: 0 0 22px;
  color: var(--muted);
  font-size: 12.5px;
}

.login-modal :deep(.el-form-item) {
  margin-bottom: 14px;
}

.login-modal :deep(.el-form-item__label) {
  padding-bottom: 4px;
  color: #4f4b43;
  font-size: 12px;
  font-weight: 500;
  letter-spacing: 0.02em;
}

.login-modal :deep(.el-input__wrapper) {
  padding: 3px 12px;
  border-radius: 12px;
  background: #fffdf9;
  box-shadow: 0 0 0 1px #ded8cc inset;
}

.login-modal :deep(.el-input__wrapper.is-focus) {
  box-shadow: 0 0 0 1px var(--accent) inset;
}

.login-modal :deep(.el-input__inner) {
  color: var(--ink);
  font-family: var(--sans);
}

.login-error {
  margin-bottom: 12px;
  border-radius: 10px;
}

.agree {
  display: flex;
  align-items: flex-start;
  gap: 9px;
  margin: 2px 0 4px;
}

.agree-check {
  position: relative;
  flex: none;
  width: 16px;
  height: 16px;
  margin-top: 1px;
  cursor: pointer;
}

.agree-input {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  margin: 0;
  opacity: 0;
  cursor: pointer;
}

.agree-box {
  position: relative;
  display: block;
  width: 16px;
  height: 16px;
  border: 1px solid #bdb6a8;
  border-radius: 4px;
  background: #fffdf9;
  transition: background 0.2s ease, border-color 0.2s ease;
}

.agree-input:checked + .agree-box {
  background: var(--ink);
  border-color: var(--ink);
}

.agree-input:checked + .agree-box::after {
  content: '';
  position: absolute;
  left: 4px;
  top: 1px;
  width: 5px;
  height: 9px;
  border: solid var(--ivory);
  border-width: 0 1.5px 1.5px 0;
  transform: rotate(45deg);
}

.agree-input:focus-visible + .agree-box {
  outline: 2px solid rgba(14, 124, 107, 0.45);
  outline-offset: 2px;
}

.agree.has-error .agree-box {
  border-color: #c2554f;
}

.agree-text {
  color: var(--muted);
  font-size: 11.5px;
  line-height: 1.7;
}

.doc-link {
  padding: 0;
  border: none;
  background: none;
  color: var(--ink);
  font-family: inherit;
  font-size: inherit;
  font-weight: 500;
  text-decoration: underline;
  text-decoration-color: rgba(11, 12, 14, 0.28);
  text-underline-offset: 3px;
  cursor: pointer;
  transition: color 0.2s ease, text-decoration-color 0.2s ease;
}

.doc-link:hover {
  color: var(--accent);
  text-decoration-color: var(--accent);
}

.agree-error {
  margin: 2px 0 6px 25px;
  color: #b23c36;
  font-size: 11px;
  line-height: 1.5;
}

.login-submit {
  width: 100%;
  height: 46px;
  margin-top: 4px;
  border: none;
  border-radius: 12px;
  background: var(--ink);
  color: var(--ivory);
  font-family: var(--sans);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.06em;
  cursor: pointer;
  box-shadow: 0 18px 34px -16px rgba(11, 12, 14, 0.7);
  transition: transform 0.25s ease, background 0.25s ease, opacity 0.25s ease;
}

.login-submit:hover:not(:disabled) {
  transform: translateY(-1px);
  background: #17191e;
}

.login-submit:disabled {
  opacity: 0.65;
  cursor: default;
}

.demo-box {
  margin-top: 24px;
  padding: 14px 16px;
  border-radius: 14px;
  background: #f1ede4;
  border: 1px solid rgba(11, 12, 14, 0.06);
}

.demo-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
  color: #4f4b43;
  font-size: 11.5px;
  font-weight: 600;
}

.demo-tip {
  color: var(--muted-2);
  font-weight: 400;
}

.demo-row {
  width: 100%;
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 8px 6px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  font-family: var(--sans);
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease;
}

.demo-row:hover {
  background: rgba(255, 255, 255, 0.7);
}

.demo-role {
  flex: none;
  width: 46px;
  color: var(--muted);
  font-size: 11.5px;
}

.demo-row code {
  color: var(--accent);
  font-family: var(--mono);
  font-size: 11.5px;
}

.login-foot {
  margin-top: 16px;
  color: var(--muted-2);
  font-size: 10.5px;
  line-height: 1.7;
}

/* ---------- 协议文档弹窗 ---------- */
.doc-overlay {
  position: fixed;
  inset: 0;
  z-index: 20;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(3, 5, 8, 0.6);
  -webkit-backdrop-filter: blur(8px);
  backdrop-filter: blur(8px);
}

.doc-panel {
  display: flex;
  flex-direction: column;
  width: min(640px, 100%);
  max-height: min(82vh, 760px);
  overflow: hidden;
  border-radius: 24px;
  background: #f9f6f0;
  border: 1px solid rgba(255, 255, 255, 0.35);
  box-shadow: 0 50px 120px rgba(0, 0, 0, 0.6);
}

.doc-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  padding: 28px 30px 18px;
  border-bottom: 1px solid var(--line);
}

.doc-eyebrow {
  display: block;
  color: var(--accent);
  font-family: var(--mono);
  font-size: 8.5px;
  letter-spacing: 0.22em;
}

.doc-title {
  margin: 8px 0 6px;
  color: var(--ink);
  font-family: var(--display);
  font-size: 26px;
  font-weight: 700;
  letter-spacing: -0.015em;
}

.doc-sub {
  color: var(--muted-2);
  font-size: 10.5px;
  line-height: 1.6;
}

.doc-close {
  flex: none;
  width: 30px;
  height: 30px;
  border: none;
  border-radius: 50%;
  background: #ede8de;
  color: #57534e;
  font-size: 19px;
  line-height: 1;
  cursor: pointer;
  transition: background 0.25s ease;
}

.doc-close:hover {
  background: #e2dcd0;
}

.doc-body {
  flex: 1;
  overflow-y: auto;
  padding: 6px 30px 16px;
}

.doc-section {
  padding-top: 14px;
}

.doc-section h4 {
  margin: 0 0 8px;
  color: var(--ink);
  font-size: 12.5px;
  font-weight: 600;
  letter-spacing: 0.01em;
}

.doc-section p {
  margin: 0 0 8px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.95;
}

.doc-foot {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 16px 30px 22px;
  border-top: 1px solid var(--line);
  background: #f9f6f0;
}

.doc-btn {
  height: 42px;
  padding: 0 20px;
  border-radius: 10px;
  font-family: var(--sans);
  font-size: 12.5px;
  font-weight: 600;
  cursor: pointer;
  transition: transform 0.2s ease, background 0.2s ease, border-color 0.2s ease;
}

.doc-btn:hover {
  transform: translateY(-1px);
}

.doc-btn-ghost {
  border: 1px solid var(--line);
  background: transparent;
  color: #4f4b43;
}

.doc-btn-primary {
  border: 1px solid var(--ink);
  background: var(--ink);
  color: var(--ivory);
}

.doc-btn-primary:hover {
  background: #17191e;
}

.doc-enter-active,
.doc-leave-active {
  transition: opacity 0.25s ease;
}

.doc-enter-from,
.doc-leave-to {
  opacity: 0;
}

.modal-enter-active,
.modal-leave-active {
  transition: opacity 0.28s ease;
}

.modal-enter-from,
.modal-leave-to {
  opacity: 0;
}

.modal-enter-active .login-modal,
.modal-leave-active .login-modal {
  transition: transform 0.28s cubic-bezier(0.2, 0.7, 0.2, 1), opacity 0.28s ease;
}

.modal-enter-from .login-modal,
.modal-leave-to .login-modal {
  opacity: 0;
  transform: translateY(16px) scale(0.98);
}

/* ---------- 滚动显现 ---------- */
.reveal-ready .reveal {
  opacity: 0;
  transform: translateY(26px);
  transition: opacity 0.9s cubic-bezier(0.2, 0.7, 0.2, 1), transform 0.9s cubic-bezier(0.2, 0.7, 0.2, 1);
  will-change: opacity, transform;
}

.reveal-ready .reveal.is-visible {
  opacity: 1;
  transform: none;
}

@keyframes heroRise {
  from {
    opacity: 0;
    transform: translateY(22px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

@keyframes heroFade {
  from {
    opacity: 0;
    transform: translateY(14px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

@keyframes floaty {
  0%, 100% {
    transform: translate3d(0, 0, 0);
  }
  50% {
    transform: translate3d(0, -8px, 0);
  }
}

@keyframes scrollLine {
  0%, 100% {
    opacity: 0.35;
    transform: scaleY(0.7);
    transform-origin: top;
  }
  50% {
    opacity: 1;
    transform: scaleY(1);
    transform-origin: top;
  }
}

@media (prefers-reduced-motion: reduce) {
  .hero-copy > *,
  .hero-visual,
  .float-chip,
  .hero-scroll i {
    animation: none;
  }

  .reveal-ready .reveal {
    opacity: 1;
    transform: none;
    transition: none;
  }

  .visual-shell {
    transform: none;
    transition: none;
  }

  .hero-spot {
    display: none;
  }

  .nav-indicator,
  .cap-indicator,
  .cap-visual img {
    transition: none;
  }
}

/* ---------- 响应式 ---------- */
@media (max-width: 1240px) {
  .nav-wrap {
    gap: 14px;
  }

  .nav-link {
    padding: 0 12px;
    font-size: 12.5px;
  }

  .hero-inner {
    gap: 36px;
  }

  .cap-panel {
    gap: 40px;
  }

  .about-grid {
    gap: 56px;
  }
}

@media (max-width: 1040px) {
  .nav-pill {
    display: none;
  }

  .hero {
    min-height: auto;
    padding: 132px 28px 96px;
  }

  .hero-inner {
    grid-template-columns: minmax(0, 1fr);
    gap: 56px;
  }

  .hero-visual {
    max-width: 760px;
  }

  .visual-shell {
    transform: none;
  }

  .hero-scroll {
    display: none;
  }

  .cap-panel {
    grid-template-columns: minmax(0, 1fr);
    gap: 34px;
  }

  .steps {
    grid-template-columns: repeat(3, minmax(0, 1fr));
    gap: 24px;
  }

  .split-head {
    flex-direction: column;
    align-items: flex-start;
    gap: 16px;
  }

  .split-desc {
    max-width: 520px;
  }

  .about-grid {
    grid-template-columns: minmax(0, 1fr);
    gap: 44px;
  }

  .footer-meta {
    margin-left: 0;
    text-align: left;
  }
}

@media (max-width: 860px) {
  .login-modal {
    grid-template-columns: 1fr;
    width: min(480px, 100%);
  }

  .modal-aside {
    display: none;
  }

  .mobile-brand {
    display: flex;
  }

  .modal-main {
    padding: 30px 28px 24px;
  }
}

@media (max-width: 720px) {
  .site-header {
    padding: 12px 16px;
  }

  .site-header.is-scrolled {
    padding-top: 9px;
    padding-bottom: 9px;
  }

  .nav-actions {
    gap: 8px;
  }

  .nav-btn {
    height: 40px;
    padding: 0 16px;
    font-size: 12px;
  }

  .brand-word {
    font-size: 11.5px;
    letter-spacing: 0.12em;
  }

  .section {
    padding: 76px 20px;
  }

  .section-head.center {
    margin-bottom: 38px;
  }

  .hero {
    padding: 112px 20px 68px;
  }

  .hero h1 {
    font-size: clamp(40px, 11vw, 58px);
  }

  .hero-desc {
    font-size: 14px;
  }

  .hero-actions {
    gap: 10px;
    margin-top: 32px;
  }

  .hero-cta {
    height: 50px;
    padding-left: 22px;
    gap: 12px;
    font-size: 13px;
  }

  .cta-arrow {
    width: 32px;
    height: 32px;
    font-size: 13px;
  }

  .hero-meta {
    margin-top: 38px;
    font-size: 9px;
    gap: 0 12px;
  }

  .hero-meta span {
    gap: 12px;
  }

  .chip-live {
    top: -12px;
    left: 16px;
  }

  .chip-fpy {
    left: 10px;
    bottom: 18px;
    padding: 10px 13px;
  }

  .chip-value {
    font-size: 24px;
  }

  .cap-tabs-wrap {
    margin: 30px 0 38px;
  }

  .cap-tabs {
    border-radius: 22px;
  }

  .cap-tab {
    height: 38px;
    padding: 0 17px;
    font-size: 12px;
  }

  .steps {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 22px;
    margin-top: 46px;
  }

  .twin-points {
    grid-template-columns: 1fr;
    gap: 22px;
    margin-top: 34px;
  }

  .about-stats {
    column-gap: 22px;
  }

  .stack-row {
    margin-top: 42px;
  }

  .cta-section {
    padding: 96px 20px 92px;
  }

  .site-footer {
    padding: 30px 20px;
  }

  .footer-links {
    margin-left: 0;
  }
}

@media (max-width: 520px) {
  .hero-visual {
    margin: 0 -4px;
  }

  .float-chip {
    display: none;
  }

  .steps {
    grid-template-columns: 1fr;
  }

  .nav-btn-ghost {
    display: none;
  }

  .cap-tabs {
    display: flex;
    width: 100%;
  }

  .cap-tab {
    flex: 1 1 42%;
  }

  .about-stats {
    grid-template-columns: 1fr;
  }

  .login-overlay {
    padding: 16px;
  }

  .modal-main {
    padding: 26px 20px 22px;
  }

  .modal-head h2 {
    font-size: 26px;
  }

  .doc-head {
    padding: 22px 20px 14px;
  }

  .doc-body {
    padding: 6px 20px 12px;
  }

  .doc-foot {
    padding: 14px 20px 18px;
  }
}
</style>
