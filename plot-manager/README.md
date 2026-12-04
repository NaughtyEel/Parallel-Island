# 剧情管理器 (Plot Manager)

> 本目录是 [Parallel-Island](https://github.com/NaughtyEel/Parallel-Island) 仓库内的独立子项目：
> 一个本地运行的网文/剧情大纲管理工具，与本仓库的 Godot 游戏本体互不依赖，
> 只共享 `data/`、`docs/` 里的世界观与设定素材（可手工对照录入）。

一款本地运行的剧情编写辅助工具，采用 **Java (Spring Boot) + Vue 3 + SQLite** 技术栈，浏览器访问无需登录。

## 叙事层级

```
作品 work → 部 novel_part → 卷 novel_volume → 大段落 novel_section → 片段 novel_segment
```

- 作品可改名、写大致简介，界面常显「最后更新时间」（该作品下任何改动都会刷新）
- 大段落 = 一段大剧情，是时序图里的一列
- 片段 = 最小剧情单元，之后可按字数归纳成章节

## 功能概览

### 三栏布局
- **左侧边栏**：三大模块菜单（背景-世界观 / 人物构建 / 小说结构管理）
- **中间核心区**：列表、时序图、关联图谱等主内容展示
- **右侧详情面板**：选中条目的详细编写与说明

### 1. 背景-世界观
四大分类管理，每条包含名称、详细描述、颜色标识：
- 时间线管理
- 地理信息管理（颜色用于时序图地点框背景）
- 人文管理
- 天文与环境管理

### 2. 人物构建
- 人物列表增删改（名称、背景故事、颜色标识）
- **人物关联图谱**：以当前人物为中心的 SVG 流程图，可从列表拖拽其他人物到图谱中设定关系（关系类型+描述），节点可拖动，关系可删除

### 3. 作品与小说结构管理
- **作品 → 部 → 卷 → 大段落 → 片段** 五级结构（对标网文：作品如《诡秘之主》，部下分卷，卷内按大剧情分大段落，大段落再拆片段）
- **卷可以省略**：部管理里关掉「分卷」后，该部隐藏卷层，变成「部 → 大段落 → 片段」（适合单线 RPG、短篇 galgame）
- **作品层**：可改名、写大致简介，简介下方常显「最后更新时间」——该作品下任何内容被改动都会刷新
- **Mermaid 时序图**：以「大段落」为一列，片段按顺序排列呈现一部剧情的时序
- 片段添加、删除、修改
- 片段间连接线 + 三角形图标，点击可编辑剧情联系说明
- 点击片段节点，右侧展示详情面板
- **地点自动框选**：同一卷中连续相同地点的片段自动用该地点颜色的半透明框包裹并标注地点名；非连续的同地点不合并（AABA → 前2个A框一起，后面A单独框）

### 右侧片段详情面板
- 具体描述、背景故事（即改即存）
- 地点选择（关联地理信息）
- **世界观关联**：从弹出列表拖拽添加，已关联条目一行一条，名称过长时自动左右无限慢滚动
- **人物关联**：从弹出列表拖拽添加，已关联人物显示为对应颜色的正方形色块

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端 | Spring Boot 3.2.5 + Spring Data JPA + Hibernate 6 |
| 数据库 | SQLite（本地文件 `backend/novel.db`，自动建表） |
| 前端 | Vue 3 + Vite 5 + Element Plus + Vue Router |
| 图表 | Mermaid.js（时序图）+ 自定义 SVG（关联图谱、地点框、连线） |
| HTTP | Axios（前端），Vite 代理 `/api` → `localhost:8080` |

## 环境要求

- **Java 17+**（已验证 OpenJDK 17）
- **Node.js 18+**（已验证 v22）
- **Maven 3.9+**（项目使用本地 Maven，路径见启动命令）
- 现代浏览器（Chrome / Edge / Safari）

## 快速启动

### 1. 启动后端服务

```bash
cd plot-manager/backend
mvn spring-boot:run
# 如果本机没把 maven 装到 PATH，用它自带的完整路径即可
```

- 服务端口：**8080**
- 首次启动自动创建 `novel.db` 数据库文件并初始化表结构和示例数据
- 验证：浏览器访问 `http://localhost:8080/api/world-view` 应返回 JSON

### 2. 启动前端开发服务器

```bash
cd plot-manager/frontend
npm install   # 首次运行需要安装依赖
npm run dev
```

- 前端端口：**5173**
- 浏览器访问：**http://localhost:5173**

> ⚠️ 两个常见坑（都踩过）：
> 1. **8080 必须空着**。本项目后端固定占用 8080，`vite.config.js` 的 `/api` 代理也写死指向它；
>    被别的服务占着时页面不会报端口冲突，只会显示一堆"未认证"之类的怪响应。
> 2. **Node 要用 arm64 版**。如果 `npm run dev` 报 `Cannot find module '@rollup/rollup-darwin-x64'`，
>    说明当前 node 是 Rosetta/x86_64，而 `node_modules` 是按 arm64 装的。
>    在这台机器上直接用 `/usr/local/bin/node node_modules/vite/bin/vite.js` 即可。

### 3. 生产构建（可选）

```bash
cd frontend
npm run build
# 产物在 frontend/dist/，可由任意静态服务器托管
```

## 项目结构

```
novel-assistant/
├── API_CONTRACT.md          # 前后端 API 契约文档
├── README.md                # 本文件
├── backend/                 # Spring Boot 后端
│   ├── pom.xml
│   ├── novel.db             # SQLite 数据库（启动后自动生成）
│   └── src/main/
│       ├── java/com/novel/assistant/
│       │   ├── NovelAssistantApplication.java
│       │   ├── entity/      # 9 个 JPA 实体（含 Work）
│       │   ├── repository/  # 9 个 Repository
│       │   ├── controller/  # 10 个 Controller（含 WorkController）
│       │   ├── dto/         # Result / DTO / 异常
│       │   ├── service/     # WorkService：作品最后更新时间的聚合刷新 + 级联删除
│       │   └── config/      # CORS / 全局异常 / WorkSchemaMigration（给老库补 work_id）
│       └── resources/
│           ├── application.properties
│           ├── schema.sql   # 建表脚本（11 张表）
│           └── data.sql     # 已清空示例数据（留了一条 SELECT 占位）
└── frontend/                # Vue 3 前端
    ├── package.json
    ├── vite.config.js       # 含 /api 代理配置
    ├── index.html
    └── src/
        ├── main.js
        ├── App.vue
        ├── styles.css       # 全局样式 + marquee 滚动动画
        ├── api/index.js     # Axios 封装
        ├── router/index.js  # 路由
        ├── layout/MainLayout.vue    # 三栏布局
        ├── views/
        │   ├── WorldViewPage.vue    # 世界观（4类型复用）
        │   ├── CharactersPage.vue   # 人物构建
        │   └── NovelStructurePage.vue # 小说结构+时序图
        └── components/
            ├── CharacterGraph.vue      # SVG 人物关系图谱
            └── SegmentDetailPanel.vue  # 右侧片段详情面板
```

## 数据库表结构

| 表名 | 说明 |
|------|------|
| `work` | 作品（名称、简介、创建/更新时间） |
| `world_view` | 世界观条目（时间线/地理/人文/天文） |
| `character` | 人物 |
| `character_relation` | 人物关系 |
| `novel_part` | 部 |
| `novel_volume` | 卷 |
| `novel_section` | 大段落（卷内的剧情段落，记录结尾总结） |
| `novel_segment` | 片段（含 section_id、location_id） |
| `segment_world_view` | 片段-世界观关联（多对多） |
| `segment_character` | 片段-人物关联（多对多） |
| `segment_relation` | 片段间剧情联系 |

## 主要 API

| 模块 | 接口 |
|------|------|
| 作品 | `GET/POST/PUT/DELETE /api/work` |
| 世界观 | `GET/POST/PUT/DELETE /api/world-view` |
| 人物 | `GET/POST/PUT/DELETE /api/character` |
| 人物关系 | `/api/character/{id}/relations`, `/api/character/relation` |
| 部 | `/api/novel/part?workId=` |
| 卷 | `/api/novel/volume?partId=` |
| 大段落 | `/api/novel/section?volumeId=` |
| 片段 | `/api/novel/segment?sectionId=`, `/api/novel/segment/{id}` |
| 片段关联 | `/api/segment/{id}/world-view`, `/api/segment/{id}/character` |
| 片段联系 | `/api/segment/relation?partId=` |
| 时序图聚合 | `GET /api/novel/part/{id}/timeline` |

所有响应统一包装：`{ "code": 200, "message": "ok", "data": ... }`

## 使用说明

1. 启动后端和前端后，浏览器打开 `http://localhost:5173`
2. 左侧菜单切换模块；首次启动会自动建一个「我的作品」，在它下面往下加内容
3. **世界观**：在各分类页面添加/编辑条目，设置颜色（地理信息的颜色会影响时序图地点框）
4. **人物构建**：添加人物后，选中人物在右侧图谱中拖拽其他人物建立关系
5. **小说结构**：先选作品（可新建/改名/写简介，下方显示最后更新时间），再选部和卷；时序图展示片段，点击片段在右侧编辑详情和关联；拖拽世界观/人物到关联区域；片段间连线的三角形图标可编辑剧情联系
