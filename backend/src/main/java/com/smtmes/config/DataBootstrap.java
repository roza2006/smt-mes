package com.smtmes.config;

import com.smtmes.service.AuthService;
import com.smtmes.service.DatabaseScriptRunner;
import com.smtmes.service.MetricsService;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * 启动时只保证表结构存在，不删除业务数据。
 * 演示数据只在空库首次启动时灌入；管理员可通过 /api/admin/reset-demo 显式重置。
 * 登录账号独立于演示数据，重置演示数据不会清空用户。
 */
@Component
public class DataBootstrap implements ApplicationRunner {
    private final DatabaseScriptRunner scriptRunner;
    private final JdbcTemplate jdbcTemplate;
    private final AuthService authService;
    private final MetricsService metricsService;

    public DataBootstrap(DatabaseScriptRunner scriptRunner,
                         JdbcTemplate jdbcTemplate,
                         AuthService authService,
                         MetricsService metricsService) {
        this.scriptRunner = scriptRunner;
        this.jdbcTemplate = jdbcTemplate;
        this.authService = authService;
        this.metricsService = metricsService;
    }

    @Override
    public void run(ApplicationArguments args) {
        runSchema();
        ensureProductionReportStepColumn();
        ensureWorkOrderProductionModeColumn();
        seedDemoDataIfEmpty();
        authService.seedDefaults();
        metricsService.recalculateAll();
    }

    /**
     * 兼容已经存在的旧库：production_report 新增工序字段时做一次轻量迁移。
     */
    private void ensureProductionReportStepColumn() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns " +
                        "where table_schema = database() and table_name = 'production_report' and column_name = 'step_code'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("alter table production_report add column step_code varchar(32) null after worker_name");
        }
    }

    /**
     * 兼容旧库：工单新增生产模式字段。QTY=按数量报工，SCAN=单板扫码过站。
     */
    private void ensureWorkOrderProductionModeColumn() {
        Integer count = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.columns " +
                        "where table_schema = database() and table_name = 'work_order' and column_name = 'production_mode'",
                Integer.class);
        if (count == null || count == 0) {
            jdbcTemplate.execute("alter table work_order add column production_mode varchar(16) not null default 'QTY' after status");
        }
    }

    public void runSchema() {
        scriptRunner.run("schema.sql");
    }

    public void seedDemoDataIfEmpty() {
        Integer equipmentCount = jdbcTemplate.queryForObject("select count(*) from equipment", Integer.class);
        if (equipmentCount == null || equipmentCount == 0) {
            scriptRunner.run("data.sql");
        }
    }
}
