package com.smtmes.controller;

import com.smtmes.auth.AuthContext;
import com.smtmes.auth.CurrentUser;
import com.smtmes.service.AuthService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody Map<String, Object> body) {
        Map<String, Object> result = authService.login(text(body, "username"), text(body, "password"));
        return result.get("success") == Boolean.TRUE ? ResponseEntity.ok(result) : ResponseEntity.status(401).body(result);
    }

    @PostMapping("/employee-login")
    public ResponseEntity<Map<String, Object>> employeeLogin(@RequestBody Map<String, Object> body) {
        String workerNo = text(body, "workerNo");
        if (workerNo == null) {
            workerNo = text(body, "username");
        }
        Map<String, Object> result = authService.employeeLogin(workerNo, text(body, "password"));
        return result.get("success") == Boolean.TRUE ? ResponseEntity.ok(result) : ResponseEntity.status(401).body(result);
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> me() {
        CurrentUser current = AuthContext.get();
        if (current == null) {
            return ResponseEntity.status(401).body(error("未登录或登录已过期"));
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("user", authService.currentUserDto(current));
        return ResponseEntity.ok(out);
    }

    @PostMapping("/logout")
    public Map<String, Object> logout() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "已退出登录");
        return out;
    }

    private String text(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
        return value == null ? null : String.valueOf(value).trim();
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", false);
        out.put("message", message);
        return out;
    }
}
