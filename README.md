# 饭搭子 MealBuddy

根据身体指标推荐三餐，一键打卡记录饮食与体重，生成周期饮食报告的微信小程序（同一套代码可出 H5）。与 `english-learning-app`（TalkBuddy）互相独立，工程约定一致以复用部署与运维经验。

- 产品定义与 MVP 范围：[docs/PRD.md](docs/PRD.md)
- 推荐引擎设计（BMR/TDEE/宏量/选菜评分/报告口径）：[docs/algorithm.md](docs/algorithm.md)
- 合规红线（类目话术 / 敏感信息 / 免责）：[docs/compliance.md](docs/compliance.md)

## 目录结构

```
app/       uni-app 前端（Vue3 + Vite + TS）→ 微信小程序 + H5
server/    Spring Boot 3.5 + MyBatis-Plus + PostgreSQL（H2 用于零 Docker 本地开发）
admin/     管理后台（看板 / 菜谱 CRUD / 用户列表，ADMIN_TOKEN + HttpOnly Cookie）
docs/      PRD / 算法 / 合规
scripts/   gen_icons.py 生成 tabBar 占位图标；smoke.py 端到端冒烟；check_recipes.py 菜谱种子校验
```

## 快速开始（本地开发）

### 方式一：零 Docker（H2 内存库）

```bash
cd server
mvn spring-boot:run -Dspring-boot.run.profiles=h2
```

### 方式二：Docker Compose（PostgreSQL）

```bash
cp .env.example .env          # 填 POSTGRES_* 与 JWT_SECRET（openssl rand -hex 32）
docker compose up -d --build
```

服务在 `http://127.0.0.1:8080`，健康检查 `GET /api/v1/health`。首次启动自动建表（schema.sql）并按菜名增量播种 82 道种子菜谱。

服务起来后可跑端到端冒烟（登录→建档→三餐→打卡→换一换→体重→周/月/年报，共 18 项）：

```bash
python3 scripts/smoke.py
```

### 前端

```bash
cd app
npm install
npm run dev:h5        # H5，vite 代理 /api → localhost:8080
npm run dev:mp-weixin # 微信小程序，用微信开发者工具导入 dist/dev/mp-weixin
```

本地登录无需真实 appid：`server/config/local.yml`（gitignored，模板 `local.yml.example`）里 `wx-dev-fallback: true` 时，任意 code 都能换到稳定的开发账号。

### 管理后台

```bash
cd admin
npm install
npm run dev   # http://localhost:5174，/api 代理到 localhost:8080
```

本地口令见 `server/config/local.yml` 的 `nutri.admin-token`（dev-admin-token）；上线时在 `.env` 设置强随机 `ADMIN_TOKEN`，生产端口只绑 127.0.0.1 走 SSH 隧道。

## 微信小程序上线前

1. `app/src/manifest.json` 填入小程序 appid；`app/.env.production` 填 HTTPS 后端域名
2. 微信后台配置 request 合法域名 + 《用户隐私保护指引》
3. 按 [docs/compliance.md](docs/compliance.md) 逐条过类目与文案红线
4. 菜谱库扩充与营养值校准（内容运营，见 docs/algorithm.md §3）

## CI

`.github/workflows/ci.yml`：后端 `mvn test`（含推荐引擎公式单测）+ 前端 `npm run type-check`。

## 运维

备份/恢复/发版直接复用 TalkBuddy 的运维手册流程（Postgres 备份、compose 滚动更新、日志在 `nutrition-logs` 卷）。
