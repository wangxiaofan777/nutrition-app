#!/usr/bin/env python3
"""菜谱种子数据一致性校验（无第三方依赖）。

检查项：
1. 菜名重复（会导致增量播种逻辑混乱）
2. mealType / category / status 取值合法
3. 热量与三大营养素自洽：kcal ≈ 4P+9F+4C（偏差 > TOLERANCE 视为异常）

用法：python3 scripts/check_recipes.py [--fix]
--fix：把偏差超限的 kcal 修正为 4P+9F+4C（四舍五入到 5），并回写 JSON。
"""
import json
import sys
from pathlib import Path

TOLERANCE = 0.12  # 热量与宏量估算允许 12% 偏差
PATH = Path(__file__).resolve().parent.parent / "server/src/main/resources/seed/recipes.json"

MEAL_TYPES = {0, 1, 2, 3}
CATEGORIES = {1, 2, 3, 4, 5, 6, 7}


def main() -> int:
    fix = "--fix" in sys.argv
    recipes = json.loads(PATH.read_text(encoding="utf-8"))
    problems = []

    names = [r["name"] for r in recipes]
    dupes = {n for n in names if names.count(n) > 1}
    if dupes:
        problems.append(f"重复菜名: {dupes}")

    fixed = 0
    for r in recipes:
        name = r["name"]
        if r.get("mealType") not in MEAL_TYPES:
            problems.append(f"{name}: mealType 非法 {r.get('mealType')}")
        if r.get("category") not in CATEGORIES:
            problems.append(f"{name}: category 非法 {r.get('category')}")
        if r.get("status") != 1:
            problems.append(f"{name}: status 非法 {r.get('status')}")
        p, f, c, kcal = r["proteinG"], r["fatG"], r["carbG"], r["kcal"]
        est = 4 * p + 9 * f + 4 * c
        if est > 0 and abs(est - kcal) / max(kcal, 1) > TOLERANCE:
            if fix:
                r["kcal"] = round(est / 5) * 5
                fixed += 1
                print(f"FIX  {name}: kcal {kcal} -> {r['kcal']} (4P+9F+4C={est:.0f})")
            else:
                print(f"WARN {name}: kcal={kcal} 但 4P+9F+4C={est:.0f} "
                      f"({abs(est-kcal)/max(kcal,1):.0%} 偏差)")

    counts: dict[int, int] = {}
    for r in recipes:
        counts[r["mealType"]] = counts.get(r["mealType"], 0) + 1
    labels = {0: "通用", 1: "早餐", 2: "午餐", 3: "晚餐"}
    print(f"\n共 {len(recipes)} 道："
          + "，".join(f"{labels[k]}{counts.get(k, 0)}" for k in sorted(labels)))

    if fix:
        PATH.write_text(
            json.dumps(recipes, ensure_ascii=False, indent=2) + "\n", encoding="utf-8"
        )
        print(f"已回写 {fixed} 处 kcal")
    for p in problems:
        print("ERROR", p)
    return 1 if problems else 0


if __name__ == "__main__":
    raise SystemExit(main())
