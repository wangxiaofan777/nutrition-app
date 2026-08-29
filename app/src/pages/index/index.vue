<template>
  <view>
    <view class="card summary" v-if="plan">
      <view class="summary-row">
        <text class="muted">今日目标</text>
        <text class="num">{{ Math.round(plan.targetKcal) }} kcal</text>
      </view>
      <view class="summary-row">
        <text class="muted">已记录</text>
        <text class="num">{{ todayKcal }} kcal</text>
      </view>
      <progress :percent="percent" stroke-width="6" activeColor="#22c55e" />
      <view class="muted macro">
        蛋白 {{ Math.round(plan.proteinG) }}g · 脂肪 {{ Math.round(plan.fatG) }}g · 碳水
        {{ Math.round(plan.carbG) }}g
      </view>
    </view>

    <view class="card meal" v-for="m in meals" :key="m.id">
      <view class="meal-head">
        <text class="meal-label">{{ m.label }}</text>
        <text class="kcal">{{ Math.round(m.chosen?.kcal ?? 0) }} kcal</text>
      </view>
      <view class="meal-name">{{ m.chosen?.name }}</view>
      <view class="tags-row">
        <text class="tag" v-for="(t, i) in tagList(m.chosen?.tags)" :key="i">{{ t }}</text>
        <text class="muted">⏱ 约{{ m.chosen?.cookMinutes ?? 15 }}分钟</text>
      </view>
      <view class="meal-actions">
        <button size="mini" :disabled="m.options.length < 2" @click="onSwap(m)">
          换一换
        </button>
        <button
          size="mini"
          :class="['btn-primary', { 'btn-plain': isLogged(m) }]"
          :disabled="isLogged(m)"
          @click="onCheckin(m)"
        >
          {{ isLogged(m) ? "✓ 已打卡" : "吃了，打卡" }}
        </button>
      </view>
    </view>

    <view class="card empty" v-if="loaded && !plan">
      <view>还没有今日方案</view>
      <button class="btn-primary empty-btn" @click="goQuiz">去填写身体指标</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from "@dcloudio/uni-app";
import { computed, ref } from "vue";
import { api } from "../../utils/api";
import { ensureAuth } from "../../stores/user";
import { todayStr } from "../../utils/date";
import type { DayPlan, MealLog, PlanMeal } from "../../utils/types";

const plan = ref<DayPlan | null>(null);
const logs = ref<MealLog[]>([]);
const loaded = ref(false);

const meals = computed(() => plan.value?.meals ?? []);
const todayKcal = computed(() =>
  Math.round(logs.value.reduce((sum, l) => sum + (l.kcal ?? 0), 0))
);
const percent = computed(() =>
  plan.value ? Math.min(100, Math.round((todayKcal.value / plan.value.targetKcal) * 100)) : 0
);

onShow(async () => {
  if (!ensureAuth()) return;
  await load();
});

async function load() {
  try {
    const [p, dayLogs] = await Promise.all([api.getTodayPlan(), api.dayLogs(todayStr())]);
    plan.value = p;
    logs.value = dayLogs;
  } catch (e) {
    const msg = e instanceof Error ? e.message : "";
    if (msg.includes("问卷") || msg.includes("身体指标")) {
      uni.showToast({ title: msg, icon: "none" });
      setTimeout(goQuiz, 800);
    } else if (msg) {
      uni.showToast({ title: msg, icon: "none" });
    }
  } finally {
    loaded.value = true;
  }
}

function isLogged(m: PlanMeal): boolean {
  return logs.value.some((l) => l.mealType === m.mealType);
}

async function onSwap(m: PlanMeal) {
  if (!m.chosen) return;
  const idx = m.options.findIndex((o) => o.recipeId === m.chosen?.recipeId);
  const next = m.options[(idx + 1) % m.options.length];
  try {
    await api.swapMeal(m.id, next.recipeId);
    const p = await api.getTodayPlan();
    plan.value = p;
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "换一换失败", icon: "none" });
  }
}

async function onCheckin(m: PlanMeal) {
  if (!m.chosen) return;
  try {
    await api.checkin({ mealType: m.mealType, recipeId: m.chosen.recipeId, portionPermille: 1000 });
    uni.showToast({ title: "已记录", icon: "success" });
    logs.value = await api.dayLogs(todayStr());
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "打卡失败", icon: "none" });
  }
}

function tagList(tags?: string): string[] {
  return tags ? tags.split(",").filter(Boolean) : [];
}

function goQuiz() {
  uni.reLaunch({ url: "/pages/quiz/quiz" });
}
</script>

<style scoped>
.summary-row {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  margin-bottom: 12rpx;
}
.num {
  font-size: 34rpx;
  font-weight: 600;
}
.macro {
  margin-top: 12rpx;
}
.meal-head {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.meal-label {
  font-size: 30rpx;
  font-weight: 600;
  color: #16a34a;
}
.kcal {
  color: #999;
}
.meal-name {
  font-size: 34rpx;
  margin: 12rpx 0;
}
.tags-row {
  display: flex;
  align-items: center;
}
.meal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 16rpx;
  margin-top: 20rpx;
}
.btn-plain {
  background: #f0fdf4;
  color: #16a34a;
}
.empty {
  text-align: center;
}
.empty-btn {
  margin-top: 24rpx;
}
</style>
