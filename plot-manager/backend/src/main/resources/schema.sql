-- Novel Assistant Schema (SQLite)
-- All tables created idempotently (IF NOT EXISTS).

CREATE TABLE IF NOT EXISTS world_view (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  type TEXT NOT NULL,
  name TEXT NOT NULL,
  description TEXT DEFAULT '',
  color TEXT DEFAULT '#3b82f6'
);

CREATE TABLE IF NOT EXISTS character (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  name TEXT NOT NULL,
  background_story TEXT DEFAULT '',
  color TEXT DEFAULT '#3b82f6'
);

-- 人物美术素材：设定稿（三视图）与情绪立绘
-- image 存 data URL 或 http(s) 地址；单独建表避免拖慢人物查询
CREATE TABLE IF NOT EXISTS character_art (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  character_id INTEGER NOT NULL,
  category TEXT NOT NULL,
  name TEXT DEFAULT '',
  caption TEXT DEFAULT '',
  image TEXT DEFAULT '',
  order_num INTEGER DEFAULT 1,
  FOREIGN KEY (character_id) REFERENCES character(id)
);

CREATE TABLE IF NOT EXISTS character_relation (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  character_id INTEGER NOT NULL,
  related_character_id INTEGER NOT NULL,
  relation_type TEXT DEFAULT '',
  description TEXT DEFAULT '',
  FOREIGN KEY (character_id) REFERENCES character(id),
  FOREIGN KEY (related_character_id) REFERENCES character(id)
);

CREATE TABLE IF NOT EXISTS work (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT NOT NULL,
  synopsis TEXT DEFAULT '',
  created_at INTEGER,
  updated_at INTEGER
);

-- work_id 允许为空：老库升级时由 WorkSchemaMigration 回填，接口层强制要求。
CREATE TABLE IF NOT EXISTS novel_part (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  work_id INTEGER,
  title TEXT NOT NULL,
  order_num INTEGER DEFAULT 1,
  -- 1 = 部下面分卷；0 = 省略卷层，大段落直接挂在部下的隐式卷里
  volume_enabled INTEGER DEFAULT 1,
  FOREIGN KEY (work_id) REFERENCES work(id)
);

CREATE TABLE IF NOT EXISTS novel_volume (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  part_id INTEGER NOT NULL,
  title TEXT NOT NULL,
  order_num INTEGER DEFAULT 1,
  opening TEXT DEFAULT '',
  ending TEXT DEFAULT '',
  FOREIGN KEY (part_id) REFERENCES novel_part(id)
);

CREATE TABLE IF NOT EXISTS novel_section (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  volume_id INTEGER NOT NULL,
  title TEXT NOT NULL,
  ending TEXT DEFAULT '',
  order_num INTEGER DEFAULT 1,
  FOREIGN KEY (volume_id) REFERENCES novel_volume(id)
);

CREATE TABLE IF NOT EXISTS novel_segment (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  section_id INTEGER NOT NULL,
  title TEXT NOT NULL,
  description TEXT DEFAULT '',
  background_story TEXT DEFAULT '',
  location_id INTEGER,
  order_num INTEGER DEFAULT 1,
  FOREIGN KEY (section_id) REFERENCES novel_section(id),
  FOREIGN KEY (location_id) REFERENCES world_view(id)
);

CREATE TABLE IF NOT EXISTS segment_world_view (
  segment_id INTEGER NOT NULL,
  world_view_id INTEGER NOT NULL,
  PRIMARY KEY (segment_id, world_view_id),
  FOREIGN KEY (segment_id) REFERENCES novel_segment(id),
  FOREIGN KEY (world_view_id) REFERENCES world_view(id)
);

CREATE TABLE IF NOT EXISTS segment_character (
  segment_id INTEGER NOT NULL,
  character_id INTEGER NOT NULL,
  PRIMARY KEY (segment_id, character_id),
  FOREIGN KEY (segment_id) REFERENCES novel_segment(id),
  FOREIGN KEY (character_id) REFERENCES character(id)
);

CREATE TABLE IF NOT EXISTS segment_relation (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  from_segment_id INTEGER NOT NULL,
  to_segment_id INTEGER NOT NULL,
  description TEXT DEFAULT '',
  arrow INTEGER DEFAULT 1,
  FOREIGN KEY (from_segment_id) REFERENCES novel_segment(id),
  FOREIGN KEY (to_segment_id) REFERENCES novel_segment(id)
);

-- 登录账号（游客不入库：没带令牌的请求按只读处理）
CREATE TABLE IF NOT EXISTS app_user (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  username TEXT NOT NULL UNIQUE,
  password_hash TEXT NOT NULL,
  created_at INTEGER
);

-- 登录令牌：一个账号可有多条，对应多设备同时在线
CREATE TABLE IF NOT EXISTS auth_token (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  user_id INTEGER NOT NULL,
  token TEXT NOT NULL UNIQUE,
  created_at INTEGER,
  last_used_at INTEGER
);

-- 片段建议（投稿）：游客可提交，开发者登录后处理
CREATE TABLE IF NOT EXISTS segment_suggestion (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  segment_id INTEGER NOT NULL,
  content TEXT NOT NULL,
  author TEXT DEFAULT '游客',
  created_at INTEGER,
  resolved INTEGER DEFAULT 0,
  status INTEGER DEFAULT 0
);

-- 片段最近修改时间（用于「长时间无操作后自动备份」）
-- 注：novel_segment.updated_at 由 WorkSchemaMigration 为老库补列
CREATE TABLE IF NOT EXISTS segment_backup (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  segment_id INTEGER NOT NULL,
  title TEXT,
  description TEXT,
  background_story TEXT,
  location_id INTEGER,
  order_num INTEGER,
  created_at INTEGER,
  reason TEXT DEFAULT 'idle'
);

-- 片段关联图片（设定图/参考图/截图），名称可自定义
CREATE TABLE IF NOT EXISTS segment_image (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  segment_id INTEGER NOT NULL,
  name TEXT DEFAULT '',
  image TEXT DEFAULT '',
  order_num INTEGER DEFAULT 1,
  created_at INTEGER
);
