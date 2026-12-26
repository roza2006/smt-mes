package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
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

    public QualityController(MesMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/defects")
    public List<Map<String, Object>> defects() {
        return CamelCase.list(mapper.defects());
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
        out.put("defects", defects);
        out.put("inspections", inspections);
        return out;
    }
}
