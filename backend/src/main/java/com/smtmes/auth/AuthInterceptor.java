package com.smtmes.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smtmes.mapper.AuthMapper;
import com.smtmes.model.AuthUser;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.AsyncHandlerInterceptor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * /api/** 鉴权与角色校验。允许 /api/auth/login、/api/auth/employee-login 匿名访问；
 * EventSource 不能自定义请求头，因此 /api/events 支持 ?token= 方式。
 */
@Component
public class AuthInterceptor implements AsyncHandlerInterceptor {
    private final JwtService jwtService;
    private final AuthMapper authMapper;
    private final ObjectMapper objectMapper;

    public AuthInterceptor(JwtService jwtService, AuthMapper authMapper, ObjectMapper objectMapper) {
        this.jwtService = jwtService;
        this.authMapper = authMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            return true;
        }
        String path = request.getRequestURI();
        if (path.startsWith("/api/auth/login") || path.startsWith("/api/auth/employee-login")) {
            return true;
        }

        String token = null;
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            token = authorization.substring(7).trim();
        }
        if (token == null || token.isEmpty()) {
            token = request.getParameter("token");
        }
        if (token == null || token.isEmpty()) {
            return unauthorized(response, "未登录或登录已过期");
        }

        CurrentUser claims = jwtService.parseToken(token);
        if (claims == null) {
            return unauthorized(response, "登录已过期，请重新登录");
        }
        AuthUser user = authMapper.findById(claims.id());
        if (user == null) {
            return unauthorized(response, "账号不存在");
        }
        if (user.getEnabled() == null || user.getEnabled() != 1) {
            return unauthorized(response, "账号已停用，请联系管理员");
        }

        String role = user.getRole();
        if (isAdminOnly(path) && !"ADMIN".equals(role)) {
            return forbidden(response);
        }
        if (isQualityOnly(path) && !("ADMIN".equals(role) || "QUALITY".equals(role))) {
            return forbidden(response);
        }

        AuthContext.set(new CurrentUser(user.getId(), user.getUsername(), user.getDisplayName(), role, user.getWorkerNo()));
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        AuthContext.clear();
    }

    @Override
    public void afterConcurrentHandlingStarted(HttpServletRequest request, HttpServletResponse response, Object handler) {
        AuthContext.clear();
    }

    private boolean isAdminOnly(String path) {
        return path.startsWith("/api/users") || path.startsWith("/api/admin");
    }

    private boolean isQualityOnly(String path) {
        return path.startsWith("/api/quality")
                || path.startsWith("/api/boards")
                || path.startsWith("/api/bom-items")
                || path.startsWith("/api/attendance/records")
                || path.equals("/api/performance")
                || path.startsWith("/api/equipment")
                || path.startsWith("/api/materials")
                || path.startsWith("/api/material-setups")
                || path.startsWith("/api/workers");
    }

    private boolean unauthorized(HttpServletResponse response, String message) throws Exception {
        return write(response, 401, message);
    }

    private boolean forbidden(HttpServletResponse response) throws Exception {
        return write(response, 403, "当前角色无权访问该功能");
    }

    private boolean write(HttpServletResponse response, int status, String message) throws Exception {
        response.setStatus(status);
        response.setCharacterEncoding("UTF-8");
        response.setContentType("application/json;charset=UTF-8");
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("success", false);
        body.put("message", message);
        objectMapper.writeValue(response.getWriter(), body);
        return false;
    }
}
