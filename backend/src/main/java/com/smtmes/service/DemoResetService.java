package com.smtmes.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DemoResetService {
    private static final List<String> DEMO_TABLES = List.of(
            "work_session", "production_report", "performance_daily", "worker", "quality_param", "first_article",
            "bom_item", "rework_record", "defect_record", "inspection_record", "trace_event",
            "board_material", "board", "material_setup", "material_batch", "work_order_step",
            "work_order", "equipment"
    );

    private final JdbcTemplate jdbcTemplate;
    private final DatabaseScriptRunner scriptRunner;
    private final MetricsService metricsService;
    private final AuthService authService;
    private final RealtimeHub realtimeHub;

    public DemoResetService(JdbcTemplate jdbcTemplate,
                            DatabaseScriptRunner scriptRunner,
                            MetricsService metricsService,
                            AuthService authService,
                            RealtimeHub realtimeHub) {
        this.jdbcTemplate = jdbcTemplate;
        this.scriptRunner = scriptRunner;
        this.metricsService = metricsService;
        this.authService = authService;
        this.realtimeHub = realtimeHub;
    }

    public Map<String, Object> reset() {
        jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 0");
        try {
            for (String table : DEMO_TABLES) {
                jdbcTemplate.execute("TRUNCATE TABLE " + table);
            }
        } finally {
            jdbcTemplate.execute("SET FOREIGN_KEY_CHECKS = 1");
        }
        scriptRunner.run("data.sql");
        authService.seedDefaults();
        metricsService.recalculateAll();

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("message", "演示数据已重置");
        realtimeHub.publish("demo_reset", payload);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "演示数据已重置，登录账号保留");
        return out;
    }
}
