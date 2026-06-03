## 1. Gradle 构建骨架

- [x] 1.1 创建 `settings.gradle.kts`（声明 `rootProject.name`、`pluginManagement`、`dependencyResolutionManagement` 与 `:app` module）
- [x] 1.2 创建根 `build.gradle.kts`（用 `plugins { ... apply false }` 声明 AGP / Kotlin / KSP / Hilt / Compose 插件）
- [x] 1.3 创建 `gradle/libs.versions.toml`，集中声明版本、库别名（Compose BOM、activity-compose、material3、core-ktx、lifecycle、Hilt）与插件别名
- [x] 1.4 创建 `gradle.properties`（开启 AndroidX、Jetifier 关、JVM args 等基础配置）
- [x] 1.5 生成 Gradle Wrapper（`gradlew`、`gradlew.bat`、`gradle/wrapper/gradle-wrapper.properties` 与 jar），版本与 AGP 兼容

## 2. app module 配置

- [x] 2.1 创建 `app/build.gradle.kts`：套用 application/kotlin/ksp/hilt/compose 插件，设置 `namespace`/`applicationId = com.aihot.app`、`minSdk=26`、`compileSdk=35`、`targetSdk=35`、`versionCode/versionName`，启用 `buildFeatures.compose`
- [x] 2.2 配置 Java 17 / `jvmTarget=17`；通过 catalog 引入 Compose BOM、material3、activity-compose、core-ktx、lifecycle-runtime-ktx，以及 Hilt（`hilt-android` + `ksp(hilt-compiler)`）
- [x] 2.3 创建 `app/src/main/AndroidManifest.xml`：声明 `application android:name=".AiHotApp"`、`MainActivity` 为 launcher、应用主题，启用 Edge-to-edge 所需配置
- [x] 2.4 添加基础资源：`app/src/main/res/values/strings.xml`（app_name、4 个 Tab 标签）、`themes.xml`（Material 3 主题）与启动图标占位

## 3. 应用入口与主题

- [x] 3.1 创建 `AiHotApp.kt`（`@HiltAndroidApp` 的 Application）
- [x] 3.2 在 `core/designsystem` 下创建 `AiHotTheme`（基于 Material 3 `MaterialTheme`，跟随系统深浅色，P0-1 用默认色板）
- [x] 3.3 创建 `MainActivity.kt`（`@AndroidEntryPoint`），`enableEdgeToEdge()` + `setContent { AiHotTheme { ... } }`

## 4. 底部 4 Tab 空壳

- [x] 4.1 定义 4 个 Tab 的元数据（标签 + 图标 + 序号；放在 `navigation` 包，如 `BottomNavItem`）
- [x] 4.2 用 `Scaffold` + `NavigationBar` + `rememberSaveable` 保存选中 index，`when(index)` 切换占位页（不引入 Navigation Compose，详见 design D3）
- [x] 4.3 创建 4 个空壳占位 Composable（日报 / 精选 / 关注 / 我的，各显示占位文本，可复用一个带标题参数的 PlaceholderScreen）

## 5. Git 初始化

- [x] 5.1 创建 Android 友好的 `.gitignore`（忽略 `build/`、`.gradle/`、`.idea/`、`local.properties`、`*.jks`/`*.keystore`、`.DS_Store` 等）
- [x] 5.2 `git init`（默认分支 `main`），确认 `local.properties`/签名/构建产物未被跟踪
- [x] 5.3 完成首次提交（Conventional Commits，例如 `chore(release): 初始化 Android 工程骨架`）

## 6. 验证

- [x] 6.1 运行 `./gradlew :app:assembleDebug`，确认 BUILD SUCCESSFUL 并产出 Debug APK
- [x] 6.2 安装并启动 App，确认底部展示「日报/精选/关注/我的」4 Tab、可切换、默认选中「日报」
- [x] 6.3 确认 Edge-to-edge 生效、深色模式跟随系统切换基础配色
- [x] 6.4 `git status` 确认无敏感文件被跟踪，工作区与首次提交一致
