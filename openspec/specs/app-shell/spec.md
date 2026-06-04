## Requirements

### Requirement: Debug 包可构建

工程 SHALL 能通过 `./gradlew :app:assembleDebug` 成功构建出 Debug APK，作为整个项目的可编译基线。

#### Scenario: 执行 assembleDebug 构建成功

- **WHEN** 在已配置 Android SDK 的环境执行 `./gradlew :app:assembleDebug`
- **THEN** 构建以 BUILD SUCCESSFUL 结束，并在 `app/build/outputs/apk/debug/` 下产出 Debug APK

### Requirement: 单 Activity Compose 应用可启动

应用 SHALL 以单 Activity + Jetpack Compose 的方式启动，入口 Activity 为 `MainActivity`，Application 为标注 `@HiltAndroidApp` 的 `AiHotApp`，`namespace` 与 `applicationId` 为 `com.aihot.app`。

#### Scenario: 安装后可正常启动

- **WHEN** 用户在设备上安装并打开 Debug APK
- **THEN** 应用启动进入 `MainActivity` 承载的 Compose 界面，不发生崩溃

### Requirement: Edge-to-edge 与 Material 3 主题

应用 SHALL 启用 Edge-to-edge 显示，并全局套用 `design-system` 提供的品牌主题 `AiHotTheme`（不再使用 Material 3 默认色板），跟随系统深浅色。

#### Scenario: 内容延伸至系统栏区域

- **WHEN** 应用启动
- **THEN** 界面以 Edge-to-edge 方式绘制，内容延伸到状态栏与导航栏区域，并通过 `AiHotTheme` 渲染

#### Scenario: 跟随系统深浅色切换品牌色

- **WHEN** 系统处于深色模式
- **THEN** 应用使用 `AiHotTheme` 的品牌深色配色渲染基础界面，浅色模式则使用品牌浅色配色

### Requirement: 底部导航与 Tab 返回栈

主界面 SHALL 使用 Navigation Compose 的 `NavHost` 承载底部导航的四个 Tab（日报 / 精选 / 关注 / 我的），默认选中「日报」。切换 Tab 时 SHALL 通过 `saveState` / `restoreState` 保留各 Tab 自身的返回栈，并以 `launchSingleTop` 配合 `popUpTo(起始目的地)` 避免返回栈重复堆叠。

#### Scenario: 启动展示四个 Tab 且默认选中日报

- **WHEN** 应用启动完成
- **THEN** 底部导航展示「日报 / 精选 / 关注 / 我的」四个 Tab，默认选中「日报」并显示其页面

#### Scenario: 切换 Tab 更新内容与选中态

- **WHEN** 用户点击底部导航中的某个 Tab
- **THEN** 主内容区切换到对应 Tab 的页面，且被点击的 Tab 呈现选中态

#### Scenario: 切走再切回保留 Tab 返回栈

- **WHEN** 用户在「日报」Tab 内导航进入详情页，切换到「精选」Tab，再切回「日报」Tab
- **THEN** 「日报」Tab 仍停留在此前的详情页（返回栈被保留），而非重置回 Tab 根

### Requirement: 页面路由可达性

应用 SHALL 在 `NavHost` 中定义并注册八个路由：`DailyRoute`、`SelectedRoute`、`FollowRoute`、`MineRoute`、`DetailRoute`、`ArchiveRoute`、`FavoritesRoute`、`AboutRoute`，每个路由 SHALL 可被导航到达（P0-2 阶段目标页内容可为占位）；从子页面 SHALL 能通过系统返回键回到来源页。

#### Scenario: 导航进入详情路由并可返回

- **WHEN** 从某内容页触发导航到 `DetailRoute`
- **THEN** 进入详情目的地，按系统返回键回到触发导航的来源页

#### Scenario: 我的 Tab 可达收藏与关于路由

- **WHEN** 从「我的」页面触发导航到 `FavoritesRoute` 或 `AboutRoute`
- **THEN** 进入对应（占位）目的地，且可返回「我的」页面

#### Scenario: 归档路由可达

- **WHEN** 触发导航到 `ArchiveRoute`
- **THEN** 进入归档（占位）目的地，且可返回来源页
