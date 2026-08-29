# 饭搭子 MealBuddy — PRD v0.1

> 根据身体指标推荐三餐，一键打卡记录饮食与体重，沉淀周/月/年饮食报告的微信小程序。
> 同一套 uni-app 代码可同时构建微信小程序与 H5。与 english-learning-app（TalkBuddy）为互相独立的项目，工程约定保持一致以便复用运维经验。

## 1. 一句话定位

不会算热量的人，打开就知道今天三餐吃什么；吃没吃、吃多少、体重变化，都替你记着，并按周/月/年告诉你吃得怎么样。

## 2. 目标用户与核心场景

- 想减脂 / 增肌 / 吃得更健康，但没有精力计算热量和营养配比的人。
- 核心场景：
  - 早上打开小程序 → 看到今天三餐推荐（1 主推 + 2 备选）；
  - 每吃完一餐 → 一键打卡（3 秒完成），不想吃推荐就用「换一换」或从菜谱库自选；
  - 每周称一次体重记进去；
  - 周末打开周报：热量达标率、宏量配比、体重趋势、哪类食物吃少了。

## 3. 产品闭环

```
身体指标问卷 → 每日三餐推荐 → 打卡/换一换/自选记录 → 体重记录
     ↑                                              ↓
     └────── 指标调整（体重变了重新建档）←── 周/月/年报告 ──┘
```

留存核心是「记录 + 报告」，差异化在「长周期跟踪一个人的生活」。

## 4. MVP 范围（v0.1，即当前仓库）

**做：**

- 微信登录（后端带 dev fallback，H5/本地可直接体验）
- 问卷建档：性别、出生年、身高、体重、活动量、目标（减脂/增肌/维持），仅支持成年人
- 每日三餐推荐：规则引擎（详见 [algorithm.md](./algorithm.md)），生成 1 主推 + 2 备选
- 一键打卡；从菜谱库搜索自选记录；分量系数（0.5 / 1 / 1.5 / 2）
- 每餐「换一换」：在备选间切换，并计入近期吃过的菜降低重复
- 体重记录（按天去重，可补记），记体重后推荐目标自动联动（优先取最近体重记录计算 BMR/TDEE）
- 报告：周 / 月 / 年切换（月/年为自然周期至今，含与上一等长窗口的日均环比），内容含日均热量 vs 目标、宏量配比、打卡率、体重变化、膳食宝塔类别频次短板；支持生成分享海报（canvas 绘制，可预览/保存相册）
- 推荐菜单按（用户+日期+餐次）确定性抖动：同一天结果稳定、不同天不重样
- 独立管理后台（admin/）：看板 + 菜谱 CRUD（下架为软删除）+ 用户列表；ADMIN_TOKEN 换 HttpOnly Cookie 会话
- 账号注销：物理删除该用户全部数据（合规要求）
- 接口与数据表见 server/src/main/resources/schema.sql

**明确不做（出圈声明）：**

- ❌ 拍照识别食物（v2+，成本高、准确率难保证）
- ❌ 体脂秤/手环等硬件接入（v2+）
- ❌ 社交 / 社区 / 排行榜
- ❌ 任何疾病相关食谱或健康诊断（合规红线，见 [compliance.md](./compliance.md)）
- ❌ 付费 / 会员

## 5. 页面清单

| 页面 | 路径 | 说明 |
|---|---|---|
| 登录 | pages/login/login | 微信一键登录；dev fallback |
| 问卷 | pages/quiz/quiz | 身体指标建档/修改，单独的采集授权提示 |
| 今日 | pages/index/index | 三餐推荐卡片 + 换一换 + 一键打卡 + 今日热量进度 |
| 记录 | pages/log/log | 按天查看/补充饮食记录（搜索菜谱 + 分量） |
| 体重 | pages/weight/weight | 记体重 + 历史列表 |
| 报告 | pages/report/report | 周 / 月 / 年报告切换 |
| 我的 | pages/mine/mine | 指标概览与 BMR/TDEE/目标热量、改指标、记录体重、注销 |

tabBar：今日 / 记录 / 报告 / 我的。

## 6. 后端接口（/api/v1，统一 ApiResponse 包装，code=0 成功）

| 方法 | 路径 | 说明 |
|---|---|---|
| POST | /auth/wechat | code 换 openid，发 30 天 JWT；返回 needQuiz |
| GET / PUT | /profile | 最新身体指标快照（PUT 生成新快照保留历史） |
| GET | /profile/targets | 由最新指标计算 BMR/TDEE/目标热量/宏量 |
| GET | /plan/today?force= | 今日三餐方案（force 重新生成） |
| POST | /plan/swap | 换一换（切换到指定备选） |
| GET | /recipes?keyword=&mealType= | 菜谱搜索（自选记录用） |
| POST | /logs/meal | 打卡/补记（date 可选，默认今天） |
| GET | /logs/day?date= | 某天的记录列表 |
| POST | /weight | 记体重（按天 upsert） |
| GET | /weight/list | 体重历史（最近 90 条） |
| GET | /report/{period} | 周期报告（period = week / month / year） |
| DELETE | /account | 注销账号（物理删除全部个人数据） |
| GET | /health | 健康检查（compose healthcheck 用） |

管理后台接口（独立 Cookie 会话，`/api/v1/admin/**`）：auth/login、auth/logout、auth/me、recipes 列表/新增/编辑/下架、stats、users。

## 7. 里程碑

- **M0（当前仓库）**：可运行骨架——规则引擎 + 上述接口 + 7 个页面 + docker-compose（postgres + server）。
- **M1**：菜谱库扩充到 300+（成分表校准，admin 与 `scripts/check_recipes.py` 校验脚本已就绪）。
- **M2**：拍照识别、体脂秤接入、AI 周报文案、会员。
