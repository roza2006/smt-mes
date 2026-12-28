package com.smtmes.service;

import com.smtmes.auth.AuthContext;
import com.smtmes.auth.CurrentUser;
import com.smtmes.auth.JwtService;
import com.smtmes.auth.PasswordService;
import com.smtmes.mapper.AuthMapper;
import com.smtmes.model.AuthUser;
import com.smtmes.util.CamelCase;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AuthService {
    private static final Set<String> ROLES = Set.of("ADMIN", "QUALITY", "OPERATOR");

    private final AuthMapper mapper;
    private final PasswordService passwordService;
    private final JwtService jwtService;

    public AuthService(AuthMapper mapper, PasswordService passwordService, JwtService jwtService) {
        this.mapper = mapper;
        this.passwordService = passwordService;
        this.jwtService = jwtService;
    }

    public Map<String, Object> login(String username, String password) {
        if (isBlank(username) || isBlank(password)) {
            return error("请输入账号和密码");
        }
        AuthUser user = mapper.findByUsername(username.trim());
        if (user == null) {
            user = mapper.findByWorkerNo(username.trim());
        }
        return authenticate(user, password);
    }

    public Map<String, Object> employeeLogin(String workerNo, String password) {
        if (isBlank(workerNo) || isBlank(password)) {
            return error("请输入工号和密码");
        }
        return authenticate(mapper.findByWorkerNo(workerNo.trim()), password);
    }

    private Map<String, Object> authenticate(AuthUser user, String password) {
        if (user == null || !passwordService.matches(password, user.getPasswordHash())) {
            return error("账号或密码错误");
        }
        if (user.getEnabled() == null || user.getEnabled() != 1) {
            return error("账号已停用，请联系管理员");
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("token", jwtService.createToken(user));
        out.put("user", userDto(user));
        return out;
    }

    public Map<String, Object> userDto(AuthUser user) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", user.getId());
        out.put("username", user.getUsername());
        out.put("displayName", user.getDisplayName());
        out.put("role", user.getRole());
        out.put("workerNo", user.getWorkerNo());
        return out;
    }

    public Map<String, Object> currentUserDto(CurrentUser user) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("id", user.id());
        out.put("username", user.username());
        out.put("displayName", user.displayName());
        out.put("role", user.role());
        out.put("workerNo", user.workerNo());
        return out;
    }

    public void seedDefaults() {
        if (mapper.count() > 0) {
            return;
        }
        insertSeed("admin", "admin123", "管理员", "ADMIN", null);
        insertSeed("W001", "123456", "张三", "OPERATOR", "W001");
        insertSeed("W002", "123456", "李四", "OPERATOR", "W002");
        insertSeed("W003", "123456", "王五", "OPERATOR", "W003");
        insertSeed("W004", "123456", "赵六", "QUALITY", "W004");
        insertSeed("W005", "123456", "孙七", "OPERATOR", "W005");
    }

    private void insertSeed(String username, String password, String displayName, String role, String workerNo) {
        AuthUser user = new AuthUser();
        user.setUsername(username);
        user.setPasswordHash(passwordService.hash(password));
        user.setDisplayName(displayName);
        user.setRole(role);
        user.setWorkerNo(workerNo);
        user.setEnabled(1);
        mapper.insert(user);
    }

    public List<Map<String, Object>> listUsers() {
        return CamelCase.list(mapper.listUserViews());
    }

    public Map<String, Object> createUser(Map<String, Object> body) {
        String username = text(body, "username");
        String password = text(body, "password");
        String displayName = text(body, "displayName");
        String role = normalizeRole(text(body, "role"));
        String workerNo = blankToNull(text(body, "workerNo"));
        boolean enabled = bool(body.get("enabled"), true);

        if (isBlank(username)) {
            return error("账号不能为空");
        }
        if (isBlank(password) || password.length() < 6) {
            return error("密码至少 6 位");
        }
        if (role == null) {
            return error("角色只能是 ADMIN / QUALITY / OPERATOR");
        }
        if (mapper.findByUsername(username) != null) {
            return error("账号已存在");
        }
        if (workerNo != null && mapper.findByWorkerNo(workerNo) != null) {
            return error("工号已绑定其他账号");
        }

        AuthUser user = new AuthUser();
        user.setUsername(username);
        user.setPasswordHash(passwordService.hash(password));
        user.setDisplayName(isBlank(displayName) ? username : displayName);
        user.setRole(role);
        user.setWorkerNo(workerNo);
        user.setEnabled(enabled ? 1 : 0);
        mapper.insert(user);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "用户已创建");
        out.put("user", userDto(mapper.findByUsername(username)));
        return out;
    }

    public Map<String, Object> updateUser(Long id, Map<String, Object> body) {
        AuthUser existing = mapper.findById(id);
        if (existing == null) {
            return error("用户不存在");
        }
        String displayName = body.containsKey("displayName") ? text(body, "displayName") : existing.getDisplayName();
        String role = body.containsKey("role") ? normalizeRole(text(body, "role")) : existing.getRole();
        String workerNo = body.containsKey("workerNo") ? blankToNull(text(body, "workerNo")) : existing.getWorkerNo();
        boolean enabled = body.containsKey("enabled")
                ? bool(body.get("enabled"), existing.getEnabled() != null && existing.getEnabled() == 1)
                : existing.getEnabled() != null && existing.getEnabled() == 1;

        if (role == null) {
            return error("角色只能是 ADMIN / QUALITY / OPERATOR");
        }
        if (isBlank(displayName)) {
            displayName = existing.getUsername();
        }
        if (workerNo != null) {
            AuthUser other = mapper.findByWorkerNo(workerNo);
            if (other != null && !other.getId().equals(id)) {
                return error("工号已绑定其他账号");
            }
        }
        CurrentUser current = AuthContext.get();
        if (current != null && current.id().equals(id)) {
            if (!enabled) {
                return error("不能禁用当前登录账号");
            }
            if (!"ADMIN".equals(role)) {
                return error("不能降级当前登录账号");
            }
        }

        existing.setDisplayName(displayName);
        existing.setRole(role);
        existing.setWorkerNo(workerNo);
        existing.setEnabled(enabled ? 1 : 0);
        mapper.update(existing);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "用户已更新");
        out.put("user", userDto(mapper.findById(id)));
        return out;
    }

    public Map<String, Object> resetPassword(Long id, String password) {
        if (mapper.findById(id) == null) {
            return error("用户不存在");
        }
        if (isBlank(password) || password.length() < 6) {
            return error("密码至少 6 位");
        }
        mapper.updatePassword(id, passwordService.hash(password));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", true);
        out.put("message", "密码已重置");
        return out;
    }

    private String normalizeRole(String role) {
        if (role == null) {
            return null;
        }
        String normalized = role.trim().toUpperCase();
        return ROLES.contains(normalized) ? normalized : null;
    }

    private String text(Map<String, Object> body, String key) {
        Object value = body == null ? null : body.get(key);
        return value == null ? null : String.valueOf(value).trim();
    }

    private boolean bool(Object value, boolean defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        String text = String.valueOf(value).trim();
        return "true".equalsIgnoreCase(text) || "1".equals(text);
    }

    private String blankToNull(String value) {
        return isBlank(value) ? null : value;
    }

    private boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    private Map<String, Object> error(String message) {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("success", false);
        out.put("message", message);
        return out;
    }
}
