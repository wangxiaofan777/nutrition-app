package com.nutri.app.user;

import com.nutri.app.common.ApiResponse;
import com.nutri.app.common.UserContext;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;

    /** 注销即物理删除全部个人数据；同 openid 重新登录视为新用户。 */
    @DeleteMapping
    public ApiResponse<Void> deleteAccount() {
        accountService.deleteAccount(UserContext.get());
        return ApiResponse.ok();
    }
}
