/**
 * 管理后台 API 封装：登录态由 HttpOnly Cookie（admin_session）承载，
 * 前端不保存任何令牌；401 统一抛 ApiError(401) 交由 App 回到登录页。
 */

export class ApiError extends Error {
  constructor(public code: number, message: string) {
    super(message);
  }
}

async function request<T>(method: string, url: string, body?: unknown): Promise<T> {
  let res: Response;
  try {
    res = await fetch(url, {
      method,
      credentials: "same-origin",
      headers: body !== undefined ? { "Content-Type": "application/json" } : undefined,
      body: body !== undefined ? JSON.stringify(body) : undefined,
    });
  } catch {
    throw new ApiError(-1, "网络异常，请稍后再试");
  }
  let payload: { code?: number; message?: string; data?: T };
  try {
    payload = await res.json();
  } catch {
    throw new ApiError(res.status, `请求失败（HTTP ${res.status}）`);
  }
  if (res.status === 401 || payload.code === 401) {
    throw new ApiError(401, payload.message || "登录已失效，请重新登录");
  }
  if (payload.code !== 0) {
    throw new ApiError(payload.code ?? res.status, payload.message || "请求失败");
  }
  return payload.data as T;
}

// ---------- 类型（Long ID 由后端序列化为字符串，防 JS 精度丢失） ----------

export interface Paged<T> {
  total: number;
  page: number;
  size: number;
  rows: T[];
}

export interface Stats {
  userCount: number;
  profileCount: number;
  todayPlanCount: number;
  logCount: number;
  recipeCount: number;
  activeRecipeCount: number;
}

export interface RecipeRow {
  id: string;
  name: string;
  mealType: number;
  kcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
  category: number;
  cookMinutes: number;
  tags: string;
  status: number;
}

export interface RecipeSaveReq {
  name: string;
  mealType: number;
  kcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
  category: number;
  cookMinutes: number;
  tags: string;
  status: number;
}

export interface UserRow {
  id: string;
  openId: string;
  nickname: string;
  createdAt: string;
  latestWeightKg: number | null;
  goal: number | null;
  profileSavedAt: string | null;
}

// 服务端把 Long 一律序列化为字符串，统计/分页数字统一在此还原
const n = (v: unknown): number => (typeof v === "number" ? v : Number(v) || 0);

export const MEAL_TYPES = ["通用", "早餐", "午餐", "晚餐"];
export const CATEGORIES = ["谷薯", "蔬菜", "水果", "肉蛋", "水产", "奶豆", "混合"];
export const GOALS = ["减脂", "增肌", "维持"];

// ---------- 接口 ----------

export const api = {
  login: (password: string) =>
    request<{ expiresIn: number }>("POST", "/api/v1/admin/auth/login", { password }),
  logout: () => request<void>("POST", "/api/v1/admin/auth/logout"),
  me: () => request<{ authenticated: boolean }>("GET", "/api/v1/admin/auth/me"),

  stats: async (): Promise<Stats> => {
    const s = await request<Record<string, any>>("GET", "/api/v1/admin/stats");
    return {
      userCount: n(s.userCount),
      profileCount: n(s.profileCount),
      todayPlanCount: n(s.todayPlanCount),
      logCount: n(s.logCount),
      recipeCount: n(s.recipeCount),
      activeRecipeCount: n(s.activeRecipeCount),
    };
  },

  recipes: async (
    page: number,
    opts: { keyword?: string; mealType?: number; status?: number } = {}
  ): Promise<Paged<RecipeRow>> => {
    const params = new URLSearchParams({ page: String(page), size: "20" });
    if (opts.keyword) params.set("keyword", opts.keyword);
    if (opts.mealType !== undefined) params.set("mealType", String(opts.mealType));
    if (opts.status !== undefined) params.set("status", String(opts.status));
    const p = await request<Record<string, any>>(
      "GET",
      `/api/v1/admin/recipes?${params.toString()}`
    );
    return { total: n(p.total), page: n(p.page), size: n(p.size), rows: p.rows ?? [] };
  },

  createRecipe: (body: RecipeSaveReq) =>
    request<RecipeRow>("POST", "/api/v1/admin/recipes", body),

  updateRecipe: (id: string, body: RecipeSaveReq) =>
    request<RecipeRow>("PUT", `/api/v1/admin/recipes/${id}`, body),

  offlineRecipe: (id: string) => request<void>("DELETE", `/api/v1/admin/recipes/${id}`),

  users: async (page: number, q: string): Promise<Paged<UserRow>> => {
    const p = await request<Record<string, any>>(
      "GET",
      `/api/v1/admin/users?page=${page}&size=20${q ? `&q=${encodeURIComponent(q)}` : ""}`
    );
    return { total: n(p.total), page: n(p.page), size: n(p.size), rows: p.rows ?? [] };
  },
};
