package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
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

@RestController
@RequestMapping("/api/mini")
public class MiniController {
    private final MesMapper mapper;

    public MiniController(MesMapper mapper) {
        this.mapper = mapper;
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
            if (!"已关闭".equals(d.get("status"))) {
                pendingDefects.add(d);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("workOrders", active);
        out.put("pendingDefects", pendingDefects);
        out.put("performance", CamelCase.list(mapper.performance()));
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
        String reporter = text(body.get("reporter"));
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
        mapper.insertDefect(boardSn, workOrderId, defectType, severity.isEmpty() ? "一般" : severity,
                position, description, photoUrl, reporter.isEmpty() ? "现场员工" : reporter);
        mapper.updateBoardStatus(boardSn, "待处理");
        mapper.insertTrace(boardSn, "DEFECT", "缺陷上报", workOrderId, "现场",
                reporter.isEmpty() ? "现场员工" : reporter, "", defectType + " " + position, "待处理");
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "缺陷已上报，Web 端质量看板会同步更新");
        return out;
    }

    @PostMapping("/rework")
    public Map<String, Object> rework(@RequestBody Map<String, Object> body) {
        Long defectId = Long.valueOf(text(body.get("defectId")));
        String action = text(body.get("action"));
        String operator = text(body.get("operator"));
        String result = text(body.get("result"));
        Map<String, Object> defect = mapper.defectById(defectId);
        Map<String, Object> out = new LinkedHashMap<>();
        if (defect == null) {
            out.put("success", false);
            out.put("message", "缺陷记录不存在");
            return out;
        }
        String boardSn = String.valueOf(defect.get("board_sn"));
        Long workOrderId = Long.valueOf(String.valueOf(defect.get("work_order_id")));
        mapper.insertRework(defectId, boardSn, action, operator.isEmpty() ? "返修员" : operator,
                result.isEmpty() ? "待复检" : result);
        String status = ("合格".equals(result) || "已复检合格".equals(result)) ? "已关闭" : "已返修";
        mapper.updateDefectStatus(defectId, status);
        mapper.updateBoardStatus(boardSn, "已关闭".equals(status) ? "良品" : "已返修");
        mapper.insertTrace(boardSn, "REWORK", "返修/复检", workOrderId, "返修工位",
                operator.isEmpty() ? "返修员" : operator, "", action + " / " + result, status);
        out.put("success", true);
        out.put("message", "返修记录已保存");
        return out;
    }

    @GetMapping("/defects")
    public List<Map<String, Object>> defects() {
        return CamelCase.list(mapper.defects());
    }

    @GetMapping("/performance")
    public List<Map<String, Object>> performance() {
        return CamelCase.list(mapper.performance());
    }

    private static String text(Object o) {
        return o == null ? "" : String.valueOf(o).trim();
    }
}
