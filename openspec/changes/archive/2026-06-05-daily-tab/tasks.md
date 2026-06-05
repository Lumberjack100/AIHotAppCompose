## 1. 前置依赖与脚手架

- [x] 1.1 确认前置：data-layer（P0-4）已实现并冻结 `DailyRepository` 接口与日报领域模型（`DailyReport`/`DailySection`/`DailyResult` 含 `fallback` 标记），可被注入；若签名与 design D2 不一致，以 data-layer 为准并记录差异
  - 差异记录：现有 data-layer 已有 `DailyRepository`/`DailyResult` 与 Hilt 绑定，但成功态原本只暴露扁平 `entries`，也没有独立缓存读取入口；本次以现有实现为准，最小补充 `DailySection` 与 `getCachedDaily(today)`，让 UI 能保留版块并真正缓存优先回显。
- [x] 1.2 Version Catalog（`gradle/libs.versions.toml`）新增 `androidx.lifecycle:lifecycle-runtime-compose`（版本对齐既有 `lifecycleRuntimeKtx`），并在 `app/build.gradle.kts` 加 `implementation`
- [x] 1.3 创建包 `feature/daily/`（页面/组件/状态/ViewModel 归此包）

## 2. UI 状态与 ViewModel

- [x] 2.1 定义 `DailyUiState` 密封类型：`Loading`、`Content`、`Fallback`、`Empty`、`Error`；`Content`/`Fallback` 携带日报内容（日期 + 有序版块）与 `isRefreshing`，`Fallback` 额外带回落日期，`Empty`/`Error` 携带文案（写简体中文 KDoc）
- [x] 2.2 实现 `DailyViewModel`（`@HiltViewModel`，注入 `DailyRepository`）：缓存优先回显——进入时有缓存先发 `Content`/`Fallback`，否则 `Loading`；调刷新入口按 `DailyResult` 更新为 `Content`/`Fallback`/`Empty`/`Error`，以 `StateFlow<DailyUiState>` 暴露（对应 spec：五态状态机、缓存优先回显）
- [x] 2.3 实现事件：`refresh()`（空态/下拉/重试复用）置 `isRefreshing` 并重新请求；网络失败时——无缓存→`Error`，有缓存→保留旧内容 + 一次性失败消息（对应 spec：下拉刷新、空/错态）
- [x] 2.4 版块映射：把日报版块按固定分类顺序（模型→产品→行业动态→论文研究→技巧与观点）归位，缺失分类不产出空版块，未知 label 追加末尾（对应 spec：5 版块卡片渲染）

## 3. UI 组件与页面

- [x] 3.1 `DailySectionCard`：渲染版块标题 + 其下条目（复用 `AiHotNewsCard`），条目点击上抛 `entryKey`（写简体中文 KDoc）
- [x] 3.2 `FallbackBanner`：昨日回落提示横幅，文案表明「今日日报尚未生成、当前是昨日日报」并展示回落日期（对应 spec：昨日回落提示）
- [x] 3.3 `SkeletonDigest`：静态加载骨架（日期条 + 版块/卡片占位），**无 shimmer 动画**（对应 spec：加载骨架）
- [x] 3.4 `DailyScreen`：`Scaffold` + `AiHotTopAppBar`（标题「日报」+ 日历 `IconButton`）+ `SnackbarHost`；按 `DailyUiState` 分发——`Loading`→`SkeletonDigest`，`Content`/`Fallback`→日期标签 + 5 版块（`Fallback` 顶部加 `FallbackBanner`），`Empty`/`Error`→`AiHotStateView`；用 `collectAsStateWithLifecycle` 收集 state（对应 spec：五态、条目点击、顶栏日历入口）
- [x] 3.5 在 `DailyScreen` 的内容态接入下拉刷新：material3 1.2.0 `rememberPullToRefreshState` + `PullToRefreshContainer` + `Modifier.nestedScroll`，`@OptIn(ExperimentalMaterial3Api::class)`，由 `isRefreshing` 驱动起止（对应 spec：下拉刷新；design D3）
- [x] 3.6 顶栏日历图标与条目点击经回调上抛（`onOpenArchive`、`onOpenDetail(entryKey)`），页面不持有 `NavController`

## 4. 导航接线

- [x] 4.1 `AiHotNavHost` 的 `DailyRoute` 改为 `hiltViewModel<DailyViewModel>()` + `DailyScreen(...)`，把 `onOpenDetail`/`onOpenArchive` 接到既有 `navController.navigate(DetailRoute.createRoute(entryKey))` / `ArchiveRoute`
- [x] 4.2 移除 `DailyPlaceholderScreen` 及因此变孤立的私有 helper / 未用 import（其余 Tab 占位保留）

## 5. 测试

- [x] 5.1 `DailyViewModel` 单测：缓存优先回显、`fallback=true`→`Fallback`、`fallback=false`→`Content`、无数据→`Empty`、无缓存异常→`Error`、有缓存刷新失败→保留内容 + 失败消息
- [x] 5.2 版块排序单测：固定 5 分类顺序、缺失分类不占位、未知 label 追加末尾
- [x] 5.3 Compose UI Test：`Loading` 显骨架、`Content`/`Fallback` 渲染版块与回落横幅、`Empty`/`Error` 显刷新/重试按钮、点击条目触发带 `entryKey` 的回调、下拉刷新触发 `refresh`

## 6. 验证与收尾

- [x] 6.1 `./gradlew :app:detekt` 通过（新增 public 类/函数 KDoc 关卡）
- [x] 6.2 `./gradlew :app:testDebugUnitTest` 通过
- [x] 6.3 `./gradlew :app:assembleDebug` 通过
- [x] 6.4 设备/模拟器手测：五态、404 昨日回落提示、下拉刷新更新缓存；截图浅色/深色（PR 附）
