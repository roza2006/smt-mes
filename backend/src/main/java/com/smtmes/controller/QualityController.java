package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.service.RealtimeHub;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

@RestController
@RequestMapping("/api/quality")
public class QualityController {
    private final MesMapper mapper;
    private final RealtimeHub hub;

    public QualityController(MesMapper mapper, RealtimeHub hub) {
        this.mapper = mapper;
        this.hub = hub;
    }

    @GetMapping("/defects")
    public List<Map<String, Object>> defects() {
        return CamelCase.list(mapper.defects());
    }

    @PutMapping("/defects/{id}/photo")
    public Map<String, Object> updateDefectPhoto(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (mapper.defectById(id) == null) {
            out.put("success", false);
            out.put("message", "缺陷记录不存在");
            return out;
        }
        String photoUrl = body == null || body.get("photoUrl") == null
                ? ""
                : String.valueOf(body.get("photoUrl")).trim();
        mapper.updateDefectPhoto(id, photoUrl);
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("defectId", id);
        hub.publish("defect_photo", payload);
        out.put("success", true);
        out.put("message", photoUrl.isEmpty() ? "缺陷照片已删除" : "缺陷照片已更新");
        out.put("photoUrl", photoUrl);
        return out;
    }

    @GetMapping("/params")
    public List<Map<String, Object>> params() {
        return CamelCase.list(mapper.qualityParams());
    }

    @GetMapping("/performance")
    public List<Map<String, Object>> performance() {
        return CamelCase.list(mapper.performance());
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        List<Map<String, Object>> inspections = CamelCase.list(mapper.allInspections());
        List<Map<String, Object>> defects = CamelCase.list(mapper.defects());
        List<Map<String, Object>> performance = CamelCase.list(mapper.performance());
        List<Map<String, Object>> qualityParams = CamelCase.list(mapper.qualityParams());
        List<Map<String, Object>> workOrders = CamelCase.list(mapper.workOrderList());

        int pass = 0;
        int fail = 0;
        for (Map<String, Object> i : inspections) {
            if ("合格".equals(i.get("result"))) pass++;
            else if ("不合格".equals(i.get("result"))) fail++;
        }

        Map<String, Integer> defectCount = new TreeMap<>();
        for (Map<String, Object> d : defects) {
            String type = String.valueOf(d.get("defectType"));
            defectCount.merge(type, 1, Integer::sum);
        }
        List<Map<String, Object>> defectPareto = new ArrayList<>();
        defectCount.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .forEach(e -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("name", e.getKey());
                    m.put("value", e.getValue());
                    defectPareto.add(m);
                });

        Map<String, Integer> statusCount = new TreeMap<>();
        for (Map<String, Object> d : defects) {
            String status = String.valueOf(d.get("status"));
            statusCount.merge(status, 1, Integer::sum);
        }

        List<Map<String, Object>> fpyByOrder = new ArrayList<>();
        for (Map<String, Object> wo : workOrders) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("orderNo", wo.get("orderNo"));
            m.put("fpy", wo.get("fpy"));
            fpyByOrder.add(m);
        }

        List<Map<String, Object>> spc = new ArrayList<>();
        Map<String, List<Double>> valuesByParam = new LinkedHashMap<>();
        Map<String, double[]> limitsByParam = new LinkedHashMap<>();
        for (Map<String, Object> p : qualityParams) {
            String name = String.valueOf(p.get("paramName"));
            double value = number(p.get("paramValue"));
            valuesByParam.computeIfAbsent(name, k -> new ArrayList<>()).add(value);
            limitsByParam.computeIfAbsent(name, k -> new double[]{
                    number(p.get("standardMin")), number(p.get("standardMax"))
            });
        }
        for (Map.Entry<String, List<Double>> entry : valuesByParam.entrySet()) {
            List<Double> values = entry.getValue();
            if (values.isEmpty()) {
                continue;
            }
            double mean = values.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double variance = 0;
            for (double v : values) {
                variance += (v - mean) * (v - mean);
            }
            double sigma = values.size() > 1 ? Math.sqrt(variance / (values.size() - 1)) : 0;
            double[] limits = limitsByParam.getOrDefault(entry.getKey(), new double[]{0, 0});
            double lsl = limits[0];
            double usl = limits[1];
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("paramName", entry.getKey());
            row.put("sampleCount", values.size());
            row.put("mean", round(mean));
            row.put("sigma", round(sigma));
            row.put("lsl", round(lsl));
            row.put("usl", round(usl));
            if (sigma > 0) {
                row.put("cp", round((usl - lsl) / (6 * sigma)));
                row.put("cpk", round(Math.min((usl - mean) / (3 * sigma), (mean - lsl) / (3 * sigma))));
            } else {
                row.put("cp", null);
                row.put("cpk", null);
            }
            spc.add(row);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("inspectionTotal", pass + fail);
        out.put("inspectionPass", pass);
        out.put("inspectionFail", fail);
        out.put("passRate", BigDecimal.valueOf(pass + fail == 0 ? 0 : pass * 100.0 / (pass + fail)).setScale(2, RoundingMode.HALF_UP));
        out.put("defectPareto", defectPareto);
        out.put("defectStatus", statusCount);
        out.put("fpyByOrder", fpyByOrder);
        out.put("performance", performance);
        out.put("qualityParams", qualityParams);
        out.put("spc", spc);
        out.put("defects", defects);
        out.put("inspections", inspections);
        return out;
    }

    private static double number(Object value) {
        if (value == null) return 0;
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (Exception e) {
            return 0;
        }
    }

    private static BigDecimal round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
