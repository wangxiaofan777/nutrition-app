<template>
  <div class="login-wrap">
    <form class="card login-card" @submit.prevent="onSubmit">
      <h2>饭搭子管理后台</h2>
      <input
        v-model="password"
        type="password"
        placeholder="管理口令（ADMIN_TOKEN）"
        autofocus
      />
      <button class="primary" type="submit" :disabled="loading || !password">
        {{ loading ? "登录中…" : "登录" }}
      </button>
      <p class="err" v-if="error">{{ error }}</p>
    </form>
  </div>
</template>

<script setup lang="ts">
import { ref } from "vue";
import { api, ApiError } from "../api";

const emit = defineEmits<{ ok: [] }>();

const password = ref("");
const loading = ref(false);
const error = ref("");

async function onSubmit() {
  if (!password.value || loading.value) return;
  loading.value = true;
  error.value = "";
  try {
    await api.login(password.value);
    emit("ok");
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : "登录失败";
  } finally {
    loading.value = false;
  }
}
</script>

<style scoped>
.login-wrap {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
}
.login-card {
  width: 340px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}
.login-card h2 {
  margin: 0;
  text-align: center;
  color: var(--green);
}
.err {
  color: var(--danger);
  margin: 0;
  font-size: 13px;
}
</style>
