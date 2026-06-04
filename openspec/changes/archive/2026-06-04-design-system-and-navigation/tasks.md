## 1. 依赖与构建配置

- [x] 1.1 在 `gradle/libs.versions.toml` 声明 `androidx.navigation:navigation-compose` 与 `androidx.hilt:hilt-navigation-compose` 的版本与库别名（跟随 Compose BOM/AGP 选稳定组合）
- [x] 1.2 在 `app/build.gradle.kts` 通过 catalog 别名引入上述依赖；确认 `:app:assembleDebug` 仍构建成功

## 2. 设计系统：主题（D3）

- [x] 2.1 新增 `core/designsystem/Color.kt`：以品牌主色 `#0EA5E9` 为种子，按 `tokens.jsx` 浅/深色角色定义 `lightColorScheme()`/`darkColorScheme()` 的 primary/onPrimary/primaryContainer/surface/onSurface 等色值常量
- [x] 2.2 新增 `core/designsystem/Type.kt`：用 `sp` 定义 `Typography`（titleLarge≈20、titleMedium≈16、bodyMedium≈14、labelSmall≈12 等，参照 `tokens.jsx` 近似映射）
- [x] 2.3 改写 `core/designsystem/AiHotTheme.kt`：套用品牌 `ColorScheme` 与 `Typography`，跟随系统深浅色，不启用动态取色；保留 `darkTheme` 入参
- [x] 2.4 为主题写 KDoc，说明品牌主色来源、为何不启用 Material You、字体缩放跟随系统的原理

## 3. 设计系统：通用组件（D4、D5）

- [x] 3.1 `AiHotTopAppBar`：Material 3 顶栏，入参标题 + 可选返回回调 + 可选动作槽（无状态受控）
- [x] 3.2 `AiHotNewsCard`：以显式展示参数（标题/摘要/来源/时间/分类 + `onClick`）渲染卡片，**不引用** `core/model`；如需聚合参数仅用设计系统内的轻量 UI 数据类
- [x] 3.3 `AiHotStateView`：用密封状态承载 Loading/Empty/Error 三态，提供 `onRefresh`/`onRetry` 回调（加载=骨架/进度，空=刷新入口，错误=重试入口）
- [x] 3.4 `AiHotFilterChip`：基于 M3 `FilterChip`，受控 `selected` + 选中回调，体现选中视觉
- [x] 3.5 `AiHotBottomSheet`：基于 M3 `ModalBottomSheet`，受控显隐 + 关闭回调
- [x] 3.6 为每个组件补 `@Preview`（浅/深色各一）与 KDoc（用途、参数、调用约束）

## 4. 导航：路由与 NavHost（D1、D2）

- [x] 4.1 在 `navigation` 包定义 8 个路由常量：`DailyRoute`/`SelectedRoute`/`FollowRoute`/`MineRoute`/`DetailRoute`（预留 `entryKey` 参数位）/`ArchiveRoute`/`FavoritesRoute`/`AboutRoute`
- [x] 4.2 扩展 `BottomNavItem`：补充每个 Tab → 起始路由的映射（沿用现有 4 Tab 标签与图标）
- [x] 4.3 新增 `AiHotNavHost`：注册 8 个目的地；Tab 切换用 `popUpTo(startDestination){saveState=true}` + `launchSingleTop` + `restoreState` 保留各 Tab 返回栈
- [x] 4.4 为 NavHost/路由写注释，说明 saveState/restoreState 的返回栈语义与 Detail 参数位预留原因

## 5. 接入主界面与清理 P0-1 遗留（D6）

- [x] 5.1 改写 `MainActivity` 的 `AiHotMainScreen`：移除本地 `rememberSaveable` index + `when` 切换，改为 `Scaffold` + `NavigationBar` + `AiHotNavHost`，底栏选中态由当前 back stack entry 推导
- [x] 5.2 为 8 个路由各提供占位 Screen（可共用一个带标题的占位 Composable，挂载到对应目的地）；在内容占位页放置可触发 `DetailRoute`/`FavoritesRoute`/`AboutRoute`/`ArchiveRoute` 导航的入口，便于验证可达性
- [x] 5.3 移除因本次改造而孤立的 `feature/placeholder` 旧直挂用法及未用导入（仅清理本次产生的孤立代码）

## 6. 测试与验证

- [x] 6.1 Compose UI Test：启动默认选中「日报」；点击各 Tab 切换内容与选中态
- [x] 6.2 Compose UI Test：在「日报」进入详情→切到「精选」→切回「日报」仍停留详情页（返回栈保留）
- [x] 6.3 Compose UI Test：`DetailRoute`/`FavoritesRoute`/`AboutRoute`/`ArchiveRoute` 可达且可返回
- [x] 6.4 主题验证：浅色 `primary` 为品牌天蓝（非默认紫）；深色跟随系统切换；大字号下文本随之放大不崩
- [x] 6.5 运行 `./gradlew :app:testDebugUnitTest` 与 `:app:assembleDebug`，确认通过；按 `AGENTS.md` 规范补充界面截图（浅/深色）
