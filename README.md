# SMT/PCBA 电子装配车间 MES 质量追溯与质量分析平台

242 班物联网应用系统实践 2 课程项目。  
定位：**以质量追溯为交付形态，以 MES 生产执行为数据内核，以 3D 车间总览为视觉亮点；3D 只在 Web 总览页，不抢主线。**

![Web 车间总览](docs/dashboard.png)

![3D 大屏](docs/twin.png)

![贴装特写镜头](docs/twin_mount.png)

![点击托盘查看 PCBA 追溯](docs/twin_board.png)

## 1. 已实现功能

- 工单执行：计划/完成/进度/当前工序/FPY；
- 工艺路线：锡膏印刷 → SPI → 贴片 → 回流焊 → AOI → 功能测试；
- 质量追溯：单板码正反向追溯、料盘/锡膏/钢网/炉温/设备/人员/检验记录；
- 批次召回：给定料盘批次，反查所有受影响 PCBA；
- 上料防错：BOM 应配料盘 vs 实际料盘核对，不通过自动记录；
- 首件检验：首件合格才允许进入批量生产，不合格锁定工单；
- 质量管理：检验记录、缺陷、返修、复检、放行；
- 工人绩效：产量、FPY、返修数、工时；
- 质量分析：缺陷帕累托、工单 FPY、检验合格率、回流焊峰值温度趋势；
- 3D 车间总览：等轴测视角 + Bloom 霓虹 + 原料仓/成品仓货架 + 主传送带/机台接驳带 + 托盘式 PCBA 流动 + AGV 送料/空托盘小车 + 机械臂 + 粒子 + HUD 面板；7 台 SMT 设备按类型分型建模（印刷机/SPI/贴片机/回流焊/AOI/FCT），带刮刀、激光检测线、吸嘴、料盘、分段温区、AOI 扫描线和返修红色警示框架；支持滚轮缩放、右键平移、双击聚焦；
- 返修闭环：托盘在每站停留触发工序动画；AOI 合格显示绿色边框，不合格显示红色边框并分流到返修支路，返修后恢复淡蓝色并回主线复检；
- HUD 指标：计划/完成/FPY/待处理异常/OEE/WIP、当前工单、FPY 趋势、不良分类、质量告警点击定位；
- 交互控制：视角预设（总览/贴装/检测/回流焊/异常）、自动巡检、暂停/继续仿真、复位、全屏；
- 镜头叙事：总览、贴装、检测、回流焊、异常分流 5 个预设镜头 + 自动巡检；
- 3D 追溯入口：点击托盘或不良板 SN 标签，直接弹出该板 SN、状态、当前工位、物料批次和最近工序记录（数据来自后端追溯接口）；
- 独立 3D 大屏页：菜单“3D 大屏”或直接打开 `http://localhost:5173/?page=twin`，全屏 3D + HUD + 返回管理端/复位/全屏；
- 微信小程序现场端：扫码/输入板码追溯、缺陷上报（支持拍照上传）、返修/复检、上料核对、首件检验、工单查看、个人绩效；
- 模拟数据：Python 脚本生成 20 块板、9 条缺陷、返修记录、追溯事件、绩效和工艺参数。

## 2. 技术架构

```text
Web 管理端（Vue3 + Element Plus + ECharts + Three.js）
        │
微信小程序现场端（原生小程序）
        │
        └──→ SpringBoot + MyBatis REST API（8090）
                    │
                    ├──→ MySQL 8（项目独立实例，端口 3309，库 smt_mes）
                    └──→ 本地 uploads/ 照片文件
```

- 后端：Spring Boot 3.5.6 + MyBatis 3.0.5 + MySQL 8；
- Web：Vue 3 + Vite + Element Plus + ECharts + Three.js；
- 小程序：原生微信小程序，直接微信开发者工具打开；
- 数据：`scripts/gen_data.py` 生成 `backend/src/main/resources/data.sql`；
- 3D：Three.js 程序化低模 + EffectComposer/UnrealBloom + 环境反射，不依赖外部模型文件，不需要 Blender 也能跑。

## 3. 目录结构

```text
E:\iot-project\smt-mes
├─ backend\            SpringBoot 后端
├─ web\                Vue3 Web 管理端
├─ miniprogram\        原生微信小程序现场端
├─ scripts\            启动脚本 + 造数脚本
├─ docs\               演示脚本、接口清单、测试用例、数据库设计、截图
├─ mysql\              项目独立 MySQL 实例的数据与配置（3309）
└─ README.md
```

## 4. 快速启动

### 4.1 一键启动

双击：

```text
E:\iot-project\smt-mes\scripts\start-all.bat
```

会依次启动：

- 项目专用 MySQL：`127.0.0.1:3309`；
- 后端：`http://127.0.0.1:8090`；
- Web：`http://localhost:5173`。

停止后端和 Web：

```text
scripts\stop-all.bat
```

停止项目 MySQL：

```text
scripts\stop-mysql.bat
```

### 4.2 数据库

- 地址：`127.0.0.1:3309`
- 库名：`smt_mes`
- 应用账号：`smt / smt123456`
- root：无密码（项目独立实例，仅本地演示）
- 你机器上原有 MySQL 服务在 3307，本项目**没有动它**；3309 是本项目单独的 MySQL 实例。

> 每次启动后端，`schema.sql` 会重建表，`data.sql` 会重新灌入演示数据。答辩前如果改过数据，重启会恢复初始演示状态。

> 正式部署/公网运行请用生产配置，避免每次重启重置数据：
>
> ```bash
> DB_URL='jdbc:mysql://127.0.0.1:3306/smt_mes?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true' \
> DB_USERNAME=smt DB_PASSWORD='你的密码' \
> java -jar target/smt-mes-backend-1.0.0.jar --spring.profiles.active=prod
> ```
>
> `application-prod.yml` 会关闭 `spring.sql.init`，不会重建表或重灌演示数据。

### 4.3 手动启动（不用 bat）

```powershell
# MySQL（如果 3309 没启动）
& "C:\Program Files\MySQL\MySQL Server 8.0\bin\mysqld.exe" --defaults-file="E:\iot-project\smt-mes\mysql\my.ini" --console

# 后端
cd E:\iot-project\smt-mes\backend
& "E:\iot-project\tools\maven\bin\mvn.cmd" -DskipTests package
java -jar target\smt-mes-backend-1.0.0.jar

# Web
cd E:\iot-project\smt-mes\web
npm.cmd install
npm.cmd run dev
```

## 5. 微信小程序

1. 打开微信开发者工具；
2. 导入项目：`E:\iot-project\smt-mes\miniprogram`；
3. AppID：仓库当前写的是正式小程序 AppID `wx051b3b8162417dcb`；测试号/`touristappid` 只能自己调试；真机调试/体验版请用正式 AppID 并把同学加为开发者；
4. 详情 → 本地设置 → 勾选“不校验合法域名”；
5. 后端保持运行在 `http://127.0.0.1:8090`；
6. 编译后：
   - 首页“扫一扫”用真机扫码；模拟器扫不了就用输入框输入板码；
   - “缺陷上报”选缺陷类型/等级、填位号、可拍照上传；
   - “返修/复检”选择待处理缺陷，填写返修动作和复检结果；
   - “上料核对/首件检验”按工单、设备、Slot 核对料盘，提交首件结果；
   - 工单页看生产中的工单；
   - 我的页看绩效。

### 真机调试注意

- 小程序默认 API 地址是 `http://127.0.0.1:8090/api`，只在开发者工具/同一台电脑有效；
- 真机需要把 `app.js` 里的 `apiBase` 改成电脑局域网 IP，如 `http://192.168.1.100:8090/api`；
- 真机扫码/拍照需要真机调试；如果现场扫码不稳定，直接用“输入板码”，业务逻辑一样；
- 如果真机网络/域名限制麻烦，准备 H5 兜底或直接演示输入板码。

### 小程序“共创”

可以多人共创，但微信小程序没有像在线文档那样的实时协同编辑，推荐用 Git：

1. 在微信公众平台 → 成员管理 → 添加开发者/体验者；
2. 把同一个小程序 AppID 给组员；
3. 代码放 Git 仓库，每人开分支，合并后统一在微信开发者工具编译；
4. 用真机调试/体验版做联合验收。

## 6. 主要接口

详见 [docs/接口清单.md](docs/接口清单.md)。核心接口：

- `GET /api/dashboard/overview` 车间总览；
- `GET /api/workorders` 工单列表；
- `GET /api/workorders/{id}` 工单详情；
- `GET /api/trace/{boardSn}` 单板追溯；
- `GET /api/trace/recall?batch=...` 批次召回；
- `GET /api/quality/overview` 质量分析；
- `GET /api/performance` 绩效；
- `GET /api/mini/tasks` 小程序首页任务；
- `POST /api/mini/report-defect` 小程序缺陷上报；
- `POST /api/mini/rework` 返修/复检；
- `POST /api/files/upload` 照片上传。

## 7. 演示数据

`scripts/gen_data.py` 生成：

- 7 台 SMT 设备；
- 3 个工单；
- 20 块 PCBA（`SN-20261226-0001` ~ `SN-20261226-0020`）；
- 9 条缺陷、20 块板的追溯事件链、返修/复检记录；
- 5 个员工、3 天绩效、60 条回流焊工艺参数。

典型演示：

- 追溯 `SN-20261226-0003`：AOI 立碑、返修中；
- 召回 `RL-20261218-02`：6 块板使用同批次电阻；
- 缺陷帕累托：少锡 3、立碑 2、虚焊 2、连锡 1、锡珠 1。

## 8. 当前边界 / 下一步

当前是可运行 MVP，已覆盖两位老师要求的核心主线；以下可以继续补：

- 登录/角色权限（当前未做登录拦截，演示版开放访问）；
- WebSocket 实时推送（当前看板刷新/重新进入页面更新）；
- 更细的首件检验、换线防错、设备点检页面；
- 更多 SPC/Cp/Cpk 图表和根因规则页；
- 导出召回清单 Excel/PDF；
- 项目报告五部分（需求、设计、实现、测试、总结）；
- 3D 设备模型精细化（当前程序化低模，够课程演示）。

## 8.1 分工、协作和部署

详细的分工、优化目标、Web/小程序职能差别、数据同步、微信小程序拉人/加入、上线发布、部署和 25 张图的要求见：

[优化分工与协作指南](docs/优化分工与协作指南.md)

## 9. 技术说明

- 当前项目没有使用外部 3D 模型文件，3D 场景由 Three.js 程序化生成，所以不打开 Blender 也能演示；已加等轴测相机、Bloom 后处理、仓库货架、AGV、机械臂、粒子与 HUD；
- 如果后续用 Blender 做注塑/贴片机 GLB，可以替换 `SmtLine3D.vue` 里的 `buildMachines`；
- 后端启动端口 8090，是因为本机 8080 已被其他程序占用；Web Vite 代理已指向 8090；
- Maven 用项目内 ASCII 路径 `E:\iot-project\tools\maven`（指向你 E 盘安装的 Maven），避免中文路径在 cmd 下乱码。
