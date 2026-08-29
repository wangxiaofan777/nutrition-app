<template>
  <div>
    <div class="toolbar card">
      <input v-model="q" placeholder="按昵称 / openId 搜索" @keyup.enter="reload(1)" />
      <button @click="reload(1)">查询</button>
    </div>

    <table>
      <thead>
        <tr>
          <th>ID</th>
          <th>昵称</th>
          <th>openId</th>
          <th>注册时间</th>
          <th>最新体重</th>
          <th>目标</th>
          <th>建档时间</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="u in rows" :key="u.id">
          <td class="mono">{{ u.id.slice(-8) }}</td>
          <td>{{ u.nickname || "-" }}</td>
          <td class="mono">{{ maskOpenId(u.openId) }}</td>
          <td>{{ fmt(u.createdAt) }}</td>
          <td>{{ u.latestWeightKg ?? "-" }}</td>
          <td>{{ u.goal === null ? "-" : GOALS[u.goal - 1] }}</td>
          <td>{{ u.profileSavedAt ?? "-" }}</td>
        </tr>
        <tr v-if="rows.length === 0">
          <td colspan="7" class="muted">无数据</td>
        </tr>
      </tbody>
    </table>

    <div class="pager">
      <span class="muted">共 {{ total }} 人 · 第 {{ page }} 页</span>
      <button :disabled="page <= 1" @click="reload(page - 1)">上一页</button>
      <button :disabled="page * 20 >= total" @click="reload(page + 1)">下一页</button>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { api, GOALS, UserRow } from "../api";

const rows = ref<UserRow[]>([]);
const total = ref(0);
const page = ref(1);
const q = ref("");

onMounted(() => reload(1));

async function reload(p: number) {
  page.value = p;
  const data = await api.users(p, q.value);
  rows.value = data.rows;
  total.value = data.total;
}

function maskOpenId(openId: string): string {
  if (openId.length <= 10) return openId;
  return openId.slice(0, 6) + "…" + openId.slice(-4);
}

function fmt(s: string): string {
  return s ? s.replace("T", " ").slice(0, 16) : "-";
}
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}
.mono {
  font-family: monospace;
  color: var(--muted);
}
</style>
