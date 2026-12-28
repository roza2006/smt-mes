package com.smtmes.controller;

import com.smtmes.auth.AuthContext;
import com.smtmes.mapper.MesMapper;
import com.smtmes.service.RealtimeHub;
import com.smtmes.service.TraceService;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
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
@RequestMapping("/api/boards")
public class BoardController {
    private final MesMapper mapper;
    private final RealtimeHub hub;
    private final TraceService traceService;

    public BoardController(MesMapper mapper, RealtimeHub hub, TraceService traceService) {
        this.mapper = mapper;
        this.hub = hub;
        this.traceService = traceService;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return CamelCase.list(mapper.boardViews());
    }

    @PostMapping
    public Map<String, Object> create(@RequestBody Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (!AuthContext.hasRole("ADMIN", "QUALITY")) {
            out.put("success", false);
            out.put("message", "当前角色无权新建板码");
            return out;
        }
        Long workOrderId = longValue(body == null ? null : body.get("workOrderId"));
        if (workOrderId == null) {
            out.put("success", false);
            out.put("message", "请选择工单");
            return out;
        }
        Map<String, Object> order = mapper.workOrderById(workOrderId);
        if (order == null) {
            out.put("success", false);
            out.put("message", "工单不存在");
            return out;
        }
        if ("SCAN".equals(String.valueOf(order.get("production_mode")))) {
            out.put("success", false);
            out.put("message", "单板扫码工单已按计划生成完整板码，不能手工新增");
            return out;
        }

        String boardSn = text(body == null ? null : body.get("boardSn")).toUpperCase();
        if (boardSn.length() > 64) {
            out.put("success", false);
            out.put("message", "板码长度不能超过 64 个字符");
            return out;
        }
        if (boardSn.isEmpty()) {
            boardSn = nextBoardSn();
        }
        if (mapper.boardBySn(boardSn) != null) {
            out.put("success", false);
            out.put("message", "板码已存在：" + boardSn);
            return out;
        }

        String productName = order.get("product_name") == null
                ? "PCBA"
                : String.valueOf(order.get("product_name"));
        mapper.insertBoard(boardSn, workOrderId, productName);
        String operator = AuthContext.displayName();
        if (operator == null || operator.isBlank()) {
            operator = "管理员";
        }
        mapper.insertTrace(boardSn, "CREATE", "建板建档", workOrderId, "", operator, "",
                "新建板码", "良品");
        traceService.inheritMaterialsForBoard(workOrderId, boardSn);

        Map<String, Object> board = CamelCase.map(mapper.boardBySn(boardSn));
        board.put("orderNo", order.get("order_no"));
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("boardSn", boardSn);
        payload.put("workOrderId", workOrderId);
        hub.publish("board_create", payload);

        out.put("success", true);
        out.put("message", "板码已创建：" + boardSn);
        out.put("board", board);
        return out;
    }

    private String nextBoardSn() {
        String prefix = "SN-"
                + LocalDate.now(ZoneId.of("Asia/Shanghai")).format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-";
        int max = 0;
        for (String sn : mapper.boardSnsByPrefix(prefix + "%")) {
            int index = sn.lastIndexOf('-');
            if (index >= 0 && index + 1 < sn.length()) {
                try {
                    max = Math.max(max, Integer.parseInt(sn.substring(index + 1)));
                } catch (NumberFormatException ignored) {
                    // 忽略非标准后缀
                }
            }
        }
        return prefix + String.format("%04d", max + 1);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private Long longValue(Object value) {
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
