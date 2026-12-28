package com.smtmes.auth;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.smtmes.model.AuthUser;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 轻量 HS256 JWT：无状态、不引入额外依赖；密钥可通过 SMT_MES_JWT_SECRET 覆盖。
 */
@Service
public class JwtService {
    private static final String HEADER = "{\"alg\":\"HS256\",\"typ\":\"JWT\"}";

    private final ObjectMapper objectMapper;
    private final byte[] secretBytes;
    private final long expireSeconds;

    public JwtService(ObjectMapper objectMapper,
                      @Value("${app.jwt.secret}") String secret,
                      @Value("${app.jwt.expire-hours:12}") long expireHours) {
        this.objectMapper = objectMapper;
        this.secretBytes = secret.getBytes(StandardCharsets.UTF_8);
        this.expireSeconds = expireHours * 3600L;
    }

    public String createToken(AuthUser user) {
        try {
            long now = Instant.now().getEpochSecond();
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sub", String.valueOf(user.getId()));
            payload.put("username", user.getUsername());
            payload.put("name", user.getDisplayName());
            payload.put("role", user.getRole());
            payload.put("workerNo", user.getWorkerNo());
            payload.put("iat", now);
            payload.put("exp", now + expireSeconds);
            String header = base64Url(HEADER.getBytes(StandardCharsets.UTF_8));
            String body = base64Url(objectMapper.writeValueAsBytes(payload));
            String signature = base64Url(hmac(header + "." + body));
            return header + "." + body + "." + signature;
        } catch (Exception e) {
            throw new IllegalStateException("生成登录令牌失败", e);
        }
    }

    public CurrentUser parseToken(String token) {
        if (token == null || token.isBlank()) {
            return null;
        }
        try {
            String[] parts = token.split("\\.");
            if (parts.length != 3) {
                return null;
            }
            String expected = base64Url(hmac(parts[0] + "." + parts[1]));
            if (!MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                    parts[2].getBytes(StandardCharsets.UTF_8))) {
                return null;
            }
            Map<?, ?> payload = objectMapper.readValue(Base64.getUrlDecoder().decode(parts[1]), Map.class);
            Object exp = payload.get("exp");
            if (!(exp instanceof Number) || ((Number) exp).longValue() < Instant.now().getEpochSecond()) {
                return null;
            }
            Object sub = payload.get("sub");
            if (sub == null) {
                return null;
            }
            return new CurrentUser(
                    Long.valueOf(String.valueOf(sub)),
                    payload.get("username") == null ? null : String.valueOf(payload.get("username")),
                    payload.get("name") == null ? null : String.valueOf(payload.get("name")),
                    payload.get("role") == null ? null : String.valueOf(payload.get("role")),
                    payload.get("workerNo") == null ? null : String.valueOf(payload.get("workerNo"))
            );
        } catch (Exception e) {
            return null;
        }
    }

    private byte[] hmac(String content) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secretBytes, "HmacSHA256"));
        return mac.doFinal(content.getBytes(StandardCharsets.UTF_8));
    }

    private String base64Url(byte[] bytes) {
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
