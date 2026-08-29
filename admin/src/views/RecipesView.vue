<template>
  <div>
    <div class="toolbar card">
      <input v-model="keyword" placeholder="按菜名搜索" @keyup.enter="reload(1)" />
      <select v-model.number="mealType">
        <option :value="undefined">全部餐次</option>
        <option v-for="(m, i) in MEAL_TYPES" :key="i" :value="i">{{ m }}</option>
      </select>
      <select v-model.number="status">
        <option :value="undefined">全部状态</option>
        <option :value="1">在架</option>
        <option :value="0">下架</option>
      </select>
      <button @click="reload(1)">查询</button>
      <button class="primary" @click="openCreate">＋ 新增菜谱</button>
    </div>

    <table>
      <thead>
        <tr>
          <th>菜名</th>
          <th>餐次</th>
          <th>kcal</th>
          <th>蛋白/脂肪/碳水 g</th>
          <th>类别</th>
          <th>时长</th>
          <th>标签</th>
          <th>状态</th>
          <th>操作</th>
        </tr>
      </thead>
      <tbody>
        <tr v-for="r in rows" :key="r.id">
          <td>{{ r.name }}</td>
          <td>{{ MEAL_TYPES[r.mealType] }}</td>
          <td>{{ r.kcal }}</td>
          <td>{{ r.proteinG }} / {{ r.fatG }} / {{ r.carbG }}</td>
          <td>{{ CATEGORIES[r.category - 1] }}</td>
          <td>{{ r.cookMinutes }}分</td>
          <td>{{ r.tags }}</td>
          <td>
            <span class="tag" :class="r.status === 1 ? 'on' : 'off'">
              {{ r.status === 1 ? "在架" : "下架" }}
            </span>
          </td>
          <td>
            <button @click="openEdit(r)">编辑</button>
            <button v-if="r.status === 1" class="danger" @click="onOffline(r)">下架</button>
            <button v-else @click="onRestore(r)">恢复</button>
          </td>
        </tr>
        <tr v-if="rows.length === 0">
          <td colspan="9" class="muted">无数据</td>
        </tr>
      </tbody>
    </table>

    <div class="pager">
      <span class="muted">共 {{ total }} 条 · 第 {{ page }} 页</span>
      <button :disabled="page <= 1" @click="reload(page - 1)">上一页</button>
      <button :disabled="page * 20 >= total" @click="reload(page + 1)">下一页</button>
    </div>

    <div class="mask" v-if="editing" @tap.self="editing = null">
      <div class="modal">
        <h3>{{ editing.id ? "编辑菜谱" : "新增菜谱" }}</h3>
        <div class="form-grid">
          <label>菜名<input v-model="form.name" placeholder="如：鸡胸肉糙米饭" /></label>
          <label>餐次
            <select v-model.number="form.mealType">
              <option v-for="(m, i) in MEAL_TYPES" :key="i" :value="i">{{ m }}</option>
            </select>
          </label>
          <label>热量 kcal/份<input v-model.number="form.kcal" type="number" /></label>
          <label>蛋白 g<input v-model.number="form.proteinG" type="number" /></label>
          <label>脂肪 g<input v-model.number="form.fatG" type="number" /></label>
          <label>碳水 g<input v-model.number="form.carbG" type="number" /></label>
          <label>类别（膳食宝塔）
            <select v-model.number="form.category">
              <option v-for="(c, i) in CATEGORIES" :key="i" :value="i + 1">{{ c }}</option>
            </select>
          </label>
          <label>烹饪时长（分钟）<input v-model.number="form.cookMinutes" type="number" /></label>
          <label>标签（逗号分隔）<input v-model="form.tags" placeholder="快手,高蛋白" /></label>
          <label>状态
            <select v-model.number="form.status">
              <option :value="1">在架</option>
              <option :value="0">下架</option>
            </select>
          </label>
        </div>
        <p class="err" v-if="error">{{ error }}</p>
        <div class="actions">
          <button @click="editing = null">取消</button>
          <button class="primary" :disabled="saving" @click="onSave">
            {{ saving ? "保存中…" : "保存" }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { api, ApiError, CATEGORIES, MEAL_TYPES, RecipeRow } from "../api";

const rows = ref<RecipeRow[]>([]);
const total = ref(0);
const page = ref(1);
const keyword = ref("");
const mealType = ref<number | undefined>(undefined);
const status = ref<number | undefined>(undefined);

const editing = ref<Partial<RecipeRow> | null>(null);
const saving = ref(false);
const error = ref("");

const emptyForm = {
  name: "",
  mealType: 0,
  kcal: 0,
  proteinG: 0,
  fatG: 0,
  carbG: 0,
  category: 7,
  cookMinutes: 15,
  tags: "",
  status: 1,
};
const form = ref({ ...emptyForm });

onMounted(() => reload(1));

async function reload(p: number) {
  page.value = p;
  const data = await api.recipes(p, {
    keyword: keyword.value || undefined,
    mealType: mealType.value,
    status: status.value,
  });
  rows.value = data.rows;
  total.value = data.total;
}

function openCreate() {
  form.value = { ...emptyForm };
  editing.value = {};
}

function openEdit(r: RecipeRow) {
  form.value = { ...r };
  editing.value = { ...r };
}

async function onSave() {
  if (!form.value.name?.trim()) {
    error.value = "菜名不能为空";
    return;
  }
  saving.value = true;
  error.value = "";
  const body = { ...form.value, name: form.value.name.trim() };
  try {
    if (editing.value?.id) {
      await api.updateRecipe(editing.value.id, body);
    } else {
      await api.createRecipe(body);
    }
    editing.value = null;
    await reload(page.value);
  } catch (e) {
    error.value = e instanceof ApiError ? e.message : "保存失败";
  } finally {
    saving.value = false;
  }
}

async function onOffline(r: RecipeRow) {
  if (!confirm(`下架「${r.name}」？用户端将不再推荐该菜谱。`)) return;
  await api.offlineRecipe(r.id);
  await reload(page.value);
}

async function onRestore(r: RecipeRow) {
  await api.updateRecipe(r.id, { ...formOf(r), status: 1 });
  await reload(page.value);
}

function formOf(r: RecipeRow) {
  return {
    name: r.name,
    mealType: r.mealType,
    kcal: r.kcal,
    proteinG: r.proteinG,
    fatG: r.fatG,
    carbG: r.carbG,
    category: r.category,
    cookMinutes: r.cookMinutes,
    tags: r.tags,
    status: r.status,
  };
}
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
  align-items: center;
}
.toolbar .primary {
  margin-left: auto;
}
td button {
  margin-right: 6px;
  padding: 4px 10px;
  font-size: 13px;
}
.err {
  color: var(--danger);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
