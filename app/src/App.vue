<script setup lang="ts">
import { onLaunch } from "@dcloudio/uni-app";

onLaunch(() => {
  console.log("MealBuddy launched");
});
</script>

<style>
page {
  background-color: #f7f7f7;
  color: #333;
  font-size: 28rpx;
}
.card {
  background: #fff;
  border-radius: 16rpx;
  padding: 28rpx;
  margin: 20rpx;
}
.btn-primary {
  background: #22c55e;
  color: #fff;
  border-radius: 12rpx;
}
.btn-primary[disabled] {
  background: #a7dcb9;
  color: #fff;
}
.tag {
  display: inline-block;
  background: #f0fdf4;
  color: #16a34a;
  border-radius: 8rpx;
  padding: 2rpx 12rpx;
  margin-right: 10rpx;
  font-size: 22rpx;
}
.muted {
  color: #999;
  font-size: 24rpx;
}
</style>
