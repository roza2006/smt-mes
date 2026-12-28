package com.smtmes.service;

import com.smtmes.auth.CurrentUser;
import com.smtmes.mapper.MesMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 把工单级业务动作落到单板追溯：
 * - 新建板继承当前已通过的上料批次；
 * - 上料核对通过后，把批次绑定到该工单已存在的板；
 * - 工序报工按报工数量给尚未记录该工序的板补工序事件。
 */
@Service
public class TraceService {
    private final MesMapper mapper;

    public TraceService(MesMapper mapper) {
        this.mapper = mapper;
    }

    @Transactional
    public void inheritMaterialsForBoard(Long workOrderId, String boardSn) {
        Map<String, Map<String, Object>> latest = new LinkedHashMap<>();
        for (Map<String, Object> setup : mapper.passedMaterialSetupsByOrder(workOrderId)) {
            String equipmentCode = str(setup.get("equipment_code"));
            String slotNo = str(setup.get("slot_no"));
            if (equipmentCode == null || slotNo == null) {
                continue;
            }
            latest.put(equipmentCode + ":" + slotNo, setup);
        }
        for (Map.Entry<String, Map<String, Object>> entry : latest.entrySet()) {
            String position = entry.getKey();
            if (mapper.countBoardMaterialAtPosition(boardSn, position) > 0) {
                continue;
            }
            Map<String, Object> setup = entry.getValue();
            String equipmentCode = str(setup.get("equipment_code"));
            String slotNo = str(setup.get("slot_no"));
            String batchNo = str(setup.get("batch_no"));
            mapper.insertBoardMaterial(boardSn, batchNo, str(setup.get("material_name")), position);
            mapper.insertTrace(boardSn, "MATERIAL", "上料核对", workOrderId, equipmentCode,
                    str(setup.get("operator")), batchNo,
                    "Slot " + slotNo + " 料盘核对通过", "合格");
        }
    }

    @Transactional
    public int linkMaterialToWorkOrderBoards(Long workOrderId, String equipmentCode, String slotNo,
                                              String batchNo, String materialName, String operator) {
        String position = equipmentCode + ":" + slotNo;
        int linked = 0;
        for (Map<String, Object> board : mapper.boardsByWorkOrder(workOrderId)) {
            String boardSn = str(board.get("board_sn"));
            if (boardSn == null || mapper.countBoardMaterialAtPosition(boardSn, position) > 0) {
                continue;
            }
            mapper.insertBoardMaterial(boardSn, batchNo, materialName, position);
            mapper.insertTrace(boardSn, "MATERIAL", "上料核对", workOrderId, equipmentCode,
                    operator, batchNo, "Slot " + slotNo + " 料盘核对通过", "合格");
            linked++;
        }
        return linked;
    }

    @Transactional
    public int writeStepEvents(Long workOrderId, Map<String, Object> step, int qty, CurrentUser user) {
        if (step == null) {
            return 0;
        }
        String stepCode = str(step.get("step_code"));
        String stepName = str(step.get("step_name"));
        String equipmentCode = str(step.get("equipment_code"));
        String operator = user == null ? "现场员工" : user.displayName();
        List<String> boardSns = mapper.boardsWithoutEvent(workOrderId, stepCode, qty);
        for (String boardSn : boardSns) {
            mapper.insertTrace(boardSn, stepCode, stepName, workOrderId, equipmentCode,
                    operator, "", "工序报工 " + qty + " pcs", "合格");
        }
        return boardSns.size();
    }

    private static String str(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}
