package com.nutri.app.admin;

import com.nutri.app.common.ApiException;
import com.nutri.app.common.JwtUtil;
import com.nutri.app.config.NutriProperties;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;

@Service
@RequiredArgsConstructor
public class AdminSessionService {

    private final NutriProperties props;
    private final JwtUtil jwtUtil;

    /** 用 ADMIN_TOKEN 换 2 小时 HttpOnly Cookie 会话；静态 token 不落浏览器。 */
    public void login(String password, HttpServletRequest request, HttpServletResponse response) {
        String expected = props.getAdminToken();
        if (expected == null || expected.isBlank()) {
            throw ApiException.forbidden("管理后台未配置 ADMIN_TOKEN");
        }
        byte[] expectedBytes = expected.getBytes(StandardCharsets.UTF_8);
        byte[] actualBytes = (password == null ? "" : password).getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(expectedBytes, actualBytes)) {
            throw ApiException.unauthorized("密码错误");
        }
        ResponseCookie cookie = ResponseCookie.from(AdminAuthInterceptor.COOKIE_NAME, jwtUtil.issueAdmin())
                .httpOnly(true)
                .sameSite("Strict")
                .secure(request.isSecure())
                .path("/")
                .maxAge(Duration.ofHours(2))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    public void logout(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(AdminAuthInterceptor.COOKIE_NAME, "")
                .httpOnly(true)
                .sameSite("Strict")
                .path("/")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}
