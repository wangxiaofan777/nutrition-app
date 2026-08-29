<template>
  <div>
    <div class="grid">
      <div class="card stat" v-for="s in cards" :key="s.label">
        <div class="num">{{ s.value }}</div>
        <div class="muted">{{ s.label }}</div>
      </div>
    </div>
    <p class="muted hint">口径：今日方案按 t_daily_plan 当天生成数计；菜谱分总数与在架数。</p>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { api, Stats } from "../api";

const stats = ref<Stats | null>(null);

onMounted(async () => {
  stats.value = await api.stats();
});

const defs = [
  { key: "userCount", label: "注册用户" },
  { key: "profileCount", label: "已建档" },
  { key: "todayPlanCount", label: "今日生成方案" },
  { key: "logCount", label: "累计打卡" },
  { key: "recipeCount", label: "菜谱总数" },
  { key: "activeRecipeCount", label: "在架菜谱" },
] as const;

const cards = computed(() =>
  defs.map((d) => ({ label: d.label, value: stats.value ? stats.value[d.key] : 0 }))
);
</script>

<style scoped>
.grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 14px;
}
.stat .num {
  font-size: 30px;
  font-weight: 700;
  color: var(--green);
}
.hint {
  margin-top: 16px;
}
</style>
