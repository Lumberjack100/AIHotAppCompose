## ADDED Requirements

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

### Requirement: 底部 4 Tab 空壳导航

主界面 SHALL 提供底部导航，包含「日报」「精选」「关注」「我的」四个 Tab，每个 Tab 对应一个空壳占位页面；P0-1 阶段页面内容可为占位文本。

#### Scenario: 启动后展示四个 Tab

- **WHEN** 应用启动完成
- **THEN** 底部导航栏展示「日报」「精选」「关注」「我的」四个 Tab，默认选中「日报」并显示其占位页

#### Scenario: 切换 Tab

- **WHEN** 用户点击底部导航中的某个 Tab
- **THEN** 主内容区切换到对应 Tab 的占位页面，且被点击的 Tab 呈现选中态

### Requirement: Edge-to-edge 与 Material 3 主题

应用 SHALL 启用 Edge-to-edge 显示，并使用基于 Material 3 的 `AiHotTheme`；P0-1 阶段主题可使用 Material 3 默认色板，跟随系统深浅色。

#### Scenario: 内容延伸至系统栏区域

- **WHEN** 应用启动
- **THEN** 界面以 Edge-to-edge 方式绘制，内容延伸到状态栏与导航栏区域，并通过 Material 3 主题渲染

#### Scenario: 跟随系统深浅色

- **WHEN** 系统处于深色模式
- **THEN** 应用使用 Material 3 深色配色渲染基础界面
