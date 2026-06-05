# AGENTS.md

## 1. 项目概述

AI HOT 是一个**匿名只读、内容浏览为主、本地个性化为辅**的中文 AI 资讯 Android 客户端，
数据来自公开 API（`https://aihot.virxact.com`），无账号、无云同步、无服务端推送。

技术栈：**Kotlin + Jetpack Compose + Material 3 + Navigation Compose + Ktor + Room + DataStore + Paging 3 + Hilt + WorkManager**。

权威设计文档（本文件只做速查与约定，细节以下列文档为准）：

| 文档 | 内容 |
|---|---|
| `docs/AI-HOT-Android-开发计划.md` | 包结构、API 接口、Room 表、里程碑、测试策略、风险取舍 |
| `docs/需求文档/技术选型建议.md` | 技术栈选型理由、各层约束、不建议采用的方案 |
| `docs/需求文档/产品功能需求草案.md` | 产品功能与页面需求 |
| `docs/接口文档/openapi.yaml` + `AI-HOT-公开API说明.md` | 公开 API 契约 |
| `docs/原型图/` | 各页面状态原型（HTML / JSX） |

---

## 2. 通用开发准则

### 2.1 注释：让 Android 初级工程师也能看懂

注释的目标读者是**刚接触本项目的初级 Android 工程师**。判断标准：新人不读实现也能明白"这段在做什么、为什么这么做"。

- **注释一律用简体中文。** 本项目文档、提交信息、既有代码注释全是中文，新增注释（含 KDoc 与行内注释）也必须用简体中文，与周边保持一致；不要默认写英文。技术术语和代码标识符保留原文。
- **解释「为什么」，而不只是「做什么」。** 本项目有不少非直觉的 API 约束，凡涉及这些约束的代码**必须**用注释说明原因，否则后人很容易"优化"掉它们：
  - 为什么请求要带浏览器 User-Agent（不带会被服务端 403）。
  - 为什么 `items` 翻页要**串行**且间隔 ~200ms（避免触发限流）。
  - 为什么 `/daily` 返回 404 时要回落到昨日日报（早晨日报可能尚未生成）。
  - 为什么 304 响应**不解析 body**（内容未变，直接复用本地缓存）。
  - 不止上面这几条：凡是"换个写法看起来更简单、但其实有意为之"的本地逻辑（如某查询参数在默认场景下被有意省略），都要写清缘由，否则下一个人会当成冗余删掉。
- **公开 API 都要写 KDoc。** `public` 的 class / interface / object / 函数 / 属性都要有 KDoc，说明用途、调用约束与可能的状态；带参数的写全每个 `@param`、有非自明返回值的写 `@property`/`@return`。这条由 detekt 机检兜底（缺 KDoc 直接构建失败，见 §4），但机检只保证"有"，写得清不清楚仍靠人把关。数据类（DTO/Entity）的字段若含义自明可不逐个写，但类级 KDoc 必须说明整体约束。
- **复杂状态机/缓存策略**：在函数头部用几行注释画出状态流转或缓存命中逻辑。
- **动笔前先读 2~3 个相邻文件**，对齐它们的注释风格、密度与语言，再开始写——周边代码是比本规范更强的风格信号。
- 不写废话注释（如 `// 自增 i`）；注释要随代码同步更新，过期注释比没有更糟。

### 2.2 代码整洁

- **单向数据流**：`Composable` 只消费 UI state 与事件回调，**不直接访问** Ktor / Room / DataStore；
  数据动作由 `ViewModel` 触发，经 `Repository` 落地。这是本项目的硬规则。
- **三层模型分离**：网络 `DTO`、Room `Entity`、UI `Model`（统一为 `AiHotEntry`）**分开定义**，
  用 mapper 转换。目的：公开 API 的 shape 变化不会直接击穿到 UI。
- **单一职责**：一个文件/类只做一件事。文件变大往往是职责过多的信号，及时拆分（也更便于审查与定位）。
- **匹配现有风格**：在已有代码中编辑时，沿用周边的命名、缩进与惯用法，不顺手重构无关代码。
- **YAGNI**：只实现当前里程碑需要的功能，不为"将来可能用到"提前抽象（参见技术选型文档"不建议采用的方案"）。

### 2.3 性能

- **Compose 重组**：参数尽量用稳定类型，用 `remember` 缓存计算结果，列表项提供稳定 `key`，避免不必要的重组。
- **列表**：长列表用 `LazyColumn`；精选/搜索/关注流用 **Paging 3**（不手写无限滚动状态机）。
- **线程**：所有 IO（网络、数据库、磁盘）走协程并切到合适的 Dispatcher，**绝不阻塞主线程**。
- **缓存优先**：能用本地缓存就先回显，再决定是否走网络；图片统一走 **Coil** 磁盘缓存，不自研图片缓存。
- **后台任务**：用 **WorkManager**，适合"保证最终执行"的每日轮询，不用它做精确闹钟。

---

## 3. 项目架构

单 Activity + 全 Compose。**P0 阶段单 `app` module，按 feature 包分层**；当 Widget / 分享 / 后台任务明显扩大边界后再评估拆模块。

```text
app/src/main/java/com/aihot/app
├── MainActivity.kt / AiHotApp.kt
├── navigation        # NavHost、底部导航、路由定义
├── core
│   ├── model         # AiHotEntry 等领域模型
│   ├── network       # Ktor Client、DTO、错误映射
│   ├── database      # Room DAO / Entity
│   ├── datastore     # DataStore 偏好设置
│   ├── repository    # API + 本地缓存组合，输出领域模型
│   ├── designsystem  # Material 3 主题、通用组件
│   └── util
├── feature           # daily / selected / follow / mine / detail / archive
├── worker            # WorkManager 定时拉取与通知（P2）
├── sharing           # 分享图 / 长图（P2）
└── widget            # Jetpack Glance 桌面 Widget（P2）
```

核心原则：

- Composable → ViewModel → Repository → (Ktor / Room / DataStore)，依赖单向向下。
- 日报条目与精选条目最终都转换成统一的 `AiHotEntry`，以复用卡片、详情、收藏逻辑。
- 只使用公开 API 的 5 个分类，不自行扩展隐藏分类。

> 完整包结构、API 定义、Room 表与领域模型，见 `docs/AI-HOT-Android-开发计划.md`（第 3、4 节）。

---

## 4. 构建与开发命令

```bash
# 编译 Debug 包
./gradlew :app:assembleDebug

# 单元测试
./gradlew :app:testDebugUnitTest

# 仪器化 / UI 测试（需连接设备或模拟器）
./gradlew :app:connectedDebugAndroidTest

# 静态检查：公开 API 缺 KDoc 的注释关卡（已接入 check，CI 会自动跑）
./gradlew :app:detekt

# 存量代码补完 KDoc 后，重生成 baseline 收缩豁免名单
./gradlew :app:detektBaseline
```

约定：

- 依赖版本集中在 `gradle/libs.versions.toml`（Version Catalog）+ Compose BOM 管理；Room 用 **KSP**（不用 KAPT）。
- base URL 固定为 `https://aihot.virxact.com`；Ktor `Logging` **仅在 Debug 包开启**，避免生产泄露请求内容。
- **注释关卡（detekt）**：配置见 `config/detekt/detekt.yml`，当前只开「公开 API 缺 KDoc」相关规则，兜底 §2.1 的注释要求；存量未注释代码先经 `config/detekt/baseline.xml` 豁免，新增的缺 KDoc 公开类/函数会让构建失败。

**OpenSpec 变更工作流**：本项目用 OpenSpec 管理需求变更（`openspec/` 目录）。
新增/调整功能前，优先走 `opsx:propose` → `opsx:apply` → `opsx:archive` 流程，让变更有据可查。

---

## 5. 测试指南

遵循测试金字塔，**数据层与缓存策略优先用单元测试覆盖**（成本低、最易回归）：

| 层级 | 工具 | 覆盖重点 |
|---|---|---|
| 网络 | Ktor **MockEngine** | 请求头、query 编码、304/404/429/503 映射 |
| 数据库 | Room **in-memory** | 实体读写、清缓存、收藏保留、`entryKey` 稳定性 |
| 分页 | Paging 测试 | `nextCursor`、`hasNext=false`、分类切换与搜索 query key |
| UI | **Compose UI Test** | 底部导航、日报各状态、搜索、BottomSheet、详情失败态 |
| 后台 | WorkManager Test | 新日报 / 无更新 / 404 / 关闭开关四类场景 |

提交前**必测**的高风险点：

- 请求头确实带了浏览器 User-Agent。
- 304 响应**不**尝试解析 JSON body。
- `/daily` 404 能正确回落昨日日报。
- 日报条目（无远端 id）能生成稳定 `entryKey`，且不会重复收藏。
- 清除缓存**不会**删除收藏（`FavoriteEntity`）与 DataStore 设置。

> 详细测试策略与用例清单见开发计划第 7 节。弱网/无网环境下手工验证缓存回显，Android 13+ 设备验证通知权限。

---

## 6. Git 提交与合并请求规范

### 提交信息

采用 **Conventional Commits**：英文 type + 中文描述，scope 使用**功能模块名**。

格式：`type(scope): 中文描述`

- **type**：`feat` / `fix` / `refactor` / `perf` / `test` / `docs` / `chore` / `style` / `build` / `ci`
- **scope**（本项目模块名）：`daily` `selected` `follow` `mine` `detail` `archive` `network` `data` `worker` `sharing` `widget` `designsystem` `release` `deps`

示例：

```text
feat(daily): 新增日报 404 昨日回落与提示
fix(network): 修正 items 翻页串行间隔，避免触发限流
perf(selected): 为列表项补充稳定 key 减少重组
test(data): 覆盖清缓存时收藏与设置不被删除
chore(release): 发布 1.0.0
```

### Pull Request 要求

- 写清**变更摘要**、**影响模块**、**测试结果**。
- **界面变更必须附截图或录屏**（注明浅色/深色，必要时含动态取色）。

### 安全红线

- **禁止提交**真实密钥、签名文件、`local.properties` 等敏感文件。
- 新增构建产物/本地配置时，先确认已在 `.gitignore` 中忽略。

---

## 7. 关键约束速查（容易踩坑）

落地任何网络/数据代码前，先对照这份清单——它们大多是非直觉的：

- **必带浏览器 User-Agent**：`/api/public/*` 不带浏览器 UA 会被 **403**。
- **items 翻页串行**：分页请求之间保留 ~200ms 间隔，**不并发翻页**，避免限流。
- **ETag / 304**：`/items` 支持 ETag，按 query hash 存 `etag` 并带 `If-None-Match`；`/daily` 若无 ETag，则用 `date`/`generatedAt` 比对判断更新。
- **`/daily` 404 回落**：早晨日报可能未生成，回落到昨日并明确提示用户。
- **两种条目 shape 不同**：`/daily.sections[].items`（无稳定 id）与 `/items`（有稳定 `id/url/publishedAt/category`）**不同构**，不要假设二者都有远端 id。
- **`since` 仅最近 7 天**：更早历史走 `/dailies` 与 `/daily/{date}`。
- **搜索 `q`**：至少 2 个字符才发起服务端搜索；`q` 只保证标题/摘要匹配，不承诺信源筛选。
- **本地优先无后端写能力**：所有个性化（收藏、订阅词、设置）必须本地存储，不设计需服务端保存的功能。
