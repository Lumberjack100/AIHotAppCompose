## Why

P0-4 data-layer 已把 `DailyRepository`（含 `/daily` 404 时**回落昨日**的数据编排、缓存优先回显、回落态标记）与统一领域模型 `AiHotEntry` 铺好，但目前还**没有任何 UI 消费它**：日报 Tab 仍是 `DailyPlaceholderScreen` 占位。本变更落地开发计划 **P0-5 日报 Tab**——把 Repository 产出的领域数据接进一个 ViewModel 状态机与 Compose 页面，让用户第一次真正看到「今日 AI 日报」：5 个版块卡片、加载/空/错四态、昨日回落提示与下拉刷新。这是 App 第一个有真实数据的主 Tab，也是后续精选 / 关注 / 我的 Tab 的状态机与页面骨架范本。

## What Changes

- **日报 ViewModel 状态机**：新增 `DailyViewModel`，消费 `DailyRepository`，对外暴露单一 `DailyUiState`，覆盖 5 态——`Loading`、`Content`、`Fallback`（昨日回落，仍是内容但带提示）、`Empty`、`Error`；遵循单向数据流，UI 只消费 state 与事件回调。
- **缓存优先回显**：进入页面先回显本地缓存（若有），再触发网络刷新；网络结果落地后更新 state，复用 data-layer 的「缓存优先 + 304 复用」语义。
- **5 版块渲染**：`DailyScreen` 渲染日期标签 + 5 个版块卡片（模型、产品、行业动态、论文研究、技巧与观点），版块内条目复用既有 `AiHotNewsCard`；版块顺序固定，缺失版块不渲染空卡片。
- **404 昨日回落提示**：当 Repository 标记为回落态时，页面顶部展示 `FallbackBanner`，明确告知「今日日报尚未生成，先看昨日」，并展示昨日日期。
- **下拉刷新**：用当前 Compose BOM（material3 1.2.0）的 `PullToRefreshContainer` 接入下拉刷新，重新触发请求并更新缓存。
- **加载 Skeleton**：加载中展示静态骨架 `SkeletonDigest`（日期条 + 版块占位），**不做 shimmer 动画**——shimmer 留给 P2「骨架屏增强」，避免越界。
- **空态 / 错误态**：复用既有 `AiHotStateView`（`Empty` 走刷新、`Error` 走重试）。
- **条目点击进入详情**：点击卡片用条目的稳定 `entryKey` 导航到 `DetailRoute`（详情页 P0-8 才落地，本次仅完成导航接线）。
- **接线进导航图**：`AiHotNavHost` 的 `DailyRoute` 由 `DailyPlaceholderScreen` 切换为真实 `DailyScreen`（Hilt 注入 ViewModel）；移除因此变孤立的日报占位代码。
- **UI 测试**：用 Compose UI Test 覆盖加载、内容、昨日回落、空、错四态与下拉刷新触发、条目点击回调。

## Capabilities

### New Capabilities
- `daily-report`: 日报 Tab 的呈现能力——日报 ViewModel 的五态状态机（Loading/Content/Fallback/Empty/Error）、缓存优先回显、5 版块卡片渲染、404 昨日回落的**提示渲染**、下拉刷新与加载骨架、条目点击进入详情的导航接线。本能力消费 data-layer 的 `repository` 契约，自身只负责「把领域数据呈现成日报页」。

### Modified Capabilities
<!-- 无。
  - app-shell：`DailyRoute`/`DetailRoute(entryKey)` 路由契约与底部导航行为不变，本次只是把占位页替换为真实页（实现细节，非 spec 级变更）。
  - design-system：复用 `AiHotNewsCard`/`AiHotStateView`/`AiHotTopAppBar`，不改其需求。
  - repository（data-layer）：仅消费 `DailyRepository` 契约，不改其需求本身。 -->

## Impact

- **前置依赖（关键）**：本变更消费 data-layer 的 `repository` 能力（`DailyRepository`、`AiHotEntry`、`AiHotCategory`、`EntryOrigin` 及其回落态标记）。**data-layer 必须先实现完成**（其 tasks 当前 0/40），否则 P0-5 无法编译；二者实现顺序为 data-layer → daily-tab。
- **新增文件**：`feature/daily/` 下
  - `DailyViewModel.kt`、`DailyUiState.kt`（五态密封类型）。
  - `DailyScreen.kt`（页面骨架 + 顶栏日历入口接线）。
  - 组件：`DailySectionCard.kt`（版块标题 + 条目列表）、`FallbackBanner.kt`（昨日回落提示）、`SkeletonDigest.kt`（静态加载骨架）。
- **修改文件**：
  - `navigation/AiHotNavHost.kt`：`DailyRoute` 接 `DailyScreen`，保留 `onOpenDetail`/`onOpenArchive` 接线。
  - `feature/placeholder/PlaceholderScreen.kt`：移除 `DailyPlaceholderScreen`（若移除后其私有 helper 变孤立则一并清理；其余 Tab 占位保留）。
- **依赖**：新增 `androidx.lifecycle:lifecycle-runtime-compose`（`collectAsStateWithLifecycle` 生命周期感知收集）。复用既有 `hilt-navigation-compose`（`hiltViewModel()`）、`navigation-compose`、`compose-material3`（下拉刷新走当前 BOM 的实验性 `PullToRefreshContainer`，**不升 Compose BOM**，避免在功能变更里夹带跨切面升级）。
- **不在本次范围**（留给后续里程碑，避免越界）：
  - 日报存档 / AI 日历（P1-1）：顶栏日历图标本次仅接线到 `ArchiveRoute`，存档页本身不实现。
  - 条目收藏按钮与收藏写入（P1-2）：本次卡片只导航到详情，不挂收藏入口。
  - WebView 详情页（P0-8）：点击条目仅导航到 `DetailRoute` 占位。
  - Shimmer 动画骨架（P2）：本次只做静态骨架。
  - 精选 / 关注 / 我的 Tab（P0-6/7）与字体大小联动（P0-7）。
