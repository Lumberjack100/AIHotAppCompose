## Why

P0-4 data-layer 已把 `SelectedRepository.loadPage()`（按 `queryKey` 带 ETag、304 复用本地缓存、200 更新 Room + `nextCursor`）作为「精选数据原子能力」铺好，其 KDoc 明确写着「后续 Paging 只需在此之上编排多页加载」——但目前**没有任何 UI 消费它**：精选 Tab 仍是 `SelectedPlaceholderScreen` 占位。本变更落地开发计划 **P0-6 精选 Tab**：把原子分页能力接进 Paging 3 + 一个搜索/筛选状态机与 Compose 页面，让用户第一次能按分类浏览服务端精选内容、搜索、并随滚动翻页。这是 App 第一个**分页流**主 Tab，也为后续「关注」流（同样是 Paging）立下 RemoteMediator + LoadState 的范本。

## What Changes

- **精选分页编排（数据层补完）**：在 `SelectedRepository` 上新增 `pagedEntries(query): Flow<PagingData<AiHotEntry>>`，用 **Room-backed `Pager` + `RemoteMediator`** 在既有 `loadPage()`/`FeedItemDao`/`CacheMeta` 之上编排多页加载（开发计划 §194 明确要求 Room-backed Pager + RemoteMediator）。`FeedItemDao` 增加 `pagingSource(queryKey)`。RemoteMediator 用 `nextCursor` 决定 `endOfPaginationReached`，`hasNext=false`（`nextCursor==null`）即停止翻页。
- **分类 chip 与 query key**：分类 chip「全部 / 模型 / 产品 / 行业 / 论文 / 技巧」映射到 `category`（空 / `ai-models` / `ai-products` / `industry` / `paper` / `tip`）。切换分类重建 `ItemQuery` → `toQueryKey` 变化 → 重建 `Pager`、刷新列表。
- **搜索模式**：点击顶部搜索框进入搜索态。搜索词 trim 后 **< 2 字符不发网络请求**，改展示**历史搜索**（来自 `SettingsRepository` 的 `searchHistory`，点击回填、可一键清除）；**≥ 2 字符**才带 `q` 走 `/items` 搜索，并把该词写入搜索历史（去重置顶、上限 10，复用既有 `addSearchHistory`）。结果为空展示空态。
- **Paging LoadState 驱动四态**：用 `collectAsLazyPagingItems()`，由 `refresh`/`append` 的 `LoadState` 驱动——首屏加载 Skeleton、空态（刷新成功且 `itemCount==0`）、错误+重试、底部翻页 loading / 翻页失败重试。
- **精选 ViewModel 状态机**：新增 `SelectedViewModel`，持有筛选状态（分类 + 是否搜索 + 搜索词），以 `flatMapLatest` 把筛选状态映射为 `Flow<PagingData<AiHotEntry>>`；遵循单向数据流，UI 只消费 state 与回调。
- **条目点击进入详情**：点击卡片用 `entryKey` 导航到 `DetailRoute`（详情页 P0-8 才落地，本次仅完成导航接线）。
- **接线进导航图**：`AiHotNavHost` 的 `SelectedRoute` 由 `SelectedPlaceholderScreen` 切换为真实 `SelectedScreen`（Hilt 注入 ViewModel）；移除因此变孤立的精选占位代码。
- **依赖**：新增 `androidx.paging:paging-runtime` 与 `androidx.paging:paging-compose`。
- **测试**：Paging 单测（`nextCursor`、`hasNext=false` 停止、分类切换 / 搜索重建 query key）、ViewModel 单测（< 2 字符不发请求展示历史、≥ 2 字符带 `q`、分类切换重建流）、Compose UI Test（分类 chip、进入搜索态、空态、LoadState 底部加载 / 重试）。

## Capabilities

### New Capabilities
- `selected-feed`: 精选 Tab 的呈现能力——精选 ViewModel 的筛选状态机（分类 + 搜索模式 + 搜索词）、分类 chip 与 query key 重建、搜索 ≥2 字符门槛与历史搜索、Paging 3 列表 + LoadState 驱动的加载/空/错/翻页四态、条目点击进入详情的导航接线。本能力消费 data-layer 的 `repository` 精选分页契约，自身只负责「把分页领域数据呈现成精选页」。

### Modified Capabilities
- `repository`: 在既有「`SelectedRepository` 缓存优先与 ETag/304 复用」之上新增**精选分页编排**需求——`SelectedRepository` 暴露 `Flow<PagingData<AiHotEntry>>` 形式的分页读，用 Room-backed `Pager` + `RemoteMediator` 在 `loadPage()` 上编排串行翻页，按 `nextCursor` 判定 `hasNext=false` 停止，并保持「同一 `queryKey` 是一个缓存桶 / cursor 不进 query key」的既定语义。

## Impact

- **前置依赖**：本变更消费 data-layer 的 `repository`（`SelectedRepository.loadPage`、`SelectedPage.nextCursor`、`FeedItemDao`、`CacheMetaDao`、`AiHotEntry`/`AiHotCategory`）与 `user-preferences`（`SettingsRepository` 的 `searchHistory` 读、`addSearchHistory`、`clearSearchHistory`）。二者均已实现，本变更主要做呈现层 + 在数据层补一个分页编排入口。
- **新增依赖**：`androidx.paging:paging-runtime`、`androidx.paging:paging-compose`（Version Catalog + `app/build.gradle.kts`）。复用既有 `hilt-navigation-compose`、`navigation-compose`、`lifecycle-runtime-compose`、`compose-material3`。
- **新增文件**：
  - 数据层：`core/repository/impl/SelectedRemoteMediator.kt`（`@OptIn(ExperimentalPagingApi)`）；`FeedItemDao` 增 `pagingSource(queryKey)`；`SelectedRepository` 增 `pagedEntries(query)` 并在 `SelectedRepositoryImpl` 实现。
  - `feature/selected/` 下：`SelectedViewModel.kt`、`SelectedFilter.kt`（分类 + 搜索态）、`SelectedScreen.kt`（浏览态 + 搜索态）、组件 `CategoryChipRow.kt`、`SearchHistoryView.kt`、`SelectedListContent.kt`（Paging 列表 + LoadState 页脚）。
- **修改文件**：
  - `navigation/AiHotNavHost.kt`：`SelectedRoute` 接 `SelectedScreen`，`onOpenDetail` 接 `DetailRoute`。
  - `feature/placeholder/PlaceholderScreen.kt`：移除 `SelectedPlaceholderScreen`（其余 Tab 占位保留）。
  - `core/repository/SelectedRepository.kt`、`impl/SelectedRepositoryImpl.kt`、`core/database/dao/FeedItemDao.kt`。
- **不在本次范围**（留给后续里程碑，避免越界）：
  - WebView 详情页（P0-8）：点击条目仅导航到 `DetailRoute` 占位。
  - 条目收藏按钮与收藏写入（P1-2）：卡片只导航，不挂收藏入口。
  - 全量池（`mode=all`）切换、`since` 时间筛选、搜索结果二次时间过滤（原型里的时间 chip）：P0-6 只做精选流 + 分类 + 搜索，时间维度留后续。
  - 字体大小联动（P0-7）、关注流（P0 关注 Tab）。
