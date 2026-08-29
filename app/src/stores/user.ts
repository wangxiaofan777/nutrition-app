import { reactive } from "vue";
import { api, clearToken, getToken, setToken } from "../utils/api";
import type { Profile } from "../utils/types";

const STORE_KEY = "nutri_user";

interface UserState {
  nickname: string;
  profile: Profile | null;
}

function load(): UserState {
  try {
    const raw = uni.getStorageSync(STORE_KEY);
    if (raw) {
      return JSON.parse(raw as string) as UserState;
    }
  } catch {
    // 忽略本地缓存损坏
  }
  return { nickname: "", profile: null };
}

export const userStore = reactive<UserState>(load());

export function persist() {
  uni.setStorageSync(STORE_KEY, JSON.stringify(JSON.parse(JSON.stringify(userStore))));
}

export function hasToken(): boolean {
  return !!getToken();
}

export function saveToken(token: string) {
  setToken(token);
}

export function clearAuth() {
  clearToken();
  uni.removeStorageSync(STORE_KEY);
  userStore.nickname = "";
  userStore.profile = null;
}

/** 未登录则跳登录页；返回是否已登录。 */
export function ensureAuth(): boolean {
  if (!hasToken()) {
    uni.reLaunch({ url: "/pages/login/login" });
    return false;
  }
  return true;
}

export async function refreshProfile(): Promise<Profile | null> {
  const p = await api.getProfile();
  userStore.profile = p;
  persist();
  return p;
}
