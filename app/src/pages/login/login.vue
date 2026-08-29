<template>
  <view class="wrap">
    <view class="logo">🍚</view>
    <view class="title">饭搭子</view>
    <view class="slogan">按你的身体指标，安排今天的三餐</view>
    <button class="btn-primary login-btn" :loading="loading" @click="onLogin">
      微信一键登录
    </button>
    <view class="muted tips">登录即表示同意《用户协议》与《隐私政策》</view>
  </view>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { api, setToken } from "../../utils/api";
import { refreshProfile } from "../../stores/user";

const loading = ref(false);

async function onLogin() {
  if (loading.value) return;
  loading.value = true;
  try {
    let code = "h5dev_" + Date.now();
    // #ifdef MP-WEIXIN
    const loginRes = (await uni.login({ provider: "weixin" })) as unknown as {
      code?: string;
    };
    if (loginRes?.code) code = loginRes.code;
    // #endif
    const res = await api.wechatLogin(code);
    setToken(res.token);
    if (res.needQuiz) {
      uni.reLaunch({ url: "/pages/quiz/quiz" });
    } else {
      await refreshProfile().catch(() => null);
      uni.reLaunch({ url: "/pages/index/index" });
    }
  } catch (e) {
    const msg = e instanceof Error ? e.message : "登录失败";
    uni.showToast({ title: msg, icon: "none" });
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-top: 220rpx;
}
.logo {
  font-size: 120rpx;
}
.title {
  font-size: 48rpx;
  font-weight: 600;
  margin-top: 24rpx;
}
.slogan {
  color: #999;
  margin-top: 16rpx;
}
.login-btn {
  margin-top: 120rpx;
  width: 80%;
}
.tips {
  margin-top: 32rpx;
}
</style>
