package com.nutri.app.config;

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

/**
 * 首次启动时灌入种子菜谱（t_recipe 为空才执行，幂等）。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SeedLoader implements ApplicationRunner {

    private final RecipeMapper recipeMapper;
    private final ObjectMapper objectMapper;

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (recipeMapper.selectCount(null) > 0) {
            return;
        }
        try (InputStream is = getClass().getResourceAsStream("/seed/recipes.json")) {
            if (is == null) {
                log.warn("seed/recipes.json not found, skip seeding");
                return;
            }
            List<RecipeEntity> recipes = objectMapper.readValue(is, new TypeReference<>() {
            });
            recipes.forEach(recipeMapper::insert);
            log.info("seeded {} recipes", recipes.size());
        }
    }
}
