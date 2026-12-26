# -*- coding: utf-8 -*-
"""Generate backend/src/main/resources/data.sql for the SMT MES demo."""
from pathlib import Path
from datetime import datetime, timedelta

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "backend" / "src" / "main" / "resources" / "data.sql"


def q(v):
    if v is None:
        return "NULL"
    if isinstance(v, (int, float)):
        return str(v)
    return "'" + str(v).replace("\\", "\\\\").replace("'", "''") + "'"


lines = []


def insert(table, cols, rows):
    lines.append(f"INSERT INTO {table} ({', '.join(cols)}) VALUES")
    vals = []
    for row in rows:
        vals.append("(" + ", ".join(q(x) for x in row) + ")")
    lines.append(",\n".join(vals) + ";")
    lines.append("")


# equipment
insert(
    "equipment",
    ["code", "name", "type", "status", "current_work_order", "progress", "alert_count", "x", "y", "z", "sort_no", "updated_at"],
    [
        ["EQ-PRINT-01", "锡膏印刷机", "印刷", "RUNNING", "WO-20261226-001", 68, 0, -9.0, 0, 0, 1, "2026-12-26 12:00:00"],
        ["EQ-SPI-01", "SPI 检测机", "检测", "RUNNING", "WO-20261226-001", 64, 0, -6.0, 0, 0, 2, "2026-12-26 12:00:00"],
        ["EQ-MOUNT-01", "贴片机 1", "贴片", "RUNNING", "WO-20261226-001", 60, 0, -3.0, 0, 0, 3, "2026-12-26 12:00:00"],
        ["EQ-MOUNT-02", "贴片机 2", "贴片", "ALARM", "WO-20261226-001", 55, 2, 0.0, 0, 0, 4, "2026-12-26 12:00:00"],
        ["EQ-REFLOW-01", "回流焊", "焊接", "RUNNING", "WO-20261226-001", 50, 0, 3.0, 0, 0, 5, "2026-12-26 12:00:00"],
        ["EQ-AOI-01", "AOI 检测机", "检测", "ALARM", "WO-20261226-001", 46, 3, 6.0, 0, 0, 6, "2026-12-26 12:00:00"],
        ["EQ-FCT-01", "功能测试", "测试", "RUNNING", "WO-20261226-001", 40, 0, 9.0, 0, 0, 7, "2026-12-26 12:00:00"],
    ],
)

# work orders
insert(
    "work_order",
    ["order_no", "product_name", "plan_qty", "done_qty", "status", "line_name", "current_step", "fpy", "planned_start", "planned_end"],
    [
        ["WO-20261226-001", "工控板 PCBA-CTRL-V2", 500, 320, "生产中", "SMT-1", "回流焊", 96.20, "2026-12-26 08:00:00", "2026-12-26 18:00:00"],
        ["WO-20261226-002", "电源板 PCBA-PWR-V1", 300, 0, "已排产", "SMT-1", "待首件", 0.00, "2026-12-26 18:00:00", "2026-12-27 08:00:00"],
        ["WO-20261225-003", "传感器板 PCBA-SENSOR-V3", 200, 200, "已完工", "SMT-1", "包装入库", 98.50, "2026-12-25 08:00:00", "2026-12-25 18:00:00"],
    ],
)

# steps
steps = []
for wo, steps_def in [
    (1, [("PRINT", "锡膏印刷", "EQ-PRINT-01", "DONE", 100), ("SPI", "SPI 检测", "EQ-SPI-01", "DONE", 100),
         ("MOUNT", "贴片", "EQ-MOUNT-01", "RUNNING", 80), ("REFLOW", "回流焊", "EQ-REFLOW-01", "RUNNING", 60),
         ("AOI", "AOI 检测", "EQ-AOI-01", "PENDING", 0), ("FCT", "功能测试", "EQ-FCT-01", "PENDING", 0)]),
    (2, [("PRINT", "锡膏印刷", "EQ-PRINT-01", "PENDING", 0), ("SPI", "SPI 检测", "EQ-SPI-01", "PENDING", 0)]),
    (3, [("PRINT", "锡膏印刷", "EQ-PRINT-01", "DONE", 100), ("SPI", "SPI 检测", "EQ-SPI-01", "DONE", 100),
         ("MOUNT", "贴片", "EQ-MOUNT-01", "DONE", 100), ("REFLOW", "回流焊", "EQ-REFLOW-01", "DONE", 100),
         ("AOI", "AOI 检测", "EQ-AOI-01", "DONE", 100), ("FCT", "功能测试", "EQ-FCT-01", "DONE", 100)]),
]:
    for code, name, eq, status, progress in steps_def:
        steps.append([wo, code, name, eq, status, progress])
insert("work_order_step", ["work_order_id", "step_code", "step_name", "equipment_code", "status", "progress"], steps)

# BOM / 上料防错标准
insert(
    "bom_item",
    ["work_order_id", "equipment_code", "slot_no", "expected_batch_no", "material_name", "expected_material_code"],
    [
        [1, "EQ-PRINT-01", "P1", "SP-20261220-A", "锡膏 SAC305", "SOLDER-PASTE"],
        [1, "EQ-PRINT-01", "S1", "ST-2026-05", "钢网 ST-2026-05", "STENCIL"],
        [1, "EQ-MOUNT-01", "F1", "RL-20261218-01", "贴片电容 100nF", "CAP-100NF"],
        [1, "EQ-MOUNT-01", "F2", "RL-20261218-02", "贴片电阻 10kΩ", "RES-10K"],
        [1, "EQ-MOUNT-02", "F1", "RL-20261218-03", "贴片电阻 10kΩ", "RES-10K"],
        [1, "EQ-MOUNT-01", "F3", "RL-20261215-04", "MCU STM32F103", "MCU-STM32"],
        [1, "EQ-REFLOW-01", "RF1", "RF-2026-12-A", "炉温曲线 RF-2026-12-A", "REFLOW-PROFILE"],
    ],
)

# 首件检验
insert(
    "first_article",
    ["work_order_id", "board_sn", "equipment_code", "result", "inspector", "remark", "check_time"],
    [
        [1, "SN-20261226-0001", "EQ-AOI-01", "合格", "质检员A", "首件检验通过，允许批量生产", "2026-12-26 09:10:00"],
    ],
)

# material batches
insert(
    "material_batch",
    ["batch_no", "material_code", "material_name", "supplier", "incoming_date", "qty", "status"],
    [
        ["SP-20261220-A", "SOLDER-PASTE", "锡膏 SAC305", "Alpha", "2026-12-20 09:00:00", 20, "使用中"],
        ["RL-20261218-01", "CAP-100NF", "贴片电容 100nF", "Murata", "2026-12-18 09:00:00", 5000, "使用中"],
        ["RL-20261218-02", "RES-10K", "贴片电阻 10kΩ", "Yageo", "2026-12-18 09:00:00", 5000, "使用中"],
        ["RL-20261218-03", "RES-10K", "贴片电阻 10kΩ", "Yageo", "2026-12-18 09:00:00", 5000, "使用中"],
        ["RL-20261215-04", "MCU-STM32", "MCU STM32F103", "ST", "2026-12-15 09:00:00", 2000, "使用中"],
        ["ST-2026-05", "STENCIL", "钢网 ST-2026-05", "自制", "2026-12-10 09:00:00", 1, "使用中"],
        ["RF-2026-12-A", "REFLOW-PROFILE", "炉温曲线 RF-2026-12-A", "工艺", "2026-12-10 09:00:00", 1, "使用中"],
    ],
)

# material setup
insert(
    "material_setup",
    ["work_order_id", "equipment_code", "slot_no", "material_batch_id", "batch_no", "material_name", "check_result", "operator", "setup_time"],
    [
        [1, "EQ-PRINT-01", "P1", 1, "SP-20261220-A", "锡膏 SAC305", "通过", "王五", "2026-12-26 08:10:00"],
        [1, "EQ-PRINT-01", "S1", 6, "ST-2026-05", "钢网 ST-2026-05", "通过", "王五", "2026-12-26 08:15:00"],
        [1, "EQ-MOUNT-01", "F1", 2, "RL-20261218-01", "贴片电容 100nF", "通过", "张三", "2026-12-26 08:20:00"],
        [1, "EQ-MOUNT-01", "F2", 3, "RL-20261218-02", "贴片电阻 10kΩ", "通过", "张三", "2026-12-26 08:22:00"],
        [1, "EQ-MOUNT-02", "F1", 4, "RL-20261218-03", "贴片电阻 10kΩ", "通过", "李四", "2026-12-26 08:25:00"],
        [1, "EQ-MOUNT-01", "F3", 5, "RL-20261215-04", "MCU STM32F103", "通过", "张三", "2026-12-26 08:28:00"],
        [1, "EQ-REFLOW-01", "RF1", 7, "RF-2026-12-A", "炉温曲线 RF-2026-12-A", "通过", "王五", "2026-12-26 08:30:00"],
    ],
)

# boards
DEFECT_MAP = {
    2: ("少锡", "一般", "C1", "SPI 锡膏体积偏低，已返修", "已关闭"),
    3: ("立碑", "严重", "R1", "AOI 检测到 R1 立碑，疑似回流焊两端受热不均", "返修中"),
    5: ("少锡", "一般", "C1", "SPI 锡膏体积偏低，已返修", "已返修"),
    7: ("少锡", "一般", "C1", "SPI 锡膏体积偏低，已返修", "已返修"),
    9: ("立碑", "严重", "R1", "AOI 检测到 R1 立碑，已返修", "已关闭"),
    11: ("虚焊", "严重", "U1", "AOI 检测到 U1 虚焊，已返修", "已返修"),
    12: ("虚焊", "严重", "U1", "AOI 检测到 U1 虚焊，FCT 通信失败", "待处理"),
    15: ("连锡", "一般", "R1", "R1 连锡，已完成返修", "已关闭"),
    18: ("锡珠", "一般", "C1", "C1 旁发现锡珠，已完成返修", "已关闭"),
}

boards = []
for i in range(1, 21):
    sn = f"SN-20261226-{i:04d}"
    if i == 3:
        status, fpy = "返修中", 0
    elif i == 12:
        status, fpy = "待处理", 0
    elif i in DEFECT_MAP:
        status, fpy = "已返修", 100
    else:
        status, fpy = "良品", 100
    boards.append([sn, 1, "工控板 PCBA-CTRL-V2", status, fpy, f"2026-12-26 09:{i:02d}:00"])
insert("board", ["board_sn", "work_order_id", "product_name", "status", "fpy", "created_at"], boards)

# board material mapping
bm = []
for i in range(1, 21):
    sn = f"SN-20261226-{i:04d}"
    bm.append([sn, "RL-20261218-01", "贴片电容 100nF", "C1"])
    bm.append([sn, "RL-20261215-04", "MCU STM32F103", "U1"])
    if i <= 6:
        bm.append([sn, "RL-20261218-02", "贴片电阻 10kΩ", "R1"])
    else:
        bm.append([sn, "RL-20261218-03", "贴片电阻 10kΩ", "R1"])
insert("board_material", ["board_sn", "batch_no", "material_name", "position"], bm)

# inspections
insp = []
base = datetime(2026, 12, 26, 9, 30)
for i in range(1, 21):
    sn = f"SN-20261226-{i:04d}"
    t = base + timedelta(minutes=i * 2)
    if i in DEFECT_MAP:
        d = DEFECT_MAP[i]
        insp.append([sn, 1, "AOI", "AOI 检测", "不合格", d[0], d[2], d[3], "质检员A", t.strftime("%Y-%m-%d %H:%M:%S")])
    else:
        insp.append([sn, 1, "AOI", "AOI 检测", "合格", None, None, "无缺陷", "质检员A", t.strftime("%Y-%m-%d %H:%M:%S")])
    fct_result = "不合格" if i == 12 else "合格"
    insp.append([sn, 1, "FCT", "功能测试", fct_result, "虚焊" if i == 12 else None,
                 "U1" if i == 12 else None, "通信测试失败" if i == 12 else "3.3V/通信正常",
                 "质检员B", (t + timedelta(minutes=2)).strftime("%Y-%m-%d %H:%M:%S")])
insert("inspection_record", ["board_sn", "work_order_id", "inspection_type", "step_name", "result", "defect_type", "defect_position", "measured_value", "inspector", "inspect_time"], insp)

# defects
defect_rows = []
defect_ids = {}
for idx, (i, d) in enumerate(sorted(DEFECT_MAP.items()), start=1):
    sn = f"SN-20261226-{i:04d}"
    defect_ids[i] = idx
    report_time = datetime(2026, 12, 26, 10, 15) + timedelta(minutes=(idx - 1) * 10)
    defect_rows.append([sn, 1, d[0], d[1], d[2], d[3], "", d[4], "质检员A", report_time.strftime("%Y-%m-%d %H:%M:%S")])
insert("defect_record", ["board_sn", "work_order_id", "defect_type", "severity", "position", "description", "photo_url", "status", "reporter", "report_time"], defect_rows)

# rework
rework_rows = []
for i, d in sorted(DEFECT_MAP.items()):
    if d[4] == "待处理":
        continue
    result = "待复检" if d[4] == "返修中" else "合格"
    action = {
        "立碑": "补焊并校正贴片偏移",
        "少锡": "补锡",
        "虚焊": "补焊",
        "连锡": "清除连锡",
        "锡珠": "清除锡珠",
    }.get(d[0], "返修处理")
    rework_time = datetime(2026, 12, 26, 10, 30) + timedelta(minutes=(defect_ids[i] - 1) * 10)
    rework_rows.append([defect_ids[i], f"SN-20261226-{i:04d}", action, "孙七", result, rework_time.strftime("%Y-%m-%d %H:%M:%S")])
insert("rework_record", ["defect_id", "board_sn", "action", "operator", "result", "rework_time"], rework_rows)

# trace events
events = []
for i in range(1, 21):
    sn = f"SN-20261226-{i:04d}"
    t0 = datetime(2026, 12, 26, 9, 0) + timedelta(minutes=i * 2)
    resistor_batch = "RL-20261218-02" if i <= 6 else "RL-20261218-03"
    has_defect = i in DEFECT_MAP
    events.extend([
        [sn, "MATERIAL", "上料核对", 1, "EQ-MOUNT-01", "张三", "RL-20261218-01", "C1 料盘核对通过", "合格", t0.strftime("%Y-%m-%d %H:%M:%S")],
        [sn, "PRINT", "锡膏印刷", 1, "EQ-PRINT-01", "王五", "SP-20261220-A", "压力=5.2kg 速度=25mm/s", "合格", (t0 + timedelta(minutes=2)).strftime("%Y-%m-%d %H:%M:%S")],
        [sn, "SPI", "SPI 检测", 1, "EQ-SPI-01", "质检员A", "SP-20261220-A", "锡膏体积=0.82mm³", "不合格" if i == 7 else "合格", (t0 + timedelta(minutes=4)).strftime("%Y-%m-%d %H:%M:%S")],
        [sn, "MOUNT", "贴片", 1, "EQ-MOUNT-01", "张三", resistor_batch, "程序=CTRL-V2-001", "合格", (t0 + timedelta(minutes=6)).strftime("%Y-%m-%d %H:%M:%S")],
        [sn, "REFLOW", "回流焊", 1, "EQ-REFLOW-01", "王五", "RF-2026-12-A", "峰值温度=245℃ 液相时间=52s", "合格", (t0 + timedelta(minutes=8)).strftime("%Y-%m-%d %H:%M:%S")],
        [sn, "AOI", "AOI 检测", 1, "EQ-AOI-01", "质检员A", "", "发现缺陷" if has_defect else "无缺陷", "不合格" if has_defect else "合格", (t0 + timedelta(minutes=10)).strftime("%Y-%m-%d %H:%M:%S")],
        [sn, "FCT", "功能测试", 1, "EQ-FCT-01", "质检员B", "", "3.3V/通信测试", "不合格" if i == 12 else "合格", (t0 + timedelta(minutes=12)).strftime("%Y-%m-%d %H:%M:%S")],
    ])
    if has_defect:
        d = DEFECT_MAP[i]
        events.append([sn, "DEFECT", "缺陷上报", 1, "EQ-AOI-01", "质检员A", "", d[0] + " " + d[2], "待处理", (t0 + timedelta(minutes=13)).strftime("%Y-%m-%d %H:%M:%S")])
        if d[4] != "待处理":
            action = {
                "立碑": "补焊并校正偏移",
                "少锡": "补锡",
                "虚焊": "补焊",
                "连锡": "清除连锡",
                "锡珠": "清除锡珠",
            }.get(d[0], "返修处理")
            events.append([sn, "REWORK", "返修", 1, "返修工位", "孙七", "", action, "返修中" if d[4] == "返修中" else "已返修", (t0 + timedelta(minutes=20)).strftime("%Y-%m-%d %H:%M:%S")])
            if d[4] != "返修中":
                events.append([sn, "RECHECK", "复检", 1, "AOI", "质检员A", "", "复检通过", "合格", (t0 + timedelta(minutes=25)).strftime("%Y-%m-%d %H:%M:%S")])
insert("trace_event", ["board_sn", "event_type", "event_name", "work_order_id", "equipment_code", "operator", "material_batch", "parameter", "result", "event_time"], events)

# workers
insert(
    "worker",
    ["worker_no", "name", "role", "shift", "team"],
    [
        ["W001", "张三", "操作工", "A班", "SMT-1"],
        ["W002", "李四", "操作工", "A班", "SMT-1"],
        ["W003", "王五", "操作工", "B班", "SMT-1"],
        ["W004", "赵六", "质检员", "A班", "质量组"],
        ["W005", "孙七", "返修员", "A班", "返修组"],
    ],
)

# performance
perf = []
for d in ["2026-12-24", "2026-12-25", "2026-12-26"]:
    for no, name, shift, out, fpy, rw in [
        ("W001", "张三", "A班", 128, 98.40, 2),
        ("W002", "李四", "A班", 116, 96.80, 4),
        ("W003", "王五", "B班", 134, 97.90, 3),
        ("W004", "赵六", "A班", 0, 100.00, 0),
        ("W005", "孙七", "A班", 0, 100.00, 0),
    ]:
        perf.append([no, name, d, shift, out, fpy, rw, 8.0])
insert("performance_daily", ["worker_no", "worker_name", "work_date", "shift", "output_qty", "fpy", "rework_qty", "work_hours"], perf)

# quality params
params = []
base = datetime(2026, 12, 26, 8, 0)
for i in range(20):
    t = (base + timedelta(minutes=i * 10)).strftime("%Y-%m-%d %H:%M:%S")
    peak = 244 + (i % 5) - 2
    params.append([1, "EQ-REFLOW-01", "峰值温度", peak, 240, 250, t])
    params.append([1, "EQ-REFLOW-01", "液相线以上时间", 49 + (i % 7), 45, 60, t])
    params.append([1, "EQ-REFLOW-01", "温区1温度", 155 + (i % 4), 150, 160, t])
insert("quality_param", ["work_order_id", "equipment_code", "param_name", "param_value", "standard_min", "standard_max", "record_time"], params)

OUT.write_text("\n".join(lines), encoding="utf-8")
print("wrote", OUT, "bytes", OUT.stat().st_size)
