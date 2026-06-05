## 1. 前置依赖与脚手架

- [x] 1.1 确认前置：data-layer 的 `SelectedRepository.loadPage`/`SelectedPage.nextCursor`/`FeedItemDao`/`CacheMetaDao` 与 `SettingsRepository`（`searchHistory` 读 + `addSearchHistory` + `clearSearchHistory`）均已可注入；`toQueryKey()` 不含 cursor 的语义保持不变（design Context / D1）
- [x] 1.2 Version Catalog（`gradle/libs.versions.toml`）新增 `paging = "3.3.6"`，登记 `androidx.paging:paging-runtime`、`androidx.paging:paging-compose`、`androidx.paging:paging-testing`，并新增 `androidx.room:room-paging`（version.ref `room`）；在 `app/build.gradle.kts` 加 `implementation`（runtime/compose/room-paging）与 `testImplementation`（paging-testing）（design D7）
- [x] 1.3 创建包 `feature/selected/`（页面/组件/筛选状态/ViewModel 归此包）

## 2. 数据层分页编排（修改 `repository` 能力）

- [x] 2.1 `FeedItemDao` 新增 `pagingSource(queryKey): PagingSource<Int, FeedItemEntity>`（`@Query` 按 `sortIndex ASC`，由 room-paging 生成），写简体中文 KDoc（spec：列表由 Room 支撑）
- [x] 2.2 新增 `SelectedRemoteMediator`（`@OptIn(ExperimentalPagingApi::class)`，注入 `SelectedRepository.loadPage` 入口 + `feedItemDao` + `cacheMetaDao` + 目标 `ItemQuery`）：`REFRESH`→`loadPage(cursor=null)`；`APPEND`→读 `cacheMetaDao.get(queryKey)?.nextCursor`，为空则 `endOfPaginationReached=true`，否则 `loadPage(cursor=nextCursor)`；`PREPEND`→`endOfPaginationReached=true`；`endOfPaginationReached = (page.nextCursor == null)`；异常→`MediatorResult.Error`（design D2）
- [x] 2.3 `SelectedRepository` 接口新增 `pagedEntries(query: ItemQuery): Flow<PagingData<AiHotEntry>>`（简体中文 KDoc 说明 Room-backed Pager + RemoteMediator、串行翻页、`hasNext=false` 停止）；`SelectedRepositoryImpl` 实现为 `Pager(config, remoteMediator = SelectedRemoteMediator(...), pagingSourceFactory = { feedItemDao.pagingSource(query.toQueryKey()) }).flow.map { it.map(FeedItemEntity::toAiHotEntry) }`（spec：SelectedRepository 精选分页编排）

## 3. UI 筛选状态与 ViewModel

- [x] 3.1 定义 `SelectedCategory`：label↔`AiHotCategory?` 的有序列表（全部→null、模型→AI_MODELS、产品→AI_PRODUCTS、行业→INDUSTRY、论文→PAPER、技巧→TIP），chip 与卡片分类文案共用（design D6；spec：分类映射）
- [x] 3.2 定义 `SelectedFilter(category: AiHotCategory?, isSearching: Boolean, committedQuery: String)`（简体中文 KDoc），并实现 `buildQueryOrNull(filter): ItemQuery?`——浏览态→按分类；搜索态且 `committedQuery.trim().length>=2`→带 `q`；搜索态不足 2 字符→`null`（design D3）
- [x] 3.3 实现 `SelectedViewModel`（`@HiltViewModel`，注入 `SelectedRepository` + `SettingsRepository`）：暴露 `filter`、`queryInput`、`searchHistory` 的 `StateFlow`，与 `pagingItems = filter.flatMapLatest { buildQueryOrNull(it)?.let(repo::pagedEntries) ?: flowOf(PagingData.empty()) }.cachedIn(viewModelScope)`（spec：query key 重建、2 字符门槛）
- [x] 3.4 实现事件：`selectCategory`、`enterSearch`/`exitSearch`、`onQueryInputChange`（仅改文本不发网络）、`submitSearch`（trim≥2 才写 `committedQuery` 并 `settings.addSearchHistory`）、`pickHistory`（回填并按提交处理）、`clearHistory`（`settings.clearSearchHistory`）（design D3/D4；spec：历史搜索、≥2 带 q）

## 4. UI 组件与页面

- [x] 4.1 `CategoryChipRow`：横向可滚动的分类 `AiHotFilterChip` 行，选中态受控、点击上抛 `AiHotCategory?`（简体中文 KDoc）（spec：分类 chip）
- [x] 4.2 `SearchHistoryView`：历史搜索标题 + 清除入口 + 历史词 chip（点击回填）；无历史展示「暂无历史搜索」（spec：历史搜索回填与清空）
- [x] 4.3 `SelectedListContent`：`items.collectAsLazyPagingItems()` + `LazyColumn`，条目 `key = entryKey`，私有 `SelectedEntryCard` 把 `AiHotEntry` 映射进 `AiHotNewsCard`（含 `publishedAt` 时间格式化、分类 label）；按 `loadState` 渲染——首屏加载态、首屏空态（浏览「暂无内容」/搜索「未找到相关资讯」）、首屏错误重试（`items.retry()`）、底部翻页 loading / 翻页失败重试 / 到底不显示（design D5；spec：Paging 四态、空态、点击进入详情）
- [x] 4.4 `SelectedScreen`：单页双模式（由 `filter.isSearching` 决定）——浏览态 `Scaffold` + `AiHotTopAppBar`(「精选」) + 搜索框(点击进搜索) + `CategoryChipRow` + `SelectedListContent`；搜索态 输入栏(返回/输入/清除) + (`committedQuery<2`→`SearchHistoryView`，否则→`SelectedListContent`)；用 `collectAsStateWithLifecycle` 收集 state；条目点击 / 进入详情经 `onOpenDetail(entryKey)` 上抛，不持有 `NavController`（spec：默认全部分类、搜索模式、条目点击）

## 5. 导航接线

- [x] 5.1 `AiHotNavHost` 的 `SelectedRoute` 改为 `hiltViewModel<SelectedViewModel>()` + `SelectedScreen(...)`，`onOpenDetail` 接 `navController.navigate(DetailRoute.createRoute(entryKey))`（design D7）
- [x] 5.2 移除 `SelectedPlaceholderScreen` 及因此变孤立的私有 helper / 未用 import（其余 Tab 占位保留）

## 6. 测试

- [x] 6.1 数据层 Paging 单测（Room in-memory + MockEngine 或假 `loadPage`）：REFRESH 用 cursor=null 落地缓存；APPEND 用上一页 `nextCursor` 串行加载；`nextCursor==null` 时 `endOfPaginationReached` 停止翻页；不同 `queryKey` 各自独立分页（spec：SelectedRepository 精选分页编排四个 Scenario）
- [x] 6.2 `SelectedViewModel` 单测：默认浏览态 `category=null`；切换分类改变 `buildQueryOrNull` 的 slug；搜索态 `committedQuery<2`→`buildQueryOrNull` 返回 `null`（不建 Pager / 不发请求）且暴露历史；`committedQuery>=2`→带 `q` 且调用 `addSearchHistory`；`clearHistory` 调 `clearSearchHistory`（spec：query key 重建、2 字符门槛、历史搜索）
- [x] 6.3 Compose UI Test：浏览态显分类 chip 与列表；点搜索框进搜索态；空输入显历史搜索（点击回填）；`refresh` 空结果显空态；`append` 失败显底部重试；点击条目触发带 `entryKey` 的回调（spec：分类 chip、搜索模式、空态、LoadState、点击详情）

## 7. 验证与收尾

- [x] 7.1 `./gradlew :app:detekt` 通过（新增 public 类/函数 KDoc 关卡）
- [x] 7.2 `./gradlew :app:testDebugUnitTest` 通过
- [x] 7.3 `./gradlew :app:assembleDebug` 通过
- [x] 7.4 设备/模拟器手测：分类切换刷新、翻页到底停止、搜索 <2 显历史 / ≥2 出结果 / 空结果空态、翻页失败重试、点击进入详情占位；截图浅色/深色（PR 附）
