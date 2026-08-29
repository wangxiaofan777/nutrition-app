# admin — 饭搭子管理后台

Vue 3 + Vite + TS，无 UI 库。与用户端完全独立：登录用 `ADMIN_TOKEN` 换 **HttpOnly Cookie**（`admin_session`，2 小时），浏览器不落任何令牌；管理端口生产环境只绑 127.0.0.1，走 SSH 隧道访问（见 docker-compose 与 TalkBuddy 运维手册）。

## 功能

- **看板**：注册用户 / 已建档 / 今日方案 / 累计打卡 / 菜谱总数与在架数
- **菜谱管理**：搜索（关键词/餐次/状态）、分页、新增、编辑、下架（软删除，历史打卡不受影响）、恢复
- **用户列表**：分页、按昵称/openId 搜索、最新体重与目标

## 开发

```bash
cd admin
npm install
npm run dev        # http://localhost:5174，/api 代理到 localhost:8080
```

本地开发口令在 `server/config/local.yml` 的 `nutri.admin-token`（当前为 dev-admin-token）。

## 上线

1. `.env` 里设置强随机 `ADMIN_TOKEN`
2. `npm run build` → 产物为纯静态文件，按 TalkBuddy 的 admin nginx 模式部署（80/443 + `/api` 反代 server:8080，端口只绑 127.0.0.1）
