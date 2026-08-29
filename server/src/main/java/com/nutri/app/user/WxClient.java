package com.nutri.app.user;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nutri.app.common.ApiException;
import com.nutri.app.config.NutriProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

/**
 * 微信小程序 code 换 openid（jscode2session）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WxClient {

    private final NutriProperties props;
    private final ObjectMapper objectMapper;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();

    public String codeToOpenId(String code) {
        String url = "https://api.weixin.qq.com/sns/jscode2session?appid=" + props.getWxAppid()
                + "&secret=" + props.getWxSecret()
                + "&js_code=" + code + "&grant_type=authorization_code";
        try {
            HttpResponse<String> resp = http.send(HttpRequest.newBuilder(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
            JsonNode node = objectMapper.readTree(resp.body());
            if (node.hasNonNull("openid")) {
                return node.get("openid").asText();
            }
            log.warn("jscode2session failed: {}", resp.body());
            throw ApiException.badRequest("微信登录失败，请稍后再试");
        } catch (ApiException e) {
            throw e;
        } catch (Exception e) {
            log.error("wx jscode2session error", e);
            throw ApiException.badRequest("微信登录失败，请稍后再试");
        }
    }
}
