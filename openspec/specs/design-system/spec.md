## Purpose

提供 AI HOT 应用的品牌化 Material 3 主题与通用 UI 组件库，确保视觉一致性与可复用性。

## Requirements

### Requirement: 品牌化 Material 3 主题 AiHotTheme

`design-system` SHALL 提供 `AiHotTheme`：以品牌主色（天蓝系，种子色 `#0EA5E9`，取自原型 `tokens.jsx`）构建 Material 3 的浅色与深色 `ColorScheme`，`Typography` SHALL 全部以 `sp` 定义其字号以跟随系统字体缩放，主题默认 SHALL 跟随系统深浅色。AiHotTheme 不得使用 Material 3 默认紫色色板。

#### Scenario: 浅色模式使用品牌色板

- **WHEN** 系统处于浅色模式且界面被 `AiHotTheme` 包裹
- **THEN** `MaterialTheme.colorScheme.primary` 为品牌天蓝主色（非 Material 3 默认紫），界面以品牌浅色配色渲染

#### Scenario: 深色模式使用品牌深色色板

- **WHEN** 系统切换到深色模式
- **THEN** `AiHotTheme` 改用品牌深色 `ColorScheme` 渲染，文本与表面对比度满足可读性

#### Scenario: 跟随系统字体缩放

- **WHEN** 系统字体缩放被调大
- **THEN** 由 `Typography`（以 `sp` 定义）渲染的文本随之放大，布局不发生裁切崩溃

### Requirement: 通用 UI 组件库

`design-system` SHALL 提供 5 个基于 Material 3 原生组件实现、且不依赖原型 HTML/JSX 的可复用 Composable：`AiHotTopAppBar`、`AiHotNewsCard`、`AiHotStateView`、`AiHotFilterChip`、`AiHotBottomSheet`。`AiHotNewsCard` SHALL 通过显式展示参数（标题/摘要/来源/时间/分类等）接收数据，不耦合尚未定义的领域模型。

#### Scenario: 顶栏渲染标题与可选动作

- **WHEN** 以标题文案及可选的返回/动作回调调用 `AiHotTopAppBar`
- **THEN** 渲染 Material 3 顶栏，展示标题，并在提供返回回调时显示可点击的返回入口

#### Scenario: 资讯卡片以展示参数渲染并可点击

- **WHEN** 以标题、摘要、来源、时间、分类等展示参数及 `onClick` 调用 `AiHotNewsCard`
- **THEN** 卡片渲染上述内容，点击时触发 `onClick`，且不引用任何领域模型类型

#### Scenario: 状态视图覆盖加载/空/错误三态

- **WHEN** 以加载、空、错误三种状态分别调用 `AiHotStateView`
- **THEN** 加载态展示骨架/进度，空态展示刷新入口，错误态展示可触发 `onRetry` 的重试入口

#### Scenario: 筛选 chip 体现选中态

- **WHEN** 以 `selected = true` 调用 `AiHotFilterChip`
- **THEN** chip 呈现选中视觉，点击时回调选中变化

#### Scenario: 底部弹层可弹出与关闭

- **WHEN** 触发 `AiHotBottomSheet` 显示
- **THEN** 以 Material 3 `ModalBottomSheet` 弹出内容，并可通过下滑或关闭回调收起
