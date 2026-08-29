# admin（规划中，v1.1）

管理后台暂未创建。上线菜谱库扩充/运营时，直接复用 TalkBuddy（english-learning-app）的 admin 模式：

- Vue 3 + Vite + TS，无 UI 库，fetch 封装（`credentials: same-origin`）
- 登录用 ADMIN_TOKEN 换 HttpOnly Cookie（2 小时），管理端口只绑 127.0.0.1 走 SSH 隧道
- v1.1 需要的页面：菜谱 CRUD（含营养素编辑与校准）、用户列表、打卡/报告数据查看
