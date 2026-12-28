package com.smtmes.controller;

import com.smtmes.mapper.MesMapper;
import com.smtmes.service.RealtimeHub;
import com.smtmes.util.CamelCase;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class BaseDataController {
    private final MesMapper mapper;
    private final RealtimeHub hub;

    public BaseDataController(MesMapper mapper, RealtimeHub hub) {
        this.mapper = mapper;
        this.hub = hub;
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

    @PostMapping("/equipment")
    public Map<String, Object> createEquipment(@RequestBody Map<String, Object> body) {
        String code = text(body.get("code")).toUpperCase();
        String name = text(body.get("name"));
        if (code.isEmpty() || name.isEmpty()) {
            return error("设备编码和名称不能为空");
        }
        if (mapper.equipmentByCode(code) != null) {
            return error("设备编码已存在：" + code);
        }
        int sortNo = mapper.maxEquipmentSort() + 1;
        double x = 12D + Math.max(0, sortNo - 8) * 2.5D;
        mapper.insertEquipment(code, name,
                textOr(body.get("type"), "其他"),
                textOr(body.get("status"), "RUNNING"),
                optionalText(body.get("currentWorkOrder")),
                clamp(intValue(body.get("progress")), 0, 100),
                Math.max(0, intValue(body.get("alertCount"))),
                x, sortNo);
        publish("equipment", "create");
        return success("设备已创建", mapper.equipmentByCode(code));
    }

    @PutMapping("/equipment/{id}")
    public Map<String, Object> updateEquipment(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> existing = mapper.equipmentById(id);
        if (existing == null) {
            return error("设备不存在");
        }
        String name = text(body.get("name"));
        if (name.isEmpty()) {
            return error("设备名称不能为空");
        }
        mapper.updateEquipment(id, name,
                textOr(body.get("type"), existingText(existing, "type", "其他")),
                textOr(body.get("status"), existingText(existing, "status", "RUNNING")),
                optionalText(body.get("currentWorkOrder")),
                clamp(intValue(body.get("progress")), 0, 100),
                Math.max(0, intValue(body.get("alertCount"))));
        publish("equipment", "update");
        return success("设备已更新", mapper.equipmentById(id));
    }

    @DeleteMapping("/equipment/{id}")
    public Map<String, Object> deleteEquipment(@PathVariable Long id) {
        Map<String, Object> existing = mapper.equipmentById(id);
        if (existing == null) {
            return error("设备不存在");
        }
        String code = String.valueOf(existing.get("code"));
        if (mapper.countBomByEquipmentCode(code) > 0
                || mapper.countSetupsByEquipmentCode(code) > 0
                || mapper.countStepsByEquipmentCode(code) > 0) {
            return error("设备已被 BOM、工单工序或上料记录引用，不能删除");
        }
        mapper.deleteEquipment(id);
        publish("equipment", "delete");
        return success("设备已删除", null);
    }

    @PostMapping("/materials")
    public Map<String, Object> createMaterial(@RequestBody Map<String, Object> body) {
        String batchNo = text(body.get("batchNo"));
        String materialName = text(body.get("materialName"));
        if (batchNo.isEmpty() || materialName.isEmpty()) {
            return error("批次号和物料名称不能为空");
        }
        if (mapper.materialBatchByNo(batchNo) != null) {
            return error("物料批次已存在：" + batchNo);
        }
        mapper.insertMaterialBatch(batchNo,
                textOr(body.get("materialCode"), ""),
                materialName,
                textOr(body.get("supplier"), ""),
                optionalText(body.get("incomingDate")),
                Math.max(0, intValue(body.get("qty"))),
                textOr(body.get("status"), "使用中"));
        publish("material", "create");
        return success("物料批次已创建", mapper.materialBatchByNo(batchNo));
    }

    @PutMapping("/materials/{id}")
    public Map<String, Object> updateMaterial(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> existing = mapper.materialBatchById(id);
        if (existing == null) {
            return error("物料批次不存在");
        }
        String materialName = text(body.get("materialName"));
        if (materialName.isEmpty()) {
            return error("物料名称不能为空");
        }
        mapper.updateMaterialBatch(id,
                textOr(body.get("materialCode"), existingText(existing, "material_code", "")),
                materialName,
                textOr(body.get("supplier"), existingText(existing, "supplier", "")),
                optionalText(body.get("incomingDate")),
                Math.max(0, intValue(body.get("qty"))),
                textOr(body.get("status"), existingText(existing, "status", "使用中")));
        publish("material", "update");
        return success("物料批次已更新", mapper.materialBatchById(id));
    }

    @DeleteMapping("/materials/{id}")
    public Map<String, Object> deleteMaterial(@PathVariable Long id) {
        Map<String, Object> existing = mapper.materialBatchById(id);
        if (existing == null) {
            return error("物料批次不存在");
        }
        String batchNo = String.valueOf(existing.get("batch_no"));
        if (mapper.countBoardMaterialByBatch(batchNo) > 0
                || mapper.countSetupsByBatch(batchNo) > 0
                || mapper.countBomByBatch(batchNo) > 0) {
            return error("该批次已被单板、上料或 BOM 引用，不能删除");
        }
        mapper.deleteMaterialBatch(id);
        publish("material", "delete");
        return success("物料批次已删除", null);
    }

    @PostMapping("/workers")
    public Map<String, Object> createWorker(@RequestBody Map<String, Object> body) {
        String workerNo = text(body.get("workerNo")).toUpperCase();
        String name = text(body.get("name"));
        if (workerNo.isEmpty() || name.isEmpty()) {
            return error("工号和姓名不能为空");
        }
        if (mapper.workerByNo(workerNo) != null) {
            return error("工号已存在：" + workerNo);
        }
        mapper.insertWorker(workerNo, name,
                textOr(body.get("role"), "操作员"),
                textOr(body.get("shift"), "A班"),
                textOr(body.get("team"), ""));
        publish("worker", "create");
        return success("人员已创建", mapper.workerByNo(workerNo));
    }

    @PutMapping("/workers/{id}")
    public Map<String, Object> updateWorker(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> existing = mapper.workerById(id);
        if (existing == null) {
            return error("人员不存在");
        }
        String name = text(body.get("name"));
        if (name.isEmpty()) {
            return error("姓名不能为空");
        }
        mapper.updateWorker(id, name,
                textOr(body.get("role"), existingText(existing, "role", "操作员")),
                textOr(body.get("shift"), existingText(existing, "shift", "A班")),
                textOr(body.get("team"), existingText(existing, "team", "")));
        publish("worker", "update");
        return success("人员已更新", mapper.workerById(id));
    }

    @DeleteMapping("/workers/{id}")
    public Map<String, Object> deleteWorker(@PathVariable Long id) {
        Map<String, Object> existing = mapper.workerById(id);
        if (existing == null) {
            return error("人员不存在");
        }
        String workerNo = String.valueOf(existing.get("worker_no"));
        if (mapper.countAuthUserByWorker(workerNo) > 0
                || mapper.countPerformanceByWorker(workerNo) > 0
                || mapper.countReportsByWorker(workerNo) > 0) {
            return error("该员工已绑定登录账号、绩效或报工记录，不能删除");
        }
        mapper.deleteWorker(id);
        publish("worker", "delete");
        return success("人员已删除", null);
    }

    @PostMapping("/bom-items")
    public Map<String, Object> createBomItem(@RequestBody Map<String, Object> body) {
        Long workOrderId = longValue(body.get("workOrderId"));
        String equipmentCode = text(body.get("equipmentCode")).toUpperCase();
        String slotNo = text(body.get("slotNo"));
        String expectedBatchNo = text(body.get("expectedBatchNo"));
        if (workOrderId == null || equipmentCode.isEmpty() || slotNo.isEmpty() || expectedBatchNo.isEmpty()) {
            return error("工单、设备、Slot 和应配料盘批次不能为空");
        }
        if (mapper.workOrderById(workOrderId) == null) {
            return error("工单不存在");
        }
        if (mapper.equipmentByCode(equipmentCode) == null) {
            return error("设备不存在：" + equipmentCode);
        }
        Map<String, Object> batch = mapper.materialBatchByNo(expectedBatchNo);
        if (batch == null) {
            return error("物料批次不存在：" + expectedBatchNo);
        }
        if (mapper.countBomSlot(workOrderId, equipmentCode, slotNo, 0L) > 0) {
            return error("该工单的设备和 Slot 已有 BOM 标准");
        }
        mapper.insertBomItem(workOrderId, equipmentCode, slotNo, expectedBatchNo,
                textOr(body.get("materialName"), existingText(batch, "material_name", "")),
                textOr(body.get("expectedMaterialCode"), existingText(batch, "material_code", "")));
        publish("bom", "create");
        return success("BOM 项已创建", null);
    }

    @PutMapping("/bom-items/{id}")
    public Map<String, Object> updateBomItem(@PathVariable Long id, @RequestBody Map<String, Object> body) {
        Map<String, Object> existing = mapper.bomItemById(id);
        if (existing == null) {
            return error("BOM 项不存在");
        }
        String equipmentCode = textOr(body.get("equipmentCode"), String.valueOf(existing.get("equipment_code"))).toUpperCase();
        String slotNo = textOr(body.get("slotNo"), String.valueOf(existing.get("slot_no")));
        String expectedBatchNo = textOr(body.get("expectedBatchNo"), String.valueOf(existing.get("expected_batch_no")));
        if (mapper.equipmentByCode(equipmentCode) == null) {
            return error("设备不存在：" + equipmentCode);
        }
        Map<String, Object> batch = mapper.materialBatchByNo(expectedBatchNo);
        if (batch == null) {
            return error("物料批次不存在：" + expectedBatchNo);
        }
        Long workOrderId = longValue(existing.get("work_order_id"));
        if (mapper.countBomSlot(workOrderId, equipmentCode, slotNo, id) > 0) {
            return error("该工单的设备和 Slot 已有 BOM 标准");
        }
        mapper.updateBomItem(id, equipmentCode, slotNo, expectedBatchNo,
                textOr(body.get("materialName"), existingText(batch, "material_name", "")),
                textOr(body.get("expectedMaterialCode"), existingText(batch, "material_code", "")));
        publish("bom", "update");
        return success("BOM 项已更新", mapper.bomItemById(id));
    }

    @DeleteMapping("/bom-items/{id}")
    public Map<String, Object> deleteBomItem(@PathVariable Long id) {
        if (mapper.bomItemById(id) == null) {
            return error("BOM 项不存在");
        }
        mapper.deleteBomItem(id);
        publish("bom", "delete");
        return success("BOM 项已删除", null);
    }

    private void publish(String target, String action) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("target", target);
        payload.put("action", action);
        hub.publish("master_data", payload);
    }

    private Map<String, Object> success(String message, Object data) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", message);
        if (data != null) {
            out.put("data", data);
        }
        return out;
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", false);
        out.put("message", message);
        return out;
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static String textOr(Object value, String fallback) {
        String text = text(value);
        return text.isEmpty() ? fallback : text;
    }

    private static String optionalText(Object value) {
        String text = text(value);
        return text.isEmpty() ? null : text;
    }

    private static String existingText(Map<String, Object> existing, String key, String fallback) {
        Object value = existing == null ? null : existing.get(key);
        return value == null ? fallback : String.valueOf(value);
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

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
