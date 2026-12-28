package com.smtmes.controller;

import com.smtmes.auth.AuthContext;
import com.smtmes.auth.CurrentUser;
import com.smtmes.mapper.MesMapper;
import com.smtmes.service.MetricsService;
import com.smtmes.service.RealtimeHub;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@RestController
@RequestMapping("/api/mini")
public class MiniController {
    private final MesMapper mapper;
    private final RealtimeHub hub;
    private final MetricsService metricsService;

    public MiniController(MesMapper mapper, RealtimeHub hub, MetricsService metricsService) {
        this.mapper = mapper;
        this.hub = hub;
        this.metricsService = metricsService;
    }

    @GetMapping("/tasks")
    public Map<String, Object> tasks() {
        List<Map<String, Object>> workOrders = CamelCase.list(mapper.workOrderList());
        List<Map<String, Object>> defects = CamelCase.list(mapper.defects());
        List<Map<String, Object>> active = new ArrayList<>();
        List<Map<String, Object>> pendingDefects = new ArrayList<>();
        for (Map<String, Object> wo : workOrders) {
            if ("生产中".equals(wo.get("status")) || "已排产".equals(wo.get("status"))) {
                active.add(wo);
            }
        }
        for (Map<String, Object> d : defects) {
            String status = String.valueOf(d.get("status"));
            if (!"已关闭".equals(status) && !"已返修".equals(status) && !"已报废".equals(status)) {
                pendingDefects.add(d);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("workOrders", active);
        out.put("pendingDefects", pendingDefects);
        out.put("performance", performanceForCurrentUser());
        return out;
    }

    @PostMapping("/report-defect")
    public Map<String, Object> reportDefect(@RequestBody Map<String, Object> body) {
        String boardSn = text(body.get("boardSn"));
        String defectType = text(body.get("defectType"));
        String severity = text(body.get("severity"));
        String position = text(body.get("position"));
        String description = text(body.get("description"));
        String photoUrl = text(body.get("photoUrl"));
        String reporter = currentDisplayName("现场员工");
        if (boardSn.isEmpty() || defectType.isEmpty()) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("message", "板码和缺陷类型不能为空");
            return err;
        }
        Map<String, Object> board = mapper.boardBySn(boardSn);
        if (board == null) {
            Map<String, Object> err = new LinkedHashMap<>();
            err.put("success", false);
            err.put("message", "未找到该板码：" + boardSn);
            return err;
        }
        Long workOrderId = Long.valueOf(String.valueOf(board.get("work_order_id")));
        if (mapper.countOpenDefects(boardSn, defectType, position) > 0) {
            Map<String, Object> dup = new LinkedHashMap<>();
            dup.put("success", false);
            dup.put("message", "该板已有待处理的同类型缺陷，请勿重复上报");
            return dup;
        }
        mapper.insertDefect(boardSn, workOrderId, defectType, severity.isEmpty() ? "一般" : severity,
                position, description, photoUrl, reporter);
        mapper.updateBoardStatus(boardSn, "待处理");
        mapper.updateBoardFpy(boardSn, 0);
        mapper.insertTrace(boardSn, "DEFECT", "缺陷上报", workOrderId, "现场",
                reporter, "", defectType + " " + position, "待处理");
        metricsService.recalculateWorkOrderFpy(workOrderId);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("boardSn", boardSn);
        payload.put("defectType", defectType);
        payload.put("position", position);
        hub.publish("defect", payload);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "缺陷已上报，Web 端质量看板会同步更新");
        return out;
    }

    @PostMapping("/rework")
    public Map<String, Object> rework(@RequestBody Map<String, Object> body) {
        Long defectId = Long.valueOf(text(body.get("defectId")));
        String action = text(body.get("action"));
        String result = text(body.get("result"));
        String normalizedResult = result.isEmpty() ? "待复检" : result;
        String operatorName = currentDisplayName("返修员");
        Map<String, Object> defect = mapper.defectById(defectId);
        Map<String, Object> out = new LinkedHashMap<>();
        if (defect == null) {
            out.put("success", false);
            out.put("message", "缺陷记录不存在");
            return out;
        }
        String boardSn = String.valueOf(defect.get("board_sn"));
        Long workOrderId = Long.valueOf(String.valueOf(defect.get("work_order_id")));

        boolean passed = "合格".equals(normalizedResult) || "已复检合格".equals(normalizedResult);
        boolean scrapped = "报废".equals(normalizedResult);
        String defectStatus;
        String boardStatus;
        int fpy;
        if (passed) {
            defectStatus = "已关闭";
            boardStatus = "良品";
            fpy = 100;
        } else if (scrapped) {
            defectStatus = "已报废";
            boardStatus = "报废";
            fpy = 0;
        } else {
            defectStatus = "返修中";
            boardStatus = "返修中";
            fpy = 0;
        }

        mapper.insertRework(defectId, boardSn, action, operatorName, normalizedResult);
        mapper.updateDefectStatus(defectId, defectStatus);
        mapper.updateBoardStatus(boardSn, boardStatus);
        mapper.updateBoardFpy(boardSn, fpy);
        mapper.insertTrace(boardSn, "REWORK", "返修/复检", workOrderId, "返修工位",
                operatorName, "", action + " / " + normalizedResult, defectStatus);
        metricsService.applyRework(AuthContext.get(), workOrderId);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("boardSn", boardSn);
        payload.put("defectId", defectId);
        payload.put("result", normalizedResult);
        hub.publish("rework", payload);

        out.put("success", true);
        out.put("defectStatus", defectStatus);
        out.put("boardStatus", boardStatus);
        out.put("message", passed ? "返修/复检通过，缺陷已关闭"
                : (scrapped ? "已记录报废" : "已记录返修，等待复检"));
        return out;
    }

    @GetMapping("/defects")
    public List<Map<String, Object>> defects() {
        return CamelCase.list(mapper.defects());
    }

    @GetMapping("/performance")
    public List<Map<String, Object>> performance() {
        return performanceForCurrentUser();
    }

    private List<Map<String, Object>> performanceForCurrentUser() {
        List<Map<String, Object>> rows = CamelCase.list(mapper.performance());
        CurrentUser user = AuthContext.get();
        if (user != null && user.workerNo() != null && !user.workerNo().isBlank()) {
            rows.removeIf(row -> !Objects.equals(user.workerNo(), row.get("workerNo")));
        }
        return rows;
    }

    private String currentDisplayName(String fallback) {
        String name = AuthContext.displayName();
        return name == null || name.isBlank() ? fallback : name;
    }

    private static String text(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
