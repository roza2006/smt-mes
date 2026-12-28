CREATE TABLE IF NOT EXISTS equipment (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    type VARCHAR(64),
    status VARCHAR(32) NOT NULL DEFAULT 'RUNNING',
    current_work_order VARCHAR(64),
    progress INT DEFAULT 0,
    alert_count INT DEFAULT 0,
    x DECIMAL(8,2) DEFAULT 0,
    y DECIMAL(8,2) DEFAULT 0,
    z DECIMAL(8,2) DEFAULT 0,
    sort_no INT DEFAULT 0,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS work_order (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_no VARCHAR(64) NOT NULL UNIQUE,
    product_name VARCHAR(120) NOT NULL,
    plan_qty INT NOT NULL DEFAULT 0,
    done_qty INT NOT NULL DEFAULT 0,
    status VARCHAR(32) NOT NULL DEFAULT '已排产',
    production_mode VARCHAR(16) NOT NULL DEFAULT 'QTY',
    line_name VARCHAR(64) DEFAULT 'SMT-1',
    current_step VARCHAR(80),
    fpy DECIMAL(5,2) DEFAULT 0,
    planned_start DATETIME,
    planned_end DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS work_order_step (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    step_code VARCHAR(32) NOT NULL,
    step_name VARCHAR(80) NOT NULL,
    equipment_code VARCHAR(64),
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    progress INT DEFAULT 0,
    start_time DATETIME,
    end_time DATETIME,
    INDEX idx_step_order (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS material_batch (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    batch_no VARCHAR(64) NOT NULL UNIQUE,
    material_code VARCHAR(64),
    material_name VARCHAR(120),
    supplier VARCHAR(120),
    incoming_date DATETIME,
    qty INT DEFAULT 0,
    status VARCHAR(32) DEFAULT '使用中'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS material_setup (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    equipment_code VARCHAR(64),
    slot_no VARCHAR(32),
    material_batch_id BIGINT,
    batch_no VARCHAR(64),
    material_name VARCHAR(120),
    check_result VARCHAR(32) DEFAULT '通过',
    operator VARCHAR(64),
    setup_time DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS board (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    board_sn VARCHAR(64) NOT NULL UNIQUE,
    work_order_id BIGINT NOT NULL,
    product_name VARCHAR(120),
    status VARCHAR(32) DEFAULT '良品',
    fpy DECIMAL(5,2) DEFAULT 100,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_board_order (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS board_material (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    board_sn VARCHAR(64) NOT NULL,
    batch_no VARCHAR(64) NOT NULL,
    material_name VARCHAR(120),
    position VARCHAR(32),
    INDEX idx_bm_board (board_sn),
    INDEX idx_bm_batch (batch_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS inspection_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    board_sn VARCHAR(64) NOT NULL,
    work_order_id BIGINT,
    inspection_type VARCHAR(32) NOT NULL,
    step_name VARCHAR(80),
    result VARCHAR(16) NOT NULL,
    defect_type VARCHAR(80),
    defect_position VARCHAR(64),
    measured_value VARCHAR(120),
    inspector VARCHAR(64),
    inspect_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_insp_board (board_sn)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS defect_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    board_sn VARCHAR(64) NOT NULL,
    work_order_id BIGINT,
    defect_type VARCHAR(80) NOT NULL,
    severity VARCHAR(16) DEFAULT '一般',
    position VARCHAR(64),
    description VARCHAR(500),
    photo_url VARCHAR(300),
    status VARCHAR(32) DEFAULT '待处理',
    reporter VARCHAR(64),
    report_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_defect_board (board_sn),
    INDEX idx_defect_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS rework_record (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    defect_id BIGINT NOT NULL,
    board_sn VARCHAR(64) NOT NULL,
    action VARCHAR(300),
    operator VARCHAR(64),
    result VARCHAR(32),
    rework_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_rework_defect (defect_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS trace_event (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    board_sn VARCHAR(64) NOT NULL,
    event_type VARCHAR(32) NOT NULL,
    event_name VARCHAR(80) NOT NULL,
    work_order_id BIGINT,
    equipment_code VARCHAR(64),
    operator VARCHAR(64),
    material_batch VARCHAR(64),
    parameter VARCHAR(300),
    result VARCHAR(64),
    event_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_trace_board (board_sn),
    INDEX idx_trace_batch (material_batch)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS worker (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    worker_no VARCHAR(32) NOT NULL UNIQUE,
    name VARCHAR(64) NOT NULL,
    role VARCHAR(32),
    shift VARCHAR(16),
    team VARCHAR(32)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS performance_daily (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    worker_no VARCHAR(32) NOT NULL,
    worker_name VARCHAR(64),
    work_date DATE NOT NULL,
    shift VARCHAR(16),
    output_qty INT DEFAULT 0,
    fpy DECIMAL(5,2) DEFAULT 0,
    rework_qty INT DEFAULT 0,
    work_hours DECIMAL(5,2) DEFAULT 0,
    INDEX idx_perf_date (work_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS quality_param (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT,
    equipment_code VARCHAR(64),
    param_name VARCHAR(80),
    param_value DECIMAL(10,2),
    standard_min DECIMAL(10,2),
    standard_max DECIMAL(10,2),
    record_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_param_equipment (equipment_code),
    INDEX idx_param_time (record_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS bom_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    equipment_code VARCHAR(64) NOT NULL,
    slot_no VARCHAR(32) NOT NULL,
    expected_batch_no VARCHAR(64) NOT NULL,
    material_name VARCHAR(120),
    expected_material_code VARCHAR(64),
    INDEX idx_bom_order (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS first_article (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    board_sn VARCHAR(64) NOT NULL,
    equipment_code VARCHAR(64),
    result VARCHAR(16) NOT NULL,
    inspector VARCHAR(64),
    remark VARCHAR(300),
    check_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_fa_order (work_order_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS auth_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    display_name VARCHAR(64),
    role VARCHAR(32) NOT NULL DEFAULT 'OPERATOR',
    worker_no VARCHAR(32) UNIQUE,
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS production_report (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    work_order_id BIGINT NOT NULL,
    worker_no VARCHAR(32),
    worker_name VARCHAR(64),
    step_code VARCHAR(32),
    qty INT NOT NULL DEFAULT 0,
    report_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_report_order (work_order_id),
    INDEX idx_report_worker (worker_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS work_session (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    worker_no VARCHAR(32) NOT NULL,
    worker_name VARCHAR(64),
    work_date DATE NOT NULL,
    shift VARCHAR(16),
    clock_in DATETIME NOT NULL,
    clock_out DATETIME,
    work_hours DECIMAL(5,2) DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'OPEN',
    INDEX idx_session_worker_date (worker_no, work_date),
    INDEX idx_session_date (work_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
