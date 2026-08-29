<template>
  <view>
    <view class="card">
      <view class="form-title">填写身体指标，生成你的专属三餐</view>
      <view class="muted notice">
        身高、体重等属于敏感个人信息，仅用于生成个性化推荐与报告，不会用于其他用途。
      </view>

      <view class="form-row">
        <text class="label">性别</text>
        <radio-group @change="(e: any) => (form.gender = Number(e.detail.value))">
          <label class="radio"><radio value="1" :checked="form.gender === 1" />男</label>
          <label class="radio"><radio value="2" :checked="form.gender === 2" />女</label>
        </radio-group>
      </view>

      <view class="form-row">
        <text class="label">出生年份</text>
        <picker
          mode="date"
          fields="year"
          :value="`${form.birthYear || 1995}`"
          start="1950-01-01"
          end="2008-12-31"
          @change="(e: any) => (form.birthYear = parseInt(e.detail.value))"
        >
          <view class="picker-value">{{ form.birthYear || "请选择" }} ▾</view>
        </picker>
      </view>

      <view class="form-row">
        <text class="label">身高 (cm)</text>
        <input class="input" type="digit" v-model="form.heightCm" placeholder="如 170" />
      </view>

      <view class="form-row">
        <text class="label">体重 (kg)</text>
        <input class="input" type="digit" v-model="form.weightKg" placeholder="如 65" />
      </view>

      <view class="form-row">
        <text class="label">日常活动量</text>
        <picker :range="activityLabels" @change="(e: any) => (form.activityLevel = Number(e.detail.value) + 1)">
          <view class="picker-value">{{ activityLabels[form.activityLevel - 1] }} ▾</view>
        </picker>
      </view>

      <view class="form-row">
        <text class="label">目标</text>
        <radio-group @change="(e: any) => (form.goal = Number(e.detail.value))">
          <label class="radio"><radio value="1" :checked="form.goal === 1" />减脂</label>
          <label class="radio"><radio value="2" :checked="form.goal === 2" />增肌</label>
          <label class="radio"><radio value="3" :checked="form.goal === 3" />维持</label>
        </radio-group>
      </view>
    </view>

    <view class="card">
      <label class="agree-row">
        <checkbox :checked="agree" @tap="agree = !agree" color="#22c55e" />
        <text class="agree-text">我同意采集上述身体信息，用于生成个性化推荐与报告（可随时在「我的」页修改或联系删除）</text>
      </label>
      <button class="btn-primary submit" :loading="saving" @click="onSave">保存并生成推荐</button>
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from "@dcloudio/uni-app";
import { reactive, ref } from "vue";
import { api } from "../../utils/api";
import { persist, userStore } from "../../stores/user";

const activityLabels = [
  "久坐（几乎不动）",
  "轻度活动（每周运动 1-3 次）",
  "中度活动（每周运动 3-5 次）",
  "高强度（每周运动 6-7 次）",
];

const form = reactive({
  gender: 1,
  birthYear: 0,
  heightCm: "" as string | number,
  weightKg: "" as string | number,
  activityLevel: 2,
  goal: 1,
});
const agree = ref(false);
const saving = ref(false);

onShow(async () => {
  // 修改场景：带出最新指标
  try {
    const p = await api.getProfile();
    if (p) {
      userStore.profile = p;
      form.gender = p.gender;
      form.birthYear = p.birthYear;
      form.heightCm = p.heightCm;
      form.weightKg = p.weightKg;
      form.activityLevel = p.activityLevel;
      form.goal = p.goal;
      agree.value = true;
    }
  } catch {
    // 首次填写无历史
  }
});

async function onSave() {
  if (!form.gender || !form.birthYear || !form.heightCm || !form.weightKg) {
    uni.showToast({ title: "请完整填写指标", icon: "none" });
    return;
  }
  if (!agree.value) {
    uni.showToast({ title: "请先单独勾选授权后提交", icon: "none" });
    return;
  }
  saving.value = true;
  try {
    const profile = await api.saveProfile({
      gender: form.gender,
      birthYear: form.birthYear,
      heightCm: Number(form.heightCm),
      weightKg: Number(form.weightKg),
      activityLevel: form.activityLevel,
      goal: form.goal,
    });
    userStore.profile = profile;
    persist();
    uni.showToast({ title: "已保存", icon: "success" });
    setTimeout(() => uni.reLaunch({ url: "/pages/index/index" }), 500);
  } catch (e) {
    const msg = e instanceof Error ? e.message : "保存失败";
    uni.showToast({ title: msg, icon: "none" });
  } finally {
    saving.value = false;
  }
}
</script>

<style scoped>
.form-title {
  font-size: 34rpx;
  font-weight: 600;
}
.notice {
  margin: 12rpx 0 8rpx;
}
.form-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24rpx 0;
  border-bottom: 1rpx solid #f0f0f0;
}
.label {
  width: 200rpx;
  color: #666;
}
.radio {
  margin-left: 24rpx;
}
.input {
  text-align: right;
  flex: 1;
}
.picker-value {
  color: #333;
}
.agree-row {
  display: flex;
  align-items: flex-start;
}
.agree-text {
  font-size: 24rpx;
  color: #666;
  margin-left: 8rpx;
  line-height: 1.6;
}
.submit {
  margin-top: 24rpx;
}
</style>
