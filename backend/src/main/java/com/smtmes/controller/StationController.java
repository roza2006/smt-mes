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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 单板扫码过站：一块板按工艺路线顺序经过各工序，WIP 按已过站板数统计。
 */
@RestController
@RequestMapping("/api/station")
public class StationController {
    private final MesMapper mapper;
    private final MetricsService metricsService;
    private final RealtimeHub hub;

    public StationController(MesMapper mapper, MetricsService metricsService, RealtimeHub hub) {
        this.mapper = mapper;
        this.metricsService = metricsService;
        this.hub = hub;
    }

    @GetMapping("/wip")
    public Map<String, Object> wip(@RequestParam Long workOrderId) {
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            out.put("success", false);
            out.put("message", "工单不存在");
            return out;
        }
        int totalBoards = mapper.boardsByWorkOrder(workOrderId).size();
        List<Map<String, Object>> steps = CamelCase.list(mapper.workOrderSteps(workOrderId));
        for (Map<String, Object> step : steps) {
            String stepCode = str(step.get("stepCode"));
            int passed = mapper.countBoardsPassedStep(workOrderId, stepCode);
            int progress = totalBoards > 0 ? (int) Math.round(passed * 100D / totalBoards) : 0;
            step.put("passed", passed);
            step.put("boardTotal", totalBoards);
            step.put("progress", progress);
            step.put("status", statusOf(passed, totalBoards));
        }
        out.put("success", true);
        out.put("order", CamelCase.map(order));
        out.put("totalBoards", totalBoards);
        out.put("steps", steps);
        out.put("recentEvents", CamelCase.list(mapper.recentStepEventsByOrder(workOrderId)));
        return out;
    }

    @PostMapping("/scan")
    public Map<String, Object> scan(@RequestBody Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        Long workOrderId = longValue(body == null ? null : body.get("workOrderId"));
        String boardSn = text(body == null ? null : body.get("boardSn")).toUpperCase();
        String stepCode = text(body == null ? null : body.get("stepCode")).toUpperCase();
        if (workOrderId == null || boardSn.isEmpty() || stepCode.isEmpty()) {
            return error("工单、板码和工序不能为空");
        }
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            return error("工单不存在");
        }
        if (!"SCAN".equals(str(order.get("production_mode")))) {
            return error("该工单未启用单板扫码模式");
        }
        String orderStatus = str(order.get("status"));
        if ("已排产".equals(orderStatus)) {
            return error("请先完成首件检验并开始生产");
        }
        if (!"生产中".equals(orderStatus)) {
            return error("当前工单状态为“" + orderStatus + "”，不能扫码过站");
        }
        List<Map<String, Object>> materialItems = CamelCase.list(mapper.bomCheckStatus(workOrderId));
        if (materialItems.isEmpty()) {
            return error("该工单没有 BOM 上料标准，不能扫码过站");
        }
        List<String> missingMaterials = new java.util.ArrayList<>();
        for (Map<String, Object> item : materialItems) {
            String result = str(item.get("latestResult"));
            String expected = str(item.get("expectedBatchNo"));
            String latestBatch = str(item.get("latestBatchNo"));
            if (!"通过".equals(result) || expected == null || !expected.equals(latestBatch)) {
                missingMaterials.add(str(item.get("equipmentCode")) + "/" + str(item.get("slotNo")));
            }
        }
        if (!missingMaterials.isEmpty()) {
            String labels = String.join("、", missingMaterials.subList(0, Math.min(6, missingMaterials.size())));
            return error("上料核对未全部通过，还缺 " + missingMaterials.size() + " 项：" + labels
                    + (missingMaterials.size() > 6 ? " 等" : ""));
        }
        Map<String, Object> board = mapper.boardBySn(boardSn);
        if (board == null) {
            return error("未找到板码：" + boardSn);
        }
        if (!String.valueOf(workOrderId).equals(String.valueOf(board.get("work_order_id")))) {
            return error("该板码不属于当前工单");
        }
        String boardStatus = str(board.get("status"));
        if ("报废".equals(boardStatus) || "已报废".equals(boardStatus)) {
            return error("该板已报废，不能继续过站");
        }
        if (mapper.countOpenDefectsByBoard(boardSn) > 0) {
            return error("该板存在未关闭缺陷，请先完成返修/复检");
        }

        List<Map<String, Object>> steps = mapper.workOrderSteps(workOrderId);
        int stepIndex = -1;
        Map<String, Object> selected = null;
        for (int i = 0; i < steps.size(); i++) {
            if (stepCode.equals(str(steps.get(i).get("step_code")))) {
                stepIndex = i;
                selected = steps.get(i);
                break;
            }
        }
        if (selected == null) {
            return error("该工单没有工序：" + stepCode);
        }
        for (int i = 0; i < stepIndex; i++) {
            Map<String, Object> previous = steps.get(i);
            String previousCode = str(previous.get("step_code"));
            if (mapper.traceEventCount(boardSn, previousCode) == 0) {
                return error("前序工序未完成：" + str(previous.get("step_name")));
            }
        }
        if (mapper.traceEventCount(boardSn, stepCode) > 0) {
            return error("该板已完成该工序，请勿重复过站");
        }

        String operator = AuthContext.displayName();
        if (operator == null || operator.isBlank()) {
            operator = "现场员工";
        }
        String stepName = str(selected.get("step_name"));
        String equipmentCode = str(selected.get("equipment_code"));
        mapper.insertTrace(boardSn, stepCode, stepName, workOrderId, equipmentCode, operator, "",
                "扫码过站", "合格");

        boolean lastStep = stepIndex == steps.size() - 1;
        mapper.updateBoardStatus(boardSn, lastStep ? "良品" : "生产中");
        int totalBoards = mapper.boardsByWorkOrder(workOrderId).size();
        int passed = mapper.countBoardsPassedStep(workOrderId, stepCode);
        int progress = totalBoards > 0 ? (int) Math.round(passed * 100D / totalBoards) : 0;
        String stepStatus = statusOf(passed, totalBoards);
        mapper.updateWorkOrderStepProgress(workOrderId, stepCode, progress, stepStatus);
        mapper.updateWorkOrderCurrentStep(workOrderId, stepName);

        Integer doneQty = null;
        String newOrderStatus = orderStatus;
        Double fpy = null;
        if (lastStep) {
            doneQty = passed;
            int plan = intValue(order.get("plan_qty"));
            newOrderStatus = doneQty >= plan ? "已完工" : "生产中";
            mapper.updateWorkOrderProgress(workOrderId, doneQty, newOrderStatus);
            if (doneQty >= plan) {
                mapper.updateWorkOrderCurrentStep(workOrderId, "包装入库");
            }
            CurrentUser current = AuthContext.get();
            fpy = metricsService.applyFinalScan(workOrderId, current);
        }

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workOrderId", workOrderId);
        payload.put("boardSn", boardSn);
        payload.put("stepCode", stepCode);
        hub.publish("station_scan", payload);

        out.put("success", true);
        out.put("message", "过站成功：" + boardSn + " · " + stepName);
        out.put("boardSn", boardSn);
        out.put("stepCode", stepCode);
        out.put("stepName", stepName);
        out.put("passed", passed);
        out.put("totalBoards", totalBoards);
        out.put("progress", progress);
        out.put("stepStatus", stepStatus);
        out.put("boardStatus", lastStep ? "良品" : "生产中");
        if (doneQty != null) {
            out.put("doneQty", doneQty);
            out.put("orderStatus", newOrderStatus);
            out.put("fpy", fpy);
        }
        return out;
    }

    private static String statusOf(int passed, int total) {
        if (total > 0 && passed >= total) {
            return "DONE";
        }
        return passed > 0 ? "RUNNING" : "PENDING";
    }

    private static Map<String, Object> error(String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", false);
        out.put("message", message);
        return out;
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static int intValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static Long longValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
