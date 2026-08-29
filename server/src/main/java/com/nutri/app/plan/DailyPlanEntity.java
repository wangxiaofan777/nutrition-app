package com.nutri.app.plan;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("t_daily_plan")
public class DailyPlanEntity {

    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    private Long userId;

    private LocalDate planDate;

    private Double targetKcal;

    private Double bmr;

    private Double tdee;

    private Double proteinG;

    private Double fatG;

    private Double carbG;

    private Integer status;

    private LocalDateTime createdAt;
}
