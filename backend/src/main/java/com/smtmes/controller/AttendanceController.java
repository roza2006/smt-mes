package com.smtmes.controller;

import com.smtmes.auth.AuthContext;
import com.smtmes.auth.CurrentUser;
import com.smtmes.service.AttendanceService;
import com.smtmes.service.RealtimeHub;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceController {
    private final AttendanceService attendanceService;
    private final RealtimeHub hub;

    public AttendanceController(AttendanceService attendanceService, RealtimeHub hub) {
        this.attendanceService = attendanceService;
        this.hub = hub;
    }

    @GetMapping("/me")
    public Map<String, Object> me() {
        return attendanceService.me(AuthContext.get());
    }

    @PostMapping("/clock-in")
    public Map<String, Object> clockIn() {
        try {
            Map<String, Object> out = attendanceService.clockIn(AuthContext.get());
            publish("clock-in");
            return out;
        } catch (IllegalStateException e) {
            return error(e.getMessage());
        }
    }

    @PostMapping("/clock-out")
    public Map<String, Object> clockOut() {
        try {
            Map<String, Object> out = attendanceService.clockOut(AuthContext.get());
            publish("clock-out");
            return out;
        } catch (IllegalStateException e) {
            return error(e.getMessage());
        }
    }

    @GetMapping("/records")
    public List<Map<String, Object>> records() {
        return attendanceService.records();
    }

    private void publish(String action) {
        Map<String, Object> payload = new LinkedHashMap<>();
        CurrentUser current = AuthContext.get();
        payload.put("action", action);
        payload.put("workerNo", current == null ? null : current.workerNo());
        hub.publish("attendance", payload);
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", false);
        out.put("message", message);
        return out;
    }
}
