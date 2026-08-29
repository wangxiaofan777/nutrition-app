#!/usr/bin/env python3
"""端到端 API 冒烟测试（无第三方依赖）。
用法：先启动 server（H2 或 compose），然后 python3 scripts/smoke.py
可配 SMOKE_BASE，默认 http://localhost:8080
"""
import json
import os
import time
import urllib.error
import urllib.request
from urllib.parse import quote

BASE = os.environ.get("SMOKE_BASE", "http://localhost:8080")
ADMIN_TOKEN = os.environ.get("ADMIN_TOKEN", "dev-admin-token")
passed, failed = [], []
_last_headers = None  # 最近一次响应的头（取 Set-Cookie 用）


def call(method, path, body=None, token=None, cookie=None, expect=200):
    global _last_headers
    req = urllib.request.Request(BASE + path, method=method)
    req.add_header("Content-Type", "application/json")
    if token:
        req.add_header("Authorization", "Bearer " + token)
    if cookie:
        req.add_header("Cookie", cookie)
    data = json.dumps(body).encode() if body is not None else None
    try:
        with urllib.request.urlopen(req, data=data, timeout=15) as resp:
            status, payload = resp.status, json.loads(resp.read())
            _last_headers = resp.headers
    except urllib.error.HTTPError as e:
        status, payload = e.code, json.loads(e.read() or b"{}")
        _last_headers = e.headers
    if expect == 200:
        ok = status == 200 and payload.get("code") == 0
    else:
        # 错误场景：HTTP 状态与业务码都应为错误值
        ok = status == expect and payload.get("code") == expect
    return ok, payload


def step(name, ok, detail=""):
    (passed if ok else failed).append(name)
    print(("PASS " if ok else "FAIL ") + name + ("  " + str(detail) if not ok and detail else ""))


def main():
    # 0. health
    ok, p = call("GET", "/api/v1/health")
    step("health", ok, p)

    # 1. login (dev fallback)
    code = "smoke_" + str(int(time.time()))
    ok, p = call("POST", "/api/v1/auth/wechat", {"code": code})
    step("wechat login", ok and p["data"]["token"], p)
    token = p["data"]["token"]

    # 2. 未建档时生成方案应被拒
    ok, p = call("GET", "/api/v1/plan/today", token=token, expect=400)
    step("plan rejected without profile", ok, p)

    # 3. 建档（男性 1990/175/75 中度活动 减脂）
    ok, p = call("PUT", "/api/v1/profile", {
        "gender": 1, "birthYear": 1990, "heightCm": 175, "weightKg": 75,
        "activityLevel": 3, "goal": 1}, token=token)
    targets = p.get("data", {})
    step("save profile", ok and targets.get("targetKcal", 0) > 0, p.get("message") or targets)
    print(f"     BMR={targets.get('bmr')} TDEE={targets.get('tdee')} 目标={targets.get('targetKcal')} kcal")

    # 4. 未成年人被拒
    ok, p = call("PUT", "/api/v1/profile", {
        "gender": 1, "birthYear": 2012, "heightCm": 160, "weightKg": 50,
        "activityLevel": 2, "goal": 1}, token=token, expect=400)
    step("underage rejected", ok, p)

    # 5. 今日三餐
    ok, p = call("GET", "/api/v1/plan/today", token=token)
    plan = p.get("data") or {}
    meals = plan.get("meals") or []
    step("today plan 3 meals", ok and len(meals) == 3
         and all(m.get("chosen") and len(m.get("options") or []) == 3 for m in meals), p)
    breakfast = next((m for m in meals if m["mealType"] == 1), None)
    if not breakfast:
        step("breakfast present", False, p)
        return
    print(f"     目标 {plan.get('targetKcal')} kcal；早餐主推：{breakfast['chosen']['name']}")

    # 6. 换一换到备选2
    alt = breakfast["options"][2]
    ok, p = call("POST", "/api/v1/plan/swap",
                 {"planMealId": breakfast["id"], "recipeId": alt["recipeId"]}, token=token)
    step("swap to alternative", ok and p.get("data", {}).get("chosen", {}).get("recipeId") == alt["recipeId"], p)

    # 7. 打卡早餐（推荐打卡）
    ok, p = call("POST", "/api/v1/logs/meal",
                 {"mealType": 1, "recipeId": alt["recipeId"], "portionPermille": 1000}, token=token)
    step("checkin breakfast", ok and p.get("data", {}).get("source") == 1, p)

    # 8. 自选记录一份加餐
    ok, p = call("GET", "/api/v1/recipes?keyword=" + quote("苹果"), token=token)
    step("search recipes", ok and len(p.get("data") or []) >= 1, p)
    apple = (p.get("data") or [None])[0]
    if apple:
        ok, p = call("POST", "/api/v1/logs/meal",
                     {"mealType": 1, "recipeId": apple["id"], "portionPermille": 500}, token=token)
        step("custom log half portion", ok and p.get("data", {}).get("portion") == 0.5, p)

    # 9. 记体重
    ok, p = call("POST", "/api/v1/weight", {"weightKg": 74.2}, token=token)
    step("save weight", ok, p)
    ok, p = call("POST", "/api/v1/weight", {"weightKg": 74.0}, token=token)  # 同天 upsert
    step("weight upsert same day", ok and p.get("data", {}).get("weightKg") == 74.0, p)

    # 10. 周报
    ok, p = call("GET", "/api/v1/report/week", token=token)
    rep = p.get("data") or {}
    step("weekly report", ok and rep.get("period") == "week"
         and rep.get("checkinCount", 0) >= 1 and len(rep.get("categories") or []) == 6, p)
    print(f"     日均 {rep.get('avgKcalIn')} kcal，打卡 {rep.get('checkinCount')} 餐，"
          f"宏量 P{rep.get('proteinShare')}/F{rep.get('fatShare')}/C{rep.get('carbShare')}")

    # 11. 月报/年报（同一聚合，窗口与参照频次参数化）
    for period in ("month", "year"):
        ok, p = call("GET", f"/api/v1/report/{period}", token=token)
        rep2 = p.get("data") or {}
        cats = rep2.get("categories") or []
        step(f"{period} report", ok and rep2.get("period") == period
             and len(cats) == 6 and all(c["reference"] > 0 for c in cats), p)

    # 12. 非法周期
    ok, p = call("GET", "/api/v1/report/decade", token=token, expect=400)
    step("invalid period rejected", ok, p)

    # 13. 体重联动：记体重后 force 重算，目标应低于建档时（75kg → 74kg）
    ok, p = call("GET", "/api/v1/plan/today?force=true", token=token)
    new_target = (p.get("data") or {}).get("targetKcal", 0)
    step("weight drives plan target", ok and 0 < new_target < targets["targetKcal"], p)
    print(f"     目标 {targets.get('targetKcal')} → {new_target} kcal（体重 75→74）")

    # 14. 未登录 401
    ok, p = call("GET", "/api/v1/profile", expect=401)
    step("401 without token", ok, p)

    # 15. 管理后台：未登录/错口令/正确登录（Cookie 会话）
    ok, p = call("GET", "/api/v1/admin/stats", expect=401)
    step("admin stats 401 without session", ok, p)
    ok, p = call("POST", "/api/v1/admin/auth/login", {"password": "wrong"}, expect=401)
    step("admin login wrong password", ok, p)
    ok, p = call("POST", "/api/v1/admin/auth/login", {"password": ADMIN_TOKEN})
    set_cookie = (_last_headers.get("Set-Cookie") if _last_headers else "") or ""
    admin_cookie = set_cookie.split(";")[0] if set_cookie else ""
    step("admin login sets cookie", ok and "admin_session=" in admin_cookie, p or set_cookie)

    # 16. 看板 + 用户列表
    ok, p = call("GET", "/api/v1/admin/stats", cookie=admin_cookie)
    stats = p.get("data") or {}
    step("admin stats", ok and int(stats.get("userCount") or 0) >= 1, p)
    step("seed recipes >= 80", int(stats.get("activeRecipeCount") or 0) >= 80,
         f"active={stats.get('activeRecipeCount')}")
    ok, p = call("GET", "/api/v1/admin/users?page=1", cookie=admin_cookie)
    step("admin users page", ok and len((p.get("data") or {}).get("rows") or []) >= 1, p)

    # 17. 菜谱管理：新增 → 用户端可见 → 编辑 → 下架 → 用户端不可见
    admin_recipe = {"name": "冒烟测试菜", "mealType": 0, "kcal": 300, "proteinG": 10,
                    "fatG": 10, "carbG": 40, "category": 7, "cookMinutes": 10,
                    "tags": "冒烟", "status": 1}
    ok, p = call("POST", "/api/v1/admin/recipes", admin_recipe, cookie=admin_cookie)
    recipe_id = (p.get("data") or {}).get("id")
    step("admin create recipe", ok and recipe_id, p)
    ok, p = call("GET", "/api/v1/recipes?keyword=" + quote("冒烟测试菜"), token=token)
    step("user sees new recipe", ok and len(p.get("data") or []) == 1, p)
    admin_recipe["kcal"] = 350
    ok, p = call("PUT", f"/api/v1/admin/recipes/{recipe_id}", admin_recipe, cookie=admin_cookie)
    step("admin update recipe", ok and p.get("data", {}).get("kcal") == 350, p)
    ok, p = call("DELETE", f"/api/v1/admin/recipes/{recipe_id}", cookie=admin_cookie)
    step("admin offline recipe", ok, p)
    ok, p = call("GET", "/api/v1/recipes?keyword=" + quote("冒烟测试菜"), token=token)
    step("user no longer sees offline recipe", ok and len(p.get("data") or []) == 0, p)

    # 18. 注销账号：删除全部数据，原 token 数据为空，同 code 重登为新账号
    ok, p = call("DELETE", "/api/v1/account", token=token)
    step("delete account", ok, p)
    ok, p = call("GET", "/api/v1/plan/today", token=token, expect=400)
    step("plan rejected after deletion", ok, p)
    ok, p = call("POST", "/api/v1/auth/wechat", {"code": code})
    step("re-login starts fresh", ok and p.get("data", {}).get("needQuiz") is True, p)

    print(f"\n== {len(passed)} passed, {len(failed)} failed ==")
    raise SystemExit(1 if failed else 0)


if __name__ == "__main__":
    main()
