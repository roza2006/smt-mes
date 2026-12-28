package com.smtmes.service;

import com.smtmes.auth.CurrentUser;
import com.smtmes.mapper.MesMapper;
import com.smtmes.util.CamelCase;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AttendanceService {
    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final MesMapper mapper;

    public AttendanceService(MesMapper mapper) {
        this.mapper = mapper;
    }

    public Map<String, Object> me(CurrentUser user) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("today", today());
        if (user == null || user.workerNo() == null || user.workerNo().isBlank()) {
            out.put("bound", false);
            out.put("shift", "");
            out.put("open", null);
            out.put("sessions", List.of());
            out.put("todayHours", 0D);
            out.put("message", "当前账号未绑定员工工号，无法打卡");
            return out;
        }
        String workerNo = user.workerNo();
        Map<String, Object> worker = mapper.workerByNo(workerNo);
        Map<String, Object> open = mapper.openWorkSession(workerNo);
        out.put("bound", true);
        out.put("workerNo", workerNo);
        out.put("workerName", worker == null ? user.displayName() : str(worker.get("name"), user.displayName()));
        out.put("shift", shiftFor(workerNo, open));
        out.put("open", CamelCase.map(open));
        out.put("sessions", CamelCase.list(mapper.workSessionsByWorkerDate(workerNo, today())));
        out.put("todayHours", mapper.workHoursOnDate(workerNo, today()));
        return out;
    }

    @Transactional
    public Map<String, Object> clockIn(CurrentUser user) {
        String workerNo = requireWorker(user);
        Map<String, Object> open = mapper.openWorkSession(workerNo);
        if (open != null) {
            throw new IllegalStateException("当前已有未结束的考勤，请先下班打卡");
        }
        Map<String, Object> worker = mapper.workerByNo(workerNo);
        String workerName = worker == null ? user.displayName() : str(worker.get("name"), user.displayName());
        String shift = shiftFor(workerNo, null);
        mapper.insertWorkSession(workerNo, workerName, today(), shift);
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "上班打卡成功 · " + shift);
        out.put("session", CamelCase.map(mapper.openWorkSession(workerNo)));
        out.put("todayHours", mapper.workHoursOnDate(workerNo, today()));
        return out;
    }

    @Transactional
    public Map<String, Object> clockOut(CurrentUser user) {
        String workerNo = requireWorker(user);
        Map<String, Object> open = mapper.openWorkSession(workerNo);
        if (open == null) {
            throw new IllegalStateException("还没有上班打卡，无法下班");
        }
        Long id = longVal(open.get("id"));
        mapper.closeWorkSession(id);
        Map<String, Object> session = mapper.workSessionById(id);
        String date = str(session.get("work_date"), today());
        String shift = str(session.get("shift"), "A班");
        String workerName = str(session.get("worker_name"), user.displayName());
        double hours = doubleVal(session.get("work_hours"));

        Map<String, Object> performance = mapper.performanceByWorkerDate(workerNo, date);
        if (performance == null) {
            mapper.insertPerformance(workerNo, workerName, date, shift, 0, 100D, 0, hours);
        } else {
            double newHours = round2(doubleVal(performance.get("work_hours")) + hours);
            mapper.updatePerformanceWorkHours(workerNo, date, shift, newHours);
        }

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "下班打卡成功 · 本次 " + hours + " h");
        out.put("session", CamelCase.map(session));
        out.put("todayHours", mapper.workHoursOnDate(workerNo, date));
        return out;
    }

    public List<Map<String, Object>> records() {
        return CamelCase.list(mapper.recentWorkSessions());
    }

    private String requireWorker(CurrentUser user) {
        if (user == null || user.workerNo() == null || user.workerNo().isBlank()) {
            throw new IllegalStateException("当前账号未绑定员工工号，无法打卡");
        }
        return user.workerNo();
    }

    private String shiftFor(String workerNo, Map<String, Object> open) {
        if (open != null && open.get("shift") != null && !String.valueOf(open.get("shift")).isBlank()) {
            return String.valueOf(open.get("shift"));
        }
        Map<String, Object> worker = mapper.workerByNo(workerNo);
        if (worker != null && worker.get("shift") != null && !String.valueOf(worker.get("shift")).isBlank()) {
            return String.valueOf(worker.get("shift"));
        }
        int hour = LocalTime.now(ZONE).getHour();
        return hour >= 8 && hour < 16 ? "A班" : "B班";
    }

    private static String today() {
        return LocalDate.now(ZONE).toString();
    }

    private static String str(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static String str(Object value, String fallback) {
        String text = str(value);
        return text == null || text.isBlank() ? fallback : text;
    }

    private static Long longVal(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value == null) {
            return null;
        }
        return Long.valueOf(String.valueOf(value));
    }

    private static double doubleVal(Object value) {
        if (value instanceof Number) {
            return ((Number) value).doubleValue();
        }
        if (value == null) {
            return 0D;
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return 0D;
        }
    }

    private static double round2(double value) {
        return Math.round(value * 100D) / 100D;
    }
}
