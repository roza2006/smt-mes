package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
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
        return buildRecall(batch);
    }

    @GetMapping("/recall/export")
    @SuppressWarnings("unchecked")
    public ResponseEntity<byte[]> exportRecall(@RequestParam String batch) {
        Map<String, Object> data = buildRecall(batch);
        Map<String, Object> batchInfo = (Map<String, Object>) data.get("batchInfo");
        List<Map<String, Object>> boards = (List<Map<String, Object>>) data.get("boards");
        List<Map<String, Object>> defects = (List<Map<String, Object>>) data.get("defects");

        StringBuilder csv = new StringBuilder("\uFEFF");
        csv.append("批次,物料,供应商,板码,产品,工单ID,板状态,FPY,缺陷类型,缺陷状态\n");
        for (Map<String, Object> b : boards) {
            String boardSn = String.valueOf(b.get("boardSn"));
            List<Map<String, Object>> boardDefects = new ArrayList<>();
            for (Map<String, Object> d : defects) {
                if (boardSn.equals(String.valueOf(d.get("boardSn")))) {
                    boardDefects.add(d);
                }
            }
            if (boardDefects.isEmpty()) {
                boardDefects.add(null);
            }
            for (Map<String, Object> d : boardDefects) {
                csv.append(csvValue(batch)).append(',')
                        .append(csvValue(batchInfo == null ? null : batchInfo.get("materialName"))).append(',')
                        .append(csvValue(batchInfo == null ? null : batchInfo.get("supplier"))).append(',')
                        .append(csvValue(b.get("boardSn"))).append(',')
                        .append(csvValue(b.get("productName"))).append(',')
                        .append(csvValue(b.get("workOrderId"))).append(',')
                        .append(csvValue(b.get("status"))).append(',')
                        .append(csvValue(b.get("fpy"))).append(',')
                        .append(csvValue(d == null ? null : d.get("defectType"))).append(',')
                        .append(csvValue(d == null ? null : d.get("status"))).append('\n');
            }
        }
        String filename = "recall-" + batch.replaceAll("[^A-Za-z0-9._-]", "_") + ".csv";
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv", StandardCharsets.UTF_8));
        headers.set(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=" + filename);
        return new ResponseEntity<>(csv.toString().getBytes(StandardCharsets.UTF_8), headers, HttpStatus.OK);
    }

    private Map<String, Object> buildRecall(String batch) {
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

    private static String csvValue(Object value) {
        if (value == null) {
            return "";
        }
        String s = String.valueOf(value);
        if (s.contains(",") || s.contains("\"") || s.contains("\n") || s.contains("\r")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
