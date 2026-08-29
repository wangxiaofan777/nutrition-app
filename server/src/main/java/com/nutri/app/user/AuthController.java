package com.nutri.app.user;

import com.nutri.app.common.ApiResponse;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
@Validated
public class AuthController {

    private final AuthService authService;

    @Data
    public static class WechatLoginReq {
        @NotBlank(message = "code 不能为空")
        private String code;
        private String nickname;
    }

    @PostMapping("/wechat")
    public ApiResponse<AuthService.LoginResp> wechatLogin(@Validated @RequestBody WechatLoginReq req) {
        return ApiResponse.ok(authService.wechatLogin(req.getCode(), req.getNickname()));
    }
}
