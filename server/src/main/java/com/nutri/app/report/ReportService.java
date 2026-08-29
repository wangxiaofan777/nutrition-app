package com.nutri.app.report;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.nutri.app.meallog.MealLogEntity;
import com.nutri.app.meallog.mapper.MealLogMapper;
import com.nutri.app.user.ProfileService;
import com.nutri.app.weight.WeightLogEntity;
import com.nutri.app.weight.WeightService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 周报聚合（口径见 docs/algorithm.md §4）。月报/年报 v0.2 复用同一套聚合，窗口参数化。
 */
@Service
@RequiredArgsConstructor
public class ReportService {

    /** 膳食宝塔类别：参考每周出现频次（7=每天）。 */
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

    public record WeeklyReportResp(LocalDate start, LocalDate end, double targetKcal,
                                   double avgKcalIn, int daysLogged, int checkinCount, double checkinRate,
                                   double proteinShare, double fatShare, double carbShare,
                                   Double weightStart, Double weightEnd, Double weightDelta,
                                   List<CategoryFreq> categories, List<NameCount> topRecipes) {
    }

    public WeeklyReportResp weekly(Long userId) {
        double targetKcal = profileService.targets(profileService.requireLatest(userId)).getTargetKcal();
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(6);

        List<MealLogEntity> logs = mealLogMapper.selectList(new LambdaQueryWrapper<MealLogEntity>()
                .eq(MealLogEntity::getUserId, userId)
                .ge(MealLogEntity::getLogDate, start)
                .le(MealLogEntity::getLogDate, end));

        Set<LocalDate> days = logs.stream().map(MealLogEntity::getLogDate).collect(Collectors.toSet());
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

        // 宝塔频次：每个类别「有吃的天数」
        Map<Integer, Set<LocalDate>> byCategory = new LinkedHashMap<>();
        for (MealLogEntity l : logs) {
            int cat = l.getCategory() == null ? 7 : l.getCategory();
            byCategory.computeIfAbsent(cat, k -> new java.util.HashSet<>()).add(l.getLogDate());
        }
        List<CategoryFreq> categories = new ArrayList<>();
        for (Map.Entry<Integer, Integer> e : CATEGORY_REFERENCE.entrySet()) {
            long presentDays = byCategory.getOrDefault(e.getKey(), Set.of()).size();
            categories.add(new CategoryFreq(e.getKey(), CATEGORY_LABELS.get(e.getKey()),
                    presentDays, e.getValue(), presentDays >= e.getValue()));
        }
        categories.sort(Comparator.comparingInt(CategoryFreq::category));

        List<NameCount> topRecipes = logs.stream()
                .filter(l -> l.getRecipeName() != null && !l.getRecipeName().isBlank())
                .collect(Collectors.groupingBy(MealLogEntity::getRecipeName, Collectors.counting()))
                .entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> new NameCount(e.getKey(), e.getValue()))
                .toList();

        return new WeeklyReportResp(start, end, targetKcal,
                round1(sumKcal / 7), days.size(), checkinCount, round2(checkinCount / 21.0),
                round2(proteinShare), round2(fatShare), round2(carbShare),
                weightStart, weightEnd, weightDelta, categories, topRecipes);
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
