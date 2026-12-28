package com.smtmes.controller;

import com.smtmes.auth.AuthContext;
import com.smtmes.auth.CurrentUser;
import com.smtmes.mapper.MesMapper;
import com.smtmes.service.BoardService;
import com.smtmes.service.MetricsService;
import com.smtmes.service.RealtimeHub;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workorders")
public class WorkOrderController {
    private static final String[][] ROUTE = {
            {"PRINT", "锡膏印刷", "EQ-PRINT-01"},
            {"SPI", "SPI 检测", "EQ-SPI-01"},
            {"MOUNT", "贴片", "EQ-MOUNT-01"},
            {"REFLOW", "回流焊", "EQ-REFLOW-01"},
            {"AOI", "AOI 检测", "EQ-AOI-01"},
            {"FCT", "功能测试", "EQ-FCT-01"}
    };

    private final MesMapper mapper;
    private final MetricsService metricsService;
    private final RealtimeHub hub;
    private final BoardService boardService;

    public WorkOrderController(MesMapper mapper, MetricsService metricsService, RealtimeHub hub,
                               BoardService boardService) {
        this.mapper = mapper;
        this.metricsService = metricsService;
        this.hub = hub;
        this.boardService = boardService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return CamelCase.list(mapper.workOrderList());
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        Map<String, Object> order = CamelCase.map(mapper.workOrderById(id));
        List<Map<String, Object>> steps = CamelCase.list(mapper.workOrderSteps(id));
        List<Map<String, Object>> reports = CamelCase.list(mapper.productionReports(id));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("order", order);
        out.put("steps", steps);
        out.put("reports", reports);
        return out;
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!AuthContext.hasRole("ADMIN", "QUALITY")) {
            out.put("success", false);
            out.put("message", "当前角色无权新增工单");
            return out;
        }
        String productName = text(body == null ? null : body.get("productName"));
        int planQty = intValue(body == null ? null : body.get("planQty"));
        if (productName.isEmpty()) {
            out.put("success", false);
            out.put("message", "产品名称不能为空");
            return out;
        }
        if (planQty <= 0) {
            out.put("success", false);
            out.put("message", "计划数量必须大于 0");
            return out;
        }
        String orderNo = text(body.get("orderNo")).toUpperCase();
        if (orderNo.isEmpty()) {
            orderNo = nextOrderNo();
        }
        if (orderNo.length() > 64) {
            out.put("success", false);
            out.put("message", "工单号长度不能超过 64 个字符");
            return out;
        }
        if (mapper.workOrderByNo(orderNo) != null) {
            out.put("success", false);
            out.put("message", "工单号已存在：" + orderNo);
            return out;
        }
        Long sourceBomId = longValue(body.get("copyBomFrom"));
        if (sourceBomId != null && mapper.workOrderById(sourceBomId) == null) {
            out.put("success", false);
            out.put("message", "BOM 来源工单不存在");
            return out;
        }

        String productionMode = text(body.get("productionMode")).toUpperCase();
        if (!"SCAN".equals(productionMode)) {
            productionMode = "QTY";
        }
        if ("SCAN".equals(productionMode) && planQty > 2000) {
            out.put("success", false);
            out.put("message", "单板扫码模式的计划数量不能超过 2000");
            return out;
        }

        String lineName = text(body.get("lineName"));
        mapper.insertWorkOrder(orderNo, productName, planQty, productionMode,
                lineName.isEmpty() ? "SMT-1" : lineName,
                optionalText(body.get("plannedStart")), optionalText(body.get("plannedEnd")));
        Map<String, Object> created = mapper.workOrderByNo(orderNo);
        Long id = longValue(created.get("id"));
        for (String[] step : ROUTE) {
            mapper.insertWorkOrderStep(id, step[0], step[1], step[2]);
        }
        if (sourceBomId != null) {
            mapper.copyBomItems(sourceBomId, id);
        }
        int generatedBoards = 0;
        if ("SCAN".equals(productionMode)) {
            String operator = AuthContext.displayName();
            if (operator == null || operator.isBlank()) {
                operator = "管理员";
            }
            generatedBoards = boardService.generateBoards(id, productName, planQty, operator, "待生产").size();
        }

        Map<String, Object> order = CamelCase.map(mapper.workOrderById(id));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", id);
        payload.put("orderNo", orderNo);
        payload.put("productionMode", productionMode);
        hub.publish("work_order_create", payload);

        out.put("success", true);
        out.put("message", "工单已创建：" + orderNo
                + ("SCAN".equals(productionMode) ? "，已生成 " + generatedBoards + " 个板码" : ""));
        out.put("order", order);
        out.put("generatedBoards", generatedBoards);
        return out;
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!AuthContext.hasRole("ADMIN", "QUALITY")) {
            out.put("success", false);
            out.put("message", "当前角色无权编辑工单");
            return out;
        }
        Map<String, Object> order = mapper.workOrderById(id);
        if (order == null) {
            out.put("success", false);
            out.put("message", "工单不存在");
            return out;
        }
        String productName = text(body == null ? null : body.get("productName"));
        int planQty = intValue(body == null ? null : body.get("planQty"));
        int doneQty = intValue(order.get("done_qty"));
        if (productName.isEmpty()) {
            out.put("success", false);
            out.put("message", "产品名称不能为空");
            return out;
        }
        if (planQty <= 0) {
            out.put("success", false);
            out.put("message", "计划数量必须大于 0");
            return out;
        }
        if (planQty < doneQty) {
            out.put("success", false);
            out.put("message", "计划数量不能小于已完成数量 " + doneQty);
            return out;
        }
        String lineName = text(body.get("lineName"));
        mapper.updateWorkOrder(id, productName, planQty,
                lineName.isEmpty() ? "SMT-1" : lineName,
                optionalText(body.get("plannedStart")), optionalText(body.get("plannedEnd")));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", id);
        hub.publish("work_order_update", payload);

        out.put("success", true);
        out.put("message", "工单已更新");
        out.put("order", CamelCase.map(mapper.workOrderById(id)));
        return out;
    }

    @PostMapping("/{id}/pause")
    public Map<String, Object> pause(@PathVariable Long id) {
        return changeStatus(id, "生产中", "暂停", "工单已暂停");
    }

    @PostMapping("/{id}/resume")
    public Map<String, Object> resume(@PathVariable Long id) {
        return changeStatus(id, "暂停", "生产中", "工单已恢复生产");
    }

    private Map<String, Object> changeStatus(Long id, String from, String to, String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!AuthContext.hasRole("ADMIN", "QUALITY")) {
            out.put("success", false);
            out.put("message", "当前角色无权变更工单状态");
            return out;
        }
        Map<String, Object> order = mapper.workOrderById(id);
        if (order == null) {
            out.put("success", false);
            out.put("message", "工单不存在");
            return out;
        }
        String status = String.valueOf(order.get("status"));
        if (!from.equals(status)) {
            out.put("success", false);
            out.put("message", "当前状态为“" + status + "”，不能执行该操作");
            return out;
        }
        mapper.updateWorkOrderStatus(id, to);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("orderId", id);
        payload.put("status", to);
        hub.publish("work_order_status", payload);
        out.put("success", true);
        out.put("message", message);
        return out;
    }

    @PostMapping("/{id}/report")
    public Map<String, Object> report(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!AuthContext.hasRole("ADMIN", "OPERATOR")) {
            out.put("success", false);
            out.put("message", "当前角色无权报工，请使用操作工账号");
            return out;
        }
        try {
            CurrentUser current = AuthContext.get();
            Map<String, Object> result = metricsService.applyProductionReport(id,
                    intValue(body == null ? null : body.get("qty")),
                    body == null ? null : text(body.get("stepCode")),
                    current);
            Map<String, Object> payload = new LinkedHashMap<>(result);
            hub.publish("work_order_report", payload);
            return result;
        } catch (IllegalStateException e) {
            out.put("success", false);
            out.put("message", e.getMessage());
            return out;
        }
    }

    private String nextOrderNo() {
        String prefix = "WO-"
                + LocalDate.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-";
        int max = 0;
        for (String no : mapper.workOrderNosByPrefix(prefix + "%")) {
            int index = no.lastIndexOf('-');
            if (index >= 0 && index + 1 < no.length()) {
                try {
                    max = Math.max(max, Integer.parseInt(no.substring(index + 1)));
                } catch (NumberFormatException ignored) {
                    // 忽略非标准后缀
                }
            }
        }
        return prefix + String.format("%03d", max + 1);
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static String optionalText(Object value) {
        String text = text(value);
        return text.isEmpty() ? null : text;
    }

    private static Long longValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return Long.valueOf(text);
        } catch (NumberFormatException e) {
            return null;
        }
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
}
