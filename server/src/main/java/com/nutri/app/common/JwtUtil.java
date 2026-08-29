package com.nutri.app.common;

import com.nutri.app.config.NutriProperties;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;

@Component
public class JwtUtil {

    private static final long TTL_MS = Duration.ofDays(30).toMillis();
    private static final long ADMIN_TTL_MS = Duration.ofHours(2).toMillis();
    private static final int MIN_SECRET_BYTES = 32;

    private final SecretKey key;

    public JwtUtil(NutriProperties props) {
        byte[] bytes = props.getJwtSecret() == null ? new byte[0] : props.getJwtSecret().getBytes(StandardCharsets.UTF_8);
        if (bytes.length < MIN_SECRET_BYTES) {
            // 启动即失败，避免用弱密钥静默运行
            throw new IllegalStateException("JWT_SECRET 未配置或不足 32 字节（本地开发请复制 server/config/local.yml.example）");
        }
        this.key = Keys.hmacShaKeyFor(bytes);
    }

    public String issue(long userId) {
        return Jwts.builder()
                .subject(String.valueOf(userId))
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + TTL_MS))
                .signWith(key)
                .compact();
    }

    /** 校验失败返回 null，由调用方决定如何处理。 */
    public Long parse(String token) {
        try {
            return Long.valueOf(Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload().getSubject());
        } catch (JwtException | IllegalArgumentException e) {
            return null;
        }
    }

    /** 管理后台会话令牌（与用户 JWT 同密钥、不同 scope，2 小时有效）。 */
    public String issueAdmin() {
        return Jwts.builder()
                .subject("admin")
                .claim("scope", "admin")
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + ADMIN_TTL_MS))
                .signWith(key)
                .compact();
    }

    public boolean parseAdmin(String token) {
        try {
            var claims = Jwts.parser().verifyWith(key).build()
                    .parseSignedClaims(token).getPayload();
            return "admin".equals(claims.get("scope", String.class));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }
}
