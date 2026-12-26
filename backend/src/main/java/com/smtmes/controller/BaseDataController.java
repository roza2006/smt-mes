package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BaseDataController {
    private final MesMapper mapper;

    public BaseDataController(MesMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/equipment")
    public List<Map<String, Object>> equipment() {
        return CamelCase.list(mapper.equipmentList());
    }

    @GetMapping("/materials")
    public List<Map<String, Object>> materials() {
        return CamelCase.list(mapper.materialBatches());
    }

    @GetMapping("/material-setups")
    public List<Map<String, Object>> materialSetups() {
        return CamelCase.list(mapper.materialSetups());
    }

    @GetMapping("/workers")
    public List<Map<String, Object>> workers() {
        return CamelCase.list(mapper.workers());
    }

    @GetMapping("/performance")
    public List<Map<String, Object>> performance() {
        return CamelCase.list(mapper.performance());
    }
}
