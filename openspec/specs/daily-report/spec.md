# Capability: daily-report

## Purpose

日报页（Daily Tab）展示当日 AI 资讯日报，支持缓存优先回显、昨日回落提示、下拉刷新、版块卡片渲染及条目详情导航。

---

## Requirements

### Requirement: 日报五态 UI 状态机

`daily-report` SHALL 通过 `DailyViewModel` 对外暴露**单一** `DailyUiState`，覆盖五种互斥状态：`Loading`、`Content`（正常当日内容）、`Fallback`（昨日回落，仍是内容但带提示）、`Empty`（当日无内容）、`Error`（加载失败）。页面 SHALL 只消费该 state 与事件回调，不直接访问 `Repository` / 网络 / 数据库，遵循单向数据流。

#### Scenario: 当日日报成功加载为 Content

- **WHEN** `DailyRepository` 返回非回落态的当日日报
- **THEN** `DailyUiState` 为 `Content`，携带日期与各版块条目

#### Scenario: 回落与正常内容是不同状态

- **WHEN** `DailyRepository` 返回标记为「昨日回落」的日报
- **THEN** `DailyUiState` 为 `Fallback`（而非 `Content`），以便页面据此渲染回落提示

#### Scenario: 五态互斥

- **WHEN** 任意时刻读取 `DailyUiState`
- **THEN** 其恰好处于 `Loading`/`Content`/`Fallback`/`Empty`/`Error` 之一，不出现并存或中间态

---

### Requirement: 缓存优先回显

进入日报页时，`daily-report` SHALL 优先回显本地缓存的日报（若存在），再触发网络刷新；网络结果落地后 SHALL 更新 state。仅在既无缓存又无网络结果时才停留在 `Loading` 或转入 `Empty`/`Error`。

#### Scenario: 有缓存时先回显再刷新

- **WHEN** 本地已有日报缓存且页面首次进入
- **THEN** 先以缓存内容渲染（`Content`/`Fallback`），随后网络刷新成功时再用最新内容更新 state

#### Scenario: 无缓存时展示加载态

- **WHEN** 本地无任何日报缓存且页面首次进入
- **THEN** 先展示 `Loading`，待网络结果返回后再转入 `Content`/`Fallback`/`Empty`/`Error`

---

### Requirement: 5 版块卡片渲染

`Content` 与 `Fallback` 状态下，`daily-report` SHALL 渲染日期标签与日报包含的版块卡片，版块按固定的分类顺序排列（模型、产品、行业动态、论文研究、技巧与观点），每个版块展示其标题与其下条目。日报中**缺失的版块 SHALL 不渲染**为空卡片。版块内条目 SHALL 复用既有 `AiHotNewsCard`。

#### Scenario: 渲染存在的版块并保持固定顺序

- **WHEN** 日报包含「模型」「产品」「论文研究」三个版块
- **THEN** 页面按固定顺序渲染这三张版块卡片，每张展示版块标题与其条目，不渲染缺失的「产品之外」空版块

#### Scenario: 缺失版块不占位

- **WHEN** 日报某分类没有任何条目
- **THEN** 该版块不渲染空卡片，页面不出现空白占位

---

### Requirement: 昨日回落提示

`Fallback` 状态下，`daily-report` SHALL 在内容顶部展示明确的回落提示横幅（`FallbackBanner`），告知用户「今日日报尚未生成、当前展示的是昨日日报」，并 SHALL 展示所回落到的昨日日期。`Content` 状态下 SHALL 不展示该横幅。

#### Scenario: 回落态展示横幅与昨日日期

- **WHEN** `DailyUiState` 为 `Fallback`，回落日期为 6 月 4 日
- **THEN** 页面顶部展示回落提示横幅，文案表明这是昨日日报，并显示 6 月 4 日

#### Scenario: 正常内容不展示回落横幅

- **WHEN** `DailyUiState` 为 `Content`
- **THEN** 页面不展示回落提示横幅

---

### Requirement: 下拉刷新

`daily-report` SHALL 提供下拉刷新：用户下拉时 SHALL 重新触发日报请求并更新本地缓存；刷新期间 SHALL 展示刷新指示器；刷新完成（成功或失败）后 SHALL 收起指示器并按结果更新 state。下拉刷新 SHALL 不清空已展示的内容（在内容态下刷新时旧内容保持可见直至新结果到达）。

#### Scenario: 下拉触发刷新并更新内容

- **WHEN** 页面处于 `Content` 且用户执行下拉刷新
- **THEN** 重新请求日报、刷新指示器出现；成功后以最新日报更新内容并收起指示器

#### Scenario: 刷新失败保留旧内容

- **WHEN** 内容态下下拉刷新但网络失败
- **THEN** 收起刷新指示器、保留原有已展示内容，并以非阻塞方式提示失败（不直接跳到整页 `Error`）

---

### Requirement: 加载骨架与空/错态

`Loading` 状态下（无缓存可回显时），`daily-report` SHALL 展示静态骨架 `SkeletonDigest`（日期条 + 版块占位），**不含 shimmer 动画**。`Empty` 状态 SHALL 复用 `AiHotStateView` 展示空文案与刷新按钮；`Error` 状态 SHALL 复用 `AiHotStateView` 展示错误文案与重试按钮。

#### Scenario: 加载展示静态骨架

- **WHEN** `DailyUiState` 为 `Loading` 且无缓存可回显
- **THEN** 展示静态骨架（日期条 + 版块占位），不播放 shimmer 动画

#### Scenario: 空态可刷新

- **WHEN** `DailyUiState` 为 `Empty`
- **THEN** 展示空态文案与「刷新」按钮，点击刷新重新触发请求

#### Scenario: 错误态可重试

- **WHEN** `DailyUiState` 为 `Error`
- **THEN** 展示错误文案与「重试」按钮，点击重试重新触发请求

---

### Requirement: 条目点击进入详情

`daily-report` SHALL 让用户点击任一日报条目时，以该条目稳定的 `entryKey` 导航到 `DetailRoute`。导航 SHALL 通过页面回调上抛，由导航层完成路由，页面自身不持有 `NavController`。

#### Scenario: 点击条目以 entryKey 导航

- **WHEN** 用户点击某日报条目卡片
- **THEN** 触发携带该条目 `entryKey` 的详情导航回调

---

### Requirement: 顶栏日历入口

`daily-report` 的顶栏 SHALL 提供日历图标入口；点击 SHALL 通过回调导航到 `ArchiveRoute`（存档页本身属 P1-1，本能力只负责入口接线）。

#### Scenario: 点击日历图标进入存档

- **WHEN** 用户点击日报页顶栏的日历图标
- **THEN** 触发进入 `ArchiveRoute` 的导航回调
