package com.nutri.app.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nutri.app.user.UserProfileEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserProfileMapper extends BaseMapper<UserProfileEntity> {
}
