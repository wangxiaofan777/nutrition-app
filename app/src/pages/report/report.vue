<template>
  <view>
    <view class="seg">
      <text
        v-for="p in periods"
        :key="p.value"
        :class="['seg-item', { on: period === p.value }]"
        @tap="switchPeriod(p.value)"
      >{{ p.label }}</text>
    </view>

    <view class="card" v-if="report">
      <view class="title-row">
        <view class="section-title">{{ report.periodLabel }}（{{ report.start }} ~ {{ report.end }}）</view>
        <button size="mini" class="btn-plain" @click="goPoster">分享海报</button>
      </view>
      <view class="stat-grid">
        <view class="stat">
          <view class="stat-num">{{ Math.round(report.avgKcalIn) }}</view>
          <view class="muted">日均摄入 kcal</view>
        </view>
        <view class="stat">
          <view class="stat-num">{{ Math.round(report.targetKcal) }}</view>
          <view class="muted">目标 kcal</view>
        </view>
        <view class="stat">
          <view class="stat-num">{{ Math.round(report.checkinRate * 100) }}%</view>
          <view class="muted">打卡率（{{ report.checkinCount }} 餐）</view>
        </view>
      </view>
      <view class="muted prev-line" v-if="report.prevAvgKcalIn != null">
        上一周期日均 {{ Math.round(report.prevAvgKcalIn) }} kcal，
        {{ avgDiff === 0 ? "与上期持平" : (avgDiff > 0 ? "比上期多 " : "比上期少 ") + Math.abs(Math.round(avgDiff)) + " kcal" }}
      </view>
    </view>

    <view class="card" v-if="report">
      <view class="section-title">宏量营养素供能占比</view>
      <view class="macro-row" v-for="m in macroRows" :key="m.label">
        <text class="macro-label">{{ m.label }}</text>
        <progress :percent="Math.min(100, Math.round(m.value * 100))" stroke-width="8" activeColor="#22c55e" class="macro-bar" />
        <text class="macro-value">{{ Math.round(m.value * 100) }}%<text class="muted"> / {{ m.target }}%</text></text>
      </view>
    </view>

    <view class="card" v-if="report">
      <view class="section-title">体重变化</view>
      <view v-if="report.weightDelta != null">
        <view class="weight-line">
          <text class="muted">{{ report.weightStart }} kg → {{ report.weightEnd }} kg</text>
          <text :class="['weight-delta', { down: report.weightDelta < 0, up: report.weightDelta > 0 }]">
            {{ report.weightDelta > 0 ? "+" : "" }}{{ report.weightDelta }} kg
          </text>
        </view>
      </view>
      <view class="muted" v-else>本周期没有体重记录，去「我的 → 记录体重」补一条吧</view>
    </view>

    <view class="card" v-if="report">
      <view class="section-title">膳食结构（有吃的天数 / 参考频次）</view>
      <view class="cat-row" v-for="c in report.categories" :key="c.category">
        <text class="cat-label">{{ c.label }}</text>
        <text>{{ c.days }} / {{ c.reference }} 天</text>
        <text :class="c.enough ? 'ok' : 'warn'">{{ c.enough ? "达标" : "偏少" }}</text>
      </view>
    </view>

    <view class="card" v-if="report && report.topRecipes.length">
      <view class="section-title">最常吃</view>
      <view class="cat-row" v-for="r in report.topRecipes" :key="r.name">
        <text>{{ r.name }}</text>
        <text class="muted">{{ r.count }} 次</text>
      </view>
    </view>

    <view class="card" v-if="!report && loaded">
      <view class="muted">加载失败或尚未建档</view>
    </view>

    <view class="muted disclaimer">
      本报告仅为饮食记录的统计分析，不构成医学建议；营养数据为估算值；如有慢性疾病或特殊情况，请遵医嘱。
    </view>
  </view>
</template>

<script setup lang="ts">
import { onShow } from "@dcloudio/uni-app";
import { computed, ref } from "vue";
import { api } from "../../utils/api";
import { ensureAuth } from "../../stores/user";
import type { ReportPeriodType, ReportResp } from "../../utils/types";

const periods: { value: ReportPeriodType; label: string }[] = [
  { value: "week", label: "周报" },
  { value: "month", label: "月报" },
  { value: "year", label: "年报" },
];

const period = ref<ReportPeriodType>("week");
const report = ref<ReportResp | null>(null);
const loaded = ref(false);

const macroRows = computed(() =>
  report.value
    ? [
        { label: "蛋白质", value: report.value.proteinShare, target: 25 },
        { label: "脂肪", value: report.value.fatShare, target: 25 },
        { label: "碳水", value: report.value.carbShare, target: 50 },
      ]
    : []
);

const avgDiff = computed(() => {
  if (!report.value || report.value.prevAvgKcalIn == null) return 0;
  return Math.round(report.value.avgKcalIn - report.value.prevAvgKcalIn);
});

onShow(async () => {
  if (!ensureAuth()) return;
  await load();
});

async function load() {
  try {
    report.value = await api.report(period.value);
  } catch (e) {
    const msg = e instanceof Error ? e.message : "";
    if (msg) uni.showToast({ title: msg, icon: "none" });
  } finally {
    loaded.value = true;
  }
}

function switchPeriod(p: ReportPeriodType) {
  if (period.value === p) return;
  period.value = p;
  report.value = null;
  load();
}

function goPoster() {
  uni.navigateTo({ url: `/pages/report/poster?period=${period.value}` });
}
</script>

<style scoped>
.seg {
  display: flex;
  background: #fff;
  margin: 20rpx;
  border-radius: 14rpx;
  padding: 8rpx;
}
.seg-item {
  flex: 1;
  text-align: center;
  padding: 14rpx 0;
  border-radius: 10rpx;
  color: #666;
  font-size: 28rpx;
}
.seg-item.on {
  background: #f0fdf4;
  color: #16a34a;
  font-weight: 600;
}
.title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}
.title-row .section-title {
  margin-bottom: 0;
}
.btn-plain {
  background: #f0fdf4;
  color: #16a34a;
}
.section-title {
  font-size: 32rpx;
  font-weight: 600;
  margin-bottom: 20rpx;
}
.stat-grid {
  display: flex;
  justify-content: space-between;
}
.stat {
  text-align: center;
  flex: 1;
}
.stat-num {
  font-size: 40rpx;
  font-weight: 700;
  color: #16a34a;
}
.prev-line {
  margin-top: 16rpx;
  text-align: center;
}
.macro-row {
  display: flex;
  align-items: center;
  padding: 10rpx 0;
}
.macro-label {
  width: 120rpx;
  color: #666;
}
.macro-bar {
  flex: 1;
  margin: 0 16rpx;
}
.macro-value {
  width: 150rpx;
  text-align: right;
}
.weight-line {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
.weight-delta {
  font-weight: 600;
}
.weight-delta.down {
  color: #16a34a;
}
.weight-delta.up {
  color: #f59e0b;
}
.cat-row {
  display: flex;
  justify-content: space-between;
  padding: 12rpx 0;
  border-bottom: 1rpx solid #f7f7f7;
}
.cat-label {
  width: 120rpx;
}
.ok {
  color: #16a34a;
}
.warn {
  color: #f59e0b;
}
.disclaimer {
  padding: 10rpx 32rpx 40rpx;
  line-height: 1.6;
}
</style>
