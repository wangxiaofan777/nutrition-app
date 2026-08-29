package com.nutri.app.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.nutri.app.user.UserEntity;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {
}
