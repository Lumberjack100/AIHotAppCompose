## Why

P0-1 只搭起了可编译可启动的骨架：导航是 `when(index)` 切换的占位页，主题用 Material 3 默认紫色色板，没有任何可复用组件。后续每个 Tab（日报 / 精选 / 我的 / 详情）都要落在统一的路由、主题与卡片/状态组件之上，因此 P0-2 必须先把「设计系统」与「导航」这两块地基铺好，否则各 Tab 会各自造轮子、风格与返回栈互相打架。

## What Changes

- **导航升级**：用 Navigation Compose 的 `NavHost` 替换 P0-1 的本地 `when(index)` 切换；底部 4 Tab（日报 / 精选 / 关注 / 我的）通过 `saveState`/`restoreState`/`launchSingleTop`/`popUpTo(startDestination)` 切换并各自保留返回栈。
- **路由定义**：定义 8 个路由 `DailyRoute`、`SelectedRoute`、`FollowRoute`、`MineRoute`、`DetailRoute`、`ArchiveRoute`、`FavoritesRoute`、`AboutRoute`（P0-2 仅打通可达性，目标页内容沿用占位）。
- **品牌主题**：`AiHotTheme` 从默认色板升级为品牌色板（以原型 `tokens.jsx` 的「天蓝 #0EA5E9」为种子），定义浅色/深色 `ColorScheme` 与基于 `sp` 的 `Typography`（天然跟随系统字体缩放），跟随系统深浅色切换。
- **通用组件**：抽取 `AiHotTopAppBar`、`AiHotNewsCard`、`AiHotStateView`、`AiHotFilterChip`、`AiHotBottomSheet` 五个 Composable，全部用 Material 3 原生组件实现，不依赖原型 HTML/JSX。
- 移除/替换 P0-1 遗留的 `feature/placeholder/PlaceholderScreen` 直挂方式与 `MainActivity` 内的本地导航状态（由 `navigation` 包统一承载）。

## Capabilities

### New Capabilities
- `design-system`: 品牌化的 Material 3 主题（`AiHotTheme`：色板、排印、字体缩放、深浅色）与一套可复用 UI 组件（顶栏、资讯卡片、状态视图、筛选 chip、底部弹层），作为各 feature Tab 的视觉与交互基线。

### Modified Capabilities
- `app-shell`: 导航从「P0-1 空壳 `when` 切换」升级为「Navigation Compose 路由 + 各 Tab 返回栈」，并新增 8 个路由的可达性；主题要求从「Material 3 默认色板」收敛为引用 `design-system` 的品牌主题。

## Impact

- **修改文件**：`MainActivity.kt`（移除本地导航状态，挂载 `NavHost`）、`core/designsystem/AiHotTheme.kt`（品牌色板 + Typography）。
- **新增文件**：`navigation/`（路由定义、`AiHotNavHost`、底部导航项与目的地映射）、`core/designsystem/`（`Color.kt`/`Type.kt` 与五个组件文件）、`feature/*` 下各路由的占位 Screen（替换单一 `PlaceholderScreen`）。
- **依赖**：新增 `androidx.navigation:navigation-compose` 与 `androidx.hilt:hilt-navigation-compose`（仅 P0-2 所需，统一进 Version Catalog）；Material Icons Extended 视组件图标需要按需引入。
- **测试**：新增 Compose UI Test 覆盖底部导航 4 Tab 切换与返回栈、深色模式色彩切换；组件以预览 + 基础交互测试为主。
- **不在本次范围**：`AiHotNewsCard` 暂用显式展示参数（不耦合 P0-4 才定义的 `AiHotEntry` 领域模型）；真实数据请求、Paging、搜索、收藏等业务逻辑均留待 P0-3 起的里程碑；用户可调字体缩放档位属设置项（后续 DataStore 里程碑），P0-2 只保证跟随系统缩放。
