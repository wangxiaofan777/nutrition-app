package com.nutri.app.user;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.common.ApiException;
import com.nutri.app.common.JwtUtil;
import com.nutri.app.config.NutriProperties;
import com.nutri.app.user.mapper.UserMapper;
import com.nutri.app.user.mapper.UserProfileMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Objects;

@Slf4j
@Service
@RequiredArgsConstructor
public class AuthService {

    private final NutriProperties props;
    private final JwtUtil jwtUtil;
    private final UserMapper userMapper;
    private final UserProfileMapper userProfileMapper;
    private final WxClient wxClient;

    public record LoginResp(String token, boolean needQuiz) {
    }

    @Transactional
    public LoginResp wechatLogin(String code, String nickname) {
        String openId = resolveOpenId(code);
        UserEntity user = userMapper.selectOne(new LambdaQueryWrapper<UserEntity>()
                .eq(UserEntity::getOpenId, openId));
        if (user == null) {
            user = new UserEntity();
            user.setOpenId(openId);
            user.setNickname(nickname == null ? "" : nickname);
            user.setCreatedAt(LocalDateTime.now());
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.insert(user);
        } else if (nickname != null && !nickname.isBlank()
                && (user.getNickname() == null || user.getNickname().isBlank())) {
            user.setNickname(nickname);
            user.setUpdatedAt(LocalDateTime.now());
            userMapper.updateById(user);
        }
        boolean needQuiz = userProfileMapper.selectCount(
                new LambdaQueryWrapper<UserProfileEntity>().eq(UserProfileEntity::getUserId, user.getId())) == 0;
        return new LoginResp(jwtUtil.issue(user.getId()), needQuiz);
    }

    private String resolveOpenId(String code) {
        if (props.getWxAppid() != null && !props.getWxAppid().isBlank()) {
            return wxClient.codeToOpenId(code);
        }
        if (props.isWxDevFallback()) {
            // 本地开发兜底：同一 code 稳定映射到同一开发账号
            String devOpenId = "wxdev_" + Math.abs(Objects.hashCode(code));
            log.warn("wx-dev-fallback enabled, using dev openId {}", devOpenId);
            return devOpenId;
        }
        throw ApiException.badRequest("微信登录暂不可用");
    }
}
