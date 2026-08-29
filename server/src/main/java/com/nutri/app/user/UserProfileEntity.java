package com.nutri.app.user;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 身体指标快照：每次保存生成新行（保留历史），最新一行生效。
 */
@Data
@TableName("t_user_profile")
public class UserProfileEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    /** 1男 2女 */
    private Integer gender;

    private Integer birthYear;

    private Double heightCm;

    private Double weightKg;

    /** 1久坐 2轻度 3中度 4高强度 */
    private Integer activityLevel;

    /** 1减脂 2增肌 3维持 */
    private Integer goal;

    private LocalDateTime createdAt;
}
