<template>
  <view class="wrap">
    <canvas canvas-id="poster" id="poster" class="poster" />
    <view class="actions">
      <button class="btn-primary" :loading="drawing" @click="onPreview">生成并预览图片</button>
      <!-- #ifdef MP-WEIXIN -->
      <button class="btn-plain" :disabled="!filePath" @click="onSave">保存到相册</button>
      <!-- #endif -->
    </view>
    <view class="muted hint">长按图片可转发给微信好友；海报仅为饮食记录统计，不构成医学建议。</view>
  </view>
</template>

<script setup lang="ts">
import { onLoad } from "@dcloudio/uni-app";
import { getCurrentInstance, ref } from "vue";
import { api } from "../../utils/api";
import type { ReportPeriodType, ReportResp } from "../../utils/types";

const instance = getCurrentInstance();
const drawing = ref(false);
const filePath = ref<string>("");
let report: ReportResp | null = null;
let periodLabel = "周报";

onLoad(async (options) => {
  const period = ((options?.period as ReportPeriodType) || "week") as ReportPeriodType;
  periodLabel = { week: "周报", month: "月报", year: "年报" }[period] ?? "周报";
  try {
    report = await api.report(period);
    await draw();
  } catch (e) {
    const msg = e instanceof Error ? e.message : "加载失败";
    uni.showToast({ title: msg, icon: "none" });
    setTimeout(() => uni.navigateBack(), 800);
  }
});

async function draw() {
  if (!report) return;
  const r = report;
  const ctx = uni.createCanvasContext("poster", instance?.proxy);
  const W = 320;

  ctx.setFillStyle("#ffffff");
  ctx.fillRect(0, 0, W, 480);
  ctx.setFillStyle("#16a34a");
  ctx.fillRect(0, 0, W, 64);
  ctx.setFillStyle("#ffffff");
  ctx.setFontSize(18);
  ctx.fillText(`饭搭子 · 饮食${periodLabel}`, 20, 40);

  ctx.setFillStyle("#999999");
  ctx.setFontSize(12);
  ctx.fillText(`${r.start} ~ ${r.end}`, 20, 92);

  const stats = [
    { v: String(Math.round(r.avgKcalIn)), l: "日均摄入 kcal" },
    { v: String(Math.round(r.targetKcal)), l: "目标 kcal" },
    { v: `${Math.round(r.checkinRate * 100)}%`, l: "打卡率" },
  ];
  stats.forEach((s, i) => {
    const x = 20 + i * 100;
    ctx.setFillStyle("#16a34a");
    ctx.setFontSize(24);
    ctx.fillText(s.v, x, 140);
    ctx.setFillStyle("#666666");
    ctx.setFontSize(11);
    ctx.fillText(s.l, x, 160);
  });

  ctx.setFillStyle("#f0f0f0");
  ctx.fillRect(20, 180, W - 40, 1);

  ctx.setFillStyle("#333333");
  ctx.setFontSize(14);
  ctx.fillText("宏量营养素供能占比", 20, 210);
  const macros = [
    { l: "蛋白质", v: r.proteinShare, c: "#16a34a" },
    { l: "脂肪", v: r.fatShare, c: "#f59e0b" },
    { l: "碳水", v: r.carbShare, c: "#3b82f6" },
  ];
  macros.forEach((m, i) => {
    const y = 230 + i * 34;
    ctx.setFillStyle("#666666");
    ctx.setFontSize(12);
    ctx.fillText(m.l, 20, y + 10);
    ctx.setFillStyle("#f0f0f0");
    ctx.fillRect(70, y, 170, 10);
    ctx.setFillStyle(m.c);
    ctx.fillRect(70, y, Math.max(2, 170 * m.v), 10);
    ctx.setFillStyle("#333333");
    ctx.fillText(`${Math.round(m.v * 100)}%`, 250, y + 10);
  });

  ctx.setFillStyle("#333333");
  ctx.setFontSize(14);
  ctx.fillText("体重变化", 20, 344);
  ctx.setFillStyle("#666666");
  ctx.setFontSize(12);
  const weightText =
    r.weightDelta != null
      ? `${r.weightStart} kg → ${r.weightEnd} kg（${r.weightDelta > 0 ? "+" : ""}${r.weightDelta} kg）`
      : "本周期未记录体重";
  ctx.fillText(weightText, 20, 366);

  ctx.setFillStyle("#333333");
  ctx.setFontSize(14);
  ctx.fillText("膳食结构", 20, 396);
  const cats = r.categories || [];
  const enough = cats.filter((c) => c.enough).length;
  const lack = cats
    .filter((c) => !c.enough)
    .map((c) => c.label)
    .join("、")
    .slice(0, 14);
  ctx.setFillStyle("#666666");
  ctx.setFontSize(12);
  ctx.fillText(`宝塔六类达标 ${enough}/${cats.length}`, 20, 418);
  if (lack) {
    ctx.fillText("偏少：" + lack, 20, 436);
  }

  ctx.setFillStyle("#bbbbbb");
  ctx.setFontSize(9);
  ctx.fillText("仅为饮食记录统计，不构成医学建议 · 饭搭子 MealBuddy", 20, 466);

  await new Promise<void>((resolve) => ctx.draw(false, resolve));
}

async function generate(): Promise<string> {
  drawing.value = true;
  try {
    await draw();
    return await new Promise<string>((resolve, reject) => {
      uni.canvasToTempFilePath({
        canvasId: "poster",
        success: (res: { tempFilePath: string }) => resolve(res.tempFilePath),
        fail: (err: { errMsg?: string }) => reject(new Error(err.errMsg || "生成失败")),
      } as any);
    });
  } finally {
    drawing.value = false;
  }
}

async function onPreview() {
  try {
    const path = await generate();
    filePath.value = path;
    uni.previewImage({ urls: [path] });
  } catch (e) {
    uni.showToast({ title: e instanceof Error ? e.message : "生成失败", icon: "none" });
  }
}

// #ifdef MP-WEIXIN
async function onSave() {
  try {
    if (!filePath.value) {
      filePath.value = await generate();
    }
    await uni.saveImageToPhotosAlbum({ filePath: filePath.value });
    uni.showToast({ title: "已保存到相册", icon: "success" });
  } catch (e: any) {
    const msg = e?.errMsg || "";
    if (msg.includes("auth") || msg.includes("deny")) {
      uni.showModal({
        title: "需要相册权限",
        content: "请在设置中允许保存图片到相册",
        confirmText: "去设置",
        success: (res) => {
          if (res.confirm) uni.openSetting({});
        },
      });
    } else {
      uni.showToast({ title: "保存失败", icon: "none" });
    }
  }
}
// #endif
</script>

<style scoped>
.wrap {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 30rpx 0 60rpx;
}
.poster {
  width: 640rpx;
  height: 960rpx;
  background: #fff;
  border-radius: 16rpx;
  box-shadow: 0 4rpx 20rpx rgba(0, 0, 0, 0.06);
}
.actions {
  display: flex;
  gap: 20rpx;
  margin-top: 36rpx;
}
.btn-plain {
  background: #f0fdf4;
  color: #16a34a;
}
.hint {
  margin-top: 24rpx;
  padding: 0 40rpx;
  text-align: center;
  line-height: 1.6;
}
</style>
