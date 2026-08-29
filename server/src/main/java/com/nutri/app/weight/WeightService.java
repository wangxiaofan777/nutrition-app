package com.nutri.app.weight;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.weight.mapper.WeightLogMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WeightService {

    private final WeightLogMapper weightLogMapper;

    /** 一人一天一条（upsert）。 */
    public WeightLogEntity upsert(Long userId, double weightKg, LocalDate date) {
        WeightLogEntity existing = weightLogMapper.selectOne(new LambdaQueryWrapper<WeightLogEntity>()
                .eq(WeightLogEntity::getUserId, userId)
                .eq(WeightLogEntity::getMeasuredDate, date));
        if (existing != null) {
            existing.setWeightKg(weightKg);
            weightLogMapper.updateById(existing);
            return existing;
        }
        WeightLogEntity entity = new WeightLogEntity();
        entity.setUserId(userId);
        entity.setMeasuredDate(date);
        entity.setWeightKg(weightKg);
        entity.setCreatedAt(LocalDateTime.now());
        weightLogMapper.insert(entity);
        return entity;
    }

    public List<WeightLogEntity> list(Long userId, int limit) {
        return weightLogMapper.selectList(new LambdaQueryWrapper<WeightLogEntity>()
                .eq(WeightLogEntity::getUserId, userId)
                .orderByDesc(WeightLogEntity::getMeasuredDate)
                .last("LIMIT " + Math.max(1, Math.min(limit, 365))));
    }

    /** 窗口内第一次与最后一次记录（按日期），无记录返回空列表。 */
    public List<WeightLogEntity> range(Long userId, LocalDate start, LocalDate end) {
        return weightLogMapper.selectList(new LambdaQueryWrapper<WeightLogEntity>()
                .eq(WeightLogEntity::getUserId, userId)
                .ge(WeightLogEntity::getMeasuredDate, start)
                .le(WeightLogEntity::getMeasuredDate, end)
                .orderByAsc(WeightLogEntity::getMeasuredDate));
    }
}
