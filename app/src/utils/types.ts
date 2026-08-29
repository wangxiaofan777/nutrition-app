export interface Profile {
  gender: number;
  birthYear: number;
  heightCm: number;
  weightKg: number;
  activityLevel: number;
  goal: number;
  bmr: number;
  tdee: number;
  targetKcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
}

export interface SaveProfileReq {
  gender: number;
  birthYear: number;
  heightCm: number;
  weightKg: number;
  activityLevel: number;
  goal: number;
}

export interface RecipeOption {
  recipeId: number;
  name: string;
  kcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
  cookMinutes: number;
  tags: string;
}

export interface PlanMeal {
  id: number;
  mealType: number;
  label: string;
  targetKcal: number;
  chosen: RecipeOption | null;
  options: RecipeOption[];
}

export interface DayPlan {
  planId: number;
  planDate: string;
  targetKcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
  meals: PlanMeal[];
}

export interface Recipe {
  id: number;
  name: string;
  mealType: number;
  kcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
  category: number;
  cookMinutes: number;
  tags: string;
}

export interface MealLog {
  id: number;
  logDate: string;
  mealType: number;
  recipeId: number | null;
  recipeName: string;
  source: number;
  portion: number;
  kcal: number;
  proteinG: number;
  fatG: number;
  carbG: number;
  category: number;
}

export interface WeightItem {
  id: number;
  measuredDate: string;
  weightKg: number;
}

export interface CategoryFreq {
  category: number;
  label: string;
  days: number;
  reference: number;
  enough: boolean;
}

export interface NameCount {
  name: string;
  count: number;
}

export type ReportPeriodType = "week" | "month" | "year";

export interface ReportResp {
  period: ReportPeriodType;
  periodLabel: string;
  start: string;
  end: string;
  targetKcal: number;
  avgKcalIn: number;
  prevAvgKcalIn: number | null;
  daysLogged: number;
  checkinCount: number;
  checkinRate: number;
  proteinShare: number;
  fatShare: number;
  carbShare: number;
  weightStart: number | null;
  weightEnd: number | null;
  weightDelta: number | null;
  categories: CategoryFreq[];
  topRecipes: NameCount[];
}
