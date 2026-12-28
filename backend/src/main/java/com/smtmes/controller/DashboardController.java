package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final MesMapper mapper;

    public DashboardController(MesMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/machines")
    public List<Map<String, Object>> machines() {
        return CamelCase.list(mapper.equipmentList());
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        List<Map<String, Object>> equipment = CamelCase.list(mapper.equipmentList());
        List<Map<String, Object>> workOrders = CamelCase.list(mapper.workOrderList());
        List<Map<String, Object>> defects = CamelCase.list(mapper.defects());
        List<Map<String, Object>> qualityParams = CamelCase.list(mapper.qualityParams());
        List<Map<String, Object>> performance = CamelCase.list(mapper.performance());

        int planQty = 0;
        int doneQty = 0;
        double fpySum = 0;
        int fpyCount = 0;
        for (Map<String, Object> wo : workOrders) {
            planQty += number(wo.get("planQty"));
            doneQty += number(wo.get("doneQty"));
            if (wo.get("fpy") != null && number(wo.get("doneQty")) > 0) {
                fpySum += decimal(wo.get("fpy"));
                fpyCount++;
            }
        }
        long running = equipment.stream().filter(e -> "RUNNING".equals(e.get("status"))).count();
        long alarm = equipment.stream().filter(e -> "ALARM".equals(e.get("status"))).count();
        long openDefects = defects.stream().filter(d -> !"已关闭".equals(d.get("status"))
                && !"已返修".equals(d.get("status")) && !"已报废".equals(d.get("status"))).count();
        double avgFpy = fpyCount == 0 ? 0 : fpySum / fpyCount;

        List<Map<String, Object>> alerts = new ArrayList<>();
        for (Map<String, Object> e : equipment) {
            if ("ALARM".equals(e.get("status"))) {
                Map<String, Object> a = new LinkedHashMap<>();
                a.put("equipmentCode", e.get("code"));
                a.put("equipmentName", e.get("name"));
                a.put("type", "设备/质量报警");
                a.put("message", "当前工单 " + e.get("currentWorkOrder") + " 出现质量报警");
                a.put("time", e.get("updatedAt"));
                alerts.add(a);
            }
        }
        for (Map<String, Object> d : defects) {
            if (alerts.size() >= 8) break;
            if ("已返修".equals(d.get("status")) || "已关闭".equals(d.get("status")) || "已报废".equals(d.get("status"))) {
                continue;
            }
            Map<String, Object> a = new LinkedHashMap<>();
            a.put("equipmentCode", "AOI");
            a.put("equipmentName", "质量异常");
            a.put("type", d.get("defectType"));
            a.put("message", d.get("boardSn") + " " + d.get("description"));
            a.put("time", d.get("reportTime"));
            alerts.add(a);
        }

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("planQty", planQty);
        kpis.put("doneQty", doneQty);
        kpis.put("avgFpy", BigDecimal.valueOf(avgFpy).setScale(2, RoundingMode.HALF_UP));
        kpis.put("runningEquipment", running);
        kpis.put("alarmEquipment", alarm);
        kpis.put("openDefects", openDefects);
        kpis.put("workOrderCount", workOrders.size());
        kpis.put("wip", Math.max(0, planQty - doneQty));
        double oee = equipment.isEmpty() ? 0
                : (running * 1.0 / equipment.size())
                * (planQty == 0 ? 0 : doneQty * 1.0 / planQty)
                * (avgFpy / 100.0) * 100.0;
        kpis.put("oee", BigDecimal.valueOf(oee).setScale(2, RoundingMode.HALF_UP));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("equipment", equipment);
        out.put("workOrders", workOrders);
        out.put("kpis", kpis);
        out.put("alerts", alerts);
        out.put("qualityParams", qualityParams);
        out.put("performance", performance);
        out.put("defects", defects);
        return out;
    }

    private static int number(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(v.toString());
        } catch (Exception e) {
            return 0;
        }
    }

    private static double decimal(Object v) {
        if (v == null) return 0;
        if (v instanceof Number n) return n.doubleValue();
        try {
            return Double.parseDouble(v.toString());
        } catch (Exception e) {
            return 0;
        }
    }
}
