## Context

仓库当前只有文档（`docs/`、`openspec/`、`CLAUDE.md`），没有任何 Android 工程文件，且不是 Git 仓库。本变更落地开发计划 P0-1：建立可编译/可安装/可启动的工程骨架，并初始化 Git。

约束来源：

- `CLAUDE.md` / 开发计划：单 `app` module、按 package 分层、Compose + Material 3、KSP（不用 KAPT）、Version Catalog + Compose BOM、`namespace`/`applicationId` 为 `com.aihot.app`。
- YAGNI：只引入 P0-1 所需依赖；网络/Room/Paging/WorkManager 等留到对应里程碑。
- 安全红线：`local.properties`、签名文件不得入库。

P0-1 的可观察成功标准只有两条：`./gradlew :app:assembleDebug` 成功，且启动后显示底部 4 Tab 空壳。

## Goals / Non-Goals

**Goals:**

- 建立 Gradle/Kotlin/AGP/Compose/KSP/Hilt 构建骨架与 Wrapper。
- 单 Activity（`MainActivity`）+ `@HiltAndroidApp` 的 `AiHotApp`，启用 Edge-to-edge 与 Material 3 `AiHotTheme`。
- 底部 4 Tab 空壳页面，可切换。
- 初始化 Git，提供 Android `.gitignore`，完成首次提交。

**Non-Goals:**

- 不做真实路由/返回栈、主题色板与字体缩放细化、通用组件抽取（P0-2）。
- 不引入 Ktor/Room/DataStore/Paging/Coil/WorkManager/Glance 依赖（P0-3 起按需）。
- 不做任何业务数据请求。

## Decisions

### D1：SDK 与语言版本

- `minSdk = 26`：覆盖绝大多数在用设备，且避免过多旧版本兼容代码；与计划中「Android 13+ 通知权限」兼容（运行时按版本判断）。
- `compileSdk = 35` / `targetSdk = 35`（Android 15）：稳定且广泛可用；targetSdk 35 默认强制 Edge-to-edge，与本变更目标一致。
- JDK 17、`jvmTarget = 17`：满足近版本 AGP 要求。
- **备选**：minSdk 24（覆盖更广但需更多兼容分支）；compileSdk 36（Android 16，工具链可用性视本机 SDK 而定）。这些可在 apply 时按本机环境与产品意愿调整，不影响骨架结构。

### D2：版本管理用 Version Catalog + Compose BOM

- 所有版本集中在 `gradle/libs.versions.toml`，Compose 依赖由 BOM 对齐。
- 注解处理统一走 KSP（Hilt 用 `ksp` 接 `hilt-compiler`），不引入 KAPT。
- **理由**：与 CLAUDE.md 硬约束一致；KSP 比 KAPT 构建更快。

### D3：P0-1 不引入 Navigation Compose，底部导航用本地状态

- 用 `Scaffold` + `NavigationBar` + `rememberSaveable` 保存当前 Tab index，`when(selectedTab)` 切换 4 个占位 Composable。
- **备选**：直接引入 Navigation Compose 建 NavHost。**否决理由**：P0-2 才是「设计系统与导航」，P0-1 仅需「能切换的空壳」。提前引入会把路由设计前置，违反 YAGNI；本地状态实现简单、易于在 P0-2 平滑替换为 NavHost。

### D4：Hilt 接线最小化

- 应用类 `AiHotApp` 标注 `@HiltAndroidApp`，`MainActivity` 标注 `@AndroidEntryPoint`，在 `AndroidManifest` 注册 `android:name=".AiHotApp"`。
- P0-1 不定义任何业务 `@Module`/绑定——仅打通 Hilt 接线，确保后续里程碑可直接注入。
- **理由**：计划要求 P0-1 配置 Hilt；提前打通可避免后续返工，且成本极低。

### D5：Git 初始化策略

- `git init` 默认分支 `main`；`.gitignore` 采用 Android 标准模板（`build/`、`.gradle/`、`.idea/`、`local.properties`、`*.jks`/`*.keystore`、`.DS_Store` 等）。
- Gradle Wrapper（`gradlew`、`gradlew.bat`、`gradle/wrapper/*`）纳入版本控制。
- 首次提交信息遵循 Conventional Commits：`chore(release): 初始化 Android 工程骨架`（scope 可调）。
- **注意**：`.DS_Store` 与既有 `docs/`、`openspec/` 一并纳入首次提交（文档已存在于工作区），但 `.DS_Store` 写入 `.gitignore` 后不再跟踪新增。

## Risks / Trade-offs

- **本机缺少匹配的 Android SDK/构建工具** → 在 apply 阶段先 `sdkmanager`/Android Studio 确认 compileSdk 对应平台已安装；`assembleDebug` 失败时据日志调整 `compileSdk`。
- **AGP/Kotlin/Compose 三者版本不匹配导致构建失败** → 以官方稳定组合为准，版本集中在 catalog，一处修正；Compose Compiler 用与 Kotlin 对应的 `org.jetbrains.kotlin.plugin.compose` 插件。
- **minSdk/targetSdk 选择影响后续兼容代码量** → 已在 D1 给出默认与备选，结构不依赖具体数值，调整成本低。
- **D3 本地状态导航与 P0-2 NavHost 的迁移成本** → 占位页面无状态、无返回栈逻辑，替换为 NavHost 时仅改 `MainActivity` 内的导航容器，风险低。

## Open Questions

- minSdk / compileSdk / targetSdk 是否采用 D1 默认值（26 / 35 / 35）？若产品对低端机覆盖或最新平台特性有特定要求，可在 apply 前指定覆盖。
- Git 是否需要配置远端（remote）。本变更只做本地初始化与首次提交，推送远端不在范围内。
