package com.nutri.app.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nutri.app.recipe.RecipeEntity;
import com.nutri.app.recipe.mapper.RecipeMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.io.InputStream;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 种子菜谱播种：按菜名增量去重，每次启动补齐缺失的种子菜谱。
 * 已存在的（含 admin 编辑过的）不会被覆盖。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedLoader implements ApplicationRunner {

    private final RecipeMapper recipeMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        try (InputStream is = getClass().getResourceAsStream("/seed/recipes.json")) {
            if (is == null) {
                log.warn("seed/recipes.json not found, skip seeding");
                return;
            }
            List<RecipeEntity> seeds = objectMapper.readValue(is, new TypeReference<>() {
            });
            Set<String> existing = recipeMapper.selectList(new LambdaQueryWrapper<RecipeEntity>()
                            .select(RecipeEntity::getName)).stream()
                    .map(RecipeEntity::getName)
                    .collect(Collectors.toSet());
            List<RecipeEntity> missing = seeds.stream()
                    .filter(r -> !existing.contains(r.getName()))
                    .toList();
            missing.forEach(recipeMapper::insert);
            if (missing.isEmpty()) {
                log.info("seed recipes up to date ({} seeds, nothing to add)", seeds.size());
            } else {
                log.info("seeded {} new recipes (seed file has {}, {} already present)",
                        missing.size(), seeds.size(), existing.size());
            }
        }
    }
}
