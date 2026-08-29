<template>
  <view>
    <view class="card">
      <view class="form-row">
        <text class="label">日期</text>
        <picker mode="date" :value="date" @change="(e: any) => (date = e.detail.value)">
          <view class="value">{{ date }} ▾</view>
        </picker>
      </view>
      <view class="form-row">
        <text class="label">体重 (kg)</text>
        <input class="input" type="digit" v-model="weightKg" placeholder="如 65.5" />
      </view>
      <button class="btn-primary" :loading="saving" @click="onSave">保存</button>
      <view class="muted tip" v-if="delta !== null">
        相比 {{ firstDate }}：{{ delta > 0 ? "+" : "" }}{{ delta }} kg
      </view>
    </view>

    <view class="card" v-for="w in list" :key="w.id">
      <view class="log-row">
        <text class="muted">{{ w.measuredDate }}</text>
        <text class="value">{{ w.weightKg }} kg</text>
      </view>
    </view>
    <view class="card" v-if="list.length === 0">
      <view class="muted">还没有体重记录，建议每周固定时间称一次</view>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from "@dcloudio/uni-app";
import { computed, ref } from "vue";
import { api } from "../../utils/api";
import { ensureAuth, persist, userStore } from "../../stores/user";
import { todayStr } from "../../utils/date";
import type { WeightItem } from "../../utils/types";

const date = ref(todayStr());
const weightKg = ref("");
const saving = ref(false);
const list = ref<WeightItem[]>([]);

const delta = computed(() => {
  if (list.value.length < 1) return null;
  const first = list.value[list.value.length - 1];
  const last = list.value[0];
  return Math.round((last.weightKg - first.weightKg) * 10) / 10;
});
const firstDate = computed(() =>
  list.value.length ? list.value[list.value.length - 1].measuredDate : ""
);

onShow(async () => {
  if (!ensureAuth()) return;
  await load();
});

async function load() {
  try {
    list.value = await api.weightList();
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "加载失败", icon: "none" });
  }
}

async function onSave() {
  const kg = Number(weightKg.value);
  if (!kg || kg < 30 || kg > 300) {
    uni.showToast({ title: "请输入合理体重", icon: "none" });
    return;
  }
  saving.value = true;
  try {
    await api.saveWeight(kg, date.value);
    uni.showToast({ title: "已记录", icon: "success" });
    weightKg.value = "";
    // 体重变化后同步本地缓存里的档案
    await refreshProfileQuietly();
    await load();
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "保存失败", icon: "none" });
  } finally {
    saving.value = false;
  }
}

async function refreshProfileQuietly() {
  try {
    userStore.profile = await api.getProfile();
    persist();
  } catch {
    // 忽略
  }
}
</script>

<style scoped>
.form-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20rpx 0;
}
.label {
  color: #666;
}
.value {
  font-size: 32rpx;
  font-weight: 600;
}
.input {
  text-align: right;
  flex: 1;
}
.tip {
  margin-top: 16rpx;
  text-align: center;
}
.log-row {
  display: flex;
  justify-content: space-between;
}
</style>
