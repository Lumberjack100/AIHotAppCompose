# Spec: selected-feed

## Purpose

精选 Tab 的 UI 层规范，定义分类筛选、搜索、Paging 列表四态及条目导航行为。

---

## Requirements

### Requirement: 精选分类筛选与 query key 重建

精选 Tab SHALL 提供分类 chip「全部 / 模型 / 产品 / 行业 / 论文 / 技巧」，分别映射到 `category`：空（全部）、`ai-models`、`ai-products`、`industry`、`paper`、`tip`。默认进入展示「全部」分类的精选流（`mode=selected`）。切换分类 SHALL 重建 `ItemQuery`，使派生的 `queryKey` 变化，从而重建分页流并从首屏刷新列表；选中态由页面持有，列表不残留上一分类内容。

#### Scenario: 默认进入展示全部分类精选流

- **WHEN** 用户首次进入精选 Tab，未选择任何具体分类
- **THEN** 以 `category=null`、`mode=selected` 的查询加载精选流，「全部」chip 处于选中态

#### Scenario: 切换分类重建 query 并刷新列表

- **WHEN** 用户从「全部」点选「模型」chip
- **THEN** 查询的 `category` 变为 `ai-models`，`queryKey` 随之变化，列表从首屏重新加载并只展示该分类内容

### Requirement: 精选搜索的 2 字符门槛与历史搜索

精选 Tab SHALL 支持点击顶部搜索框进入搜索模式。搜索词 trim 后**少于 2 个字符**时 SHALL NOT 发起任何网络搜索请求，并 SHALL 展示历史搜索（来自用户偏好的 `searchHistory`，可点击回填、可一键清空）；搜索词**不少于 2 个字符**时 SHALL 带 `q` 发起 `/items` 搜索，并把该搜索词写入历史搜索（去重置顶、上限沿用偏好层约束）。

#### Scenario: 不足 2 个字符不发请求并展示历史搜索

- **WHEN** 用户进入搜索模式，输入框为空或仅 1 个字符
- **THEN** 不发起网络搜索请求，页面展示历史搜索列表（无历史时展示空提示）

#### Scenario: 不少于 2 个字符带 q 发起搜索并写入历史

- **WHEN** 用户输入不少于 2 个字符的搜索词
- **THEN** 以带该 `q` 的查询发起 `/items` 搜索并展示分页结果，同时把该搜索词写入历史搜索

#### Scenario: 点击历史搜索回填与一键清空

- **WHEN** 用户在搜索模式点击某条历史搜索词 / 点击清空
- **THEN** 该词回填到输入框（满足门槛则触发搜索）/ 历史搜索被清空且不影响其它偏好

#### Scenario: 搜索结果为空展示空态

- **WHEN** 不少于 2 个字符的搜索返回 0 条结果
- **THEN** 展示「未找到相关资讯」空态，而非空白列表

### Requirement: 精选 Paging 列表与 LoadState 四态

精选列表 SHALL 用 Paging 3 消费数据层的分页流，并由 `LoadState` 驱动四态：首屏 `refresh` 加载中展示加载/骨架态、首屏成功且无条目展示空态、首屏失败展示错误与重试、`append` 翻页展示底部加载并在翻页失败时展示底部重试。翻页到底（数据层报 `hasNext=false`）后 SHALL 停止继续请求。

#### Scenario: 首屏加载展示加载态

- **WHEN** 进入精选 Tab 或切换分类后首屏正在加载
- **THEN** 列表区域展示加载/骨架态而非空白

#### Scenario: 翻页到底后停止

- **WHEN** 已加载到数据层报告 `hasNext=false`（无 `nextCursor`）的最后一页
- **THEN** 不再触发新的翻页请求，底部不再展示加载指示

#### Scenario: 翻页失败可在底部重试

- **WHEN** `append` 翻页请求失败
- **THEN** 列表底部展示错误与重试入口，点击重试重新请求该页

#### Scenario: 首屏失败展示重试

- **WHEN** 首屏 `refresh` 请求失败且无可回显缓存
- **THEN** 列表区域展示错误态与重试按钮，点击重试重新加载首屏

### Requirement: 精选条目点击进入详情

精选列表中的条目 SHALL 可点击，并以条目稳定的 `entryKey` 上抛导航事件进入详情；页面本身不持有 `NavController`，导航经回调上抛，保持单向数据流。

#### Scenario: 点击条目导航详情

- **WHEN** 用户点击精选列表中的某条目
- **THEN** 以该条目的 `entryKey` 触发进入详情的导航回调
