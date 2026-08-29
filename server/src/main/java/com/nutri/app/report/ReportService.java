package com.nutri.app.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.meallog.MealLogEntity;
import com.nutri.app.meallog.mapper.MealLogMapper;
import com.nutri.app.user.ProfileService;
import com.nutri.app.user.UserProfileEntity;
import com.nutri.app.weight.WeightLogEntity;
import com.nutri.app.weight.WeightService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 周期报告聚合（周 / 月 / 年，口径见 docs/algorithm.md §4）：
 * 三种周期共用同一套聚合，仅窗口与参照频次缩放不同。
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    /** 膳食宝塔类别：参考「每周出现频次」，长周期按天数等比缩放。 */
    private static final Map<Integer, String> CATEGORY_LABELS = Map.of(
            1, "谷薯", 2, "蔬菜", 3, "水果", 4, "肉蛋", 5, "水产", 6, "奶豆", 7, "混合");
    private static final Map<Integer, Integer> CATEGORY_REFERENCE = Map.of(
            1, 7, 2, 7, 3, 5, 4, 7, 5, 3, 6, 5);

    private final ProfileService profileService;
    private final WeightService weightService;
    private final MealLogMapper mealLogMapper;

    public record CategoryFreq(int category, String label, long days, int reference, boolean enough) {
    }

    public record NameCount(String name, long count) {
    }

    public record ReportResp(String period, String periodLabel, LocalDate start, LocalDate end,
                             double targetKcal, double avgKcalIn, Double prevAvgKcalIn,
                             int daysLogged, int checkinCount, double checkinRate,
                             double proteinShare, double fatShare, double carbShare,
                             Double weightStart, Double weightEnd, Double weightDelta,
                             List<CategoryFreq> categories, List<NameCount> topRecipes) {
    }

    public ReportResp report(Long userId, ReportPeriod period) {
        UserProfileEntity profile = profileService.requireLatest(userId);
        double targetKcal = profileService.targets(profile).getTargetKcal();

        LocalDate end = LocalDate.now();
        LocalDate start = switch (period) {
            case WEEK -> end.minusDays(6);
            case MONTH -> end.withDayOfMonth(1);
            case YEAR -> end.withDayOfYear(1);
        };
        int days = (int) ChronoUnit.DAYS.between(start, end) + 1;

        List<MealLogEntity> logs = mealLogMapper.selectList(new LambdaQueryWrapper<MealLogEntity>()
                .eq(MealLogEntity::getUserId, userId)
                .ge(MealLogEntity::getLogDate, start)
                .le(MealLogEntity::getLogDate, end));

        Set<LocalDate> daySet = logs.stream().map(MealLogEntity::getLogDate).collect(Collectors.toSet());
        int checkinCount = (int) logs.stream()
                .map(l -> l.getLogDate() + ":" + l.getMealType()).distinct().count();
        double sumKcal = logs.stream().mapToDouble(l -> nz(l.getKcal())).sum();
        double sumProtein = logs.stream().mapToDouble(l -> nz(l.getProteinG())).sum();
        double sumFat = logs.stream().mapToDouble(l -> nz(l.getFatG())).sum();
        double sumCarb = logs.stream().mapToDouble(l -> nz(l.getCarbG())).sum();
        double macroKcal = sumProtein * 4 + sumFat * 9 + sumCarb * 4;
        double proteinShare = macroKcal > 0 ? sumProtein * 4 / macroKcal : 0;
        double fatShare = macroKcal > 0 ? sumFat * 9 / macroKcal : 0;
        double carbShare = macroKcal > 0 ? sumCarb * 4 / macroKcal : 0;

        List<WeightLogEntity> weights = weightService.range(userId, start, end);
        Double weightStart = weights.isEmpty() ? null : weights.get(0).getWeightKg();
        Double weightEnd = weights.isEmpty() ? null : weights.get(weights.size() - 1).getWeightKg();
        Double weightDelta = (weightStart == null || weightEnd == null)
                ? null : round1(weightEnd - weightStart);

        // 宝塔频次：每个类别「有吃的天数」，参考频次按窗口天数等比缩放
        Map<Integer, Set<LocalDate>> byCategory = new LinkedHashMap<>();
        for (MealLogEntity l : logs) {
            int cat = l.getCategory() == null ? 7 : l.getCategory();
            byCategory.computeIfAbsent(cat, k -> new java.util.HashSet<>()).add(l.getLogDate());
        }
        List<CategoryFreq> categories = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : CATEGORY_REFERENCE.entrySet()) {
            long presentDays = byCategory.getOrDefault(e.getKey(), Set.of()).size();
            int reference = (int) Math.round(days * e.getValue() / 7.0);
            categories.add(new CategoryFreq(e.getKey(), CATEGORY_LABELS.get(e.getKey()),
                    presentDays, reference, presentDays >= reference));
        }
        categories.sort(Comparator.comparingInt(CategoryFreq::category));

        List<NameCount> topRecipes = logs.stream()
                .filter(l -> l.getRecipeName() != null && !l.getRecipeName().isBlank())
                .collect(Collectors.groupingBy(MealLogEntity::getRecipeName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(period == ReportPeriod.WEEK ? 5 : 10)
                .map(e -> new NameCount(e.getKey(), e.getValue()))
                .toList();

        return new ReportResp(period.getCode(), period.getLabel(), start, end, targetKcal,
                round1(sumKcal / days), prevWindowAvg(userId, start, days),
                daySet.size(), checkinCount, round2(checkinCount / (double) (days * 3)),
                round2(proteinShare), round2(fatShare), round2(carbShare),
                weightStart, weightEnd, weightDelta, categories, topRecipes);
    }

    /** 紧邻的等长上一窗口日均摄入（无记录返回 null，避免「上期 0」误导）。 */
    private Double prevWindowAvg(Long userId, LocalDate start, int days) {
        LocalDate prevEnd = start.minusDays(1);
        LocalDate prevStart = prevEnd.minusDays(days - 1L);
        List<MealLogEntity> logs = mealLogMapper.selectList(new LambdaQueryWrapper<MealLogEntity>()
                .eq(MealLogEntity::getUserId, userId)
                .ge(MealLogEntity::getLogDate, prevStart)
                .le(MealLogEntity::getLogDate, prevEnd));
        if (logs.isEmpty()) {
            return null;
        }
        double sum = logs.stream().mapToDouble(l -> nz(l.getKcal())).sum();
        return round1(sum / days);
    }

    private static double nz(Double v) {
        return v == null ? 0 : v;
    }

    private static double round1(double v) {
        return Math.round(v * 10) / 10.0;
    }

    private static double round2(double v) {
        return Math.round(v * 100) / 100.0;
    }
}
