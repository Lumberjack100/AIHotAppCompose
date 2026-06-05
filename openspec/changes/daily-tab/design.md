## Context

P0-4 data-layer 已（在提案/设计中）规定 `DailyRepository` 承担日报的 **404 昨日回落数据编排**（D5：`getDaily()` 网络优先、成功写缓存、404 读昨日缓存或请求昨日、返回带 `fallback` 标记的 `DailyResult`），并产出统一领域模型 `AiHotEntry`。但 data-layer 当前 **0/40 任务、尚未实现**，且没有任何 UI 消费它——日报 Tab 仍是 `DailyPlaceholderScreen`。

本变更（P0-5）只做**呈现层**：日报 ViewModel 的五态状态机 + Compose 页面，把领域数据呈现为日报页。约束来自既有工程事实：

- **单向数据流是硬规则**：Composable 只消费 state 与回调，不碰 Repository/网络/DB；数据动作经 ViewModel→Repository。
- **Compose BOM = 2024.02.01 → material3 1.2.0**：有实验性 `PullToRefreshContainer`，**没有** 1.3 的 `PullToRefreshBox`。
- `collectAsStateWithLifecycle` 所需的 `lifecycle-runtime-compose` **尚未声明**。
- 复用既有 design-system：`AiHotNewsCard`、`AiHotStateView`/`AiHotViewState`、`AiHotTopAppBar`；路由 `DailyRoute`/`DetailRoute(entryKey)`/`ArchiveRoute` 已就位。
- detekt 注释关卡：新增 public 类/函数缺 KDoc 会构建失败；注释一律简体中文。

## Goals / Non-Goals

**Goals:**

- `DailyViewModel` 暴露单一 `DailyUiState`，覆盖 `Loading`/`Content`/`Fallback`/`Empty`/`Error` 五态，缓存优先回显。
- `DailyScreen` 渲染日期标签 + 5 版块卡片（固定顺序），复用 `AiHotNewsCard`；回落态顶部 `FallbackBanner`；加载态静态 `SkeletonDigest`；空/错复用 `AiHotStateView`。
- 下拉刷新（material3 1.2.0 实验性 API）重新请求并更新缓存。
- 条目点击以 `entryKey` 导航到详情、顶栏日历图标导航到存档（仅接线）。
- 接线进 `AiHotNavHost`，移除 `DailyPlaceholderScreen`；Compose UI Test 覆盖五态 + 下拉刷新 + 点击回调。

**Non-Goals:**

- 不实现详情页（P0-8）、收藏写入与卡片收藏按钮（P1-2）、存档页本体（P1-1）。
- 不做 shimmer 动画骨架（P2），本次只静态骨架。
- 不接 Paging（日报非分页），不做字体大小联动（P0-7）。
- 不在本变更里实现 `DailyRepository` 本身（属 data-layer）；本变更只**消费**其契约。
- 不升级 Compose BOM（避免在功能变更里夹带跨切面升级）。

## Decisions

### D1：`DailyUiState` 用密封类型表达五态，刷新作为内容态内的叠加标记

- `DailyUiState` 设计为密封接口，5 个变体：`Loading`、`Content`、`Fallback`、`Empty`、`Error`。`Content`/`Fallback` 携带 `DailyReport`（日期 + 有序版块），`Fallback` 额外带回落日期；`Empty`/`Error` 携带文案。
- **下拉刷新与五态正交**：刷新不是第六个互斥态（刷新时旧内容要保持可见）。故把 `isRefreshing: Boolean` 放进 `Content`/`Fallback` 变体内（只有有内容时下拉刷新才保留内容），刷新失败用一次性消息（Snackbar）提示而**不**整页跳 `Error`。
- **备选**：用一个 `data class DailyUiState(body, isRefreshing, refreshError)` 包裹。**否决**：spec 要求「单一 state 覆盖五个互斥态」，密封类型表达互斥更直接；刷新标记只在内容态有意义，下沉到变体内更内聚。

### D2：ViewModel 消费「缓存 Flow + 刷新」两个入口实现缓存优先回显

- `DailyViewModel` 期望 `DailyRepository` 暴露：
  - 一个**缓存读取**入口（`Flow<DailyReport?>` 或一次性 `suspend` 读），用于进入页面**立即回显**上次缓存；
  - 一个**刷新**入口（`suspend refresh(): DailyResult`，内部即 data-layer D5 的 `getDaily()` 编排：网络优先 + 404 昨日回落 + 写缓存 + 返回 `fallback` 标记）。
- ViewModel 流程：进入 → 若有缓存先发 `Content`/`Fallback`（按缓存自身是否昨日），否则发 `Loading` → 调 `refresh()` → 按 `DailyResult` 更新为 `Content`/`Fallback`，无任何数据则 `Empty`，异常则 `Error`（无缓存时）或保留旧内容 + Snackbar（有缓存时）。
- **理由**：契合 AGENTS §2.3「能用本地缓存就先回显，再决定是否走网络」。回落「哪份数据」仍是 Repository 的决策（读 `fallback` 标记），ViewModel 不判网络码，符合 data-layer D5 的分层。
- **与 data-layer 的对齐点（关键）**：data-layer D5 目前只写了单发 `getDaily(): DailyResult`，**未**定义缓存读取 Flow。本设计需要 data-layer 的 `DailyRepository` 接口在实现时**同时暴露缓存读取入口**（建议 `observeDaily(): Flow<DailyReport?>` + `refresh(): DailyResult`，由 `getDaily()` 拆分而来）。data-layer 尚未实现，正是冻结该接口的时机。若最终 data-layer 只给 `getDaily()`，P0-5 退化为「单发：Loading → getDaily() → 终态」（放弃 stale 先回显），其余呈现逻辑不变——见 Open Questions。

### D3：下拉刷新用 material3 1.2.0 的 `PullToRefreshContainer`，不升 BOM

- 用 `rememberPullToRefreshState()` + `PullToRefreshContainer` + `Modifier.nestedScroll(state.nestedScrollConnection)`，`@OptIn(ExperimentalMaterial3Api::class)` 局部隔离。`isRefreshing` 由 `DailyUiState` 驱动 `state.startRefresh()/endRefresh()`。
- **备选**：升 compose-bom 到 2024.09+ 用稳定的 `PullToRefreshBox`。**否决**：BOM 是全 App 跨切面依赖，在一个功能变更里升级会牵动所有 Compose 代码与回归面；P2「骨架屏/视觉增强」里再统一升并迁移到 `PullToRefreshBox`。
- 下拉刷新只包裹可滚动的内容态（`Content`/`Fallback`）；`Loading` 显示骨架不可下拉，`Empty`/`Error` 用 `AiHotStateView` 的刷新/重试按钮。

### D4：新增 `lifecycle-runtime-compose`，用 `collectAsStateWithLifecycle`

- `DailyScreen` 用 `collectAsStateWithLifecycle()` 收集 `StateFlow<DailyUiState>`，避免后台仍重组。需在 Version Catalog + `app/build.gradle.kts` 新增 `androidx.lifecycle:lifecycle-runtime-compose`（版本对齐既有 `lifecycleRuntimeKtx = 2.8.7`）。
- **备选**：`collectAsState()`（compose-runtime 自带，零新依赖）。**否决**：非生命周期感知，项目重视后台不空转；新增依赖成本极低。

### D5：版块固定顺序渲染，未知 label 追加而非丢弃

- 按固定分类顺序渲染：模型(`ai-models`) → 产品(`ai-products`) → 行业动态(`industry`) → 论文研究(`paper`) → 技巧与观点(`tip`)。日报领域模型的版块按其 `category` 归位到该顺序；缺失分类不渲染空卡片。
- 若某版块 label 未能映射到 5 分类（API 偶发新增），**追加**在末尾按原序渲染，不丢内容。
- **理由**：dev plan 明确「5 个版块」固定顺序；同时「不丢内容」防止 API 漂移时静默吞掉版块。

### D6：页面结构与导航接线

- `DailyScreen(uiState, onRefresh, onRetry, onPullRefresh, onOpenDetail: (entryKey) -> Unit, onOpenArchive: () -> Unit)`：自带 `Scaffold` + `AiHotTopAppBar`（标题「日报」+ 日历 `IconButton`）+ `SnackbarHost`（刷新失败提示）。页面不持有 `NavController`，导航经回调上抛。
- `AiHotNavHost` 的 `DailyRoute` 改为 `val vm: DailyViewModel = hiltViewModel()` + `DailyScreen(...)`，把 `onOpenDetail`/`onOpenArchive` 接到既有 `navController.navigate(...)`。
- 删除 `DailyPlaceholderScreen` 及其因此变孤立的私有 helper（`PlaceholderScreen.kt` 内其余 Tab 占位保留）。

### D7：静态骨架 `SkeletonDigest`

- 用 `surfaceVariant` 圆角占位块拼出「日期条 + 2~3 个版块（每版块标题块 + 2 条卡片占位）」，**无动画**。shimmer 留 P2。
- **理由**：dev plan P0-5 验收要 Skeleton，P2 才要 shimmer；静态骨架零额外依赖、不抖动布局。

## Risks / Trade-offs

- **data-layer 未落地、`DailyRepository` 契约未冻结** → 本设计以 D2 的最小契约（缓存读 + `refresh()`）对齐；apply 顺序强制 data-layer 先行。若实际签名不同，以 data-layer 为准并按 D2 退化方案适配，必要时回头修 data-layer 接口（其尚未实现，改动成本低）。
- **material3 1.2.0 pull-to-refresh 是实验性 API** → `@OptIn` 局部隔离在 `DailyScreen`；P2 升 BOM 时集中迁移到 `PullToRefreshBox`，影响面仅一处。
- **缓存优先回显引入「stale 闪烁」**（先昨日缓存后今日刷新导致内容跳变）→ 仅在内容真正更新时替换；刷新中保留旧内容、用指示器表达「正在更新」，不清屏。
- **版块顺序覆盖 API 编辑顺序** → 固定 5 分类顺序优先满足产品诉求；未知 label 追加保内容；该策略以单测固定。
- **顶栏日历入口指向尚未实现的存档页** → 本次只接线到 `ArchiveRoute`（已有占位 `ArchivePlaceholderScreen`），不会崩；存档页本体 P1-1 落地。

## Migration Plan

1. 实现顺序：**data-layer（P0-4）先落地并冻结 `DailyRepository` 接口** → 再实现本变更。
2. 新增 `feature/daily/` 文件与 `lifecycle-runtime-compose` 依赖；`AiHotNavHost` 切到 `DailyScreen`；移除 `DailyPlaceholderScreen`。
3. 回滚策略：恢复 `AiHotNavHost` 对 `DailyPlaceholderScreen` 的接线即可回到占位（路由签名 `DailyRoute`/`DetailRoute` 不变，回滚无路由层连带改动）。

## Open Questions

- **`DailyRepository` 的最终方法签名与日报领域模型 shape**（待 data-layer 实现冻结）：默认采用 D2 的「缓存读 Flow + `refresh(): DailyResult`」，日报领域模型为 `DailyReport(date, sections: List<DailySection(category, entries: List<AiHotEntry>)>)` + `DailyResult(report, fallback, fallbackDate?)`。data-layer 实现时以此对齐；不一致则以 data-layer 为准。
- **刷新失败的提示形式**：默认 Snackbar（有内容时不整页跳错）；若产品更想要顶部内联条，再调。
- **「今日尚无新资讯」空态 vs 回落**：当 `/daily` 200 但内容为空时走 `Empty`；404 才走 `Fallback`。默认按此区分。
