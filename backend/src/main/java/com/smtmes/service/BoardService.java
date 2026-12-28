package com.smtmes.service;

import com.smtmes.mapper.MesMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * 单板建档和批量 SN 生成。
 */
@Service
public class BoardService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final MesMapper mapper;
    private final TraceService traceService;

    public BoardService(MesMapper mapper, TraceService traceService) {
        this.mapper = mapper;
        this.traceService = traceService;
    }

    @Transactional
    public List<String> generateBoards(Long workOrderId, String productName, int quantity,
                                       String operator, String initialStatus) {
        List<String> created = new ArrayList<>();
        if (quantity <= 0) {
            return created;
        }
        String prefix = "SN-"
                + LocalDate.now(ZONE).format(DateTimeFormatter.BASIC_ISO_DATE)
                + "-";
        int max = 0;
        for (String sn : mapper.boardSnsByPrefix(prefix + "%")) {
            int index = sn.lastIndexOf('-');
            if (index >= 0 && index + 1 < sn.length()) {
                try {
                    max = Math.max(max, Integer.parseInt(sn.substring(index + 1)));
                } catch (NumberFormatException ignored) {
                    // 忽略非标准后缀
                }
            }
        }
        for (int i = 1; i <= quantity; i++) {
            String boardSn = prefix + String.format("%04d", max + i);
            mapper.insertBoardWithStatus(boardSn, workOrderId, productName, initialStatus);
            mapper.insertTrace(boardSn, "CREATE", "建板建档", workOrderId, "", operator, "",
                    initialStatus + " · 按工单计划批量生成", initialStatus);
            traceService.inheritMaterialsForBoard(workOrderId, boardSn);
            created.add(boardSn);
        }
        return created;
    }
}
