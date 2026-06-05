## Context

P0-4 data-layer 已实现 `SelectedRepository.loadPage(query): SelectedPage`（带 ETag、304 复用 Room、200 更新缓存与 `nextCursor`），并把 `toQueryKey()` 设计成**刻意不含 `cursor`**（cursor 是翻页位置而非新列表语义），`FeedItemDao` 按 `queryKey + sortIndex` 保序缓存。其 KDoc 明确「Paging 在此原子能力之上编排多页加载」。但精选 Tab 仍是 `SelectedPlaceholderScreen`。

本变更（P0-6）落地精选 Tab，约束来自既有工程事实：

- **单向数据流是硬规则**：Composable 只消费 state 与回调，不碰 Repository/网络/DB。RemoteMediator 属数据层基础设施，放 `core/repository`，不是 UI。
- **三层模型分离**：列表对外是 `PagingData<AiHotEntry>`（领域模型），`FeedItemEntity→AiHotEntry` 的 map 在数据层完成。
- **既有资产**：设计系统 `AiHotNewsCard`/`AiHotFilterChip`/`AiHotStateView`；`AiHotCategory`（5 个公开分类 + slug）；`SettingsRepository` 已有 `searchHistory` 读 + `addSearchHistory`（去重置顶、上限 10）+ `clearSearchHistory`；`SelectedRoute`/`DetailRoute(entryKey)` 路由已就位。
- **Compose BOM = 2024.02.01**；`lifecycle-runtime-compose` 已声明（daily-tab 引入）；Paging 3 **尚未声明**。
- **API 约束**：`/items` 翻页须**串行**、复用 ETag/304；`q` 至少 2 字符才搜索；`cursor` 原样回传不解析。
- detekt 注释关卡：新增 public 类/函数缺 KDoc 构建失败；注释一律简体中文。

## Goals / Non-Goals

**Goals:**

- 数据层补一个分页编排入口：`SelectedRepository.pagedEntries(query): Flow<PagingData<AiHotEntry>>`，Room-backed `Pager` + `RemoteMediator`，串行翻页，`nextCursor==null` 即停止。
- `SelectedViewModel` 持有筛选状态（分类 + 搜索模式 + 搜索词），`flatMapLatest` 映射为分页流并 `cachedIn`；分类切换 / 搜索提交重建 `queryKey` 刷新列表。
- `SelectedScreen` 两模式：浏览态（搜索框 + 分类 chip + 分页列表）与搜索态（输入框 + 历史搜索 / 分页结果 / 空态）；LoadState 驱动加载、空、错、底部翻页四态。
- 条目点击以 `entryKey` 导航详情；接线进 `AiHotNavHost`，移除 `SelectedPlaceholderScreen`；单测覆盖 Paging 与 ViewModel、Compose UI Test 覆盖关键交互。

**Non-Goals:**

- 不实现详情页（P0-8）、收藏写入与卡片收藏按钮（P1-2）。
- 不做全量池 `mode=all` 切换、`since` 时间筛选、搜索结果二次时间过滤（原型时间 chip）——P0-6 只做精选流 + 分类 + 搜索。
- 不做字体大小联动（P0-7）、关注流。
- 不升级 Compose BOM；不改 `loadPage`/`toQueryKey` 既定语义（只在其上编排）。

## Decisions

### D1：Paging 用 Room-backed `Pager` + `RemoteMediator`，由 Repository 拥有

- 开发计划 §194 明确「精选列表使用 Room-backed `Pager` + `RemoteMediator`」，且 `loadPage`/`FeedItemDao`/`CacheMeta` 正是 P0-4 为此铺好的底座。`SelectedRepository` 新增 `pagedEntries(query): Flow<PagingData<AiHotEntry>>`，内部 `Pager(config, remoteMediator = SelectedRemoteMediator(...), pagingSourceFactory = { feedItemDao.pagingSource(queryKey) }).flow.map { it.map(FeedItemEntity::toAiHotEntry) }`。`FeedItemDao` 增 `pagingSource(queryKey): PagingSource<Int, FeedItemEntity>`（按 `sortIndex ASC`）。
- **备选**：网络版 `PagingSource<String, AiHotEntry>`，以 `cursor` 为 key，`load()` 直接调 `loadPage`。**否决**：会绕开 Room 列表缓存（离线 / 配置变更 / 进程死亡后需重新拉网络），与 §194 和「缓存优先回显」相悖；而 RemoteMediator 复用既有底座，代码量并不显著更多。
- **分层**：RemoteMediator + Pager 都在 `core/repository`（数据层），UI/ViewModel 只拿 `Flow<PagingData<AiHotEntry>>`，不碰 DAO，符合单向数据流硬规则。

### D2：RemoteMediator 的 cursor 编排——APPEND 读 `CacheMeta.nextCursor`

- `SelectedRemoteMediator(query, api/loadPage 入口, feedItemDao, cacheMetaDao)`，`@OptIn(ExperimentalPagingApi::class)`：
  - `REFRESH` → `loadPage(query.copy(cursor=null))`：`loadPage` 内部 `replacePage` 覆盖该 `queryKey` 首页并把 `nextCursor` 写入 `CacheMeta`。`endOfPaginationReached = (page.nextCursor == null)`。
  - `APPEND` → 读 `cacheMetaDao.get(queryKey)?.nextCursor`；为 `null` 则 `endOfPaginationReached=true`（已到底，不再请求）；否则 `loadPage(query.copy(cursor=nextCursor))`（内部 `appendPage` 追加），`endOfPaginationReached = (page.nextCursor == null)`。
  - `PREPEND` → 直接 `endOfPaginationReached=true`（游标分页单向向前）。
  - 异常 → `MediatorResult.Error(e)`，由 `LoadState` 在 UI 暴露重试。
- **为何 APPEND 的 cursor 取自 `CacheMeta` 而非 Paging `state`**：游标是 opaque token、不能从 `state.lastItem` 推导；`loadPage` 每次已把最新 `nextCursor` 落到 `CacheMeta`，按 `queryKey` 读回即可，天然串行（RemoteMediator 的 load 本身串行调用）。这也复用了既有缓存语义，不需要额外的 RemoteKeys 表。
- **`initialize()`** 用默认 `LAUNCH_INITIAL_REFRESH`：进入即 REFRESH 拉新；因 `loadPage` 带 ETag，未变时服务端回 304、`loadPage` 直接读 Room，刷新成本低。**备选** `SKIP_INITIAL_REFRESH`（更强缓存优先、先显旧缓存再手动刷新）**暂不采用**，避免首屏展示过期内容且无下拉刷新入口（P0-6 列表暂不挂下拉刷新，分类切换/搜索即天然刷新）。

### D3：ViewModel 持筛选状态，`flatMapLatest` 出分页流

- `SelectedFilter(category: AiHotCategory?, isSearching: Boolean, committedQuery: String)`：浏览态 `isSearching=false`；搜索态 `isSearching=true`，`committedQuery` 是**已提交**的搜索词。
- `SelectedViewModel`（`@HiltViewModel`，注入 `SelectedRepository` + `SettingsRepository`）暴露：
  - `filter: StateFlow<SelectedFilter>`（驱动 chip 选中态、搜索框文本框另用 `queryInput: StateFlow<String>`）。
  - `pagingItems: Flow<PagingData<AiHotEntry>> = filter.flatMapLatest { buildQueryOrNull(it)?.let(repo::pagedEntries) ?: flowOf(PagingData.empty()) }.cachedIn(viewModelScope)`。
  - `searchHistory: StateFlow<List<String>>`（来自 `settings.preferences.map { it.searchHistory }`）。
- `buildQueryOrNull(filter)`：浏览态 → `ItemQuery(mode=SELECTED, category=category?.apiSlug)`；搜索态且 `committedQuery.trim().length>=2` → `ItemQuery(mode=SELECTED, q=committedQuery.trim())`；搜索态但不足 2 字符 → 返回 `null`（screen 展示历史搜索，**不**建 Pager、不发网络）。
- **事件**：`selectCategory(cat)`、`enterSearch()`/`exitSearch()`、`onQueryInputChange(text)`（只改输入框文本）、`submitSearch()`（trim≥2 才提交：写 `committedQuery` + 调 `settings.addSearchHistory`）、`pickHistory(term)`（回填并按 submit 处理）、`clearHistory()`。
- 分类切换 / 搜索提交都改变 `filter` → `flatMapLatest` 取消旧流、建新 `queryKey` 的 Pager，满足「重建 query key 并刷新列表」。

### D4：搜索按「提交」触发，不做逐键 live 搜索

- 搜索结果在用户**提交**（输入法 search action 或点历史词）时才建 Pager 发请求；输入过程中只更新 `queryInput` 文本、不发网络。
- **备选**：逐键输入 + debounce(~300ms) 的 live 搜索（贴合原型）。**否决**：原型是本地 mock 即时过滤；真实 `/items` 逐键会放大限流风险，debounce 仍需引入 `FlowPreview`。提交式触发更简单、最省请求，且满足全部验收（<2 字符不发请求、≥2 才带 `q`、空结果空态）。历史搜索也只在提交时写入，避免 `op/ope/open` 噪声。

### D5：页面双模式与 LoadState→四态映射

- `SelectedScreen` 单页两模式（由 `filter.isSearching` 决定）：
  - **浏览态**：`Scaffold` + `AiHotTopAppBar`(标题「精选」) + 顶部不滚动头（`SelectedSearchField` 点击进搜索 + `CategoryChipRow` 分类 chip）+ `SelectedListContent`（`LazyColumn` 承载 `LazyPagingItems`）。
  - **搜索态**：搜索输入栏（返回 + 输入框 + 清除）+ 主体：`committedQuery<2` → `SearchHistoryView`（历史 chip + 清除 / 空提示）；否则 → `SelectedListContent`（结果列表 / 空态）。
- `SelectedListContent` 用 `items.collectAsLazyPagingItems()` + `loadState` 映射四态：
  - `refresh is Loading` 且 `itemCount==0` → 加载态（`AiHotStateView.Loading` 或骨架）。
  - `refresh is NotLoading` 且 `itemCount==0` → 空态：浏览态文案「暂无内容」走刷新、搜索态「未找到相关资讯」。
  - `refresh is Error` 且 `itemCount==0` → `AiHotStateView.Error`，重试 = `items.retry()`。
  - `append is Loading` → 列表底部 spinner；`append is Error` → 底部「加载失败，点击重试」按钮调 `items.retry()`；`append.endOfPaginationReached` → 不显示加载（到底）。
- 条目用 `key = entry.entryKey` 提供稳定 key（减重组）；卡片复用 `AiHotNewsCard`，由私有 `SelectedEntryCard` 把 `AiHotEntry` 映射成卡片参数。

### D6：分类 label / slug 与时间格式化集中在精选特性内

- 新增 `SelectedCategory` 列表（label↔`AiHotCategory?`）：`全部→null、模型→AI_MODELS、产品→AI_PRODUCTS、行业→INDUSTRY、论文→PAPER、技巧→TIP`，**chip 与卡片分类文案共用**，避免散落硬编码。
- 卡片 `time` 把 `AiHotEntry.publishedAt`（`Instant?`）格式化为简短展示串（无时间则降级为来源或空）；这是精选独有需求（日报写死「日报」），就近放在精选特性里，不污染设计系统。

### D7：依赖与导航接线

- Version Catalog + `app/build.gradle.kts` 新增 `androidx.paging:paging-runtime` 与 `androidx.paging:paging-compose`（版本与现有 AndroidX 对齐，见 tasks）。
- `AiHotNavHost` 的 `SelectedRoute` 改为 `hiltViewModel<SelectedViewModel>()` + `SelectedScreen(...)`，`onOpenDetail(entryKey)` 接 `navController.navigate(DetailRoute.createRoute(entryKey))`；移除 `SelectedPlaceholderScreen` 与因此变孤立的私有 helper / 未用 import（其余 Tab 占位保留）。

## Risks / Trade-offs

- **RemoteMediator 是 `@OptIn(ExperimentalPagingApi)`** → 局部注解隔离在 mediator 与 `pagedEntries`，影响面仅数据层一处；Paging 3 该 API 长期稳定，升级风险低。
- **APPEND cursor 依赖 `CacheMeta.nextCursor` 的写入时序** → `loadPage` 在 REFRESH/APPEND 内同事务更新 `CacheMeta`，RemoteMediator 串行调用，读到的总是上一页结果；以单测固定（REFRESH 写 nextCursor → APPEND 读到 → 末页 nextCursor=null 停止）。
- **进入即 REFRESH 可能让首屏短暂空白再填充** → `refresh Loading && itemCount==0` 显加载态；若 Room 已有该 `queryKey` 缓存，`LAUNCH_INITIAL_REFRESH` 期间 Paging 仍可先呈现 Room 现有内容（PagingSource 先发本地页），刷新完成再 diff 更新，降低空白感。
- **提交式搜索 vs 原型 live 搜索的体验差异** → 取「省请求 + 简单」优先；若产品坚持 live，再引 debounce（改动集中在 ViewModel 的 query 流，不动数据层）。
- **分类切换重建整条 Pager** → `flatMapLatest` 会取消旧流，符合「重建 query key 刷新」预期；旧 `queryKey` 缓存桶保留在 Room（下次切回可秒显），不会污染新桶。

## Migration Plan

1. 数据层：`SelectedRepository` 加 `pagedEntries`、`FeedItemDao` 加 `pagingSource`、新增 `SelectedRemoteMediator`，并加 Paging 依赖。先用单测验证编排（nextCursor / 到底停止 / queryKey 隔离）。
2. 特性层：新增 `feature/selected/`（filter / ViewModel / screen / 组件），`AiHotNavHost` 切到 `SelectedScreen`，移除 `SelectedPlaceholderScreen`。
3. 回滚：恢复 `AiHotNavHost` 对 `SelectedPlaceholderScreen` 的接线即可回占位（路由签名 `SelectedRoute`/`DetailRoute` 不变）；数据层新增方法是纯增量，保留无副作用。

## Open Questions

- **Paging 精确版本号**：取与当前 AndroidX/Compose BOM 兼容的稳定 paging（如 3.3.x），落到 tasks 时按 `libs.versions.toml` 现状定版。
- **首屏是否需要下拉刷新**：P0-6 验收未要求精选下拉刷新（分类切换/搜索已是刷新入口），默认不挂；若需要，可后续按 daily-tab 的 `PullToRefreshContainer` 同法补，仅包浏览态列表。
- **时间展示精度**：默认展示「相对时间 / 简短日期」，脏数据或缺失时降级隐藏；具体格式在实现时对齐原型，不影响 spec。
