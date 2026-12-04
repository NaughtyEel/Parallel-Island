# Novel Assistant - API 契约与表结构

## 基址

- 后端：`http://localhost:8080`
- 前端开发代理：`/api` → `http://localhost:8080/api`（见 `frontend/vite.config.js`）
- 统一响应：`{ "code": 200, "message": "ok", "data": ... }`
- 出错时 HTTP 状态码与 `code` 一致：400 参数问题、404 不存在、500 其他

## 叙事层级

```
作品 work
└── 部 novel_part
    └── 卷 novel_volume          ← 可省略（volumeEnabled=false）
        └── 大段落 novel_section
            └── 片段 novel_segment
```

片段可关联世界观条目（多对多）、人物（多对多），片段之间可建立剧情联系。

---

## 1. 作品 Work

```json
{
  "id": 1,
  "title": "诡秘之主",
  "synopsis": "克苏鲁风格的蒸汽朋克世界，主角穿越后加入值夜者……",
  "createdAt": 1796347704081,
  "updatedAt": 1796347715548
}
```

- `createdAt` / `updatedAt` 都是 epoch 毫秒。
- **`updatedAt` 是聚合值**：该作品下任何内容（作品本身、部、卷、大段落、片段、片段联系、
  世界观/人物关联）发生增删改，都会被刷成当前时间，用于界面上的“最后更新”。

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/work` | 作品列表，按 `updatedAt` 倒序 |
| GET | `/api/work/{id}` | 作品详情 |
| POST | `/api/work` | 新增 body: `{title, synopsis}`；title 为空时取名 `新作品` |
| PUT | `/api/work/{id}` | 修改 body: `{title, synopsis}`，同时刷新 `updatedAt` |
| DELETE | `/api/work/{id}` | 删除作品，**级联**清掉其下所有部/卷/大段落/片段及片段联系 |

---

## 2. 世界观 World View

```json
{ "id": 1, "type": "GEOGRAPHY", "name": "迷雾森林", "description": "...", "color": "#1e3a5f" }
```

- `type`：`TIMELINE` 时间线 / `GEOGRAPHY` 地理信息 / `HUMANITY` 人文 / `ASTRONOMY` 天文与环境
- 只有 `GEOGRAPHY` 会出现在片段的“地点”下拉里，并决定时序图地点框的颜色

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/world-view?type=GEOGRAPHY` | 按类型列表（`type` 可省略 = 全部） |
| GET | `/api/world-view/{id}` | 详情 |
| POST | `/api/world-view` | 新增 |
| PUT | `/api/world-view/{id}` | 修改 |
| DELETE | `/api/world-view/{id}` | 删除 |

---

## 3. 人物 Character

```json
{ "id": 1, "name": "克莱恩", "backgroundStory": "...", "color": "#e74c3c" }
```

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/character` | 列表 |
| GET | `/api/character/{id}` | 详情 |
| POST | `/api/character` | 新增 `{name, backgroundStory, color}` |
| PUT | `/api/character/{id}` | 修改 |
| DELETE | `/api/character/{id}` | 删除 |

### 人物关系

```json
{ "id": 1, "characterId": 1, "relatedCharacterId": 2, "relationType": "同伴", "description": "..." }
```

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/character/{id}/relations` | 该人物所有关系（双向） |
| POST | `/api/character/relation` | 新增关系 |
| PUT | `/api/character/relation/{id}` | 修改 |
| DELETE | `/api/character/relation/{id}` | 删除 |

---

## 4. 部 / 卷 / 大段落

### 部 Part（必须归属一个作品）

```json
{ "id": 1, "workId": 1, "title": "第一部", "orderNum": 1, "volumeEnabled": true }
```

- `volumeEnabled=true`（默认）：部下面分卷，界面显示卷选择器和卷页签
- `volumeEnabled=false`：**省略卷层**，界面隐藏所有卷相关控件，大段落直接挂在部下。
  此时后端自动维护一个标题为 `（不分卷）` 的隐式卷，数据模型不变。
- 关闭分卷前若该部已有多个卷，接口返回 400，需先删到只剩一个，避免数据"看不见"。

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/novel/part?workId=1` | 该作品的部（省略 `workId` 返回全部） |
| POST | `/api/novel/part` | 新增，**`workId` 必填**，`volumeEnabled` 默认 true |
| PUT | `/api/novel/part/{id}` | 修改；把 `volumeEnabled` 改成 false 即关闭分卷 |
| DELETE | `/api/novel/part/{id}` | 删除 |

### 卷 Volume

```json
{ "id": 1, "partId": 1, "title": "第一卷", "orderNum": 1, "opening": "", "ending": "" }
```

| Method | Path |
|--------|------|
| GET | `/api/novel/volume?partId=1` |
| POST | `/api/novel/volume`（`partId` 必填） |
| PUT | `/api/novel/volume/{id}` |
| DELETE | `/api/novel/volume/{id}` |

### 大段落 Section

```json
{ "id": 1, "volumeId": 1, "title": "序章", "ending": "本段落的结尾总结", "orderNum": 1 }
```

| Method | Path |
|--------|------|
| GET | `/api/novel/section?volumeId=1` |
| POST | `/api/novel/section`（`volumeId` 必填） |
| PUT | `/api/novel/section/{id}` |
| DELETE | `/api/novel/section/{id}` |

---

## 5. 片段 Segment（必须归属一个大段落）

```json
{
  "id": 1, "sectionId": 1, "title": "序幕·林中醒来",
  "description": "...", "backgroundStory": "...",
  "locationId": 1, "orderNum": 1
}
```

| Method | Path | 说明 |
|--------|------|------|
| GET | `/api/novel/segment?sectionId=1` | 该大段落下的片段 |
| GET | `/api/novel/segment/{id}` | 详情，含 `worldViews` / `characters` 及 `locationName`、`locationColor` |
| POST | `/api/novel/segment` | 新增，**`sectionId` 必填** |
| PUT | `/api/novel/segment/{id}` | 修改（`locationId: null` 表示清空地点） |
| DELETE | `/api/novel/segment/{id}` | 删除，同时清理片段联系与关联行 |

### 片段关联

| Method | Path | body |
|--------|------|------|
| GET | `/api/segment/{id}/world-views` | — |
| POST | `/api/segment/{id}/world-view` | `{"worldViewId": 5}` |
| DELETE | `/api/segment/{id}/world-view/{worldViewId}` | — |
| GET | `/api/segment/{id}/characters` | — |
| POST | `/api/segment/{id}/character` | `{"characterId": 2}` |
| DELETE | `/api/segment/{id}/character/{characterId}` | — |

### 片段间剧情联系

```json
{ "id": 1, "fromSegmentId": 1, "toSegmentId": 2, "description": "剧情联系说明" }
```

| Method | Path |
|--------|------|
| GET | `/api/segment/relation?partId=1` |
| POST | `/api/segment/relation` |
| PUT | `/api/segment/relation/{id}` |
| DELETE | `/api/segment/relation/{id}` |

---

## 6. 时序图聚合

`GET /api/novel/part/{id}/timeline`

一次返回一部的完整树，前端只靠它渲染：

```json
{
  "part": { "id": 1, "workId": 1, "title": "第一部", "orderNum": 1 },
  "volumes": [
    {
      "id": 1, "title": "第一卷", "orderNum": 1, "opening": "", "ending": "",
      "sections": [
        {
          "id": 1, "title": "序章", "ending": "", "orderNum": 1,
          "segments": [
            { "id": 1, "title": "序幕·林中醒来", "orderNum": 1,
              "locationId": 1, "locationName": "迷雾森林", "locationColor": "#1e3a5f" }
          ]
        }
      ]
    }
  ],
  "segmentRelations": [
    { "id": 1, "fromSegmentId": 1, "toSegmentId": 2, "description": "..." }
  ]
}
```

---

## 7. 表结构（SQLite）

```sql
CREATE TABLE IF NOT EXISTS work (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  title TEXT NOT NULL,
  synopsis TEXT DEFAULT '',
  created_at INTEGER,
  updated_at INTEGER
);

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

CREATE TABLE IF NOT EXISTS character_relation (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  character_id INTEGER NOT NULL,
  related_character_id INTEGER NOT NULL,
  relation_type TEXT DEFAULT '',
  description TEXT DEFAULT ''
);

CREATE TABLE IF NOT EXISTS novel_part (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  work_id INTEGER,               -- 老库由 WorkSchemaMigration 回填
  title TEXT NOT NULL,
  order_num INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS novel_volume (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  part_id INTEGER NOT NULL,
  title TEXT NOT NULL,
  order_num INTEGER DEFAULT 1,
  opening TEXT DEFAULT '',
  ending TEXT DEFAULT ''
);

CREATE TABLE IF NOT EXISTS novel_section (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  volume_id INTEGER NOT NULL,
  title TEXT NOT NULL,
  ending TEXT DEFAULT '',
  order_num INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS novel_segment (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  section_id INTEGER NOT NULL,
  title TEXT NOT NULL,
  description TEXT DEFAULT '',
  background_story TEXT DEFAULT '',
  location_id INTEGER,
  order_num INTEGER DEFAULT 1
);

CREATE TABLE IF NOT EXISTS segment_world_view (
  segment_id INTEGER NOT NULL,
  world_view_id INTEGER NOT NULL,
  PRIMARY KEY (segment_id, world_view_id)
);

CREATE TABLE IF NOT EXISTS segment_character (
  segment_id INTEGER NOT NULL,
  character_id INTEGER NOT NULL,
  PRIMARY KEY (segment_id, character_id)
);

CREATE TABLE IF NOT EXISTS segment_relation (
  id INTEGER PRIMARY KEY AUTOINCREMENT,
  from_segment_id INTEGER NOT NULL,
  to_segment_id INTEGER NOT NULL,
  description TEXT DEFAULT ''
);
```

> 注意：`schema.sql` 只负责建新表；给已存在的 `novel_part` 补 `work_id` 列由
> `WorkSchemaMigration` 在启动时用 `PRAGMA table_info` 判断后 `ALTER TABLE` 完成。
