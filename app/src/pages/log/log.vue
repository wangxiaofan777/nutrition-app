<template>
  <view>
    <view class="card date-row">
      <picker mode="date" :value="date" @change="(e: any) => onDate(e.detail.value)">
        <view class="date-value">{{ date }} ▾</view>
      </picker>
      <text class="muted">共 {{ logs.length }} 条 · {{ Math.round(totalKcal) }} kcal</text>
    </view>

    <view class="card" v-for="l in logs" :key="l.id">
      <view class="log-row">
        <view>
          <view class="log-name">{{ l.recipeName }}<text class="muted"> ×{{ l.portion }}</text></view>
          <view class="muted">{{ mealLabel(l.mealType) }}{{ l.source === 1 ? " · 推荐打卡" : " · 自选" }}</view>
        </view>
        <text class="kcal">{{ Math.round(l.kcal) }} kcal</text>
      </view>
    </view>

    <view class="card empty" v-if="logs.length === 0">
      <view class="muted">这一天还没有记录</view>
    </view>

    <view class="fab-wrap">
      <button class="btn-primary fab" @click="openAdd">＋ 补记一笔</button>
    </view>

    <view class="mask" v-if="showAdd" @tap="showAdd = false">
      <view class="sheet card" @tap.stop>
        <view class="sheet-title">补记一笔</view>
        <view class="form-row">
          <text class="label">餐次</text>
          <radio-group @change="(e: any) => (addForm.mealType = Number(e.detail.value))">
            <label class="radio"><radio value="1" :checked="addForm.mealType === 1" />早</label>
            <label class="radio"><radio value="2" :checked="addForm.mealType === 2" />午</label>
            <label class="radio"><radio value="3" :checked="addForm.mealType === 3" />晚</label>
          </radio-group>
        </view>
        <view class="form-row">
          <input
            class="input"
            v-model="keyword"
            placeholder="搜索菜谱，如：鸡胸肉"
            confirm-type="search"
            @confirm="doSearch"
          />
          <button size="mini" @click="doSearch">搜索</button>
        </view>
        <scroll-view scroll-y class="recipe-list">
          <view
            v-for="r in recipes"
            :key="r.id"
            :class="['recipe-item', { active: addForm.recipeId === r.id }]"
            @tap="addForm.recipeId = r.id"
          >
            <text>{{ r.name }}</text>
            <text class="muted">{{ Math.round(r.kcal) }} kcal</text>
          </view>
          <view class="muted hint" v-if="recipes.length === 0">输入关键词搜索菜谱</view>
        </scroll-view>
        <view class="form-row">
          <text class="label">分量</text>
          <view class="portions">
            <text
              v-for="p in portionOptions"
              :key="p.value"
              :class="['portion', { active: addForm.portionPermille === p.value }]"
              @tap="addForm.portionPermille = p.value"
            >{{ p.label }}</text>
          </view>
        </view>
        <button class="btn-primary" :disabled="!addForm.recipeId" @click="onSave">保存</button>
      </view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from "@dcloudio/uni-app";
import { computed, reactive, ref } from "vue";
import { api } from "../../utils/api";
import { ensureAuth } from "../../stores/user";
import { todayStr } from "../../utils/date";
import type { MealLog, Recipe } from "../../utils/types";

const date = ref(todayStr());
const logs = ref<MealLog[]>([]);
const showAdd = ref(false);
const keyword = ref("");
const recipes = ref<Recipe[]>([]);
const addForm = reactive({ mealType: 1, recipeId: 0, portionPermille: 1000 });

const portionOptions = [
  { label: "半份", value: 500 },
  { label: "标准份", value: 1000 },
  { label: "1.5份", value: 1500 },
  { label: "双份", value: 2000 },
];

const totalKcal = computed(() => logs.value.reduce((s, l) => s + (l.kcal ?? 0), 0));

onShow(async () => {
  if (!ensureAuth()) return;
  await load();
});

async function load() {
  try {
    logs.value = await api.dayLogs(date.value);
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "加载失败", icon: "none" });
  }
}

function onDate(value: string) {
  date.value = value;
  load();
}

function openAdd() {
  addForm.mealType = 1;
  addForm.recipeId = 0;
  addForm.portionPermille = 1000;
  recipes.value = [];
  keyword.value = "";
  showAdd.value = true;
  doSearch();
}

async function doSearch() {
  try {
    recipes.value = await api.searchRecipes(keyword.value, addForm.mealType);
  } catch {
    recipes.value = [];
  }
}

async function onSave() {
  if (!addForm.recipeId) {
    uni.showToast({ title: "请先选择菜谱", icon: "none" });
    return;
  }
  try {
    await api.checkin({ date: date.value, ...addForm });
    showAdd.value = false;
    uni.showToast({ title: "已记录", icon: "success" });
    await load();
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "保存失败", icon: "none" });
  }
}

function mealLabel(t: number): string {
  return ["", "早餐", "午餐", "晚餐"][t] ?? "其他";
}
</script>

<style scoped>
.date-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.date-value {
  font-size: 32rpx;
  font-weight: 600;
}
.log-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.log-name {
  font-size: 30rpx;
}
.kcal {
  color: #666;
}
.fab-wrap {
  position: fixed;
  bottom: 60rpx;
  left: 0;
  right: 0;
  display: flex;
  justify-content: center;
}
.fab {
  border-radius: 44rpx;
  padding: 0 60rpx;
  box-shadow: 0 8rpx 24rpx rgba(34, 197, 94, 0.4);
}
.mask {
  position: fixed;
  inset: 0;
  background: rgba(0, 0, 0, 0.4);
  display: flex;
  align-items: flex-end;
  z-index: 10;
}
.sheet {
  width: 100%;
  border-radius: 24rpx 24rpx 0 0;
  padding-bottom: calc(28rpx + env(safe-area-inset-bottom));
}
.sheet-title {
  font-size: 34rpx;
  font-weight: 600;
  margin-bottom: 12rpx;
}
.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 16rpx 0;
}
.label {
  color: #666;
}
.radio {
  margin-left: 24rpx;
}
.input {
  flex: 1;
  background: #f5f5f5;
  border-radius: 10rpx;
  padding: 12rpx 20rpx;
  margin-right: 16rpx;
}
.recipe-list {
  height: 360rpx;
  margin: 12rpx 0;
}
.recipe-item {
  display: flex;
  justify-content: space-between;
  padding: 20rpx 8rpx;
  border-bottom: 1rpx solid #f5f5f5;
}
.recipe-item.active {
  color: #16a34a;
  font-weight: 600;
}
.hint {
  padding: 40rpx 0;
  text-align: center;
}
.portions {
  display: flex;
  gap: 14rpx;
}
.portion {
  background: #f5f5f5;
  border-radius: 10rpx;
  padding: 8rpx 20rpx;
  font-size: 24rpx;
}
.portion.active {
  background: #f0fdf4;
  color: #16a34a;
  font-weight: 600;
}
</style>
