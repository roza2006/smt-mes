package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@RestController
@RequestMapping("/api/trace")
public class TraceController {
    private final MesMapper mapper;

    public TraceController(MesMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping("/boards")
    public List<Map<String, Object>> boards() {
        return CamelCase.list(mapper.boards());
    }

    @GetMapping("/batches")
    public List<Map<String, Object>> batches() {
        return CamelCase.list(mapper.materialBatches());
    }

    @GetMapping("/{sn}")
    public Map<String, Object> trace(@PathVariable String sn) {
        Map<String, Object> board = CamelCase.map(mapper.boardBySn(sn));
        Map<String, Object> out = new LinkedHashMap<>();
        if (board == null) {
            out.put("found", false);
            out.put("message", "未找到该板码，请确认是否已录入");
            return out;
        }
        out.put("found", true);
        out.put("board", board);
        out.put("materials", CamelCase.list(mapper.boardMaterials(sn)));
        out.put("inspections", CamelCase.list(mapper.inspectionsByBoard(sn)));
        out.put("defects", CamelCase.list(mapper.defectsByBoard(sn)));
        out.put("events", CamelCase.list(mapper.traceEvents(sn)));
        return out;
    }

    @GetMapping("/recall")
    public Map<String, Object> recall(@RequestParam String batch) {
        List<String> sns = mapper.boardsByBatch(batch);
        Set<String> snSet = new LinkedHashSet<>(sns);
        List<Map<String, Object>> affectedBoards = new ArrayList<>();
        for (Map<String, Object> b : mapper.boards()) {
            if (snSet.contains(String.valueOf(b.get("board_sn")))) {
                affectedBoards.add(CamelCase.map(b));
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("batch", batch);
        out.put("batchInfo", CamelCase.map(mapper.materialBatchByNo(batch)));
        out.put("count", affectedBoards.size());
        out.put("boards", affectedBoards);
        out.put("defects", CamelCase.list(mapper.defectsByBatch(batch)));
        return out;
    }
}
