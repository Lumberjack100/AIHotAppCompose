## Why

当前仓库只有需求/设计文档，没有任何可编译的 Android 工程骨架，开发计划的所有后续里程碑（网络层、Room、各 Tab）都无法落地。开发计划 P0-1 要求先建立可编译、可安装、可启动的工程骨架，并把仓库纳入 Git 版本管理，作为整个项目的实现起点。

## What Changes

- 新增 Gradle 构建骨架：`settings.gradle.kts`、根 `build.gradle.kts`、`gradle/libs.versions.toml`（Version Catalog）、`app/build.gradle.kts`、`gradle.properties` 与 Gradle Wrapper。
- 配置 Kotlin、Android Application、Jetpack Compose（BOM）、KSP、Hilt 插件与基础依赖。
- 设置 `namespace`/`applicationId` 为 `com.aihot.app`，并确定 `minSdk`/`targetSdk`/`compileSdk`。
- 新增单 Activity 入口 `MainActivity` 与 `AiHotApp`（`@HiltAndroidApp`），启用 Edge-to-edge 与 Material 3 Theme。
- 新增底部导航 4 Tab（日报 / 精选 / 关注 / 我的）的**空壳页面**，可切换。
- 初始化 Git 仓库：`git init`、新增 Android 友好的 `.gitignore`，确保 `local.properties`、签名文件、构建产物被忽略，并完成首次提交。

## Capabilities

### New Capabilities
- `app-shell`: 可编译、可安装、可启动的单 Activity + Jetpack Compose 应用骨架，包含底部 4 Tab 空壳导航、Edge-to-edge 与 Material 3 主题；`./gradlew :app:assembleDebug` 可成功构建。
- `project-tooling`: 项目构建工具链与版本管理基线——Gradle Version Catalog 依赖管理（含 KSP/Hilt/Compose BOM）以及 Git 版本控制初始化（含 `.gitignore` 安全红线）。

### Modified Capabilities
<!-- 无既有 spec，首个变更，留空 -->

## Impact

- **新增文件**：Gradle 构建脚本与 Wrapper、`app/src/main/AndroidManifest.xml`、`MainActivity.kt`、`AiHotApp.kt`、底部导航与空壳页面、基础 Theme、`.gitignore`。
- **依赖**：引入 Kotlin、AGP、Compose BOM、Hilt、KSP（仅插件与基础库；网络/Room/Paging 等留待 P0-3 起按里程碑接入，避免一次性引入未用依赖）。
- **工具链**：需要本机具备 Android SDK 与对应 JDK；构建命令以 `./gradlew :app:assembleDebug` 为准。
- **版本控制**：仓库由「非 git」变为已初始化的 git 仓库，后续遵循 CLAUDE.md 的 Conventional Commits 与安全红线。
- **不在本次范围**：主题色板/字体缩放细化、通用组件、真实路由与返回栈打磨（P0-2），以及网络、数据、各 Tab 业务逻辑（P0-3 起）。
