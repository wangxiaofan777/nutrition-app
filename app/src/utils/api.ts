import type {
  DayPlan,
  MealLog,
  PlanMeal,
  Profile,
  Recipe,
  ReportPeriodType,
  ReportResp,
  SaveProfileReq,
  WeightItem,
} from "./types";

let BASE_URL = "";
// #ifndef H5
BASE_URL = (import.meta.env.VITE_API_BASE_URL as string) ?? "";
// #endif

const TOKEN_KEY = "nutri_token";

export function getToken(): string {
  try {
    return uni.getStorageSync(TOKEN_KEY) || "";
  } catch {
    return "";
  }
}

export function setToken(token: string) {
  uni.setStorageSync(TOKEN_KEY, token);
}

export function clearToken() {
  uni.removeStorageSync(TOKEN_KEY);
}

interface Payload<T> {
  code: number;
  message: string;
  data: T;
}

function request<T>(
  method: "GET" | "POST" | "PUT" | "DELETE",
  path: string,
  data?: unknown
): Promise<T> {
  return new Promise((resolve, reject) => {
    const header: Record<string, string> = { "Content-Type": "application/json" };
    const token = getToken();
    if (token) {
      header.Authorization = `Bearer ${token}`;
    }
    uni.request({
      url: BASE_URL + path,
      method,
      data: data as AnyObject | undefined,
      header,
      timeout: 15000,
      success: (res) => {
        const payload = res.data as Payload<T> | undefined;
        if (res.statusCode === 401) {
          clearToken();
          uni.reLaunch({ url: "/pages/login/login" });
          reject(new Error("请先登录"));
          return;
        }
        if (res.statusCode >= 200 && res.statusCode < 300 && payload && payload.code === 0) {
          resolve(payload.data);
        } else {
          reject(new Error(payload?.message || `请求失败(${res.statusCode})`));
        }
      },
      fail: (err) => {
        reject(new Error(err.errMsg || "网络错误"));
      },
    });
  });
}

export const api = {
  wechatLogin: (code: string, nickname?: string) =>
    request<{ token: string; needQuiz: boolean }>("POST", "/api/v1/auth/wechat", { code, nickname }),

  getProfile: () => request<Profile | null>("GET", "/api/v1/profile"),

  saveProfile: (p: SaveProfileReq) => request<Profile>("PUT", "/api/v1/profile", p),

  getTodayPlan: (force = false) =>
    request<DayPlan>("GET", `/api/v1/plan/today${force ? "?force=true" : ""}`),

  swapMeal: (planMealId: number, recipeId: number) =>
    request<PlanMeal>("POST", "/api/v1/plan/swap", { planMealId, recipeId }),

  searchRecipes: (keyword = "", mealType?: number) => {
    const kw = encodeURIComponent(keyword);
    const mt = mealType ? `&mealType=${mealType}` : "";
    return request<Recipe[]>("GET", `/api/v1/recipes?keyword=${kw}${mt}`);
  },

  checkin: (req: { date?: string; mealType: number; recipeId: number; portionPermille: number }) =>
    request<MealLog>("POST", "/api/v1/logs/meal", req),

  dayLogs: (date: string) => request<MealLog[]>("GET", `/api/v1/logs/day?date=${date}`),

  saveWeight: (weightKg: number, date?: string) =>
    request<WeightItem>("POST", "/api/v1/weight", { weightKg, date }),

  weightList: () => request<WeightItem[]>("GET", "/api/v1/weight/list"),

  report: (period: ReportPeriodType) =>
    request<ReportResp>("GET", `/api/v1/report/${period}`),

  deleteAccount: () => request<void>("DELETE", "/api/v1/account"),
};
