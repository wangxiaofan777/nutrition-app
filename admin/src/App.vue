<template>
  <div>
    <LoginView v-if="!authed" @ok="authed = true" />
    <template v-else>
      <header class="topbar">
        <span class="brand">饭搭子管理后台</span>
        <nav>
          <button :class="{ primary: view === 'dashboard' }" @click="view = 'dashboard'">看板</button>
          <button :class="{ primary: view === 'recipes' }" @click="view = 'recipes'">菜谱</button>
          <button :class="{ primary: view === 'users' }" @click="view = 'users'">用户</button>
          <button @click="onLogout">退出</button>
        </nav>
      </header>
      <main class="main">
        <DashboardView v-if="view === 'dashboard'" />
        <RecipesView v-else-if="view === 'recipes'" />
        <UsersView v-else />
      </main>
    </template>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { api } from "./api";
import LoginView from "./views/LoginView.vue";
import DashboardView from "./views/DashboardView.vue";
import RecipesView from "./views/RecipesView.vue";
import UsersView from "./views/UsersView.vue";

const authed = ref(false);
const view = ref<"dashboard" | "recipes" | "users">("dashboard");

onMounted(async () => {
  try {
    await api.me();
    authed.value = true;
  } catch {
    authed.value = false;
  }
});

async function onLogout() {
  try {
    await api.logout();
  } finally {
    authed.value = false;
  }
}
</script>

<style scoped>
.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #fff;
  border-bottom: 1px solid var(--border);
  padding: 12px 24px;
  position: sticky;
  top: 0;
  z-index: 5;
}
.brand {
  font-weight: 700;
  color: var(--green);
}
nav {
  display: flex;
  gap: 8px;
}
.main {
  padding: 20px 24px;
  max-width: 1200px;
  margin: 0 auto;
}
</style>
