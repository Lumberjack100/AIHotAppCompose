## ADDED Requirements

### Requirement: Gradle Version Catalog 统一依赖管理

构建配置 SHALL 使用 `gradle/libs.versions.toml`（Version Catalog）集中管理依赖与插件版本，Compose 依赖 SHALL 通过 Compose BOM 对齐版本，Room/注解处理 SHALL 使用 KSP（不使用 KAPT）。

#### Scenario: 依赖版本集中声明

- **WHEN** 需要新增或升级第三方依赖
- **THEN** 该依赖的版本在 `gradle/libs.versions.toml` 中声明，模块构建脚本通过 catalog 别名引用，不在脚本中硬编码版本号

#### Scenario: 注解处理使用 KSP

- **WHEN** 配置 Hilt 等需要注解处理的依赖
- **THEN** 使用 KSP 插件进行注解处理，构建脚本中不出现 KAPT

### Requirement: Git 版本控制初始化与安全红线

仓库 SHALL 初始化为 Git 仓库，并提供 Android 友好的 `.gitignore`，确保敏感文件与构建产物不被纳入版本控制。

#### Scenario: 仓库完成初始化并首次提交

- **WHEN** 执行项目初始化
- **THEN** 仓库成为有效的 Git 仓库（存在 `.git`），并完成一次包含工程骨架的初始提交

#### Scenario: 敏感文件与构建产物被忽略

- **WHEN** 检查 `.gitignore` 与待提交内容
- **THEN** `local.properties`、签名文件（如 `*.jks`/`*.keystore`）、`.gradle/`、`build/`、`.idea/` 等被忽略，不会出现在 Git 跟踪列表中
