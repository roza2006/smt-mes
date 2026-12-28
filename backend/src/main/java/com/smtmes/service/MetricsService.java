package com.smtmes.service;

import com.smtmes.auth.CurrentUser;
import com.smtmes.mapper.MesMapper;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 质量指标与绩效的联动计算。
 *
 * 工单 FPY = 100 * (完成数量 - 发生缺陷的板数) / 完成数量（完成数量为 0 时为 0）。
 * 个人 FPY = 100 * (产出数量 - 返修数量) / 产出数量（无产出时保留 100）。
 * 这些口径是课程演示口径，后续可按真实工厂规则替换。
 */
@Service
public class MetricsService {
    private final MesMapper mapper;
    private final TraceService traceService;

    public MetricsService(MesMapper mapper, TraceService traceService) {
        this.mapper = mapper;
        this.traceService = traceService;
    }

    public void recalculateAll() {
        for (Map<String, Object> order : mapper.workOrderList()) {
            recalculateWorkOrderFpy(longVal(order.get("id")));
        }
        List<Map<String, Object>> rows = mapper.performance();
        for (Map<String, Object> row : rows) {
            int output = intVal(row.get("output_qty"));
            int rework = intVal(row.get("rework_qty"));
            mapper.updatePerformance(longVal(row.get("id")), output, rework, performanceFpy(output, rework));
        }
    }

    public double recalculateWorkOrderFpy(Long workOrderId) {
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            return 0D;
        }
        int done = intVal(order.get("done_qty"));
        int defectBoards = mapper.countDefectBoards(workOrderId);
        double fpy = done > 0
                ? round2(clamp(100D * (done - defectBoards) / done))
                : 0D;
        mapper.updateWorkOrderFpy(workOrderId, fpy);
        return fpy;
    }

    public Map<String, Object> applyProductionReport(Long workOrderId, int qty, String stepCode, CurrentUser user) {
        if (user == null || user.workerNo() == null || user.workerNo().isBlank()) {
            throw new IllegalStateException("当前账号未绑定员工工号，无法报工");
        }
        if (qty <= 0) {
            throw new IllegalStateException("报工数量必须大于 0");
        }
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            throw new IllegalStateException("工单不存在");
        }
        if ("SCAN".equals(str(order.get("production_mode")))) {
            throw new IllegalStateException("该工单已启用单板扫码模式，请使用扫码过站");
        }
        String status = str(order.get("status"));
        if ("首件不合格".equals(status)) {
            throw new IllegalStateException("工单首件不合格，已锁定，不能报工");
        }
        if ("暂停".equals(status)) {
            throw new IllegalStateException("工单已暂停，请恢复生产后再报工");
        }
        if ("已完工".equals(status)) {
            throw new IllegalStateException("工单已完工，不能继续报工");
        }
        if ("已排产".equals(status)) {
            throw new IllegalStateException("请先完成首件检验并开始生产");
        }
        if (!"生产中".equals(status)) {
            throw new IllegalStateException("当前工单状态不能报工");
        }

        int done = intVal(order.get("done_qty"));
        int plan = intVal(order.get("plan_qty"));
        if (done + qty > plan) {
            throw new IllegalStateException("报工数量超过计划数量，剩余 " + Math.max(0, plan - done) + " pcs");
        }

        String selectedStepCode = stepCode == null ? null : stepCode.trim();
        Map<String, Object> selectedStep = null;
        if (selectedStepCode != null && !selectedStepCode.isEmpty()) {
            selectedStep = mapper.workOrderStepByCode(workOrderId, selectedStepCode);
            if (selectedStep == null) {
                throw new IllegalStateException("报工工序不存在：" + selectedStepCode);
            }
        } else {
            String currentStepName = str(order.get("current_step"));
            if (currentStepName != null) {
                for (Map<String, Object> step : mapper.workOrderSteps(workOrderId)) {
                    if (currentStepName.equals(str(step.get("step_name")))) {
                        selectedStep = step;
                        selectedStepCode = str(step.get("step_code"));
                        break;
                    }
                }
            }
        }

        int newDone = done + qty;
        String newStatus = newDone >= plan ? "已完工" : "生产中";
        mapper.insertProductionReport(workOrderId, user.workerNo(), user.displayName(), selectedStepCode, qty);
        mapper.updateWorkOrderProgress(workOrderId, newDone, newStatus);
        adjustPerformance(user.workerNo(), user.displayName(), qty, 0);
        double fpy = recalculateWorkOrderFpy(workOrderId);

        int traceBoards = 0;
        if (selectedStep != null) {
            int oldProgress = intVal(selectedStep.get("progress"));
            int increment = plan > 0 ? (int) Math.ceil(qty * 100D / plan) : 0;
            int newProgress = Math.min(100, oldProgress + increment);
            String stepStatus = newProgress >= 100 ? "DONE" : "RUNNING";
            mapper.updateWorkOrderStepProgress(workOrderId, selectedStepCode, newProgress, stepStatus);
            mapper.updateWorkOrderCurrentStep(workOrderId, str(selectedStep.get("step_name")));
            traceBoards = traceService.writeStepEvents(workOrderId, selectedStep, qty, user);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", selectedStep == null ? "报工成功" : "报工成功 · " + str(selectedStep.get("step_name")));
        out.put("workOrderId", workOrderId);
        out.put("doneQty", newDone);
        out.put("status", newStatus);
        out.put("fpy", fpy);
        out.put("workerNo", user.workerNo());
        out.put("workerName", user.displayName());
        out.put("qty", qty);
        out.put("stepCode", selectedStepCode);
        out.put("traceBoards", traceBoards);
        out.put("workDate", today());
        return out;
    }

    /**
     * 单板扫码模式：最终工序过站时，把本次完成产出计入当前操作员，并刷新工单 FPY。
     */
    public double applyFinalScan(Long workOrderId, CurrentUser user) {
        if (user != null && user.workerNo() != null && !user.workerNo().isBlank()) {
            adjustPerformance(user.workerNo(), user.displayName(), 1, 0);
        }
        return recalculateWorkOrderFpy(workOrderId);
    }

    public void applyRework(CurrentUser user, Long workOrderId) {
        if (user != null && user.workerNo() != null && !user.workerNo().isBlank()) {
            adjustPerformance(user.workerNo(), user.displayName(), 0, 1);
        }
        if (workOrderId != null) {
            recalculateWorkOrderFpy(workOrderId);
        }
    }

    private void adjustPerformance(String workerNo, String workerName, int outputDelta, int reworkDelta) {
        String workDate = today();
        Map<String, Object> row = mapper.performanceByWorkerDate(workerNo, workDate);
        if (row == null) {
            Map<String, Object> worker = mapper.workerByNo(workerNo);
            String shift = worker == null ? "A班" : str(worker.get("shift"));
            String name = workerName != null ? workerName : (worker == null ? workerNo : str(worker.get("name")));
            mapper.insertPerformance(workerNo, name, workDate, shift == null ? "A班" : shift,
                    outputDelta, performanceFpy(outputDelta, reworkDelta), reworkDelta, 0D);
            return;
        }
        int output = Math.max(0, intVal(row.get("output_qty")) + outputDelta);
        int rework = Math.max(0, intVal(row.get("rework_qty")) + reworkDelta);
        mapper.updatePerformance(longVal(row.get("id")), output, rework, performanceFpy(output, rework));
    }

    private double performanceFpy(int output, int rework) {
        if (output <= 0) {
            return 100D;
        }
        return round2(clamp(100D * (output - rework) / output));
    }

    private String today() {
        return LocalDate.now(ZoneId.of("Asia/Shanghai")).toString();
    }

    private double clamp(double value) {
        return Math.max(0D, Math.min(100D, value));
    }

    private double round2(double value) {
        return Math.round(value * 100D) / 100D;
    }

    private int intVal(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }

    private long longVal(Object value) {
        return value instanceof Number ? ((Number) value).longValue() : 0L;
    }

    private String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
