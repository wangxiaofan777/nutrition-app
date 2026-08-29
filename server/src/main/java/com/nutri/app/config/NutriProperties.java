package com.nutri.app.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConfigurationProperties(prefix = "nutri")
@Data
public class NutriProperties {

    private String jwtSecret = "";
    private String adminToken = "";
    private String wxAppid = "";
    private String wxSecret = "";
    /** 无 appid 时是否允许开发兜底登录（仅本地开发使用） */
    private boolean wxDevFallback = false;
    private List<String> corsAllowedOrigins = List.of();
}
