package com.smtmes.controller;

import com.smtmes.auth.AuthContext;
import com.smtmes.mapper.MesMapper;
import com.smtmes.service.RealtimeHub;
import com.smtmes.service.TraceService;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class ProcessController {
    private final MesMapper mapper;
    private final RealtimeHub hub;
    private final TraceService traceService;

    public ProcessController(MesMapper mapper, RealtimeHub hub, TraceService traceService) {
        this.mapper = mapper;
        this.hub = hub;
        this.traceService = traceService;
    }

    @GetMapping("/bom/{workOrderId}")
    public List<Map<String, Object>> bom(@PathVariable Long workOrderId) {
        return CamelCase.list(mapper.bomItems(workOrderId));
    }

    @GetMapping("/material-checks")
    public List<Map<String, Object>> materialChecks(@RequestParam(required = false) Long workOrderId) {
        return CamelCase.list(workOrderId == null
                ? mapper.materialSetups()
                : mapper.materialSetupsByOrder(workOrderId));
    }

    @GetMapping("/material-checks/status")
    public Map<String, Object> materialCheckStatus(@RequestParam Long workOrderId) {
        return buildMaterialStatus(workOrderId);
    }

    @PostMapping("/material-checks")
    public Map<String, Object> checkMaterial(@RequestBody Map<String, Object> body) {
        Long workOrderId = Long.valueOf(text(body.get("workOrderId")));
        String equipmentCode = text(body.get("equipmentCode"));
        String slotNo = text(body.get("slotNo"));
        String batchNo = text(body.get("batchNo"));
        // 操作人由当前登录身份确定，不再信任页面/小程序手工输入
        String operator = AuthContext.displayName();
        if (operator == null || operator.isEmpty()) {
            operator = "现场员工";
        }
        Map<String, Object> out = new LinkedHashMap<>();
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            out.put("success", false);
            out.put("passed", false);
            out.put("message", "工单不存在：" + workOrderId);
            return out;
        }
        if ("首件不合格".equals(order.get("status"))) {
            out.put("success", false);
            out.put("passed", false);
            out.put("message", "该工单首件检验不合格，已锁定；请重新完成首件检验并合格后再上料");
            return out;
        }
        if ("暂停".equals(order.get("status"))) {
            out.put("success", false);
            out.put("passed", false);
            out.put("message", "该工单已暂停，恢复生产后才能上料");
            return out;
        }
        if ("已完工".equals(order.get("status"))) {
            out.put("success", false);
            out.put("passed", false);
            out.put("message", "该工单已完工，不能继续上料");
            return out;
        }
        Map<String, Object> expected = mapper.bomItem(workOrderId, equipmentCode, slotNo);
        if (expected == null) {
            out.put("success", false);
            out.put("passed", false);
            out.put("message", "该工单/设备/Slot 没有上料标准，请检查 BOM 或 Slot");
            return out;
        }
        String expectedBatch = String.valueOf(expected.get("expected_batch_no"));
        String materialName = expected.get("material_name") == null ? "" : String.valueOf(expected.get("material_name"));
        boolean passed = expectedBatch.equals(batchNo);
        mapper.insertMaterialSetup(workOrderId, equipmentCode, slotNo, batchNo,
                materialName, passed ? "通过" : "不通过",
                operator);
        if (passed) {
            traceService.linkMaterialToWorkOrderBoards(workOrderId, equipmentCode, slotNo, batchNo, materialName, operator);
        }
        out.put("success", true);
        out.put("passed", passed);
        out.put("expectedBatch", expectedBatch);
        out.put("actualBatch", batchNo);
        out.put("materialName", expected.get("material_name"));
        out.put("message", passed ? "上料核对通过" : "上料核对不通过：料盘批次与 BOM 不一致，已记录异常");
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workOrderId", workOrderId);
        payload.put("equipmentCode", equipmentCode);
        payload.put("slotNo", slotNo);
        payload.put("passed", passed);
        hub.publish("material_check", payload);
        return out;
    }

    @GetMapping("/first-articles")
    public List<Map<String, Object>> firstArticles(@RequestParam Long workOrderId) {
        return CamelCase.list(mapper.firstArticles(workOrderId));
    }

    @PostMapping("/first-articles")
    public Map<String, Object> firstArticle(@RequestBody Map<String, Object> body) {
        Long workOrderId = Long.valueOf(text(body.get("workOrderId")));
        String boardSn = text(body.get("boardSn"));
        String equipmentCode = text(body.get("equipmentCode"));
        String result = text(body.get("result"));
        // 检验员由当前登录身份确定
        String inspector = AuthContext.displayName();
        if (inspector == null || inspector.isEmpty()) {
            inspector = "质检员";
        }
        String remark = text(body.get("remark"));
        Map<String, Object> out = new LinkedHashMap<>();
        if (boardSn.isEmpty() || !("合格".equals(result) || "不合格".equals(result))) {
            out.put("success", false);
            out.put("message", "板码不能为空，结果只能是合格/不合格");
            return out;
        }
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            out.put("success", false);
            out.put("message", "工单不存在");
            return out;
        }
        if ("暂停".equals(order.get("status"))) {
            out.put("success", false);
            out.put("message", "工单已暂停，恢复生产后才能提交首件检验");
            return out;
        }
        if ("已完工".equals(order.get("status"))) {
            out.put("success", false);
            out.put("message", "工单已完工，不能继续提交首件检验");
            return out;
        }
        if ("SCAN".equals(String.valueOf(order.get("production_mode")))) {
            Map<String, Object> materialStatus = buildMaterialStatus(workOrderId);
            if (intValue(materialStatus.get("total")) == 0) {
                out.put("success", false);
                out.put("message", "该工单没有 BOM 上料标准，请先维护 BOM");
                return out;
            }
            if (!Boolean.TRUE.equals(materialStatus.get("allPassed"))) {
                @SuppressWarnings("unchecked")
                List<String> missing = (List<String>) materialStatus.get("missingLabels");
                String labels = String.join("、", missing.subList(0, Math.min(6, missing.size())));
                out.put("success", false);
                out.put("message", "上料核对未全部通过，还缺 " + missing.size() + " 项：" + labels
                        + (missing.size() > 6 ? " 等" : ""));
                return out;
            }
        }
        Map<String, Object> board = mapper.boardBySn(boardSn);
        if (board == null && "SCAN".equals(String.valueOf(order.get("production_mode")))) {
            out.put("success", false);
            out.put("message", "单板扫码工单已在创建时生成板码，请使用已建档板码提交首件");
            return out;
        }
        if (board == null) {
            String productName = order.get("product_name") == null ? "PCBA" : String.valueOf(order.get("product_name"));
            mapper.insertBoard(boardSn, workOrderId, productName);
            mapper.insertTrace(boardSn, "CREATE", "建板建档", workOrderId, "", inspector, "",
                    "首件检验自动建档", "良品");
            traceService.inheritMaterialsForBoard(workOrderId, boardSn);
        } else if (!String.valueOf(workOrderId).equals(String.valueOf(board.get("work_order_id")))) {
            out.put("success", false);
            out.put("message", "该板码不属于当前工单");
            return out;
        } else {
            traceService.inheritMaterialsForBoard(workOrderId, boardSn);
        }
        mapper.insertFirstArticle(workOrderId, boardSn, equipmentCode, result, inspector, remark);
        mapper.insertFirstArticleInspection(boardSn, workOrderId, result,
                "不合格".equals(result) ? "首件不合格" : null,
                remark, inspector);
        mapper.insertTrace(boardSn, "FIRST_ARTICLE", "首件检验", workOrderId, equipmentCode,
                inspector, "", remark, result);
        mapper.updateWorkOrderStatus(workOrderId, "合格".equals(result) ? "生产中" : "首件不合格");
        if ("合格".equals(result)) {
            String currentStep = order.get("current_step") == null ? null : String.valueOf(order.get("current_step"));
            if (currentStep == null || "待首件".equals(currentStep)) {
                mapper.updateWorkOrderCurrentStep(workOrderId, "锡膏印刷");
                mapper.startPrintStep(workOrderId);
            }
        }
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("workOrderId", workOrderId);
        payload.put("boardSn", boardSn);
        payload.put("result", result);
        hub.publish("first_article", payload);
        out.put("success", true);
        out.put("passed", "合格".equals(result));
        out.put("message", "合格".equals(result) ? "首件通过，工单进入生产" : "首件不合格，工单已锁定");
        return out;
    }

    private Map<String, Object> buildMaterialStatus(Long workOrderId) {
        List<Map<String, Object>> items = CamelCase.list(mapper.bomCheckStatus(workOrderId));
        int passed = 0;
        int failed = 0;
        int pending = 0;
        List<String> missing = new ArrayList<>();
        for (Map<String, Object> item : items) {
            String result = item.get("latestResult") == null ? null : String.valueOf(item.get("latestResult"));
            String expected = item.get("expectedBatchNo") == null ? null : String.valueOf(item.get("expectedBatchNo"));
            String latestBatch = item.get("latestBatchNo") == null ? null : String.valueOf(item.get("latestBatchNo"));
            boolean checkPassed = "通过".equals(result) && expected != null && expected.equals(latestBatch);
            item.put("checkPassed", checkPassed);
            item.put("checkStatus", checkPassed ? "通过" : (result == null ? "未核对" : "不通过"));
            if (checkPassed) {
                passed++;
            } else {
                if (result == null) {
                    pending++;
                } else {
                    failed++;
                }
                missing.add(item.get("equipmentCode") + "/" + item.get("slotNo"));
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("items", items);
        out.put("total", items.size());
        out.put("passed", passed);
        out.put("failed", failed);
        out.put("pending", pending);
        out.put("allPassed", !items.isEmpty() && passed == items.size());
        out.put("missingLabels", missing);
        return out;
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

    private static String text(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
