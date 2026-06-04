## Context

P0-1 已交付可编译/可启动的骨架：`MainActivity` 用 `rememberSaveable` 的 index + `when` 切换 4 个 `PlaceholderScreen`，`AiHotTheme` 用 Material 3 默认色板（`lightColorScheme()`/`darkColorScheme()`），无任何可复用组件。P0-1 的 design D3 已明确「本地状态导航是临时方案，P0-2 平滑替换为 NavHost」。

本变更落地开发计划 P0-2：建立品牌设计系统与真实导航。约束来源：

- `AGENTS.md` / 开发计划：单 `app` module 按 package 分层；导航用 **Navigation Compose**（不自研导航框架）；三层模型分离；YAGNI（只做当前里程碑所需）。
- 原型 `docs/原型图/tokens.jsx`：品牌主色为「天蓝 #0EA5E9」，并给出浅/深色 M3 tonal 角色与一套 sp 字号 scale。
- P0-2 可观察成功标准：四 Tab 可切换并保持基础返回栈；页面用 Compose 原生组件（不挂原型 HTML）；深色跟随系统正常切换。

关键张力：`AiHotNewsCard` 的「正统」入参是统一领域模型 `AiHotEntry`，但该模型由 **P0-4** 定义。P0-2 不能为了一个卡片提前把领域模型前置（违反 YAGNI 与里程碑边界）。

## Goals / Non-Goals

**Goals:**

- 用 Navigation Compose 的 `NavHost` 替换本地 `when` 切换，4 Tab 通过 `saveState`/`restoreState` 各自保留返回栈。
- 定义并注册 8 个路由（Daily/Selected/Follow/Mine/Detail/Archive/Favorites/About），P0-2 目标页可为占位但必须可达、可返回。
- `AiHotTheme` 升级为品牌色板（天蓝种子）+ 基于 `sp` 的 `Typography`，跟随系统深浅色与字体缩放。
- 抽取 5 个 Material 3 原生通用组件，提供 `@Preview` 便于后续里程碑直接复用。

**Non-Goals:**

- 不定义 `AiHotEntry` 等领域模型（P0-4）；`AiHotNewsCard` 暂用显式展示参数。
- 不接入真实数据、Paging、搜索、收藏、下拉刷新等业务逻辑（P0-3 起）。
- 不做用户可调字体缩放档位 / 强调色切换 / 动态取色（Material You）等设置项（后续 DataStore 里程碑）；P0-2 仅保证跟随系统缩放与深浅色。
- 不做多 module 拆分。

## Decisions

### D1：导航用单一 `NavHost` + 顶层 Tab 目的地（不引入嵌套图）

- 一个 `AiHotNavHost`，4 个 Tab 为顶层目的地，Detail/Archive/Favorites/About 为可从任意来源进入的目的地。
- Tab 切换用 Navigation Compose 官方推荐写法：`navigate(route) { popUpTo(graph.startDestinationId){ saveState = true }; launchSingleTop = true; restoreState = true }`，从而「各 Tab 保留自身返回栈」。
- **备选**：每个 Tab 一个嵌套 `navigation` 子图（multiple back stacks 的进阶形态）。**否决理由**：P0-2 目标页多为占位，子图会增加路由组织复杂度；官方的 saveState/restoreState 已满足「基础返回栈」验收，后续某 Tab 真正需要深层栈时再升级，成本低。

### D2：路由定义方式——`sealed`/`object` 常量路由，Detail 带参数占位

- 用密封类型或常量声明 8 个路由的 route 字符串（如 `DetailRoute` 形如 `detail/{entryKey}`）。P0-2 详情仅占位，但**预留** `entryKey` 参数位，避免 P0-5/P0-8 再改路由签名。
- 不引入类型安全 Navigation（Kotlin Serialization routes）这类较新机制——保持与计划「Navigation Compose」一致、降低首次落地风险；若后续统一升级再做。
- **理由**：路由是后续所有 Tab 的公共契约，提前定稳 route 名与 Detail 参数位，能减少返工。

### D3：主题色板落地——用种子色生成 + 手工校准，常量集中在 `Color.kt`/`Type.kt`

- 以 `#0EA5E9` 为品牌主色，按 `tokens.jsx` 的浅/深色角色（primary/onPrimary/primaryContainer/surface/onSurface 等）填充 `lightColorScheme()`/`darkColorScheme()`。色值常量集中在 `core/designsystem/Color.kt`，`Typography` 在 `Type.kt`。
- `Typography` 各级字号用 `sp`（M3 默认即 sp），从而天然跟随系统字体缩放；字号参照 `tokens.jsx`（titleLarge≈20sp、titleMedium≈16sp、bodyMedium≈14sp、labelSmall≈12sp 等）做近似映射，不照搬像素值。
- **不启用动态取色（Material You）**：避免品牌色被系统壁纸色覆盖，保证品牌一致性；动态取色作为后续可选项。
- **备选**：直接用 M3 默认色板只换 primary。**否决**：开发计划要求「建立设计系统」，仅换 primary 无法体现 container/surface 层级，组件会显廉价。

### D4：`AiHotNewsCard` 用显式展示参数，不耦合领域模型

- 卡片签名形如 `AiHotNewsCard(title, summary, source, time, category, onClick, modifier)`（必要时用一个**仅属设计系统**的轻量 UI 数据类承载，绝不引入 `core/model`）。
- **理由**：`AiHotEntry` 属 P0-4。P0-2 提前定义会把领域建模前置、且极可能在 P0-4 返工。显式参数让卡片此刻即可独立预览与测试；P0-5/P0-6 落地时由各页把 `AiHotEntry` 映射成卡片入参（符合三层模型分离：UI 组件不认识网络/数据库类型）。
- **备选**：现在就定义 `AiHotEntry`。**否决**：跨越里程碑边界，违反 YAGNI。

### D5：组件粒度与状态——`AiHotStateView` 用密封状态，其余无状态受控

- `AiHotStateView` 接收一个表示 Loading/Empty/Error 的状态与 `onRetry`/`onRefresh` 回调，集中承载三态渲染（后续各 Tab 复用，避免每页重写空/错/载态）。
- 其余组件（TopAppBar/NewsCard/FilterChip/BottomSheet）保持**无状态、受控**（状态由调用方持有），符合单向数据流。
- **理由**：状态视图是高频复用且行为最丰富的组件，集中实现收益最大；其它组件保持纯展示，利于重组与预览。

### D6：清理 P0-1 遗留

- 移除 `feature/placeholder/PlaceholderScreen` 的直挂用法与 `MainActivity` 内的本地导航状态；各 Tab/路由改为各自的占位 Screen（可共用一个带标题的占位 Composable，但挂载在 `NavHost` 目的地下）。
- `BottomNavItem` 保留并扩展为「Tab → 起始路由」的映射来源。
- **理由**：遵循「移除因本次修改而孤立的代码」，但不动 P0-1 其它无关代码。

## Risks / Trade-offs

- **导航依赖版本与 Compose BOM/AGP 不匹配** → `navigation-compose` 与 `hilt-navigation-compose` 版本进 Version Catalog，跟随 Compose BOM 选稳定组合；`assembleDebug` 失败时据日志在一处调整。
- **saveState/restoreState 写法细节易错（返回栈重复或丢失）** → 用 Compose UI Test 覆盖「切走再切回保留返回栈」场景作为回归基线。
- **手工校准的深色色值对比度不足** → 参照 `tokens.jsx` 既有深色角色取值，必要时对 onSurface/onSurfaceVariant 做对比度微调；以深色实机/预览验证。
- **D4 显式参数 → P0-5/P0-6 接入领域模型时需写映射** → 映射本就是三层分离的应有之义，成本可控；卡片入参字段以 `tokens.jsx` 卡片信息（标题/摘要/来源/时间/分类）为准，降低字段返工。
- **字体放大导致卡片/ chip 文本截断** → 组件用可换行/可伸缩布局，UI Test 或预览在大字号下抽查。

## Open Questions

- 品牌强调色是否只用「天蓝」一种？`tokens.jsx` 另给了「青绿 / 靛蓝」候选与多档阅读密度——P0-2 默认仅落地「天蓝 + 常规密度」，多强调色/密度切换是否要在本里程碑预留接口？（默认：不预留，留待设置里程碑。）
- `DetailRoute` 的参数位用 `entryKey`（与 P0-4 计划的稳定 key 对齐）还是先用占位无参？默认：预留 `entryKey` 字符串参数位。
- 是否在 P0-2 就引入 `material-icons-extended`（组件/底栏图标更全），还是继续用 `material-icons-core` 够用即可？默认：够用即用 core，确有缺图标再按需引入 extended。
