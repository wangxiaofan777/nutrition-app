-- 饭搭子 MealBuddy 数据库结构（PostgreSQL / H2-PG-mode 兼容，幂等可重复执行）
-- 语义详见 docs/PRD.md 与 docs/algorithm.md

CREATE TABLE IF NOT EXISTS t_user (
  id          BIGINT PRIMARY KEY,
  open_id     VARCHAR(64) NOT NULL UNIQUE,
  nickname    VARCHAR(64)  DEFAULT '',
  avatar_url  VARCHAR(512) DEFAULT '',
  created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 身体指标快照：每次 PUT 生成新行，保留修改历史；最新一行生效
CREATE TABLE IF NOT EXISTS t_user_profile (
  id             BIGINT PRIMARY KEY,
  user_id        BIGINT NOT NULL,
  gender         SMALLINT NOT NULL,           -- 1男 2女
  birth_year     SMALLINT NOT NULL,
  height_cm      NUMERIC(5,1) NOT NULL,
  weight_kg      NUMERIC(5,1) NOT NULL,
  activity_level SMALLINT NOT NULL,           -- 1久坐 2轻度 3中度 4高强度
  goal           SMALLINT NOT NULL,           -- 1减脂 2增肌 3维持
  created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_profile_user ON t_user_profile (user_id, created_at DESC);

-- 菜谱库：营养值为每份估算值；category=膳食宝塔大类 1谷薯 2蔬菜 3水果 4肉蛋 5水产 6奶豆 7混合
CREATE TABLE IF NOT EXISTS t_recipe (
  id           BIGINT PRIMARY KEY,
  name         VARCHAR(128) NOT NULL,
  meal_type    SMALLINT NOT NULL DEFAULT 0,   -- 0通用 1早 2午 3晚
  kcal         NUMERIC(6,1) NOT NULL,
  protein_g    NUMERIC(6,1) NOT NULL DEFAULT 0,
  fat_g        NUMERIC(6,1) NOT NULL DEFAULT 0,
  carb_g       NUMERIC(6,1) NOT NULL DEFAULT 0,
  category     SMALLINT NOT NULL DEFAULT 7,
  cook_minutes SMALLINT NOT NULL DEFAULT 15,
  tags         VARCHAR(256) DEFAULT '',
  status       SMALLINT NOT NULL DEFAULT 1
);

-- 每日方案（一人一天一行，UNIQUE 防重复生成）
CREATE TABLE IF NOT EXISTS t_daily_plan (
  id          BIGINT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  plan_date   DATE NOT NULL,
  target_kcal NUMERIC(7,1) NOT NULL,
  bmr         NUMERIC(7,1) NOT NULL,
  tdee        NUMERIC(7,1) NOT NULL,
  protein_g   NUMERIC(6,1) NOT NULL DEFAULT 0,
  fat_g       NUMERIC(6,1) NOT NULL DEFAULT 0,
  carb_g      NUMERIC(6,1) NOT NULL DEFAULT 0,
  status      SMALLINT NOT NULL DEFAULT 1,
  created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uk_plan_user_date UNIQUE (user_id, plan_date)
);

-- 每餐方案：options_json 存 1 主推 + 2 备选（换一换在此之间切换）
CREATE TABLE IF NOT EXISTS t_plan_meal (
  id               BIGINT PRIMARY KEY,
  plan_id          BIGINT NOT NULL,
  meal_type        SMALLINT NOT NULL,          -- 1早 2午 3晚
  target_kcal      NUMERIC(6,1) NOT NULL,
  chosen_recipe_id BIGINT,
  options_json     TEXT NOT NULL DEFAULT '[]',
  CONSTRAINT uk_meal_plan_type UNIQUE (plan_id, meal_type)
);

-- 饮食打卡/记录（同一餐可多条，如加餐菜）
CREATE TABLE IF NOT EXISTS t_meal_log (
  id          BIGINT PRIMARY KEY,
  user_id     BIGINT NOT NULL,
  log_date    DATE NOT NULL,
  meal_type   SMALLINT NOT NULL,
  recipe_id   BIGINT,
  recipe_name VARCHAR(128) DEFAULT '',
  source      SMALLINT NOT NULL DEFAULT 1,     -- 1推荐打卡 2自选菜谱
  portion     NUMERIC(3,1) NOT NULL DEFAULT 1.0,
  kcal        NUMERIC(6,1) NOT NULL DEFAULT 0,
  protein_g   NUMERIC(6,1) NOT NULL DEFAULT 0,
  fat_g       NUMERIC(6,1) NOT NULL DEFAULT 0,
  carb_g      NUMERIC(6,1) NOT NULL DEFAULT 0,
  category    SMALLINT NOT NULL DEFAULT 7,
  created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
CREATE INDEX IF NOT EXISTS idx_meal_log_user_date ON t_meal_log (user_id, log_date);

-- 体重记录：一人一天一条
CREATE TABLE IF NOT EXISTS t_weight_log (
  id            BIGINT PRIMARY KEY,
  user_id       BIGINT NOT NULL,
  measured_date DATE NOT NULL,
  weight_kg     NUMERIC(5,1) NOT NULL,
  created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  CONSTRAINT uk_weight_user_date UNIQUE (user_id, measured_date)
);
