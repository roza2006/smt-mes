package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/workorders")
public class WorkOrderController {
    private final MesMapper mapper;

    public WorkOrderController(MesMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping
    public List<Map<String, Object>> list() {
        return CamelCase.list(mapper.workOrderList());
    }

    @GetMapping("/{id}")
    public Map<String, Object> detail(@PathVariable Long id) {
        Map<String, Object> order = CamelCase.map(mapper.workOrderById(id));
        List<Map<String, Object>> steps = CamelCase.list(mapper.workOrderSteps(id));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("order", order);
        out.put("steps", steps);
        return out;
    }
}
