<template>
  <view>
    <view class="card" v-if="p">
      <view class="section-title">我的身体指标</view>
      <view class="grid">
        <view class="cell"><text class="muted">性别</text><text>{{ p.gender === 1 ? "男" : "女" }}</text></view>
        <view class="cell"><text class="muted">年龄</text><text>{{ age }} 岁</text></view>
        <view class="cell"><text class="muted">身高</text><text>{{ p.heightCm }} cm</text></view>
        <view class="cell"><text class="muted">体重</text><text>{{ p.weightKg }} kg</text></view>
      </view>
      <view class="grid">
        <view class="cell"><text class="muted">基础代谢</text><text>{{ Math.round(p.bmr) }} kcal</text></view>
        <view class="cell"><text class="muted">每日消耗</text><text>{{ Math.round(p.tdee) }} kcal</text></view>
        <view class="cell"><text class="muted">目标</text><text>{{ goalLabel }}</text></view>
        <view class="cell highlight"><text class="muted">建议摄入</text><text>{{ Math.round(p.targetKcal) }} kcal</text></view>
      </view>
    </view>

    <view class="card" v-else>
      <view class="muted">还没有身体指标</view>
      <button class="btn-primary" @click="goQuiz">去填写</button>
    </view>

    <view class="card actions">
      <button class="action" @click="goQuiz">✏️ 修改身体指标</button>
      <button class="action" @click="goWeight">⚖️ 记录体重</button>
      <button class="action logout" @click="onLogout">退出登录</button>
      <button class="action logout" @click="onDeleteAccount">注销账号并删除数据</button>
    </view>

    <view class="muted about">
      饭搭子 v0.1.0 · 身体信息仅用于生成个性化推荐与报告，不会对外提供。
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from "@dcloudio/uni-app";
import { computed, ref } from "vue";
import { api } from "../../utils/api";
import { clearAuth, ensureAuth, persist, userStore } from "../../stores/user";
import type { Profile } from "../../utils/types";

const p = ref<Profile | null>(null);

const age = computed(() => (p.value ? new Date().getFullYear() - p.value.birthYear : "-"));
const goalLabel = computed(() => ["", "减脂", "增肌", "维持"][p.value?.goal ?? 3] ?? "-");

onShow(async () => {
  if (!ensureAuth()) return;
  try {
    p.value = await api.getProfile();
    userStore.profile = p.value;
    persist();
  } catch {
    // 未建档
    p.value = null;
  }
});

function goQuiz() {
  uni.navigateTo({ url: "/pages/quiz/quiz" });
}

function goWeight() {
  uni.navigateTo({ url: "/pages/weight/weight" });
}

function onLogout() {
  uni.showModal({
    title: "退出登录",
    content: "确定退出当前账号？",
    success: (res) => {
      if (res.confirm) {
        clearAuth();
        uni.reLaunch({ url: "/pages/login/login" });
      }
    },
  });
}

function onDeleteAccount() {
  uni.showModal({
    title: "注销账号",
    content: "将永久删除你的身体指标、饮食记录、体重与方案数据，且不可恢复。确定继续？",
    confirmText: "注销",
    confirmColor: "#ef4444",
    success: async (res) => {
      if (!res.confirm) return;
      try {
        await api.deleteAccount();
        uni.showToast({ title: "已注销", icon: "none" });
        clearAuth();
        setTimeout(() => uni.reLaunch({ url: "/pages/login/login" }), 500);
      } catch (e) {
        uni.showToast({
          title: e instanceof Error ? e.message : "注销失败",
          icon: "none",
        });
      }
    },
  });
}
</script>

<style scoped>
.section-title {
  font-size: 32rpx;
  font-weight: 600;
  margin-bottom: 20rpx;
}
.grid {
  display: flex;
  flex-wrap: wrap;
}
.cell {
  width: 50%;
  display: flex;
  justify-content: space-between;
  padding: 14rpx 0;
}
.cell.highlight text {
  color: #16a34a;
  font-weight: 600;
}
.actions {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}
.action {
  background: #f7f7f7;
  border-radius: 12rpx;
  text-align: left;
  padding-left: 24rpx;
}
.logout {
  color: #ef4444;
}
.about {
  padding: 10rpx 32rpx 40rpx;
  line-height: 1.6;
}
</style>
